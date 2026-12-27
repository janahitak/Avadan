package com.ostadweb.avadan.data

import com.ostadweb.avadan.BuildConfig
import kotlinx.serialization.Serializable

@Serializable
enum class AppThemeMode(
    val titleFa: String,
    val subtitleFa: String
) {
    SYSTEM("پیروی از سیستم", "تطبیق خودکار با حالت روشن یا تاریک گوشی"),
    LIGHT("روشن معمولی", "ظاهر مدرن و شفاف برای استفاده روزمره"),
    DARK("تیره معمولی", "هماهنگ با تم تاریک سایت مرجع آوا"),
    ACCESSIBILITY_DARK("دسترس‌پذیری تاریک (کم‌خیرگی)", "دکمه‌های تیره با متن سفید پرکنتراست (بدون خیرگی)"),
    ACCESSIBILITY_AMOLED("دسترس‌پذیری AMOLED (کنتراست بالا)", "پس‌زمینه مشکی خالص، کادر مشخص و متن روشن")
}

@Serializable
enum class AudioExportFormat(
    val titleFa: String,
    val extension: String,
    val mimeType: String
) {
    M4A("M4A (AAC) — کم‌حجم برای اشتراک", "m4a", "audio/mp4"),
    WAV("WAV — کیفیت استودیویی بدون فشرده‌سازی", "wav", "audio/wav")
}

@Serializable
data class A11ySettings(
    val themeMode: AppThemeMode = AppThemeMode.ACCESSIBILITY_DARK,
    val fontScale: Float = 1.0f,
    val extraLineSpacing: Boolean = false,
    val focusMode: Boolean = false,
    val playbackSpeed: Float = 1.0f
)

@Serializable
enum class ApiKeyStatus(val labelFa: String) {
    READY("آماده"),
    ACTIVE("فعال"),
    COOLDOWN("استراحت موقت (محدودیت)"),
    INVALID("نامعتبر / مسدود"),
    DISABLED("غیرفعال")
}

@Serializable
data class ApiKeyEntry(
    val id: String,
    val label: String,
    val key: String,
    val enabled: Boolean = true,
    val status: ApiKeyStatus = ApiKeyStatus.READY,
    val cooldownUntilMs: Long = 0L,
    val consecutive429Count: Int = 0,
    val successCount: Int = 0,
    val lastUsedMs: Long = 0L,
    val lastError: String? = null
) {
    fun maskedKey(): String {
        val trimmed = key.trim()
        if (trimmed.length <= 10) return "••••••"
        return "${trimmed.take(6)}••••${trimmed.takeLast(4)}"
    }
}

@Serializable
enum class VoiceGender(val labelFa: String) {
    FEMALE("زن"),
    MALE("مرد"),
    NEUTRAL("خنثی / نامشخص")
}

data class VoiceOption(
    val id: String,
    val displayFa: String,
    val gender: VoiceGender
)

data class LanguageOption(
    val code: String,
    val labelFa: String
)

@Serializable
data class TtsModelOption(
    val id: String,
    val displayName: String,
    val note: String = ""
)

@Serializable
data class ChatModelOption(
    val id: String,
    val displayName: String,
    val note: String = ""
)

@Serializable
enum class ChatRole {
    USER,
    MODEL
}

