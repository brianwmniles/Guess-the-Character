package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.playerProgressDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "xaviers_quiz_player_progress",
)

enum class BadgeIconType {
    ROCKET,
    COMPASS,
    SHIELD,
    TROPHY,
    FIRE,
    BOLT,
    CROWN,
    MEDAL,
    TARGET,
    BRAIN,
    GLOBE,
    SPARKLE,
}

enum class BadgeTier {
    BRONZE,
    SILVER,
    GOLD,
    LEGENDARY,
}

data class AchievementBadge(
    val id: String,
    val title: String,
    val description: String,
    val icon: BadgeIconType,
    val tier: BadgeTier,
    val progressLabel: (PlayerProgress) -> String,
    val progressFraction: (PlayerProgress) -> Float,
    val isQualified: (PlayerProgress) -> Boolean,
)

data class PlayerProgress(
    val roundsCompleted: Int = 0,
    val totalQuestionsAnswered: Int = 0,
    val totalCorrectAnswers: Int = 0,
    val bestStreakEver: Int = 0,
    val perfectRounds: Int = 0,
    val noHintMasterRounds: Int = 0,
    val completedPackIds: Set<String> = emptySet(),
    val unlockedBadgeIds: Set<String> = emptySet(),
) {
    val lifetimeAccuracyPercent: Int
        get() = if (totalQuestionsAnswered == 0) {
            0
        } else {
            (totalCorrectAnswers * 100) / totalQuestionsAnswered
        }

    val coreNetworksCompletedCount: Int
        get() = CORE_NETWORK_IDS.count { it in completedPackIds }

    val unlockedBadgesCount: Int
        get() = unlockedBadgeIds.size

    companion object {
        val CORE_NETWORK_IDS: Set<String> = setOf(
            PbsKidsPack.PACK_ID,
            DisneyMoviesPack.PACK_ID,
            NetflixKidsPack.PACK_ID,
            AmazonKidsPack.PACK_ID,
        )
    }
}

