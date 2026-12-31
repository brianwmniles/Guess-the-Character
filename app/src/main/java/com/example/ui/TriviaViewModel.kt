package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AchievementBadge
import com.example.data.AnsweredRecord
import com.example.data.BadgeCatalog
import com.example.data.NetworkAccent
import com.example.data.NetworkPack
import com.example.data.PlayerProgress
import com.example.data.PlayerProgressRepository
import com.example.data.QuizQuestion
import com.example.data.TriviaRepository
import com.example.data.UpcomingNetwork
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface TriviaScreen {
    data object Home : TriviaScreen
    data object Badges : TriviaScreen
    data object Playing : TriviaScreen
    data object Results : TriviaScreen
}

data class TriviaUiState(
    val screen: TriviaScreen = TriviaScreen.Home,
    val playablePacks: List<NetworkPack> = emptyList(),
    val upcomingNetworks: List<UpcomingNetwork> = emptyList(),
    val totalCharacterCount: Int = 0,
    val playerProgress: PlayerProgress = PlayerProgress(),
    val newlyUnlockedBadges: List<AchievementBadge> = emptyList(),
    val activePackId: String = "",
    val activePackName: String = "",
    val activePackAccent: NetworkAccent = NetworkAccent.PBS_KIDS,
    val questions: List<QuizQuestion> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val hintRevealed: Boolean = false,
    val score: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val hintsUsed: Int = 0,
    val history: List<AnsweredRecord> = emptyList(),
    val showExitDialog: Boolean = false,
) {
    val currentQuestion: QuizQuestion?
        get() = questions.getOrNull(currentQuestionIndex)

    val isCurrentAnswered: Boolean
        get() = selectedOptionIndex != null

    val isLastQuestion: Boolean
        get() = questions.isNotEmpty() && currentQuestionIndex == questions.lastIndex

    val accuracyPercent: Int
        get() = if (questions.isEmpty()) 0 else (score * 100) / questions.size

    val earnedStars: Int
        get() = when {
            accuracyPercent >= 90 -> 3
            accuracyPercent >= 65 -> 2
            accuracyPercent >= 35 -> 1
            else -> 0
        }
}

private class InMemoryProgressRepository : PlayerProgressRepository {
    private val state = MutableStateFlow(PlayerProgress())
    override val progressFlow: Flow<PlayerProgress> = state.asStateFlow()

    override suspend fun recordCompletedRound(
        packId: String,
        score: Int,
        questionCount: Int,
        bestStreakInRound: Int,
        hintsUsedInRound: Int,
    ): Pair<PlayerProgress, List<AchievementBadge>> {
        val (updated, newlyUnlocked) = BadgeCatalog.evaluateUpdatedProgress(
            current = state.value,
            packId = packId,
            score = score,
            questionCount = questionCount,
            bestStreakInRound = bestStreakInRound,
            hintsUsedInRound = hintsUsedInRound,
        )
        state.value = updated
        return updated to newlyUnlocked
    }
}

