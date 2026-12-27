package com.ostadweb.avadan.data

import android.util.Base64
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
import java.util.concurrent.TimeUnit

data class SpeechGenerationRequest(
    val text: String,
    val modelId: String,
    val voiceName: String,
    val languageCode: String,
    val toneStyle: String,
    val customVoiceDescription: String?,
    val dualSpeakerEnabled: Boolean,
    val speakerAVoice: String,
    val speakerBVoice: String,
    val splitLongText: Boolean,
    val targetSampleRateHz: Int
)

class GeminiTtsRepository(
    private val keyPool: ApiKeyPoolManager
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(45, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun generateSpeechPcmChunks(
        req: SpeechGenerationRequest,
        onStatus: (String) -> Unit
    ): Result<List<Pair<ByteArray, Int>>> = withContext(Dispatchers.IO) {
        val chunks = if (req.splitLongText) splitTextSmart(req.text, maxChars = 900) else listOf(req.text.trim())
        val pcmResults = mutableListOf<Pair<ByteArray, Int>>()

        for ((index, chunk) in chunks.withIndex()) {
            currentCoroutineContext().ensureActive()
            if (chunks.size > 1) {
                onStatus("تولید بخش ${index + 1} از ${chunks.size}...")
            } else {
                onStatus("در حال ارسال به Gemini TTS...")
            }

            val chunkResult = fetchChunkAudio(req, chunk, onStatus)
            if (chunkResult.isFailure) {
                return@withContext Result.failure(
                    chunkResult.exceptionOrNull() ?: IllegalStateException("خطا در تولید صدا")
                )
            }
            pcmResults.add(AudioEncoder.extractPcmBytes(chunkResult.getOrThrow()))
        }

        Result.success(pcmResults)
    }

    /**
     * Streams PCM chunks directly to caller without saving any file to storage.
     */
    suspend fun streamSpeechPcmChunks(
        req: SpeechGenerationRequest,
        onStatus: (String) -> Unit,
        onChunkReady: suspend (pcmBytes: ByteArray, sampleRate: Int, chunkIndex: Int, totalChunks: Int) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val chunks = if (req.splitLongText) splitTextSmart(req.text, maxChars = 700) else listOf(req.text.trim())

        for ((index, chunk) in chunks.withIndex()) {
            currentCoroutineContext().ensureActive()
            if (chunks.size > 1) {
                onStatus("خوانش فوری بخش ${index + 1} از ${chunks.size}...")
            } else {
                onStatus("در حال آماده‌سازی خوانش فوری...")
            }

            val chunkResult = fetchChunkAudio(req, chunk, onStatus)
            if (chunkResult.isFailure) {
                return@withContext Result.failure(
                    chunkResult.exceptionOrNull() ?: IllegalStateException("خطا در خوانش فوری صدا")
                )
            }
            val (pcm, sampleRate) = AudioEncoder.extractPcmBytes(chunkResult.getOrThrow())
            onChunkReady(pcm, sampleRate, index + 1, chunks.size)
        }

        Result.success(Unit)
    }

    suspend fun generateVoicePreviewPcm(
        modelId: String,
        voiceName: String,
        customVoiceDescription: String?,
        onStatus: (String) -> Unit
    ): Result<Pair<ByteArray, Int>> = withContext(Dispatchers.IO) {
        val req = SpeechGenerationRequest(
            text = AppCatalogs.VOICE_PREVIEW_SAMPLE_FA,
            modelId = modelId,
            voiceName = voiceName,
            languageCode = "fa-IR",
            toneStyle = "",
            customVoiceDescription = customVoiceDescription,
            dualSpeakerEnabled = false,
            speakerAVoice = voiceName,
            speakerBVoice = voiceName,
            splitLongText = false,
            targetSampleRateHz = 24000
        )
        val res = fetchChunkAudio(req, req.text, onStatus)
        res.map { AudioEncoder.extractPcmBytes(it) }
    }

    private suspend fun fetchChunkAudio(
        req: SpeechGenerationRequest,
        chunk: String,
        onStatus: (String) -> Unit
    ): Result<ByteArray> {
        val promptText = buildDirectorPrompt(
            chunk = chunk,
            languageCode = req.languageCode,
            toneStyle = req.toneStyle,
            customVoiceDescription = req.customVoiceDescription
        )

        val payload = buildTtsPayload(
            promptText = promptText,
            voiceName = req.voiceName,
            dualSpeakerEnabled = req.dualSpeakerEnabled,
            speakerAVoice = req.speakerAVoice,
            speakerBVoice = req.speakerBVoice
        )

        return keyPool.executeWithFailover(onKeySwitch = onStatus) { keyEntry ->
            callGenerateAudio(keyEntry.key, req.modelId, payload)
        }
    }

    suspend fun injectEmotionsWithAi(
        text: String,
        intensityFa: String,
        onStatus: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val instruction = buildString {
            appendLine("تو یک کارگردان صوتی حرفه‌ای هستی. متن زیر را بدون تغییر دادن کلمات اصلی آن، فقط با افزودن برچسب‌های احساسی و مکث کوتاه داخل کروشه (مانند [خوشحال]، [آرام و شمرده]، [هیجان‌زده]، [مکث کوتاه]، [جدی و رسمی]) برای خوانش طبیعی‌تر آماده کن.")
            appendLine("شدت احساسات: $intensityFa")
            appendLine("فقط متن نهایی آماده خوانش را برگردان و توضیح اضافه ننویس.")
            appendLine()
            appendLine("متن:")
            append(text)
        }

        val payload = JSONObject().apply {
            put("contents", JSONArray().put(
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", instruction)))
            ))
        }.toString()

        keyPool.executeWithFailover(onKeySwitch = onStatus) { keyEntry ->
            callGenerateText(keyEntry.key, "gemini-2.5-flash", payload)
        }
    }

    suspend fun fetchAvailableTtsModels(
        onStatus: (String) -> Unit
    ): Result<List<TtsModelOption>> = withContext(Dispatchers.IO) {
        keyPool.executeWithFailover(onKeySwitch = onStatus) { keyEntry ->
            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models?pageSize=100")
                .addHeader("x-goog-api-key", keyEntry.key)
                .get()
                .build()

            executeMapped(request) { body ->
                val root = JSONObject(body)
                val modelsArr = root.optJSONArray("models") ?: JSONArray()
                val discovered = mutableListOf<TtsModelOption>()
                for (i in 0 until modelsArr.length()) {
                    val m = modelsArr.getJSONObject(i)
                    val fullName = m.optString("name", "")
                    val id = fullName.removePrefix("models/")
                    if (id.contains("tts", ignoreCase = true)) {
                        val display = m.optString("displayName", id).ifBlank { id }
                        discovered.add(TtsModelOption(id = id, displayName = display, note = "یافت‌شده از سرور گوگل"))
                    }
                }
                if (discovered.isEmpty()) AppCatalogs.defaultModels else discovered
            }
        }
    }

    suspend fun testSingleKey(keyEntry: ApiKeyEntry): Result<String> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models?pageSize=1")
            .addHeader("x-goog-api-key", keyEntry.key)
            .get()
            .build()

        when (val outcome = executeMapped(request) { "کلید سالم و آماده استفاده است." }) {
            is KeyCallOutcome.Success -> {
                keyPool.markSuccess(keyEntry.id)
                Result.success(outcome.data)
            }
            is KeyCallOutcome.RateLimited -> {
                keyPool.markRateLimited(keyEntry.id, outcome.retryAfterSec, outcome.message)
                Result.failure(IllegalStateException("محدودیت موقت (429): ${outcome.message}"))
            }
            is KeyCallOutcome.InvalidKey -> {
                keyPool.markInvalid(keyEntry.id, outcome.message)
                Result.failure(IllegalStateException("کلید نامعتبر: ${outcome.message}"))
            }
            is KeyCallOutcome.FatalError -> Result.failure(IllegalStateException(outcome.message))
        }
    }

    private fun buildDirectorPrompt(
        chunk: String,
        languageCode: String,
        toneStyle: String,
        customVoiceDescription: String?
    ): String {
        val cues = mutableListOf<String>()
        if (languageCode != "auto") {
            cues.add("Language: $languageCode")
        }
        if (!customVoiceDescription.isNullOrBlank()) {
            cues.add("Voice persona: ${customVoiceDescription.trim()}")
        }
        if (toneStyle.isNotBlank()) {
            cues.add("Reading style: ${toneStyle.trim()}")
        }
        return if (cues.isEmpty()) {
            chunk
        } else {
            "Read the following text naturally (${cues.joinToString("; ")}):\n$chunk"
        }
    }

    private fun buildTtsPayload(
        promptText: String,
        voiceName: String,
        dualSpeakerEnabled: Boolean,
        speakerAVoice: String,
        speakerBVoice: String
    ): String {
        val speechConfig = JSONObject().apply {
            if (dualSpeakerEnabled) {
                put("multiSpeakerVoiceConfig", JSONObject().apply {
                    put("speakerVoiceConfigs", JSONArray().apply {
                        put(JSONObject().apply {
                            put("speaker", "Speaker A")
                            put("voiceConfig", JSONObject().put(
                                "prebuiltVoiceConfig",
                                JSONObject().put("voiceName", speakerAVoice)
                            ))
                        })
                        put(JSONObject().apply {
                            put("speaker", "Speaker B")
                            put("voiceConfig", JSONObject().put(
                                "prebuiltVoiceConfig",
                                JSONObject().put("voiceName", speakerBVoice)
                            ))
                        })
                    })
                })
            } else {
                put("voiceConfig", JSONObject().put(
                    "prebuiltVoiceConfig",
                    JSONObject().put("voiceName", voiceName)
                ))
            }
        }

        val generationConfig = JSONObject().apply {
            put("responseModalities", JSONArray().put("AUDIO"))
            put("speechConfig", speechConfig)
        }

        return JSONObject().apply {
            put("contents", JSONArray().put(
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", promptText)))
            ))
            put("generationConfig", generationConfig)
        }.toString()
    }

    private fun callGenerateAudio(apiKey: String, modelId: String, payload: String): KeyCallOutcome<ByteArray> {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(payload.toRequestBody(jsonMedia))
            .build()

        return executeMapped(request) { body ->
            val root = JSONObject(body)
            val candidates = root.optJSONArray("candidates")
                ?: error("پاسخ صوتی از سرور دریافت نشد.")
            for (c in 0 until candidates.length()) {
                val parts = candidates.getJSONObject(c)
                    .optJSONObject("content")
                    ?.optJSONArray("parts") ?: continue
                for (p in 0 until parts.length()) {
                    val inlineData = parts.getJSONObject(p).optJSONObject("inlineData") ?: continue
                    val b64 = inlineData.optString("data", "")
                    if (b64.isNotBlank()) {
                        return@executeMapped Base64.decode(b64, Base64.DEFAULT)
                    }
                }
            }
            error("مدل خروجی صوتی برنگرداند. لطفاً مدل TTS یا متن ورودی را بررسی کنید.")
        }
    }

    private fun callGenerateText(apiKey: String, modelId: String, payload: String): KeyCallOutcome<String> {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(payload.toRequestBody(jsonMedia))
            .build()

        return executeMapped(request) { body ->
            val root = JSONObject(body)
            val text = root.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text", "")
                ?.trim()
                .orEmpty()
            if (text.isBlank()) error("پاسخ متنی از AI دریافت نشد.")
            text
        }
    }

    private fun <T> executeMapped(
        request: Request,
        parser: (String) -> T
    ): KeyCallOutcome<T> {
        return try {
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                when {
                    response.isSuccessful -> {
                        try {
                            KeyCallOutcome.Success(parser(bodyStr))
                        } catch (e: Exception) {
                            KeyCallOutcome.FatalError(e.message ?: "خطا در پردازش پاسخ سرور")
                        }
                    }
                    response.code == 429 -> {
                        val retryAfter = response.header("Retry-After")?.toLongOrNull()
                        KeyCallOutcome.RateLimited(retryAfter, extractGoogleError(bodyStr, "محدودیت نرخ درخواست (429)"))
                    }
                    response.code == 401 -> {
                        KeyCallOutcome.InvalidKey(extractGoogleError(bodyStr, "کلید API نامعتبر است (401)"))
                    }
                    response.code == 403 -> {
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
                        KeyCallOutcome.FatalError(extractGoogleError(bodyStr, "خطای سرور (${response.code})"))
                    }
                }
            }
        } catch (e: Exception) {
            KeyCallOutcome.FatalError("خطای شبکه: ${e.localizedMessage ?: "اتصال اینترنت را بررسی کنید."}")
        }
    }

    private fun extractGoogleError(body: String, fallback: String): String {
        return runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message").takeUnless { it.isNullOrBlank() }
        }.getOrNull() ?: fallback
    }

    private fun splitTextSmart(input: String, maxChars: Int): List<String> {
        val cleaned = input.trim()
        if (cleaned.length <= maxChars) return listOf(cleaned)
        val result = mutableListOf<String>()
        val paragraphs = cleaned.split(Regex("\n+"))
        val buffer = StringBuilder()

        for (para in paragraphs) {
            if (buffer.length + para.length + 1 <= maxChars) {
                if (buffer.isNotEmpty()) buffer.append("\n")
                buffer.append(para)
            } else {
                if (buffer.isNotEmpty()) {
                    result.add(buffer.toString())
                    buffer.clear()
                }
                if (para.length <= maxChars) {
                    buffer.append(para)
                } else {
                    var start = 0
                    while (start < para.length) {
                        val end = (start + maxChars).coerceAtMost(para.length)
                        result.add(para.substring(start, end))
                        start = end
                    }
                }
            }
        }
        if (buffer.isNotEmpty()) result.add(buffer.toString())
        return result
    }
}
