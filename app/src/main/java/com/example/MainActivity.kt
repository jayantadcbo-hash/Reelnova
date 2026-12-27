package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutFromApp
import com.example.core.AppLanguage
import com.example.core.PreferencesStore
import com.example.core.configureAppCheck
import com.example.data.AiEngineRepository
import com.example.data.ReelNovaRepository
import com.example.data.STUDIO_TEMPLATES
import com.example.data.StudioTemplate
import com.example.media.MediaProcessor
import com.example.ui.AiLabTab
import com.example.ui.AnalyticsScreen
import com.example.ui.MultiClipStateHelper
import com.example.ui.AuthScreen
import com.example.ui.EditHomeTab
import com.example.ui.EditorScreen
import com.example.ui.MainViewModel
import com.example.ui.MeProfileTab
import com.example.ui.OfflineStudioShell
import com.example.ui.ProjectsTab
import com.example.ui.ReelNovaHomeTab
import com.example.ui.TemplatePreviewOverlay
import com.example.ui.TemplatesFeedTab
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ReelNovaTheme
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // MUST execute first before setContent, ViewModels, or any Firebase call
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            ReelNovaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ObsidianBg
                ) {
                    ReelNovaAppRoot()
                }
            }
        }
    }
}

@Composable
private fun ReelNovaAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferencesStore = remember(context) { PreferencesStore(context.applicationContext) }
    val preAuthLang by preferencesStore.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.ENGLISH)
    val preAuthQuality by preferencesStore.exportQualityFlow.collectAsStateWithLifecycle(initialValue = "4K")

    val isFirebaseReady = remember(context) {
        FirebaseApp.getApps(context).isNotEmpty()
    }
    if (!isFirebaseReady) {
        OfflineStudioShell(
            language = preAuthLang,
            defaultQuality = preAuthQuality,
            preferencesStore = preferencesStore
        )
        return
    }

    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            language = preAuthLang,
            onLanguageSelected = { lang ->
                scope.launch { preferencesStore.setLanguage(lang) }
            },
            onAuthSuccess = {
                currentUser = auth.currentUser
            }
        )
    } else {
        key(user.uid) {
            AuthenticatedStudioShell(
                user = user,
                initialLanguage = preAuthLang,
                initialExportQuality = preAuthQuality
            )
        }
    }
}

