package com.example.ui

import android.content.Context
import android.net.Uri
import com.example.data.EffectPreset
import com.example.data.TimelineClip
import com.example.media.MediaProcessor
import com.example.media.VideoExportEngine
import java.util.UUID

/**
 * Pure state helpers shared by both Online (MainViewModel) and Offline (OfflineStudioShell)
 * editors so multi-clip operations behave identically everywhere.
 */
object MultiClipStateHelper {

    fun makeSingleClipFromDraft(state: EditorDraftState): TimelineClip = TimelineClip(
        id = UUID.randomUUID().toString(),
        uri = state.mediaUri,
        templateResId = state.templateResId,
        isVideo = state.mediaType == "VIDEO",
        thumbnail = state.previewBitmap,
        label = state.title.ifBlank { "Clip 1" },
        durationMs = (state.durationSec.coerceIn(2, 60) * 1000L),
        trimStartFraction = state.trimStartFraction,
        trimEndFraction = state.trimEndFraction,
        speed = state.speed,
        rotationDegrees = state.rotationDegrees,
        flipHorizontal = state.flipHorizontal,
        effectPreset = state.effectPreset
    )

    fun effectiveClips(state: EditorDraftState): List<TimelineClip> =
        if (state.clips.isNotEmpty()) state.clips else listOf(makeSingleClipFromDraft(state))

    suspend fun loadClipsFromUris(
        context: Context,
        uris: List<Uri>,
        defaultPreset: EffectPreset
    ): List<TimelineClip> {
        val resolver = context.contentResolver
        return uris.mapIndexed { idx, uri ->
            val mime = resolver.getType(uri).orEmpty()
            val isVideo = mime.startsWith("video/")
            val thumb = MediaProcessor.loadPreviewBitmap(context, uri, isVideo = isVideo, maxDimension = 960)
            val duration = if (isVideo) {
                VideoExportEngine.readVideoDurationMs(context, uri)
            } else {
                3_000L
            }
            val label = uri.lastPathSegment?.substringAfterLast('/')?.take(24)
                ?: "${if (isVideo) "Video" else "Photo"} ${idx + 1}"
            TimelineClip(
                id = UUID.randomUUID().toString(),
                uri = uri,
                isVideo = isVideo,
                thumbnail = thumb,
                label = label,
                durationMs = duration,
                effectPreset = defaultPreset
            )
        }
    }

    fun selectClip(state: EditorDraftState, clipId: String): EditorDraftState {
        val list = effectiveClips(state)
        val clip = list.firstOrNull { it.id == clipId } ?: return state
        return state.copy(
            clips = list,
            selectedClipId = clip.id,
            mediaType = if (clip.isVideo) "VIDEO" else "PHOTO",
            mediaUri = clip.uri,
            templateResId = clip.templateResId,
            previewBitmap = clip.thumbnail,
            effectPreset = clip.effectPreset,
            trimStartFraction = clip.trimStartFraction,
            trimEndFraction = clip.trimEndFraction,
            speed = clip.speed,
            rotationDegrees = clip.rotationDegrees,
            flipHorizontal = clip.flipHorizontal,
            clipsCount = list.size.coerceAtLeast(1)
        )
    }

    fun addClips(state: EditorDraftState, newClips: List<TimelineClip>): EditorDraftState {
        if (newClips.isEmpty()) return state
        val merged = state.clips + newClips
        val firstNew = newClips.first()
        val totalSec = (merged.sumOf { it.trimmedDurationMs } / 1000L).toInt().coerceAtLeast(3)
        return state.copy(
            clips = merged,
            selectedClipId = firstNew.id,
            mediaType = if (firstNew.isVideo) "VIDEO" else "PHOTO",
            mediaUri = firstNew.uri,
            templateResId = firstNew.templateResId,
            previewBitmap = firstNew.thumbnail,
            trimStartFraction = firstNew.trimStartFraction,
            trimEndFraction = firstNew.trimEndFraction,
            speed = firstNew.speed,
            rotationDegrees = firstNew.rotationDegrees,
            flipHorizontal = firstNew.flipHorizontal,
            durationSec = totalSec,
            clipsCount = merged.size
        )
    }

