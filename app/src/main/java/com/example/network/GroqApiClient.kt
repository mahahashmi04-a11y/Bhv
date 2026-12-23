package com.example.network

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GroqApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testKey(apiKey: String): ConnectionTestResult = withContext(Dispatchers.IO) {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) {
            return@withContext ConnectionTestResult(false, "Enter a Groq API key first.")
        }
        runCatching {
            val request = Request.Builder()
                .url("https://api.groq.com/openai/v1/models")
                .addHeader("Authorization", "Bearer $trimmed")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val count = JSONObject(bodyStr).optJSONArray("data")?.length() ?: 0
                    ConnectionTestResult(true, "Connected to Groq ($count models ready).")
                } else {
                    ConnectionTestResult(false, formatHttpError("Groq", response.code, bodyStr))
                }
            }
        }.getOrElse { e ->
            ConnectionTestResult(false, "Network error: ${e.localizedMessage ?: "Unable to reach Groq"}")
        }
    }

    suspend fun generate(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        history: List<ChatTurn> = emptyList(),
        imageJpegBytes: ByteArray? = null,
        expectJson: Boolean = false
    ): AiResult<AiResponse> = withContext(Dispatchers.IO) {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) {
            return@withContext AiResult.Error("Groq API key is missing. Add it in Settings.")
        }
        val safeModel = model.trim().ifEmpty { "llama-3.3-70b-versatile" }

        runCatching {
            val messages = JSONArray()
            if (systemPrompt.isNotBlank()) {
                messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
            }
            for (turn in history.takeLast(6)) {
                if (turn.content.isBlank()) continue
                val role = if (turn.role == "user") "user" else "assistant"
                messages.put(JSONObject().put("role", role).put("content", turn.content.take(1600)))
            }

            if (imageJpegBytes != null && imageJpegBytes.isNotEmpty()) {
                val b64 = Base64.encodeToString(imageJpegBytes, Base64.NO_WRAP)
                val contentArray = JSONArray()
                    .put(JSONObject().put("type", "text").put("text", userPrompt))
                    .put(
                        JSONObject()
                            .put("type", "image_url")
                            .put(
                                "image_url",
                                JSONObject().put("url", "data:image/jpeg;base64,$b64")
                            )
                    )
                messages.put(JSONObject().put("role", "user").put("content", contentArray))
            } else {
                messages.put(JSONObject().put("role", "user").put("content", userPrompt))
            }

            val payload = JSONObject().apply {
                put("model", safeModel)
                put("messages", messages)
                put("temperature", if (expectJson) 0.1 else 0.6)
                if (expectJson) {
                    put("response_format", JSONObject().put("type", "json_object"))
                }
            }

            val request = Request.Builder()
                .url("https://api.groq.com/openai/v1/chat/completions")
                .addHeader("Authorization", "Bearer $trimmed")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext AiResult.Error(formatHttpError("Groq ($safeModel)", response.code, bodyStr))
                }

                val root = JSONObject(bodyStr)
                val text = root.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    .orEmpty()
                    .trim()

                if (text.isEmpty()) {
                    AiResult.Error("Groq returned an empty response.")
                } else {
                    AiResult.Success(AiResponse(text = text, provider = "Groq", model = safeModel))
                }
            }
        }.getOrElse { e ->
            AiResult.Error("Groq connection failed: ${e.localizedMessage ?: "unknown error"}")
        }
    }

    private fun formatHttpError(prefix: String, code: Int, bodyStr: String): String {
        val parsed = runCatching {
            JSONObject(bodyStr).optJSONObject("error")?.optString("message")
        }.getOrNull().orEmpty()
        return when (code) {
            401, 403 -> "$prefix: API key rejected. Verify it in Settings."
            429 -> "$prefix: Rate limit or quota exceeded. Wait a moment or switch engine."
            404 -> "$prefix: Model unavailable. Try selecting another model in Settings."
            else -> "$prefix: ${parsed.ifBlank { "HTTP $code" }}"
        }
    }
}
