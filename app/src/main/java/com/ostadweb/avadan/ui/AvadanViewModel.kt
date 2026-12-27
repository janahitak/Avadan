package com.ostadweb.avadan.ui

import android.accounts.Account
import android.app.Application
import com.google.android.gms.auth.api.signin.GoogleSignIn
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ostadweb.avadan.data.*
import com.ostadweb.avadan.player.AvadanAudioPlayer
import com.ostadweb.avadan.player.PlayerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class AvadanUiState(
    val a11y: A11ySettings = A11ySettings(),
    val selectedTab: Int = 0, // 0 = Speech, 1 = Voice Design
    val showApiKeysSheet: Boolean = false,
    val apiKeys: List<ApiKeyEntry> = emptyList(),
    val activeKeyId: String? = null,
    // Tab 1: Speech Generation
    val text: String = "",
    val textIsLtr: Boolean = false,
    val emotionIntensity: String = "متوسط",
    val splitLongText: Boolean = true,
    val toneExpanded: Boolean = false,
    val toneStyle: String = "",
    val selectedLanguage: String = "fa-IR",
    val selectedGender: VoiceGender = VoiceGender.FEMALE,
    val selectedVoiceId: String = "Zephyr",
    val selectedCustomVoiceId: String? = null,
    val availableModels: List<TtsModelOption> = AppCatalogs.defaultModels,
    val selectedModelId: String = AppCatalogs.defaultModels.first().id,
    val sampleRateHz: Int = 24000,
    val dualSpeakerExpanded: Boolean = false,
    val speakerAVoice: String = "Zephyr",
    val speakerBVoice: String = "Puck",
    val savedProfiles: List<SavedProfile> = emptyList(),
    // Tab 2: Voice Design
    val customVoices: List<CustomVoice> = emptyList(),
    val designName: String = "",
    val designDescription: String = "",
    val designGender: VoiceGender = VoiceGender.NEUTRAL,
    val designLanguage: String = "fa-IR",
    val designBaseVoice: String = "Zephyr",
    val designSaveOnGoogle: Boolean = true,
    // Async & feedback
    val isBusy: Boolean = false,
    val statusMessage: String = "",
    val errorMessage: String? = null,
    val lastGeneratedFile: File? = null,
    // Settings & Google Drive Sync (v0.1.5)
    val showSettingsSheet: Boolean = false,
    val driveSyncPrefs: DriveSyncPreferences = DriveSyncPreferences(),
    val connectedGoogleEmail: String? = null,
    val isDriveBusy: Boolean = false,
    val driveStatusMessage: String? = null,
    val driveErrorMessage: String? = null,
    val pendingRestoreDoc: AvadanBackupDocument? = null
)

class AvadanViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = SecureStorage(application)
    private val keyPool = ApiKeyPoolManager(storage)
    private val repository = GeminiTtsRepository(keyPool)
    private val driveRepo = GoogleDriveSyncRepository(application)
    private val backupJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private var activeGoogleAccount: Account? = null
    val player = AvadanAudioPlayer(viewModelScope)

    val playerState: StateFlow<PlayerState> = player.state

    private val _ui = MutableStateFlow(
        AvadanUiState(
            a11y = storage.loadA11ySettings(),
            apiKeys = keyPool.getAllKeys(),
            activeKeyId = keyPool.getActiveKeyId(),
            text = storage.loadDraftText(),
            customVoices = storage.loadCustomVoices(),
            savedProfiles = storage.loadProfiles(),
            driveSyncPrefs = storage.loadDriveSyncPrefs(),
            connectedGoogleEmail = GoogleSignIn.getLastSignedInAccount(application)?.email
        )
    )

    init {
        val lastAccount = GoogleSignIn.getLastSignedInAccount(application)
        activeGoogleAccount = lastAccount?.account
        player.setSpeed(_ui.value.a11y.playbackSpeed)
    }
    val ui: StateFlow<AvadanUiState> = _ui.asStateFlow()

    // --- Accessibility Controls ---
    fun cycleTheme() {
        val modes = AppThemeMode.entries
        val next = modes[(modes.indexOf(_ui.value.a11y.themeMode) + 1) % modes.size]
        updateA11y(_ui.value.a11y.copy(themeMode = next))
    }

    fun increaseFontScale() {
        val next = (_ui.value.a11y.fontScale + 0.15f).coerceAtMost(2.0f)
        updateA11y(_ui.value.a11y.copy(fontScale = next))
    }

    fun decreaseFontScale() {
        val next = (_ui.value.a11y.fontScale - 0.15f).coerceAtLeast(1.0f)
        updateA11y(_ui.value.a11y.copy(fontScale = next))
    }

    fun toggleLineSpacing() {
        updateA11y(_ui.value.a11y.copy(extraLineSpacing = !_ui.value.a11y.extraLineSpacing))
    }

    fun toggleFocusMode() {
        updateA11y(_ui.value.a11y.copy(focusMode = !_ui.value.a11y.focusMode))
    }

    private fun updateA11y(next: A11ySettings) {
        storage.saveA11ySettings(next)
        _ui.update { it.copy(a11y = next) }
    }

    // --- Navigation & Sheets ---
    fun selectTab(index: Int) = _ui.update { it.copy(selectedTab = index) }
    fun setApiKeysSheetVisible(visible: Boolean) {
        refreshKeySnapshot()
        _ui.update { it.copy(showApiKeysSheet = visible) }
    }

    // --- Multi-API-Key Pool (1..30) ---
    fun addSingleKey(label: String, key: String) {
        val res = keyPool.addKey(label, key)
        refreshKeySnapshot()
        res.onSuccess {
            _ui.update { s -> s.copy(statusMessage = "کلید «${it.label}» با رمزنگاری محلی ذخیره شد.", errorMessage = null) }
        }.onFailure { err ->
            _ui.update { s -> s.copy(errorMessage = err.message) }
        }
    }

    fun addBulkKeys(multiline: String) {
        val (added, skipped) = keyPool.addBulkKeys(multiline)
        refreshKeySnapshot()
        _ui.update {
            it.copy(
                statusMessage = "$added کلید جدید اضافه شد" + if (skipped > 0) " ($skipped مورد تکراری یا نامعتبر رد شد)." else ".",
                errorMessage = null
            )
        }
    }

    fun removeKey(id: String) {
        keyPool.removeKey(id)
        refreshKeySnapshot()
    }

    fun toggleKeyEnabled(id: String) {
        keyPool.toggleEnabled(id)
        refreshKeySnapshot()
    }

    fun resetKeyCooldowns() {
        keyPool.resetAllCooldowns()
        refreshKeySnapshot()
        _ui.update { it.copy(statusMessage = "وضعیت تمام کلیدهای فعال به حالت آماده بازنشانی شد.", errorMessage = null) }
    }

    fun testKey(entry: ApiKeyEntry) {
        viewModelScope.launch {
            _ui.update { it.copy(isBusy = true, statusMessage = "در حال تست کلید «${entry.label}»...", errorMessage = null) }
            val result = repository.testSingleKey(entry)
            refreshKeySnapshot()
            result.onSuccess { msg ->
                _ui.update { it.copy(isBusy = false, statusMessage = "${entry.label}: $msg") }
            }.onFailure { err ->
                _ui.update { it.copy(isBusy = false, errorMessage = "${entry.label}: ${err.message}") }
            }
        }
    }

    private fun refreshKeySnapshot() {
        _ui.update {
            it.copy(
                apiKeys = keyPool.getAllKeys(),
                activeKeyId = keyPool.getActiveKeyId()
            )
        }
    }

    // --- Tab 1: Text & Speech Settings ---
    fun updateText(newText: String) {
        storage.saveDraftText(newText)
        _ui.update { it.copy(text = newText) }
    }

    fun appendAtEndOrSpace(snippet: String) {
        val current = _ui.value.text
        val next = if (snippet in listOf("َ", "ِ", "ُ")) {
            current + snippet
        } else if (current.isBlank() || current.endsWith(" ") || current.endsWith("\n")) {
            "$current$snippet "
        } else {
            "$current $snippet "
        }
        updateText(next)
    }

    fun toggleTextDirection() = _ui.update { it.copy(textIsLtr = !it.textIsLtr) }
    fun clearText() = updateText("")
    fun setEmotionIntensity(level: String) = _ui.update { it.copy(emotionIntensity = level) }
    fun toggleSplitLongText() = _ui.update { it.copy(splitLongText = !it.splitLongText) }
    fun toggleToneExpanded() = _ui.update { it.copy(toneExpanded = !it.toneExpanded) }
    fun setToneStyle(style: String) = _ui.update { it.copy(toneStyle = style) }
    fun setLanguage(code: String) = _ui.update { it.copy(selectedLanguage = code) }

    fun setGender(gender: VoiceGender) {
        val firstVoice = AppCatalogs.allVoices.firstOrNull { it.gender == gender }?.id ?: "Zephyr"
        _ui.update { it.copy(selectedGender = gender, selectedVoiceId = firstVoice) }
    }

    fun setVoiceId(id: String) = _ui.update { it.copy(selectedVoiceId = id) }
    fun setCustomVoiceId(id: String?) = _ui.update { it.copy(selectedCustomVoiceId = id) }
    fun setModelId(id: String) = _ui.update { it.copy(selectedModelId = id) }
    fun setSampleRate(hz: Int) = _ui.update { it.copy(sampleRateHz = hz) }
    fun toggleDualSpeaker() = _ui.update { it.copy(dualSpeakerExpanded = !it.dualSpeakerExpanded) }
    fun setSpeakerAVoice(id: String) = _ui.update { it.copy(speakerAVoice = id) }
    fun setSpeakerBVoice(id: String) = _ui.update { it.copy(speakerBVoice = id) }

    // --- Saved Profiles ---
    fun saveCurrentProfile(name: String) {
        val safeName = name.trim().ifEmpty { "پروفایل ${_ui.value.savedProfiles.size + 1}" }
        val s = _ui.value
        val profile = SavedProfile(
            id = UUID.randomUUID().toString(),
            name = safeName,
            languageCode = s.selectedLanguage,
            gender = s.selectedGender,
            voiceId = s.selectedVoiceId,
            customVoiceId = s.selectedCustomVoiceId,
            modelId = s.selectedModelId,
            sampleRateHz = s.sampleRateHz,
            toneStyle = s.toneStyle
        )
        val updated = listOf(profile) + s.savedProfiles
        storage.saveProfiles(updated)
        _ui.update { it.copy(savedProfiles = updated, statusMessage = "پروفایل «$safeName» ذخیره شد.") }
    }

    fun applyProfile(profile: SavedProfile) {
        _ui.update {
            it.copy(
                selectedLanguage = profile.languageCode,
                selectedGender = profile.gender,
                selectedVoiceId = profile.voiceId,
                selectedCustomVoiceId = profile.customVoiceId,
                selectedModelId = profile.modelId,
                sampleRateHz = profile.sampleRateHz,
                toneStyle = profile.toneStyle,
                toneExpanded = profile.toneStyle.isNotBlank(),
                statusMessage = "پروفایل «${profile.name}» اعمال شد."
            )
        }
    }

    fun deleteProfile(id: String) {
        val updated = _ui.value.savedProfiles.filterNot { it.id == id }
        storage.saveProfiles(updated)
        _ui.update { it.copy(savedProfiles = updated) }
    }

    // --- AI Actions ---
    fun injectEmotionsWithAi() {
        val raw = _ui.value.text.trim()
        if (raw.isEmpty()) {
            _ui.update { it.copy(errorMessage = "ابتدا متنی برای درج احساسات وارد کنید.") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(isBusy = true, statusMessage = "در حال درج احساسات با AI...", errorMessage = null) }
            val result = repository.injectEmotionsWithAi(raw, _ui.value.emotionIntensity) { msg ->
                _ui.update { it.copy(statusMessage = msg) }
            }
            refreshKeySnapshot()
            result.onSuccess { enhanced ->
                updateText(enhanced)
                _ui.update { it.copy(isBusy = false, statusMessage = "برچسب‌های احساسی با موفقیت به متن اضافه شدند.") }
            }.onFailure { err ->
                _ui.update { it.copy(isBusy = false, errorMessage = err.message) }
            }
        }
    }

    fun refreshModelsFromServer() {
        viewModelScope.launch {
            _ui.update { it.copy(isBusy = true, statusMessage = "در حال دریافت فهرست مدل‌های TTS از گوگل...", errorMessage = null) }
            val result = repository.fetchAvailableTtsModels { msg ->
                _ui.update { it.copy(statusMessage = msg) }
            }
            refreshKeySnapshot()
            result.onSuccess { models ->
                val merged = (models + AppCatalogs.defaultModels).distinctBy { it.id }
                _ui.update {
                    it.copy(
                        isBusy = false,
                        availableModels = merged,
                        statusMessage = "${merged.size} مدل TTS در دسترس است."
                    )
                }
            }.onFailure { err ->
                _ui.update { it.copy(isBusy = false, errorMessage = err.message) }
            }
        }
    }

    fun generateSpeech() {
        val s = _ui.value
        if (s.text.trim().isEmpty()) {
            _ui.update { it.copy(errorMessage = "لطفاً ابتدا متن مورد نظر را وارد کنید.") }
            return
        }
        if (s.apiKeys.none { it.enabled }) {
            _ui.update { it.copy(errorMessage = "حداقل یک کلید API فعال در مخزن کلیدها ثبت کنید.", showApiKeysSheet = true) }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(isBusy = true, statusMessage = "شروع تولید گفتار...", errorMessage = null) }
            val customVoice = s.customVoices.firstOrNull { it.id == s.selectedCustomVoiceId }
            val voiceToUse = customVoice?.baseVoiceId ?: s.selectedVoiceId

            val req = SpeechGenerationRequest(
                text = s.text,
                modelId = s.selectedModelId,
                voiceName = voiceToUse,
                languageCode = s.selectedLanguage,
                toneStyle = if (s.toneExpanded) s.toneStyle else "",
                customVoiceDescription = customVoice?.description,
                dualSpeakerEnabled = s.dualSpeakerExpanded,
                speakerAVoice = s.speakerAVoice,
                speakerBVoice = s.speakerBVoice,
                splitLongText = s.splitLongText,
                targetSampleRateHz = s.sampleRateHz
            )

            val res = repository.generateSpeechWav(req) { status ->
                _ui.update { it.copy(statusMessage = status) }
            }
            refreshKeySnapshot()

            res.onSuccess { wavBytes ->
                val currentHistory = storage.loadDraftHistory()
                val trimmed = s.text.trim()
                if (trimmed.isNotEmpty() && currentHistory.firstOrNull() != trimmed) {
                    storage.saveDraftHistory(listOf(trimmed) + currentHistory)
                }
                val file = AudioEncoder.writeToCacheFile(getApplication(), wavBytes)
                player.loadAndPlay(file)
                _ui.update {
                    it.copy(
                        isBusy = false,
                        lastGeneratedFile = file,
                        statusMessage = "گفتار با موفقیت تولید و آماده پخش شد."
                    )
                }
            }.onFailure { err ->
                _ui.update { it.copy(isBusy = false, errorMessage = err.message) }
            }
        }
    }

    fun saveLastAudioToDownloads() {
        val file = _ui.value.lastGeneratedFile ?: return
        val res = AudioEncoder.saveToPublicDownloads(getApplication(), file)
        res.onSuccess { path ->
            _ui.update { it.copy(statusMessage = "فایل صوتی ذخیره شد: $path", errorMessage = null) }
        }.onFailure { err ->
            _ui.update { it.copy(errorMessage = err.message) }
        }
    }

    // --- Tab 2: Voice Design ---
    fun setDesignName(v: String) = _ui.update { it.copy(designName = v) }
    fun setDesignDescription(v: String) = _ui.update { it.copy(designDescription = v) }
    fun setDesignGender(g: VoiceGender) = _ui.update { it.copy(designGender = g) }
    fun setDesignLanguage(l: String) = _ui.update { it.copy(designLanguage = l) }
    fun setDesignBaseVoice(v: String) = _ui.update { it.copy(designBaseVoice = v) }
    fun toggleDesignSaveOnGoogle() = _ui.update { it.copy(designSaveOnGoogle = !it.designSaveOnGoogle) }

    fun applyVoicePreset(preset: VoicePreset) {
        _ui.update {
            it.copy(
                designName = preset.titleFa,
                designDescription = preset.descriptionFa,
                designGender = preset.gender,
                designBaseVoice = preset.suggestedBaseVoice
            )
        }
    }

    fun createCustomVoice() {
        val s = _ui.value
        val name = s.designName.trim()
        val desc = s.designDescription.trim()
        if (name.isEmpty() || desc.isEmpty()) {
            _ui.update { it.copy(errorMessage = "نام صدا و توصیف صدا هر دو الزامی هستند.") }
            return
        }
        val voice = CustomVoice(
            id = UUID.randomUUID().toString(),
            name = name,
            description = desc,
            gender = s.designGender,
            languageCode = s.designLanguage,
            baseVoiceId = s.designBaseVoice,
            saveOnGoogle = s.designSaveOnGoogle
        )
        val updated = listOf(voice) + s.customVoices
        storage.saveCustomVoices(updated)
        _ui.update {
            it.copy(
                customVoices = updated,
                selectedCustomVoiceId = voice.id,
                designName = "",
                designDescription = "",
                statusMessage = "صدای سفارشی «${voice.name}» ساخته شد و در تب تولید گفتار قابل انتخاب است.",
                errorMessage = null
            )
        }
    }

    fun deleteCustomVoice(id: String) {
        val updated = _ui.value.customVoices.filterNot { it.id == id }
        storage.saveCustomVoices(updated)
        _ui.update {
            it.copy(
                customVoices = updated,
                selectedCustomVoiceId = if (it.selectedCustomVoiceId == id) null else it.selectedCustomVoiceId
            )
        }
    }

    // --- Settings & Google Drive Sync (v0.1.5) ---
    fun setSettingsSheetVisible(visible: Boolean) {
        _ui.update {
            it.copy(
                showSettingsSheet = visible,
                driveErrorMessage = null,
                driveStatusMessage = null
            )
        }
    }

    fun cyclePlaybackSpeedAndSave() {
        player.cycleSpeed()
        val newSpeed = player.state.value.speed
        updateA11y(_ui.value.a11y.copy(playbackSpeed = newSpeed))
    }

    fun onGoogleSignInSuccess(email: String?, account: Account?) {
        activeGoogleAccount = account
        val nextPrefs = _ui.value.driveSyncPrefs.copy(connectedEmail = email)
        storage.saveDriveSyncPrefs(nextPrefs)
        _ui.update {
            it.copy(
                connectedGoogleEmail = email,
                driveSyncPrefs = nextPrefs,
                driveStatusMessage = "حساب گوگل (${email ?: "متصل"}) با دسترسی محدود drive.file متصل شد. بخش‌های دلخواه برای پشتیبان‌گیری را انتخاب کنید.",
                driveErrorMessage = null
            )
        }
    }

    fun onGoogleSignInFailure(message: String) {
        _ui.update { it.copy(driveErrorMessage = message, driveStatusMessage = null) }
    }

    fun onGoogleDisconnected() {
        activeGoogleAccount = null
        val nextPrefs = _ui.value.driveSyncPrefs.copy(connectedEmail = null)
        storage.saveDriveSyncPrefs(nextPrefs)
        _ui.update {
            it.copy(
                connectedGoogleEmail = null,
                driveSyncPrefs = nextPrefs,
                pendingRestoreDoc = null,
                driveStatusMessage = "اتصال حساب گوگل قطع شد.",
                driveErrorMessage = null
            )
        }
    }

    fun updateDriveSyncPrefs(transform: (DriveSyncPreferences) -> DriveSyncPreferences) {
        val next = transform(_ui.value.driveSyncPrefs)
        storage.saveDriveSyncPrefs(next)
        _ui.update { it.copy(driveSyncPrefs = next) }
    }

    fun performDriveBackup(apiKeysPassphrase: String) {
        val account = activeGoogleAccount ?: GoogleSignIn.getLastSignedInAccount(getApplication())?.account
        if (account == null) {
            _ui.update { it.copy(driveErrorMessage = "ابتدا حساب گوگل خود را متصل کنید.") }
            return
        }
        val prefs = _ui.value.driveSyncPrefs
        if (!prefs.hasAnySelected()) {
            _ui.update { it.copy(driveErrorMessage = "حداقل یک بخش را برای پشتیبان‌گیری انتخاب کنید.") }
            return
        }
        if (prefs.includeApiKeys && apiKeysPassphrase.length < 4) {
            _ui.update { it.copy(driveErrorMessage = "برای رمزنگاری کلیدهای API (AES-256-GCM)، عبارت عبور حداقل ۴ کاراکتری وارد کنید.") }
            return
        }

        viewModelScope.launch {
            _ui.update { it.copy(isDriveBusy = true, driveErrorMessage = null, driveStatusMessage = "در حال آماده‌سازی و ارسال پشتیبان به پوشه «آوادان»...") }
            val sections = mutableListOf<String>()
            val encryptedKeys = if (prefs.includeApiKeys) {
                sections.add("کلیدهای API (رمزنگاری‌شده)")
                val rawKeysJson = backupJson.encodeToString(keyPool.getAllKeys())
                BackupCrypto.encrypt(rawKeysJson, apiKeysPassphrase)
            } else null

            val profiles = if (prefs.includeProfiles) {
                sections.add("پروفایل‌های آماده کاربر")
                _ui.value.savedProfiles
            } else null

            val settings = if (prefs.includeSettings) {
                sections.add("تنظیمات برنامه و دسترس‌پذیری")
                _ui.value.a11y.copy(playbackSpeed = player.state.value.speed)
            } else null

            val draftText = if (prefs.includeDrafts) {
                sections.add("پیش‌نویس و تاریخچه متون")
                _ui.value.text
            } else null
            val draftHistory = if (prefs.includeDrafts) storage.loadDraftHistory() else null

            val customVoices = if (prefs.includeCustomVoices) {
                sections.add("صداهای سفارشی ذخیره‌شده")
                _ui.value.customVoices
            } else null

            val nowIso = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
            val doc = AvadanBackupDocument(
                schemaVersion = 1,
                appVersion = "0.1.5",
                createdAtIso = nowIso,
                includedSections = sections,
                encryptedApiKeys = encryptedKeys,
                profiles = profiles,
                a11ySettings = settings,
                draftText = draftText,
                draftHistory = draftHistory,
                customVoices = customVoices
            )

            val res = driveRepo.uploadBackup(account, doc)
            res.onSuccess { msg ->
                val updatedPrefs = prefs.copy(lastBackupIso = nowIso)
                storage.saveDriveSyncPrefs(updatedPrefs)
                _ui.update {
                    it.copy(
                        isDriveBusy = false,
                        driveSyncPrefs = updatedPrefs,
                        driveStatusMessage = msg,
                        driveErrorMessage = null
                    )
                }
            }.onFailure { err ->
                _ui.update { it.copy(isDriveBusy = false, driveErrorMessage = err.message, driveStatusMessage = null) }
            }
        }
    }

    fun fetchDriveBackupPreview() {
        val account = activeGoogleAccount ?: GoogleSignIn.getLastSignedInAccount(getApplication())?.account
        if (account == null) {
            _ui.update { it.copy(driveErrorMessage = "ابتدا حساب گوگل خود را متصل کنید.") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(isDriveBusy = true, driveErrorMessage = null, driveStatusMessage = "در حال دریافت اطلاعات آخرین پشتیبان از گوگل درایو...") }
            val res = driveRepo.downloadLatestBackup(account)
            res.onSuccess { doc ->
                _ui.update {
                    it.copy(
                        isDriveBusy = false,
                        pendingRestoreDoc = doc,
                        driveStatusMessage = null,
                        driveErrorMessage = null
                    )
                }
            }.onFailure { err ->
                _ui.update { it.copy(isDriveBusy = false, driveErrorMessage = err.message, driveStatusMessage = null) }
            }
        }
    }

    fun dismissRestorePreview() {
        _ui.update { it.copy(pendingRestoreDoc = null) }
    }

    fun confirmDriveRestore(passphrase: String) {
        val doc = _ui.value.pendingRestoreDoc ?: return
        // Validate encrypted API keys FIRST so wrong passphrase never partially mutates anything!
        var decryptedKeys: List<ApiKeyEntry>? = null
        if (doc.encryptedApiKeys != null) {
            val decResult = BackupCrypto.decrypt(doc.encryptedApiKeys, passphrase)
            if (decResult.isFailure) {
                _ui.update { it.copy(driveErrorMessage = decResult.exceptionOrNull()?.message) }
                return
            }
            val parsed = runCatching { backupJson.decodeFromString<List<ApiKeyEntry>>(decResult.getOrThrow()) }
            if (parsed.isFailure) {
                _ui.update { it.copy(driveErrorMessage = "ساختار کلیدهای رمزگشایی‌شده نامعتبر است. هیچ تغییری اعمال نشد.") }
                return
            }
            decryptedKeys = parsed.getOrThrow()
        }

        // Atomic safe restore of present sections
        decryptedKeys?.let {
            keyPool.replaceAllKeys(it)
            refreshKeySnapshot()
        }
        doc.profiles?.let {
            storage.saveProfiles(it)
            _ui.update { s -> s.copy(savedProfiles = it) }
        }
        doc.a11ySettings?.let {
            updateA11y(it)
            player.setSpeed(it.playbackSpeed)
        }
        doc.draftText?.let {
            updateText(it)
        }
        doc.draftHistory?.let {
            storage.saveDraftHistory(it)
        }
        doc.customVoices?.let {
            storage.saveCustomVoices(it)
            _ui.update { s -> s.copy(customVoices = it) }
        }

        _ui.update {
            it.copy(
                pendingRestoreDoc = null,
                driveStatusMessage = "بازیابی با موفقیت انجام شد (${doc.includedSections.joinToString("، ")}).",
                driveErrorMessage = null
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        player.release()
    }
}
