package com.example.model

import kotlinx.serialization.Serializable

@Serializable
enum class EditingStyle(
    val displayName: String,
    val subtitle: String,
    val aspectHint: String,
    val pacingNote: String
) {
    YOUTUBE_PRO(
        displayName = "YouTube Pro",
        subtitle = "Crisp retention cuts, hook intro & clean lower-thirds",
        aspectHint = "16:9 Widescreen",
        pacingNote = "Balanced narrative pacing with punch-in zooms and B-roll beats"
    ),
    REELS_SHORTS(
        displayName = "Reels / Shorts",
        subtitle = "High-energy vertical cuts, kinetic captions & speed ramps",
        aspectHint = "9:16 Vertical",
        pacingNote = "Rapid 1.5-3s cut cadence with word-by-word animated subtitles"
    ),
    CINEMATIC_DOC(
        displayName = "Cinematic Doc",
        subtitle = "Film LUT grading, slow-mo emotional beats & serif titles",
        aspectHint = "2.39:1 / 16:9 Cinema",
        pacingNote = "Breathing pauses, crossfades, ambient swells & documentary pacing"
    )
}

@Serializable
enum class CaptionLanguage(val displayName: String, val code: String) {
    ENGLISH("English", "en"),
    HINDI("Hindi (हिन्दी)", "hi"),
    HINGLISH("Hinglish", "hi-Latn")
}

@Serializable
enum class SubtitleStyle(val displayName: String, val previewLabel: String) {
    GOLD_POP("24K Gold Pop", "HIGHLIGHT"),
    MINIMAL_LUXE("Minimal Luxe", "Editorial"),
    KINETIC_NEON("Kinetic Bold", "IMPACT"),
    DOCU_SERIF("Docu Cinema", "Classic")
}

@Serializable
enum class LutPreset(
    val displayName: String,
    val shortCode: String,
    val saturation: Float,
    val contrast: Float,
    val warmth: Float
) {
    ORIGINAL("Original", "RAW", 1.0f, 1.0f, 0.0f),
    OBSIDIAN_GOLD("Obsidian Gold", "GLD", 1.12f, 1.18f, 0.16f),
    TEAL_AMBER("Teal & Amber", "T&A", 1.15f, 1.14f, 0.08f),
    DOCU_FILM("Docu Film", "DOC", 0.92f, 1.10f, 0.05f),
    VIBRANT_CREATOR("Vibrant Creator", "VBR", 1.25f, 1.10f, 0.04f),
    NOIR_CONTRAST("Noir Gold", "NOR", 0.35f, 1.28f, 0.06f)
}

@Serializable
enum class TransitionType(val displayName: String) {
    CUT("Hard Cut"),
    CROSSFADE("Crossfade"),
    WHIP_PAN("Whip Pan"),
    FLASH("Flash"),
    GLITCH("Glitch"),
    ZOOM("Zoom")
}

@Serializable
enum class CameraEffect(val displayName: String) {
    NONE("Static"),
    ZOOM_IN("Zoom In"),
    ZOOM_OUT("Zoom Out"),
    SHAKE("Handheld Shake"),
    SPEED_RAMP("Speed Ramp"),
    SLOW_MO("Smooth Slow-Mo")
}

@Serializable
enum class ExportResolution(val label: String, val shortName: String, val heightPx: Int, val bitrateBps: Int) {
    HD_720P("720p HD", "720p", 720, 6_000_000),
    FHD_1080P("1080p Full HD", "1080p", 1080, 12_000_000),
    QHD_2K("2K QHD", "2K", 1440, 22_000_000),
    UHD_4K("4K Ultra HD", "4K", 2160, 40_000_000)
}

@Serializable
enum class ExportFps(val fps: Int, val label: String) {
    FPS_30(30, "30 FPS"),
    FPS_60(60, "60 FPS")
}

@Serializable
data class SceneCut(
    val id: Int,
    val startMs: Long,
    val endMs: Long,
    val keep: Boolean = true,
    val label: String = "",
    val reason: String = "",
    val transition: TransitionType = TransitionType.CUT,
    val cameraEffect: CameraEffect = CameraEffect.NONE,
    val speedMultiplier: Float = 1.0f
)

@Serializable
data class CaptionSegment(
    val id: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val emoji: String = ""
)

@Serializable
data class BRollSuggestion(
    val id: Int,
    val timestampMs: Long,
    val durationMs: Long,
    val prompt: String,
    val purpose: String,
    val generatedImagePath: String? = null
)

@Serializable
data class SfxCue(
    val timestampMs: Long,
    val cueName: String,
    val category: String
)

@Serializable
data class AiEditPlan(
    val title: String = "",
    val hookOverlay: String = "",
    val summary: String = "",
    val detectedMood: String = "",
    val recommendedBpm: Int = 110,
    val musicGenre: String = "",
    val lutPreset: LutPreset = LutPreset.OBSIDIAN_GOLD,
    val sceneCuts: List<SceneCut> = emptyList(),
    val captions: List<CaptionSegment> = emptyList(),
    val bRollSuggestions: List<BRollSuggestion> = emptyList(),
    val sfxCues: List<SfxCue> = emptyList(),
    val modelUsed: String = ""
)

data class VideoMetadataInfo(
    val uriString: String,
    val displayName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val bitrate: Long,
    val frameRate: Int,
    val fileSizeBytes: Long
) {
    val resolutionLabel: String
        get() = if (width > 0 && height > 0) "${width}×${height}" else "Unknown"

    val isPortrait: Boolean
        get() = height > width
}

enum class ModelAvailabilityStatus(val badge: String) {
    CONNECTED_FIREBASE("LIVE • FIREBASE AI"),
    REQUIRES_BLAZE("FIREBASE BLAZE"),
    BACKEND_CONFIGURABLE("API KEY / BACKEND"),
    NO_PUBLIC_API("NO PUBLIC API"),
    ON_DEVICE_ENGINE("ON-DEVICE ENGINE")
}

data class AiModelSpec(
    val id: String,
    val name: String,
    val category: String,
    val provider: String,
    val status: ModelAvailabilityStatus,
    val notes: String,
    val activeInPipeline: Boolean
)
