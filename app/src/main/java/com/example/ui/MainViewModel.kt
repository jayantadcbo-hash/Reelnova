package com.example.ui

import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.PreferencesStore
import com.example.data.AiEngineRepository
import com.example.data.AspectRatioPreset
import com.example.data.AssistantMessage
import com.example.data.CanvasOverlay
import com.example.data.CaptionStylePreset
import com.example.data.ClipTransition
import com.example.data.CreativeProject
import com.example.data.EffectPreset
import com.example.data.MotionEffect
import com.example.data.ReelNovaRepository
import com.example.data.STUDIO_TEMPLATES
import com.example.data.StudioTemplate
import com.example.data.TRENDING_TRACKS
import com.example.data.TimelineClip
import com.example.data.UserProfile
import com.example.media.MediaProcessor
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface StreamUiState<out T> {
    data object Loading : StreamUiState<Nothing>
    data class Success<T>(val data: T) : StreamUiState<T>
    data class Error(val message: String) : StreamUiState<Nothing>
}

data class EditorDraftState(
    val projectId: String = "",
    val title: String = "Untitled Edit",
    val mediaType: String = "PHOTO", // "PHOTO" or "VIDEO"
    val mediaUri: Uri? = null,
    val templateResId: Int? = null,
    val previewBitmap: Bitmap? = null,
    val effectPreset: EffectPreset = EffectPreset.CYBER_NEON,
    val brightness: Float = 0f,
    val contrast: Float = 1.0f,
    val saturation: Float = 1.0f,
    val vignette: Float = 0.15f,
    val overlayCaptionEnabled: Boolean = false,
    val caption: String = "",
    val captionStyle: CaptionStylePreset = CaptionStylePreset.BOLD_POP,
    val hashtags: List<String> = emptyList(),
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.REEL_9_16,
    val motionEffect: MotionEffect = MotionEffect.ZOOM_BEAT,
    val speed: Float = 1.0f,
    val durationSec: Int = 12,
    val clipsCount: Int = 6,
    val trimStartFraction: Float = 0f,
    val trimEndFraction: Float = 1f,
    val rotationDegrees: Float = 0f,
    val flipHorizontal: Boolean = false,
    val filmGrain: Float = 0f,
    val letterboxEnabled: Boolean = false,
    val musicTrackId: String = TRENDING_TRACKS.first().id,
    val musicTrackName: String = TRENDING_TRACKS.first().title,
    val musicVibe: String = TRENDING_TRACKS.first().vibe,
    val customAudioUri: Uri? = null,
    val customAudioName: String = "",
    val voiceoverScript: String = "",
    val hasVoiceover: Boolean = false,
    val exportQuality: String = "4K",
    val goalPrompt: String = "",
    val aiSummary: String = "",
    val status: String = "DRAFT",
    val sharedPlatforms: List<String> = emptyList(),
    val viewsCount: Long = 0L,
    val likesCount: Long = 0L,
    val sharesCount: Long = 0L,
    val isAiEditing: Boolean = false,
    val aiStatusText: String = "",
    val aiErrorMessage: String? = null,
    val isExporting: Boolean = false,
    val lastExportedUri: Uri? = null,
    val lastExportedMimeType: String = "image/jpeg",
    val isSavingCloud: Boolean = false,
    val clips: List<TimelineClip> = emptyList(),
    val selectedClipId: String? = null,
    val overlays: List<CanvasOverlay> = emptyList(),
    val selectedOverlayId: String? = null,
) {
    fun captionWithTags(): String = buildString {
        if (caption.isNotBlank()) append(caption.trim())
        if (hashtags.isNotEmpty()) {
            if (isNotEmpty()) append("\n\n")
            append(hashtags.joinToString(" "))
        }
    }
}

