package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.InstagramPink
import com.example.ui.theme.TikTokCyan
import com.example.ui.theme.YouTubeRed
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val preferredLanguage: String = "en",
    val defaultExportQuality: String = "4K",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CreativeProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Untitled Edit",
    val mediaType: String = "PHOTO", // "PHOTO" or "VIDEO"
    val effectPreset: String = "ORIGINAL",
    val brightness: Double = 0.0,
    val contrast: Double = 1.0,
    val saturation: Double = 1.0,
    val vignette: Double = 0.15,
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val musicTrackName: String = "Midnight Synth Pulse",
    val musicVibe: String = "Synthwave • 118 BPM",
    val voiceoverScript: String = "",
    val hasVoiceover: Boolean = false,
    val exportQuality: String = "4K",
    val language: String = "en",
    val sharedPlatforms: List<String> = emptyList(),
    val viewsCount: Long = 0L,
    val likesCount: Long = 0L,
    val sharesCount: Long = 0L,
    val status: String = "DRAFT", // "DRAFT", "EXPORTED", "SHARED"
    val aiSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AssistantMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user", // "user" or "model"
    val text: String = "",
    val language: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

enum class EffectPreset(
    val id: String,
    val label: String,
    val defaultBrightness: Float,
    val defaultContrast: Float,
    val defaultSaturation: Float,
    val defaultVignette: Float,
    val tintRed: Float = 1f,
    val tintGreen: Float = 1f,
    val tintBlue: Float = 1f,
    val swatchColor: Color
) {
    ORIGINAL("ORIGINAL", "Original", 0f, 1.0f, 1.0f, 0.0f, swatchColor = Color(0xFF7B7B99)),
    CYBER_NEON("CYBER_NEON", "Cyber Neon", 6f, 1.25f, 1.38f, 0.42f, 1.06f, 0.94f, 1.15f, Color(0xFFFF4D79)),
    GOLDEN_HOUR("GOLDEN_HOUR", "Golden Hour", 10f, 1.12f, 1.25f, 0.28f, 1.14f, 1.04f, 0.86f, Color(0xFFFFB74D)),
    MOODY_TEAL("MOODY_TEAL", "Moody Teal", -6f, 1.22f, 0.95f, 0.50f, 0.88f, 1.05f, 1.12f, Color(0xFF00E5B8)),
    VIBRANT_POP("VIBRANT_POP", "Vibrant Pop", 8f, 1.18f, 1.48f, 0.12f, 1.04f, 1.02f, 1.04f, Color(0xFF7C5CFF)),
    FILM_NOIR("FILM_NOIR", "Film Noir", -4f, 1.35f, 0.0f, 0.62f, 1.0f, 1.0f, 1.0f, Color(0xFFB3B3CB)),
    DREAMY_WARM("DREAMY_WARM", "Dreamy Warm", 14f, 0.95f, 1.15f, 0.22f, 1.10f, 1.01f, 0.92f, Color(0xFFFF8FAB)),
    CINEMA_FADE("CINEMA_FADE", "Cinema Fade", 4f, 0.90f, 0.82f, 0.45f, 1.02f, 0.99f, 1.06f, Color(0xFF5C6BC0));

    companion object {
        fun fromId(id: String?): EffectPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ORIGINAL
    }
}

data class TrendingTrack(
    val id: String,
    val title: String,
    val vibe: String,
    val bpm: Int,
    val baseFreqHz: Double,
    val chordMultipliers: List<Double>,
    val energyLabel: String
)

val TRENDING_TRACKS = listOf(
    TrendingTrack(
        id = "midnight_synth",
        title = "Midnight Synth Pulse",
        vibe = "Synthwave • 118 BPM",
        bpm = 118,
        baseFreqHz = 220.0,
        chordMultipliers = listOf(1.0, 1.2, 1.5, 1.8),
        energyLabel = "Trending"
    ),
    TrendingTrack(
        id = "golden_breeze",
        title = "Golden Coast Lo-Fi",
        vibe = "Chill Lo-Fi • 92 BPM",
        bpm = 92,
        baseFreqHz = 196.0,
        chordMultipliers = listOf(1.0, 1.25, 1.5, 1.875),
        energyLabel = "Travel"
    ),
    TrendingTrack(
        id = "monsoon_groove",
        title = "Monsoon Acoustic Flow",
        vibe = "Soft Indie • 104 BPM",
        bpm = 104,
        baseFreqHz = 246.94,
        chordMultipliers = listOf(1.0, 1.189, 1.498, 1.782),
        energyLabel = "Vibe"
    ),
    TrendingTrack(
        id = "hyper_beat",
        title = "Viral Beat Drop",
        vibe = "Electro Pop • 128 BPM",
        bpm = 128,
        baseFreqHz = 261.63,
        chordMultipliers = listOf(1.0, 1.25, 1.5, 2.0),
        energyLabel = "Hot"
    ),
    TrendingTrack(
        id = "cinema_horizon",
        title = "Cinema Horizon Pad",
        vibe = "Ambient • 84 BPM",
        bpm = 84,
        baseFreqHz = 174.61,
        chordMultipliers = listOf(1.0, 1.25, 1.5, 1.5),
        energyLabel = "Story"
    )
)

enum class SocialPlatform(
    val displayName: String,
    val shortName: String,
    val packageNames: List<String>,
    val accentColor: Color
) {
    INSTAGRAM(
        "Instagram",
        "IG",
        listOf("com.instagram.android"),
        InstagramPink
    ),
    TIKTOK(
        "TikTok",
        "TT",
        listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"),
        TikTokCyan
    ),
    FACEBOOK(
        "Facebook",
        "FB",
        listOf("com.facebook.katana"),
        FacebookBlue
    ),
    YOUTUBE(
        "YouTube",
        "YT",
        listOf("com.google.android.youtube"),
        YouTubeRed
    )
}

data class StudioTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    @DrawableRes val imageRes: Int,
    val preset: EffectPreset,
    val trackId: String,
    val goalHint: String
)

val STUDIO_TEMPLATES = listOf(
    StudioTemplate(
        id = "tpl_cyber",
        title = "Neon Night Reel",
        subtitle = "Cyber Neon • 118 BPM",
        imageRes = R.drawable.img_template_cinematic,
        preset = EffectPreset.CYBER_NEON,
        trackId = "midnight_synth",
        goalHint = "Fast-paced cyberpunk night street reel with bold contrast"
    ),
    StudioTemplate(
        id = "tpl_golden",
        title = "Golden Coast Story",
        subtitle = "Golden Hour • 92 BPM",
        imageRes = R.drawable.img_template_golden,
        preset = EffectPreset.GOLDEN_HOUR,
        trackId = "golden_breeze",
        goalHint = "Warm aesthetic coastal travel vlog with relaxed storytelling"
    )
)

data class AiAutoEditPlan(
    val title: String,
    val effectPreset: EffectPreset,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val vignette: Float,
    val caption: String,
    val hashtags: List<String>,
    val musicTrackName: String,
    val musicVibe: String,
    val voiceoverScript: String,
    val aiSummary: String
)
