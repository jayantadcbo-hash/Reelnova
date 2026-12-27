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

enum class MotionEffect(
    val id: String,
    val label: String,
    val badge: String,
    val accentColor: Color
) {
    NONE("NONE", "Static", "CLEAN", Color(0xFF7B7B99)),
    ZOOM_BEAT("ZOOM_BEAT", "Beat Zoom", "BEAT ZOOM", Color(0xFFFF4D79)),
    FLASH_CUT("FLASH_CUT", "Flash Cut", "FLASH", Color(0xFFFFD54F)),
    SHAKE("SHAKE", "Camera Shake", "SHAKE", Color(0xFF00E5B8)),
    RGB_GLITCH("RGB_GLITCH", "RGB Glitch", "GLITCH", Color(0xFF7C5CFF)),
    KEN_BURNS("KEN_BURNS", "Smooth Zoom", "SMOOTH", Color(0xFF4FC3F7)),
    CINEMA_FADE("CINEMA_FADE", "Cinema Fade", "FADE", Color(0xFFFF8FAB));

    companion object {
        fun fromId(id: String?): MotionEffect =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ZOOM_BEAT
    }
}

enum class AspectRatioPreset(
    val id: String,
    val label: String,
    val ratio: Float,
    val platformHint: String
) {
    REEL_9_16("9_16", "9:16", 9f / 16f, "Reels / TikTok"),
    PORTRAIT_4_5("4_5", "4:5", 4f / 5f, "IG Feed"),
    SQUARE_1_1("1_1", "1:1", 1f, "Square"),
    WIDE_16_9("16_9", "16:9", 16f / 9f, "YouTube")
}

enum class CaptionStylePreset(
    val id: String,
    val label: String
) {
    BOLD_POP("BOLD_POP", "Bold Pop"),
    NEON_GLOW("NEON_GLOW", "Neon Glow"),
    CINEMATIC_BOX("CINEMATIC_BOX", "Cinema Box"),
    MINIMAL_OUTLINE("MINIMAL_OUTLINE", "Minimal")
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
    val category: String,
    @DrawableRes val imageRes: Int,
    val preset: EffectPreset,
    val motionEffect: MotionEffect,
    val aspectRatio: AspectRatioPreset,
    val trackId: String,
    val durationSec: Int,
    val clipsCount: Int,
    val speed: Float,
    val filmGrain: Float,
    val letterbox: Boolean,
    val captionStyle: CaptionStylePreset,
    val defaultCaption: String,
    val goalHint: String
)

val TEMPLATE_CATEGORIES = listOf("All", "Trending", "Beat Sync", "Velocity", "Vlog", "Retro", "Glitch")