object BadgeCatalog {
    val allBadges: List<AchievementBadge> = listOf(
        AchievementBadge(
            id = "badge_rookie_explorer",
            title = "Rookie Explorer",
            description = "Finish your very first 10-question round.",
            icon = BadgeIconType.ROCKET,
            tier = BadgeTier.BRONZE,
            progressLabel = { "${it.roundsCompleted.coerceAtMost(1)} / 1 round" },
            progressFraction = { (it.roundsCompleted / 1f).coerceIn(0f, 1f) },
            isQualified = { it.roundsCompleted >= 1 },
        ),
        AchievementBadge(
            id = "badge_quiz_cadet",
            title = "Quiz Cadet",
            description = "Complete 5 full rounds.",
            icon = BadgeIconType.COMPASS,
            tier = BadgeTier.BRONZE,
            progressLabel = { "${it.roundsCompleted.coerceAtMost(5)} / 5 rounds" },
            progressFraction = { (it.roundsCompleted / 5f).coerceIn(0f, 1f) },
            isQualified = { it.roundsCompleted >= 5 },
        ),
        AchievementBadge(
            id = "badge_trivia_captain",
            title = "Trivia Captain",
            description = "Complete 15 full rounds.",
            icon = BadgeIconType.SHIELD,
            tier = BadgeTier.SILVER,
            progressLabel = { "${it.roundsCompleted.coerceAtMost(15)} / 15 rounds" },
            progressFraction = { (it.roundsCompleted / 15f).coerceIn(0f, 1f) },
            isQualified = { it.roundsCompleted >= 15 },
        ),
        AchievementBadge(
            id = "badge_arcade_legend",
            title = "Arcade Legend",
            description = "Complete 30 full rounds!",
            icon = BadgeIconType.TROPHY,
            tier = BadgeTier.LEGENDARY,
            progressLabel = { "${it.roundsCompleted.coerceAtMost(30)} / 30 rounds" },
            progressFraction = { (it.roundsCompleted / 30f).coerceIn(0f, 1f) },
            isQualified = { it.roundsCompleted >= 30 },
        ),
        AchievementBadge(
            id = "badge_combo_blaster",
            title = "Combo Blaster",
            description = "Get 5 characters right in a row.",
            icon = BadgeIconType.FIRE,
            tier = BadgeTier.BRONZE,
            progressLabel = { "${it.bestStreakEver.coerceAtMost(5)} / 5 streak" },
            progressFraction = { (it.bestStreakEver / 5f).coerceIn(0f, 1f) },
            isQualified = { it.bestStreakEver >= 5 },
        ),
        AchievementBadge(
            id = "badge_turbo_streak",
            title = "Unstoppable Turbo",
            description = "Nail a 10-in-a-row streak!",
            icon = BadgeIconType.BOLT,
            tier = BadgeTier.GOLD,
            progressLabel = { "${it.bestStreakEver.coerceAtMost(10)} / 10 streak" },
            progressFraction = { (it.bestStreakEver / 10f).coerceIn(0f, 1f) },
            isQualified = { it.bestStreakEver >= 10 },
        ),
        AchievementBadge(
            id = "badge_flawless_ten",
            title = "Flawless 10/10",
            description = "Score a perfect 10 out of 10 in a round.",
            icon = BadgeIconType.CROWN,
            tier = BadgeTier.GOLD,
            progressLabel = { "${it.perfectRounds.coerceAtMost(1)} / 1 perfect" },
            progressFraction = { (it.perfectRounds / 1f).coerceIn(0f, 1f) },
            isQualified = { it.perfectRounds >= 1 },
        ),
        AchievementBadge(
            id = "badge_hat_trick_hero",
            title = "Hat Trick Hero",
            description = "Score 3 perfect 10/10 rounds.",
            icon = BadgeIconType.MEDAL,
            tier = BadgeTier.LEGENDARY,
            progressLabel = { "${it.perfectRounds.coerceAtMost(3)} / 3 perfect" },
            progressFraction = { (it.perfectRounds / 3f).coerceIn(0f, 1f) },
            isQualified = { it.perfectRounds >= 3 },
        ),
        AchievementBadge(
            id = "badge_sharpshooter",
            title = "Sharpshooter",
            description = "Hold 80%+ overall accuracy after 3+ rounds.",
            icon = BadgeIconType.TARGET,
            tier = BadgeTier.SILVER,
            progressLabel = {
                if (it.roundsCompleted < 3) {
                    "${it.roundsCompleted} / 3 rounds (${it.lifetimeAccuracyPercent}%)"
                } else {
                    "${it.lifetimeAccuracyPercent}% / 80% accuracy"
                }
            },
            progressFraction = {
                val roundsFactor = (it.roundsCompleted / 3f).coerceIn(0f, 1f)
                val accFactor = (it.lifetimeAccuracyPercent / 80f).coerceIn(0f, 1f)
                (roundsFactor * 0.4f + accFactor * 0.6f).coerceIn(0f, 1f)
            },
            isQualified = { it.roundsCompleted >= 3 && it.lifetimeAccuracyPercent >= 80 },
        ),
        AchievementBadge(
            id = "badge_solo_detective",
            title = "Solo Detective",
            description = "Score 8+ out of 10 without using any hints.",
            icon = BadgeIconType.BRAIN,
            tier = BadgeTier.SILVER,
            progressLabel = { "${it.noHintMasterRounds.coerceAtMost(1)} / 1 no-hint round" },
            progressFraction = { (it.noHintMasterRounds / 1f).coerceIn(0f, 1f) },
            isQualified = { it.noHintMasterRounds >= 1 },
        ),
        AchievementBadge(
            id = "badge_channel_surfer",
            title = "Channel Surfer",
            description = "Complete a round in all 4 networks.",
            icon = BadgeIconType.GLOBE,
            tier = BadgeTier.GOLD,
            progressLabel = { "${it.coreNetworksCompletedCount} / 4 networks" },
            progressFraction = { (it.coreNetworksCompletedCount / 4f).coerceIn(0f, 1f) },
            isQualified = { it.coreNetworksCompletedCount >= 4 },
        ),
        AchievementBadge(
            id = "badge_century_club",
            title = "Century Club",
            description = "Guess 100 characters right overall!",
            icon = BadgeIconType.SPARKLE,
            tier = BadgeTier.LEGENDARY,
            progressLabel = { "${it.totalCorrectAnswers.coerceAtMost(100)} / 100 right" },
            progressFraction = { (it.totalCorrectAnswers / 100f).coerceIn(0f, 1f) },
            isQualified = { it.totalCorrectAnswers >= 100 },
        ),
    )

