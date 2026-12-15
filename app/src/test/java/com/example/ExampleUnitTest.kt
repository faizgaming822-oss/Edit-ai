package com.example

import com.example.data.BackendConfig
import com.example.data.ModelRegistry
import com.example.model.AiEditPlan
import com.example.model.EditingStyle
import com.example.model.ExportFps
import com.example.model.ExportResolution
import com.example.model.LutPreset
import com.example.model.ModelAvailabilityStatus
import com.example.model.SceneCut
import com.example.ui.components.formatFileSize
import com.example.ui.components.formatTimecode
import com.example.video.VideoProcessorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun modelRegistry_accuratelyReportsLiveAndUnavailableApis() {
        val defaultCatalog = ModelRegistry.buildCatalog(BackendConfig())
        val gemini = defaultCatalog.first { it.id == "gemini-4-hydrogen" }
        val suno = defaultCatalog.first { it.id == "suno-udio" }
        val whisper = defaultCatalog.first { it.id == "openai-whisper" }

        assertEquals(ModelAvailabilityStatus.CONNECTED_FIREBASE, gemini.status)
        assertEquals(ModelAvailabilityStatus.NO_PUBLIC_API, suno.status)
        assertFalse(suno.activeInPipeline)
        assertEquals(ModelAvailabilityStatus.BACKEND_CONFIGURABLE, whisper.status)
        assertFalse(whisper.activeInPipeline)

        val withKeyCatalog = ModelRegistry.buildCatalog(BackendConfig(openAiApiKey = "sk-test"))
        val whisperActive = withKeyCatalog.first { it.id == "openai-whisper" }
        assertTrue(whisperActive.activeInPipeline)
    }

    @Test
    fun ffmpegFiltergraphCommand_reflectsResolutionFpsAndKeptCuts() {
        val plan = AiEditPlan(
            sceneCuts = listOf(
                SceneCut(id = 1, startMs = 0L, endMs = 2000L, keep = true, speedMultiplier = 1.0f),
                SceneCut(id = 2, startMs = 2000L, endMs = 4000L, keep = false, speedMultiplier = 1.0f),
                SceneCut(id = 3, startMs = 4000L, endMs = 7000L, keep = true, speedMultiplier = 1.5f)
            )
        )

        val cmd = VideoProcessorEngine.buildFfmpegFiltergraphCommand(
            plan = plan,
            style = EditingStyle.REELS_SHORTS,
            lutPreset = LutPreset.OBSIDIAN_GOLD,
            resolution = ExportResolution.UHD_4K,
            fps = ExportFps.FPS_60
        )

        assertTrue(cmd.contains("concat=n=2:v=1:a=1"))
        assertTrue(cmd.contains("scale=-2:2160"))
        assertTrue(cmd.contains("fps=60"))
    }

    @Test
    fun formatters_renderTimecodesAndSizesCleanly() {
        assertEquals("01:05.5", formatTimecode(65_500L))
        assertEquals("2.0 MB", formatFileSize(2L * 1024L * 1024L))
    }
}
