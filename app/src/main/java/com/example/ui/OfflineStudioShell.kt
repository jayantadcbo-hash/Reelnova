package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Home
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.PreferencesStore
import com.example.core.stringsFor
import com.example.data.CreativeProject
import com.example.data.STUDIO_TEMPLATES
import com.example.data.TRENDING_TRACKS
import com.example.media.MediaProcessor
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.launch

private enum class OfflineTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    STUDIO(Icons.Rounded.Home, Icons.Outlined.Home),
    CREATE(Icons.Rounded.AutoFixHigh, Icons.Outlined.AutoFixHigh),
}

/**
 * Full local ReelNova editing studio used when a build does not bundle google-services.json.
 * Provides real local photo/video editing, color grading, audio/voiceover tools, TTS, gallery
 * export, and one-tap social sharing without calling uninitialized Firebase services or faking AI.
 */
@Composable
fun OfflineStudioShell(
    language: AppLanguage,
    defaultQuality: String,
    preferencesStore: PreferencesStore,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = stringsFor(language)
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(OfflineTab.STUDIO) }
    var showSettings by remember { mutableStateOf(false) }
    var showCloudInfo by remember { mutableStateOf(false) }

    var editorState by remember {
        mutableStateOf(
            EditorDraftState(
                exportQuality = defaultQuality,
                templateResId = STUDIO_TEMPLATES.first().imageRes
            )
        )
    }

    val cloudRequiredMessage = remember(language) {
        when (language) {
            AppLanguage.BENGALI ->
                "এই বিল্ডে Firebase (google-services.json) নেই। লোকাল এডিটিং, ভয়েসওভার, এক্সপোর্ট ও শেয়ার কাজ করছে; AI এবং Cloud Sync-এর জন্য AI Studio APK ব্যবহার করুন।"
            AppLanguage.HINDI ->
                "इस बिल्ड में Firebase (google-services.json) नहीं है। लोकल एडिटिंग, वॉयसओवर, एक्सपोर्ट और शेयर काम कर रहे हैं; AI और Cloud Sync के लिए AI Studio APK का उपयोग करें।"
            AppLanguage.ENGLISH ->
                "Firebase (google-services.json) is not bundled in this build. Local editing, voiceover, export & sharing work; use the AI Studio APK for Cloud AI & Sync."
        }
    }

    fun showMessage(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    // Load default template artwork once so Editor always opens with live grading preview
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
                currentTab = OfflineTab.CREATE
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val keyframe = MediaProcessor.loadPreviewBitmap(context, uri, isVideo = true)
                editorState = editorState.copy(
                    mediaType = "VIDEO",
                    mediaUri = uri,
                    templateResId = null,
                    previewBitmap = keyframe,
                    lastExportedUri = null,
                    aiErrorMessage = null
                )
                currentTab = OfflineTab.CREATE
            }
        }
    }

    if (showCloudInfo) {
        BackHandler { showCloudInfo = false }
        FirebaseMissingScreen(
            language = language,
            onLanguageSelected = { lang ->
                scope.launch { preferencesStore.setLanguage(lang) }
            },
            onContinueOffline = { showCloudInfo = false }
        )
        return
    }

    if (currentTab != OfflineTab.STUDIO) {
        BackHandler { currentTab = OfflineTab.STUDIO }
    }

    fun tabLabel(tab: OfflineTab): String = when (tab) {
        OfflineTab.STUDIO -> strings.navStudio
        OfflineTab.CREATE -> strings.navCreate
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
                    NavigationBar(
                        containerColor = StudioSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        OfflineTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel(tab),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCoral,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = ElectricCoral.copy(alpha = 0.16f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("offline_nav_${tab.name.lowercase()}")
                            )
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
                        containerColor = StudioSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        OfflineTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag("offline_rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                when (currentTab) {
                    OfflineTab.STUDIO -> HomeScreen(
                        userName = "Creator",
                        language = language,
                        isOnline = false,
                        projectsState = StreamUiState.Success(emptyList<CreativeProject>()),
                        onPickPhoto = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPickVideo = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        onSelectTemplate = { tpl ->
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
                                currentTab = OfflineTab.CREATE
                            }
                        },
                        onOpenProject = { showCloudInfo = true },
                        onOpenSettings = { showSettings = true },
                        onCycleLanguage = {
                            val entries = AppLanguage.entries
                            val next = entries[(entries.indexOf(language) + 1) % entries.size]
                            scope.launch { preferencesStore.setLanguage(next) }
                        }
                    )

                    OfflineTab.CREATE -> EditorScreen(
                        state = editorState,
                        language = language,
                        onPickPhoto = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPickVideo = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        onAiAutoEdit = {
                            editorState = editorState.copy(aiErrorMessage = cloudRequiredMessage)
                        },
                        onClearAiError = {
                            editorState = editorState.copy(aiErrorMessage = null)
                        },
                        onSelectPreset = { preset ->
                            editorState = editorState.copy(
                                effectPreset = preset,
                                brightness = preset.defaultBrightness,
                                contrast = preset.defaultContrast,
                                saturation = preset.defaultSaturation,
                                vignette = preset.defaultVignette
                            )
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
                            editorState = editorState.copy(
                                customAudioUri = uri,
                                customAudioName = name
                            )
                        },
                        onVoiceoverScriptChange = { editorState = editorState.copy(voiceoverScript = it) },
                        onVoiceoverRecorded = { editorState = editorState.copy(hasVoiceover = it) },
                        onExportQualityChange = { editorState = editorState.copy(exportQuality = it) },
                        onSaveToCloud = { showMessage(cloudRequiredMessage) },
                        onSetExporting = { editorState = editorState.copy(isExporting = it) },
                        onSetLastExportedUri = { editorState = editorState.copy(lastExportedUri = it) },
                        onRecordShare = { platform ->
                            val updated = (editorState.sharedPlatforms + platform).distinct()
                            editorState = editorState.copy(
                                sharedPlatforms = updated,
                                sharesCount = editorState.sharesCount + 1L,
                                status = "SHARED"
                            )
                        },
                        onShowMessage = ::showMessage,
                        onSelectAspectRatio = { editorState = editorState.copy(aspectRatio = it) },
                        onSelectMotionEffect = { editorState = editorState.copy(motionEffect = it) },
                        onSpeedChange = { editorState = editorState.copy(speed = it.coerceIn(0.5f, 2.0f)) },
                        onTrimChange = { s, e ->
                            val start = s.coerceIn(0f, 0.85f)
                            val end = e.coerceIn((start + 0.1f).coerceAtMost(1f), 1f)
                            editorState = editorState.copy(trimStartFraction = start, trimEndFraction = end)
                        },
                        onRotate90 = {
                            editorState = editorState.copy(rotationDegrees = (editorState.rotationDegrees + 90f) % 360f)
                        },
                        onToggleFlip = {
                            editorState = editorState.copy(flipHorizontal = !editorState.flipHorizontal)
                        },
                        onFilmGrainChange = { editorState = editorState.copy(filmGrain = it.coerceIn(0f, 1f)) },
                        onToggleLetterbox = {
                            editorState = editorState.copy(letterboxEnabled = !editorState.letterboxEnabled)
                        },
                        onBeatSplit = {
                            val next = if (editorState.clipsCount >= 12) 4 else editorState.clipsCount + 1
                            editorState = editorState.copy(clipsCount = next)
                        },
                        onSelectCaptionStyle = { editorState = editorState.copy(captionStyle = it) }
                    )
                }
            }
        }
    }

    if (showSettings) {
        SettingsBottomSheet(
            userName = "Offline Studio",
            userEmail = when (language) {
                AppLanguage.BENGALI -> "Cloud AI / Sync-এর জন্য Firebase সেটআপ দরকার"
                AppLanguage.HINDI -> "Cloud AI / Sync के लिए Firebase सेटअप आवश्यक"
                AppLanguage.ENGLISH -> "Tap below for Cloud AI & Sync setup"
            },
            isOnline = false,
            language = language,
            defaultExportQuality = defaultQuality,
            onSelectLanguage = { lang ->
                scope.launch { preferencesStore.setLanguage(lang) }
            },
            onSelectQuality = { quality ->
                scope.launch { preferencesStore.setExportQuality(quality) }
                editorState = editorState.copy(exportQuality = quality)
            },
            onSignOut = {
                showSettings = false
                showCloudInfo = true
            },
            onDismiss = { showSettings = false }
        )
    }
}
