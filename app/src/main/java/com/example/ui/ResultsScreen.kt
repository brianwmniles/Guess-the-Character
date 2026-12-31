package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AnsweredRecord
import com.example.data.CharacterImageResolver
import com.example.ui.components.CharacterMiniAvatar
import com.example.ui.components.accentColorFor
import com.example.ui.theme.LocalGamePalette

@Composable
fun ResultsScreen(
    uiState: TriviaUiState,
    onPlayAgain: () -> Unit,
    onSwitchNetwork: () -> Unit,
    onOpenBadges: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onSwitchNetwork() }

    val accent = accentColorFor(uiState.activePackAccent)
    var revealStars by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealStars = true }

    val headingRes = when {
        uiState.accuracyPercent >= 90 -> R.string.results_heading_perfect
        uiState.accuracyPercent >= 70 -> R.string.results_heading_great
        uiState.accuracyPercent >= 40 -> R.string.results_heading_good
        else -> R.string.results_heading_keep_trying
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val isCompactHeight = maxHeight < 480.dp
            val isTwoPane = maxWidth >= 680.dp

            if (isTwoPane) {
                val leftScroll = rememberScrollState()
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1040.dp)
                        .padding(
                            horizontal = if (isCompactHeight) 16.dp else 20.dp,
                            vertical = if (isCompactHeight) 10.dp else 18.dp,
                        ),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(leftScroll),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CelebrationHeroCard(
                            uiState = uiState,
                            headingRes = headingRes,
                            accent = accent,
                            revealStars = revealStars,
                            compact = isCompactHeight,
                        )
                        if (uiState.newlyUnlockedBadges.isNotEmpty()) {
                            NewBadgesCelebrationCard(
                                badges = uiState.newlyUnlockedBadges,
                                onViewTrophyRoom = onOpenBadges,
                            )
                        }
                        ResultsActionButtons(
                            accent = accent,
                            onPlayAgain = onPlayAgain,
                            onSwitchNetwork = onSwitchNetwork,
                        )
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item(key = "recap_heading") {
                            Text(
                                text = stringResource(R.string.results_review_heading),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        items(uiState.history, key = { it.question.entry.id }) { record ->
                            RecapRow(record = record)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item(key = "celebration_card") {
                        CelebrationHeroCard(
                            uiState = uiState,
                            headingRes = headingRes,
                            accent = accent,
                            revealStars = revealStars,
                            compact = false,
                        )
                    }

                    if (uiState.newlyUnlockedBadges.isNotEmpty()) {
                        item(key = "new_badges") {
                            NewBadgesCelebrationCard(
                                badges = uiState.newlyUnlockedBadges,
                                onViewTrophyRoom = onOpenBadges,
                            )
                        }
                    }

                    item(key = "actions") {
                        ResultsActionButtons(
                            accent = accent,
                            onPlayAgain = onPlayAgain,
                            onSwitchNetwork = onSwitchNetwork,
                        )
                    }

                    item(key = "recap_heading") {
                        Text(
                            text = stringResource(R.string.results_review_heading),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }

                    items(uiState.history, key = { it.question.entry.id }) { record ->
                        RecapRow(record = record)
                    }
                }
            }
        }
    }
}

@Composable
private fun CelebrationHeroCard(
    uiState: TriviaUiState,
    headingRes: Int,
    accent: Color,
    revealStars: Boolean,
    compact: Boolean,
) {
    val palette = LocalGamePalette.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (compact) 22.dp else 28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 16.dp else 20.dp, vertical = if (compact) 16.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = accent.copy(alpha = 0.14f),
            ) {
                Text(
                    text = uiState.activePackName,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(3) { starIdx ->
                    val earned = starIdx < uiState.earnedStars
                    val scale by animateFloatAsState(
                        targetValue = if (revealStars) 1f else 0.4f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow,
                        ),
                        label = "star_$starIdx",
                    )
                    val bigStar = if (compact) 44.dp else 56.dp
                    val smallStar = if (compact) 36.dp else 44.dp
                    Icon(
                        imageVector = if (earned) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = stringResource(
                            if (earned) R.string.cd_star_earned else R.string.cd_star_unearned,
                        ),
                        tint = if (earned) palette.gold else MaterialTheme.colorScheme.outline,
                        modifier = Modifier
                            .size(if (starIdx == 1) bigStar else smallStar)
                            .scale(scale),
                    )
                }
            }

            Text(
                text = stringResource(headingRes),
                style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("results_heading"),
            )

            Text(
                text = stringResource(
                    R.string.results_score_summary_format,
                    uiState.score,
                    uiState.questions.size,
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatPill(
                    value = "${uiState.accuracyPercent}%",
                    label = stringResource(R.string.results_stat_accuracy),
                    modifier = Modifier.weight(1f),
                )
                StatPill(
                    value = uiState.bestStreak.toString(),
                    label = stringResource(R.string.results_stat_best_streak),
                    modifier = Modifier.weight(1f),
                )
                StatPill(
                    value = uiState.hintsUsed.toString(),
                    label = stringResource(R.string.results_stat_hints_used),
                    modifier = Modifier.weight(1f),
                )
            }

            if (uiState.playerProgress.roundsCompleted > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = stringResource(
                            R.string.results_lifetime_line_format,
                            uiState.playerProgress.roundsCompleted,
                            uiState.playerProgress.lifetimeAccuracyPercent,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultsActionButtons(
    accent: Color,
    onPlayAgain: () -> Unit,
    onSwitchNetwork: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onPlayAgain,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("results_play_again_button"),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = Color.White,
            ),
        ) {
            Icon(
                imageVector = Icons.Rounded.Replay,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.results_play_again),
                style = MaterialTheme.typography.titleMedium,
            )
        }

        OutlinedButton(
            onClick = onSwitchNetwork,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("results_switch_network_button"),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        ) {
            Icon(
                imageVector = Icons.Rounded.GridView,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.results_switch_network),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun StatPill(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun RecapRow(
    record: AnsweredRecord,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGamePalette.current
    val statusColor = if (record.isCorrect) palette.correct else palette.wrong
    val cachedImageUrl = CharacterImageResolver.getCachedUrl(record.question.entry.id)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.3f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CharacterMiniAvatar(
                characterName = record.question.entry.name,
                imageUrl = cachedImageUrl,
                accentColor = statusColor,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = record.question.entry.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${record.question.entry.sourceTitle} • ${record.question.networkName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = if (record.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                contentDescription = stringResource(
                    if (record.isCorrect) R.string.cd_correct_icon else R.string.cd_wrong_icon,
                ),
                tint = statusColor,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}
