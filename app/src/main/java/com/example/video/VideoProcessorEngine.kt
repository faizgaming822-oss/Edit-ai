package com.example.video

import android.content.ContentValues
import android.content.Context
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.model.AiEditPlan
import com.example.model.CameraEffect
import com.example.model.EditingStyle
import com.example.model.ExportFps
import com.example.model.ExportResolution
import com.example.model.LutPreset
import com.example.model.SceneCut
import com.example.model.VideoMetadataInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import kotlin.math.sin

private const val TAG = "VideoProcessorEngine"

sealed interface ExportProgressEvent {
    data class Running(val percent: Int, val stage: String) : ExportProgressEvent
    data class Completed(
        val localFile: File,
        val galleryUriString: String?,
        val fileSizeBytes: Long
    ) : ExportProgressEvent
    data class Failed(val message: String) : ExportProgressEvent
}

class VideoProcessorEngine(private val context: Context) {

    suspend fun inspectVideo(uri: Uri): VideoMetadataInfo = withContext(Dispatchers.IO) {
        var displayName = "Raw_Clip.mp4"
        var fileSize = 0L

        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                if (sizeIdx >= 0) fileSize = cursor.getLong(sizeIdx)
            }
        }

        val retriever = MediaMetadataRetriever()
        var durationMs = 0L
        var width = 1080
        var height = 1920
        var bitrate = 0L
        var fps = 30

        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1080
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1920
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if (rotation == 90 || rotation == 270) {
                width = rawH
                height = rawW
            } else {
                width = rawW
                height = rawH
            }
            bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L
            fps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)
                ?.toFloatOrNull()?.toInt()?.coerceIn(24, 120) ?: 30
        } catch (e: Exception) {
            Log.e(TAG, "MediaMetadataRetriever error for $uri", e)
        } finally {
            runCatching { retriever.release() }
        }

        VideoMetadataInfo(
            uriString = uri.toString(),
            displayName = displayName,
            durationMs = durationMs.coerceAtLeast(1000L),
            width = width,
            height = height,
            bitrate = bitrate,
            frameRate = fps,
            fileSizeBytes = fileSize
        )
    }

    @OptIn(UnstableApi::class)
    fun buildColorEffects(lutPreset: LutPreset): List<Effect> {
        if (lutPreset == LutPreset.ORIGINAL) return emptyList()
        val effects = mutableListOf<Effect>()

        when (lutPreset) {
            LutPreset.OBSIDIAN_GOLD -> {
                effects += Contrast(0.18f)
                effects += RgbAdjustment.Builder()
                    .setRedScale(1.10f)
                    .setGreenScale(1.03f)
                    .setBlueScale(0.86f)
                    .build()
                effects += HslAdjustment.Builder()
                    .adjustSaturation(12f)
                    .build()
            }
            LutPreset.TEAL_AMBER -> {
                effects += Contrast(0.14f)
                effects += RgbAdjustment.Builder()
                    .setRedScale(1.06f)
                    .setGreenScale(1.00f)
                    .setBlueScale(1.08f)
                    .build()
                effects += HslAdjustment.Builder()
                    .adjustSaturation(15f)
                    .build()
            }
            LutPreset.DOCU_FILM -> {
                effects += Contrast(0.12f)
                effects += RgbAdjustment.Builder()
                    .setRedScale(1.03f)
                    .setGreenScale(1.01f)
                    .setBlueScale(0.95f)
                    .build()
                effects += HslAdjustment.Builder()
                    .adjustSaturation(-10f)
                    .build()
            }
            LutPreset.VIBRANT_CREATOR -> {
                effects += Contrast(0.10f)
                effects += HslAdjustment.Builder()
                    .adjustSaturation(24f)
                    .build()
            }
            LutPreset.NOIR_CONTRAST -> {
                effects += Contrast(0.28f)
                effects += RgbAdjustment.Builder()
                    .setRedScale(1.04f)
                    .setGreenScale(1.01f)
                    .setBlueScale(0.92f)
                    .build()
                effects += HslAdjustment.Builder()
                    .adjustSaturation(-65f)
                    .build()
            }
            LutPreset.ORIGINAL -> Unit
        }
        return effects
    }

    @OptIn(UnstableApi::class)
    fun buildCameraMotionEffect(cameraEffect: CameraEffect): Effect? {
        return when (cameraEffect) {
            CameraEffect.ZOOM_IN -> MatrixTransformation { presentationTimeUs ->
                val sec = (presentationTimeUs / 1_000_000f).coerceIn(0f, 4f)
                val scale = 1.0f + 0.045f * sec
                Matrix().apply { postScale(scale, scale) }
            }
            CameraEffect.ZOOM_OUT -> MatrixTransformation { presentationTimeUs ->
                val sec = (presentationTimeUs / 1_000_000f).coerceIn(0f, 4f)
                val scale = (1.18f - 0.045f * sec).coerceAtLeast(1.0f)
                Matrix().apply { postScale(scale, scale) }
            }
            CameraEffect.SHAKE -> MatrixTransformation { presentationTimeUs ->
                val t = presentationTimeUs / 1_000_000f
                val dx = sin(t * 22f) * 0.015f
                val dy = sin(t * 17f) * 0.012f
                Matrix().apply {
                    postScale(1.04f, 1.04f)
                    postTranslate(dx, dy)
                }
            }
            else -> null
        }
    }

    @OptIn(UnstableApi::class)
    fun exportEditedVideo(
        sourceUri: Uri,
        totalDurationMs: Long,
        plan: AiEditPlan,
        lutPreset: LutPreset,
        resolution: ExportResolution,
        fps: ExportFps
    ): Flow<ExportProgressEvent> = callbackFlow {
        val mainHandler = Handler(Looper.getMainLooper())
        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val outputFile = File(exportsDir, "EditorByFaiz_${System.currentTimeMillis()}.mp4")

        val colorEffects = buildColorEffects(lutPreset)
        val presentationEffect = Presentation.createForHeight(resolution.heightPx)

        val keptCuts = plan.sceneCuts.filter { it.keep && it.endMs > it.startMs }
        val effectiveCuts = if (keptCuts.isNotEmpty()) {
            keptCuts
        } else {
            listOf(
                SceneCut(
                    id = 1,
                    startMs = 0L,
                    endMs = totalDurationMs.coerceAtLeast(1000L),
                    keep = true
                )
            )
        }

        val editedItems = effectiveCuts.map { cut ->
            val clippedMediaItem = MediaItem.Builder()
                .setUri(sourceUri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(cut.startMs.coerceAtLeast(0L))
                        .setEndPositionMs(cut.endMs.coerceAtMost(totalDurationMs))
                        .build()
                )
                .build()

            val videoEffects = buildList {
                addAll(colorEffects)
                buildCameraMotionEffect(cut.cameraEffect)?.let { add(it) }
                add(presentationEffect)
            }

            val audioProcessors = if (cut.speedMultiplier != 1.0f) {
                listOf(SonicAudioProcessor().apply { setSpeed(cut.speedMultiplier) })
            } else {
                emptyList()
            }

            EditedMediaItem.Builder(clippedMediaItem)
                .setFrameRate(fps.fps)
                .setEffects(androidx.media3.transformer.Effects(audioProcessors, videoEffects))
                .build()
        }

        val sequence = EditedMediaItemSequence.Builder(editedItems).build()
        val composition = Composition.Builder(listOf(sequence)).build()

        var transformer: Transformer? = null
        var isFinished = false

        val listener = object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                isFinished = true
                val galleryUri = saveMp4ToMediaStore(outputFile, outputFile.name)
                trySend(
                    ExportProgressEvent.Completed(
                        localFile = outputFile,
                        galleryUriString = galleryUri?.toString(),
                        fileSizeBytes = outputFile.length()
                    )
                )
                close()
            }

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException
            ) {
                isFinished = true
                Log.e(TAG, "Transformer export failed", exportException)
                trySend(
                    ExportProgressEvent.Failed(
                        exportException.localizedMessage ?: "Hardware video export failed (${exportException.errorCodeName})."
                    )
                )
                close()
            }
        }

        mainHandler.post {
            try {
                trySend(ExportProgressEvent.Running(2, "Initializing Media3 Transformer (${resolution.shortName} • ${fps.fps} FPS)..."))
                val builtTransformer = Transformer.Builder(context)
                    .addListener(listener)
                    .build()
                transformer = builtTransformer
                builtTransformer.start(composition, outputFile.absolutePath)

                val progressHolder = ProgressHolder()
                val poller = object : Runnable {
                    override fun run() {
                        if (isFinished) return
                        val state = builtTransformer.getProgress(progressHolder)
                        if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                            val pct = progressHolder.progress.coerceIn(0, 99)
                            trySend(
                                ExportProgressEvent.Running(
                                    pct,
                                    "Rendering LUT, cuts & audio sync ($pct%)..."
                                )
                            )
                        }
                        if (state != Transformer.PROGRESS_STATE_NOT_STARTED && !isFinished) {
                            mainHandler.postDelayed(this, 350L)
                        }
                    }
                }
                mainHandler.postDelayed(poller, 350L)
            } catch (e: Exception) {
                isFinished = true
                trySend(ExportProgressEvent.Failed(e.localizedMessage ?: "Failed to start video export."))
                close()
            }
        }

        awaitClose {
            if (!isFinished) {
                mainHandler.post {
                    runCatching { transformer?.cancel() }
                }
            }
        }
    }

    private fun saveMp4ToMediaStore(file: File, displayName: String): Uri? {
        if (!file.exists() || file.length() == 0L) return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/EditorByFaiz")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return null
                resolver.openOutputStream(itemUri)?.use { out ->
                    FileInputStream(file).use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                itemUri
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving exported MP4 to MediaStore", e)
            null
        }
    }

    fun buildFfmpegFiltergraphCommand(
        plan: AiEditPlan,
        style: EditingStyle,
        lutPreset: LutPreset,
        resolution: ExportResolution,
        fps: ExportFps
    ): String = Companion.buildFfmpegFiltergraphCommand(plan, style, lutPreset, resolution, fps)

    companion object {
        fun buildFfmpegFiltergraphCommand(
            plan: AiEditPlan,
            style: EditingStyle,
            lutPreset: LutPreset,
            resolution: ExportResolution,
            fps: ExportFps
        ): String {
            val kept = plan.sceneCuts.filter { it.keep }.ifEmpty { plan.sceneCuts }
            val trimFilters = kept.mapIndexed { idx, cut ->
                val startSec = String.format(java.util.Locale.US, "%.2f", cut.startMs / 1000.0)
                val endSec = String.format(java.util.Locale.US, "%.2f", cut.endMs / 1000.0)
                val speedExpr = String.format(java.util.Locale.US, "%.2f", 1.0f / cut.speedMultiplier.coerceAtLeast(0.25f))
                "[0:v]trim=start=$startSec:end=$endSec,setpts=${speedExpr}*(PTS-STARTPTS)[v$idx];" +
                    "[0:a]atrim=start=$startSec:end=$endSec,asetpts=PTS-STARTPTS[a$idx]"
            }.joinToString(";")

            val concatInputs = kept.indices.joinToString("") { "[v$it][a$it]" }
            val eqFilter = "eq=contrast=${lutPreset.contrast}:saturation=${lutPreset.saturation}"
            val scaleFilter = when (style) {
                EditingStyle.REELS_SHORTS -> "scale=-2:${resolution.heightPx}"
                else -> "scale=-2:${resolution.heightPx}"
            }

            return "ffmpeg -i raw_input.mp4 -filter_complex \"$trimFilters;${concatInputs}concat=n=${kept.size.coerceAtLeast(1)}:v=1:a=1[vcat][acat];[vcat]$eqFilter,$scaleFilter,fps=${fps.fps}[vout]\" -map \"[vout]\" -map \"[acat]\" -c:v libx264 -crf 18 -preset slow -c:a aac -b:a 192k EditorByFaiz_${resolution.shortName}_${fps.fps}fps.mp4"
        }
    }
}
