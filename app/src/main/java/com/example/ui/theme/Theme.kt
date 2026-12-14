package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class LaLunaBrandColors(
    val flameOrange: Color = FlameOrange,
    val flameBright: Color = FlameOrangeBright,
    val herbGreen: Color = HerbGreen,
    val herbVibrant: Color = HerbGreenVibrant,
    val herbBright: Color = HerbGreenBright,
    val amberGold: Color = AmberGold,
    val amberSoft: Color = AmberGoldSoft,
    val espressoDeep: Color = EspressoCanvas,
    val charredWood: Color = CharredWoodContainer,
    val charredWoodElevated: Color = CharredWoodElevated,
    val warmIvory: Color = WarmIvory,
    val latteMuted: Color = LatteMuted,
    val subtleOutline: Color = EspressoOutlineSubtle
)

val LocalLaLunaBrandColors = staticCompositionLocalOf { LaLunaBrandColors() }

private val LaLunaDarkColorScheme = darkColorScheme(
    primary = FlameOrange,
    onPrimary = WarmIvory,
    primaryContainer = FlameContainerDark,
    onPrimaryContainer = FlameOrangeBright,
    secondary = AmberGold,
    onSecondary = EspressoCanvas,
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = AmberGoldSoft,
    tertiary = HerbGreenVibrant,
    onTertiary = WarmIvory,
    tertiaryContainer = HerbContainerDark,
    onTertiaryContainer = HerbGreenBright,
    background = EspressoCanvas,
    onBackground = WarmIvory,
    surface = EspressoSurface,
    onSurface = WarmIvory,
    surfaceVariant = CharredWoodContainer,
    onSurfaceVariant = LatteMuted,
    surfaceContainerLowest = EspressoCanvas,
    surfaceContainerLow = EspressoSurface,
    surfaceContainer = CharredWoodContainer,
    surfaceContainerHigh = CharredWoodElevated,
    surfaceContainerHighest = CharredWoodHigh,
    outline = EspressoOutline,
    outlineVariant = EspressoOutlineSubtle,
    error = ErrorCrimson,
    onError = EspressoCanvas,
    errorContainer = ErrorContainerDark,
    onErrorContainer = WarmIvory
)

private val LaLunaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LaLunaStudioTheme(
    content: @Composable () -> Unit
) {
    val brandColors = LaLunaBrandColors()
    CompositionLocalProvider(LocalLaLunaBrandColors provides brandColors) {
        MaterialTheme(
            colorScheme = LaLunaDarkColorScheme,
            typography = LaLunaTypography,
            shapes = LaLunaShapes,
            content = content
        )
    }
}
