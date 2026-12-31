package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TriviaRepository
import com.example.ui.components.HeroStageBanner
import com.example.ui.components.MixAllNetworksCard
import com.example.ui.components.NetworkPackCard
import com.example.ui.components.UpcomingNetworkCard

@Composable
fun HomeScreen(
    uiState: TriviaUiState,
    onStartNetwork: (String) -> Unit,
    onOpenBadges: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = MaterialTheme.colorScheme.background
    val topTint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
    val bottomTint = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = bgColor,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(bgColor)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(topTint, bgColor.copy(alpha = 0f)),
                            center = Offset(size.width * 0.9f, size.height * 0.08f),
                            radius = size.width * 0.85f,
                        ),
                        center = Offset(size.width * 0.9f, size.height * 0.08f),
                        radius = size.width * 0.85f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(bottomTint, bgColor.copy(alpha = 0f)),
                            center = Offset(size.width * 0.1f, size.height * 0.85f),
                            radius = size.width * 0.75f,
                        ),
                        center = Offset(size.width * 0.1f, size.height * 0.85f),
                        radius = size.width * 0.75f,
                    )
                }
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val isCompactHeight = maxHeight < 480.dp
            val useTwoColumnPacks = maxWidth >= 520.dp
            val useLandscapeTopSplit = maxWidth >= 680.dp

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1040.dp),
                contentPadding = PaddingValues(
                    horizontal = if (isCompactHeight) 16.dp else 20.dp,
                    vertical = if (isCompactHeight) 10.dp else 18.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 12.dp else 18.dp),
            ) {
                if (useLandscapeTopSplit) {
                    item(key = "landscape_header_row") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HeroStageBanner(
                                modifier = Modifier.weight(1.15f),
                                compact = isCompactHeight,
                                maxBannerHeight = if (isCompactHeight) 152.dp else 196.dp,
                            )
                            PlayerStatsSummaryCard(
                                progress = uiState.playerProgress,
                                onOpenBadges = onOpenBadges,
                                compact = isCompactHeight,
                                modifier = Modifier.weight(0.85f),
                            )
                        }
                    }
                } else {
                    item(key = "hero") {
                        HeroStageBanner(
                            maxBannerHeight = if (useTwoColumnPacks) 240.dp else null,
                        )
                    }

                    item(key = "player_stats") {
                        PlayerStatsSummaryCard(
                            progress = uiState.playerProgress,
                            onOpenBadges = onOpenBadges,
                        )
                    }
                }

                item(key = "networks_heading") {
                    Text(
                        text = stringResource(R.string.home_choose_network_heading),
                        style = if (isCompactHeight) {
                            MaterialTheme.typography.titleLarge
                        } else {
                            MaterialTheme.typography.headlineMedium
                        },
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }

                if (useTwoColumnPacks) {
                    val rows = uiState.playablePacks.chunked(2)
                    items(rows) { rowPacks ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            rowPacks.forEach { pack ->
                                NetworkPackCard(
                                    pack = pack,
                                    onPlayClick = { onStartNetwork(pack.id) },
                                    compact = isCompactHeight,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (rowPacks.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(uiState.playablePacks, key = { it.id }) { pack ->
                        NetworkPackCard(
                            pack = pack,
                            onPlayClick = { onStartNetwork(pack.id) },
                        )
                    }
                }

                item(key = "mix_all") {
                    MixAllNetworksCard(
                        totalCharacters = uiState.totalCharacterCount,
                        onPlayClick = { onStartNetwork(TriviaRepository.MIX_ALL_PACK_ID) },
                    )
                }

                if (uiState.upcomingNetworks.isNotEmpty()) {
                    item(key = "upcoming_heading") {
                        Text(
                            text = stringResource(R.string.home_coming_soon_heading),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }

                    items(uiState.upcomingNetworks, key = { it.id }) { upcoming ->
                        UpcomingNetworkCard(network = upcoming)
                    }
                }
            }
        }
    }
}
