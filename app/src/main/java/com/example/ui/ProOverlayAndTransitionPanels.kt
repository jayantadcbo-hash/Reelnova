package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CanvasOverlay
import com.example.data.CaptionStylePreset
import com.example.data.ChromaKeyColor
import com.example.data.ClipTransition
import com.example.data.OverlayAnimation
import com.example.data.OverlayType
import com.example.data.PipMaskShape
import com.example.data.STICKER_PRESETS
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

private val OVERLAY_SWATCHES = listOf(
    0xFFFFFFFF.toInt(),
    0xFF17D4E5.toInt(),
    0xFFFFD54F.toInt(),
    0xFFFF4D79.toInt(),
    0xFF7C5CFF.toInt(),
    0xFF00E676.toInt(),
    0xFF11141A.toInt()
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverlayLayersPanel(
    overlays: List<CanvasOverlay>,
    selectedOverlayId: String?,
    totalDurationSec: Float,
    onAddTextOverlay: () -> Unit,
    onAddStickerOverlay: (String) -> Unit,
    onAddPhotoPipOverlay: () -> Unit,
    onSelectOverlay: (String) -> Unit,
    onDeleteOverlay: (String) -> Unit,
    onUpdateOverlay: (String, (CanvasOverlay) -> CanvasOverlay) -> Unit,
) {
    val selected = overlays.firstOrNull { it.id == selectedOverlayId } ?: overlays.lastOrNull()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutlineSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("overlay_layers_panel")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Overlays (${overlays.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Drag on preview to move",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCoral
                )
            }

            // Add Overlay Action Buttons (+ Text, + Sticker, + Photo PiP)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onAddTextOverlay,
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, ElectricCoral.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_text_overlay_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    ) {
                        Icon(Icons.Rounded.TextFields, contentDescription = null, tint = ElectricCoral, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("+ Text", style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
                Surface(
                    onClick = { onAddStickerOverlay("🔥") },
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, StudioOutlineSubtle),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_sticker_overlay_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    ) {
                        Icon(Icons.Rounded.EmojiEmotions, contentDescription = null, tint = ElectricCoral, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("+ Sticker", style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
                Surface(
                    onClick = onAddPhotoPipOverlay,
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, StudioOutlineSubtle),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_pip_overlay_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = ElectricCoral, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("+ PiP", style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }

            // Quick Sticker Picker Strip
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(STICKER_PRESETS, key = { it }) { sticker ->
                    Surface(
                        onClick = { onAddStickerOverlay(sticker) },
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, StudioOutlineSubtle),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sticker,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // Active Overlay Layers List
            if (overlays.isEmpty()) {
                Text(
                    text = "No overlays yet. Tap + Text, + Sticker, or + PiP to stack unlimited layers on your video!",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(overlays, key = { it.id }) { layer ->
                        val isSelected = layer.id == selected?.id
                        val label = when (layer.type) {
                            OverlayType.TEXT -> layer.text.ifBlank { "Text" }.take(14)
                            OverlayType.STICKER -> layer.text.ifBlank { "Sticker" }
                            OverlayType.PHOTO_PIP -> "Photo PiP"
                        }
                        Surface(
                            onClick = { onSelectOverlay(layer.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) ElectricCoral.copy(alpha = 0.16f) else Color.White,
                            border = BorderStroke(1.dp, if (isSelected) ElectricCoral else StudioOutlineSubtle),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 10.dp, end = 2.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(
                                    onClick = { onDeleteOverlay(layer.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete overlay",
                                        tint = StudioError,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Selected Overlay Controls
            if (selected != null) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(1.dp, StudioOutlineSubtle, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    if (selected.type == OverlayType.TEXT) {
                        OutlinedTextField(
                            value = selected.text,
                            onValueChange = { txt ->
                                onUpdateOverlay(selected.id) { it.copy(text = txt.take(60)) }
                            },
                            label = { Text("Overlay Text") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Text Color Swatches
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OVERLAY_SWATCHES.forEach { argb ->
                                val isColorSelected = selected.colorArgb == argb
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .border(
                                            width = if (isColorSelected) 3.dp else 1.dp,
                                            color = if (isColorSelected) ElectricCoral else StudioOutlineSubtle,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            onUpdateOverlay(selected.id) { it.copy(colorArgb = argb) }
                                        }
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CaptionStylePreset.entries.forEach { style ->
                                FilterChip(
                                    selected = selected.captionStyle == style,
                                    onClick = { onUpdateOverlay(selected.id) { it.copy(captionStyle = style) } },
                                    label = { Text(style.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricCoral.copy(alpha = 0.2f),
                                        selectedLabelColor = TextPrimary
                                    )
                                )
                            }
                        }
                    }

                    if (selected.type == OverlayType.PHOTO_PIP) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Mask Shape", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(PipMaskShape.entries, key = { it.id }) { shape ->
                                    FilterChip(
                                        selected = selected.maskShape == shape,
                                        onClick = { onUpdateOverlay(selected.id) { it.copy(maskShape = shape) } },
                                        label = { Text(shape.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ElectricCoral.copy(alpha = 0.2f),
                                            selectedLabelColor = TextPrimary
                                        ),
                                        modifier = Modifier.testTag("pip_mask_${shape.id}")
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Chroma Key (Remove Screen BG)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(ChromaKeyColor.entries, key = { it.id }) { keyColor ->
                                    FilterChip(
                                        selected = selected.chromaKey == keyColor,
                                        onClick = { onUpdateOverlay(selected.id) { it.copy(chromaKey = keyColor) } },
                                        label = { Text(keyColor.label) },
                                        leadingIcon = if (keyColor != ChromaKeyColor.NONE) {
                                            {
                                                Box(
                                                    modifier = Modifier
                                                        .size(12.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(keyColor.colorArgb))
                                                        .border(1.dp, StudioOutlineSubtle, CircleShape)
                                                )
                                            }
                                        } else null,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ElectricCoral.copy(alpha = 0.2f),
                                            selectedLabelColor = TextPrimary
                                        ),
                                        modifier = Modifier.testTag("pip_chroma_${keyColor.id}")
                                    )
                                }
                            }
                        }

                        if (selected.chromaKey != ChromaKeyColor.NONE) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Key Strength", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Slider(
                                    value = selected.chromaStrength,
                                    onValueChange = { str ->
                                        onUpdateOverlay(selected.id) { it.copy(chromaStrength = str.coerceIn(0.05f, 0.95f)) }
                                    },
                                    valueRange = 0.05f..0.95f,
                                    colors = SliderDefaults.colors(thumbColor = ElectricCoral, activeTrackColor = ElectricCoral),
                                    modifier = Modifier.weight(1f)
                                )
                                Text("${(selected.chromaStrength * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }

                    // Scale Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Size", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Slider(
                            value = selected.scale,
                            onValueChange = { s -> onUpdateOverlay(selected.id) { it.copy(scale = s.coerceIn(0.4f, 2.4f)) } },
                            valueRange = 0.4f..2.4f,
                            colors = SliderDefaults.colors(thumbColor = ElectricCoral, activeTrackColor = ElectricCoral),
                            modifier = Modifier.weight(1f)
                        )
                        Text(String.format(Locale.US, "%.1fx", selected.scale), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }

                    // Opacity Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Opacity", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Slider(
                            value = selected.opacity,
                            onValueChange = { o -> onUpdateOverlay(selected.id) { it.copy(opacity = o.coerceIn(0.1f, 1f)) } },
                            valueRange = 0.1f..1f,
                            colors = SliderDefaults.colors(thumbColor = ElectricCoral, activeTrackColor = ElectricCoral),
                            modifier = Modifier.weight(1f)
                        )
                        Text("${(selected.opacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }

                    // Animation Preset Chips (Keyframe In / Loop)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Animation", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(OverlayAnimation.entries, key = { it.id }) { anim ->
                                FilterChip(
                                    selected = selected.animation == anim,
                                    onClick = { onUpdateOverlay(selected.id) { it.copy(animation = anim) } },
                                    label = { Text(anim.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricCoral.copy(alpha = 0.2f),
                                        selectedLabelColor = TextPrimary
                                    ),
                                    modifier = Modifier.testTag("overlay_anim_${anim.id}")
                                )
                            }
                        }
                    }

                    // Quick Position Alignment Grid
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Quick Position", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val presets = listOf(
                                Triple("Top", 0.5f, 0.18f),
                                Triple("Center", 0.5f, 0.5f),
                                Triple("Bottom", 0.5f, 0.80f),
                                Triple("Top Left", 0.22f, 0.18f),
                                Triple("Top Right", 0.78f, 0.18f),
                            )
                            items(presets, key = { it.first }) { (label, px, py) ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onUpdateOverlay(selected.id) { it.copy(posX = px, posY = py) } },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    // Visibility Timing RangeSlider
                    val safeDur = totalDurationSec.coerceAtLeast(3f)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Show Timing", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%.1fs – %.1fs",
                                    selected.startFraction * safeDur,
                                    selected.endFraction * safeDur
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCoral
                            )
                        }
                        RangeSlider(
                            value = selected.startFraction..selected.endFraction,
                            onValueChange = { r ->
                                val start = r.start.coerceIn(0f, 0.92f)
                                val end = r.endInclusive.coerceIn((start + 0.05f).coerceAtMost(1f), 1f)
                                onUpdateOverlay(selected.id) { it.copy(startFraction = start, endFraction = end) }
                            },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(thumbColor = ElectricCoral, activeTrackColor = ElectricCoral)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TransitionsPanel(
    selectedTransition: ClipTransition,
    transitionDurationMs: Long,
    onSelectTransition: (ClipTransition) -> Unit,
    onTransitionDurationChange: (Long) -> Unit,
    onApplyToAll: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutlineSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transitions_panel")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Clip Transitions",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ClipTransition.entries, key = { it.id }) { transition ->
                    val isSelected = selectedTransition == transition
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectTransition(transition) },
                        label = { Text(transition.label) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(transition.accentColor)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = transition.accentColor.copy(alpha = 0.22f),
                            selectedLabelColor = TextPrimary
                        ),
                        modifier = Modifier.testTag("trans_${transition.id}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Duration", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Slider(
                    value = (transitionDurationMs / 1000f).coerceIn(0.2f, 1.2f),
                    onValueChange = { sec -> onTransitionDurationChange((sec * 1000f).toLong()) },
                    valueRange = 0.2f..1.2f,
                    colors = SliderDefaults.colors(thumbColor = ElectricCoral, activeTrackColor = ElectricCoral),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = String.format(Locale.US, "%.1fs", transitionDurationMs / 1000f),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = onApplyToAll,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("apply_transition_all_btn")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Apply Transition to All Clips", fontWeight = FontWeight.Bold)
            }
        }
    }
}
