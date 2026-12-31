package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SpeechReaderState
import com.example.data.CharacterImageResolver
import com.example.data.QuizQuestion
import com.example.ui.components.CharacterRevealPortrait
import com.example.ui.components.accentColorFor
import com.example.ui.theme.DeepStoryInk
import com.example.ui.theme.LocalGamePalette

private val OptionLetters = listOf("A", "B", "C", "D")

@Composable
fun QuizScreen(
    uiState: TriviaUiState,
    speechState: SpeechReaderState,
    onSpeakClue: (String, Boolean) -> Unit,
    onPrefetchClue: (String) -> Unit,
    onStopSpeech: () -> Unit,
    onToggleMute: (String) -> Unit,
    onPlayCorrectSound: () -> Unit,
    onPlayIncorrectSound: () -> Unit,
    onSelectOption: (Int) -> Unit,
    onRevealHint: () -> Unit,
    onNextQuestion: () -> Unit,
    onRequestExit: () -> Unit,
    onDismissExitDialog: () -> Unit,
    onConfirmExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onRequestExit() }

    val question = uiState.currentQuestion ?: return
    val fullPrompt = question.entry.fullPrompt
    val accent = accentColorFor(uiState.activePackAccent)
    val palette = LocalGamePalette.current
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val singlePaneScroll = rememberScrollState()
    val leftPaneScroll = rememberScrollState()
    val rightPaneScroll = rememberScrollState()

    var characterImageUrl by remember(question.entry.id) {
        mutableStateOf(CharacterImageResolver.getCachedUrl(question.entry.id))
    }
    var isLoadingCharacterImage by remember(question.entry.id) {
        mutableStateOf(characterImageUrl == null)
    }

    LaunchedEffect(question.entry.id) {
        isLoadingCharacterImage = characterImageUrl == null
        characterImageUrl = CharacterImageResolver.prefetch(context, question.entry)
        isLoadingCharacterImage = false
    }

    LaunchedEffect(question.entry.id, uiState.currentQuestionIndex) {
        onSpeakClue(fullPrompt, false)
        val nextQuestion = uiState.questions.getOrNull(uiState.currentQuestionIndex + 1)
        if (nextQuestion != null) {
            onPrefetchClue(nextQuestion.entry.fullPrompt)
        }
    }

    LaunchedEffect(uiState.isCurrentAnswered, uiState.currentQuestionIndex) {
        if (uiState.isCurrentAnswered) {
            singlePaneScroll.animateScrollTo(singlePaneScroll.maxValue)
            rightPaneScroll.animateScrollTo(rightPaneScroll.maxValue)
        } else {
            singlePaneScroll.scrollTo(0)
            leftPaneScroll.scrollTo(0)
            rightPaneScroll.scrollTo(0)
        }
    }

    val progressTarget = if (uiState.questions.isEmpty()) {
        0f
    } else {
        (uiState.currentQuestionIndex + if (uiState.isCurrentAnswered) 1 else 0).toFloat() /
            uiState.questions.size.toFloat()
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 220f),
        label = "quiz_progress",
    )

    val handleRevealHint: () -> Unit = {
        onRevealHint()
        onSpeakClue(question.entry.hint, false)
    }

    val handleSelectOption: (Int) -> Unit = { idx ->
        onStopSpeech()
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (!speechState.isMuted) {
            if (idx == question.correctIndex) {
                onPlayCorrectSound()
            } else {
                onPlayIncorrectSound()
            }
        }
        onSelectOption(idx)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactHeight = maxHeight < 480.dp
        val isTwoPane = maxWidth >= 680.dp
        val isTabletPortrait = !isTwoPane && maxWidth >= 520.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!isTwoPane) {
                    AnimatedVisibility(
                        visible = uiState.isCurrentAnswered,
                        enter = fadeIn() + expandVertically(),
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                            shadowElevation = 8.dp,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                NextQuestionButton(
                                    isLastQuestion = uiState.isLastQuestion,
                                    accent = accent,
                                    onClick = onNextQuestion,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 640.dp),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                if (isTwoPane) {
                    // Side-by-side Game Show layout for Galaxy S22 Landscape & Galaxy Tab A9 Landscape
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 1040.dp)
                            .padding(
                                horizontal = if (isCompactHeight) 14.dp else 20.dp,
                                vertical = if (isCompactHeight) 4.dp else 12.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 14.dp),
                    ) {
                        QuizTopHud(
                            questionNumber = uiState.currentQuestionIndex + 1,
                            totalQuestions = uiState.questions.size,
                            score = uiState.score,
                            streak = uiState.currentStreak,
                            isMuted = speechState.isMuted,
                            accent = accent,
                            onBackClick = onRequestExit,
                            onToggleMute = { onToggleMute(fullPrompt) },
                        )

                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isCompactHeight) 6.dp else 10.dp)
                                .clip(RoundedCornerShape(50)),
                            color = accent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                        )

                        AnimatedContent(
                            targetState = uiState.currentQuestionIndex,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            label = "two_pane_question_transition",
                        ) { _ ->
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .verticalScroll(leftPaneScroll),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    ClueCard(
                                        question = question,
                                        accent = accent,
                                        speechState = speechState,
                                        hintRevealed = uiState.hintRevealed,
                                        isAnswered = uiState.isCurrentAnswered,
                                        compact = isCompactHeight,
                                        onReadAgain = { onSpeakClue(fullPrompt, true) },
                                        onReadHint = { onSpeakClue(question.entry.hint, true) },
                                        onStopReading = onStopSpeech,
                                        onRevealHint = handleRevealHint,
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .verticalScroll(rightPaneScroll),
                                    verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 12.dp),
                                ) {
                                    AnswerOptionsSection(
                                        question = question,
                                        selectedOptionIndex = uiState.selectedOptionIndex,
                                        useGrid = false,
                                        compact = isCompactHeight,
                                        onSelect = handleSelectOption,
                                    )

                                    AnimatedVisibility(
                                        visible = uiState.isCurrentAnswered,
                                        enter = fadeIn() + expandVertically(),
                                    ) {
                                        val isCorrect = uiState.selectedOptionIndex == question.correctIndex
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(
                                                if (isCompactHeight) 8.dp else 12.dp,
                                            ),
                                        ) {
                                            FeedbackCard(
                                                question = question,
                                                isCorrect = isCorrect,
                                                characterImageUrl = characterImageUrl,
                                                isLoadingCharacterImage = isLoadingCharacterImage,
                                                accentColor = if (isCorrect) palette.correct else palette.wrong,
                                                containerColor = if (isCorrect) palette.correctContainer else palette.wrongContainer,
                                                portraitHeight = if (isCompactHeight) 136.dp else 210.dp,
                                                compact = isCompactHeight,
                                            )
                                            NextQuestionButton(
                                                isLastQuestion = uiState.isLastQuestion,
                                                accent = accent,
                                                onClick = onNextQuestion,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }
                        }
                    }
                } else {
                    // Single-pane layout for Galaxy S22 Portrait & Galaxy Tab A9 Portrait
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                            .verticalScroll(singlePaneScroll)
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        QuizTopHud(
                            questionNumber = uiState.currentQuestionIndex + 1,
                            totalQuestions = uiState.questions.size,
                            score = uiState.score,
                            streak = uiState.currentStreak,
                            isMuted = speechState.isMuted,
                            accent = accent,
                            onBackClick = onRequestExit,
                            onToggleMute = { onToggleMute(fullPrompt) },
                        )

                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50)),
                            color = accent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                        )

                        AnimatedContent(
                            targetState = uiState.currentQuestionIndex,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "question_transition",
                        ) { _ ->
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                ClueCard(
                                    question = question,
                                    accent = accent,
                                    speechState = speechState,
                                    hintRevealed = uiState.hintRevealed,
                                    isAnswered = uiState.isCurrentAnswered,
                                    compact = false,
                                    onReadAgain = { onSpeakClue(fullPrompt, true) },
                                    onReadHint = { onSpeakClue(question.entry.hint, true) },
                                    onStopReading = onStopSpeech,
                                    onRevealHint = handleRevealHint,
                                )

                                AnswerOptionsSection(
                                    question = question,
                                    selectedOptionIndex = uiState.selectedOptionIndex,
                                    useGrid = isTabletPortrait,
                                    compact = false,
                                    onSelect = handleSelectOption,
                                )

                                AnimatedVisibility(
                                    visible = uiState.isCurrentAnswered,
                                    enter = fadeIn() + expandVertically(),
                                ) {
                                    val isCorrect = uiState.selectedOptionIndex == question.correctIndex
                                    FeedbackCard(
                                        question = question,
                                        isCorrect = isCorrect,
                                        characterImageUrl = characterImageUrl,
                                        isLoadingCharacterImage = isLoadingCharacterImage,
                                        accentColor = if (isCorrect) palette.correct else palette.wrong,
                                        containerColor = if (isCorrect) palette.correctContainer else palette.wrongContainer,
                                        portraitHeight = 220.dp,
                                        compact = false,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }

    if (uiState.showExitDialog) {
        AlertDialog(
            onDismissRequest = onDismissExitDialog,
            title = {
                Text(
                    text = stringResource(R.string.quiz_leave_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.quiz_leave_dialog_body),
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmExit,
                    modifier = Modifier.testTag("quiz_leave_confirm_button"),
                ) {
                    Text(text = stringResource(R.string.quiz_leave_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissExitDialog,
                    modifier = Modifier.testTag("quiz_leave_cancel_button"),
                ) {
                    Text(text = stringResource(R.string.quiz_leave_cancel))
                }
            },
        )
    }
}

@Composable
private fun NextQuestionButton(
    isLastQuestion: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 50.dp)
            .testTag("quiz_next_button"),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = accent,
            contentColor = Color.White,
        ),
    ) {
        Text(
            text = stringResource(
                if (isLastQuestion) {
                    R.string.quiz_see_results
                } else {
                    R.string.quiz_next_character
                },
            ),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun QuizTopHud(
    questionNumber: Int,
    totalQuestions: Int,
    score: Int,
    streak: Int,
    isMuted: Boolean,
    accent: Color,
    onBackClick: () -> Unit,
    onToggleMute: () -> Unit,
) {
    val palette = LocalGamePalette.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("quiz_back_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.quiz_back_cd),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }

        Text(
            text = stringResource(R.string.quiz_question_progress_format, questionNumber, totalQuestions),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )

        if (streak >= 2) {
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.goldContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = stringResource(R.string.cd_streak_icon),
                        tint = palette.gold,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.quiz_streak_format, streak),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = accent.copy(alpha = 0.14f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.quiz_score_format, score),
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                )
            }
        }

        IconButton(
            onClick = onToggleMute,
            modifier = Modifier.testTag("quiz_audio_toggle_button"),
        ) {
            Icon(
                imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = stringResource(
                    if (isMuted) R.string.cd_unmute_read_aloud else R.string.cd_mute_read_aloud,
                ),
                tint = if (isMuted) MaterialTheme.colorScheme.onSurfaceVariant else accent,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClueCard(
    question: QuizQuestion,
    accent: Color,
    speechState: SpeechReaderState,
    hintRevealed: Boolean,
    isAnswered: Boolean,
    compact: Boolean,
    onReadAgain: () -> Unit,
    onReadHint: () -> Unit,
    onStopReading: () -> Unit,
    onRevealHint: () -> Unit,
) {
    val palette = LocalGamePalette.current
    val fullPrompt = question.entry.fullPrompt
    val hintText = question.entry.hint
    val isLoadingThisClue = speechState.isSynthesizing && speechState.activeText == fullPrompt
    val isReadingThisClue = speechState.isSpeaking && speechState.activeText == fullPrompt
    val activeHighlight = if (isReadingThisClue) speechState.highlightedRange else null
    val voiceError = if (speechState.activeText == fullPrompt) speechState.errorMessage else null

    val isLoadingThisHint = speechState.isSynthesizing && speechState.activeText == hintText
    val isReadingThisHint = speechState.isSpeaking && speechState.activeText == hintText
    val activeHintHighlight = if (isReadingThisHint) speechState.highlightedRange else null
    val hintVoiceError = if (speechState.activeText == hintText) speechState.errorMessage else null

    val pulseTransition = rememberInfiniteTransition(label = "speaking_pulse")
    val speakingScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "speaking_icon_scale",
    )

    val highlightedPrompt = buildAnnotatedString {
        append(fullPrompt)
        val prefixEnd = "Who is ".length.coerceAtMost(fullPrompt.length)
        addStyle(
            style = SpanStyle(
                color = accent,
                fontWeight = FontWeight.ExtraBold,
            ),
            start = 0,
            end = prefixEnd,
        )
        if (activeHighlight != null) {
            val start = activeHighlight.first.coerceIn(0, fullPrompt.length)
            val endExclusive = (activeHighlight.last + 1).coerceIn(start, fullPrompt.length)
            if (endExclusive > start) {
                addStyle(
                    style = SpanStyle(
                        background = palette.gold,
                        color = DeepStoryInk,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    start = start,
                    end = endExclusive,
                )
            }
        }
    }

    val highlightedHint = buildAnnotatedString {
        append(hintText)
        if (activeHintHighlight != null) {
            val start = activeHintHighlight.first.coerceIn(0, hintText.length)
            val endExclusive = (activeHintHighlight.last + 1).coerceIn(start, hintText.length)
            if (endExclusive > start) {
                addStyle(
                    style = SpanStyle(
                        background = palette.gold,
                        color = DeepStoryInk,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    start = start,
                    end = endExclusive,
                )
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (compact) 20.dp else 26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isReadingThisClue) 2.dp else 1.5.dp,
            color = if (isReadingThisClue) palette.gold else accent.copy(alpha = 0.3f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 5.dp else 6.dp)
                    .background(if (isReadingThisClue) palette.gold else accent),
            )
            Column(
                modifier = Modifier.padding(if (compact) 14.dp else 20.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accent.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = question.networkName,
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (isReadingThisClue) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = palette.gold,
                                modifier = Modifier
                                    .size(18.dp)
                                    .scale(speakingScale),
                            )
                            Text(
                                text = stringResource(R.string.quiz_reading_now),
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.gold,
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.quiz_prompt_prefix),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                Text(
                    text = highlightedPrompt,
                    style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("quiz_prompt_text"),
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isReadingThisClue) {
                        Button(
                            onClick = onStopReading,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quiz_read_aloud_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.gold,
                                contentColor = DeepStoryInk,
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.quiz_stop_reading),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    } else if (isLoadingThisClue) {
                        Button(
                            onClick = onStopReading,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quiz_read_aloud_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent.copy(alpha = 0.85f),
                                contentColor = Color.White,
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.quiz_loading_voice),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    } else {
                        Button(
                            onClick = onReadAgain,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quiz_read_aloud_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = Color.White,
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.quiz_read_again),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    if (!hintRevealed && !isAnswered) {
                        OutlinedButton(
                            onClick = onRevealHint,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quiz_hint_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.7f)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = stringResource(R.string.cd_hint_icon),
                                tint = palette.gold,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.quiz_show_hint),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                if (!voiceError.isNullOrBlank()) {
                    Text(
                        text = voiceError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                AnimatedVisibility(
                    visible = hintRevealed,
                    enter = fadeIn() + expandVertically(),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.goldContainer,
                        border = BorderStroke(
                            width = if (isReadingThisHint) 2.dp else 1.dp,
                            color = if (isReadingThisHint) palette.gold else palette.gold.copy(alpha = 0.35f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, top = 8.dp, bottom = 10.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = stringResource(R.string.cd_hint_icon),
                                tint = palette.gold,
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(20.dp),
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.quiz_hint_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (isReadingThisHint) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.GraphicEq,
                                                contentDescription = null,
                                                tint = palette.gold,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .scale(speakingScale),
                                            )
                                            Text(
                                                text = stringResource(R.string.quiz_reading_now),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.gold,
                                            )
                                        }
                                    } else if (isLoadingThisHint) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            CircularProgressIndicator(
                                                color = palette.gold,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = stringResource(R.string.quiz_loading_voice),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = highlightedHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("quiz_hint_text"),
                                )
                                if (!hintVoiceError.isNullOrBlank()) {
                                    Text(
                                        text = hintVoiceError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    if (isReadingThisHint || isLoadingThisHint) {
                                        onStopReading()
                                    } else {
                                        onReadHint()
                                    }
                                },
                                modifier = Modifier.testTag("quiz_hint_read_aloud_button"),
                            ) {
                                Icon(
                                    imageVector = if (isReadingThisHint || isLoadingThisHint) {
                                        Icons.Rounded.Stop
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    },
                                    contentDescription = stringResource(
                                        if (isReadingThisHint || isLoadingThisHint) {
                                            R.string.cd_stop_reading_hint
                                        } else {
                                            R.string.cd_read_hint_aloud
                                        },
                                    ),
                                    tint = if (isReadingThisHint) palette.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnswerOptionsSection(
    question: QuizQuestion,
    selectedOptionIndex: Int?,
    useGrid: Boolean,
    compact: Boolean,
    onSelect: (Int) -> Unit,
) {
    val isAnswered = selectedOptionIndex != null
    val spacing = if (compact) 8.dp else 12.dp

    AnimatedContent(
        targetState = isAnswered,
        transitionSpec = {
            (fadeIn() + expandVertically()) togetherWith (fadeOut() + shrinkVertically())
        },
        label = "answer_options_collapse",
    ) { answered ->
        if (answered) {
            val correctIndex = question.correctIndex
            val correctLabel = question.options.getOrNull(correctIndex).orEmpty()
            AnswerOptionButton(
                letter = OptionLetters.getOrElse(correctIndex) { "?" },
                label = correctLabel,
                optionIndex = correctIndex,
                selectedOptionIndex = selectedOptionIndex,
                correctIndex = correctIndex,
                compact = compact,
                onClick = {},
            )
        } else if (useGrid) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                question.options.chunked(2).forEachIndexed { rowIndex, rowOptions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing),
                    ) {
                        rowOptions.forEachIndexed { colIndex, label ->
                            val optionIndex = rowIndex * 2 + colIndex
                            AnswerOptionButton(
                                letter = OptionLetters.getOrElse(optionIndex) { "?" },
                                label = label,
                                optionIndex = optionIndex,
                                selectedOptionIndex = selectedOptionIndex,
                                correctIndex = question.correctIndex,
                                compact = compact,
                                onClick = { onSelect(optionIndex) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                question.options.forEachIndexed { index, label ->
                    AnswerOptionButton(
                        letter = OptionLetters.getOrElse(index) { "?" },
                        label = label,
                        optionIndex = index,
                        selectedOptionIndex = selectedOptionIndex,
                        correctIndex = question.correctIndex,
                        compact = compact,
                        onClick = { onSelect(index) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AnswerOptionButton(
    letter: String,
    label: String,
    optionIndex: Int,
    selectedOptionIndex: Int?,
    correctIndex: Int,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGamePalette.current
    val isAnswered = selectedOptionIndex != null
    val isSelected = selectedOptionIndex == optionIndex
    val isCorrectOption = optionIndex == correctIndex

    val targetContainer = when {
        !isAnswered -> MaterialTheme.colorScheme.surface
        isCorrectOption -> palette.correctContainer
        isSelected -> palette.wrongContainer
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }

    val targetBorder = when {
        !isAnswered -> MaterialTheme.colorScheme.outline
        isCorrectOption -> palette.correct
        isSelected -> palette.wrong
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    val targetBadgeBg = when {
        !isAnswered -> MaterialTheme.colorScheme.surfaceVariant
        isCorrectOption -> palette.correct
        isSelected -> palette.wrong
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    val targetBadgeText = when {
        !isAnswered -> MaterialTheme.colorScheme.onSurface
        isCorrectOption || isSelected -> Color.White
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val animatedContainer by animateColorAsState(targetContainer, label = "option_bg")
    val animatedBorder by animateColorAsState(targetBorder, label = "option_border")

    Surface(
        onClick = onClick,
        enabled = !isAnswered,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (compact) 48.dp else 60.dp)
            .testTag("quiz_option_$optionIndex"),
        shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
        color = animatedContainer,
        border = BorderStroke(if (isAnswered && (isCorrectOption || isSelected)) 2.dp else 1.25.dp, animatedBorder),
        shadowElevation = if (!isAnswered) 2.dp else 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (compact) 8.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 30.dp else 34.dp)
                    .clip(CircleShape)
                    .background(targetBadgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelLarge,
                    color = targetBadgeText,
                )
            }

            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = if (isAnswered && !isCorrectOption && !isSelected) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.weight(1f),
            )

            if (isAnswered && isCorrectOption) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = stringResource(R.string.cd_correct_icon),
                    tint = palette.correct,
                    modifier = Modifier.size(24.dp),
                )
            } else if (isAnswered && isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Cancel,
                    contentDescription = stringResource(R.string.cd_wrong_icon),
                    tint = palette.wrong,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun FeedbackCard(
    question: QuizQuestion,
    isCorrect: Boolean,
    characterImageUrl: String?,
    isLoadingCharacterImage: Boolean,
    accentColor: Color,
    containerColor: Color,
    portraitHeight: Dp,
    compact: Boolean,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quiz_feedback_card"),
        shape = RoundedCornerShape(if (compact) 18.dp else 22.dp),
        color = containerColor,
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 12.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        ) {
            CharacterRevealPortrait(
                characterName = question.entry.name,
                imageUrl = characterImageUrl,
                isLoadingUrl = isLoadingCharacterImage,
                accentColor = accentColor,
                portraitHeight = portraitHeight,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isCorrect) {
                        stringResource(R.string.quiz_correct_banner)
                    } else {
                        stringResource(R.string.quiz_wrong_banner, question.entry.name)
                    },
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    color = accentColor,
                )
                Text(
                    text = "${question.entry.name} • ${stringResource(R.string.quiz_from_title_format, question.entry.sourceTitle)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = question.entry.funFact,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                )
            }
        }
    }
}