val STUDIO_TEMPLATES = listOf(
    StudioTemplate(
        id = "tpl_velocity_drift",
        title = "Midnight Velocity",
        subtitle = "Electro • 128 BPM",
        category = "Velocity",
        imageRes = R.drawable.img_template_velocity,
        preset = EffectPreset.CYBER_NEON,
        motionEffect = MotionEffect.ZOOM_BEAT,
        aspectRatio = AspectRatioPreset.REEL_9_16,
        trackId = "hyper_beat",
        durationSec = 12,
        clipsCount = 8,
        speed = 1.5f,
        filmGrain = 0.08f,
        letterbox = false,
        captionStyle = CaptionStylePreset.NEON_GLOW,
        defaultCaption = "NIGHT DRIFT ENERGY",
        goalHint = "High-energy velocity speed ramp reel synced to bass drops"
    ),
    StudioTemplate(
        id = "tpl_festival_glitch",
        title = "Drop Flash Glitch",
        subtitle = "Beat Drop • 128 BPM",
        category = "Glitch",
        imageRes = R.drawable.img_template_glitch,
        preset = EffectPreset.VIBRANT_POP,
        motionEffect = MotionEffect.RGB_GLITCH,
        aspectRatio = AspectRatioPreset.REEL_9_16,
        trackId = "hyper_beat",
        durationSec = 10,
        clipsCount = 9,
        speed = 1.25f,
        filmGrain = 0.10f,
        letterbox = false,
        captionStyle = CaptionStylePreset.BOLD_POP,
        defaultCaption = "WAIT FOR THE DROP",
        goalHint = "Concert laser RGB glitch beat-sync reel with flash cuts"
    ),
    StudioTemplate(
        id = "tpl_vintage_cafe",
        title = "35mm Rainy Story",
        subtitle = "Lo-Fi • 92 BPM",
        category = "Retro",
        imageRes = R.drawable.img_template_vintage,
        preset = EffectPreset.DREAMY_WARM,
        motionEffect = MotionEffect.CINEMA_FADE,
        aspectRatio = AspectRatioPreset.REEL_9_16,
        trackId = "golden_breeze",
        durationSec = 15,
        clipsCount = 5,
        speed = 0.75f,
        filmGrain = 0.35f,
        letterbox = true,
        captionStyle = CaptionStylePreset.CINEMATIC_BOX,
        defaultCaption = "rainy evening thoughts",
        goalHint = "Slow-motion 35mm nostalgic film aesthetic vlog with grain"
    ),
    StudioTemplate(
        id = "tpl_cyber",
        title = "Neon Beat Cuts",
        subtitle = "Synthwave • 118 BPM",
        category = "Beat Sync",
        imageRes = R.drawable.img_template_cinematic,
        preset = EffectPreset.CYBER_NEON,
        motionEffect = MotionEffect.FLASH_CUT,
        aspectRatio = AspectRatioPreset.REEL_9_16,
        trackId = "midnight_synth",
        durationSec = 12,
        clipsCount = 6,
        speed = 1.0f,
        filmGrain = 0.12f,
        letterbox = false,
        captionStyle = CaptionStylePreset.NEON_GLOW,
        defaultCaption = "CITY LIGHTS",
        goalHint = "Fast-paced cyberpunk night street reel with flash transitions"
    ),
    StudioTemplate(
        id = "tpl_golden",
        title = "Golden Coast Vlog",
        subtitle = "Chill • 92 BPM",
        category = "Vlog",
        imageRes = R.drawable.img_template_golden,
        preset = EffectPreset.GOLDEN_HOUR,
        motionEffect = MotionEffect.KEN_BURNS,
        aspectRatio = AspectRatioPreset.REEL_9_16,
        trackId = "golden_breeze",
        durationSec = 18,
        clipsCount = 5,
        speed = 1.0f,
        filmGrain = 0.05f,
        letterbox = false,
        captionStyle = CaptionStylePreset.MINIMAL_OUTLINE,
        defaultCaption = "chasing golden hour",
        goalHint = "Warm aesthetic coastal travel vlog with smooth zoom transitions"
    ),
    StudioTemplate(
        id = "tpl_shake_hype",
        title = "Hype Shake Edit",
        subtitle = "Electro • 128 BPM",
        category = "Trending",
        imageRes = R.drawable.img_studio_banner,
        preset = EffectPreset.MOODY_TEAL,
        motionEffect = MotionEffect.SHAKE,
        aspectRatio = AspectRatioPreset.REEL_9_16,
        trackId = "midnight_synth",
        durationSec = 9,
        clipsCount = 7,
        speed = 1.25f,
        filmGrain = 0.06f,
        letterbox = false,
        captionStyle = CaptionStylePreset.BOLD_POP,
        defaultCaption = "MAIN CHARACTER",
        goalHint = "Bold camera-shake trend template synced to heavy kicks"
    ),
    StudioTemplate(
        id = "tpl_noir_cinema",
        title = "Film Noir Drama",
        subtitle = "Ambient • 84 BPM",
        category = "Retro",
        imageRes = R.drawable.img_template_vintage,
        preset = EffectPreset.FILM_NOIR,
        motionEffect = MotionEffect.CINEMA_FADE,
        aspectRatio = AspectRatioPreset.PORTRAIT_4_5,
        trackId = "cinema_horizon",
        durationSec = 14,
        clipsCount = 4,
        speed = 0.75f,
        filmGrain = 0.42f,
        letterbox = true,
        captionStyle = CaptionStylePreset.CINEMATIC_BOX,
        defaultCaption = "SCENE 01 // MEMORY",
        goalHint = "High-contrast monochrome cinema reel with letterbox bars"
    ),
    StudioTemplate(
        id = "tpl_beat_travel",
        title = "Monsoon Beat Recap",
        subtitle = "Indie • 104 BPM",
        category = "Trending",
        imageRes = R.drawable.img_template_golden,
        preset = EffectPreset.VIBRANT_POP,
        motionEffect = MotionEffect.ZOOM_BEAT,
        aspectRatio = AspectRatioPreset.REEL_9_16,
        trackId = "monsoon_groove",
        durationSec = 16,
        clipsCount = 6,
        speed = 1.0f,
        filmGrain = 0.04f,
        letterbox = false,
        captionStyle = CaptionStylePreset.BOLD_POP,
        defaultCaption = "WEEKEND RECAP",
        goalHint = "Vibrant beat-synced recap template for reels and shorts"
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

enum class ClipTransition(
    val id: String,
    val label: String,
    val accentColor: Color
) {
    NONE("NONE", "None", Color(0xFF7B7B99)),
    FADE_BLACK("FADE_BLACK", "Fade Black", Color(0xFF334155)),
    FLASH_WHITE("FLASH_WHITE", "White Flash", Color(0xFFF59E0B)),
    ZOOM_PUNCH("ZOOM_PUNCH", "Zoom Punch", Color(0xFF00B8CC)),
    SLIDE_LEFT("SLIDE_LEFT", "Slide Left", Color(0xFF7C5CFF))
}

enum class OverlayType { TEXT, STICKER, PHOTO_PIP }

enum class OverlayAnimation(val id: String, val label: String) {
    NONE("NONE", "Static"),
    POP_IN("POP_IN", "Pop In"),
    FADE_IN_OUT("FADE_IN_OUT", "Fade"),
    SLIDE_UP("SLIDE_UP", "Slide Up"),
    PULSE("PULSE", "Pulse"),
    BOUNCE("BOUNCE", "Bounce")
}

enum class ChromaKeyColor(val id: String, val label: String, val colorArgb: Int) {
    NONE("NONE", "Off", 0x00000000),
    GREEN("GREEN", "Green", 0xFF00FF00.toInt()),
    BLUE("BLUE", "Blue", 0xFF0055FF.toInt()),
    BLACK("BLACK", "Black", 0xFF000000.toInt()),
    WHITE("WHITE", "White", 0xFFFFFFFF.toInt())
}

enum class PipMaskShape(val id: String, val label: String) {
    ROUNDED("ROUNDED", "Rounded"),
    CIRCLE("CIRCLE", "Circle"),
    RECT("RECT", "Square"),
    OVAL("OVAL", "Oval"),
    DIAMOND("DIAMOND", "Diamond")
}

enum class VoiceFxPreset(
    val id: String,
    val label: String,
    val pitch: Float,
    val speed: Float
) {
    NORMAL("NORMAL", "Normal", 1.0f, 1.0f),
    CHIPMUNK("CHIPMUNK", "Chipmunk", 1.65f, 1.12f),
    DEEP("DEEP", "Deep Bass", 0.70f, 0.94f),
    ROBOT("ROBOT", "Robot", 0.86f, 0.85f),
    FAST("FAST", "Fast Talk", 1.25f, 1.38f),
    CINEMA("CINEMA", "Slow Epic", 0.80f, 0.76f)
}

data class CanvasOverlay(
    val id: String,
    val type: OverlayType,
    val text: String = "",
    val bitmap: android.graphics.Bitmap? = null,
    val colorArgb: Int = 0xFFFFFFFF.toInt(),
    val captionStyle: CaptionStylePreset = CaptionStylePreset.BOLD_POP,
    val animation: OverlayAnimation = OverlayAnimation.POP_IN,
    val chromaKey: ChromaKeyColor = ChromaKeyColor.NONE,
    val chromaStrength: Float = 0.35f,
    val maskShape: PipMaskShape = PipMaskShape.ROUNDED,
    val posX: Float = 0.5f, // 0f..1f relative to canvas width
    val posY: Float = 0.5f, // 0f..1f relative to canvas height
    val scale: Float = 1.0f, // 0.4f..2.5f
    val opacity: Float = 1.0f, // 0.1f..1f
    val startFraction: Float = 0f, // 0f..1f of total video timeline
    val endFraction: Float = 1f, // 0f..1f of total video timeline
)

val STICKER_PRESETS = listOf(
    "🔥", "✨", "❤️", "💯",
    "⚡", "😂", "🎵", "👑",
    "⭐", "🎬", "🚀", "💥",
    "NEW", "VIRAL", "WAIT!", "LIKE"
)

data class TimelineClip(
    val id: String,
    val uri: android.net.Uri? = null,
    @DrawableRes val templateResId: Int? = null,
    val isVideo: Boolean = false,
    val thumbnail: android.graphics.Bitmap? = null,
    val label: String = "Clip",
    val durationMs: Long = 3_000L,
    val trimStartFraction: Float = 0f,
    val trimEndFraction: Float = 1f,
    val speed: Float = 1.0f,
    val rotationDegrees: Float = 0f,
    val flipHorizontal: Boolean = false,
    val muteAudio: Boolean = false,
    val effectPreset: EffectPreset = EffectPreset.ORIGINAL,
    val transition: ClipTransition = ClipTransition.NONE,
    val transitionDurationMs: Long = 450L,
    val textOverlay: String = ""
) {
    val trimmedDurationMs: Long
        get() {
            val span = (trimEndFraction - trimStartFraction).coerceIn(0.1f, 1f)
            return ((durationMs * span) / speed.coerceIn(0.5f, 2.0f)).toLong().coerceAtLeast(500L)
        }
}