    fun evaluateUpdatedProgress(
        current: PlayerProgress,
        packId: String,
        score: Int,
        questionCount: Int,
        bestStreakInRound: Int,
        hintsUsedInRound: Int,
    ): Pair<PlayerProgress, List<AchievementBadge>> {
        val updatedBase = current.copy(
            roundsCompleted = current.roundsCompleted + 1,
            totalQuestionsAnswered = current.totalQuestionsAnswered + questionCount,
            totalCorrectAnswers = current.totalCorrectAnswers + score,
            bestStreakEver = maxOf(current.bestStreakEver, bestStreakInRound),
            perfectRounds = current.perfectRounds + if (questionCount > 0 && score == questionCount) 1 else 0,
            noHintMasterRounds = current.noHintMasterRounds + if (hintsUsedInRound == 0 && score >= 8) 1 else 0,
            completedPackIds = current.completedPackIds + packId,
        )

        val newlyUnlocked = allBadges.filter { badge ->
            badge.id !in current.unlockedBadgeIds && badge.isQualified(updatedBase)
        }
        val finalProgress = updatedBase.copy(
            unlockedBadgeIds = current.unlockedBadgeIds + newlyUnlocked.map { it.id },
        )
        return finalProgress to newlyUnlocked
    }
}

interface PlayerProgressRepository {
    val progressFlow: Flow<PlayerProgress>
    suspend fun recordCompletedRound(
        packId: String,
        score: Int,
        questionCount: Int,
        bestStreakInRound: Int,
        hintsUsedInRound: Int,
    ): Pair<PlayerProgress, List<AchievementBadge>>
}

class DataStorePlayerProgressRepository(
    context: Context,
) : PlayerProgressRepository {

    private val dataStore = context.applicationContext.playerProgressDataStore

    private object Keys {
        val ROUNDS_COMPLETED = intPreferencesKey("rounds_completed")
        val TOTAL_QUESTIONS = intPreferencesKey("total_questions_answered")
        val TOTAL_CORRECT = intPreferencesKey("total_correct_answers")
        val BEST_STREAK = intPreferencesKey("best_streak_ever")
        val PERFECT_ROUNDS = intPreferencesKey("perfect_rounds")
        val NO_HINT_ROUNDS = intPreferencesKey("no_hint_master_rounds")
        val COMPLETED_PACKS = stringSetPreferencesKey("completed_pack_ids")
        val UNLOCKED_BADGES = stringSetPreferencesKey("unlocked_badge_ids")
    }

    override val progressFlow: Flow<PlayerProgress> = dataStore.data.map { prefs ->
        prefs.toPlayerProgress()
    }

    override suspend fun recordCompletedRound(
        packId: String,
        score: Int,
        questionCount: Int,
        bestStreakInRound: Int,
        hintsUsedInRound: Int,
    ): Pair<PlayerProgress, List<AchievementBadge>> {
        var resultProgress = PlayerProgress()
        var newlyUnlocked: List<AchievementBadge> = emptyList()

        dataStore.edit { prefs ->
            val current = prefs.toPlayerProgress()
            val (updated, unlocked) = BadgeCatalog.evaluateUpdatedProgress(
                current = current,
                packId = packId,
                score = score,
                questionCount = questionCount,
                bestStreakInRound = bestStreakInRound,
                hintsUsedInRound = hintsUsedInRound,
            )
            prefs[Keys.ROUNDS_COMPLETED] = updated.roundsCompleted
            prefs[Keys.TOTAL_QUESTIONS] = updated.totalQuestionsAnswered
            prefs[Keys.TOTAL_CORRECT] = updated.totalCorrectAnswers
            prefs[Keys.BEST_STREAK] = updated.bestStreakEver
            prefs[Keys.PERFECT_ROUNDS] = updated.perfectRounds
            prefs[Keys.NO_HINT_ROUNDS] = updated.noHintMasterRounds
            prefs[Keys.COMPLETED_PACKS] = updated.completedPackIds
            prefs[Keys.UNLOCKED_BADGES] = updated.unlockedBadgeIds
            resultProgress = updated
            newlyUnlocked = unlocked
        }

        return resultProgress to newlyUnlocked
    }

    private fun Preferences.toPlayerProgress(): PlayerProgress {
        return PlayerProgress(
            roundsCompleted = this[Keys.ROUNDS_COMPLETED] ?: 0,
            totalQuestionsAnswered = this[Keys.TOTAL_QUESTIONS] ?: 0,
            totalCorrectAnswers = this[Keys.TOTAL_CORRECT] ?: 0,
            bestStreakEver = this[Keys.BEST_STREAK] ?: 0,
            perfectRounds = this[Keys.PERFECT_ROUNDS] ?: 0,
            noHintMasterRounds = this[Keys.NO_HINT_ROUNDS] ?: 0,
            completedPackIds = this[Keys.COMPLETED_PACKS] ?: emptySet(),
            unlockedBadgeIds = this[Keys.UNLOCKED_BADGES] ?: emptySet(),
        )
    }
}
