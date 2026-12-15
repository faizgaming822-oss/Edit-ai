package com.example.ai

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.BackendConfig
import com.example.model.CaptionLanguage
import com.example.model.CaptionSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

private const val TAG = "ExternalAiClient"

sealed interface ExternalBackendCheck {
    data class Reachable(val statusCode: Int, val message: String) : ExternalBackendCheck
    data class Unreachable(val reason: String) : ExternalBackendCheck
}

class ExternalAiClient(private val context: Context) {
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    suspend fun verifyCustomBackend(baseUrl: String): ExternalBackendCheck = withContext(Dispatchers.IO) {
        val normalized = baseUrl.trim().trimEnd('/')
        if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
            return@withContext ExternalBackendCheck.Unreachable("URL must start with https:// or http://")
        }
        try {
            val req = Request.Builder()
                .url("$normalized/health")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    ExternalBackendCheck.Reachable(resp.code, "Connected (${resp.code})")
                } else {
                    ExternalBackendCheck.Unreachable("Server responded with HTTP ${resp.code}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Backend health check failed", e)
            ExternalBackendCheck.Unreachable(e.localizedMessage ?: "Connection failed")
        }
    }

    /**
     * Real OpenAI Whisper API call when the user configures an OpenAI API key.
     * Extracts a temporary copy of the media file (up to 24MB Whisper limit) and requests verbose_json timestamps.
     */
    suspend fun transcribeWithWhisper(
        videoUri: Uri,
        language: CaptionLanguage,
        config: BackendConfig
    ): List<CaptionSegment> = withContext(Dispatchers.IO) {
        if (!config.hasOpenAiKey) {
            throw IllegalStateException("OpenAI API key is required in Model Hub Settings to run Whisper.")
        }
        val tempFile = File(context.cacheDir, "whisper_input_${System.currentTimeMillis()}.mp4")
        try {
            context.contentResolver.openInputStream(videoUri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("Could not open selected video for Whisper upload.")

            if (tempFile.length() > 24L * 1024L * 1024L) {
                throw IllegalStateException("Raw video exceeds OpenAI Whisper's 25 MB upload limit. Use Gemini built-in captions or a custom backend.")
            }

            val langCode = when (language) {
                CaptionLanguage.ENGLISH -> "en"
                CaptionLanguage.HINDI -> "hi"
                CaptionLanguage.HINGLISH -> "hi"
            }

            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", tempFile.name, tempFile.asRequestBody("video/mp4".toMediaType()))
                .addFormDataPart("model", "whisper-1")
                .addFormDataPart("response_format", "verbose_json")
                .addFormDataPart("language", langCode)
                .build()

            val request = Request.Builder()
                .url("https://api.openai.com/v1/audio/transcriptions")
                .addHeader("Authorization", "Bearer ${config.openAiApiKey}")
                .post(requestBody)
                .build()

            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("Whisper API HTTP ${response.code}: ${body.take(180)}")
                }
                val json = JSONObject(body)
                val segments = json.optJSONArray("segments")
                if (segments != null && segments.length() > 0) {
                    (0 until segments.length()).mapNotNull { idx ->
                        val seg = segments.optJSONObject(idx) ?: return@mapNotNull null
                        val startMs = (seg.optDouble("start", 0.0) * 1000.0).toLong()
                        val endMs = (seg.optDouble("end", 1.0) * 1000.0).toLong().coerceAtLeast(startMs + 300L)
                        val text = seg.optString("text", "").trim()
                        if (text.isBlank()) null else CaptionSegment(idx + 1, startMs, endMs, text)
                    }
                } else {
                    val fullText = json.optString("text", "").trim()
                    if (fullText.isBlank()) emptyList()
                    else listOf(CaptionSegment(1, 0L, 4000L, fullText))
                }
            }
        } finally {
            tempFile.delete()
        }
    }
}