@Composable
private fun AuthenticatedStudioShell(
    user: FirebaseUser,
    initialLanguage: AppLanguage,
    initialExportQuality: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                MainViewModel(
                    repository = ReelNovaRepository(app),
                    aiEngine = AiEngineRepository(),
                    preferencesStore = PreferencesStore(app),
                    currentUserId = user.uid,
                    userDisplayName = user.displayName ?: "Creator",
                    userEmail = user.email,
                    userPhotoUrl = user.photoUrl?.toString(),
                    initialLanguage = initialLanguage,
                    initialExportQuality = initialExportQuality
                )
            }
        }
    )

    val language by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val defaultQuality by viewModel.defaultQuality.collectAsStateWithLifecycle()
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val assistantMessagesState by viewModel.assistantMessagesState.collectAsStateWithLifecycle()
    val streamingAssistantText by viewModel.streamingAssistantText.collectAsStateWithLifecycle()
    val isAssistantBusy by viewModel.isAssistantBusy.collectAsStateWithLifecycle()
    val assistantError by viewModel.assistantError.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(ReelNovaHomeTab.EDIT) }
    var isEditorOpen by remember { mutableStateOf(false) }
    var editorInitialTool by remember { mutableStateOf<String?>(null) }
    var previewTemplate by remember { mutableStateOf<StudioTemplate?>(null) }
    var showAnalytics by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    LaunchedEffect(Unit) {
        val defaultBmp = MediaProcessor.loadDrawableBitmap(
            context,
            STUDIO_TEMPLATES.first().imageRes,
            1080
        )
        viewModel.ensureDefaultTemplateBitmapLoaded(defaultBmp)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = MediaProcessor.loadPreviewBitmap(context, uri, isVideo = false)
                viewModel.openMediaInEditor(uri, isVideo = false, bitmap = bmp)
                isEditorOpen = true
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = MultiClipStateHelper.loadClipsFromUris(
                    context = context,
                    uris = listOf(uri),
                    defaultPreset = editorState.effectPreset
                )
                viewModel.addClips(loaded)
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
                viewModel.addClips(loaded)
                viewModel.emitMessage("Added ${loaded.size} clip${if (loaded.size == 1) "" else "s"} to timeline!")
                isEditorOpen = true
            }
        }
    }

    val activePreview = previewTemplate
    if (activePreview != null) {
        TemplatePreviewOverlay(
            template = activePreview,
            onDismiss = { previewTemplate = null },
            onUseTemplate = { tpl ->
                scope.launch {
                    val bmp = MediaProcessor.loadDrawableBitmap(context, tpl.imageRes, 1080)
                    viewModel.openTemplateInEditor(tpl, bmp)
                    editorInitialTool = "motion"
                    previewTemplate = null
                    isEditorOpen = true
                }
            },
            onShareTemplate = { tpl ->
                MediaProcessor.shareToPlatform(
                    context = context,
                    platform = null,
                    mediaUri = null,
                    mimeType = "text/plain",
                    captionAndHashtags = "Check out '${tpl.title}' on ReelNova!"
                )
            }
        )
        return
    }

    if (showAnalytics) {
        BackHandler { showAnalytics = false }
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { pad ->
            Box(modifier = Modifier.fillMaxSize().padding(pad)) {
                AnalyticsScreen(
                    language = language,
                    projectsState = projectsState,
                    onOpenProject = { project ->
                        scope.launch {
                            val tpl = STUDIO_TEMPLATES.first()
                            val bmp = MediaProcessor.loadDrawableBitmap(context, tpl.imageRes, 1080)
                            viewModel.openExistingProject(project, bmp)
                            showAnalytics = false
                            isEditorOpen = true
                        }
                    },
                    onUpdateMetrics = viewModel::updateMetrics,
                    onDeleteProject = viewModel::deleteProject
                )
            }
        }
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
                    onAiAutoEdit = viewModel::runAiAutoEdit,
                    onClearAiError = viewModel::clearAiError,
                    onSelectPreset = viewModel::applyEffectPreset,
                    onTitleChange = viewModel::updateTitle,
                    onGoalChange = viewModel::updateGoalPrompt,
                    onBrightnessChange = viewModel::updateBrightness,
                    onContrastChange = viewModel::updateContrast,
                    onSaturationChange = viewModel::updateSaturation,
                    onVignetteChange = viewModel::updateVignette,
                    onOverlayCaptionToggle = viewModel::updateOverlayCaptionEnabled,
                    onCaptionChange = viewModel::updateCaption,
                    onHashtagsRawChange = viewModel::updateHashtagsFromRaw,
                    onSelectTrack = viewModel::selectMusicTrack,
                    onSelectCustomAudio = viewModel::selectCustomAudio,
                    onVoiceoverScriptChange = viewModel::updateVoiceoverScript,
                    onVoiceoverRecorded = viewModel::markVoiceoverRecorded,
                    onExportQualityChange = viewModel::updateExportQuality,
                    onSaveToCloud = { viewModel.saveEditorProjectToCloud() },
                    onSetExporting = viewModel::setExporting,
                    onSetLastExportedUri = viewModel::setLastExportedUri,
                    onSetLastExportedMedia = viewModel::setLastExportedUri,
                    onRecordShare = viewModel::recordShare,
                    onShowMessage = viewModel::emitMessage,
                    onSelectAspectRatio = viewModel::updateAspectRatio,
                    onSelectMotionEffect = viewModel::updateMotionEffect,
                    onSpeedChange = viewModel::updateSpeed,
                    onTrimChange = viewModel::updateTrimRange,
                    onRotate90 = viewModel::rotateBy90,
                    onToggleFlip = viewModel::toggleFlipHorizontal,
                    onFilmGrainChange = viewModel::updateFilmGrain,
                    onToggleLetterbox = viewModel::toggleLetterbox,
                    onBeatSplit = viewModel::bumpBeatSplit,
                    onSelectCaptionStyle = viewModel::updateCaptionStyle,
                    onAddMultipleClips = {
                        multiClipPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    },
                    onSelectClip = viewModel::selectClip,
                    onSplitSelectedClip = viewModel::splitSelectedClip,
                    onDuplicateSelectedClip = viewModel::duplicateSelectedClip,
                    onMoveSelectedClipLeft = viewModel::moveSelectedClipLeft,
                    onMoveSelectedClipRight = viewModel::moveSelectedClipRight,
                    onToggleMuteSelectedClip = viewModel::toggleMuteSelectedClip,
                    onDeleteSelectedClip = viewModel::deleteSelectedClip,
                    onUpdateSelectedClipDurationMs = viewModel::updateSelectedClipDurationMs,
                    canUndo = canUndo,
                    onUndo = viewModel::undoLastEdit,
                    onAddOverlay = viewModel::addOverlay,
                    onSelectOverlay = viewModel::selectOverlay,
                    onDeleteOverlay = viewModel::deleteOverlay,
                    onUpdateOverlay = viewModel::updateOverlay,
                    onUpdateSelectedTransition = viewModel::updateSelectedClipTransition,
                    onUpdateTransitionDuration = viewModel::updateSelectedClipTransitionDuration,
                    onApplyTransitionToAll = viewModel::applyTransitionToAll,
                    onAddOverlays = viewModel::addOverlays,
                    onFreezeClip = viewModel::insertFreezeClip,
                    onReverseClips = viewModel::reverseClips,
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
                    Column {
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
                                previewTemplate = STUDIO_TEMPLATES.firstOrNull { it.id == id } ?: STUDIO_TEMPLATES.first()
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
                        onAutoCut = {
                            scope.launch {
                                val tpl = STUDIO_TEMPLATES.first()
                                val bmp = MediaProcessor.loadDrawableBitmap(context, tpl.imageRes, 1080)
                                viewModel.openTemplateInEditor(tpl, bmp)
                                editorInitialTool = "autocut"
                                isEditorOpen = true
                            }
                        }
                    )

                    ReelNovaHomeTab.AI_LAB -> AiLabTab(
                        isFirebaseReady = true,
                        language = language,
                        messagesState = assistantMessagesState,
                        streamingReply = streamingAssistantText,
                        isBusy = isAssistantBusy,
                        errorMessage = assistantError,
                        onSendMessage = viewModel::sendAssistantMessage,
                        onClearChat = viewModel::clearAssistantChat,
                        onClearError = viewModel::clearAssistantError,
                        onShowMessage = viewModel::emitMessage,
                        onQuickPhotoEdit = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onQuickAutoCut = {
                            scope.launch {
                                val tpl = STUDIO_TEMPLATES.first()
                                val bmp = MediaProcessor.loadDrawableBitmap(context, tpl.imageRes, 1080)
                                viewModel.openTemplateInEditor(tpl, bmp)
                                editorInitialTool = "autocut"
                                isEditorOpen = true
                            }
                        },
                        onOpenCloudSetup = {}
                    )

                    ReelNovaHomeTab.PROJECTS -> ProjectsTab(
                        projectsState = projectsState,
                        isFirebaseReady = true,
                        onCreateNew = {
                            editorInitialTool = "motion"
                            isEditorOpen = true
                        },
                        onOpenProject = { project ->
                            scope.launch {
                                val tpl = STUDIO_TEMPLATES.first()
                                val bmp = MediaProcessor.loadDrawableBitmap(context, tpl.imageRes, 1080)
                                viewModel.openExistingProject(project, bmp)
                                isEditorOpen = true
                            }
                        },
                        onOpenCloudSetup = {}
                    )

                    ReelNovaHomeTab.ME -> MeProfileTab(
                        userName = user.displayName ?: "Creator",
                        userEmail = user.email,
                        isFirebaseReady = true,
                        language = language,
                        defaultQuality = defaultQuality,
                        onSelectLanguage = viewModel::setLanguage,
                        onSelectQuality = viewModel::setDefaultExportQuality,
                        onOpenAnalytics = { showAnalytics = true },
                        onOpenEditor = { isEditorOpen = true },
                        onOpenCloudSetupOrSignOut = { signOutFromApp(credentialManager, scope) }
                    )
                }
            }
        }
    }
}
