package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TimelineClip
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.StudioCyanBright
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun MultiClipTimelineCard(
    clips: List<TimelineClip>,
    selectedClipId: String?,
    onSelectClip: (String) -> Unit,
    onAddClips: () -> Unit,
    onSplitSelected: () -> Unit,
    onDuplicateSelected: () -> Unit,
    onMoveSelectedLeft: () -> Unit,
    onMoveSelectedRight: () -> Unit,
    onToggleMuteSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onUpdateSelectedDurationMs: (Long) -> Unit,
    onFreezeSelected: () -> Unit = {},
    onReverseClips: () -> Unit = {},
) {
    val selectedIndex = clips.indexOfFirst { it.id == selectedClipId }.takeIf { it >= 0 } ?: 0
    val selectedClip = clips.getOrNull(selectedIndex)
    val totalMs = clips.sumOf { it.trimmedDurationMs }
    val totalSec = totalMs / 1000f

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutlineSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("multiclip_timeline_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: clip count + total duration + Add button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Multi-Clip Timeline",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = String.format(Locale.US, "%d clips • %.1fs total MP4", clips.size, totalSec),
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCoral
                    )
                }

                Surface(
                    onClick = onAddClips,
                    shape = CircleShape,
                    color = ElectricCoral,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("multiclip_add_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add clips",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Add Clips",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Filmstrip deck (dark pro track surface)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF141820))
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                if (clips.isEmpty()) {
                    Text(
                        text = "Tap + Add Clips to stack videos & photos together",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(vertical = 18.dp)
                    )
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(clips, key = { _, clip -> clip.id }) { index, clip ->
                            val isSelected = clip.id == (selectedClip?.id)
                            val widthDp = ((clip.trimmedDurationMs / 1000f) * 20f).coerceIn(72f, 140f).dp

                            Box(
                                modifier = Modifier
                                    .width(widthDp)
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) StudioCyanBright else Color.White.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onSelectClip(clip.id) }
                                    .testTag("clip_item_$index")
                            ) {
                                when {
                                    clip.thumbnail != null -> Image(
                                        bitmap = clip.thumbnail.asImageBitmap(),
                                        contentDescription = clip.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    clip.templateResId != null -> Image(
                                        painter = painterResource(clip.templateResId),
                                        contentDescription = clip.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    else -> Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0xFF232936))
                                    )
                                }

                                // Top-left type badge + index
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.68f))
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = if (clip.isVideo) Icons.Rounded.Movie else Icons.Rounded.Photo,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }

                                // Bottom duration + mute badge
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.72f))
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (clip.isVideo && clip.muteAudio) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                                            contentDescription = "Muted",
                                            tint = StudioError,
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                    Text(
                                        text = String.format(Locale.US, "%.1fs", clip.trimmedDurationMs / 1000f),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // Inline trailing '+' tile inside the filmstrip
                        item(key = "add_tile") {
                            Box(
                                modifier = Modifier
                                    .size(56.dp, 64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                    .clickable { onAddClips() }
                                    .testTag("multiclip_add_tile"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add more clips",
                                    tint = StudioCyanBright,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Selected clip controls bar
            if (selectedClip != null) {
                if (!selectedClip.isVideo) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Photo duration",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Slider(
                            value = (selectedClip.durationMs / 1000f).coerceIn(1f, 8f),
                            onValueChange = { sec -> onUpdateSelectedDurationMs((sec * 1000f).toLong()) },
                            valueRange = 1f..8f,
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricCoral,
                                activeTrackColor = ElectricCoral
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = String.format(Locale.US, "%.1fs", selectedClip.durationMs / 1000f),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        ClipToolChip(
                            icon = Icons.Rounded.ContentCut,
                            label = "Split",
                            onClick = onSplitSelected,
                            testTag = "clip_action_split"
                        )
                    }
                    item {
                        ClipToolChip(
                            icon = Icons.Rounded.ContentCopy,
                            label = "Duplicate",
                            onClick = onDuplicateSelected,
                            testTag = "clip_action_duplicate"
                        )
                    }
                    item {
                        ClipToolChip(
                            icon = Icons.Rounded.Photo,
                            label = "Freeze",
                            onClick = onFreezeSelected,
                            testTag = "clip_action_freeze"
                        )
                    }
                    if (clips.size > 1) {
                        item {
                            ClipToolChip(
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                label = "Reverse",
                                onClick = onReverseClips,
                                testTag = "clip_action_reverse"
                            )
                        }
                    }
                    item {
                        ClipToolChip(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            label = "Left",
                            enabled = selectedIndex > 0,
                            onClick = onMoveSelectedLeft,
                            testTag = "clip_action_left"
                        )
                    }
                    item {
                        ClipToolChip(
                            icon = Icons.AutoMirrored.Rounded.ArrowForward,
                            label = "Right",
                            enabled = selectedIndex < clips.lastIndex,
                            onClick = onMoveSelectedRight,
                            testTag = "clip_action_right"
                        )
                    }
                    if (selectedClip.isVideo) {
                        item {
                            ClipToolChip(
                                icon = if (selectedClip.muteAudio) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                label = if (selectedClip.muteAudio) "Muted" else "Audio",
                                onClick = onToggleMuteSelected,
                                testTag = "clip_action_mute"
                            )
                        }
                    }
                    item {
                        ClipToolChip(
                            icon = Icons.Rounded.DeleteOutline,
                            label = "Delete",
                            tint = StudioError,
                            enabled = clips.size > 1,
                            onClick = onDeleteSelected,
                            testTag = "clip_action_delete"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClipToolChip(
    icon: ImageVector,
    label: String,
    tint: Color = TextPrimary,
    enabled: Boolean = true,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) Color.White else StudioSurface.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, StudioOutlineSubtle),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) tint else TextSecondary.copy(alpha = 0.45f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) tint else TextSecondary.copy(alpha = 0.45f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VideoExportProgressDialog(
    progressPercent: Int,
    clipsCount: Int,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = {},
        containerColor = Color.White,
        title = {
            Text(
                text = "Exporting MP4 Video…",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Rendering $clipsCount clip${if (clipsCount == 1) "" else "s"} with filters, motion FX & captions directly on your phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                LinearProgressIndicator(
                    progress = { (progressPercent.coerceIn(0, 100)) / 100f },
                    color = ElectricCoral,
                    trackColor = StudioSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                )
                Text(
                    text = "${progressPercent.coerceIn(0, 100)}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = ElectricCoral,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        confirmButton = {
            Spacer(Modifier.width(1.dp))
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.testTag("cancel_mp4_export_btn")
            ) {
                Text("Cancel", color = StudioError, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
