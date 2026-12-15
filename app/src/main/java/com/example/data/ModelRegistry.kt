package com.example.data

import com.example.model.AiModelSpec
import com.example.model.ModelAvailabilityStatus

object ModelRegistry {
    fun buildCatalog(config: BackendConfig): List<AiModelSpec> = listOf(
        // Active Firebase AI Logic Models
        AiModelSpec(
            id = "gemini-4-hydrogen",
            name = "Gemini 4 Hydrogen",
            category = "Video Understanding, Auto-Edit & Captions",
            provider = "Google • Firebase AI Logic",
            status = ModelAvailabilityStatus.CONNECTED_FIREBASE,
            notes = "Primary multimodal director analyzing video frames, scene cuts, color LUTs, VFX, scripts & Hindi/English/Hinglish captions.",
            activeInPipeline = true
        ),
        AiModelSpec(
            id = "gemini-3.5-flash-lite",
            name = "Gemini 3.5 Flash-Lite",
            category = "Fast Failover & Caption Refiner",
            provider = "Google • Firebase AI Logic",
            status = ModelAvailabilityStatus.CONNECTED_FIREBASE,
            notes = "Automatic low-latency fallback on timeouts, 429 rate limits, or 503 overload.",
            activeInPipeline = true
        ),
        AiModelSpec(
            id = "gemini-nano-banana-2.1",
            name = "Gemini Nano Banana 2.1 (Imagen)",
            category = "AI Image & B-Roll Plate Generation",
            provider = "Google • Firebase AI Logic",
            status = ModelAvailabilityStatus.REQUIRES_BLAZE,
            notes = "Generates custom 16:9 / 9:16 B-roll frames and title plates on demand. Requires Firebase Blaze billing plan.",
            activeInPipeline = true
        ),

        // On-Device Media Engine
        AiModelSpec(
            id = "media3-transformer",
            name = "Android Media3 Transformer + GL Effects",
            category = "On-Device Video Rendering & Export",
            provider = "Android Jetpack Media3",
            status = ModelAvailabilityStatus.ON_DEVICE_ENGINE,
            notes = "Hardware-accelerated MediaCodec + OpenGL ES shaders for cutting, speed-ramping, LUT grading & 720p–4K export. Also generates desktop FFmpeg filtergraphs.",
            activeInPipeline = true
        ),

        // Optional Paid / Backend-Proxied Models
        AiModelSpec(
            id = "openai-whisper",
            name = "OpenAI Whisper-1 & Audio",
            category = "Speech Recognition & Audio Processing",
            provider = "OpenAI API",
            status = if (config.hasOpenAiKey || config.hasCustomBackend) {
                ModelAvailabilityStatus.CONNECTED_FIREBASE
            } else {
                ModelAvailabilityStatus.BACKEND_CONFIGURABLE
            },
            notes = "Requires paid OpenAI API key or secure backend proxy. Extracts audio track from video for word-accurate transcription.",
            activeInPipeline = config.hasOpenAiKey || config.hasCustomBackend
        ),
        AiModelSpec(
            id = "google-veo-3",
            name = "Google Veo 3",
            category = "AI Video B-Roll Generation",
            provider = "Google Cloud Vertex AI",
            status = ModelAvailabilityStatus.BACKEND_CONFIGURABLE,
            notes = "Requires Google Cloud Vertex AI project & custom backend server endpoint (not exposed directly to mobile clients).",
            activeInPipeline = config.hasCustomBackend
        ),
        AiModelSpec(
            id = "runway-gen4",
            name = "Runway Gen-4",
            category = "AI Video Generation",
            provider = "Runway API",
            status = ModelAvailabilityStatus.BACKEND_CONFIGURABLE,
            notes = "Requires paid Runway API key routed through secure backend or entered in Settings.",
            activeInPipeline = config.hasRunwayKey || config.hasCustomBackend
        ),
        AiModelSpec(
            id = "kling-ai",
            name = "Kling AI",
            category = "AI Video Generation",
            provider = "Kuaishou Kling API",
            status = ModelAvailabilityStatus.BACKEND_CONFIGURABLE,
            notes = "Requires paid enterprise API key and server-side JWT signing via custom backend.",
            activeInPipeline = config.hasCustomBackend
        ),
        AiModelSpec(
            id = "luma-dream-machine",
            name = "Luma Dream Machine",
            category = "AI Video Generation",
            provider = "Luma Labs API",
            status = ModelAvailabilityStatus.BACKEND_CONFIGURABLE,
            notes = "Requires paid Luma API key via custom backend server.",
            activeInPipeline = config.hasCustomBackend
        ),
        AiModelSpec(
            id = "flux-sd",
            name = "FLUX.1 & Stable Diffusion",
            category = "AI Image Generation",
            provider = "Replicate / Stability API",
            status = ModelAvailabilityStatus.BACKEND_CONFIGURABLE,
            notes = "Requires paid Replicate or Stability AI key (or custom backend proxy).",
            activeInPipeline = config.hasReplicateKey || config.hasCustomBackend
        ),
        AiModelSpec(
            id = "rmbg-birefnet",
            name = "RMBG & BiRefNet",
            category = "AI Background Removal",
            provider = "Replicate / Fal / Custom Backend",
            status = ModelAvailabilityStatus.BACKEND_CONFIGURABLE,
            notes = "Requires paid inference API key (Replicate/Fal) or GPU backend server.",
            activeInPipeline = config.hasReplicateKey || config.hasCustomBackend
        ),
        AiModelSpec(
            id = "real-esrgan",
            name = "Real-ESRGAN",
            category = "AI Video & Frame Upscaling",
            provider = "Replicate / GPU Backend",
            status = ModelAvailabilityStatus.BACKEND_CONFIGURABLE,
            notes = "Requires paid Replicate API key or GPU backend server for 4x neural super-resolution.",
            activeInPipeline = config.hasReplicateKey || config.hasCustomBackend
        ),
        AiModelSpec(
            id = "gpt-claude",
            name = "OpenAI GPT & Anthropic Claude",
            category = "AI Script & Hook Generation",
            provider = "OpenAI / Anthropic API",
            status = ModelAvailabilityStatus.BACKEND_CONFIGURABLE,
            notes = "Optional paid API keys. Gemini 4 Hydrogen handles script & hook writing by default with zero setup.",
            activeInPipeline = config.hasOpenAiKey || config.hasCustomBackend
        ),
        AiModelSpec(
            id = "google-cloud-stt-audio",
            name = "Google Cloud Speech-to-Text & Audio",
            category = "AI Speech & Voice Processing",
            provider = "Google Cloud",
            status = ModelAvailabilityStatus.BACKEND_CONFIGURABLE,
            notes = "Requires Google Cloud service account on your backend server. Handled automatically on-device/cloud via Gemini by default.",
            activeInPipeline = config.hasCustomBackend
        ),

        // Models with No Public Mobile REST API
        AiModelSpec(
            id = "suno-udio",
            name = "Suno AI & Udio",
            category = "AI Music Generation",
            provider = "Suno / Udio",
            status = ModelAvailabilityStatus.NO_PUBLIC_API,
            notes = "Neither Suno AI nor Udio provides an official public REST API for mobile apps. Connect a licensed custom music endpoint in Backend Settings if available.",
            activeInPipeline = false
        ),
        AiModelSpec(
            id = "topaz-video-ai",
            name = "Topaz Video AI",
            category = "AI Upscaling & Enhancement",
            provider = "Topaz Labs",
            status = ModelAvailabilityStatus.NO_PUBLIC_API,
            notes = "Topaz Video AI is a desktop/workstation application without a public mobile cloud REST API.",
            activeInPipeline = false
        )
    )
}