    fun splitSelected(state: EditorDraftState): EditorDraftState {
        val list = effectiveClips(state).toMutableList()
        val idx = list.indexOfFirst { it.id == state.selectedClipId }.takeIf { it >= 0 } ?: 0
        val target = list.getOrNull(idx) ?: return state
        if (target.isVideo) {
            val mid = (target.trimStartFraction + target.trimEndFraction) / 2f
            val firstHalf = target.copy(
                id = UUID.randomUUID().toString(),
                trimEndFraction = mid.coerceIn(target.trimStartFraction + 0.05f, target.trimEndFraction - 0.05f)
            )
            val secondHalf = target.copy(
                id = UUID.randomUUID().toString(),
                trimStartFraction = mid.coerceIn(target.trimStartFraction + 0.05f, target.trimEndFraction - 0.05f)
            )
            list[idx] = firstHalf
            list.add(idx + 1, secondHalf)
        } else {
            val halfDur = (target.durationMs / 2L).coerceAtLeast(1_000L)
            val firstHalf = target.copy(id = UUID.randomUUID().toString(), durationMs = halfDur)
            val secondHalf = target.copy(id = UUID.randomUUID().toString(), durationMs = halfDur)
            list[idx] = firstHalf
            list.add(idx + 1, secondHalf)
        }
        return state.copy(
            clips = list,
            selectedClipId = list[idx + 1].id,
            clipsCount = list.size,
            durationSec = (list.sumOf { it.trimmedDurationMs } / 1000L).toInt().coerceAtLeast(3)
        )
    }

    fun duplicateSelected(state: EditorDraftState): EditorDraftState {
        val list = effectiveClips(state).toMutableList()
        val idx = list.indexOfFirst { it.id == state.selectedClipId }.takeIf { it >= 0 } ?: 0
        val target = list.getOrNull(idx) ?: return state
        val copy = target.copy(id = UUID.randomUUID().toString())
        list.add(idx + 1, copy)
        return state.copy(
            clips = list,
            selectedClipId = copy.id,
            clipsCount = list.size,
            durationSec = (list.sumOf { it.trimmedDurationMs } / 1000L).toInt().coerceAtLeast(3)
        )
    }

    fun moveSelected(state: EditorDraftState, delta: Int): EditorDraftState {
        val list = effectiveClips(state).toMutableList()
        val idx = list.indexOfFirst { it.id == state.selectedClipId }.takeIf { it >= 0 } ?: return state
        val targetIdx = idx + delta
        if (targetIdx !in list.indices) return state
        val item = list.removeAt(idx)
        list.add(targetIdx, item)
        return state.copy(clips = list, selectedClipId = item.id)
    }

    fun toggleMuteSelected(state: EditorDraftState): EditorDraftState {
        val list = effectiveClips(state).toMutableList()
        val idx = list.indexOfFirst { it.id == state.selectedClipId }.takeIf { it >= 0 } ?: return state
        val target = list[idx]
        list[idx] = target.copy(muteAudio = !target.muteAudio)
        return state.copy(clips = list)
    }

    fun deleteSelected(state: EditorDraftState): EditorDraftState {
        val list = effectiveClips(state).toMutableList()
        if (list.size <= 1) return state
        val idx = list.indexOfFirst { it.id == state.selectedClipId }.takeIf { it >= 0 } ?: 0
        list.removeAt(idx)
        val next = list.getOrNull(idx.coerceAtMost(list.lastIndex)) ?: return state
        return selectClip(state.copy(clips = list, durationSec = (list.sumOf { it.trimmedDurationMs } / 1000L).toInt().coerceAtLeast(3)), next.id)
    }

