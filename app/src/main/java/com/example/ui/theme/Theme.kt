package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = ForestGreen,
    onPrimary = PureWhite,
    primaryContainer = SoftMint,
    onPrimaryContainer = DeepPine,
    secondary = EarthTerracotta,
    onSecondary = PureWhite,
    secondaryContainer = SoftClay,
    onSecondaryContainer = DeepSoilText,
    tertiary = HarvestGold,
    onTertiary = PureWhite,
    tertiaryContainer = WarmWheat,
    onTertiaryContainer = DeepSoilText,
    background = CreamCanvas,
    onBackground = DeepSoilText,
    surface = PureWhite,
    onSurface = DeepSoilText,
    surfaceVariant = SageSurface,
    onSurfaceVariant = MutedMossText,
    surfaceContainerLow = CreamCanvas,
    surfaceContainer = SageSurface,
    surfaceContainerHigh = SageContainerHigh,
    outline = SageOutline,
    error = AlertRed,
    errorContainer = AlertRedContainer,
)

private val DarkColors = darkColorScheme(
    primary = LightLeaf,
    onPrimary = DeepPine,
    primaryContainer = DarkMintContainer,
    onPrimaryContainer = SoftMint,
    secondary = SoftClay,
    onSecondary = EarthTerracotta,
    secondaryContainer = EarthTerracotta,
    onSecondaryContainer = SoftClay,
    tertiary = LightWheat,
    onTertiary = DarkGoldContainer,
    tertiaryContainer = DarkGoldContainer,
    onTertiaryContainer = WarmWheat,
    background = DarkCanvas,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    surfaceContainerLow = DarkCanvas,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceVariant,
    outline = DarkMutedText,
    error = AlertRedContainer,
    errorContainer = AlertRed,
)

val AgriShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AgriBridgeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AgriTypography,
        shapes = AgriShapes,
        content = content
    )
}
