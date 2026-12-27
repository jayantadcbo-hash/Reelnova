package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.AutoFixHigh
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutFromApp
import com.example.core.AppLanguage
import com.example.core.NetworkMonitor
import com.example.core.PreferencesStore
import com.example.core.configureAppCheck
import com.example.core.stringsFor
import com.example.data.AiEngineRepository
import com.example.data.ReelNovaRepository
import com.example.data.STUDIO_TEMPLATES
import com.example.media.MediaProcessor
import com.example.ui.AnalyticsScreen
import com.example.ui.AssistantScreen
import com.example.ui.AuthScreen
import com.example.ui.EditorScreen
import com.example.ui.HomeScreen
import com.example.ui.MainViewModel
import com.example.ui.OfflineStudioShell
import com.example.ui.SettingsBottomSheet
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ReelNovaTheme
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private enum class StudioTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    STUDIO(Icons.Rounded.Home, Icons.Outlined.Home),
    CREATE(Icons.Rounded.AutoFixHigh, Icons.Outlined.AutoFixHigh),
    NOVA_AI(Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    ANALYTICS(Icons.Rounded.Insights, Icons.Outlined.Insights),
}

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
    val networkMonitor = remember(context) { NetworkMonitor(context.applicationContext) }
    val isOnline by networkMonitor.isOnline.collectAsStateWithLifecycle(initialValue = true)

    val viewModel: MainViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val repo = ReelNovaRepository(app)
                val ai = AiEngineRepository()
                val prefs = PreferencesStore(app)
                MainViewModel(
                    repository = repo,
                    aiEngine = ai,
                    preferencesStore = prefs,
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
    val assistantMessagesState by viewModel.assistantMessagesState.collectAsStateWithLifecycle()
    val streamingAssistantText by viewModel.streamingAssistantText.collectAsStateWithLifecycle()
    val isAssistantBusy by viewModel.isAssistantBusy.collectAsStateWithLifecycle()
    val assistantError by viewModel.assistantError.collectAsStateWithLifecycle()

    val strings = stringsFor(language)
    var currentTab by remember { mutableStateOf(StudioTab.STUDIO) }
    var showSettings by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Load default template bitmap once so Editor tab always starts with crisp live artwork
    LaunchedEffect(Unit) {
        val defaultBmp = MediaProcessor.loadDrawableBitmap(
            context,
            STUDIO_TEMPLATES.first().imageRes,
            1080
        )
        viewModel.ensureDefaultTemplateBitmapLoaded(defaultBmp)
    }

    // Zero-Permission Android Photo Picker launchers (Google Play Policy Compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = MediaProcessor.loadPreviewBitmap(context, uri, isVideo = false)
                viewModel.openMediaInEditor(uri, isVideo = false, bitmap = bmp)
                currentTab = StudioTab.CREATE
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val keyframe = MediaProcessor.loadPreviewBitmap(context, uri, isVideo = true)
                viewModel.openMediaInEditor(uri, isVideo = true, bitmap = keyframe)
                currentTab = StudioTab.CREATE
            }
        }
    }

    // Back handler on secondary tabs returns smoothly to Studio home tab
    if (currentTab != StudioTab.STUDIO) {
        BackHandler { currentTab = StudioTab.STUDIO }
    }

    fun tabLabel(tab: StudioTab): String = when (tab) {
        StudioTab.STUDIO -> strings.navStudio
        StudioTab.CREATE -> strings.navCreate
        StudioTab.NOVA_AI -> strings.navNovaAi
        StudioTab.ANALYTICS -> strings.navAnalytics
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
                        StudioTab.entries.forEach { tab ->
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
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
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
                        StudioTab.entries.forEach { tab ->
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
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                when (currentTab) {
                    StudioTab.STUDIO -> HomeScreen(
                        userName = user.displayName ?: "Creator",
                        language = language,
                        isOnline = isOnline,
                        projectsState = projectsState,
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
                                viewModel.openTemplateInEditor(tpl, bmp)
                                currentTab = StudioTab.CREATE
                            }
                        },
                        onOpenProject = { project ->
                            scope.launch {
                                val tpl = if (project.effectPreset.equals("GOLDEN_HOUR", true)) {
                                    STUDIO_TEMPLATES[1]
                                } else {
                                    STUDIO_TEMPLATES[0]
                                }
                                val bmp = MediaProcessor.loadDrawableBitmap(context, tpl.imageRes, 1080)
                                viewModel.openExistingProject(project, bmp)
                                currentTab = StudioTab.CREATE
                            }
                        },
                        onOpenSettings = { showSettings = true },
                        onCycleLanguage = {
                            val entries = AppLanguage.entries
                            val next = entries[(entries.indexOf(language) + 1) % entries.size]
                            viewModel.setLanguage(next)
                        }
                    )

                    StudioTab.CREATE -> EditorScreen(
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
                        onSelectCaptionStyle = viewModel::updateCaptionStyle
                    )

                    StudioTab.NOVA_AI -> AssistantScreen(
                        language = language,
                        messagesState = assistantMessagesState,
                        streamingReply = streamingAssistantText,
                        isBusy = isAssistantBusy,
                        errorMessage = assistantError,
                        onSendMessage = viewModel::sendAssistantMessage,
                        onClearChat = viewModel::clearAssistantChat,
                        onClearError = viewModel::clearAssistantError,
                        onShowMessage = viewModel::emitMessage
                    )

                    StudioTab.ANALYTICS -> AnalyticsScreen(
                        language = language,
                        projectsState = projectsState,
                        onOpenProject = { project ->
                            scope.launch {
                                val tpl = if (project.effectPreset.equals("GOLDEN_HOUR", true)) {
                                    STUDIO_TEMPLATES[1]
                                } else {
                                    STUDIO_TEMPLATES[0]
                                }
                                val bmp = MediaProcessor.loadDrawableBitmap(context, tpl.imageRes, 1080)
                                viewModel.openExistingProject(project, bmp)
                                currentTab = StudioTab.CREATE
                            }
                        },
                        onUpdateMetrics = viewModel::updateMetrics,
                        onDeleteProject = viewModel::deleteProject
                    )
                }
            }
        }
    }

    if (showSettings) {
        SettingsBottomSheet(
            userName = user.displayName ?: "Creator",
            userEmail = user.email,
            isOnline = isOnline,
            language = language,
            defaultExportQuality = defaultQuality,
            onSelectLanguage = viewModel::setLanguage,
            onSelectQuality = viewModel::setDefaultExportQuality,
            onSignOut = {
                showSettings = false
                signOutFromApp(credentialManager, scope)
            },
            onDismiss = { showSettings = false }
        )
    }
}
