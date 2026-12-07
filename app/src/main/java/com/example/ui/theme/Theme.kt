package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = ForestSecondary,
    onSecondary = OnForestSecondary,
    secondaryContainer = MintSecondaryContainer,
    onSecondaryContainer = OnMintSecondaryContainer,
    tertiary = WarmGoldTertiary,
    onTertiary = OnWarmGoldTertiary,
    tertiaryContainer = WarmGoldContainer,
    onTertiaryContainer = OnWarmGoldContainer,
    background = CrispBackground,
    onBackground = OnCrispSurface,
    surface = PureSurface,
    onSurface = OnCrispSurface,
    surfaceVariant = SoftMintSurfaceVariant,
    onSurfaceVariant = OnSoftMintVariant,
    outline = SoftGreenOutline,
    outlineVariant = SubtleGreenOutline,
    error = ErrorRed,
    errorContainer = ErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkOnEmeraldPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkOnEmeraldContainer,
    secondary = DarkForestSecondary,
    onSecondary = DarkOnEmeraldPrimary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnEmeraldContainer,
    tertiary = WarmGoldContainer,
    onTertiary = OnWarmGoldContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutline
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MeriGrowthTeamTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
