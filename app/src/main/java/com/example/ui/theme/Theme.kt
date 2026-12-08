package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.AppVisualTheme

val LocalAppVisualTheme = staticCompositionLocalOf { AppVisualTheme.CYBER_CORE }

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
    tertiaryContainer = Color(0xFF451A03),
    onTertiaryContainer = WarmGoldContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutline
)

private val CyberCoreColorScheme = darkColorScheme(
    primary = CyberCyanPrimary,
    onPrimary = CyberOnCyan,
    primaryContainer = CyberCyanContainer,
    onPrimaryContainer = CyberTextPrimary,
    secondary = CyberEmeraldSecondary,
    onSecondary = CyberOnCyan,
    secondaryContainer = CyberEmeraldContainer,
    onSecondaryContainer = Color(0xFFDCFCE7),
    tertiary = CyberAmberTertiary,
    onTertiary = CyberOnCyan,
    tertiaryContainer = CyberAmberContainer,
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = CyberObsidianBg,
    onBackground = CyberTextPrimary,
    surface = CyberHudSurface,
    onSurface = CyberTextPrimary,
    surfaceVariant = CyberHudElevated,
    onSurfaceVariant = CyberTextSecondary,
    outline = CyberOutline,
    outlineVariant = CyberOutlineSubtle,
    error = CyberTerminateRed,
    onError = Color.White,
    errorContainer = CyberTerminateDark,
    onErrorContainer = Color(0xFFFEE2E2)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MeriGrowthTeamTheme(
    visualTheme: AppVisualTheme = AppVisualTheme.CYBER_CORE,
    content: @Composable () -> Unit
) {
    val colorScheme = when (visualTheme) {
        AppVisualTheme.CYBER_CORE -> CyberCoreColorScheme
        AppVisualTheme.CLASSIC_JADE -> LightColorScheme
        AppVisualTheme.NIGHT_STUDY -> DarkColorScheme
    }

    CompositionLocalProvider(LocalAppVisualTheme provides visualTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
