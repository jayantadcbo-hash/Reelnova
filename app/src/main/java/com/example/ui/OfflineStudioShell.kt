package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.PreferencesStore
import com.example.data.CreativeProject
import com.example.data.STUDIO_TEMPLATES
import com.example.data.StudioTemplate
import com.example.data.TRENDING_TRACKS
import com.example.media.MediaProcessor
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.launch

enum class ReelNovaHomeTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    EDIT("Edit", Icons.Rounded.ContentCut, Icons.Outlined.ContentCut),
    TEMPLATES("Templates", Icons.Rounded.VideoLibrary, Icons.Outlined.VideoLibrary),
    AI_LAB("AI Lab", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    PROJECTS("Projects", Icons.Rounded.Folder, Icons.Outlined.Folder),
    ME("Me", Icons.Rounded.Person, Icons.Outlined.Person),
}

/**
 * Complete 5-tab ReelNova Studio shell for builds without google-services.json.
 * Mirrors the exact Edit / Templates / AI Lab / Projects / Me experience with real local editing,
 * animated templates, multi-track timeline, voiceover, TTS, export, and social sharing.
 */
@Composable
fun OfflineStudioShell(
    language: AppLanguage,
    defaultQuality: String,
    preferencesStore: PreferencesStore,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(ReelNovaHomeTab.EDIT) }
    var isEditorOpen by remember { mutableStateOf(false) }
    var editorInitialTool by remember { mutableStateOf<String?>(null) }
    var previewTemplate by remember { mutableStateOf<StudioTemplate?>(null) }
    var showCloudInfo by remember { mutableStateOf(false) }

    var editorState by remember {
        mutableStateOf(
            EditorDraftState(
                exportQuality = defaultQuality,
                templateResId = STUDIO_TEMPLATES.first().imageRes
            )
        )
    }
    val undoStack = remember { ArrayDeque<EditorDraftState>() }
    var canUndo by remember { mutableStateOf(false) }

    fun pushUndo() {
        if (undoStack.size >= 15) undoStack.removeFirst()
        undoStack.addLast(editorState)
        canUndo = undoStack.isNotEmpty()
    }

    fun undoEdit() {
        if (undoStack.isNotEmpty()) {
            editorState = undoStack.removeLast()
            canUndo = undoStack.isNotEmpty()
        }
    }

    val cloudRequiredMessage = remember(language) {
        when (language) {
            AppLanguage.BENGALI ->
                "এই বিল্ডে google-services.json নেই। সব লোকাল এডিটিং, টেমপ্লেট, ভয়েসওভার, এক্সপোর্ট ও শেয়ার কাজ করছে; AI এবং Cloud Sync-এর জন্য AI Studio APK ব্যবহার করুন।"
            AppLanguage.HINDI ->
                "इस बिल्ड में google-services.json नहीं है। सभी लोकल एडिटिंग, टेम्पलेट, एक्सपोर्ट और शेयर काम कर रहे हैं; AI और Cloud Sync के लिए AI Studio APK का उपयोग करें।"
            AppLanguage.ENGLISH ->
                "google-services.json is not bundled in this build. Local editing, templates, export & sharing work; use the AI Studio APK for Cloud AI & Sync."
        }
    }

    fun showMessage(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun loadTemplateIntoEditor(tpl: StudioTemplate, toolId: String? = null) {
        scope.launch {
            val bmp = MediaProcessor.loadDrawableBitmap(context, tpl.imageRes, 1080)
            val preset = tpl.preset
            val track = TRENDING_TRACKS.firstOrNull { it.id == tpl.trackId } ?: TRENDING_TRACKS.first()
            editorState = EditorDraftState(
                title = tpl.title,
                mediaType = "PHOTO",
                templateResId = tpl.imageRes,
                previewBitmap = bmp,
                effectPreset = preset,
                brightness = preset.defaultBrightness,
                contrast = preset.defaultContrast,
                saturation = preset.defaultSaturation,
                vignette = preset.defaultVignette,
                aspectRatio = tpl.aspectRatio,
                motionEffect = tpl.motionEffect,
                speed = tpl.speed,
                durationSec = tpl.durationSec,
                clipsCount = tpl.clipsCount,
                filmGrain = tpl.filmGrain,
                letterboxEnabled = tpl.letterbox,
                captionStyle = tpl.captionStyle,
                overlayCaptionEnabled = tpl.defaultCaption.isNotBlank(),
                caption = tpl.defaultCaption,
                exportQuality = defaultQuality,
                musicTrackId = track.id,
                musicTrackName = track.title,
                musicVibe = track.vibe
            )
            editorInitialTool = toolId
            previewTemplate = null
            isEditorOpen = true
        }
    }

    LaunchedEffect(Unit) {
        val defaultBmp = MediaProcessor.loadDrawableBitmap(
            context,
            STUDIO_TEMPLATES.first().imageRes,
            1080
        )
        if (editorState.previewBitmap == null && defaultBmp != null) {
            editorState = editorState.copy(previewBitmap = defaultBmp)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = MediaProcessor.loadPreviewBitmap(context, uri, isVideo = false)
                editorState = editorState.copy(
                    mediaType = "PHOTO",
                    mediaUri = uri,
                    templateResId = null,
                    previewBitmap = bmp,
                    lastExportedUri = null,
                    aiErrorMessage = null
                )
                isEditorOpen = true
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val clips = MultiClipStateHelper.loadClipsFromUris(
                    context = context,
                    uris = listOf(uri),
                    defaultPreset = editorState.effectPreset
                )
                editorState = MultiClipStateHelper.addClips(
                    editorState.copy(lastExportedUri = null, aiErrorMessage = null),
                    clips
                )
                isEditorOpen = true
            }
        }
    }

    val multiClipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val loaded = MultiClipStateHelper.loadClipsFromUris(
                    context = context,
                    uris = uris,
                    defaultPreset = editorState.effectPreset
                )
                editorState = MultiClipStateHelper.addClips(
                    editorState.copy(lastExportedUri = null),
                    loaded
                )
                showMessage("Added ${loaded.size} clip${if (loaded.size == 1) "" else "s"} to timeline!")
                isEditorOpen = true
            }
        }
    }

    if (showCloudInfo) {
        BackHandler { showCloudInfo = false }
        FirebaseMissingScreen(
            language = language,
            onLanguageSelected = { lang -> scope.launch { preferencesStore.setLanguage(lang) } },
            onContinueOffline = { showCloudInfo = false }
        )
        return
    }

    val activePreview = previewTemplate
    if (activePreview != null) {
        TemplatePreviewOverlay(
            template = activePreview,
            onDismiss = { previewTemplate = null },
            onUseTemplate = { loadTemplateIntoEditor(it) },
            onShareTemplate = {
                MediaProcessor.shareToPlatform(
                    context = context,
                    platform = null,
                    mediaUri = null,
                    mimeType = "text/plain",
                    captionAndHashtags = "Check out the '${it.title}' template on ReelNova!"
                )
            }
        )
        return
    }

    if (isEditorOpen) {
        BackHandler { isEditorOpen = false }
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { pad ->
            Box(modifier = Modifier.fillMaxSize().padding(pad)) {
                EditorScreen(
                    state = editorState,
                    language = language,
                    onPickPhoto = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onPickVideo = {
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    onAiAutoEdit = { editorState = editorState.copy(aiErrorMessage = cloudRequiredMessage) },
                    onClearAiError = { editorState = editorState.copy(aiErrorMessage = null) },
                    onSelectPreset = { preset ->
                        val updated = editorState.copy(
                            effectPreset = preset,
                            brightness = preset.defaultBrightness,
                            contrast = preset.defaultContrast,
                            saturation = preset.defaultSaturation,
                            vignette = preset.defaultVignette
                        )
                        editorState = MultiClipStateHelper.syncSelectedClip(updated) { it.copy(effectPreset = preset) }
                    },
                    onTitleChange = { editorState = editorState.copy(title = it) },
                    onGoalChange = { editorState = editorState.copy(goalPrompt = it) },
                    onBrightnessChange = { editorState = editorState.copy(brightness = it) },
                    onContrastChange = { editorState = editorState.copy(contrast = it) },
                    onSaturationChange = { editorState = editorState.copy(saturation = it) },
                    onVignetteChange = { editorState = editorState.copy(vignette = it) },
                    onOverlayCaptionToggle = { editorState = editorState.copy(overlayCaptionEnabled = it) },
                    onCaptionChange = { editorState = editorState.copy(caption = it) },
                    onHashtagsRawChange = { raw ->
                        val tags = raw.split(Regex("[\\s,]+"))
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .map { if (it.startsWith("#")) it else "#$it" }
                            .distinct()
                            .take(15)
                        editorState = editorState.copy(hashtags = tags)
                    },
                    onSelectTrack = { id, title, vibe ->
                        editorState = editorState.copy(
                            musicTrackId = id,
                            musicTrackName = title,
                            musicVibe = vibe,
                            customAudioUri = null,
                            customAudioName = ""
                        )
                    },
                    onSelectCustomAudio = { uri, name ->
                        editorState = editorState.copy(customAudioUri = uri, customAudioName = name)
                    },
                    onVoiceoverScriptChange = { editorState = editorState.copy(voiceoverScript = it) },
                    onVoiceoverRecorded = { editorState = editorState.copy(hasVoiceover = it) },
                    onExportQualityChange = { editorState = editorState.copy(exportQuality = it) },
                    onSaveToCloud = { showMessage(cloudRequiredMessage) },
                    onSetExporting = { editorState = editorState.copy(isExporting = it) },
                    onSetLastExportedUri = { editorState = editorState.copy(lastExportedUri = it) },
                    onSetLastExportedMedia = { uri, mime ->
                        editorState = editorState.copy(lastExportedUri = uri, lastExportedMimeType = mime)
                    },
                    onRecordShare = { platform ->
                        editorState = editorState.copy(
                            sharedPlatforms = (editorState.sharedPlatforms + platform).distinct(),
                            sharesCount = editorState.sharesCount + 1L,
                            status = "SHARED"
                        )
                    },
                    onShowMessage = ::showMessage,
                    onSelectAspectRatio = { editorState = editorState.copy(aspectRatio = it) },
                    onSelectMotionEffect = { editorState = editorState.copy(motionEffect = it) },
                    onSpeedChange = { spd ->
                        val clamped = spd.coerceIn(0.5f, 2.0f)
                        editorState = MultiClipStateHelper.syncSelectedClip(editorState.copy(speed = clamped)) {
                            it.copy(speed = clamped)
                        }
                    },
                    onTrimChange = { s, e ->
                        val start = s.coerceIn(0f, 0.85f)
                        val end = e.coerceIn((start + 0.1f).coerceAtMost(1f), 1f)
                        editorState = MultiClipStateHelper.syncSelectedClip(
                            editorState.copy(trimStartFraction = start, trimEndFraction = end)
                        ) { it.copy(trimStartFraction = start, trimEndFraction = end) }
                    },
                    onRotate90 = {
                        val next = (editorState.rotationDegrees + 90f) % 360f
                        editorState = MultiClipStateHelper.syncSelectedClip(editorState.copy(rotationDegrees = next)) {
                            it.copy(rotationDegrees = next)
                        }
                    },
                    onToggleFlip = {
                        val next = !editorState.flipHorizontal
                        editorState = MultiClipStateHelper.syncSelectedClip(editorState.copy(flipHorizontal = next)) {
                            it.copy(flipHorizontal = next)
                        }
                    },
                    onFilmGrainChange = { editorState = editorState.copy(filmGrain = it.coerceIn(0f, 1f)) },
                    onToggleLetterbox = {
                        editorState = editorState.copy(letterboxEnabled = !editorState.letterboxEnabled)
                    },
                    onBeatSplit = { editorState = MultiClipStateHelper.splitSelected(editorState) },
                    onSelectCaptionStyle = { editorState = editorState.copy(captionStyle = it) },
                    onAddMultipleClips = {
                        multiClipPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    },
                    onSelectClip = { id -> editorState = MultiClipStateHelper.selectClip(editorState, id) },
                    onSplitSelectedClip = { editorState = MultiClipStateHelper.splitSelected(editorState) },
                    onDuplicateSelectedClip = { editorState = MultiClipStateHelper.duplicateSelected(editorState) },
                    onMoveSelectedClipLeft = { editorState = MultiClipStateHelper.moveSelected(editorState, -1) },
                    onMoveSelectedClipRight = { editorState = MultiClipStateHelper.moveSelected(editorState, +1) },
                    onToggleMuteSelectedClip = { editorState = MultiClipStateHelper.toggleMuteSelected(editorState) },
                    onDeleteSelectedClip = { editorState = MultiClipStateHelper.deleteSelected(editorState) },
                    onUpdateSelectedClipDurationMs = { ms ->
                        editorState = MultiClipStateHelper.updateSelectedDurationMs(editorState, ms)
                    },
                    canUndo = canUndo,
                    onUndo = ::undoEdit,
                    onAddOverlay = { overlay ->
                        pushUndo()
                        editorState = MultiClipStateHelper.addOverlay(editorState, overlay)
                    },
                    onSelectOverlay = { id -> editorState = editorState.copy(selectedOverlayId = id) },
                    onDeleteOverlay = { id ->
                        pushUndo()
                        editorState = MultiClipStateHelper.deleteOverlay(editorState, id)
                    },
                    onUpdateOverlay = { id, updater ->
                        editorState = MultiClipStateHelper.updateOverlay(editorState, id, updater)
                    },
                    onUpdateSelectedTransition = { transition ->
                        pushUndo()
                        val ensured = if (editorState.clips.isEmpty()) {
                            editorState.copy(clips = MultiClipStateHelper.effectiveClips(editorState))
                        } else editorState
                        editorState = MultiClipStateHelper.syncSelectedClip(ensured) {
                            it.copy(transition = transition)
                        }
                    },
                    onUpdateTransitionDuration = { ms ->
                        val ensured = if (editorState.clips.isEmpty()) {
                            editorState.copy(clips = MultiClipStateHelper.effectiveClips(editorState))
                        } else editorState
                        editorState = MultiClipStateHelper.syncSelectedClip(ensured) {
                            it.copy(transitionDurationMs = ms.coerceIn(150L, 1200L))
                        }
                    },
                    onApplyTransitionToAll = { transition, ms ->
                        pushUndo()
                        editorState = MultiClipStateHelper.applyTransitionToAll(editorState, transition, ms)
                    },
                    onAddOverlays = { list ->
                        pushUndo()
                        editorState = MultiClipStateHelper.addOverlays(editorState, list)
                    },
                    onFreezeClip = { bmp ->
                        pushUndo()
                        editorState = MultiClipStateHelper.insertFreezeClipAfterSelected(editorState, bmp)
                    },
                    onReverseClips = {
                        pushUndo()
                        editorState = MultiClipStateHelper.reverseClips(editorState)
                    },
                    onBack = { isEditorOpen = false },
                    initialToolId = editorInitialTool
                )
            }
        }
        return
    }

    if (activeTab != ReelNovaHomeTab.EDIT) {
        BackHandler { activeTab = ReelNovaHomeTab.EDIT }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    androidx.compose.foundation.layout.Column {
                        HorizontalDivider(color = StudioOutlineSubtle, thickness = 1.dp)
                        NavigationBar(
                            containerColor = Color.White,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            ReelNovaHomeTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = TextPrimary,
                                        selectedTextColor = TextPrimary,
                                        indicatorColor = Color.Transparent,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = Color.White,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        ReelNovaHomeTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                when (activeTab) {
                    ReelNovaHomeTab.EDIT -> EditHomeTab(
                        language = language,
                        onNewVideo = {
                            multiClipPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        onEditPhoto = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onOpenTool = { toolId ->
                            if (toolId.startsWith("tpl:")) {
                                val id = toolId.removePrefix("tpl:")
                                val tpl = STUDIO_TEMPLATES.firstOrNull { it.id == id } ?: STUDIO_TEMPLATES.first()
                                previewTemplate = tpl
                            } else {
                                editorInitialTool = toolId
                                isEditorOpen = true
                            }
                        },
                        onOpenTemplates = { activeTab = ReelNovaHomeTab.TEMPLATES },
                        onOpenAiLab = { activeTab = ReelNovaHomeTab.AI_LAB },
                        onOpenSearch = { activeTab = ReelNovaHomeTab.TEMPLATES }
                    )

                    ReelNovaHomeTab.TEMPLATES -> TemplatesFeedTab(
                        onPreviewTemplate = { previewTemplate = it },
                        onAutoCut = { loadTemplateIntoEditor(STUDIO_TEMPLATES.first(), "autocut") }
                    )

                    ReelNovaHomeTab.AI_LAB -> AiLabTab(
                        isFirebaseReady = false,
                        language = language,
                        messagesState = StreamUiState.Success(emptyList()),
                        streamingReply = null,
                        isBusy = false,
                        errorMessage = null,
                        onSendMessage = {},
                        onClearChat = {},
                        onClearError = {},
                        onShowMessage = ::showMessage,
                        onQuickPhotoEdit = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onQuickAutoCut = { loadTemplateIntoEditor(STUDIO_TEMPLATES.first(), "autocut") },
                        onOpenCloudSetup = { showCloudInfo = true }
                    )

                    ReelNovaHomeTab.PROJECTS -> ProjectsTab(
                        projectsState = StreamUiState.Success(emptyList<CreativeProject>()),
                        isFirebaseReady = false,
                        onCreateNew = {
                            editorInitialTool = "motion"
                            isEditorOpen = true
                        },
                        onOpenProject = { showCloudInfo = true },
                        onOpenCloudSetup = { showCloudInfo = true }
                    )

                    ReelNovaHomeTab.ME -> MeProfileTab(
                        userName = "ReelNova Creator",
                        userEmail = null,
                        isFirebaseReady = false,
                        language = language,
                        defaultQuality = defaultQuality,
                        onSelectLanguage = { lang -> scope.launch { preferencesStore.setLanguage(lang) } },
                        onSelectQuality = { q ->
                            scope.launch { preferencesStore.setExportQuality(q) }
                            editorState = editorState.copy(exportQuality = q)
                        },
                        onOpenAnalytics = {},
                        onOpenEditor = { isEditorOpen = true },
                        onOpenCloudSetupOrSignOut = { showCloudInfo = true }
                    )
                }
            }
        }
    }
}