    fun updateSelectedDurationMs(state: EditorDraftState, durationMs: Long): EditorDraftState {
        val list = effectiveClips(state).toMutableList()
        val idx = list.indexOfFirst { it.id == state.selectedClipId }.takeIf { it >= 0 } ?: return state
        list[idx] = list[idx].copy(durationMs = durationMs.coerceIn(1_000L, 10_000L))
        return state.copy(
            clips = list,
            durationSec = (list.sumOf { it.trimmedDurationMs } / 1000L).toInt().coerceAtLeast(3)
        )
    }

    fun syncSelectedClip(state: EditorDraftState, updater: (TimelineClip) -> TimelineClip): EditorDraftState {
        if (state.clips.isEmpty()) return state
        val idx = state.clips.indexOfFirst { it.id == state.selectedClipId }.takeIf { it >= 0 } ?: 0
        val updatedList = state.clips.toMutableList()
        updatedList[idx] = updater(updatedList[idx])
        return state.copy(
            clips = updatedList,
            durationSec = (updatedList.sumOf { it.trimmedDurationMs } / 1000L).toInt().coerceAtLeast(3)
        )
    }

    fun applyTransitionToAll(
        state: EditorDraftState,
        transition: com.example.data.ClipTransition,
        durationMs: Long
    ): EditorDraftState {
        val list = effectiveClips(state).map {
            it.copy(transition = transition, transitionDurationMs = durationMs.coerceIn(150L, 1200L))
        }
        return state.copy(clips = list)
    }

    fun addOverlay(state: EditorDraftState, overlay: com.example.data.CanvasOverlay): EditorDraftState =
        state.copy(
            overlays = state.overlays + overlay,
            selectedOverlayId = overlay.id
        )

    fun updateOverlay(
        state: EditorDraftState,
        overlayId: String,
        updater: (com.example.data.CanvasOverlay) -> com.example.data.CanvasOverlay
    ): EditorDraftState = state.copy(
        overlays = state.overlays.map { if (it.id == overlayId) updater(it) else it }
    )

    fun deleteOverlay(state: EditorDraftState, overlayId: String): EditorDraftState {
        val remaining = state.overlays.filterNot { it.id == overlayId }
        val nextSelected = if (state.selectedOverlayId == overlayId) remaining.lastOrNull()?.id else state.selectedOverlayId
        return state.copy(overlays = remaining, selectedOverlayId = nextSelected)
    }

    fun addOverlays(state: EditorDraftState, newOverlays: List<com.example.data.CanvasOverlay>): EditorDraftState {
        if (newOverlays.isEmpty()) return state
        return state.copy(
            overlays = state.overlays + newOverlays,
            selectedOverlayId = newOverlays.last().id
        )
    }

    fun reverseClips(state: EditorDraftState): EditorDraftState {
        val list = effectiveClips(state)
        if (list.size < 2) return state
        return state.copy(clips = list.reversed())
    }

    fun insertFreezeClipAfterSelected(state: EditorDraftState, frameBitmap: android.graphics.Bitmap): EditorDraftState {
        val list = effectiveClips(state).toMutableList()
        val idx = list.indexOfFirst { it.id == state.selectedClipId }.takeIf { it >= 0 } ?: 0
        val source = list.getOrNull(idx) ?: return state
        val freezeClip = TimelineClip(
            id = UUID.randomUUID().toString(),
            uri = null,
            templateResId = null,
            isVideo = false,
            thumbnail = frameBitmap,
            label = "Freeze Frame",
            durationMs = 2_500L,
            effectPreset = source.effectPreset,
            rotationDegrees = source.rotationDegrees,
            flipHorizontal = source.flipHorizontal
        )
        list.add(idx + 1, freezeClip)
        return state.copy(
            clips = list,
            selectedClipId = freezeClip.id,
            mediaType = "PHOTO",
            mediaUri = null,
            previewBitmap = frameBitmap,
            clipsCount = list.size,
            durationSec = (list.sumOf { it.trimmedDurationMs } / 1000L).toInt().coerceAtLeast(3)
        )
    }
}