class MainViewModel(
    private val repository: ReelNovaRepository,
    private val aiEngine: AiEngineRepository,
    private val preferencesStore: PreferencesStore,
    val currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    userPhotoUrl: String?,
    initialLanguage: AppLanguage,
    initialExportQuality: String,
) : ViewModel() {

    private val _selectedLanguage = MutableStateFlow(initialLanguage)
    val selectedLanguage: StateFlow<AppLanguage> = _selectedLanguage.asStateFlow()

    private val _defaultQuality = MutableStateFlow(initialExportQuality)
    val defaultQuality: StateFlow<String> = _defaultQuality.asStateFlow()

    private val _editorState = MutableStateFlow(
        EditorDraftState(
            exportQuality = initialExportQuality,
            templateResId = STUDIO_TEMPLATES.first().imageRes
        )
    )
    val editorState: StateFlow<EditorDraftState> = _editorState.asStateFlow()

    private val undoStack = ArrayDeque<EditorDraftState>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private fun pushUndoSnapshot() {
        if (undoStack.size >= 15) undoStack.removeFirst()
        undoStack.addLast(_editorState.value)
        _canUndo.value = undoStack.isNotEmpty()
    }

    fun undoLastEdit() {
        if (undoStack.isNotEmpty()) {
            _editorState.value = undoStack.removeLast()
            _canUndo.value = undoStack.isNotEmpty()
        }
    }

    private val _streamingAssistantText = MutableStateFlow<String?>(null)
    val streamingAssistantText: StateFlow<String?> = _streamingAssistantText.asStateFlow()

    private val _isAssistantBusy = MutableStateFlow(false)
    val isAssistantBusy: StateFlow<Boolean> = _isAssistantBusy.asStateFlow()

    private val _assistantError = MutableStateFlow<String?>(null)
    val assistantError: StateFlow<String?> = _assistantError.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val userProfileState: StateFlow<StreamUiState<UserProfile?>> =
        repository.observeProfile(currentUserId)
            .map<UserProfile?, StreamUiState<UserProfile?>> { profile ->
                StreamUiState.Success(profile)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing user profile", root)
                emit(StreamUiState.Error(root.message ?: "Failed to load profile"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamUiState.Loading)

    val projectsState: StateFlow<StreamUiState<List<CreativeProject>>> =
        repository.observeProjects(currentUserId)
            .map<List<CreativeProject>, StreamUiState<List<CreativeProject>>> { list ->
                StreamUiState.Success(list)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing projects", root)
                emit(StreamUiState.Error(root.message ?: "Failed to sync cloud projects"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamUiState.Loading)

    val assistantMessagesState: StateFlow<StreamUiState<List<AssistantMessage>>> =
        repository.observeAssistantMessages(currentUserId)
            .map<List<AssistantMessage>, StreamUiState<List<AssistantMessage>>> { list ->
                StreamUiState.Success(list)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing assistant messages", root)
                emit(StreamUiState.Error(root.message ?: "Failed to load chat history"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamUiState.Loading)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                displayName = userDisplayName,
                email = userEmail,
                photoUrl = userPhotoUrl,
                defaultLanguage = initialLanguage.code,
                defaultQuality = initialExportQuality
            )
        }
        viewModelScope.launch {
            preferencesStore.languageFlow.collect { lang ->
                _selectedLanguage.value = lang
            }
        }
        viewModelScope.launch {
            preferencesStore.exportQualityFlow.collect { q ->
                _defaultQuality.value = q
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        _selectedLanguage.value = language
        viewModelScope.launch {
            preferencesStore.setLanguage(language)
            repository.updateUserPreferences(language.code, _defaultQuality.value)
        }
    }

    fun setDefaultExportQuality(quality: String) {
        val normalized = if (quality == "1080p") "1080p" else "4K"
        _defaultQuality.value = normalized
        _editorState.update { it.copy(exportQuality = normalized) }
        viewModelScope.launch {
            preferencesStore.setExportQuality(normalized)
            repository.updateUserPreferences(_selectedLanguage.value.code, normalized)
        }
    }

    fun emitMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    fun openMediaInEditor(uri: Uri, isVideo: Boolean, bitmap: Bitmap?) {
        _editorState.value = EditorDraftState(
            title = if (isVideo) "New Video Reel" else "New Photo Edit",
            mediaType = if (isVideo) "VIDEO" else "PHOTO",
            mediaUri = uri,
            templateResId = null,
            previewBitmap = bitmap,
            effectPreset = EffectPreset.ORIGINAL,
            brightness = 0f,
            contrast = 1.0f,
            saturation = 1.0f,
            vignette = 0.08f,
            exportQuality = _defaultQuality.value
        )
    }

    fun openTemplateInEditor(template: StudioTemplate, bitmap: Bitmap?) {
        val track = TRENDING_TRACKS.firstOrNull { it.id == template.trackId } ?: TRENDING_TRACKS.first()
        _editorState.value = EditorDraftState(
            title = template.title,
            mediaType = "PHOTO",
            mediaUri = null,
            templateResId = template.imageRes,
            previewBitmap = bitmap,
            effectPreset = template.preset,
            brightness = template.preset.defaultBrightness,
            contrast = template.preset.defaultContrast,
            saturation = template.preset.defaultSaturation,
            vignette = template.preset.defaultVignette,
            aspectRatio = template.aspectRatio,
            motionEffect = template.motionEffect,
            speed = template.speed,
            durationSec = template.durationSec,
            clipsCount = template.clipsCount,
            filmGrain = template.filmGrain,
            letterboxEnabled = template.letterbox,
            captionStyle = template.captionStyle,
            overlayCaptionEnabled = template.defaultCaption.isNotBlank(),
            caption = template.defaultCaption,
            musicTrackId = track.id,
            musicTrackName = track.title,
            musicVibe = track.vibe,
            goalPrompt = template.goalHint,
            exportQuality = _defaultQuality.value
        )
    }

    fun ensureDefaultTemplateBitmapLoaded(bitmap: Bitmap?) {
        if (_editorState.value.previewBitmap == null && _editorState.value.mediaUri == null && bitmap != null) {
            _editorState.update { it.copy(previewBitmap = bitmap) }
        }
    }

    fun openExistingProject(project: CreativeProject, fallbackBitmap: Bitmap?) {
        val preset = EffectPreset.fromId(project.effectPreset)
        val track = TRENDING_TRACKS.firstOrNull { it.title == project.musicTrackName } ?: TRENDING_TRACKS.first()
        _editorState.value = EditorDraftState(
            projectId = project.id,
            title = project.title,
            mediaType = project.mediaType,
            mediaUri = null,
            templateResId = if (preset == EffectPreset.GOLDEN_HOUR) {
                STUDIO_TEMPLATES.getOrNull(1)?.imageRes
            } else {
                STUDIO_TEMPLATES.first().imageRes
            },
            previewBitmap = fallbackBitmap,
            effectPreset = preset,
            brightness = project.brightness.toFloat(),
            contrast = project.contrast.toFloat(),
            saturation = project.saturation.toFloat(),
            vignette = project.vignette.toFloat(),
            caption = project.caption,
            hashtags = project.hashtags,
            musicTrackId = track.id,
            musicTrackName = project.musicTrackName,
            musicVibe = project.musicVibe,
            voiceoverScript = project.voiceoverScript,
            hasVoiceover = project.hasVoiceover,
            exportQuality = project.exportQuality,
            aiSummary = project.aiSummary,
            status = project.status,
            sharedPlatforms = project.sharedPlatforms,
            viewsCount = project.viewsCount,
            likesCount = project.likesCount,
            sharesCount = project.sharesCount
        )
    }

    fun applyEffectPreset(preset: EffectPreset) {
        _editorState.update { current ->
            val updated = current.copy(
                effectPreset = preset,
                brightness = preset.defaultBrightness,
                contrast = preset.defaultContrast,
                saturation = preset.defaultSaturation,
                vignette = preset.defaultVignette
            )
            MultiClipStateHelper.syncSelectedClip(updated) { it.copy(effectPreset = preset) }
        }
    }

    fun updateTitle(title: String) = _editorState.update { it.copy(title = title.take(120)) }
    fun updateGoalPrompt(goal: String) = _editorState.update { it.copy(goalPrompt = goal.take(240)) }
    fun updateBrightness(v: Float) = _editorState.update { it.copy(brightness = v.coerceIn(-60f, 60f)) }
    fun updateContrast(v: Float) = _editorState.update { it.copy(contrast = v.coerceIn(0.5f, 2.0f)) }
    fun updateSaturation(v: Float) = _editorState.update { it.copy(saturation = v.coerceIn(0f, 2.0f)) }
    fun updateVignette(v: Float) = _editorState.update { it.copy(vignette = v.coerceIn(0f, 1.0f)) }
    fun updateOverlayCaptionEnabled(enabled: Boolean) = _editorState.update { it.copy(overlayCaptionEnabled = enabled) }
    fun updateCaption(caption: String) = _editorState.update { it.copy(caption = caption.take(1000)) }
    fun updateCaptionStyle(style: CaptionStylePreset) = _editorState.update { it.copy(captionStyle = style) }
    fun updateAspectRatio(ratio: AspectRatioPreset) = _editorState.update { it.copy(aspectRatio = ratio) }
    fun updateMotionEffect(effect: MotionEffect) = _editorState.update { it.copy(motionEffect = effect) }
    fun updateSpeed(speed: Float) = _editorState.update { current ->
        val clamped = speed.coerceIn(0.5f, 2.0f)
        MultiClipStateHelper.syncSelectedClip(current.copy(speed = clamped)) { it.copy(speed = clamped) }
    }
    fun updateTrimRange(start: Float, end: Float) = _editorState.update { current ->
        val s = start.coerceIn(0f, 0.85f)
        val e = end.coerceIn((s + 0.1f).coerceAtMost(1f), 1f)
        MultiClipStateHelper.syncSelectedClip(current.copy(trimStartFraction = s, trimEndFraction = e)) {
            it.copy(trimStartFraction = s, trimEndFraction = e)
        }
    }
    fun rotateBy90() = _editorState.update { current ->
        val next = (current.rotationDegrees + 90f) % 360f
        MultiClipStateHelper.syncSelectedClip(current.copy(rotationDegrees = next)) { it.copy(rotationDegrees = next) }
    }
    fun toggleFlipHorizontal() = _editorState.update { current ->
        val next = !current.flipHorizontal
        MultiClipStateHelper.syncSelectedClip(current.copy(flipHorizontal = next)) { it.copy(flipHorizontal = next) }
    }
    fun updateFilmGrain(grain: Float) = _editorState.update { it.copy(filmGrain = grain.coerceIn(0f, 1f)) }
    fun toggleLetterbox() = _editorState.update { it.copy(letterboxEnabled = !it.letterboxEnabled) }
    fun bumpBeatSplit() = _editorState.update { current ->
        MultiClipStateHelper.splitSelected(current)
    }
    fun addClips(newClips: List<TimelineClip>) {
        pushUndoSnapshot()
        _editorState.update { current -> MultiClipStateHelper.addClips(current, newClips) }
    }
    fun selectClip(clipId: String) = _editorState.update { current ->
        MultiClipStateHelper.selectClip(current, clipId)
    }
    fun splitSelectedClip() {
        pushUndoSnapshot()
        _editorState.update { current -> MultiClipStateHelper.splitSelected(current) }
    }
    fun duplicateSelectedClip() {
        pushUndoSnapshot()
        _editorState.update { current -> MultiClipStateHelper.duplicateSelected(current) }
    }
    fun moveSelectedClipLeft() {
        pushUndoSnapshot()
        _editorState.update { current -> MultiClipStateHelper.moveSelected(current, -1) }
    }
    fun moveSelectedClipRight() {
        pushUndoSnapshot()
        _editorState.update { current -> MultiClipStateHelper.moveSelected(current, +1) }
    }
    fun toggleMuteSelectedClip() {
        pushUndoSnapshot()
        _editorState.update { current -> MultiClipStateHelper.toggleMuteSelected(current) }
    }
    fun deleteSelectedClip() {
        pushUndoSnapshot()
        _editorState.update { current -> MultiClipStateHelper.deleteSelected(current) }
    }
    fun updateSelectedClipDurationMs(durationMs: Long) = _editorState.update { current ->
        MultiClipStateHelper.updateSelectedDurationMs(current, durationMs)
    }
    fun updateSelectedClipTransition(transition: ClipTransition) {
        pushUndoSnapshot()
        _editorState.update { current ->
            val ensured = if (current.clips.isEmpty()) {
                current.copy(clips = MultiClipStateHelper.effectiveClips(current))
            } else current
            MultiClipStateHelper.syncSelectedClip(ensured) { it.copy(transition = transition) }
        }
    }
    fun updateSelectedClipTransitionDuration(durationMs: Long) = _editorState.update { current ->
        val ensured = if (current.clips.isEmpty()) {
            current.copy(clips = MultiClipStateHelper.effectiveClips(current))
        } else current
        MultiClipStateHelper.syncSelectedClip(ensured) {
            it.copy(transitionDurationMs = durationMs.coerceIn(150L, 1200L))
        }
    }
    fun applyTransitionToAll(transition: ClipTransition, durationMs: Long) {
        pushUndoSnapshot()
        _editorState.update { current ->
            MultiClipStateHelper.applyTransitionToAll(current, transition, durationMs)
        }
    }
    fun addOverlay(overlay: CanvasOverlay) {
        pushUndoSnapshot()
        _editorState.update { current -> MultiClipStateHelper.addOverlay(current, overlay) }
    }
    fun addOverlays(newOverlays: List<CanvasOverlay>) {
        if (newOverlays.isEmpty()) return
        pushUndoSnapshot()
        _editorState.update { current -> MultiClipStateHelper.addOverlays(current, newOverlays) }
    }
    fun reverseClips() {
        pushUndoSnapshot()
        _editorState.update { current -> MultiClipStateHelper.reverseClips(current) }
    }
    fun insertFreezeClip(frameBitmap: android.graphics.Bitmap) {
        pushUndoSnapshot()
        _editorState.update { current -> MultiClipStateHelper.insertFreezeClipAfterSelected(current, frameBitmap) }
    }
    fun selectOverlay(overlayId: String) = _editorState.update { current ->
        current.copy(selectedOverlayId = overlayId)
    }
    fun deleteOverlay(overlayId: String) {
        pushUndoSnapshot()
        _editorState.update { current -> MultiClipStateHelper.deleteOverlay(current, overlayId) }
    }
    fun updateOverlay(overlayId: String, updater: (CanvasOverlay) -> CanvasOverlay) = _editorState.update { current ->
        MultiClipStateHelper.updateOverlay(current, overlayId, updater)
    }
    fun updateHashtagsFromRaw(raw: String) {
        val parsed = raw.split(Regex("[\\s,]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { if (it.startsWith("#")) it else "#$it" }
            .distinct()
            .take(20)
        _editorState.update { it.copy(hashtags = parsed) }
    }
    fun updateVoiceoverScript(script: String) = _editorState.update { it.copy(voiceoverScript = script.take(1200)) }
    fun markVoiceoverRecorded(recorded: Boolean) = _editorState.update { it.copy(hasVoiceover = recorded) }
    fun updateExportQuality(quality: String) = _editorState.update {
        it.copy(exportQuality = if (quality == "1080p") "1080p" else "4K")
    }
    fun selectMusicTrack(trackId: String, name: String, vibe: String) = _editorState.update {
        it.copy(
            musicTrackId = trackId,
            musicTrackName = name,
            musicVibe = vibe,
            customAudioUri = null,
            customAudioName = ""
        )
    }
    fun selectCustomAudio(uri: Uri, displayName: String) = _editorState.update {
        it.copy(
            musicTrackId = "local",
            musicTrackName = displayName.take(100),
            musicVibe = "Custom Audio",
            customAudioUri = uri,
            customAudioName = displayName
        )
    }
    fun clearAiError() = _editorState.update { it.copy(aiErrorMessage = null) }
    fun clearAssistantError() { _assistantError.value = null }

    fun runAiAutoEdit() {
        val current = _editorState.value
        if (current.isAiEditing) return
        viewModelScope.launch {
            _editorState.update {
                it.copy(
                    isAiEditing = true,
                    aiStatusText = "Starting Gemini Vision analysis…",
                    aiErrorMessage = null
                )
            }
            try {
                val aiBitmap = current.previewBitmap?.let { MediaProcessor.prepareForAi(it, 768) }
                val plan = aiEngine.generateAutoEditPlan(
                    previewBitmap = aiBitmap,
                    mediaType = current.mediaType,
                    goalPrompt = current.goalPrompt,
                    language = _selectedLanguage.value,
                    onStatusUpdate = { status ->
                        _editorState.update { it.copy(aiStatusText = status) }
                    }
                )
                val matchedTrack = TRENDING_TRACKS.firstOrNull { it.title == plan.musicTrackName }
                    ?: TRENDING_TRACKS.first()
                _editorState.update {
                    it.copy(
                        title = plan.title,
                        effectPreset = plan.effectPreset,
                        brightness = plan.brightness,
                        contrast = plan.contrast,
                        saturation = plan.saturation,
                        vignette = plan.vignette,
                        caption = plan.caption,
                        hashtags = plan.hashtags,
                        musicTrackId = matchedTrack.id,
                        musicTrackName = plan.musicTrackName,
                        musicVibe = plan.musicVibe,
                        voiceoverScript = plan.voiceoverScript,
                        aiSummary = plan.aiSummary,
                        isAiEditing = false,
                        aiStatusText = "",
                        aiErrorMessage = null
                    )
                }
                emitMessage("AI auto-edit applied: ${plan.effectPreset.label}")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI auto-edit timed out", e)
                _editorState.update {
                    it.copy(
                        isAiEditing = false,
                        aiStatusText = "",
                        aiErrorMessage = "AI analysis timed out. Please retry."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI auto-edit failed", e)
                _editorState.update {
                    it.copy(
                        isAiEditing = false,
                        aiStatusText = "",
                        aiErrorMessage = e.localizedMessage ?: "AI auto-edit failed. Check connection and try again."
                    )
                }
            }
        }
    }

    fun saveEditorProjectToCloud(overrideStatus: String? = null, onSaved: (String) -> Unit = {}) {
        val state = _editorState.value
        viewModelScope.launch {
            _editorState.update { it.copy(isSavingCloud = true) }
            val nextStatus = overrideStatus ?: state.status
            val model = CreativeProject(
                id = state.projectId,
                userId = currentUserId,
                title = state.title,
                mediaType = state.mediaType,
                effectPreset = state.effectPreset.id,
                brightness = state.brightness.toDouble(),
                contrast = state.contrast.toDouble(),
                saturation = state.saturation.toDouble(),
                vignette = state.vignette.toDouble(),
                caption = state.caption,
                hashtags = state.hashtags,
                musicTrackName = state.musicTrackName,
                musicVibe = state.musicVibe,
                voiceoverScript = state.voiceoverScript,
                hasVoiceover = state.hasVoiceover,
                exportQuality = state.exportQuality,
                language = _selectedLanguage.value.code,
                sharedPlatforms = state.sharedPlatforms,
                viewsCount = state.viewsCount,
                likesCount = state.likesCount,
                sharesCount = state.sharesCount,
                status = nextStatus,
                aiSummary = state.aiSummary
            )
            val result = repository.saveProject(model)
            _editorState.update { it.copy(isSavingCloud = false) }
            result.onSuccess { docId ->
                _editorState.update { it.copy(projectId = docId, status = nextStatus) }
                onSaved(docId)
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "Failed to sync project.")
            }
        }
    }

    fun setExporting(exporting: Boolean) {
        _editorState.update { it.copy(isExporting = exporting) }
    }

    fun setLastExportedUri(uri: Uri?, mimeType: String = "image/jpeg") {
        _editorState.update { it.copy(lastExportedUri = uri, lastExportedMimeType = mimeType) }
    }

    fun recordShare(platformName: String) {
        val state = _editorState.value
        if (state.projectId.isBlank()) {
            saveEditorProjectToCloud(overrideStatus = "SHARED") { newId ->
                viewModelScope.launch {
                    repository.recordProjectShare(newId, platformName, state.sharedPlatforms, state.sharesCount)
                        .onSuccess {
                            _editorState.update {
                                it.copy(
                                    sharedPlatforms = (it.sharedPlatforms + platformName).distinct(),
                                    sharesCount = it.sharesCount + 1L,
                                    status = "SHARED"
                                )
                            }
                        }
                }
            }
            return
        }
        viewModelScope.launch {
            repository.recordProjectShare(
                state.projectId,
                platformName,
                state.sharedPlatforms,
                state.sharesCount
            ).onSuccess {
                _editorState.update {
                    it.copy(
                        sharedPlatforms = (it.sharedPlatforms + platformName).distinct(),
                        sharesCount = it.sharesCount + 1L,
                        status = "SHARED"
                    )
                }
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "Could not log share event.")
            }
        }
    }

    fun updateMetrics(projectId: String, views: Long, likes: Long, shares: Long) {
        viewModelScope.launch {
            repository.updateProjectMetrics(projectId, views, likes, shares)
                .onSuccess {
                    if (_editorState.value.projectId == projectId) {
                        _editorState.update {
                            it.copy(viewsCount = views, likesCount = likes, sharesCount = shares)
                        }
                    }
                    emitMessage("Analytics updated!")
                }
                .onFailure { err ->
                    emitMessage(err.localizedMessage ?: "Failed to update stats.")
                }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
                .onSuccess {
                    if (_editorState.value.projectId == projectId) {
                        _editorState.update { it.copy(projectId = "") }
                    }
                    emitMessage("Project deleted.")
                }
                .onFailure { err ->
                    emitMessage(err.localizedMessage ?: "Failed to delete project.")
                }
        }
    }

    fun sendAssistantMessage(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() || _isAssistantBusy.value) return
        val lang = _selectedLanguage.value
        val currentHistory = (assistantMessagesState.value as? StreamUiState.Success)?.data.orEmpty()

        viewModelScope.launch {
            _isAssistantBusy.value = true
            _assistantError.value = null
            _streamingAssistantText.value = ""

            repository.addAssistantMessage(role = "user", text = trimmed, language = lang.code)

            try {
                val reply = aiEngine.streamAssistantReply(
                    historyMessages = currentHistory,
                    userMessage = trimmed,
                    language = lang,
                    onChunk = { accumulated ->
                        _streamingAssistantText.value = accumulated
                    }
                )
                _streamingAssistantText.value = null
                if (reply.isNotBlank()) {
                    repository.addAssistantMessage(role = "model", text = reply, language = lang.code)
                } else {
                    _assistantError.value = "Nova AI returned an empty response. Please try again."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Assistant stream timed out", e)
                _streamingAssistantText.value = null
                _assistantError.value = "Nova AI timed out. Please try again."
            } catch (e: CancellationException) {
                _streamingAssistantText.value = null
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Assistant stream failed", e)
                _streamingAssistantText.value = null
                _assistantError.value = e.localizedMessage ?: "Failed to reach Nova AI."
            } finally {
                _isAssistantBusy.value = false
            }
        }
    }

    fun clearAssistantChat() {
        val ids = (assistantMessagesState.value as? StreamUiState.Success)?.data?.map { it.id }.orEmpty()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.clearAssistantMessages(ids)
                .onSuccess { emitMessage("Chat cleared.") }
                .onFailure { emitMessage("Failed to clear chat.") }
        }
    }
}