@Serializable
data class ChatMessage(
    val id: String,
    val role: ChatRole,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

@Serializable
data class CustomVoice(
    val id: String,
    val name: String,
    val description: String,
    val gender: VoiceGender,
    val languageCode: String,
    val baseVoiceId: String,
    val saveOnGoogle: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class SavedProfile(
    val id: String,
    val name: String,
    val languageCode: String,
    val gender: VoiceGender,
    val voiceId: String,
    val customVoiceId: String? = null,
    val modelId: String,
    val sampleRateHz: Int = 24000,
    val toneStyle: String = ""
)

@Serializable
data class AudioLibraryItem(
    val id: String,
    val title: String,
    val fileName: String,
    val format: AudioExportFormat = AudioExportFormat.WAV,
    val voiceLabel: String,
    val textPreview: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val sizeBytes: Long = 0L
)

data class VoicePreset(
    val titleFa: String,
    val descriptionFa: String,
    val gender: VoiceGender,
    val suggestedBaseVoice: String
)

data class TonePreset(
    val titleFa: String,
    val instructionFa: String
)

object AppCatalogs {
    const val MAX_API_KEYS = 30
    const val TUTORIAL_VIDEO_URL = "https://www.youtube.com/watch?v=QHiNAH97ErA"
    const val AI_STUDIO_KEY_URL = "https://aistudio.google.com/apikey"
    const val FEEDBACK_EMAIL = "mailto:support@skillvid.com?subject=Avadan%20Android%20Feedback"
    const val VOICE_PREVIEW_SAMPLE_FA = "سلام، این نمونه صدای انتخابی شما در برنامه آوادان است."

    val defaultModels = listOf(
        TtsModelOption("gemini-2.5-flash-preview-tts", "Gemini 2.5 Flash TTS", "پایدار، سریع و پیشنهادی"),
        TtsModelOption("gemini-2.5-pro-preview-tts", "Gemini 2.5 Pro TTS", "کیفیت استودیویی بالا"),
        TtsModelOption("gemini-3.1-flash-tts-preview", "Gemini 3.1 Flash TTS", "نسل جدید با کنترل احساسات")
    )

    val defaultChatModels = listOf(
        ChatModelOption("gemini-2.5-flash", "Gemini 2.5 Flash", "سریع، رایگان و چندوجهی (پیشنهادی)"),
        ChatModelOption("gemini-2.5-flash-lite", "Gemini 2.5 Flash-Lite", "بسیار سبک و پرسرعت"),
        ChatModelOption("gemini-2.5-pro", "Gemini 2.5 Pro", "استدلال عمیق و دقیق")
    )

    val tonePresets = listOf(
        TonePreset("گوینده خبر", "با لحن رسمی، شفاف، شمرده، مطمئن و بدون اغراق مانند یک گوینده خبر حرفه‌ای بخوان."),
        TonePreset("راوی داستان", "با لحن گرم، روایی، احساسی و مکث‌های طبیعی مانند راوی کتاب صوتی بخوان."),
        TonePreset("مدرس آموزشی", "با لحن واضح، صبور، ساختارمند و تأکید دقیق روی مفاهیم کلیدی آموزش بده."),
        TonePreset("صمیمی و دوستانه", "با لحن محاوره‌ای، گرم، راحت و خودمانی مانند گفت‌وگو با یک دوست نزدیک صحبت کن."),
        TonePreset("پرانرژی تبلیغاتی", "با لحن پرنشاط، رسا، محکم و هیجان‌انگیز مناسب تیزر و معرفی محصول اجرا کن."),
        TonePreset("مدیتیشن و آرامش", "با صدای بسیار آرام، نرم، آهسته و آرامش‌بخش همراه با مکث‌های تنفسی ملایم بخوان.")
    )

    val speechLanguages = listOf(
        LanguageOption("auto", "تشخیص خودکار"),
        LanguageOption("fa-IR", "فارسی"),
        LanguageOption("ar-XA", "عربی"),
        LanguageOption("en-US", "انگلیسی"),
        LanguageOption("tr-TR", "ترکی استانبولی"),
        LanguageOption("de-DE", "آلمانی"),
        LanguageOption("fr-FR", "فرانسوی"),
        LanguageOption("es-ES", "اسپانیایی"),
        LanguageOption("ru-RU", "روسی"),
        LanguageOption("it-IT", "ایتالیایی"),
        LanguageOption("hi-IN", "هندی"),
        LanguageOption("ur-PK", "اردو"),
        LanguageOption("az-AZ", "ترکی آذربایجانی"),
        LanguageOption("zh-CN", "چینی (ماندارین)"),
        LanguageOption("ja-JP", "ژاپنی"),
        LanguageOption("ko-KR", "کره‌ای"),
        LanguageOption("ps-AF", "پشتو")
    )

    val voiceDesignLanguages = listOf(
        LanguageOption("fa-IR", "فارسی (fa-IR)"),
        LanguageOption("en-US", "انگلیسی آمریکا (en-US)"),
        LanguageOption("en-GB", "انگلیسی بریتانیا (en-GB)"),
        LanguageOption("ar-XA", "عربی"),
        LanguageOption("tr-TR", "ترکی"),
        LanguageOption("fr-FR", "فرانسوی"),
        LanguageOption("de-DE", "آلمانی"),
        LanguageOption("es-ES", "اسپانیایی"),
        LanguageOption("ru-RU", "روسی"),
        LanguageOption("hi-IN", "هندی"),
        LanguageOption("ja-JP", "ژاپنی"),
        LanguageOption("ko-KR", "کره‌ای"),
        LanguageOption("zh-CN", "چینی")
    )

    val allVoices = listOf(
        // 14 Female voices
        VoiceOption("Zephyr", "Zephyr — روشن و صمیمی", VoiceGender.FEMALE),
        VoiceOption("Kore", "Kore — قاطع و شفاف", VoiceGender.FEMALE),
        VoiceOption("Leda", "Leda — جوان و پرانرژی", VoiceGender.FEMALE),
        VoiceOption("Aoede", "Aoede — روان و طبیعی", VoiceGender.FEMALE),
        VoiceOption("Autonoe", "Autonoe — درخشان و گرم", VoiceGender.FEMALE),
        VoiceOption("Callirrhoe", "Callirrhoe — آرام و دلنشین", VoiceGender.FEMALE),
        VoiceOption("Despina", "Despina — نرم و یکدست", VoiceGender.FEMALE),
        VoiceOption("Erinome", "Erinome — واضح و دقیق", VoiceGender.FEMALE),
        VoiceOption("Gacrux", "Gacrux — پخته و رسمی", VoiceGender.FEMALE),
        VoiceOption("Laomedeia", "Laomedeia — شاداب و پویا", VoiceGender.FEMALE),
        VoiceOption("Pulcherrima", "Pulcherrima — صریح و رسا", VoiceGender.FEMALE),
        VoiceOption("Sulafat", "Sulafat — گرم و روایی", VoiceGender.FEMALE),
        VoiceOption("Vindemiatrix", "Vindemiatrix — ملایم و آرامش‌بخش", VoiceGender.FEMALE),
        VoiceOption("Achernar", "Achernar — لطیف و کتاب‌صوتی", VoiceGender.FEMALE),
        // 16 Male voices
        VoiceOption("Puck", "Puck — سرزنده و پرنشاط", VoiceGender.MALE),
        VoiceOption("Charon", "Charon — خبری و مستند", VoiceGender.MALE),
        VoiceOption("Fenrir", "Fenrir — پرانرژی و هیجانی", VoiceGender.MALE),
        VoiceOption("Orus", "Orus — جدی و استوار", VoiceGender.MALE),
        VoiceOption("Achird", "Achird — دوستانه و صمیمی", VoiceGender.MALE),
        VoiceOption("Algenib", "Algenib — بم و سنگین", VoiceGender.MALE),
        VoiceOption("Algieba", "Algieba — روان و رادیویی", VoiceGender.MALE),
        VoiceOption("Alnilam", "Alnilam — محکم و تبلیغاتی", VoiceGender.MALE),
        VoiceOption("Enceladus", "Enceladus — آرام و نفس‌دار", VoiceGender.MALE),
        VoiceOption("Iapetus", "Iapetus — شفاف و آموزشی", VoiceGender.MALE),
        VoiceOption("Rasalgethi", "Rasalgethi — توضیحی و مستند", VoiceGender.MALE),
        VoiceOption("Sadachbia", "Sadachbia — زنده و گفت‌وگومحور", VoiceGender.MALE),
        VoiceOption("Sadaltager", "Sadaltager — دانا و روایی", VoiceGender.MALE),
        VoiceOption("Schedar", "Schedar — متعادل و رسمی", VoiceGender.MALE),
        VoiceOption("Umbriel", "Umbriel — راحت و خودمانی", VoiceGender.MALE),
        VoiceOption("Zubenelgenubi", "Zubenelgenubi — محاوره‌ای و طبیعی", VoiceGender.MALE)
    )

    val emotionTags = listOf(
        "[خوشحال]" to "شادی و لبخند در لحن",
        "[غمگین]" to "لحن آرام و اندوهگین",
        "[هیجان‌زده]" to "پرانرژی و مشتاق",
        "[آرام و شمرده]" to "ملایم با سرعت متعادل",
        "[نجوا]" to "صدای آهسته و رازآلود",
        "[جدی و رسمی]" to "لحن خبری و مستند",
        "[متعجب]" to "حیرت و شگفتی",
        "[مکث کوتاه]" to "وقفه کوتاه طبیعی",
        "[خنده ملایم]" to "تبسم و خنده کوتاه"
    )

    val emotionIntensities = listOf("ملایم", "متوسط", "قوی")

    val voiceDesignPresets = listOf(
        VoicePreset(
            titleFa = "گوینده خبر حرفه‌ای",
            descriptionFa = "صدای رسمی، شفاف، با تلفظ دقیق، لحن مطمئن و سرعت متعادل مناسب اخبار و مستند.",
            gender = VoiceGender.MALE,
            suggestedBaseVoice = "Charon"
        ),
        VoicePreset(
            titleFa = "راوی کتاب صوتی",
            descriptionFa = "صدای گرم، آرام، عمیق و داستان‌گو با مکث‌های طبیعی برای روایت طولانی بدون خستگی.",
            gender = VoiceGender.FEMALE,
            suggestedBaseVoice = "Sulafat"
        ),
        VoicePreset(
            titleFa = "دوست صمیمی و گرم",
            descriptionFa = "لحن محاوره‌ای، صمیمی، طبیعی و پرانرژی شبیه گفت‌وگو با یک دوست نزدیک.",
            gender = VoiceGender.FEMALE,
            suggestedBaseVoice = "Zephyr"
        ),
        VoicePreset(
            titleFa = "پیرمرد دانا",
            descriptionFa = "صدای پخته، بم، آرام و باوقار با ریتم شمرده و لحن حکیمانه.",
            gender = VoiceGender.MALE,
            suggestedBaseVoice = "Algenib"
        ),
        VoicePreset(
            titleFa = "انیمیشن شاد و کودکانه",
            descriptionFa = "صدای پرنشاط، بازیگوش، شاداب و پرهیجان مناسب قصه و محتوای کودکانه.",
            gender = VoiceGender.MALE,
            suggestedBaseVoice = "Puck"
        ),
        VoicePreset(
            titleFa = "گوینده تبلیغاتی",
            descriptionFa = "صدای رسا، محکم، جذاب و پرانرژی برای معرفی محصول و تیزرهای تبلیغاتی.",
            gender = VoiceGender.MALE,
            suggestedBaseVoice = "Alnilam"
        )
    )
}

@Serializable
data class DriveSyncPreferences(
    val includeApiKeys: Boolean = false,
    val includeProfiles: Boolean = true,
    val includeSettings: Boolean = true,
    val includeDrafts: Boolean = true,
    val includeCustomVoices: Boolean = true,
    val includeChatHistory: Boolean = true,
    val lastBackupIso: String? = null,
    val connectedEmail: String? = null
) {
    fun hasAnySelected(): Boolean =
        includeApiKeys || includeProfiles || includeSettings || includeDrafts || includeCustomVoices || includeChatHistory
}

@Serializable
data class EncryptedBlob(
    val algorithm: String = "AES-256-GCM",
    val kdf: String = "PBKDF2WithHmacSHA256",
    val iterations: Int = 100000,
    val saltBase64: String,
    val ivBase64: String,
    val cipherTextBase64: String
)

@Serializable
data class AvadanBackupDocument(
    val schemaVersion: Int = 2,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val createdAtIso: String,
    val includedSections: List<String>,
    val encryptedApiKeys: EncryptedBlob? = null,
    val profiles: List<SavedProfile>? = null,
    val a11ySettings: A11ySettings? = null,
    val draftText: String? = null,
    val draftHistory: List<String>? = null,
    val customVoices: List<CustomVoice>? = null,
    val chatMessages: List<ChatMessage>? = null
)
