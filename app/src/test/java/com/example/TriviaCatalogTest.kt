package com.example

import com.example.data.AmazonKidsPack
import com.example.data.BadgeCatalog
import com.example.data.DisneyMoviesPack
import com.example.data.NetflixKidsPack
import com.example.data.PbsKidsPack
import com.example.data.PlayerProgress
import com.example.data.TriviaRepository
import com.example.ui.TriviaViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TriviaCatalogTest {

    @Test
    fun eachPlayableNetworkHasAtLeast100UniqueQuestions() {
        val repository = TriviaRepository()
        assertEquals(4, repository.playablePacks.size)
        assertEquals(100, PbsKidsPack.pack.characters.size)
        assertEquals(100, DisneyMoviesPack.pack.characters.size)
        assertEquals(100, NetflixKidsPack.pack.characters.size)
        assertEquals(100, AmazonKidsPack.pack.characters.size)
        assertEquals(400, repository.totalCharacterCount)

        val allIds = mutableSetOf<String>()
        for (pack in repository.playablePacks) {
            assertTrue(
                "Expected at least 100 questions in ${pack.displayName}",
                pack.characters.size >= 100,
            )
            val namesInPack = mutableSetOf<String>()
            for (entry in pack.characters) {
                assertTrue("Duplicate id: ${entry.id}", allIds.add(entry.id))
                assertTrue(
                    "Duplicate character name '${entry.name}' in ${pack.displayName}",
                    namesInPack.add(entry.name.lowercase()),
                )
                assertTrue("Clue must not be blank for ${entry.id}", entry.whoIsClue.isNotBlank())
                assertTrue("Full prompt must start with 'Who is '", entry.fullPrompt.startsWith("Who is "))
                assertTrue("Need at least 3 distractors for ${entry.id}", entry.distractors.size >= 3)
                assertTrue(
                    "Distractors must not contain the correct answer for ${entry.id}",
                    entry.distractors.none { it.equals(entry.name, ignoreCase = true) },
                )
            }
        }
    }

    @Test
    fun netflixAndAmazonPacksIncludeEveryRequestedShow() {
        val netflixShows = NetflixKidsPack.pack.characters.map { it.sourceTitle }.toSet()
        val expectedNetflixShows = setOf(
            "Carl the Collector",
            "Sing",
            "K-Pop Demon Hunters",
            "The Magic School Bus",
            "Llama Llama",
            "Gabby's Dollhouse",
            "Sesame Street",
            "Motown Magic",
            "Peppa Pig",
            "PJ Masks",
            "Mecha Builders",
            "PAW Patrol",
        )
        assertEquals(expectedNetflixShows, netflixShows)

        val amazonShows = AmazonKidsPack.pack.characters.map { it.sourceTitle }.toSet()
        val expectedAmazonShows = setOf(
            "Super Why!",
            "Oh Noah!",
            "Xavier Riddle and the Secret Museum",
            "Odd Squad",
            "Pinkalicious & Peterrific",
            "Wild Kratts",
            "Pete the Cat",
            "City Island",
            "Let's Go Luna!",
            "Lyla in the Loop",
        )
        assertEquals(expectedAmazonShows, amazonShows)
    }

    @Test
    fun everyQuestionGeneratesFourDistinctOptionsWithValidCorrectIndex() {
        val repository = TriviaRepository()
        val random = Random(42)
        for (pack in repository.playablePacks) {
            val fullRound = repository.generateRound(pack.id, pack.characters.size, random)
            assertEquals(pack.characters.size, fullRound.size)
            for (q in fullRound) {
                assertEquals("Expected 4 options for ${q.entry.name}", 4, q.options.size)
                assertEquals(
                    "Options must be distinct for ${q.entry.name}",
                    4,
                    q.options.map { it.lowercase() }.toSet().size,
                )
                assertTrue(q.correctIndex in 0..3)
                assertEquals(q.entry.name, q.options[q.correctIndex])
            }
        }
    }

    @Test
    fun roundsAreAlwaysTenQuestionsAndProgressUnlocksBadgesCorrectly() {
        val viewModel = TriviaViewModel()
        viewModel.startRound(NetflixKidsPack.PACK_ID)
        assertEquals(10, viewModel.uiState.value.questions.size)

        val (afterPerfectRound, unlocked1) = BadgeCatalog.evaluateUpdatedProgress(
            current = PlayerProgress(),
            packId = PbsKidsPack.PACK_ID,
            score = 10,
            questionCount = 10,
            bestStreakInRound = 10,
            hintsUsedInRound = 0,
        )
        assertEquals(1, afterPerfectRound.roundsCompleted)
        assertEquals(100, afterPerfectRound.lifetimeAccuracyPercent)
        assertTrue(unlocked1.any { it.id == "badge_rookie_explorer" })
        assertTrue(unlocked1.any { it.id == "badge_combo_blaster" })
        assertTrue(unlocked1.any { it.id == "badge_turbo_streak" })
        assertTrue(unlocked1.any { it.id == "badge_flawless_ten" })
        assertTrue(unlocked1.any { it.id == "badge_solo_detective" })

        val (afterRound2, _) = BadgeCatalog.evaluateUpdatedProgress(
            current = afterPerfectRound,
            packId = DisneyMoviesPack.PACK_ID,
            score = 8,
            questionCount = 10,
            bestStreakInRound = 4,
            hintsUsedInRound = 1,
        )
        val (afterRound3, unlocked3) = BadgeCatalog.evaluateUpdatedProgress(
            current = afterRound2,
            packId = NetflixKidsPack.PACK_ID,
            score = 8,
            questionCount = 10,
            bestStreakInRound = 5,
            hintsUsedInRound = 0,
        )
        assertEquals(3, afterRound3.roundsCompleted)
        assertEquals(86, afterRound3.lifetimeAccuracyPercent)
        assertTrue(unlocked3.any { it.id == "badge_sharpshooter" })

        val (afterRound4, unlocked4) = BadgeCatalog.evaluateUpdatedProgress(
            current = afterRound3,
            packId = AmazonKidsPack.PACK_ID,
            score = 9,
            questionCount = 10,
            bestStreakInRound = 6,
            hintsUsedInRound = 0,
        )
        assertEquals(4, afterRound4.coreNetworksCompletedCount)
        assertTrue(unlocked4.any { it.id == "badge_channel_surfer" })
    }
}
