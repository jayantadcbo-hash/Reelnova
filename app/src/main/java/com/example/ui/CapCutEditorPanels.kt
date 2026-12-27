package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AspectRatioPreset
import com.example.data.MotionEffect
import com.example.ui.theme.CyberMint
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CapCutEditPanel(
    state: EditorDraftState,
    onSelectRatio: (AspectRatioPreset) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onTrimChange: (Float, Float) -> Unit,
    onRotate90: () -> Unit,
    onToggleFlip: () -> Unit,
    onToggleLetterbox: () -> Unit,
    onExportQualityChange: (String) -> Unit,
) {
    val effDuration = (state.durationSec / state.speed.coerceAtLeast(0.5f)).coerceAtLeast(3f)
    val startSec = state.trimStartFraction * effDuration
    val endSec = state.trimEndFraction * effDuration

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutlineSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Aspect Ratio
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Canvas Ratio", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AspectRatioPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = state.aspectRatio == preset,
                            onClick = { onSelectRatio(preset) },
                            label = { Text("${preset.label} • ${preset.platformHint}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCoral.copy(alpha = 0.22f),
                                selectedLabelColor = TextPrimary
                            ),
                            modifier = Modifier.testTag("ratio_${preset.id}")
                        )
                    }
                }
            }

            // Playback / Template Speed
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Speed", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text(
                        text = formatSpeed(state.speed),
                        style = MaterialTheme.typography.labelLarge,
                        color = CyberMint,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = state.speed,
                    onValueChange = onSpeedChange,
                    valueRange = 0.5f..2.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = CyberMint,
                        activeTrackColor = CyberMint
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                        FilterChip(
                            selected = kotlin.math.abs(state.speed - spd) < 0.05f,
                            onClick = { onSpeedChange(spd) },
                            label = { Text(formatSpeed(spd)) }
                        )
                    }
                }
            }

            // Trim In / Out Range
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Trim Clip", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text(
                        text = String.format(Locale.US, "%.1fs – %.1fs", startSec, endSec),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
                RangeSlider(
                    value = state.trimStartFraction..state.trimEndFraction,
                    onValueChange = { range -> onTrimChange(range.start, range.endInclusive) },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = ElectricCoral,
                        activeTrackColor = ElectricCoral
                    )
                )
            }

            // Transform Row: Rotate / Flip / Letterbox
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRotate90,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("edit_rotate_btn")
                ) {
                    Icon(Icons.Rounded.Rotate90DegreesCw, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${state.rotationDegrees.toInt()}°", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onToggleFlip,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("edit_flip_btn")
                ) {
                    Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (state.flipHorizontal) "Flipped" else "Flip", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onToggleLetterbox,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("edit_letterbox_btn")
                ) {
                    Icon(Icons.Rounded.ViewDay, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Bars", maxLines = 1)
                }
            }

            // Export Quality
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Export Quality", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("1080p", "4K").forEach { q ->
                        FilterChip(
                            selected = state.exportQuality == q,
                            onClick = { onExportQualityChange(q) },
                            label = { Text(q) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CapCutMotionFxPanel(
    state: EditorDraftState,
    onSelectMotionEffect: (MotionEffect) -> Unit,
    onFilmGrainChange: (Float) -> Unit,
    onVignetteChange: (Float) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutlineSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Motion & Beat Effects", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MotionEffect.entries, key = { it.id }) { effect ->
                    val selected = state.motionEffect == effect
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMotionEffect(effect) },
                        label = { Text(effect.label) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(effect.accentColor)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = effect.accentColor.copy(alpha = 0.22f),
                            selectedLabelColor = TextPrimary
                        ),
                        modifier = Modifier.testTag("fx_${effect.id}")
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("35mm Film Grain", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text(
                        "${(state.filmGrain * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioViolet
                    )
                }
                Slider(
                    value = state.filmGrain,
                    onValueChange = onFilmGrainChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = StudioViolet,
                        activeTrackColor = StudioViolet
                    )
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Edge Vignette", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text(
                        "${(state.vignette * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCoral
                    )
                }
                Slider(
                    value = state.vignette,
                    onValueChange = onVignetteChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = ElectricCoral,
                        activeTrackColor = ElectricCoral
                    )
                )
            }
        }
    }
}
