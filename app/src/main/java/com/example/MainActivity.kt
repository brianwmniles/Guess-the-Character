package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.ClueSpeechReader
import com.example.audio.GameSoundEffects
import com.example.audio.configureAppCheck
import com.example.data.DataStorePlayerProgressRepository
import com.example.ui.BadgesScreen
import com.example.ui.HomeScreen
import com.example.ui.QuizScreen
import com.example.ui.ResultsScreen
import com.example.ui.TriviaScreen
import com.example.ui.TriviaViewModel
import com.example.ui.TriviaViewModelFactory
import com.example.ui.theme.GuessCharactersTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            GuessCharactersTheme {
                GuessCharactersApp()
            }
        }
    }
}

@Composable
fun GuessCharactersApp() {
    val context = LocalContext.current
    val progressRepository = remember(context) {
        DataStorePlayerProgressRepository(context.applicationContext)
    }
    val viewModel: TriviaViewModel = viewModel(
        factory = remember(progressRepository) { TriviaViewModelFactory(progressRepository) },
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val speechReader = remember(context) { ClueSpeechReader(context) }
    val soundEffects = remember { GameSoundEffects() }
    val speechState by speechReader.state.collectAsStateWithLifecycle()

    DisposableEffect(speechReader, soundEffects) {
        onDispose {
            speechReader.shutdown()
            soundEffects.release()
        }
    }

    LaunchedEffect(uiState.screen) {
        if (uiState.screen != TriviaScreen.Playing) {
            speechReader.stop()
        }
    }

    Crossfade(
        targetState = uiState.screen,
        modifier = Modifier.fillMaxSize(),
        label = "screen_crossfade",
    ) { screen ->
        when (screen) {
            TriviaScreen.Home -> HomeScreen(
                uiState = uiState,
                onStartNetwork = viewModel::startRound,
                onOpenBadges = viewModel::openBadges,
            )
            TriviaScreen.Badges -> BadgesScreen(
                progress = uiState.playerProgress,
                onBack = viewModel::closeBadges,
            )
            TriviaScreen.Playing -> QuizScreen(
                uiState = uiState,
                speechState = speechState,
                onSpeakClue = { text, force -> speechReader.speak(text, forceEvenIfMuted = force) },
                onPrefetchClue = speechReader::prefetch,
                onStopSpeech = speechReader::stop,
                onToggleMute = speechReader::toggleMuted,
                onPlayCorrectSound = soundEffects::playCorrectBell,
                onPlayIncorrectSound = soundEffects::playIncorrectThud,
                onSelectOption = viewModel::selectOption,
                onRevealHint = viewModel::revealHint,
                onNextQuestion = viewModel::nextQuestion,
                onRequestExit = viewModel::requestExitRound,
                onDismissExitDialog = viewModel::dismissExitDialog,
                onConfirmExit = {
                    speechReader.stop()
                    viewModel.confirmExitToHome()
                },
            )
            TriviaScreen.Results -> ResultsScreen(
                uiState = uiState,
                onPlayAgain = viewModel::playAgain,
                onSwitchNetwork = viewModel::confirmExitToHome,
                onOpenBadges = viewModel::openBadges,
            )
        }
    }
}
