package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AspectRatioPreset
import com.example.data.TRENDING_TRACKS
import com.example.ui.theme.CyberMint
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

private val SPEED_STEPS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

@Composable
fun CapCutTimeline(
    state: EditorDraftState,
    playheadFraction: Float,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    onCycleRatio: () -> Unit,
    onCycleSpeed: () -> Unit,
    onRotate90: () -> Unit,
    onToggleFlip: () -> Unit,
    onBeatSplit: () -> Unit,
    onToggleLetterbox: () -> Unit,
) {
    val activeTrack = TRENDING_TRACKS.firstOrNull { it.id == state.musicTrackId } ?: TRENDING_TRACKS.first()
    val effectiveDuration = (state.durationSec / state.speed.coerceAtLeast(0.5f)).coerceAtLeast(3f)
    val currentSec = (playheadFraction.coerceIn(0f, 1f) * effectiveDuration)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutlineSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("capcut_timeline_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Transport Row: Play/Pause + Timecode + BPM badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onTogglePlay,
                        shape = CircleShape,
                        color = ElectricCoral,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("timeline_play_pause_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = String.format(Locale.US, "00:%04.1f / 00:%04.1f", currentSec, effectiveDuration),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${activeTrack.bpm} BPM • ${state.clipsCount} cuts • ${formatSpeed(state.speed)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberMint
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = state.motionEffect.accentColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, state.motionEffect.accentColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = state.motionEffect.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = state.motionEffect.accentColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Multi-Track Scrubbable Timeline Canvas (pro dark deck inside crisp light card)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF141820))
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                onSeek((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                onSeek((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                        .testTag("capcut_timeline_canvas")
                ) {
                    val w = size.width
                    val trimStartX = w * state.trimStartFraction.coerceIn(0f, 0.85f)
                    val trimEndX = w * state.trimEndFraction.coerceIn((state.trimStartFraction + 0.1f).coerceAtMost(1f), 1f)

                    // 1. Time Ruler ticks
                    val tickCount = 12
                    for (i in 0..tickCount) {
                        val x = w * (i.toFloat() / tickCount.toFloat())
                        val isMajor = i % 3 == 0
                        drawLine(
                            color = if (isMajor) Color(0xFF7B7B99) else Color(0xFF39394F),
                            start = Offset(x, if (isMajor) 2f else 6f),
                            end = Offset(x, 14f),
                            strokeWidth = if (isMajor) 2f else 1.2f
                        )
                    }

                    // 2. Video / Photo Clip Track
                    val clipTop = 20f
                    val clipH = 34f
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                state.effectPreset.swatchColor.copy(alpha = 0.55f),
                                StudioSurfaceHigh,
                                state.effectPreset.swatchColor.copy(alpha = 0.55f)
                            )
                        ),
                        topLeft = Offset(0f, clipTop),
                        size = Size(w, clipH),
                        cornerRadius = CornerRadius(8f, 8f)
                    )

                    // Dimmed trimmed-out edges
                    if (trimStartX > 2f) {
                        drawRect(
                            color = Color.Black.copy(alpha = 0.62f),
                            topLeft = Offset(0f, clipTop),
                            size = Size(trimStartX, clipH)
                        )
                    }
                    if (trimEndX < w - 2f) {
                        drawRect(
                            color = Color.Black.copy(alpha = 0.62f),
                            topLeft = Offset(trimEndX, clipTop),
                            size = Size(w - trimEndX, clipH)
                        )
                    }

                    // Active trim selection border
                    drawRoundRect(
                        color = ElectricCoral,
                        topLeft = Offset(trimStartX, clipTop),
                        size = Size((trimEndX - trimStartX).coerceAtLeast(8f), clipH),
                        cornerRadius = CornerRadius(8f, 8f),
                        style = Stroke(width = 3f)
                    )

                    // Cut dividers inside active clip synced to clipsCount
                    val cuts = state.clipsCount.coerceIn(2, 12)
                    for (i in 1 until cuts) {
                        val x = trimStartX + (trimEndX - trimStartX) * (i.toFloat() / cuts.toFloat())
                        drawLine(
                            color = Color.White.copy(alpha = 0.5f),
                            start = Offset(x, clipTop + 3f),
                            end = Offset(x, clipTop + clipH - 3f),
                            strokeWidth = 2f
                        )
                    }

                    // 3. Text Overlay Track Bar
                    val textTop = 60f
                    val textH = 14f
                    val hasCaption = state.overlayCaptionEnabled && state.caption.isNotBlank()
                    drawRoundRect(
                        color = if (hasCaption) StudioViolet.copy(alpha = 0.72f) else Color(0xFF1F1F2E),
                        topLeft = Offset(if (hasCaption) trimStartX else 0f, textTop),
                        size = Size(if (hasCaption) (trimEndX - trimStartX).coerceAtLeast(16f) else w, textH),
                        cornerRadius = CornerRadius(5f, 5f)
                    )

                    // 4. Audio Waveform & Beat Marker Track
                    val waveTop = 80f
                    val waveCenterY = waveTop + 10f
                    val barCount = 48
                    val step = w / barCount.toFloat()
                    for (i in 0 until barCount) {
                        val phase = i * (activeTrack.bpm / 48f) * 0.45f
                        val amp = (abs(sin(phase)) * 0.75f + 0.25f) * 10f
                        val x = i * step + step * 0.5f
                        val isPassed = (i.toFloat() / barCount) <= playheadFraction
                        drawLine(
                            color = if (isPassed) CyberMint else CyberMint.copy(alpha = 0.35f),
                            start = Offset(x, waveCenterY - amp),
                            end = Offset(x, waveCenterY + amp),
                            strokeWidth = (step * 0.5f).coerceIn(2f, 5f)
                        )
                    }

                    // Beat dots along audio track
                    val beatStep = w / cuts.toFloat()
                    for (i in 1 until cuts) {
                        val bx = i * beatStep
                        drawCircle(
                            color = StudioAmber,
                            radius = 3.5f,
                            center = Offset(bx, waveTop + 2f)
                        )
                    }

                    // 5. Draggable White Playhead
                    val headX = (w * playheadFraction.coerceIn(0f, 1f)).coerceIn(3f, w - 3f)
                    drawLine(
                        color = Color.White,
                        start = Offset(headX, 0f),
                        end = Offset(headX, size.height),
                        strokeWidth = 3.5f
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 6f,
                        center = Offset(headX, 4f)
                    )
                }
            }

            // Quick CapCut Action Strip (all 48dp touch targets)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    TimelineActionChip(
                        icon = Icons.Rounded.AspectRatio,
                        label = state.aspectRatio.label,
                        active = state.aspectRatio != AspectRatioPreset.REEL_9_16,
                        onClick = onCycleRatio,
                        testTag = "timeline_action_ratio"
                    )
                }
                item {
                    TimelineActionChip(
                        icon = Icons.Rounded.Speed,
                        label = formatSpeed(state.speed),
                        active = state.speed != 1.0f,
                        onClick = onCycleSpeed,
                        testTag = "timeline_action_speed"
                    )
                }
                item {
                    TimelineActionChip(
                        icon = Icons.Rounded.ContentCut,
                        label = "Split (${state.clipsCount})",
                        active = state.clipsCount > 6,
                        onClick = onBeatSplit,
                        testTag = "timeline_action_split"
                    )
                }
                item {
                    TimelineActionChip(
                        icon = Icons.Rounded.Rotate90DegreesCw,
                        label = "${state.rotationDegrees.toInt()}°",
                        active = state.rotationDegrees % 360f != 0f,
                        onClick = onRotate90,
                        testTag = "timeline_action_rotate"
                    )
                }
                item {
                    TimelineActionChip(
                        icon = Icons.Rounded.Flip,
                        label = "Flip",
                        active = state.flipHorizontal,
                        onClick = onToggleFlip,
                        testTag = "timeline_action_flip"
                    )
                }
                item {
                    TimelineActionChip(
                        icon = Icons.Rounded.ViewDay,
                        label = "Cinema",
                        active = state.letterboxEnabled,
                        onClick = onToggleLetterbox,
                        testTag = "timeline_action_letterbox"
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineActionChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (active) ElectricCoral.copy(alpha = 0.2f) else StudioSurfaceHigh,
        border = BorderStroke(1.dp, if (active) ElectricCoral else StudioOutlineSubtle),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) ElectricCoral else TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) TextPrimary else TextSecondary,
                maxLines = 1
            )
        }
    }
}

fun nextSpeedStep(current: Float): Float {
    val idx = SPEED_STEPS.indexOfFirst { abs(it - current) < 0.05f }
    return SPEED_STEPS[(idx + 1) % SPEED_STEPS.size]
}

fun nextAspectRatio(current: AspectRatioPreset): AspectRatioPreset {
    val all = AspectRatioPreset.entries
    return all[(all.indexOf(current) + 1) % all.size]
}

fun formatSpeed(speed: Float): String =
    if (speed == speed.toInt().toFloat()) "${speed.toInt()}.0x" else String.format(Locale.US, "%.2gx", speed)
