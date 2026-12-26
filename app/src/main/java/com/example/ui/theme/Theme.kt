package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ReelNovaColorScheme = darkColorScheme(
    primary = ElectricCoral,
    onPrimary = TextPrimary,
    primaryContainer = ElectricCoralSoft,
    onPrimaryContainer = ElectricCoral,
    secondary = StudioViolet,
    onSecondary = TextPrimary,
    secondaryContainer = StudioVioletSoft,
    onSecondaryContainer = StudioViolet,
    tertiary = CyberMint,
    onTertiary = TextOnAccent,
    tertiaryContainer = CyberMintSoft,
    onTertiaryContainer = CyberMint,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceContainer,
    surfaceContainerHigh = StudioSurfaceHigh,
    surfaceContainerHighest = StudioSurfaceHighest,
    outline = StudioOutline,
    outlineVariant = StudioOutlineSubtle,
    error = StudioRoseError,
    onError = TextOnAccent,
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ReelNovaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ReelNovaColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
