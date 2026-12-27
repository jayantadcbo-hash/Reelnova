package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ReelNovaColorScheme = lightColorScheme(
    primary = ElectricCoral,
    onPrimary = OnAccentText,
    primaryContainer = StudioSurfaceHigh,
    onPrimaryContainer = TextPrimary,
    secondary = StudioViolet,
    onSecondary = OnAccentText,
    secondaryContainer = StudioSurface,
    onSecondaryContainer = TextPrimary,
    tertiary = CyberMint,
    onTertiary = OnAccentText,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = StudioOutline,
    outlineVariant = StudioOutlineSubtle,
    error = StudioError,
    onError = OnAccentText,
)

private val ReelNovaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ReelNovaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ReelNovaColorScheme,
        typography = AppTypography,
        shapes = ReelNovaShapes,
        content = content,
    )
}
