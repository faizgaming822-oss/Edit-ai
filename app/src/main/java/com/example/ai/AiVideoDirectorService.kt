package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import com.example.model.AiEditPlan
import com.example.model.BRollSuggestion
import com.example.model.CameraEffect
import com.example.model.CaptionLanguage
import com.example.model.CaptionSegment
import com.example.model.EditingStyle
import com.example.model.LutPreset
import com.example.model.SceneCut
import com.example.model.SfxCue
import com.example.model.TransitionType
import com.example.model.VideoMetadataInfo
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

private const val TAG = "AiVideoDirector"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_MODEL = "gemini-nano-banana-2.1"

private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface DirectorProgress {
    data class Step(val label: String, val fraction: Float) : DirectorProgress
}

class AiVideoDirectorService(private val context: Context) {

    private val editPlanSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Short compelling video title"),
            "hookOverlay" to Schema.string("Punchy 3-6 word animated opening title card"),
            "summary" to Schema.string("Brief 2-sentence analysis of the raw video content"),
            "detectedMood" to Schema.string("Detected visual mood e.g. Energetic, Moody, Cinematic, Informative"),
            "recommendedBpm" to Schema.integer("Ideal background music BPM between 70 and 150"),
            "musicGenre" to Schema.string("Ideal background music genre & instrumentation"),
            "lutPreset" to Schema.enumeration(
                listOf("OBSIDIAN_GOLD", "TEAL_AMBER", "DOCU_FILM", "VIBRANT_CREATOR", "NOIR_CONTRAST", "ORIGINAL"),
                "Recommended color grading LUT preset"
            ),
            "sceneCuts" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "startMs" to Schema.integer("Segment start timestamp in milliseconds"),
                        "endMs" to Schema.integer("Segment end timestamp in milliseconds"),
                        "keep" to Schema.boolean("True to keep clip, false if boring pause or dead air to trim"),
                        "label" to Schema.string("Short scene label"),
                        "reason" to Schema.string("Why kept or trimmed"),
                        "transition" to Schema.enumeration(
                            listOf("CUT", "CROSSFADE", "WHIP_PAN", "FLASH", "GLITCH", "ZOOM"),
                            "Transition into this clip"
                        ),
                        "cameraEffect" to Schema.enumeration(
                            listOf("NONE", "ZOOM_IN", "ZOOM_OUT", "SHAKE", "SPEED_RAMP", "SLOW_MO"),
                            "Camera motion or speed effect"
                        ),
                        "speedMultiplier" to Schema.double("Playback speed e.g. 0.5, 1.0, 1.25, 1.5")
                    )
                ),
                description = "Timeline segments covering the video duration from 0 to durationMs"
            ),
            "captions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "startMs" to Schema.integer("Caption start ms"),
                        "endMs" to Schema.integer("Caption end ms"),
                        "text" to Schema.string("Animated caption phrase with proper punctuation"),
                        "emoji" to Schema.string("Single relevant emoji or empty string")
                    )
                ),
                description = "Synchronized captions matching the requested language"
            ),
            "bRollSuggestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "timestampMs" to Schema.integer("Suggested insertion ms"),
                        "durationMs" to Schema.integer("Suggested duration ms"),
                        "prompt" to Schema.string("Detailed visual prompt for generating a B-roll image frame"),
                        "purpose" to Schema.string("Narrative purpose of this B-roll insert")
                    )
                ),
                description = "2 to 4 relevant B-roll moments"
            ),
            "sfxCues" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "timestampMs" to Schema.integer("Cue timestamp ms"),
                        "cueName" to Schema.string("Sound effect e.g. Deep Sub Whoosh, Camera Shutter, Gold Shimmer"),
                        "category" to Schema.string("Transition, Riser, Impact, or Ambience")
                    )
                ),
                description = "Sound design cues aligned to cuts"
            )
        )
    )

    private val captionsOnlySchema = Schema.obj(
        properties = mapOf(
            "captions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "startMs" to Schema.integer("Caption start ms"),
                        "endMs" to Schema.integer("Caption end ms"),
                        "text" to Schema.string("Formatted caption with punctuation"),
                        "emoji" to Schema.string("Relevant emoji or empty string")
                    )
                ),
                description = "Updated multilingual captions"
            )
        )
    )

    private fun editPlanConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = editPlanSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun captionsConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = captionsOnlySchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryDirectorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = editPlanConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackDirectorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = editPlanConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryCaptionsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = captionsConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackCaptionsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = captionsConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = textConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = textConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val imageGenModelPortrait by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.PORTRAIT_9x16)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    private val imageGenModelLandscape by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL) }
    }

    suspend fun extractVideoFrames(
        uri: Uri,
        durationMs: Long,
        frameCount: Int = 6
    ): List<Pair<Long, Bitmap>> = withContext(Dispatchers.IO) {
        val frames = mutableListOf<Pair<Long, Bitmap>>()
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val safeDuration = durationMs.coerceAtLeast(1000L)
            val count = frameCount.coerceIn(3, 8)
            for (i in 0 until count) {
                val fraction = (i + 0.5) / count.toDouble()
                val timeMs = (safeDuration * fraction).toLong()
                val raw = retriever.getFrameAtTime(
                    timeMs * 1000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                )
                if (raw != null) {
                    val scaled = scaleBitmapDown(raw, maxDim = 480)
                    if (scaled !== raw) raw.recycle()
                    frames.add(timeMs to scaled)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed extracting frames from video URI: $uri", e)
        } finally {
            runCatching { retriever.release() }
        }
        frames
    }

    private fun scaleBitmapDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = if (w >= h) maxDim.toFloat() / w else maxDim.toFloat() / h
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    suspend fun generateAutoEditPlan(
        metadata: VideoMetadataInfo,
        style: EditingStyle,
        captionLanguage: CaptionLanguage,
        onProgress: (DirectorProgress.Step) -> Unit
    ): AiEditPlan {
        onProgress(DirectorProgress.Step("Sampling raw keyframes from video...", 0.18f))
        val uri = Uri.parse(metadata.uriString)
        val frames = extractVideoFrames(uri, metadata.durationMs, frameCount = 6)

        onProgress(DirectorProgress.Step("Uploading frames to Gemini multimodal director...", 0.42f))
        val languageInstruction = when (captionLanguage) {
            CaptionLanguage.ENGLISH -> "Generate crisp English captions with proper punctuation."
            CaptionLanguage.HINDI -> "Generate natural Hindi captions written in Devanagari script (हिन्दी) with proper punctuation."
            CaptionLanguage.HINGLISH -> "Generate trendy Hinglish captions (conversational Hindi words written in Latin/Roman script mixed with English, e.g. 'Bhai dekho yeh cinematic shot!') with proper punctuation."
        }

        val promptContent = content {
            text(
                """
                You are the lead AI Video Editor & Colorist for EditorByFaiz.
                Analyze the sampled frames and metadata of this raw video and produce a complete, frame-accurate automatic editing plan.
                
                Video Metadata:
                - File: ${metadata.displayName}
                - Duration: ${metadata.durationMs} ms
                - Resolution: ${metadata.width}x${metadata.height} (${if (metadata.isPortrait) "Vertical" else "Landscape"})
                - FPS: ${metadata.frameRate}
                
                Selected Editing Mode: ${style.displayName}
                Mode Guidelines: ${style.subtitle}. ${style.pacingNote}.
                
                Caption Language: ${captionLanguage.displayName}
                $languageInstruction
                
                Requirements:
                1. Divide 0 to ${metadata.durationMs} ms into 4 to 8 chronological sceneCuts with exact non-overlapping startMs..endMs.
                2. Mark at least 1 low-energy or pause segment keep=false if appropriate, and apply dynamic transitions (WHIP_PAN, FLASH, GLITCH, CROSSFADE, ZOOM) and cameraEffect (ZOOM_IN, ZOOM_OUT, SPEED_RAMP, SLOW_MO) matching ${style.displayName}.
                3. Create 4 to 8 synchronized caption segments spanning the kept moments with punchy phrasing and optional single emoji.
                4. Provide 2 to 3 B-roll image prompts relevant to what you actually see in the sampled video frames.
                5. Suggest SFX cues aligned to transitions and recommend a music BPM & LUT preset.
                """.trimIndent()
            )
            frames.forEach { (tsMs, bmp) ->
                text("Frame at ${tsMs}ms:")
                image(bmp)
            }
        }

        onProgress(DirectorProgress.Step("Directing cuts, color LUTs, VFX & ${captionLanguage.displayName} captions...", 0.72f))

        try {
            val (rawJson, modelUsed) = runWithFallback(
                primary = primaryDirectorModel,
                fallback = fallbackDirectorModel
            ) { model, modelId ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString() to modelId
            }

            if (rawJson.isBlank()) {
                throw IllegalStateException("Gemini returned an empty editing blueprint.")
            }

            onProgress(DirectorProgress.Step("Compiling timeline & timeline effects...", 0.92f))
            return parseAiEditPlan(rawJson, metadata.durationMs, modelUsed)
        } finally {
            frames.forEach { (_, bmp) -> if (!bmp.isRecycled) bmp.recycle() }
        }
    }

    suspend fun regenerateCaptions(
        plan: AiEditPlan,
        durationMs: Long,
        targetLanguage: CaptionLanguage
    ): List<CaptionSegment> {
        val langNote = when (targetLanguage) {
            CaptionLanguage.ENGLISH -> "English with clean punctuation."
            CaptionLanguage.HINDI -> "Natural Hindi in Devanagari script (हिन्दी) with clean punctuation."
            CaptionLanguage.HINGLISH -> "Trendy Hinglish (Hindi in Roman script mixed with English) with clean punctuation."
        }
        val existingSummary = plan.summary.ifBlank { plan.title }
        val existingCaptions = plan.captions.joinToString("\n") { "[${it.startMs}-${it.endMs}] ${it.text}" }

        val prompt = """
            Rewrite and synchronize video captions for this edit in $langNote
            Video title: ${plan.title}
            Context: $existingSummary
            Total duration: $durationMs ms
            Existing timing reference:
            $existingCaptions
            
            Return 4 to 8 crisp, animated subtitle segments covering 0..$durationMs ms.
        """.trimIndent()

        val (rawJson, _) = runWithFallback(
            primary = primaryCaptionsModel,
            fallback = fallbackCaptionsModel
        ) { model, modelId ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString() to modelId
        }

        val json = JSONObject(rawJson)
        val arr = json.optJSONArray("captions") ?: return plan.captions
        return (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            val start = obj.optLong("startMs", 0L).coerceIn(0L, durationMs)
            val end = obj.optLong("endMs", (start + 2000L)).coerceIn(start + 300L, durationMs.coerceAtLeast(start + 300L))
            CaptionSegment(
                id = idx + 1,
                startMs = start,
                endMs = end,
                text = obj.optString("text", "").trim(),
                emoji = obj.optString("emoji", "").trim()
            )
        }
    }

    suspend fun generateCreatorCopy(
        plan: AiEditPlan,
        style: EditingStyle
    ): String {
        val prompt = """
            Based on this edited video (${style.displayName}):
            Title: ${plan.title}
            Summary: ${plan.summary}
            Mood: ${plan.detectedMood}
            
            Write:
            1. 3 high-CTR title options
            2. A 2-line hook script to voiceover or pin
            3. Ready-to-post caption + 6 hashtags.
            Keep it concise and formatted cleanly.
        """.trimIndent()

        val (text, _) = runWithFallback(
            primary = primaryTextModel,
            fallback = fallbackTextModel
        ) { model, modelId ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString() to modelId
        }
        return text.trim()
    }

    suspend fun generateBRollFrame(
        suggestionId: Int,
        promptText: String,
        portrait: Boolean
    ): File = withContext(Dispatchers.IO) {
        val model = if (portrait) imageGenModelPortrait else imageGenModelLandscape
        val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(
                "Cinematic film still B-roll frame, ultra-detailed, photorealistic, warm highlights: $promptText"
            )
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
        } ?: throw IllegalStateException("No image was returned by $IMAGE_MODEL.")

        val dir = File(context.filesDir, "broll").apply { mkdirs() }
        val file = File(dir, "broll_${suggestionId}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        file
    }

    private fun parseAiEditPlan(rawJson: String, durationMs: Long, modelUsed: String): AiEditPlan {
        val root = JSONObject(rawJson)
        val safeDuration = durationMs.coerceAtLeast(1000L)

        val lutName = root.optString("lutPreset", "OBSIDIAN_GOLD")
        val lutPreset = runCatching { LutPreset.valueOf(lutName) }.getOrDefault(LutPreset.OBSIDIAN_GOLD)

        val cutsArray = root.optJSONArray("sceneCuts")
        val sceneCuts = if (cutsArray != null) {
            (0 until cutsArray.length()).mapNotNull { i ->
                val o = cutsArray.optJSONObject(i) ?: return@mapNotNull null
                val start = o.optLong("startMs", 0L).coerceIn(0L, safeDuration)
                val end = o.optLong("endMs", safeDuration).coerceIn(start + 250L, safeDuration.coerceAtLeast(start + 250L))
                val trans = runCatching {
                    TransitionType.valueOf(o.optString("transition", "CUT"))
                }.getOrDefault(TransitionType.CUT)
                val cam = runCatching {
                    CameraEffect.valueOf(o.optString("cameraEffect", "NONE"))
                }.getOrDefault(CameraEffect.NONE)
                val speed = o.optDouble("speedMultiplier", 1.0).toFloat().coerceIn(0.25f, 2.5f)
                SceneCut(
                    id = i + 1,
                    startMs = start,
                    endMs = end,
                    keep = o.optBoolean("keep", true),
                    label = o.optString("label", "Scene ${i + 1}"),
                    reason = o.optString("reason", ""),
                    transition = trans,
                    cameraEffect = cam,
                    speedMultiplier = speed
                )
            }
        } else {
            emptyList()
        }

        val captionsArray = root.optJSONArray("captions")
        val captions = if (captionsArray != null) {
            (0 until captionsArray.length()).mapNotNull { i ->
                val o = captionsArray.optJSONObject(i) ?: return@mapNotNull null
                val start = o.optLong("startMs", 0L).coerceIn(0L, safeDuration)
                val end = o.optLong("endMs", (start + 1800L)).coerceIn(start + 250L, safeDuration.coerceAtLeast(start + 250L))
                CaptionSegment(
                    id = i + 1,
                    startMs = start,
                    endMs = end,
                    text = o.optString("text", "").trim(),
                    emoji = o.optString("emoji", "").trim()
                )
            }.filter { it.text.isNotBlank() }
        } else {
            emptyList()
        }

        val bRollArray = root.optJSONArray("bRollSuggestions")
        val bRolls = if (bRollArray != null) {
            (0 until bRollArray.length()).mapNotNull { i ->
                val o = bRollArray.optJSONObject(i) ?: return@mapNotNull null
                BRollSuggestion(
                    id = i + 1,
                    timestampMs = o.optLong("timestampMs", 0L).coerceIn(0L, safeDuration),
                    durationMs = o.optLong("durationMs", 2500L).coerceIn(1000L, 6000L),
                    prompt = o.optString("prompt", ""),
                    purpose = o.optString("purpose", "")
                )
            }.filter { it.prompt.isNotBlank() }
        } else {
            emptyList()
        }

        val sfxArray = root.optJSONArray("sfxCues")
        val sfx = if (sfxArray != null) {
            (0 until sfxArray.length()).mapNotNull { i ->
                val o = sfxArray.optJSONObject(i) ?: return@mapNotNull null
                SfxCue(
                    timestampMs = o.optLong("timestampMs", 0L).coerceIn(0L, safeDuration),
                    cueName = o.optString("cueName", "Whoosh"),
                    category = o.optString("category", "Transition")
                )
            }
        } else {
            emptyList()
        }

        return AiEditPlan(
            title = root.optString("title", "AI Cut • EditorByFaiz"),
            hookOverlay = root.optString("hookOverlay", "WATCH THIS"),
            summary = root.optString("summary", ""),
            detectedMood = root.optString("detectedMood", "Cinematic"),
            recommendedBpm = root.optInt("recommendedBpm", 112).coerceIn(60, 180),
            musicGenre = root.optString("musicGenre", "Ambient Electronic"),
            lutPreset = lutPreset,
            sceneCuts = sceneCuts,
            captions = captions,
            bRollSuggestions = bRolls,
            sfxCues = sfx,
            modelUsed = modelUsed
        )
    }
}
