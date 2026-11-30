package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class RitualPalette(
    val morningGold: Color,
    val afternoonCyan: Color,
    val eveningViolet: Color,
    val vortexGlow: Color,
    val cardBorder: Color,
    val deepBackdrop: Color,
)

val LocalRitualPalette = staticCompositionLocalOf {
    RitualPalette(
        morningGold = ChampagneGold,
        afternoonCyan = EtherCyan,
        eveningViolet = AstralViolet,
        vortexGlow = BurnishedAmber,
        cardBorder = DeepCosmicBorder,
        deepBackdrop = ObsidianMidnight
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = OnGoldDark,
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = ChampagneGold,
    secondary = EtherCyan,
    onSecondary = OnCyanDark,
    secondaryContainer = CyanContainerDark,
    onSecondaryContainer = EtherCyan,
    tertiary = AstralViolet,
    onTertiary = OnVioletDark,
    tertiaryContainer = VioletContainerDark,
    onTertiaryContainer = AstralViolet,
    background = ObsidianMidnight,
    onBackground = WarmIvory,
    surface = MidnightSlate,
    onSurface = WarmIvory,
    surfaceVariant = ElevatedIndigo,
    onSurfaceVariant = SilverMist,
    surfaceContainerLowest = ObsidianMidnight,
    surfaceContainerLow = MidnightSlate,
    surfaceContainer = ElevatedIndigo,
    surfaceContainerHigh = ElevatedIndigo,
    outline = DeepCosmicBorder,
    outlineVariant = DeepCosmicBorder,
    error = RoseCoralError,
    onError = OnGoldDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = RoseCoralError
)

private val LightColorScheme = lightColorScheme(
    primary = AntiqueBronze,
    onPrimary = Color.White,
    primaryContainer = WarmParchment,
    onPrimaryContainer = AntiqueBronze,
    secondary = DeepTeal,
    onSecondary = Color.White,
    tertiary = RoyalPlum,
    onTertiary = Color.White,
    background = AlabasterCanvas,
    onBackground = InkCharcoal,
    surface = SoftSandCard,
    onSurface = InkCharcoal,
    surfaceVariant = WarmParchment,
    onSurfaceVariant = SlateCharcoal,
    outline = SlateCharcoal.copy(alpha = 0.35f)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun Code369Theme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val ritualPalette = if (darkTheme) {
        RitualPalette(
            morningGold = ChampagneGold,
            afternoonCyan = EtherCyan,
            eveningViolet = AstralViolet,
            vortexGlow = BurnishedAmber,
            cardBorder = DeepCosmicBorder,
            deepBackdrop = ObsidianMidnight
        )
    } else {
        RitualPalette(
            morningGold = AntiqueBronze,
            afternoonCyan = DeepTeal,
            eveningViolet = RoyalPlum,
            vortexGlow = AntiqueBronze,
            cardBorder = SlateCharcoal.copy(alpha = 0.25f),
            deepBackdrop = AlabasterCanvas
        )
    }

    CompositionLocalProvider(LocalRitualPalette provides ritualPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
