package com.ostadweb.avadan.data

import android.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

/**
 * Handles Gemini text chat with live SSE streaming and multimodal Persian audio transcription,
 * sharing the same 1..30 API key pool with strict HTTP 403 regional/VPN key protection.
 */
class GeminiChatRepository(
    private val keyPool: ApiKeyPoolManager
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(40, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun streamChatResponse(
        history: List<ChatMessage>,
        modelId: String,
        onStatus: (String) -> Unit,
        onDelta: suspend (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val contents = JSONArray()
        // Include up to last 24 non-error messages for multi-turn context
        history.filter { !it.isError && it.text.isNotBlank() }
            .takeLast(24)
            .forEach { msg ->
                val roleStr = if (msg.role == ChatRole.USER) "user" else "model"
                contents.put(
                    JSONObject().apply {
                        put("role", roleStr)
                        put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                    }
                )
            }

        val payload = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(
                        JSONObject().put(
                            "text",
                            "تو دستیار هوشمند فارسی و دقیق آوادان هستی. پاسخ‌های شفاف، خوانا، ساختاریافته و طبیعی به زبان کاربر بنویس."
                        )
                    )
                )
            )
            put("contents", contents)
        }.toString()

        keyPool.executeWithFailover(onKeySwitch = onStatus) { keyEntry ->
            callStreamChat(keyEntry.key, modelId, payload, onDelta)
        }
    }

    /**
     * Transcribes recorded in-app audio (M4A/AAC) to clean Persian text using free-tier
     * Gemini multimodal generateContent API (inlineData).
     */
    suspend fun transcribeAudioWithGemini(
        audioBytes: ByteArray,
        mimeType: String = "audio/mp4",
        modelId: String = "gemini-2.5-flash",
        onStatus: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        if (audioBytes.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("فایل صوتی ضبط‌شده خالی است."))
        }

        val base64Audio = Base64.encodeToString(audioBytes, Base64.NO_WRAP)
        val parts = JSONArray().apply {
            put(
                JSONObject().put(
                    "text",
                    "گفتار موجود در این فایل صوتی را با دقت کامل به متن فارسی (یا زبان اصلی گوینده در صورت غیرفارسی بودن) تبدیل کن. فقط متن دقیق گفتار را بنویس و هیچ توضیح، پیشوند یا نقل‌قول اضافه‌ای نیاور."
                )
            )
            put(
                JSONObject().put(
                    "inlineData",
                    JSONObject().apply {
                        put("mimeType", mimeType)
                        put("data", base64Audio)
                    }
                )
            )
        }

        val payload = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().put("parts", parts)))
        }.toString()

        keyPool.executeWithFailover(onKeySwitch = onStatus) { keyEntry ->
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent"
            val request = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", keyEntry.key)
                .post(payload.toRequestBody(jsonMedia))
                .build()

            executeMapped(request) { body ->
                val root = JSONObject(body)
                val text = extractTextFromCandidates(root).trim()
                if (text.isBlank()) error("متنی از صدای ضبط‌شده استخراج نشد.")
                text
            }
        }
    }

    private suspend fun callStreamChat(
        apiKey: String,
        modelId: String,
        payload: String,
        onDelta: suspend (String) -> Unit
    ): KeyCallOutcome<String> {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:streamGenerateContent?alt=sse"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Accept", "text/event-stream")
            .post(payload.toRequestBody(jsonMedia))
            .build()

        val call = client.newCall(request)
        return try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val bodyStr = response.body?.string().orEmpty()
                    return mapHttpError(response.code, response.header("Retry-After"), bodyStr)
                }

                val stream = response.body?.byteStream()
                    ?: return KeyCallOutcome.FatalError("پاسخ استریم از سرور دریافت نشد.")

                val fullText = StringBuilder()
                BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val line = reader.readLine() ?: break
                        if (!line.startsWith("data:")) continue
                        val jsonPart = line.removePrefix("data:").trim()
                        if (jsonPart.isEmpty() || jsonPart == "[DONE]") continue

                        val delta = runCatching {
                            extractTextFromCandidates(JSONObject(jsonPart))
                        }.getOrDefault("")

                        if (delta.isNotEmpty()) {
                            fullText.append(delta)
                            onDelta(delta)
                        }
                    }
                }

                val finalStr = fullText.toString().trim()
                if (finalStr.isEmpty()) {
                    KeyCallOutcome.FatalError("پاسخ متنی از مدل دریافت نشد.")
                } else {
                    KeyCallOutcome.Success(finalStr)
                }
            }
        } catch (ce: CancellationException) {
            call.cancel()
            throw ce
        } catch (e: Exception) {
            KeyCallOutcome.FatalError("خطای شبکه در چت: ${e.localizedMessage ?: "اتصال اینترنت را بررسی کنید."}")
        }
    }

    private fun <T> executeMapped(
        request: Request,
        parser: (String) -> T
    ): KeyCallOutcome<T> {
        return try {
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    try {
                        KeyCallOutcome.Success(parser(bodyStr))
                    } catch (e: Exception) {
                        KeyCallOutcome.FatalError(e.message ?: "خطا در پردازش پاسخ سرور")
                    }
                } else {
                    mapHttpError(response.code, response.header("Retry-After"), bodyStr)
                }
            }
        } catch (e: Exception) {
            KeyCallOutcome.FatalError("خطای شبکه: ${e.localizedMessage ?: "اتصال اینترنت را بررسی کنید."}")
        }
    }

    /**
     * Strict HTTP 403 regional/VPN key protection matching GeminiTtsRepository:
     * NEVER mark keys INVALID on regional 403; only 401 or explicit API_KEY_INVALID invalidates a key.
     */
    private fun <T> mapHttpError(code: Int, retryAfterHeader: String?, bodyStr: String): KeyCallOutcome<T> {
        return when (code) {
            429 -> {
                val retryAfter = retryAfterHeader?.toLongOrNull()
                KeyCallOutcome.RateLimited(retryAfter, extractGoogleError(bodyStr, "محدودیت نرخ درخواست (429)"))
            }
            401 -> {
                KeyCallOutcome.InvalidKey(extractGoogleError(bodyStr, "کلید API نامعتبر است (401)"))
            }
            403 -> {
                val lower = bodyStr.lowercase()
                val isExplicitBadKey = lower.contains("api_key_invalid") ||
                    lower.contains("api key not valid") ||
                    lower.contains("api key expired") ||
                    lower.contains("api_key_service_blocked")
                if (isExplicitBadKey) {
                    KeyCallOutcome.InvalidKey(extractGoogleError(bodyStr, "کلید API نامعتبر یا غیرفعال است (403)"))
                } else {
                    KeyCallOutcome.FatalError(
                        "دسترسی از این IP توسط گوگل محدود شده است (خطای 403). لطفاً VPN را بررسی کنید؛ کلیدهای شما سالم باقی ماندند."
                    )
                }
            }
            else -> {
                KeyCallOutcome.FatalError(extractGoogleError(bodyStr, "خطای سرور ($code)"))
            }
        }
    }

    private fun extractTextFromCandidates(root: JSONObject): String {
        val sb = StringBuilder()
        val candidates = root.optJSONArray("candidates") ?: return ""
        val first = candidates.optJSONObject(0) ?: return ""
        val parts = first.optJSONObject("content")?.optJSONArray("parts") ?: return ""
        for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            val t = part.optString("text", "")
            if (t.isNotEmpty()) sb.append(t)
        }
        return sb.toString()
    }

    private fun extractGoogleError(body: String, fallback: String): String {
        return runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message").takeUnless { it.isNullOrBlank() }
        }.getOrNull() ?: fallback
    }
}
