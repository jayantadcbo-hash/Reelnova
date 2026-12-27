package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.R
import android.media.PlaybackParams
import android.os.Build
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import com.example.core.AppLanguage
import com.example.core.stringsFor
import com.example.data.AspectRatioPreset
import com.example.data.CaptionStylePreset
import com.example.data.EffectPreset
import com.example.data.MotionEffect
import com.example.data.SocialPlatform
import com.example.data.TRENDING_TRACKS
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import com.example.data.CanvasOverlay
import com.example.data.ClipTransition
import com.example.data.OverlayAnimation
import com.example.data.OverlayType
import com.example.data.VoiceFxPreset
import com.example.media.ChromaKeyHelper
import com.example.media.MediaProcessor
import com.example.media.MusicPreviewPlayer
import com.example.media.ScriptTtsPlayer
import com.example.media.SpeechCaptionHelper
import com.example.media.VideoExportEngine
import com.example.media.VoiceoverRecorder
import java.util.UUID
import kotlin.math.roundToInt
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
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

private enum class EditorToolTab { EDIT, OVERLAY, TRANSITIONS, FX, EFFECTS, CAPTION, MUSIC, VOICE }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    state: EditorDraftState,
    language: AppLanguage,
    onPickPhoto: () -> Unit,
    onPickVideo: () -> Unit,
    onAiAutoEdit: () -> Unit,
    onClearAiError: () -> Unit,
    onSelectPreset: (EffectPreset) -> Unit,
    onTitleChange: (String) -> Unit,
    onGoalChange: (String) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onContrastChange: (Float) -> Unit,
    onSaturationChange: (Float) -> Unit,
    onVignetteChange: (Float) -> Unit,
    onOverlayCaptionToggle: (Boolean) -> Unit,
    onCaptionChange: (String) -> Unit,
    onHashtagsRawChange: (String) -> Unit,
    onSelectTrack: (String, String, String) -> Unit,
    onSelectCustomAudio: (android.net.Uri, String) -> Unit,
    onVoiceoverScriptChange: (String) -> Unit,
    onVoiceoverRecorded: (Boolean) -> Unit,
    onExportQualityChange: (String) -> Unit,
    onSaveToCloud: () -> Unit,
    onSetExporting: (Boolean) -> Unit,
    onSetLastExportedUri: (android.net.Uri?) -> Unit,
    onRecordShare: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onSelectAspectRatio: (AspectRatioPreset) -> Unit = {},
    onSelectMotionEffect: (MotionEffect) -> Unit = {},
    onSpeedChange: (Float) -> Unit = {},
    onTrimChange: (Float, Float) -> Unit = { _, _ -> },
    onRotate90: () -> Unit = {},
    onToggleFlip: () -> Unit = {},
    onFilmGrainChange: (Float) -> Unit = {},
    onToggleLetterbox: () -> Unit = {},
    onBeatSplit: () -> Unit = {},
    onSelectCaptionStyle: (CaptionStylePreset) -> Unit = {},
    onBack: (() -> Unit)? = null,
    initialToolId: String? = null,
    onAddMultipleClips: () -> Unit = {},
    onSelectClip: (String) -> Unit = {},
    onSplitSelectedClip: () -> Unit = {},
    onDuplicateSelectedClip: () -> Unit = {},
    onMoveSelectedClipLeft: () -> Unit = {},
    onMoveSelectedClipRight: () -> Unit = {},
    onToggleMuteSelectedClip: () -> Unit = {},
    onDeleteSelectedClip: () -> Unit = {},
    onUpdateSelectedClipDurationMs: (Long) -> Unit = {},
    onSetLastExportedMedia: (android.net.Uri?, String) -> Unit = { uri, _ -> onSetLastExportedUri(uri) },
    canUndo: Boolean = false,
    onUndo: () -> Unit = {},
    onAddOverlay: (CanvasOverlay) -> Unit = {},
    onSelectOverlay: (String) -> Unit = {},
    onDeleteOverlay: (String) -> Unit = {},
    onUpdateOverlay: (String, (CanvasOverlay) -> CanvasOverlay) -> Unit = { _, _ -> },
    onUpdateSelectedTransition: (ClipTransition) -> Unit = {},
    onUpdateTransitionDuration: (Long) -> Unit = {},
    onApplyTransitionToAll: (ClipTransition, Long) -> Unit = { _, _ -> },
    onAddOverlays: (List<CanvasOverlay>) -> Unit = { list -> list.forEach(onAddOverlay) },
    onFreezeClip: (Bitmap) -> Unit = {},
    onReverseClips: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = stringsFor(language)

    var activeTab by remember(initialToolId) {
        mutableStateOf(
            when (initialToolId) {
                "speed", "autocut", "enhance" -> EditorToolTab.EDIT
                "filters", "retouch" -> EditorToolTab.EFFECTS
                "captions" -> EditorToolTab.CAPTION
                "audio" -> EditorToolTab.MUSIC
                "voice" -> EditorToolTab.VOICE
                else -> EditorToolTab.FX
            }
        )
    }
    var hashtagsInput by remember(state.hashtags) {
        mutableStateOf(state.hashtags.joinToString(" "))
    }
    var showVideoPlayer by remember(state.mediaUri) { mutableStateOf(false) }

    // Real-time CapCut playhead animation engine synced to BPM & clip speed
    var isPreviewPlaying by remember { mutableStateOf(true) }
    var playheadFraction by remember { mutableFloatStateOf(0f) }
    val activeTrack = remember(state.musicTrackId) {
        TRENDING_TRACKS.firstOrNull { it.id == state.musicTrackId } ?: TRENDING_TRACKS.first()
    }
    val effectiveDurationSec = (state.durationSec / state.speed.coerceAtLeast(0.5f)).coerceAtLeast(3f)

    LaunchedEffect(isPreviewPlaying, effectiveDurationSec, state.trimStartFraction, state.trimEndFraction) {
        if (!isPreviewPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                if (lastNanos != 0L) {
                    val dtSec = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    val span = (state.trimEndFraction - state.trimStartFraction).coerceAtLeast(0.1f)
                    var next = playheadFraction + (dtSec / effectiveDurationSec)
                    if (next > state.trimEndFraction || next < state.trimStartFraction) {
                        next = state.trimStartFraction
                    }
                    playheadFraction = next.coerceIn(state.trimStartFraction, state.trimStartFraction + span)
                }
                lastNanos = nowNanos
            }
        }
    }

    val currentSec = playheadFraction * effectiveDurationSec
    val beatFreq = (activeTrack.bpm / 60f) * state.speed.coerceIn(0.6f, 1.8f)
    val beatPhase = (currentSec * beatFreq) % 1f
    val beatPulse = (1f - beatPhase).coerceIn(0f, 1f).pow(3)

    // Audio engines lifecycle-scoped to EditorScreen
    val musicPlayer = remember(context) { MusicPreviewPlayer(context) }
    val voiceRecorder = remember(context) { VoiceoverRecorder(context) }
    val ttsPlayer = remember(context) { ScriptTtsPlayer(context) }

    var playingTrackId by remember { mutableStateOf<String?>(null) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var isPlayingVoice by remember { mutableStateOf(false) }
    var selectedVoiceFx by remember { mutableStateOf(VoiceFxPreset.NORMAL) }
    var mp4ProgressPercent by remember { mutableStateOf<Int?>(null) }
    val waveLevels = remember { mutableStateListOf<Float>().apply { repeat(28) { add(0.14f) } } }

    DisposableEffect(Unit) {
        onDispose {
            musicPlayer.stop()
            voiceRecorder.release()
            ttsPlayer.release()
            VideoExportEngine.cancelActiveExport()
        }
    }

    val pipPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = MediaProcessor.loadPreviewBitmap(context, uri, isVideo = false, maxDimension = 640)
                if (bmp != null) {
                    onAddOverlay(
                        CanvasOverlay(
                            id = UUID.randomUUID().toString(),
                            type = OverlayType.PHOTO_PIP,
                            bitmap = bmp,
                            posX = 0.5f,
                            posY = 0.35f,
                            scale = 1.0f
                        )
                    )
                    onShowMessage("Added Photo PiP overlay! Drag it on the preview.")
                }
            }
        }
    }

    val speechCaptionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
            val transcript = matches?.firstOrNull().orEmpty().trim()
            if (transcript.isNotBlank()) {
                val timed = SpeechCaptionHelper.buildTimedCaptionOverlays(transcript, state.captionStyle)
                onAddOverlays(timed)
                onCaptionChange(transcript)
                onShowMessage("Added ${timed.size} auto-caption overlay${if (timed.size == 1) "" else "s"}!")
            }
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "Custom Track"
            onSelectCustomAudio(uri, name)
            musicPlayer.playLocalAudio(uri)
            playingTrackId = "local"
            onShowMessage("Added audio: $name")
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceRecorder.startRecording(scope) { amp ->
                if (waveLevels.size >= 28) waveLevels.removeAt(0)
                waveLevels.add(amp)
            }.onSuccess {
                isRecordingVoice = true
            }.onFailure {
                onShowMessage("Could not start microphone recording.")
            }
        } else {
            onShowMessage("Microphone permission is needed to record voiceover.")
        }
    }

    val composeColorFilter = remember(
        state.effectPreset,
        state.brightness,
        state.contrast,
        state.saturation
    ) {
        val androidMatrix = MediaProcessor.buildAndroidColorMatrix(
            preset = state.effectPreset,
            brightness = state.brightness,
            contrast = state.contrast,
            saturation = state.saturation
        )
        ColorFilter.colorMatrix(ColorMatrix(androidMatrix.array))
    }

    fun exportMedia(onComplete: (android.net.Uri?) -> Unit = {}) {
        val bmp = state.previewBitmap
        if (state.mediaType == "VIDEO" && state.mediaUri != null && bmp == null) {
            onComplete(state.mediaUri)
            return
        }
        if (bmp == null) {
            onShowMessage("Pick a photo or video first.")
            return
        }
        scope.launch {
            onSetExporting(true)
            val result = MediaProcessor.renderAndSaveEditedImage(
                context = context,
                source = bmp,
                preset = state.effectPreset,
                brightness = state.brightness,
                contrast = state.contrast,
                saturation = state.saturation,
                vignette = state.vignette,
                overlayCaption = if (state.overlayCaptionEnabled) state.caption else "",
                quality = state.exportQuality,
                title = state.title,
                aspectRatio = state.aspectRatio,
                rotationDegrees = state.rotationDegrees,
                flipHorizontal = state.flipHorizontal,
                filmGrain = state.filmGrain,
                letterboxEnabled = state.letterboxEnabled,
                motionEffect = state.motionEffect,
                captionStyle = state.captionStyle
            )
            onSetExporting(false)
            result.onSuccess { uri ->
                onSetLastExportedMedia(uri, "image/jpeg")
                onSaveToCloud()
                onShowMessage(strings.savedToGallery)
                onComplete(if (state.mediaType == "VIDEO" && state.mediaUri != null) state.mediaUri else uri)
            }.onFailure { err ->
                onShowMessage(err.localizedMessage ?: "Export failed.")
            }
        }
    }

    fun exportMultiClipVideo() {
        val exportClips = MultiClipStateHelper.effectiveClips(state)
        if (exportClips.isEmpty()) {
            onShowMessage("Add at least one photo or video clip first.")
            return
        }
        scope.launch {
            mp4ProgressPercent = 1
            onSetExporting(true)
            VideoExportEngine.exportMultiClipMp4(
                context = context,
                clips = exportClips,
                overlays = state.overlays,
                aspectRatio = state.aspectRatio,
                motionEffect = state.motionEffect,
                globalBrightness = state.brightness,
                globalContrast = state.contrast,
                globalSaturation = state.saturation,
                globalCaption = if (state.overlayCaptionEnabled) state.caption else "",
                captionStyle = state.captionStyle,
                letterboxEnabled = state.letterboxEnabled,
                quality = state.exportQuality,
                title = state.title,
                customAudioUri = state.customAudioUri,
                bpm = activeTrack.bpm,
                onProgress = { pct -> mp4ProgressPercent = pct },
                onSuccess = { mp4Uri ->
                    mp4ProgressPercent = null
                    onSetExporting(false)
                    onSetLastExportedMedia(mp4Uri, "video/mp4")
                    onSaveToCloud()
                    onShowMessage("MP4 video saved to Movies/ReelNova!")
                },
                onError = { errMsg ->
                    mp4ProgressPercent = null
                    onSetExporting(false)
                    onShowMessage(errMsg)
                }
            )
        }
    }

    val activeProgress = mp4ProgressPercent
    if (activeProgress != null) {
        VideoExportProgressDialog(
            progressPercent = activeProgress,
            clipsCount = MultiClipStateHelper.effectiveClips(state).size,
            onCancel = {
                VideoExportEngine.cancelActiveExport()
                mp4ProgressPercent = null
                onSetExporting(false)
                onShowMessage("Video export canceled.")
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar: Title + Media Picker + Cloud Save
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (onBack != null) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_btn")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                        }
                    }
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (canUndo) {
                            IconButton(onClick = onUndo, modifier = Modifier.testTag("editor_undo_btn")) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = TextPrimary)
                            }
                        }
                        IconButton(onClick = onPickPhoto, modifier = Modifier.testTag("editor_pick_photo")) {
                            Icon(Icons.Rounded.Image, contentDescription = strings.pickPhoto, tint = TextSecondary)
                        }
                        IconButton(onClick = onPickVideo, modifier = Modifier.testTag("editor_pick_video")) {
                            Icon(Icons.Rounded.VideoLibrary, contentDescription = strings.pickVideo, tint = TextSecondary)
                        }
                        IconButton(
                            onClick = {
                                onSaveToCloud()
                                onShowMessage(strings.projectSaved)
                            },
                            modifier = Modifier.testTag("editor_save_cloud")
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = strings.saveProject, tint = CyberMint)
                        }
                    }
                }
            }

            // Live CapCut-Style Animated Preview Canvas
            item {
                val previewRatio = state.aspectRatio.ratio.coerceIn(0.65f, 1.78f)
                val fxScale = when (state.motionEffect) {
                    MotionEffect.ZOOM_BEAT -> 1.0f + beatPulse * 0.14f
                    MotionEffect.KEN_BURNS -> 1.0f + (playheadFraction * 0.18f)
                    MotionEffect.SHAKE -> 1.06f + beatPulse * 0.04f
                    MotionEffect.RGB_GLITCH -> 1.02f + (if (beatPhase < 0.18f) 0.05f else 0f)
                    MotionEffect.CINEMA_FADE -> 1.03f + sin(playheadFraction * PI).toFloat() * 0.05f
                    else -> 1.0f
                }
                val fxTranslateX = when (state.motionEffect) {
                    MotionEffect.SHAKE -> sin(currentSec * 52f) * 14f * beatPulse
                    MotionEffect.RGB_GLITCH -> if (beatPhase < 0.16f) sin(currentSec * 80f) * 10f else 0f
                    else -> 0f
                }
                val fxTranslateY = when (state.motionEffect) {
                    MotionEffect.SHAKE -> sin(currentSec * 41f) * 10f * beatPulse
                    else -> 0f
                }
                val fxAlpha = when (state.motionEffect) {
                    MotionEffect.CINEMA_FADE -> (0.76f + 0.24f * sin(playheadFraction * PI).toFloat()).coerceIn(0.6f, 1f)
                    else -> 1f
                }
                val flipScaleX = if (state.flipHorizontal) -fxScale else fxScale

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = StudioSurface,
                        border = BorderStroke(1.dp, StudioOutlineSubtle),
                        modifier = Modifier
                            .fillMaxWidth(if (state.aspectRatio == AspectRatioPreset.REEL_9_16) 0.78f else 1f)
                            .aspectRatio(previewRatio)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (showVideoPlayer && state.mediaType == "VIDEO" && state.mediaUri != null) {
                                AndroidView(
                                    factory = { ctx ->
                                        VideoView(ctx).apply {
                                            setVideoURI(state.mediaUri)
                                            setOnPreparedListener { mp ->
                                                mp.isLooping = true
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                                    runCatching {
                                                        mp.playbackParams = PlaybackParams().setSpeed(state.speed.coerceIn(0.5f, 2.0f))
                                                    }
                                                }
                                                start()
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            rotationZ = state.rotationDegrees
                                            scaleX = if (state.flipHorizontal) -1f else 1f
                                        }
                                )
                            } else if (state.previewBitmap != null) {
                                Image(
                                    bitmap = state.previewBitmap.asImageBitmap(),
                                    contentDescription = stringResource(R.string.cd_media_preview),
                                    colorFilter = composeColorFilter,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = flipScaleX
                                            scaleY = fxScale
                                            translationX = fxTranslateX
                                            translationY = fxTranslateY
                                            rotationZ = state.rotationDegrees
                                            alpha = fxAlpha
                                        }
                                )

                                // RGB Glitch Ghost Split Layer
                                if (state.motionEffect == MotionEffect.RGB_GLITCH && beatPhase < 0.25f) {
                                    Image(
                                        bitmap = state.previewBitmap.asImageBitmap(),
                                        contentDescription = null,
                                        colorFilter = composeColorFilter,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = flipScaleX
                                                scaleY = fxScale
                                                translationX = 16f * beatPulse
                                                rotationZ = state.rotationDegrees
                                                alpha = 0.28f
                                            }
                                    )
                                }

                                // Live Vignette Layer
                                if (state.vignette > 0.02f) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawRect(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.Black.copy(alpha = state.vignette.coerceIn(0f, 1f) * 0.78f)
                                                ),
                                                center = Offset(size.width / 2f, size.height / 2f),
                                                radius = size.maxDimension * 0.68f
                                            )
                                        )
                                    }
                                }

                                // Live 35mm Film Grain Layer
                                if (state.filmGrain > 0.02f) {
                                    val grainSeed = (currentSec * 12).toInt()
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val rng = java.util.Random(grainSeed.toLong())
                                        val count = (state.filmGrain * 260).toInt()
                                        val dotColor = Color.White.copy(alpha = (state.filmGrain * 0.28f).coerceIn(0.03f, 0.24f))
                                        for (i in 0 until count) {
                                            drawCircle(
                                                color = dotColor,
                                                radius = 1.4f,
                                                center = Offset(rng.nextFloat() * size.width, rng.nextFloat() * size.height)
                                            )
                                        }
                                    }
                                }

                                // Flash Cut white shutter pulse
                                if (state.motionEffect == MotionEffect.FLASH_CUT && beatPhase < 0.22f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.White.copy(alpha = beatPulse * 0.55f))
                                    )
                                }

                                // Cinema Letterbox Bars
                                if (state.letterboxEnabled) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(28.dp)
                                            .background(Color.Black)
                                            .align(Alignment.TopCenter)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(28.dp)
                                            .background(Color.Black)
                                            .align(Alignment.BottomCenter)
                                    )
                                }

                                // Live Styled CapCut Caption Overlay
                                if (state.overlayCaptionEnabled && state.caption.isNotBlank()) {
                                    val capText = state.caption.take(72)
                                    val bottomPad = if (state.letterboxEnabled) 40.dp else 24.dp
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(horizontal = 16.dp, vertical = bottomPad)
                                    ) {
                                        when (state.captionStyle) {
                                            CaptionStylePreset.CINEMATIC_BOX -> {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = Color.Black.copy(alpha = 0.72f)
                                                ) {
                                                    Text(
                                                        text = capText,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = Color.White,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                                    )
                                                }
                                            }
                                            CaptionStylePreset.NEON_GLOW -> {
                                                Text(
                                                    text = capText,
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        shadow = Shadow(
                                                            color = ElectricCoral,
                                                            offset = Offset.Zero,
                                                            blurRadius = 20f
                                                        )
                                                    ),
                                                    color = Color.White,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            CaptionStylePreset.BOLD_POP -> {
                                                Text(
                                                    text = capText,
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        fontWeight = FontWeight.Black,
                                                        shadow = Shadow(
                                                            color = Color.Black,
                                                            offset = Offset(2f, 3f),
                                                            blurRadius = 6f
                                                        )
                                                    ),
                                                    color = Color.White,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            CaptionStylePreset.MINIMAL_OUTLINE -> {
                                                Text(
                                                    text = capText,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        shadow = Shadow(
                                                            color = Color.Black.copy(alpha = 0.85f),
                                                            offset = Offset(0f, 2f),
                                                            blurRadius = 8f
                                                        )
                                                    ),
                                                    color = Color.White,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Rounded.Image, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
                                    Spacer(Modifier.height(8.dp))
                                    Text(strings.emptyProjectsHint, color = TextSecondary, textAlign = TextAlign.Center)
                                }
                            }

                            // Live Interactive Draggable Multi-Layer Overlays (Text, Stickers, Photo PiP)
                            if (state.overlays.isNotEmpty()) {
                                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                    val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                                    val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                                    val visibleLayers = state.overlays.filter {
                                        playheadFraction in it.startFraction..it.endFraction || !isPreviewPlaying
                                    }
                                    visibleLayers.forEach { layer ->
                                        val isSelectedLayer = layer.id == state.selectedOverlayId
                                        val span = (layer.endFraction - layer.startFraction).coerceAtLeast(0.05f)
                                        val localProg = ((playheadFraction - layer.startFraction) / span).coerceIn(0f, 1f)
                                        val animScale = when (layer.animation) {
                                            OverlayAnimation.POP_IN -> {
                                                val t = (localProg / 0.18f).coerceIn(0f, 1f)
                                                if (t < 0.7f) (t / 0.7f) * 1.15f else 1.15f - ((t - 0.7f) / 0.3f) * 0.15f
                                            }
                                            OverlayAnimation.PULSE -> 1f + sin(currentSec * 5f) * 0.08f
                                            else -> 1f
                                        }
                                        val animAlpha = when (layer.animation) {
                                            OverlayAnimation.POP_IN -> (localProg / 0.12f).coerceIn(0f, 1f)
                                            OverlayAnimation.FADE_IN_OUT -> kotlin.math.min(
                                                (localProg / 0.2f).coerceIn(0f, 1f),
                                                ((1f - localProg) / 0.2f).coerceIn(0f, 1f)
                                            )
                                            OverlayAnimation.SLIDE_UP -> (localProg / 0.22f).coerceIn(0f, 1f)
                                            else -> 1f
                                        }
                                        val animOffsetY = when (layer.animation) {
                                            OverlayAnimation.SLIDE_UP -> (1f - (localProg / 0.22f).coerceIn(0f, 1f)) * (hPx * 0.08f)
                                            OverlayAnimation.BOUNCE -> -abs(sin(currentSec * 4.5f)) * (hPx * 0.03f)
                                            else -> 0f
                                        }
                                        Box(
                                            modifier = Modifier
                                                .offset {
                                                    IntOffset(
                                                        x = ((layer.posX - 0.5f) * wPx).roundToInt(),
                                                        y = (((layer.posY - 0.5f) * hPx) + animOffsetY).roundToInt()
                                                    )
                                                }
                                                .align(Alignment.Center)
                                                .border(
                                                    width = if (isSelectedLayer) 1.5.dp else 0.dp,
                                                    color = if (isSelectedLayer) Color(0xFF17D4E5) else Color.Transparent,
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .pointerInput(layer.id) {
                                                    detectDragGestures(
                                                        onDragStart = { onSelectOverlay(layer.id) },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            onUpdateOverlay(layer.id) { current ->
                                                                current.copy(
                                                                    posX = (current.posX + dragAmount.x / wPx).coerceIn(0.06f, 0.94f),
                                                                    posY = (current.posY + dragAmount.y / hPx).coerceIn(0.06f, 0.94f)
                                                                )
                                                            }
                                                        }
                                                    )
                                                }
                                                .clickable { onSelectOverlay(layer.id) }
                                                .padding(4.dp)
                                                .graphicsLayer {
                                                    scaleX = layer.scale * animScale
                                                    scaleY = layer.scale * animScale
                                                    alpha = layer.opacity * (if (isPreviewPlaying) animAlpha else 1f)
                                                }
                                        ) {
                                            when (layer.type) {
                                                OverlayType.PHOTO_PIP -> {
                                                    if (layer.bitmap != null) {
                                                        val processedBmp = remember(
                                                            layer.id,
                                                            layer.bitmap,
                                                            layer.chromaKey,
                                                            (layer.chromaStrength * 100).toInt(),
                                                            layer.maskShape
                                                        ) {
                                                            ChromaKeyHelper.processPipBitmap(
                                                                source = layer.bitmap,
                                                                chromaKey = layer.chromaKey,
                                                                strength = layer.chromaStrength,
                                                                maskShape = layer.maskShape
                                                            )
                                                        }
                                                        Image(
                                                            bitmap = processedBmp.asImageBitmap(),
                                                            contentDescription = "Photo overlay",
                                                            modifier = Modifier.size(88.dp),
                                                            contentScale = ContentScale.Fit
                                                        )
                                                    }
                                                }
                                                OverlayType.STICKER -> {
                                                    val isBadge = layer.text.length > 2 && layer.text.all { it.code < 128 }
                                                    if (isBadge) {
                                                        Surface(
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = ElectricCoral
                                                        ) {
                                                            Text(
                                                                text = layer.text,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                color = Color.White,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                            )
                                                        }
                                                    } else {
                                                        Text(
                                                            text = layer.text.ifBlank { "✨" },
                                                            style = MaterialTheme.typography.headlineLarge
                                                        )
                                                    }
                                                }
                                                OverlayType.TEXT -> {
                                                    val txtColor = Color(layer.colorArgb)
                                                    if (layer.captionStyle == CaptionStylePreset.CINEMATIC_BOX) {
                                                        Surface(
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = Color.Black.copy(alpha = 0.72f)
                                                        ) {
                                                            Text(
                                                                text = layer.text.ifBlank { "Text" },
                                                                style = MaterialTheme.typography.titleMedium,
                                                                color = txtColor,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                            )
                                                        }
                                                    } else {
                                                        Text(
                                                            text = layer.text.ifBlank { "Text" },
                                                            style = MaterialTheme.typography.titleMedium.copy(
                                                                shadow = Shadow(
                                                                    color = if (layer.captionStyle == CaptionStylePreset.NEON_GLOW) {
                                                                        Color(0xFF17D4E5)
                                                                    } else {
                                                                        Color.Black.copy(alpha = 0.9f)
                                                                    },
                                                                    offset = Offset(0f, 2f),
                                                                    blurRadius = if (layer.captionStyle == CaptionStylePreset.NEON_GLOW) 16f else 6f
                                                                )
                                                            ),
                                                            color = txtColor,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Top Badges: Ratio + Preset + Quality
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.65f)) {
                                    Text(
                                        text = "${state.aspectRatio.label} • ${state.exportQuality}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.65f)) {
                                    Text(
                                        text = state.effectPreset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = state.effectPreset.swatchColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // Video native playback toggle when video URI is loaded
                            if (state.mediaType == "VIDEO" && state.mediaUri != null) {
                                Surface(
                                    onClick = { showVideoPlayer = !showVideoPlayer },
                                    shape = CircleShape,
                                    color = ElectricCoral.copy(alpha = 0.9f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (showVideoPlayer) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                            contentDescription = stringResource(R.string.cd_play_pause),
                                            tint = Color.White
                                        )
                                    }
                                }
                            }

                            // AI Editing Shimmer Overlay
                            if (state.isAiEditing) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(ObsidianBg.copy(alpha = 0.72f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(color = ElectricCoral)
                                        Text(
                                            text = state.aiStatusText.ifBlank { strings.aiEditing },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Multi-Clip Filmstrip Timeline + Per-Clip Controls
            item {
                MultiClipTimelineCard(
                    clips = MultiClipStateHelper.effectiveClips(state),
                    selectedClipId = state.selectedClipId,
                    onSelectClip = onSelectClip,
                    onAddClips = onAddMultipleClips,
                    onSplitSelected = onSplitSelectedClip,
                    onDuplicateSelected = onDuplicateSelectedClip,
                    onMoveSelectedLeft = onMoveSelectedClipLeft,
                    onMoveSelectedRight = onMoveSelectedClipRight,
                    onToggleMuteSelected = onToggleMuteSelectedClip,
                    onDeleteSelected = onDeleteSelectedClip,
                    onUpdateSelectedDurationMs = onUpdateSelectedClipDurationMs,
                    onFreezeSelected = {
                        scope.launch {
                            val clipsList = MultiClipStateHelper.effectiveClips(state)
                            val activeClip = clipsList.firstOrNull { it.id == state.selectedClipId } ?: clipsList.first()
                            val frozenBmp = if (activeClip.isVideo && activeClip.uri != null) {
                                val posMs = (activeClip.durationMs * playheadFraction).toLong()
                                SpeechCaptionHelper.extractFreezeFrame(context, activeClip.uri, posMs)
                                    ?: state.previewBitmap
                            } else {
                                activeClip.thumbnail ?: state.previewBitmap
                            }
                            if (frozenBmp != null) {
                                onFreezeClip(frozenBmp)
                                onShowMessage("Inserted 2.5s Freeze Frame!")
                            } else {
                                onShowMessage("Could not capture freeze frame.")
                            }
                        }
                    },
                    onReverseClips = {
                        onReverseClips()
                        onShowMessage("Reversed clip order!")
                    }
                )
            }

            // Interactive Multi-Track Beat Timeline
            item {
                CapCutTimeline(
                    state = state,
                    playheadFraction = playheadFraction,
                    isPlaying = isPreviewPlaying,
                    onTogglePlay = { isPreviewPlaying = !isPreviewPlaying },
                    onSeek = { target ->
                        isPreviewPlaying = false
                        playheadFraction = target
                    },
                    onCycleRatio = { onSelectAspectRatio(nextAspectRatio(state.aspectRatio)) },
                    onCycleSpeed = { onSpeedChange(nextSpeedStep(state.speed)) },
                    onRotate90 = onRotate90,
                    onToggleFlip = onToggleFlip,
                    onBeatSplit = onSplitSelectedClip,
                    onToggleLetterbox = onToggleLetterbox
                )
            }

            // AI Auto-Edit Prompt + Magic CTA
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.goalPrompt,
                        onValueChange = onGoalChange,
                        placeholder = { Text(strings.editGoalPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCoral,
                            unfocusedBorderColor = StudioOutlineSubtle,
                            focusedContainerColor = StudioSurface,
                            unfocusedContainerColor = StudioSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_goal_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onAiAutoEdit,
                            enabled = !state.isAiEditing,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCoral,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("ai_auto_edit_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (state.isAiEditing) strings.aiEditing else strings.aiAutoEdit,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        FilledTonalButton(
                            onClick = { exportMedia() },
                            enabled = !state.isExporting,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = CyberMint.copy(alpha = 0.2f),
                                contentColor = CyberMint
                            ),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("export_hd_button")
                        ) {
                            if (state.isExporting) {
                                CircularProgressIndicator(Modifier.size(18.dp), color = CyberMint, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.isExporting) "…" else "Photo")
                        }
                    }

                    // Primary Real Multi-Clip MP4 Video Export CTA
                    Button(
                        onClick = { exportMultiClipVideo() },
                        enabled = !state.isExporting,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF11141A),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("export_mp4_button")
                    ) {
                        Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        val clipCount = MultiClipStateHelper.effectiveClips(state).size
                        Text(
                            text = if (clipCount > 1) "Export Multi-Clip Video (MP4 • $clipCount clips)" else "Export Video (MP4)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    AnimatedVisibility(visible = state.aiErrorMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onClearAiError)
                        ) {
                            Text(
                                text = state.aiErrorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = state.aiSummary.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StudioViolet.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioViolet, modifier = Modifier.size(16.dp))
                                Text(
                                    text = state.aiSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // CapCut Scrollable Tool Tab Strip
            item {
                val tabs = listOf(
                    Triple(EditorToolTab.OVERLAY, "Overlay", Icons.Rounded.Layers),
                    Triple(EditorToolTab.TRANSITIONS, "Transitions", Icons.Rounded.AutoAwesome),
                    Triple(EditorToolTab.FX, "Motion FX", Icons.Rounded.AutoAwesomeMotion),
                    Triple(EditorToolTab.EDIT, "Edit", Icons.Rounded.ContentCut),
                    Triple(EditorToolTab.EFFECTS, strings.effectsTab, Icons.Rounded.Tune),
                    Triple(EditorToolTab.CAPTION, strings.captionTab, Icons.Rounded.Subtitles),
                    Triple(EditorToolTab.MUSIC, strings.musicTab, Icons.Rounded.MusicNote),
                    Triple(EditorToolTab.VOICE, strings.voiceoverTab, Icons.Rounded.Mic),
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tabs, key = { it.first.name }) { (tab, label, icon) ->
                        val selected = activeTab == tab
                        Surface(
                            onClick = { activeTab = tab },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) ElectricCoral.copy(alpha = 0.22f) else StudioSurface,
                            border = BorderStroke(1.dp, if (selected) ElectricCoral else StudioOutlineSubtle),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("editor_tab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) ElectricCoral else TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) TextPrimary else TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Active Tool Panel
            item {
                when (activeTab) {
                    EditorToolTab.OVERLAY -> {
                        OverlayLayersPanel(
                            overlays = state.overlays,
                            selectedOverlayId = state.selectedOverlayId,
                            totalDurationSec = effectiveDurationSec,
                            onAddTextOverlay = {
                                onAddOverlay(
                                    CanvasOverlay(
                                        id = UUID.randomUUID().toString(),
                                        type = OverlayType.TEXT,
                                        text = "New Text",
                                        posX = 0.5f,
                                        posY = 0.42f,
                                        scale = 1.0f
                                    )
                                )
                            },
                            onAddStickerOverlay = { sticker ->
                                onAddOverlay(
                                    CanvasOverlay(
                                        id = UUID.randomUUID().toString(),
                                        type = OverlayType.STICKER,
                                        text = sticker,
                                        posX = 0.5f,
                                        posY = 0.30f,
                                        scale = 1.0f
                                    )
                                )
                            },
                            onAddPhotoPipOverlay = {
                                pipPickerLauncher.launch(
                                    androidx.activity.result.PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                            onSelectOverlay = onSelectOverlay,
                            onDeleteOverlay = onDeleteOverlay,
                            onUpdateOverlay = onUpdateOverlay
                        )
                    }

                    EditorToolTab.TRANSITIONS -> {
                        val allClips = MultiClipStateHelper.effectiveClips(state)
                        val activeClip = allClips.firstOrNull { it.id == state.selectedClipId } ?: allClips.first()
                        TransitionsPanel(
                            selectedTransition = activeClip.transition,
                            transitionDurationMs = activeClip.transitionDurationMs,
                            onSelectTransition = onUpdateSelectedTransition,
                            onTransitionDurationChange = onUpdateTransitionDuration,
                            onApplyToAll = {
                                onApplyTransitionToAll(activeClip.transition, activeClip.transitionDurationMs)
                                onShowMessage("Applied '${activeClip.transition.label}' to all ${allClips.size} clips!")
                            }
                        )
                    }

                    EditorToolTab.FX -> {
                        CapCutMotionFxPanel(
                            state = state,
                            onSelectMotionEffect = onSelectMotionEffect,
                            onFilmGrainChange = onFilmGrainChange,
                            onVignetteChange = onVignetteChange
                        )
                    }

                    EditorToolTab.EDIT -> {
                        CapCutEditPanel(
                            state = state,
                            onSelectRatio = onSelectAspectRatio,
                            onSpeedChange = onSpeedChange,
                            onTrimChange = onTrimChange,
                            onRotate90 = onRotate90,
                            onToggleFlip = onToggleFlip,
                            onToggleLetterbox = onToggleLetterbox,
                            onExportQualityChange = onExportQualityChange
                        )
                    }

                    EditorToolTab.EFFECTS -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioOutlineSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(EffectPreset.entries, key = { it.id }) { preset ->
                                        val selected = state.effectPreset == preset
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onSelectPreset(preset) },
                                            label = { Text(preset.label) },
                                            leadingIcon = {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(preset.swatchColor)
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = preset.swatchColor.copy(alpha = 0.22f),
                                                selectedLabelColor = TextPrimary
                                            ),
                                            modifier = Modifier.testTag("preset_${preset.id}")
                                        )
                                    }
                                }

                                GradeSlider(strings.brightness, state.brightness, -60f..60f, onBrightnessChange)
                                GradeSlider(strings.contrast, state.contrast, 0.5f..1.9f, onContrastChange)
                                GradeSlider(strings.saturation, state.saturation, 0f..2.0f, onSaturationChange)
                                GradeSlider(strings.vignette, state.vignette, 0f..1.0f, onVignetteChange)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(strings.exportQualityLabel, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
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

                    EditorToolTab.CAPTION -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioOutlineSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = state.title,
                                    onValueChange = onTitleChange,
                                    label = { Text(strings.projectTitleLabel) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        runCatching {
                                            speechCaptionLauncher.launch(SpeechCaptionHelper.buildSpeechIntent(language))
                                        }.onFailure {
                                            onShowMessage("Speech recognition is unavailable on this device.")
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricCoral,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("auto_captions_mic_btn")
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Auto-Captions (Speak -> Timed Subtitles)", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                OutlinedTextField(
                                    value = state.caption,
                                    onValueChange = onCaptionChange,
                                    label = { Text(strings.captionLabel) },
                                    minLines = 3,
                                    maxLines = 5,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("editor_caption_input")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Overlay caption on video/image", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    Switch(
                                        checked = state.overlayCaptionEnabled,
                                        onCheckedChange = onOverlayCaptionToggle,
                                        colors = SwitchDefaults.colors(checkedTrackColor = ElectricCoral)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Text Style", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(CaptionStylePreset.entries, key = { it.id }) { style ->
                                            FilterChip(
                                                selected = state.captionStyle == style,
                                                onClick = { onSelectCaptionStyle(style) },
                                                label = { Text(style.label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ElectricCoral.copy(alpha = 0.22f),
                                                    selectedLabelColor = TextPrimary
                                                ),
                                                modifier = Modifier.testTag("cap_style_${style.id}")
                                            )
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = hashtagsInput,
                                    onValueChange = {
                                        hashtagsInput = it
                                        onHashtagsRawChange(it)
                                    },
                                    label = { Text(strings.hashtagsLabel) },
                                    minLines = 2,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (state.hashtags.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        state.hashtags.take(10).forEach { tag ->
                                            Surface(
                                                shape = CircleShape,
                                                color = StudioViolet.copy(alpha = 0.2f)
                                            ) {
                                                Text(
                                                    text = tag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextPrimary,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        MediaProcessor.copyToClipboard(context, "ReelNova", state.captionWithTags())
                                        onShowMessage(strings.copiedMsg)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("copy_caption_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.copyAll)
                                }
                            }
                        }
                    }

                    EditorToolTab.MUSIC -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioOutlineSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { audioPickerLauncher.launch("audio/*") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("pick_local_audio_button")
                                ) {
                                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (state.customAudioName.isNotBlank()) state.customAudioName
                                        else strings.musicPickLocal
                                    )
                                }

                                TRENDING_TRACKS.forEach { track ->
                                    val isSelected = state.musicTrackId == track.id
                                    val isPlaying = playingTrackId == track.id
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) ElectricCoral.copy(alpha = 0.14f) else StudioSurfaceHigh,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) ElectricCoral else Color.Transparent
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onSelectTrack(track.id, track.title, track.vibe)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    onSelectTrack(track.id, track.title, track.vibe)
                                                    if (isPlaying) {
                                                        musicPlayer.stop()
                                                        playingTrackId = null
                                                    } else {
                                                        musicPlayer.playTrack(track, scope)
                                                        playingTrackId = track.id
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                                    contentDescription = stringResource(R.string.cd_play_pause),
                                                    tint = if (isPlaying) CyberMint else ElectricCoral
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(track.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                                Text(track.vibe, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = StudioViolet.copy(alpha = 0.22f)
                                            ) {
                                                Text(
                                                    text = track.energyLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = StudioViolet,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    EditorToolTab.VOICE -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioOutlineSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Live Waveform Canvas
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(StudioSurfaceHigh)
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val count = waveLevels.size
                                        val step = size.width / count.toFloat()
                                        waveLevels.forEachIndexed { idx, level ->
                                            val barH = (level * size.height * 0.85f).coerceAtLeast(6f)
                                            val x = idx * step + step / 2f
                                            drawLine(
                                                color = if (isRecordingVoice) ElectricCoral else CyberMint.copy(alpha = 0.6f),
                                                start = Offset(x, size.height / 2f - barH / 2f),
                                                end = Offset(x, size.height / 2f + barH / 2f),
                                                strokeWidth = step * 0.45f
                                            )
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Voice Changer FX",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(VoiceFxPreset.entries, key = { it.id }) { fx ->
                                            FilterChip(
                                                selected = selectedVoiceFx == fx,
                                                onClick = { selectedVoiceFx = fx },
                                                label = { Text(fx.label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ElectricCoral.copy(alpha = 0.2f),
                                                    selectedLabelColor = TextPrimary
                                                ),
                                                modifier = Modifier.testTag("voice_fx_${fx.id}")
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            if (isRecordingVoice) {
                                                val file = voiceRecorder.stopRecording()
                                                isRecordingVoice = false
                                                if (file != null) {
                                                    onVoiceoverRecorded(true)
                                                    onShowMessage("Voiceover recorded!")
                                                }
                                            } else {
                                                val hasPerm = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.RECORD_AUDIO
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (hasPerm) {
                                                    voiceRecorder.startRecording(scope) { amp ->
                                                        if (waveLevels.size >= 28) waveLevels.removeAt(0)
                                                        waveLevels.add(amp)
                                                    }.onSuccess {
                                                        isRecordingVoice = true
                                                    }.onFailure {
                                                        onShowMessage("Microphone unavailable.")
                                                    }
                                                } else {
                                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isRecordingVoice) StudioAmber else ElectricCoral,
                                            contentColor = TextPrimary
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("record_voiceover_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isRecordingVoice) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                            contentDescription = stringResource(R.string.cd_record_voiceover),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isRecordingVoice) strings.voiceoverStop else strings.voiceoverRecord, maxLines = 1)
                                    }

                                    if (state.hasVoiceover) {
                                        FilledTonalButton(
                                            onClick = {
                                                if (isPlayingVoice) {
                                                    voiceRecorder.stopPlayback()
                                                    isPlayingVoice = false
                                                } else {
                                                    val ok = voiceRecorder.playRecording(selectedVoiceFx) { isPlayingVoice = false }
                                                    isPlayingVoice = ok
                                                    if (!ok) onShowMessage("Record a clip in this session to replay.")
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(
                                                if (isPlayingVoice) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                                contentDescription = null
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = state.voiceoverScript,
                                    onValueChange = onVoiceoverScriptChange,
                                    label = { Text(strings.voiceoverScriptLabel) },
                                    minLines = 3,
                                    maxLines = 5,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedButton(
                                    onClick = {
                                        if (state.voiceoverScript.isNotBlank()) {
                                            ttsPlayer.speak(state.voiceoverScript, language, selectedVoiceFx)
                                        } else {
                                            onShowMessage("Run AI Auto-Edit or type a script first.")
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("read_script_tts_button")
                                ) {
                                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = stringResource(R.string.cd_read_script), modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("${strings.voiceoverReadScript} (${selectedVoiceFx.label})")
                                }
                            }
                        }
                    }
                }
            }

            // One-Tap Social Media Sharing Bar
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioOutlineSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = CyberMint, modifier = Modifier.size(18.dp))
                                Text(strings.shareOneTapTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                            Text(
                                text = "Auto-copies caption",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SocialPlatform.entries.forEach { platform ->
                                Surface(
                                    onClick = {
                                        val existingExport = state.lastExportedUri
                                        if (existingExport != null && state.lastExportedMimeType == "video/mp4") {
                                            MediaProcessor.shareToPlatform(
                                                context = context,
                                                platform = platform,
                                                mediaUri = existingExport,
                                                mimeType = "video/mp4",
                                                captionAndHashtags = state.captionWithTags()
                                            )
                                            onRecordShare(platform.displayName)
                                        } else {
                                            val shareMime = if (state.mediaType == "VIDEO" && state.mediaUri != null) "video/*" else "image/jpeg"
                                            exportMedia { shareUri ->
                                                MediaProcessor.shareToPlatform(
                                                    context = context,
                                                    platform = platform,
                                                    mediaUri = shareUri,
                                                    mimeType = shareMime,
                                                    captionAndHashtags = state.captionWithTags()
                                                )
                                                onRecordShare(platform.displayName)
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = platform.accentColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, platform.accentColor.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .testTag("share_${platform.name.lowercase()}")
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = platform.shortName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = platform.accentColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = platform.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GradeSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(
                text = String.format(java.util.Locale.US, "%.2f", value),
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ElectricCoral,
                activeTrackColor = ElectricCoral,
                inactiveTrackColor = StudioSurfaceHigh
            )
        )
    }
}
