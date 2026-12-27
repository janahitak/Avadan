package com.ostadweb.avadan.ui

import android.accounts.Account
import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.ostadweb.avadan.BuildConfig
import com.ostadweb.avadan.data.*
import com.ostadweb.avadan.player.AvadanAudioPlayer
import com.ostadweb.avadan.player.PlayerState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class AvadanUiState(
    val a11y: A11ySettings = A11ySettings(),
    val selectedTab: Int = 0, // 0 = Speech (+ Voice Design), 1 = Chat, 2 = Audio Library
    val showApiKeysSheet: Boolean = false,
    val showQuickA11ySheet: Boolean = false,
    val showDraftHistorySheet: Boolean = false,
    val isEncryptionFallbackActive: Boolean = false,
    val apiKeys: List<ApiKeyEntry> = emptyList(),
    val activeKeyId: String? = null,
    // Tab 1: Speech Generation
    val text: String = "",
    val draftHistory: List<String> = emptyList(),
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
    val exportFormat: AudioExportFormat = AudioExportFormat.M4A,
    val dualSpeakerExpanded: Boolean = false,
    val speakerAVoice: String = "Zephyr",
    val speakerBVoice: String = "Puck",
    val savedProfiles: List<SavedProfile> = emptyList(),
    // Sub-tab: Voice Design
    val customVoices: List<CustomVoice> = emptyList(),
    val designName: String = "",
    val designDescription: String = "",
    val designGender: VoiceGender = VoiceGender.NEUTRAL,
    val designLanguage: String = "fa-IR",
    val designBaseVoice: String = "Zephyr",
    val designAutoSelectAfterCreate: Boolean = true,
    // Tab 2: Gemini Chat
    val chatMessages: List<ChatMessage> = emptyList(),
    val chatInput: String = "",
    val selectedChatModelId: String = AppCatalogs.defaultChatModels.first().id,
    val isChatStreaming: Boolean = false,
    val readingChatMessageId: String? = null,
    val isRecordingVoice: Boolean = false,
    val recordingElapsedSec: Int = 0,
    val isTranscribingVoice: Boolean = false,
    // Tab 3: Audio Library
    val audioLibrary: List<AudioLibraryItem> = emptyList(),
    // Async & feedback
    val isBusy: Boolean = false,
    val isDirectReading: Boolean = false,
    val isPreviewingVoice: Boolean = false,
    val statusMessage: String = "",
    val errorMessage: String? = null,
    val lastGeneratedFile: File? = null,
    // Settings & Google Drive Sync
    val showSettingsSheet: Boolean = false,
    val driveSyncPrefs: DriveSyncPreferences = DriveSyncPreferences(),
    val connectedGoogleEmail: String? = null,
    val isDriveBusy: Boolean = false,
    val driveStatusMessage: String? = null,
    val driveErrorMessage: String? = null,
    val pendingRestoreDoc: AvadanBackupDocument? = null,
    val pendingDriveRecoveryIntent: Intent? = null
)

class AvadanViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = SecureStorage(application)
    private val keyPool = ApiKeyPoolManager(storage)
    private val repository = GeminiTtsRepository(keyPool)
    private val chatRepository = GeminiChatRepository(keyPool)
    private val voiceRecorder = VoiceRecorderManager(application)
    private val driveRepo = GoogleDriveSyncRepository(application)
    private val backupJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private var activeGoogleAccount: Account? = null
    private var directReadJob: Job? = null
    private var chatStreamJob: Job? = null
    private var recordingTimerJob: Job? = null
    val player = AvadanAudioPlayer(viewModelScope)

    val playerState: StateFlow<PlayerState> = player.state

    private val _ui = MutableStateFlow(
        AvadanUiState(
            a11y = storage.loadA11ySettings(),
            isEncryptionFallbackActive = storage.isEncryptionFallbackActive,
            apiKeys = keyPool.getAllKeys(),
            activeKeyId = keyPool.getActiveKeyId(),
            text = storage.loadDraftText(),
            draftHistory = storage.loadDraftHistory(),
            exportFormat = storage.loadExportFormat(),
            customVoices = storage.loadCustomVoices(),
            savedProfiles = storage.loadProfiles(),
            chatMessages = storage.loadChatMessages(),
            selectedChatModelId = storage.loadChatModelId(),
            audioLibrary = loadValidAudioLibrary(application),
            driveSyncPrefs = storage.loadDriveSyncPrefs(),
            connectedGoogleEmail = GoogleSignIn.getLastSignedInAccount(application)?.email
        )
    )
    val ui: StateFlow<AvadanUiState> = _ui.asStateFlow()

    init {
        val lastAccount = GoogleSignIn.getLastSignedInAccount(application)
        activeGoogleAccount = lastAccount?.account
        player.setSpeed(_ui.value.a11y.playbackSpeed)
        if (_ui.value.apiKeys.any { it.enabled }) {
            refreshModelsFromServer(silent = true)
        }
    }

    private fun loadValidAudioLibrary(app: Application): List<AudioLibraryItem> {
        val dir = AudioEncoder.getLibraryDir(app)
        val stored = storage.loadAudioLibrary()
        val existing = stored.filter { File(dir, it.fileName).exists() }
        if (existing.size != stored.size) {
            storage.saveAudioLibrary(existing)
        }
        return existing
    }

    fun resolveLibraryFile(item: AudioLibraryItem): File =
        File(AudioEncoder.getLibraryDir(getApplication()), item.fileName)

    // --- Accessibility Controls ---
    fun setThemeMode(mode: AppThemeMode) {
        updateA11y(_ui.value.a11y.copy(themeMode = mode))
    }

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

    // --- Navigation, Banners & Sheets ---
    fun selectTab(index: Int) = _ui.update { it.copy(selectedTab = index) }
    fun clearBanners() = _ui.update { it.copy(statusMessage = "", errorMessage = null) }
    fun setQuickA11ySheetVisible(visible: Boolean) = _ui.update { it.copy(showQuickA11ySheet = visible) }
    fun setDraftHistorySheetVisible(visible: Boolean) = _ui.update { it.copy(showDraftHistorySheet = visible) }

    fun setApiKeysSheetVisible(visible: Boolean) {
        refreshKeySnapshot()
        _ui.update { it.copy(showApiKeysSheet = visible) }
    }

    fun onSharedTextReceived(sharedText: String) {
        val cleaned = sharedText.trim()
        if (cleaned.isEmpty()) return
        updateText(cleaned)
        _ui.update {
            it.copy(
                selectedTab = 0,
                statusMessage = "متن اشتراک‌گذاری‌شده وارد شد. می‌توانید فوراً «خوانش فوری» یا «تولید فایل» را بزنید.",
                errorMessage = null
            )
        }
    }

    // --- Multi-API-Key Pool (1..30) ---
    fun addSingleKey(label: String, key: String) {
        val res = keyPool.addKey(label, key)
        refreshKeySnapshot()
        res.onSuccess {
            _ui.update { s -> s.copy(statusMessage = "کلید «${it.label}» ذخیره شد. فهرست مدل‌ها در حال همگام‌سازی است...", errorMessage = null) }
            refreshModelsFromServer(silent = true)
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
        if (added > 0) {
            refreshModelsFromServer(silent = true)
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
        } else {
            if (current.isBlank() || current.endsWith(" ") || current.endsWith("\n")) "$current$snippet " else "$current $snippet "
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

    fun setExportFormat(format: AudioExportFormat) {
        storage.saveExportFormat(format)
        _ui.update { it.copy(exportFormat = format) }
    }

    fun toggleDualSpeaker() = _ui.update { it.copy(dualSpeakerExpanded = !it.dualSpeakerExpanded) }
    fun setSpeakerAVoice(id: String) = _ui.update { it.copy(speakerAVoice = id) }
    fun setSpeakerBVoice(id: String) = _ui.update { it.copy(speakerBVoice = id) }

    // --- Tab 2: Gemini Chat & Voice Input ---
    fun selectChatModel(modelId: String) {
        storage.saveChatModelId(modelId)
        _ui.update { it.copy(selectedChatModelId = modelId) }
    }

    fun updateChatInput(newInput: String) {
        _ui.update { it.copy(chatInput = newInput) }
    }

    fun clearChatConversation() {
        stopChatStreaming()
        storage.saveChatMessages(emptyList())
        _ui.update {
            it.copy(
                chatMessages = emptyList(),
                statusMessage = "گفت‌وگوی جدید آغاز شد.",
                errorMessage = null
            )
        }
    }

    fun sendChatMessage() {
        val prompt = _ui.value.chatInput.trim()
        if (prompt.isEmpty() || _ui.value.isChatStreaming) return
        if (_ui.value.apiKeys.none { it.enabled }) {
            _ui.update {
                it.copy(
                    errorMessage = "برای گفت‌وگو با جمینای، ابتدا حداقل یک کلید API فعال ثبت کنید.",
                    showApiKeysSheet = true
                )
            }
            return
        }

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = ChatRole.USER,
            text = prompt
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val assistantPlaceholder = ChatMessage(
            id = assistantMsgId,
            role = ChatRole.MODEL,
            text = "",
            isStreaming = true
        )

        val historyBeforeStream = _ui.value.chatMessages + userMsg
        _ui.update {
            it.copy(
                chatInput = "",
                chatMessages = historyBeforeStream + assistantPlaceholder,
                isChatStreaming = true,
                errorMessage = null
            )
        }

        val modelId = _ui.value.selectedChatModelId
        chatStreamJob = viewModelScope.launch {
            try {
                val res = chatRepository.streamChatResponse(
                    history = historyBeforeStream,
                    modelId = modelId,
                    onStatus = { status -> _ui.update { it.copy(statusMessage = status) } },
                    onDelta = { delta ->
                        _ui.update { state ->
                            val updated = state.chatMessages.map { msg ->
                                if (msg.id == assistantMsgId) msg.copy(text = msg.text + delta) else msg
                            }
                            state.copy(chatMessages = updated)
                        }
                    }
                )
                refreshKeySnapshot()
                res.onSuccess { finalText ->
                    _ui.update { state ->
                        val updated = state.chatMessages.map { msg ->
                            if (msg.id == assistantMsgId) msg.copy(text = finalText, isStreaming = false) else msg
                        }
                        storage.saveChatMessages(updated)
                        state.copy(chatMessages = updated, isChatStreaming = false)
                    }
                }.onFailure { err ->
                    if (err !is CancellationException) {
                        val errMsg = err.message ?: "خطا در دریافت پاسخ از جمینای"
                        _ui.update { state ->
                            val updated = state.chatMessages.map { msg ->
                                if (msg.id == assistantMsgId) {
                                    msg.copy(
                                        text = if (msg.text.isBlank()) errMsg else msg.text,
                                        isStreaming = false,
                                        isError = msg.text.isBlank()
                                    )
                                } else msg
                            }
                            storage.saveChatMessages(updated)
                            state.copy(chatMessages = updated, isChatStreaming = false, errorMessage = errMsg)
                        }
                    }
                }
            } catch (_: CancellationException) {
                _ui.update { state ->
                    val updated = state.chatMessages.mapNotNull { msg ->
                        if (msg.id == assistantMsgId) {
                            if (msg.text.isBlank()) null else msg.copy(isStreaming = false)
                        } else msg
                    }
                    storage.saveChatMessages(updated)
                    state.copy(chatMessages = updated, isChatStreaming = false, statusMessage = "تولید پاسخ متوقف شد.")
                }
            }
        }
    }

    fun stopChatStreaming() {
        chatStreamJob?.cancel()
        chatStreamJob = null
    }

    fun readChatMessageAloud(message: ChatMessage) {
        val raw = message.text.trim()
        if (raw.isEmpty()) return
        val s = _ui.value
        if (s.apiKeys.none { it.enabled }) {
            _ui.update { it.copy(errorMessage = "برای خوانش فوری، حداقل یک کلید API فعال ثبت کنید.", showApiKeysSheet = true) }
            return
        }
        stopDirectReadAloud()
        directReadJob = viewModelScope.launch {
            _ui.update {
                it.copy(
                    isDirectReading = true,
                    readingChatMessageId = message.id,
                    statusMessage = "در حال خوانش فوری پاسخ جمینای...",
                    errorMessage = null
                )
            }
            val req = buildSpeechRequest(s, overrideText = raw)
            try {
                val res = repository.streamSpeechPcmChunks(
                    req = req,
                    onStatus = { status -> _ui.update { it.copy(statusMessage = status) } },
                    onChunkReady = { pcm, rate, idx, total ->
                        val label = if (total > 1) {
                            "خوانش فوری پاسخ چت (بخش $idx از $total)"
                        } else {
                            "خوانش فوری پاسخ چت"
                        }
                        player.playPcmChunkDirect(pcm, rate, label)
                    }
                )
                refreshKeySnapshot()
                res.onSuccess {
                    _ui.update {
                        it.copy(
                            isDirectReading = false,
                            readingChatMessageId = null,
                            statusMessage = "خوانش پاسخ پایان یافت."
                        )
                    }
                }.onFailure { err ->
                    if (err !is CancellationException) {
                        _ui.update {
                            it.copy(
                                isDirectReading = false,
                                readingChatMessageId = null,
                                errorMessage = err.message
                            )
                        }
                    }
                }
            } catch (_: CancellationException) {
                _ui.update {
                    it.copy(
                        isDirectReading = false,
                        readingChatMessageId = null,
                        statusMessage = "خوانش متوقف شد."
                    )
                }
            } finally {
                player.finishDirectPlayback()
            }
        }
    }

    fun startVoiceRecordingForChat() {
        if (_ui.value.isRecordingVoice || _ui.value.isTranscribingVoice) return
        val started = voiceRecorder.startRecording()
        started.onSuccess {
            _ui.update {
                it.copy(
                    isRecordingVoice = true,
                    recordingElapsedSec = 0,
                    errorMessage = null,
                    statusMessage = "ضبط صدا آغاز شد. پس از پایان روی «تبدیل به متن» بزنید."
                )
            }
            recordingTimerJob?.cancel()
            recordingTimerJob = viewModelScope.launch {
                var sec = 0
                while (isActive && _ui.value.isRecordingVoice) {
                    delay(1000L)
                    sec++
                    _ui.update { it.copy(recordingElapsedSec = sec) }
                    if (sec >= 60) {
                        stopVoiceRecordingAndTranscribe()
                        break
                    }
                }
            }
        }.onFailure { err ->
            _ui.update {
                it.copy(
                    isRecordingVoice = false,
                    errorMessage = "شروع ضبط صدا ناموفق بود (${err.localizedMessage ?: "خطای میکروفون"}). می‌توانید از دکمه «تشخیص گفتار سیستم» استفاده کنید."
                )
            }
        }
    }

    fun stopVoiceRecordingAndTranscribe() {
        recordingTimerJob?.cancel()
        recordingTimerJob = null
        if (!_ui.value.isRecordingVoice) return

        val audioResult = voiceRecorder.stopAndReadBytes()
        _ui.update { it.copy(isRecordingVoice = false, recordingElapsedSec = 0) }

        audioResult.onFailure { err ->
            _ui.update { it.copy(errorMessage = err.message ?: "خطا در پایان ضبط صدا.") }
            return
        }

        val bytes = audioResult.getOrThrow()
        viewModelScope.launch {
            _ui.update {
                it.copy(
                    isTranscribingVoice = true,
                    statusMessage = "در حال تبدیل گفتار به متن با Gemini...",
                    errorMessage = null
                )
            }
            val transcribeResult = chatRepository.transcribeAudioWithGemini(
                audioBytes = bytes,
                mimeType = "audio/mp4",
                modelId = "gemini-2.5-flash"
            ) { msg ->
                _ui.update { it.copy(statusMessage = msg) }
            }
            refreshKeySnapshot()
            transcribeResult.onSuccess { text ->
                appendVoiceTextToChatInput(text)
                _ui.update {
                    it.copy(
                        isTranscribingVoice = false,
                        statusMessage = "گفتار شما با موفقیت به متن تبدیل شد."
                    )
                }
            }.onFailure { err ->
                _ui.update {
                    it.copy(
                        isTranscribingVoice = false,
                        errorMessage = "${err.message ?: "تبدیل صوت به متن ناموفق بود."} (می‌توانید از «تشخیص گفتار سیستم» نیز استفاده کنید)"
                    )
                }
            }
        }
    }

    fun cancelVoiceRecording() {
        recordingTimerJob?.cancel()
        recordingTimerJob = null
        voiceRecorder.cancel()
        _ui.update {
            it.copy(
                isRecordingVoice = false,
                recordingElapsedSec = 0,
                statusMessage = "ضبط صدا لغو شد."
            )
        }
    }

    fun onAudioPermissionDenied() {
        _ui.update {
            it.copy(
                errorMessage = "مجوز میکروفون (RECORD_AUDIO) داده نشد. برای ضبط درون‌برنامه‌ای مجوز را تأیید کنید یا از «تشخیص گفتار سیستم» استفاده نمایید."
            )
        }
    }

    fun onSystemSpeechResult(recognizedText: String) {
        val cleaned = recognizedText.trim()
        if (cleaned.isEmpty()) return
        appendVoiceTextToChatInput(cleaned)
        _ui.update {
            it.copy(
                statusMessage = "متن از تشخیص گفتار سیستم وارد کادر چت شد.",
                errorMessage = null
            )
        }
    }

    fun onSystemSpeechUnavailable() {
        _ui.update {
            it.copy(
                errorMessage = "سرویس تشخیص گفتار سیستم (Google Speech) روی این گوشی در دسترس نیست. لطفاً با کلید API از دکمه میکروفون Gemini استفاده کنید."
            )
        }
    }

    private fun appendVoiceTextToChatInput(snippet: String) {
        val current = _ui.value.chatInput.trim()
        val combined = if (current.isEmpty()) snippet.trim() else "$current ${snippet.trim()}"
        _ui.update { it.copy(chatInput = combined) }
    }

    // --- Draft History ---
    private fun recordDraftHistory(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return
        val current = _ui.value.draftHistory
        if (current.firstOrNull() == trimmed) return
        val updated = (listOf(trimmed) + current.filterNot { it == trimmed }).take(25)
        storage.saveDraftHistory(updated)
        _ui.update { it.copy(draftHistory = updated) }
    }

    fun restoreDraft(draft: String) {
        updateText(draft)
        _ui.update {
            it.copy(
                showDraftHistorySheet = false,
                statusMessage = "متن از تاریخچه بازیابی شد.",
                errorMessage = null
            )
        }
    }

    fun deleteDraftHistoryItem(index: Int) {
        val current = _ui.value.draftHistory.toMutableList()
        if (index !in current.indices) return
        current.removeAt(index)
        storage.saveDraftHistory(current)
        _ui.update { it.copy(draftHistory = current) }
    }

    fun clearDraftHistory() {
        storage.saveDraftHistory(emptyList())
        _ui.update { it.copy(draftHistory = emptyList()) }
    }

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

    fun refreshModelsFromServer(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _ui.update { it.copy(isBusy = true, statusMessage = "در حال دریافت فهرست مدل‌های TTS از گوگل...", errorMessage = null) }
            }
            val result = repository.fetchAvailableTtsModels { msg ->
                if (!silent) {
                    _ui.update { it.copy(statusMessage = msg) }
                }
            }
            refreshKeySnapshot()
            result.onSuccess { models ->
                val merged = (models + AppCatalogs.defaultModels).distinctBy { it.id }
                _ui.update {
                    it.copy(
                        isBusy = if (silent) it.isBusy else false,
                        availableModels = merged,
                        statusMessage = if (silent) it.statusMessage else "${merged.size} مدل TTS در دسترس است."
                    )
                }
            }.onFailure { err ->
                if (!silent) {
                    _ui.update { it.copy(isBusy = false, errorMessage = err.message) }
                }
            }
        }
    }

    fun previewSelectedVoice() {
        val s = _ui.value
        if (s.apiKeys.none { it.enabled }) {
            _ui.update { it.copy(errorMessage = "برای پیش‌شنید صدا، ابتدا یک کلید API فعال ثبت کنید.", showApiKeysSheet = true) }
            return
        }
        stopDirectReadAloud()
        directReadJob = viewModelScope.launch {
            _ui.update { it.copy(isPreviewingVoice = true, statusMessage = "در حال دریافت نمونه صدا...", errorMessage = null) }
            val customVoice = s.customVoices.firstOrNull { it.id == s.selectedCustomVoiceId }
            val voiceToUse = customVoice?.baseVoiceId ?: s.selectedVoiceId
            val res = repository.generateVoicePreviewPcm(
                modelId = s.selectedModelId,
                voiceName = voiceToUse,
                customVoiceDescription = customVoice?.description
            ) { msg ->
                _ui.update { it.copy(statusMessage = msg) }
            }
            refreshKeySnapshot()
            res.onSuccess { (pcm, rate) ->
                try {
                    player.playPcmChunkDirect(pcm, rate, "پیش‌شنید صدای ${customVoice?.name ?: voiceToUse}")
                    _ui.update { it.copy(isPreviewingVoice = false, statusMessage = "پیش‌شنید صدا تمام شد.") }
                } finally {
                    player.finishDirectPlayback()
                }
            }.onFailure { err ->
                if (err !is CancellationException) {
                    _ui.update { it.copy(isPreviewingVoice = false, errorMessage = err.message) }
                }
            }
        }
    }

    /**
     * Instant Read-Aloud directly from RAM without saving any file to disk.
     */
    fun readAloudDirect() {
        val s = _ui.value
        if (s.text.trim().isEmpty()) {
            _ui.update { it.copy(errorMessage = "لطفاً ابتدا متنی برای خوانش فوری وارد کنید.") }
            return
        }
        if (s.apiKeys.none { it.enabled }) {
            _ui.update { it.copy(errorMessage = "حداقل یک کلید API فعال در مخزن کلیدها ثبت کنید.", showApiKeysSheet = true) }
            return
        }
        stopDirectReadAloud()
        directReadJob = viewModelScope.launch {
            _ui.update {
                it.copy(
                    isDirectReading = true,
                    readingChatMessageId = null,
                    statusMessage = "شروع خوانش فوری (بدون ساخت فایل)...",
                    errorMessage = null
                )
            }
            recordDraftHistory(s.text)
            val req = buildSpeechRequest(s)
            try {
                val res = repository.streamSpeechPcmChunks(
                    req = req,
                    onStatus = { status -> _ui.update { it.copy(statusMessage = status) } },
                    onChunkReady = { pcm, rate, idx, total ->
                        val label = if (total > 1) {
                            "خوانش فوری بدون ذخیره فایل (بخش $idx از $total)"
                        } else {
                            "خوانش فوری بدون ذخیره فایل"
                        }
                        player.playPcmChunkDirect(pcm, rate, label)
                    }
                )
                refreshKeySnapshot()
                res.onSuccess {
                    _ui.update {
                        it.copy(
                            isDirectReading = false,
                            statusMessage = "خوانش فوری پایان یافت (هیچ فایلی روی حافظه ذخیره نشد)."
                        )
                    }
                }.onFailure { err ->
                    if (err !is CancellationException) {
                        _ui.update { it.copy(isDirectReading = false, errorMessage = err.message) }
                    }
                }
            } catch (_: CancellationException) {
                _ui.update { it.copy(isDirectReading = false, statusMessage = "خوانش فوری متوقف شد.") }
            } finally {
                player.finishDirectPlayback()
            }
        }
    }

    fun stopDirectReadAloud() {
        directReadJob?.cancel()
        directReadJob = null
        player.stopDirectPlayback()
        _ui.update { it.copy(isDirectReading = false, isPreviewingVoice = false, readingChatMessageId = null) }
    }

    fun generateSpeechAndSave() {
        val s = _ui.value
        if (s.text.trim().isEmpty()) {
            _ui.update { it.copy(errorMessage = "لطفاً ابتدا متن مورد نظر را وارد کنید.") }
            return
        }
        if (s.apiKeys.none { it.enabled }) {
            _ui.update { it.copy(errorMessage = "حداقل یک کلید API فعال در مخزن کلیدها ثبت کنید.", showApiKeysSheet = true) }
            return
        }
        stopDirectReadAloud()
        viewModelScope.launch {
            _ui.update { it.copy(isBusy = true, statusMessage = "شروع تولید گفتار...", errorMessage = null) }
            val req = buildSpeechRequest(s)
            val res = repository.generateSpeechPcmChunks(req) { status ->
                _ui.update { it.copy(statusMessage = status) }
            }
            refreshKeySnapshot()

            res.onSuccess { pcmChunks ->
                recordDraftHistory(s.text)
                _ui.update { it.copy(statusMessage = "در حال کدگذاری و ذخیره در کتابخانه...") }
                val (file, actualFormat) = withContext(Dispatchers.IO) {
                    AudioEncoder.saveAudioToLibrary(
                        context = getApplication(),
                        pcmChunks = pcmChunks,
                        targetSampleRate = s.sampleRateHz,
                        requestedFormat = s.exportFormat
                    )
                }

                val customVoice = s.customVoices.firstOrNull { it.id == s.selectedCustomVoiceId }
                val voiceLabel = customVoice?.name ?: s.selectedVoiceId
                val preview = s.text.trim().replace("\n", " ").take(90)
                val defaultTitle = preview.take(34).ifBlank { "گفتار آوادان" }
                val libraryItem = AudioLibraryItem(
                    id = UUID.randomUUID().toString(),
                    title = defaultTitle,
                    fileName = file.name,
                    format = actualFormat,
                    voiceLabel = voiceLabel,
                    textPreview = preview,
                    createdAtMs = System.currentTimeMillis(),
                    sizeBytes = file.length()
                )
                val updatedLibrary = listOf(libraryItem) + _ui.value.audioLibrary
                storage.saveAudioLibrary(updatedLibrary)

                player.loadAndPlay(file, libraryItem.title)
                val fallbackNote = if (s.exportFormat == AudioExportFormat.M4A && actualFormat == AudioExportFormat.WAV) {
                    " (با فرمت WAV ذخیره شد)"
                } else {
                    " (${actualFormat.extension.uppercase(Locale.US)})"
                }
                _ui.update {
                    it.copy(
                        isBusy = false,
                        lastGeneratedFile = file,
                        audioLibrary = updatedLibrary,
                        statusMessage = "گفتار تولید و در کتابخانه ذخیره شد$fallbackNote."
                    )
                }
            }.onFailure { err ->
                _ui.update { it.copy(isBusy = false, errorMessage = err.message) }
            }
        }
    }

    private fun buildSpeechRequest(s: AvadanUiState, overrideText: String? = null): SpeechGenerationRequest {
        val customVoice = s.customVoices.firstOrNull { it.id == s.selectedCustomVoiceId }
        val voiceToUse = customVoice?.baseVoiceId ?: s.selectedVoiceId
        return SpeechGenerationRequest(
            text = overrideText ?: s.text,
            modelId = s.selectedModelId,
            voiceName = voiceToUse,
            languageCode = s.selectedLanguage,
            toneStyle = if (overrideText == null && s.toneExpanded) s.toneStyle else "",
            customVoiceDescription = customVoice?.description,
            dualSpeakerEnabled = overrideText == null && s.dualSpeakerExpanded,
            speakerAVoice = s.speakerAVoice,
            speakerBVoice = s.speakerBVoice,
            splitLongText = s.splitLongText,
            targetSampleRateHz = s.sampleRateHz
        )
    }

    fun saveFileToDownloads(file: File?) {
        val target = file ?: _ui.value.lastGeneratedFile ?: return
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                AudioEncoder.saveToPublicDownloads(getApplication(), target)
            }
            res.onSuccess { path ->
                _ui.update { it.copy(statusMessage = "فایل صوتی ذخیره شد: $path", errorMessage = null) }
            }.onFailure { err ->
                _ui.update { it.copy(errorMessage = err.message) }
            }
        }
    }

    // --- Tab 3: Audio Library ---
    fun playLibraryItem(item: AudioLibraryItem) {
        val file = resolveLibraryFile(item)
        if (!file.exists()) {
            _ui.update { it.copy(errorMessage = "فایل صوتی یافت نشد.") }
            return
        }
        _ui.update { it.copy(lastGeneratedFile = file, errorMessage = null) }
        player.loadAndPlay(file, item.title)
    }

    fun renameLibraryItem(id: String, newTitle: String) {
        val safe = newTitle.trim()
        if (safe.isEmpty()) return
        val updated = _ui.value.audioLibrary.map { if (it.id == id) it.copy(title = safe) else it }
        storage.saveAudioLibrary(updated)
        _ui.update { it.copy(audioLibrary = updated, statusMessage = "نام فایل به «$safe» تغییر یافت.") }
    }

    fun deleteLibraryItem(id: String) {
        val item = _ui.value.audioLibrary.firstOrNull { it.id == id } ?: return
        val file = resolveLibraryFile(item)
        if (playerState.value.loadedFile?.absolutePath == file.absolutePath) {
            player.release()
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { file.delete() }
        }
        val updated = _ui.value.audioLibrary.filterNot { it.id == id }
        storage.saveAudioLibrary(updated)
        _ui.update {
            it.copy(
                audioLibrary = updated,
                lastGeneratedFile = if (it.lastGeneratedFile?.absolutePath == file.absolutePath) null else it.lastGeneratedFile,
                statusMessage = "فایل «${item.title}» از کتابخانه حذف شد."
            )
        }
    }

    // --- Voice Design ---
    fun setDesignName(v: String) = _ui.update { it.copy(designName = v) }
    fun setDesignDescription(v: String) = _ui.update { it.copy(designDescription = v) }
    fun setDesignGender(g: VoiceGender) = _ui.update { it.copy(designGender = g) }
    fun setDesignLanguage(l: String) = _ui.update { it.copy(designLanguage = l) }
    fun setDesignBaseVoice(v: String) = _ui.update { it.copy(designBaseVoice = v) }
    fun toggleDesignAutoSelect() = _ui.update { it.copy(designAutoSelectAfterCreate = !it.designAutoSelectAfterCreate) }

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
            saveOnGoogle = s.designAutoSelectAfterCreate
        )
        val updated = listOf(voice) + s.customVoices
        storage.saveCustomVoices(updated)
        _ui.update {
            it.copy(
                customVoices = updated,
                selectedCustomVoiceId = if (s.designAutoSelectAfterCreate) voice.id else it.selectedCustomVoiceId,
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

    // --- Settings & Google Drive Sync ---
    fun setSettingsSheetVisible(visible: Boolean) {
        _ui.update {
            it.copy(
                showSettingsSheet = visible,
                driveErrorMessage = null,
                driveStatusMessage = null
            )
        }
    }

    fun clearDriveRecoveryIntent() {
        _ui.update { it.copy(pendingDriveRecoveryIntent = null) }
    }

    fun onDriveRecoveryResult(granted: Boolean) {
        _ui.update {
            it.copy(
                pendingDriveRecoveryIntent = null,
                driveStatusMessage = if (granted) "مجوز گوگل درایو تأیید شد. اکنون می‌توانید پشتیبان‌گیری یا بازیابی را دوباره بزنید." else null,
                driveErrorMessage = if (!granted) "مجوز دسترسی به گوگل درایو تأیید نشد." else null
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
                driveStatusMessage = "حساب گوگل (${email ?: "متصل"}) با دسترسی محدود drive.file متصل شد.",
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
                withContext(Dispatchers.Default) {
                    BackupCrypto.encrypt(rawKeysJson, apiKeysPassphrase)
                }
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
            val draftHistory = if (prefs.includeDrafts) _ui.value.draftHistory else null

            val customVoices = if (prefs.includeCustomVoices) {
                sections.add("صداهای سفارشی ذخیره‌شده")
                _ui.value.customVoices
            } else null

            val chatHistory = if (prefs.includeChatHistory) {
                sections.add("تاریخچه گفت‌وگوهای چت")
                _ui.value.chatMessages.map { it.copy(isStreaming = false) }
            } else null

            val nowIso = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
            val doc = AvadanBackupDocument(
                schemaVersion = 2,
                appVersion = BuildConfig.VERSION_NAME,
                createdAtIso = nowIso,
                includedSections = sections,
                encryptedApiKeys = encryptedKeys,
                profiles = profiles,
                a11ySettings = settings,
                draftText = draftText,
                draftHistory = draftHistory,
                customVoices = customVoices,
                chatMessages = chatHistory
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
                if (err is DriveAuthRecoveryRequiredException) {
                    _ui.update {
                        it.copy(
                            isDriveBusy = false,
                            pendingDriveRecoveryIntent = err.recoveryIntent,
                            driveStatusMessage = "در حال باز کردن صفحه تأیید مجوز گوگل درایو...",
                            driveErrorMessage = null
                        )
                    }
                } else {
                    _ui.update { it.copy(isDriveBusy = false, driveErrorMessage = err.message, driveStatusMessage = null) }
                }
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
                if (err is DriveAuthRecoveryRequiredException) {
                    _ui.update {
                        it.copy(
                            isDriveBusy = false,
                            pendingDriveRecoveryIntent = err.recoveryIntent,
                            driveStatusMessage = "در حال باز کردن صفحه تأیید مجوز گوگل درایو...",
                            driveErrorMessage = null
                        )
                    }
                } else {
                    _ui.update { it.copy(isDriveBusy = false, driveErrorMessage = err.message, driveStatusMessage = null) }
                }
            }
        }
    }

    fun dismissRestorePreview() {
        _ui.update { it.copy(pendingRestoreDoc = null) }
    }

    fun confirmDriveRestore(passphrase: String) {
        val doc = _ui.value.pendingRestoreDoc ?: return
        viewModelScope.launch {
            _ui.update { it.copy(isDriveBusy = true, driveErrorMessage = null) }
            var decryptedKeys: List<ApiKeyEntry>? = null
            if (doc.encryptedApiKeys != null) {
                val decResult = withContext(Dispatchers.Default) {
                    BackupCrypto.decrypt(doc.encryptedApiKeys, passphrase)
                }
                if (decResult.isFailure) {
                    _ui.update { it.copy(isDriveBusy = false, driveErrorMessage = decResult.exceptionOrNull()?.message) }
                    return@launch
                }
                val parsed = runCatching { backupJson.decodeFromString<List<ApiKeyEntry>>(decResult.getOrThrow()) }
                if (parsed.isFailure) {
                    _ui.update { it.copy(isDriveBusy = false, driveErrorMessage = "ساختار کلیدهای رمزگشایی‌شده نامعتبر است. هیچ تغییری اعمال نشد.") }
                    return@launch
                }
                decryptedKeys = parsed.getOrThrow()
            }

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
                _ui.update { s -> s.copy(draftHistory = it) }
            }
            doc.customVoices?.let {
                storage.saveCustomVoices(it)
                _ui.update { s -> s.copy(customVoices = it) }
            }
            doc.chatMessages?.let {
                val cleaned = it.map { msg -> msg.copy(isStreaming = false) }
                storage.saveChatMessages(cleaned)
                _ui.update { s -> s.copy(chatMessages = cleaned) }
            }

            _ui.update {
                it.copy(
                    isDriveBusy = false,
                    pendingRestoreDoc = null,
                    driveStatusMessage = "بازیابی با موفقیت انجام شد (${doc.includedSections.joinToString("، ")}).",
                    driveErrorMessage = null
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        directReadJob?.cancel()
        chatStreamJob?.cancel()
        recordingTimerJob?.cancel()
        voiceRecorder.cancel()
        player.release()
    }
}
