package com.ostadweb.avadan.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SecureStorage(context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    var isEncryptionFallbackActive: Boolean = false
        private set

    private val encryptedPrefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "avadan_secure_keys_v1",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (_: Exception) {
        isEncryptionFallbackActive = true
        context.getSharedPreferences("avadan_secure_keys_fallback_v1", Context.MODE_PRIVATE)
    }

    private val appPrefs: SharedPreferences =
        context.getSharedPreferences("avadan_app_prefs_v1", Context.MODE_PRIVATE)

    fun loadApiKeys(): List<ApiKeyEntry> {
        val raw = encryptedPrefs.getString("api_keys_json", null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<ApiKeyEntry>>(raw) }.getOrDefault(emptyList())
    }

    fun saveApiKeys(keys: List<ApiKeyEntry>) {
        val capped = keys.take(AppCatalogs.MAX_API_KEYS)
        encryptedPrefs.edit().putString("api_keys_json", json.encodeToString(capped)).apply()
    }

    fun loadActiveKeyId(): String? = encryptedPrefs.getString("active_key_id", null)

    fun saveActiveKeyId(id: String?) {
        encryptedPrefs.edit().putString("active_key_id", id).apply()
    }

    fun loadA11ySettings(): A11ySettings {
        val raw = appPrefs.getString("a11y_settings", null) ?: return A11ySettings()
        // Graceful migration from legacy theme enum names
        val migrated = raw
            .replace("\"DARK_LOW_GLARE\"", "\"ACCESSIBILITY_DARK\"")
            .replace("\"AMOLED_BLACK\"", "\"ACCESSIBILITY_AMOLED\"")
            .replace("\"YELLOW_ON_BLACK\"", "\"ACCESSIBILITY_AMOLED\"")
        return runCatching { json.decodeFromString<A11ySettings>(migrated) }.getOrDefault(A11ySettings())
    }

    fun saveA11ySettings(settings: A11ySettings) {
        appPrefs.edit().putString("a11y_settings", json.encodeToString(settings)).apply()
    }

    fun loadDraftText(): String = appPrefs.getString("draft_text", "") ?: ""

    fun saveDraftText(text: String) {
        appPrefs.edit().putString("draft_text", text).apply()
    }

    fun loadCustomVoices(): List<CustomVoice> {
        val raw = appPrefs.getString("custom_voices", null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<CustomVoice>>(raw) }.getOrDefault(emptyList())
    }

    fun saveCustomVoices(voices: List<CustomVoice>) {
        appPrefs.edit().putString("custom_voices", json.encodeToString(voices)).apply()
    }

    fun loadProfiles(): List<SavedProfile> {
        val raw = appPrefs.getString("saved_profiles", null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<SavedProfile>>(raw) }.getOrDefault(emptyList())
    }

    fun saveProfiles(profiles: List<SavedProfile>) {
        appPrefs.edit().putString("saved_profiles", json.encodeToString(profiles)).apply()
    }

    fun loadDraftHistory(): List<String> {
        val raw = appPrefs.getString("draft_history", null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    fun saveDraftHistory(items: List<String>) {
        appPrefs.edit().putString("draft_history", json.encodeToString(items.take(25))).apply()
    }

    fun loadAudioLibrary(): List<AudioLibraryItem> {
        val raw = appPrefs.getString("audio_library_items", null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<AudioLibraryItem>>(raw) }.getOrDefault(emptyList())
    }

    fun saveAudioLibrary(items: List<AudioLibraryItem>) {
        appPrefs.edit().putString("audio_library_items", json.encodeToString(items.take(100))).apply()
    }

    fun loadExportFormat(): AudioExportFormat {
        val raw = appPrefs.getString("audio_export_format", null) ?: return AudioExportFormat.M4A
        return runCatching { AudioExportFormat.valueOf(raw) }.getOrDefault(AudioExportFormat.M4A)
    }

    fun saveExportFormat(format: AudioExportFormat) {
        appPrefs.edit().putString("audio_export_format", format.name).apply()
    }

    fun loadChatMessages(): List<ChatMessage> {
        val raw = appPrefs.getString("chat_messages_v1", null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<ChatMessage>>(raw).map { it.copy(isStreaming = false) }
        }.getOrDefault(emptyList())
    }

    fun saveChatMessages(messages: List<ChatMessage>) {
        val cleaned = messages.takeLast(80).map { it.copy(isStreaming = false) }
        appPrefs.edit().putString("chat_messages_v1", json.encodeToString(cleaned)).apply()
    }

    fun loadChatModelId(): String =
        appPrefs.getString("chat_model_id", null) ?: AppCatalogs.defaultChatModels.first().id

    fun saveChatModelId(modelId: String) {
        appPrefs.edit().putString("chat_model_id", modelId).apply()
    }

    fun loadDriveSyncPrefs(): DriveSyncPreferences {
        val raw = appPrefs.getString("drive_sync_prefs", null) ?: return DriveSyncPreferences()
        return runCatching { json.decodeFromString<DriveSyncPreferences>(raw) }.getOrDefault(DriveSyncPreferences())
    }

    fun saveDriveSyncPrefs(prefs: DriveSyncPreferences) {
        appPrefs.edit().putString("drive_sync_prefs", json.encodeToString(prefs)).apply()
    }
}
