package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CosmicDarkColorScheme = darkColorScheme(
    primary = CyanFuel,
    onPrimary = DeepSpaceBg,
    primaryContainer = CyanFuelContainer,
    onPrimaryContainer = TextPrimary,
    secondary = SolarOrange,
    onSecondary = TextPrimary,
    secondaryContainer = SolarOrangeContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = StarGold,
    onTertiary = DeepSpaceBg,
    tertiaryContainer = StarGoldContainer,
    onTertiaryContainer = TextPrimary,
    background = DeepSpaceBg,
    onBackground = TextPrimary,
    surface = NebulaSurface,
    onSurface = TextPrimary,
    surfaceVariant = CosmicCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerHigh = CosmicCardElevated,
    outline = CosmicOutline,
    error = CoralAlert,
    onError = DeepSpaceBg
)

private val CosmicShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun PlanetFuelTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CosmicDarkColorScheme,
        typography = Typography,
        shapes = CosmicShapes,
        content = content
    )
}
