package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class GamePalette(
    val correct: Color,
    val correctContainer: Color,
    val wrong: Color,
    val wrongContainer: Color,
    val gold: Color,
    val goldContainer: Color,
    val pbsAccent: Color,
    val disneyAccent: Color,
    val netflixAccent: Color,
    val amazonAccent: Color,
    val mixAccent: Color,
    val upcomingAccent: Color,
    val scrimDark: Color,
    val scrimLight: Color,
)

private val LightGamePalette = GamePalette(
    correct = FeedbackCorrectLight,
    correctContainer = FeedbackCorrectBgLight,
    wrong = FeedbackWrongLight,
    wrongContainer = FeedbackWrongBgLight,
    gold = StarGold,
    goldContainer = StarGoldSoft,
    pbsAccent = PbsAccent,
    disneyAccent = DisneyAccent,
    netflixAccent = NetflixAccent,
    amazonAccent = AmazonAccent,
    mixAccent = MixAccent,
    upcomingAccent = UpcomingAccent,
    scrimDark = Color(0xCC161233),
    scrimLight = Color(0x33161233),
)

private val DarkGamePalette = GamePalette(
    correct = FeedbackCorrectDark,
    correctContainer = FeedbackCorrectBgDark,
    wrong = FeedbackWrongDark,
    wrongContainer = FeedbackWrongBgDark,
    gold = StarGold,
    goldContainer = StarGoldDarkBg,
    pbsAccent = EmeraldTealDark,
    disneyAccent = RoyalIndigoDark,
    netflixAccent = NetflixAccentDark,
    amazonAccent = AmazonAccentDark,
    mixAccent = CoralPrimaryDark,
    upcomingAccent = StarlightMuted,
    scrimDark = Color(0xDD0B091A),
    scrimLight = Color(0x440B091A),
)

val LocalGamePalette = staticCompositionLocalOf { LightGamePalette }

private val LightColorScheme = lightColorScheme(
    primary = CoralPrimary,
    onPrimary = Color.White,
    primaryContainer = CoralContainer,
    onPrimaryContainer = OnCoralContainer,
    secondary = RoyalIndigo,
    onSecondary = Color.White,
    secondaryContainer = RoyalIndigoContainer,
    onSecondaryContainer = OnRoyalIndigoContainer,
    tertiary = EmeraldTeal,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldTealContainer,
    onTertiaryContainer = OnEmeraldTealContainer,
    background = WarmCream,
    onBackground = DeepStoryInk,
    surface = PureCard,
    onSurface = DeepStoryInk,
    surfaceVariant = SoftPaper,
    onSurfaceVariant = MutedStoryInk,
    outline = WarmOutline,
    outlineVariant = Color(0xFFEEE4D5),
)

private val DarkColorScheme = darkColorScheme(
    primary = CoralPrimaryDark,
    onPrimary = Color(0xFF3E0B02),
    primaryContainer = CoralContainerDark,
    onPrimaryContainer = OnCoralContainerDark,
    secondary = RoyalIndigoDark,
    onSecondary = Color(0xFF0A125C),
    secondaryContainer = RoyalIndigoContainerDark,
    onSecondaryContainer = OnRoyalIndigoContainerDark,
    tertiary = EmeraldTealDark,
    onTertiary = Color(0xFF00382B),
    tertiaryContainer = EmeraldTealContainerDark,
    onTertiaryContainer = OnEmeraldTealContainerDark,
    background = MidnightCanvas,
    onBackground = StarlightInk,
    surface = MidnightSurface,
    onSurface = StarlightInk,
    surfaceVariant = MidnightSurfaceHigh,
    onSurfaceVariant = StarlightMuted,
    outline = MidnightOutline,
    outlineVariant = Color(0xFF2D284D),
)

@Composable
fun GuessCharactersTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val gamePalette = if (darkTheme) DarkGamePalette else LightGamePalette

    CompositionLocalProvider(LocalGamePalette provides gamePalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
