package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AchievementBadge
import com.example.data.BadgeCatalog
import com.example.data.BadgeIconType
import com.example.data.BadgeTier
import com.example.data.PlayerProgress
import com.example.ui.theme.LocalGamePalette

fun badgeIconVector(iconType: BadgeIconType): ImageVector = when (iconType) {
    BadgeIconType.ROCKET -> Icons.Rounded.RocketLaunch
    BadgeIconType.COMPASS -> Icons.Rounded.Explore
    BadgeIconType.SHIELD -> Icons.Rounded.Shield
    BadgeIconType.TROPHY -> Icons.Rounded.EmojiEvents
    BadgeIconType.FIRE -> Icons.Rounded.LocalFireDepartment
    BadgeIconType.BOLT -> Icons.Rounded.Bolt
    BadgeIconType.CROWN -> Icons.Rounded.WorkspacePremium
    BadgeIconType.MEDAL -> Icons.Rounded.MilitaryTech
    BadgeIconType.TARGET -> Icons.Rounded.GpsFixed
    BadgeIconType.BRAIN -> Icons.Rounded.Psychology
    BadgeIconType.GLOBE -> Icons.Rounded.Public
    BadgeIconType.SPARKLE -> Icons.Rounded.AutoAwesome
}

@Composable
fun badgeTierColor(tier: BadgeTier): Color {
    val palette = LocalGamePalette.current
    return when (tier) {
        BadgeTier.BRONZE -> Color(0xFFCD7F32)
        BadgeTier.SILVER -> palette.amazonAccent
        BadgeTier.GOLD -> palette.gold
        BadgeTier.LEGENDARY -> palette.netflixAccent
    }
}

@Composable
fun PlayerStatsSummaryCard(
    progress: PlayerProgress,
    onOpenBadges: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val palette = LocalGamePalette.current
    val accuracyText = if (progress.totalQuestionsAnswered == 0) {
        "—"
    } else {
        "${progress.lifetimeAccuracyPercent}%"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("player_stats_card"),
        shape = RoundedCornerShape(if (compact) 20.dp else 24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, palette.gold.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 14.dp else 18.dp, vertical = if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.goldContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = stringResource(R.string.cd_trophy_icon),
                            tint = palette.gold,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.stats_card_title),
                        style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = onOpenBadges,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_trophy_room_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.gold,
                        contentColor = Color.Black,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.stats_view_badges_cta),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MiniRecordTile(
                    value = progress.roundsCompleted.toString(),
                    label = stringResource(R.string.stats_rounds_label),
                    modifier = Modifier.weight(1f),
                    compact = compact,
                )
                MiniRecordTile(
                    value = accuracyText,
                    label = stringResource(R.string.stats_accuracy_label),
                    modifier = Modifier.weight(1f),
                    compact = compact,
                )
                MiniRecordTile(
                    value = "${progress.unlockedBadgesCount}/${BadgeCatalog.allBadges.size}",
                    label = stringResource(R.string.stats_badges_label),
                    modifier = Modifier.weight(1f),
                    compact = compact,
                )
            }
        }
    }
}

@Composable
private fun MiniRecordTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = if (compact) 8.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun NewBadgesCelebrationCard(
    badges: List<AchievementBadge>,
    onViewTrophyRoom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGamePalette.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("results_new_badges_card"),
        shape = RoundedCornerShape(22.dp),
        color = palette.goldContainer,
        border = BorderStroke(2.dp, palette.gold),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = palette.gold,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = stringResource(
                        if (badges.size == 1) {
                            R.string.results_new_badge_heading
                        } else {
                            R.string.results_new_badges_heading
                        },
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            badges.forEach { badge ->
                val tierColor = badgeTierColor(badge.tier)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, tierColor.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(tierColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = badgeIconVector(badge.icon),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = badge.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = badge.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onViewTrophyRoom,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("results_view_trophy_room_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.gold,
                    contentColor = Color.Black,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.results_view_badges),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun BadgesScreen(
    progress: PlayerProgress,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }
    val palette = LocalGamePalette.current
    val allBadges = BadgeCatalog.allBadges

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
            val columns = when {
                maxWidth >= 820.dp -> 3
                maxWidth >= 520.dp -> 2
                else -> 1
            }
            val badgeRows = allBadges.chunked(columns)

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1040.dp),
                contentPadding = PaddingValues(
                    horizontal = 20.dp,
                    vertical = if (isCompactHeight) 10.dp else 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 12.dp else 16.dp),
            ) {
                item(key = "top_bar") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("badges_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.badges_back_cd),
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Text(
                            text = stringResource(R.string.badges_screen_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.goldContainer,
                        ) {
                            Text(
                                text = "${progress.unlockedBadgesCount} / ${allBadges.size}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                item(key = "overview_card") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, palette.gold.copy(alpha = 0.5f)),
                        shadowElevation = 2.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(if (isCompactHeight) 14.dp else 18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.badges_unlocked_summary_format,
                                    progress.unlockedBadgesCount,
                                    allBadges.size,
                                ),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(
                                    R.string.badges_lifetime_summary_format,
                                    progress.roundsCompleted,
                                    progress.lifetimeAccuracyPercent,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                MiniRecordTile(
                                    value = progress.roundsCompleted.toString(),
                                    label = stringResource(R.string.stats_rounds_label),
                                    modifier = Modifier.weight(1f),
                                    compact = isCompactHeight,
                                )
                                MiniRecordTile(
                                    value = if (progress.totalQuestionsAnswered == 0) "—" else "${progress.lifetimeAccuracyPercent}%",
                                    label = stringResource(R.string.stats_accuracy_label),
                                    modifier = Modifier.weight(1f),
                                    compact = isCompactHeight,
                                )
                                MiniRecordTile(
                                    value = progress.bestStreakEver.toString(),
                                    label = stringResource(R.string.stats_best_streak_label),
                                    modifier = Modifier.weight(1f),
                                    compact = isCompactHeight,
                                )
                            }
                        }
                    }
                }

                items(badgeRows) { rowBadges ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        rowBadges.forEach { badge ->
                            BadgeTrophyCard(
                                badge = badge,
                                progress = progress,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(columns - rowBadges.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeTrophyCard(
    badge: AchievementBadge,
    progress: PlayerProgress,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGamePalette.current
    val isUnlocked = badge.id in progress.unlockedBadgeIds
    val tierColor = badgeTierColor(badge.tier)
    val fraction = if (isUnlocked) 1f else badge.progressFraction(progress)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("badge_card_${badge.id}"),
        shape = RoundedCornerShape(20.dp),
        color = if (isUnlocked) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = if (isUnlocked) 1.75.dp else 1.dp,
            color = if (isUnlocked) tierColor.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        shadowElevation = if (isUnlocked) 3.dp else 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (isUnlocked) tierColor else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isUnlocked) badgeIconVector(badge.icon) else Icons.Rounded.Lock,
                        contentDescription = badge.title,
                        tint = if (isUnlocked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = badge.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (isUnlocked) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = palette.correct,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = if (isUnlocked) {
                                stringResource(R.string.badges_status_unlocked)
                            } else {
                                stringResource(R.string.badges_status_locked)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUnlocked) palette.correct else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Start,
                        )
                    }
                }
            }

            Text(
                text = badge.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (isUnlocked) tierColor else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                )
                Text(
                    text = badge.progressLabel(progress),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
