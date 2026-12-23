package com.example.network

import android.net.Uri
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

class GeminiApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testKey(apiKey: String): ConnectionTestResult = withContext(Dispatchers.IO) {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) {
            return@withContext ConnectionTestResult(false, "Enter a Gemini API key first.")
        }
        runCatching {
            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models?pageSize=5")
                .addHeader("x-goog-api-key", trimmed)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val count = JSONObject(bodyStr).optJSONArray("models")?.length() ?: 0
                    ConnectionTestResult(true, "Connected to Gemini ($count models accessible).")
                } else {
                    ConnectionTestResult(false, formatHttpError("Gemini", response.code, bodyStr))
                }
            }
        }.getOrElse { e ->
            ConnectionTestResult(false, "Network error: ${e.localizedMessage ?: "Unable to reach Gemini"}")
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
            return@withContext AiResult.Error("Gemini API key is missing. Add it in Settings.")
        }
        val safeModel = model.trim().ifEmpty { "gemini-2.5-flash" }
        if (!safeModel.matches(Regex("[a-zA-Z0-9._\\-]+"))) {
            return@withContext AiResult.Error("Invalid Gemini model name.")
        }

        runCatching {
            val contents = JSONArray()
            for (turn in history.takeLast(6)) {
                if (turn.content.isBlank()) continue
                val role = if (turn.role == "user") "user" else "model"
                contents.put(
                    JSONObject()
                        .put("role", role)
                        .put("parts", JSONArray().put(JSONObject().put("text", turn.content.take(1600))))
                )
            }

            val parts = JSONArray()
            parts.put(JSONObject().put("text", userPrompt))
            if (imageJpegBytes != null && imageJpegBytes.isNotEmpty()) {
                val b64 = Base64.encodeToString(imageJpegBytes, Base64.NO_WRAP)
                parts.put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject()
                            .put("mime_type", "image/jpeg")
                            .put("data", b64)
                    )
                )
            }
            contents.put(JSONObject().put("role", "user").put("parts", parts))

            val payload = JSONObject().apply {
                if (systemPrompt.isNotBlank()) {
                    put(
                        "system_instruction",
                        JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
                    )
                }
                put("contents", contents)
                val genConfig = JSONObject().apply {
                    put("temperature", if (expectJson) 0.15 else 0.6)
                    if (expectJson) {
                        put("response_mime_type", "application/json")
                    }
                }
                put("generationConfig", genConfig)
            }

            val url = "https://generativelanguage.googleapis.com/v1beta/models/${Uri.encode(safeModel)}:generateContent"
            val request = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", trimmed)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext AiResult.Error(formatHttpError("Gemini ($safeModel)", response.code, bodyStr))
                }

                val root = JSONObject(bodyStr)
                val candidates = root.optJSONArray("candidates")
                val text = candidates?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    .orEmpty()
                    .trim()

                if (text.isEmpty()) {
                    AiResult.Error("Gemini returned an empty response.")
                } else {
                    AiResult.Success(AiResponse(text = text, provider = "Gemini", model = safeModel))
                }
            }
        }.getOrElse { e ->
            AiResult.Error("Gemini connection failed: ${e.localizedMessage ?: "unknown error"}")
        }
    }

    private fun formatHttpError(prefix: String, code: Int, bodyStr: String): String {
        val parsed = runCatching {
            JSONObject(bodyStr).optJSONObject("error")?.optString("message")
        }.getOrNull().orEmpty()
        return when (code) {
            400 -> "$prefix: Invalid request. ${parsed.ifBlank { "Check model name and key format." }}"
            401, 403 -> "$prefix: API key rejected. Verify it in Settings."
            429 -> "$prefix: Rate limit or quota exceeded. Wait a moment or switch engine."
            else -> "$prefix: ${parsed.ifBlank { "HTTP $code" }}"
        }
    }
}
