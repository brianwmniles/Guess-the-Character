package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "ClueSpeechReader"
private const val GEMINI_TTS_MODEL = "gemini-3.1-flash-tts-preview"
private const val GEMINI_VOICE_NAME = "Puck"
private const val SYNTHESIS_TIMEOUT_MS = 20_000L
private const val DEFAULT_PCM_SAMPLE_RATE = 24_000
private const val MAX_CACHED_CLUES = 24

data class SpeechReaderState(
    val isReady: Boolean = true,
    val isSynthesizing: Boolean = false,
    val isSpeaking: Boolean = false,
    val isMuted: Boolean = false,
    val activeText: String = "",
    val highlightedRange: IntRange? = null,
    val errorMessage: String? = null,
)

private data class SynthesizedAudio(
    val bytes: ByteArray,
    val mimeType: String,
    val sampleRateHz: Int,
)

/**
 * Natural-sounding clue narrator powered by Gemini 3.1 Flash TTS via Firebase AI Logic.
 *
 * Synthesizes expressive, warm game-show voice audio, caches clips in memory for instant replay
 * and lookahead prefetching, and drives live word-by-word gold highlighting synchronized to
 * actual audio playback progress.
 */
class ClueSpeechReader(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(SpeechReaderState())
    val state: StateFlow<SpeechReaderState> = _state.asStateFlow()

    // Initialized lazily so Firebase.ai is only accessed after App Check configuration in onCreate.
    @OptIn(PublicPreviewAPI::class)
    private val ttsModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GEMINI_TTS_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(
                    voice = Voice(voiceName = GEMINI_VOICE_NAME),
                    languageCode = "en-US",
                )
            },
        )
    }

    private val audioCache = ConcurrentHashMap<String, SynthesizedAudio>()
    private val inFlightPrefetches = ConcurrentHashMap<String, Job>()

    private var activePlayJob: Job? = null
    private var activeTrack: AudioTrack? = null
    private var activeMediaPlayer: MediaPlayer? = null
    private var isShutdown = false

    fun speak(text: String, forceEvenIfMuted: Boolean = false) {
        if (isShutdown || text.isBlank()) return
        if (_state.value.isMuted && !forceEvenIfMuted) return

        if (forceEvenIfMuted && _state.value.isMuted) {
            _state.update { it.copy(isMuted = false) }
        }

        stopPlaybackOnly()

        val wordRanges = parseWordRanges(text)
        activePlayJob = scope.launch {
            _state.update {
                it.copy(
                    activeText = text,
                    isSynthesizing = !audioCache.containsKey(text),
                    isSpeaking = false,
                    highlightedRange = null,
                    errorMessage = null,
                )
            }

            try {
                val audio = getOrSynthesizeAudio(text)
                if (!isActive || isShutdown) return@launch

                _state.update {
                    it.copy(
                        isSynthesizing = false,
                        isSpeaking = true,
                        highlightedRange = wordRanges.firstOrNull(),
                        errorMessage = null,
                    )
                }

                playAudioWithWordHighlight(
                    text = text,
                    audio = audio,
                    wordRanges = wordRanges,
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini TTS synthesis timed out after ${SYNTHESIS_TIMEOUT_MS}ms", e)
                _state.update {
                    it.copy(
                        isSynthesizing = false,
                        isSpeaking = false,
                        highlightedRange = null,
                        errorMessage = "Voice timed out. Tap Read Aloud to try again.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini TTS synthesis failed", e)
                _state.update {
                    it.copy(
                        isSynthesizing = false,
                        isSpeaking = false,
                        highlightedRange = null,
                        errorMessage = e.localizedMessage ?: "Unable to generate realistic voice right now.",
                    )
                }
            }
        }
    }

    /**
     * Quietly pre-synthesizes the next clue in the background so it plays instantaneously
     * when the player advances to the next character.
     */
    fun prefetch(text: String) {
        if (isShutdown || text.isBlank() || _state.value.isMuted) return
        if (audioCache.containsKey(text) || inFlightPrefetches.containsKey(text)) return

        val job = scope.launch(Dispatchers.IO) {
            try {
                getOrSynthesizeAudio(text)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Background voice prefetch skipped: ${e.message}")
            } finally {
                inFlightPrefetches.remove(text)
            }
        }
        inFlightPrefetches[text] = job
    }

    fun stop() {
        stopPlaybackOnly()
        _state.update {
            it.copy(
                isSynthesizing = false,
                isSpeaking = false,
                highlightedRange = null,
            )
        }
    }

    fun toggleMuted(currentClueText: String? = null) {
        val nextMuted = !_state.value.isMuted
        _state.update { it.copy(isMuted = nextMuted, errorMessage = null) }
        if (nextMuted) {
            stop()
        } else if (!currentClueText.isNullOrBlank()) {
            speak(currentClueText)
        }
    }

    fun shutdown() {
        if (isShutdown) return
        isShutdown = true
        stopPlaybackOnly()
        inFlightPrefetches.values.forEach { it.cancel() }
        inFlightPrefetches.clear()
        audioCache.clear()
        scope.cancel()
    }

    private fun stopPlaybackOnly() {
        activePlayJob?.cancel()
        activePlayJob = null
        releaseActiveAudio()
    }

    private fun releaseActiveAudio() {
        activeTrack?.let { track ->
            try {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                    track.flush()
                    track.stop()
                }
            } catch (_: Exception) {
                // Safe cleanup
            }
            try {
                track.release()
            } catch (_: Exception) {
                // Safe cleanup
            }
        }
        activeTrack = null

        activeMediaPlayer?.let { player ->
            try {
                if (player.isPlaying) {
                    player.stop()
                }
            } catch (_: Exception) {
                // Safe cleanup
            }
            try {
                player.release()
            } catch (_: Exception) {
                // Safe cleanup
            }
        }
        activeMediaPlayer = null
    }

    private suspend fun getOrSynthesizeAudio(text: String): SynthesizedAudio {
        audioCache[text]?.let { return it }

        val synthesized = withContext(Dispatchers.IO) {
            withTimeout(SYNTHESIS_TIMEOUT_MS) {
                val prompt = "Say in a warm, upbeat, friendly family game show host voice: $text"
                val response = ttsModel.generateContent(prompt)
                val audioPart = response.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.filterIsInstance<InlineDataPart>()
                    ?.firstOrNull { part ->
                        part.mimeType.startsWith("audio/", ignoreCase = true) ||
                            part.inlineData.isNotEmpty()
                    }
                    ?: throw IllegalStateException("Gemini TTS did not return audio data.")

                val bytes = audioPart.inlineData
                if (bytes.isEmpty()) {
                    throw IllegalStateException("Gemini TTS returned empty audio.")
                }

                val mimeType = audioPart.mimeType.ifBlank { "audio/L16;codec=pcm;rate=$DEFAULT_PCM_SAMPLE_RATE" }
                val sampleRate = parseSampleRateFromMimeType(mimeType)
                SynthesizedAudio(
                    bytes = bytes,
                    mimeType = mimeType,
                    sampleRateHz = sampleRate,
                )
            }
        }

        if (audioCache.size >= MAX_CACHED_CLUES) {
            audioCache.keys.firstOrNull()?.let { audioCache.remove(it) }
        }
        audioCache[text] = synthesized
        return synthesized
    }

    private suspend fun playAudioWithWordHighlight(
        text: String,
        audio: SynthesizedAudio,
        wordRanges: List<IntRange>,
    ) {
        val isRawPcm = audio.mimeType.contains("pcm", ignoreCase = true) ||
            audio.mimeType.contains("L16", ignoreCase = true) ||
            !hasContainerHeader(audio.bytes)

        if (isRawPcm) {
            playPcmAudio(text, audio, wordRanges)
        } else {
            playEncodedAudio(text, audio, wordRanges)
        }
    }

    private suspend fun playPcmAudio(
        text: String,
        audio: SynthesizedAudio,
        wordRanges: List<IntRange>,
    ) {
        val pcmBytes = if (audio.bytes.size % 2 == 0) {
            audio.bytes
        } else {
            audio.bytes.copyOf(audio.bytes.size - 1)
        }
        if (pcmBytes.isEmpty()) return

        val sampleRate = audio.sampleRateHz.coerceIn(8_000, 48_000)
        val totalFrames = pcmBytes.size / 2
        val totalDurationMs = ((totalFrames.toLong() * 1000L) / sampleRate).coerceAtLeast(300L)

        val minBufSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(maxOf(minBufSize, pcmBytes.size))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        activeTrack = track

        val highlightJob = launchWordHighlighter(
            text = text,
            wordRanges = wordRanges,
            totalDurationMs = totalDurationMs,
        )

        try {
            withContext(Dispatchers.IO) {
                track.write(pcmBytes, 0, pcmBytes.size)
                track.play()

                // Poll playback head position until all frames have played or coroutine is cancelled.
                val startTimeMs = System.currentTimeMillis()
                val safetyDeadlineMs = startTimeMs + totalDurationMs + 1500L
                while (isActive) {
                    val playedFrames = try {
                        track.playbackHeadPosition
                    } catch (_: Exception) {
                        totalFrames
                    }
                    if (playedFrames >= totalFrames || System.currentTimeMillis() >= safetyDeadlineMs) {
                        break
                    }
                    delay(45L)
                }
            }
        } finally {
            highlightJob.cancel()
            releaseActiveAudio()
            _state.update {
                if (it.activeText == text) {
                    it.copy(isSpeaking = false, highlightedRange = null)
                } else {
                    it
                }
            }
        }
    }

    private suspend fun playEncodedAudio(
        text: String,
        audio: SynthesizedAudio,
        wordRanges: List<IntRange>,
    ) {
        val extension = when {
            audio.mimeType.contains("wav", ignoreCase = true) -> ".wav"
            audio.mimeType.contains("ogg", ignoreCase = true) -> ".ogg"
            else -> ".mp3"
        }
        val tempFile = withContext(Dispatchers.IO) {
            File.createTempFile("gemini_clue_", extension, appContext.cacheDir).apply {
                writeBytes(audio.bytes)
            }
        }

        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            setDataSource(tempFile.absolutePath)
            prepare()
        }
        activeMediaPlayer = player
        val durationMs = player.duration.toLong().coerceAtLeast(500L)

        val highlightJob = launchWordHighlighter(
            text = text,
            wordRanges = wordRanges,
            totalDurationMs = durationMs,
        )

        try {
            player.start()
            val deadlineMs = System.currentTimeMillis() + durationMs + 1000L
            while (player.isPlaying && System.currentTimeMillis() < deadlineMs) {
                delay(50L)
            }
        } finally {
            highlightJob.cancel()
            releaseActiveAudio()
            tempFile.delete()
            _state.update {
                if (it.activeText == text) {
                    it.copy(isSpeaking = false, highlightedRange = null)
                } else {
                    it
                }
            }
        }
    }

    private fun launchWordHighlighter(
        text: String,
        wordRanges: List<IntRange>,
        totalDurationMs: Long,
    ): Job = scope.launch {
        if (wordRanges.isEmpty()) return@launch

        // Weight each word by character length + brief punctuation pauses so gold highlight tracks speech naturally.
        val weights = wordRanges.map { range ->
            val word = text.substring(range.first, (range.last + 1).coerceAtMost(text.length))
            val punctuationBonus = when (word.lastOrNull()) {
                ',', ';' -> 3.0
                '.', '?', '!' -> 4.0
                else -> 0.0
            }
            (word.length.coerceAtLeast(2) + 1.5 + punctuationBonus)
        }
        val totalWeight = weights.sum().coerceAtLeast(1.0)
        // Account for brief leading/trailing silence in synthesized audio.
        val speechSpanMs = (totalDurationMs * 0.90).toLong().coerceAtLeast(300L)
        delay((totalDurationMs * 0.04).toLong().coerceIn(20L, 160L))

        wordRanges.forEachIndexed { index, range ->
            if (!isActive) return@launch
            _state.update {
                if (it.activeText == text) it.copy(highlightedRange = range) else it
            }
            val wordDelayMs = ((weights[index] / totalWeight) * speechSpanMs)
                .toLong()
                .coerceAtLeast(60L)
            if (index < wordRanges.lastIndex) {
                delay(wordDelayMs)
            }
        }
    }

    private fun parseSampleRateFromMimeType(mimeType: String): Int {
        val match = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE).find(mimeType)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: DEFAULT_PCM_SAMPLE_RATE
    }

    private fun hasContainerHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        // WAV ("RIFF"), OGG ("OggS"), MP3 ("ID3" or 0xFF 0xFB sync)
        val isRiff = bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte()
        val isOgg = bytes[0] == 'O'.code.toByte() && bytes[1] == 'g'.code.toByte() &&
            bytes[2] == 'g'.code.toByte() && bytes[3] == 'S'.code.toByte()
        val isId3 = bytes[0] == 'I'.code.toByte() && bytes[1] == 'D'.code.toByte() &&
            bytes[2] == '3'.code.toByte()
        val isMp3Frame = (bytes[0].toInt() and 0xFF) == 0xFF && (bytes[1].toInt() and 0xE0) == 0xE0
        return isRiff || isOgg || isId3 || isMp3Frame
    }

    private fun parseWordRanges(text: String): List<IntRange> {
        val ranges = mutableListOf<IntRange>()
        var wordStart = -1
        for (index in text.indices) {
            val ch = text[index]
            if (!ch.isWhitespace()) {
                if (wordStart == -1) {
                    wordStart = index
                }
            } else if (wordStart != -1) {
                ranges.add(wordStart until index)
                wordStart = -1
            }
        }
        if (wordStart != -1) {
            ranges.add(wordStart until text.length)
        }
        return ranges
    }
}