class TriviaViewModel(
    private val repository: TriviaRepository = TriviaRepository(),
    private val progressRepository: PlayerProgressRepository = InMemoryProgressRepository(),
) : ViewModel() {

    companion object {
        const val QUESTIONS_PER_ROUND = 10
    }

    private val _uiState = MutableStateFlow(
        TriviaUiState(
            screen = TriviaScreen.Home,
            playablePacks = repository.playablePacks,
            upcomingNetworks = repository.upcomingNetworks,
            totalCharacterCount = repository.totalCharacterCount,
        ),
    )
    val uiState: StateFlow<TriviaUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            progressRepository.progressFlow.collect { savedProgress ->
                _uiState.update { it.copy(playerProgress = savedProgress) }
            }
        }
    }

    fun openBadges() {
        _uiState.update { it.copy(screen = TriviaScreen.Badges) }
    }

    fun closeBadges() {
        _uiState.update { it.copy(screen = TriviaScreen.Home) }
    }

    fun startRound(packId: String) {
        val questions = repository.generateRound(packId = packId, questionCount = QUESTIONS_PER_ROUND)
        _uiState.update { state ->
            state.copy(
                screen = TriviaScreen.Playing,
                newlyUnlockedBadges = emptyList(),
                activePackId = packId,
                activePackName = repository.getPackDisplayName(packId),
                activePackAccent = repository.getPackAccent(packId),
                questions = questions,
                currentQuestionIndex = 0,
                selectedOptionIndex = null,
                hintRevealed = false,
                score = 0,
                currentStreak = 0,
                bestStreak = 0,
                hintsUsed = 0,
                history = emptyList(),
                showExitDialog = false,
            )
        }
    }

    fun selectOption(optionIndex: Int) {
        _uiState.update { state ->
            val question = state.currentQuestion ?: return@update state
            if (state.selectedOptionIndex != null) return@update state
            if (optionIndex !in question.options.indices) return@update state

            val isCorrect = optionIndex == question.correctIndex
            val nextScore = if (isCorrect) state.score + 1 else state.score
            val nextStreak = if (isCorrect) state.currentStreak + 1 else 0
            val nextBestStreak = maxOf(state.bestStreak, nextStreak)
            val record = AnsweredRecord(
                question = question,
                selectedIndex = optionIndex,
                isCorrect = isCorrect,
                usedHint = state.hintRevealed,
            )

            state.copy(
                selectedOptionIndex = optionIndex,
                score = nextScore,
                currentStreak = nextStreak,
                bestStreak = nextBestStreak,
                history = state.history + record,
            )
        }
    }

    fun revealHint() {
        _uiState.update { state ->
            if (state.hintRevealed || state.selectedOptionIndex != null) return@update state
            state.copy(
                hintRevealed = true,
                hintsUsed = state.hintsUsed + 1,
            )
        }
    }

    fun nextQuestion() {
        val snapshot = _uiState.value
        if (snapshot.selectedOptionIndex == null) return

        if (snapshot.currentQuestionIndex >= snapshot.questions.lastIndex) {
            if (snapshot.screen != TriviaScreen.Playing) return
            _uiState.update { it.copy(screen = TriviaScreen.Results) }

            viewModelScope.launch {
                val (updatedProgress, unlockedBadges) = progressRepository.recordCompletedRound(
                    packId = snapshot.activePackId,
                    score = snapshot.score,
                    questionCount = snapshot.questions.size,
                    bestStreakInRound = snapshot.bestStreak,
                    hintsUsedInRound = snapshot.hintsUsed,
                )
                _uiState.update { state ->
                    state.copy(
                        playerProgress = updatedProgress,
                        newlyUnlockedBadges = unlockedBadges,
                    )
                }
            }
        } else {
            _uiState.update { state ->
                state.copy(
                    currentQuestionIndex = state.currentQuestionIndex + 1,
                    selectedOptionIndex = null,
                    hintRevealed = false,
                )
            }
        }
    }

    fun requestExitRound() {
        _uiState.update { state ->
            if (state.history.isEmpty() && state.selectedOptionIndex == null) {
                state.copy(screen = TriviaScreen.Home, showExitDialog = false)
            } else {
                state.copy(showExitDialog = true)
            }
        }
    }

    fun dismissExitDialog() {
        _uiState.update { it.copy(showExitDialog = false) }
    }

    fun confirmExitToHome() {
        _uiState.update {
            it.copy(
                screen = TriviaScreen.Home,
                showExitDialog = false,
            )
        }
    }

    fun playAgain() {
        val packId = _uiState.value.activePackId
        if (packId.isNotEmpty()) {
            startRound(packId)
        }
    }
}

class TriviaViewModelFactory(
    private val progressRepository: PlayerProgressRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return TriviaViewModel(
            repository = TriviaRepository(),
            progressRepository = progressRepository,
        ) as T
    }
}
