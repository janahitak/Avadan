package com.ostadweb.avadan

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.ostadweb.avadan.data.ApiKeyStatus
import com.ostadweb.avadan.data.AppCatalogs
import com.ostadweb.avadan.data.AudioEncoder
import com.ostadweb.avadan.data.AudioLibraryItem
import com.ostadweb.avadan.data.GoogleDriveSyncRepository
import com.ostadweb.avadan.player.PlayerState
import com.ostadweb.avadan.ui.AvadanUiState
import com.ostadweb.avadan.ui.AvadanViewModel
import com.ostadweb.avadan.ui.components.AvadanPrimaryButton
import com.ostadweb.avadan.ui.screens.ApiKeysSheet
import com.ostadweb.avadan.ui.screens.AudioLibraryTab
import com.ostadweb.avadan.ui.screens.ChatPreviewTab
import com.ostadweb.avadan.ui.screens.DraftHistorySheet
import com.ostadweb.avadan.ui.screens.QuickA11ySheet
import com.ostadweb.avadan.ui.screens.SettingsDriveSyncSheet
import com.ostadweb.avadan.ui.screens.SpeechTab
import com.ostadweb.avadan.ui.screens.VoiceDesignTab
import com.ostadweb.avadan.ui.theme.AvadanTheme
import com.ostadweb.avadan.ui.theme.LocalAvadanColors
import java.io.File

class MainActivity : ComponentActivity() {
    private val vm: AvadanViewModel by viewModels()

    private lateinit var googleSignInClient: GoogleSignInClient

    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            vm.onGoogleSignInSuccess(account.email, account.account)
        } catch (e: ApiException) {
            val msg = when (e.statusCode) {
                12501 -> "ورود به حساب گوگل توسط شما لغو شد."
                7 -> "اتصال اینترنت برقرار نیست. لطفاً اینترنت را بررسی کنید."
                10 -> "خطای پیکربندی OAuth (کد 10): مطمئن شوید اثر انگشت SHA-1 و شناسه پکیج com.ostadweb.avadan در Google Cloud Console ثبت شده است."
                else -> "ورود به حساب گوگل ناموفق بود (کد خطا: ${e.statusCode})."
            }
            vm.onGoogleSignInFailure(msg)
        }
    }

    private val driveRecoveryLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        vm.onDriveRecoveryResult(result.resultCode == Activity.RESULT_OK)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(GoogleDriveSyncRepository.DRIVE_FILE_SCOPE))
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)

        handleIncomingShareIntent(intent)

        setContent {
            val state by vm.ui.collectAsStateWithLifecycle()
            val playerState by vm.playerState.collectAsStateWithLifecycle()

            LaunchedEffect(state.pendingDriveRecoveryIntent) {
                val recovery = state.pendingDriveRecoveryIntent
                if (recovery != null) {
                    vm.clearDriveRecoveryIntent()
                    driveRecoveryLauncher.launch(recovery)
                }
            }

            AvadanTheme(settings = state.a11y) {
                AvadanRootScreen(
                    state = state,
                    playerState = playerState,
                    onSelectTab = vm::selectTab,
                    onClearBanners = vm::clearBanners,
                    onOpenApiKeys = { vm.setApiKeysSheetVisible(true) },
                    onDismissApiKeys = { vm.setApiKeysSheetVisible(false) },
                    onOpenQuickA11y = { vm.setQuickA11ySheetVisible(true) },
                    onDismissQuickA11y = { vm.setQuickA11ySheetVisible(false) },
                    onOpenSettings = { vm.setSettingsSheetVisible(true) },
                    onDismissSettings = { vm.setSettingsSheetVisible(false) },
                    onOpenDraftHistory = { vm.setDraftHistorySheetVisible(true) },
                    onDismissDraftHistory = { vm.setDraftHistorySheetVisible(false) },
                    onOpenUrl = ::openExternalUrl,
                    onShareFile = ::shareAudioFile,
                    onShareLibraryItem = { item -> shareAudioFile(vm.resolveLibraryFile(item)) },
                    onSaveLibraryItemToDownloads = { item -> vm.saveFileToDownloads(vm.resolveLibraryFile(item)) },
                    onConnectGoogle = { googleSignInLauncher.launch(googleSignInClient.signInIntent) },
                    onDisconnectGoogle = {
                        googleSignInClient.signOut().addOnCompleteListener {
                            vm.onGoogleDisconnected()
                        }
                    },
                    onSelectTheme = vm::setThemeMode,
                    onDecreaseFont = vm::decreaseFontScale,
                    onIncreaseFont = vm::increaseFontScale,
                    onToggleSpacing = vm::toggleLineSpacing,
                    onToggleFocusMode = vm::toggleFocusMode,
                    onUpdateText = vm::updateText,
                    onAppendSnippet = vm::appendAtEndOrSpace,
                    onInjectEmotionsAi = vm::injectEmotionsWithAi,
                    onToggleTextDirection = vm::toggleTextDirection,
                    onToggleSplitLongText = vm::toggleSplitLongText,
                    onClearText = vm::clearText,
                    onSetEmotionIntensity = vm::setEmotionIntensity,
                    onSaveProfile = vm::saveCurrentProfile,
                    onApplyProfile = vm::applyProfile,
                    onDeleteProfile = vm::deleteProfile,
                    onSetLanguage = vm::setLanguage,
                    onSetGender = vm::setGender,
                    onSetVoiceId = vm::setVoiceId,
                    onSetCustomVoiceId = vm::setCustomVoiceId,
                    onPreviewVoice = vm::previewSelectedVoice,
                    onSetModelId = vm::setModelId,
                    onRefreshModels = { vm.refreshModelsFromServer(silent = false) },
                    onSetExportFormat = vm::setExportFormat,
                    onSetSampleRate = vm::setSampleRate,
                    onToggleToneExpanded = vm::toggleToneExpanded,
                    onSetToneStyle = vm::setToneStyle,
                    onToggleDualSpeaker = vm::toggleDualSpeaker,
                    onSetSpeakerAVoice = vm::setSpeakerAVoice,
                    onSetSpeakerBVoice = vm::setSpeakerBVoice,
                    onReadAloudDirect = vm::readAloudDirect,
                    onStopDirectRead = vm::stopDirectReadAloud,
                    onGenerateAndSave = vm::generateSpeechAndSave,
                    onTogglePlay = vm.player::togglePlayPause,
                    onSeekBack5s = { vm.player.seekBy(-5000) },
                    onSeekForward5s = { vm.player.seekBy(5000) },
                    onSeekTo = vm.player::seekTo,
                    onCycleSpeed = vm::cyclePlaybackSpeedAndSave,
                    onSaveActiveDownloads = { vm.saveFileToDownloads(playerState.loadedFile) },
                    onApplyPreset = vm::applyVoicePreset,
                    onSetDesignName = vm::setDesignName,
                    onSetDesignDescription = vm::setDesignDescription,
                    onSetDesignGender = vm::setDesignGender,
                    onSetDesignLanguage = vm::setDesignLanguage,
                    onSetDesignBaseVoice = vm::setDesignBaseVoice,
                    onToggleAutoSelect = vm::toggleDesignAutoSelect,
                    onCreateCustomVoice = vm::createCustomVoice,
                    onUseCustomVoice = { id ->
                        vm.setCustomVoiceId(id)
                        vm.selectTab(0)
                    },
                    onDeleteCustomVoice = vm::deleteCustomVoice,
                    onPlayLibraryItem = vm::playLibraryItem,
                    onRenameLibraryItem = vm::renameLibraryItem,
                    onDeleteLibraryItem = vm::deleteLibraryItem,
                    onRestoreDraft = vm::restoreDraft,
                    onDeleteDraftItem = vm::deleteDraftHistoryItem,
                    onClearDraftHistory = vm::clearDraftHistory,
                    onAddSingleKey = vm::addSingleKey,
                    onAddBulkKeys = vm::addBulkKeys,
                    onRemoveKey = vm::removeKey,
                    onToggleKeyEnabled = vm::toggleKeyEnabled,
                    onTestKey = vm::testKey,
                    onResetCooldowns = vm::resetKeyCooldowns,
                    onUpdateDrivePrefs = vm::updateDriveSyncPrefs,
                    onBackupDrive = vm::performDriveBackup,
                    onFetchRestoreDrive = vm::fetchDriveBackupPreview,
                    onConfirmRestoreDrive = vm::confirmDriveRestore,
                    onDismissRestoreDrive = vm::dismissRestorePreview
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(incoming: Intent?) {
        if (incoming?.action == Intent.ACTION_SEND && incoming.type == "text/plain") {
            val sharedText = incoming.getStringExtra(Intent.EXTRA_TEXT)
            if (!sharedText.isNullOrBlank()) {
                vm.onSharedTextReceived(sharedText)
            }
        }
    }

    private fun openExternalUrl(url: String) {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    private fun shareAudioFile(file: File?) {
        val target = file ?: vm.playerState.value.loadedFile ?: vm.ui.value.lastGeneratedFile ?: return
        if (!target.exists()) return
        val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", target)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = AudioEncoder.mimeTypeForFile(target)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "اشتراک‌گذاری فایل صوتی آوادان"))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AvadanRootScreen(
    state: AvadanUiState,
    playerState: PlayerState,
    onSelectTab: (Int) -> Unit,
    onClearBanners: () -> Unit,
    onOpenApiKeys: () -> Unit,
    onDismissApiKeys: () -> Unit,
    onOpenQuickA11y: () -> Unit,
    onDismissQuickA11y: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissSettings: () -> Unit,
    onOpenDraftHistory: () -> Unit,
    onDismissDraftHistory: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onShareFile: (File?) -> Unit,
    onShareLibraryItem: (AudioLibraryItem) -> Unit,
    onSaveLibraryItemToDownloads: (AudioLibraryItem) -> Unit,
    onConnectGoogle: () -> Unit,
    onDisconnectGoogle: () -> Unit,
    onSelectTheme: (com.ostadweb.avadan.data.AppThemeMode) -> Unit,
    onDecreaseFont: () -> Unit,
    onIncreaseFont: () -> Unit,
    onToggleSpacing: () -> Unit,
    onToggleFocusMode: () -> Unit,
    onUpdateText: (String) -> Unit,
    onAppendSnippet: (String) -> Unit,
    onInjectEmotionsAi: () -> Unit,
    onToggleTextDirection: () -> Unit,
    onToggleSplitLongText: () -> Unit,
    onClearText: () -> Unit,
    onSetEmotionIntensity: (String) -> Unit,
    onSaveProfile: (String) -> Unit,
    onApplyProfile: (com.ostadweb.avadan.data.SavedProfile) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetGender: (com.ostadweb.avadan.data.VoiceGender) -> Unit,
    onSetVoiceId: (String) -> Unit,
    onSetCustomVoiceId: (String?) -> Unit,
    onPreviewVoice: () -> Unit,
    onSetModelId: (String) -> Unit,
    onRefreshModels: () -> Unit,
    onSetExportFormat: (com.ostadweb.avadan.data.AudioExportFormat) -> Unit,
    onSetSampleRate: (Int) -> Unit,
    onToggleToneExpanded: () -> Unit,
    onSetToneStyle: (String) -> Unit,
    onToggleDualSpeaker: () -> Unit,
    onSetSpeakerAVoice: (String) -> Unit,
    onSetSpeakerBVoice: (String) -> Unit,
    onReadAloudDirect: () -> Unit,
    onStopDirectRead: () -> Unit,
    onGenerateAndSave: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekBack5s: () -> Unit,
    onSeekForward5s: () -> Unit,
    onSeekTo: (Int) -> Unit,
    onCycleSpeed: () -> Unit,
    onSaveActiveDownloads: () -> Unit,
    onApplyPreset: (com.ostadweb.avadan.data.VoicePreset) -> Unit,
    onSetDesignName: (String) -> Unit,
    onSetDesignDescription: (String) -> Unit,
    onSetDesignGender: (com.ostadweb.avadan.data.VoiceGender) -> Unit,
    onSetDesignLanguage: (String) -> Unit,
    onSetDesignBaseVoice: (String) -> Unit,
    onToggleAutoSelect: () -> Unit,
    onCreateCustomVoice: () -> Unit,
    onUseCustomVoice: (String) -> Unit,
    onDeleteCustomVoice: (String) -> Unit,
    onPlayLibraryItem: (AudioLibraryItem) -> Unit,
    onRenameLibraryItem: (String, String) -> Unit,
    onDeleteLibraryItem: (String) -> Unit,
    onRestoreDraft: (String) -> Unit,
    onDeleteDraftItem: (Int) -> Unit,
    onClearDraftHistory: () -> Unit,
    onAddSingleKey: (String, String) -> Unit,
    onAddBulkKeys: (String) -> Unit,
    onRemoveKey: (String) -> Unit,
    onToggleKeyEnabled: (String) -> Unit,
    onTestKey: (com.ostadweb.avadan.data.ApiKeyEntry) -> Unit,
    onResetCooldowns: () -> Unit,
    onUpdateDrivePrefs: ((com.ostadweb.avadan.data.DriveSyncPreferences) -> com.ostadweb.avadan.data.DriveSyncPreferences) -> Unit,
    onBackupDrive: (String) -> Unit,
    onFetchRestoreDrive: () -> Unit,
    onConfirmRestoreDrive: (String) -> Unit,
    onDismissRestoreDrive: () -> Unit
) {
    val extra = LocalAvadanColors.current
    val healthyCount = state.apiKeys.count { it.enabled && it.status != ApiKeyStatus.INVALID }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "آوادان",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenQuickA11y,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "تنظیمات ظاهر، تم‌ها و دسترس‌پذیری" }
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null)
                    }
                    IconButton(
                        onClick = onOpenApiKeys,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "مخزن کلیدهای API. تعداد کلیدهای سالم: $healthyCount از ${state.apiKeys.size}" }
                    ) {
                        BadgedBox(
                            badge = {
                                Badge { Text("$healthyCount") }
                            }
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null)
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "تنظیمات و همگام‌سازی گوگل درایو" }
                    ) {
                        Icon(Icons.Default.CloudSync, contentDescription = null)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                NavigationBarItem(
                    selected = state.selectedTab == 0,
                    onClick = { onSelectTab(0) },
                    icon = { Icon(Icons.Default.GraphicEq, contentDescription = null) },
                    label = { Text("گفتار") }
                )
                NavigationBarItem(
                    selected = state.selectedTab == 1,
                    onClick = { onSelectTab(1) },
                    icon = { Icon(Icons.Default.Forum, contentDescription = null) },
                    label = { Text("چت") }
                )
                NavigationBarItem(
                    selected = state.selectedTab == 2,
                    onClick = { onSelectTab(2) },
                    icon = {
                        if (state.audioLibrary.isNotEmpty()) {
                            BadgedBox(badge = { Badge { Text("${state.audioLibrary.size}") } }) {
                                Icon(Icons.Default.LibraryMusic, contentDescription = null)
                            }
                        } else {
                            Icon(Icons.Default.LibraryMusic, contentDescription = null)
                        }
                    },
                    label = { Text("کتابخانه") }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // API Key warning banner when empty
            if (state.apiKeys.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, extra.warning),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "برای شروع، حداقل یک کلید رایگان Google AI Studio در مخزن کلیدها (تا ۳۰ کلید) ثبت کنید.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = extra.warning
                        )
                        AvadanPrimaryButton(onClick = onOpenApiKeys) {
                            Icon(Icons.Default.Key, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("ورود کلید API")
                        }
                    }
                }
            }

            // Live status or error banner with TalkBack liveRegion
            if (!state.errorMessage.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, extra.danger),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Assertive }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = extra.danger,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onClearBanners,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "بستن پیام خطا", tint = extra.danger)
                        }
                    }
                }
            } else if (state.statusMessage.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, extra.success),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = extra.success,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onClearBanners,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "بستن پیام وضعیت", tint = extra.success)
                        }
                    }
                }
            }

            var voiceDesignExpanded by remember { mutableStateOf(false) }

            // Active tab body
            when (state.selectedTab) {
                0 -> {
                    SpeechTab(
                        state = state,
                        playerState = playerState,
                        onUpdateText = onUpdateText,
                        onAppendSnippet = onAppendSnippet,
                        onInjectEmotionsAi = onInjectEmotionsAi,
                        onToggleTextDirection = onToggleTextDirection,
                        onToggleSplitLongText = onToggleSplitLongText,
                        onClearText = onClearText,
                        onOpenDraftHistory = onOpenDraftHistory,
                        onSetEmotionIntensity = onSetEmotionIntensity,
                        onSaveProfile = onSaveProfile,
                        onApplyProfile = onApplyProfile,
                        onDeleteProfile = onDeleteProfile,
                        onSetLanguage = onSetLanguage,
                        onSetGender = onSetGender,
                        onSetVoiceId = onSetVoiceId,
                        onSetCustomVoiceId = onSetCustomVoiceId,
                        onPreviewVoice = onPreviewVoice,
                        onSetModelId = onSetModelId,
                        onRefreshModels = onRefreshModels,
                        onSetExportFormat = onSetExportFormat,
                        onSetSampleRate = onSetSampleRate,
                        onToggleToneExpanded = onToggleToneExpanded,
                        onSetToneStyle = onSetToneStyle,
                        onToggleDualSpeaker = onToggleDualSpeaker,
                        onSetSpeakerAVoice = onSetSpeakerAVoice,
                        onSetSpeakerBVoice = onSetSpeakerBVoice,
                        onReadAloudDirect = onReadAloudDirect,
                        onStopDirectRead = onStopDirectRead,
                        onGenerateAndSave = onGenerateAndSave,
                        onTogglePlay = onTogglePlay,
                        onSeekBack5s = onSeekBack5s,
                        onSeekForward5s = onSeekForward5s,
                        onSeekTo = onSeekTo,
                        onCycleSpeed = onCycleSpeed,
                        onSaveDownloads = onSaveActiveDownloads,
                        onShareAudio = { onShareFile(playerState.loadedFile) }
                    )

                    Spacer(Modifier.height(4.dp))

                    // Voice Design merged directly inside the Speech tab as a clean expandable section
                    OutlinedButton(
                        onClick = { voiceDesignExpanded = !voiceDesignExpanded },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, extra.buttonBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 54.dp)
                    ) {
                        Icon(
                            imageVector = if (voiceDesignExpanded) Icons.Default.ExpandLess else Icons.Default.RecordVoiceOver,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (voiceDesignExpanded) {
                                "بستن بخش طراحی صدای اختصاصی (${state.customVoices.size})"
                            } else {
                                "۳. طراحی صدای اختصاصی و صداهای من (${state.customVoices.size})"
                            }
                        )
                    }

                    if (voiceDesignExpanded) {
                        VoiceDesignTab(
                            state = state,
                            onApplyPreset = onApplyPreset,
                            onSetDesignName = onSetDesignName,
                            onSetDesignDescription = onSetDesignDescription,
                            onSetDesignGender = onSetDesignGender,
                            onSetDesignLanguage = onSetDesignLanguage,
                            onSetDesignBaseVoice = onSetDesignBaseVoice,
                            onToggleAutoSelect = onToggleAutoSelect,
                            onCreateCustomVoice = onCreateCustomVoice,
                            onUseCustomVoice = { id ->
                                onUseCustomVoice(id)
                                voiceDesignExpanded = false
                            },
                            onDeleteCustomVoice = onDeleteCustomVoice
                        )
                    }
                }
                1 -> ChatPreviewTab(
                    healthyKeyCount = healthyCount,
                    onOpenApiKeys = onOpenApiKeys
                )
                else -> AudioLibraryTab(
                    items = state.audioLibrary,
                    playerState = playerState,
                    onPlayItem = onPlayLibraryItem,
                    onRenameItem = onRenameLibraryItem,
                    onDeleteItem = onDeleteLibraryItem,
                    onSaveItemToDownloads = onSaveLibraryItemToDownloads,
                    onShareItem = onShareLibraryItem,
                    onTogglePlay = onTogglePlay,
                    onSeekBack5s = onSeekBack5s,
                    onSeekForward5s = onSeekForward5s,
                    onSeekTo = onSeekTo,
                    onCycleSpeed = onCycleSpeed,
                    onSaveActiveToDownloads = onSaveActiveDownloads,
                    onShareActive = { onShareFile(playerState.loadedFile) }
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (state.showQuickA11ySheet) {
        QuickA11ySheet(
            settings = state.a11y,
            onDismiss = onDismissQuickA11y,
            onSelectTheme = onSelectTheme,
            onDecreaseFont = onDecreaseFont,
            onIncreaseFont = onIncreaseFont,
            onToggleSpacing = onToggleSpacing,
            onToggleFocusMode = onToggleFocusMode,
            onOpenTutorial = { onOpenUrl(AppCatalogs.TUTORIAL_VIDEO_URL) },
            onOpenFeedback = { onOpenUrl(AppCatalogs.FEEDBACK_EMAIL) }
        )
    }

    if (state.showDraftHistorySheet) {
        DraftHistorySheet(
            history = state.draftHistory,
            onDismiss = onDismissDraftHistory,
            onRestore = onRestoreDraft,
            onDeleteItem = onDeleteDraftItem,
            onClearAll = onClearDraftHistory
        )
    }

    if (state.showApiKeysSheet) {
        ApiKeysSheet(
            keys = state.apiKeys,
            activeKeyId = state.activeKeyId,
            isEncryptionFallbackActive = state.isEncryptionFallbackActive,
            onDismiss = onDismissApiKeys,
            onAddSingle = onAddSingleKey,
            onAddBulk = onAddBulkKeys,
            onRemove = onRemoveKey,
            onToggleEnabled = onToggleKeyEnabled,
            onTestKey = onTestKey,
            onResetCooldowns = onResetCooldowns,
            onOpenAiStudio = { onOpenUrl(AppCatalogs.AI_STUDIO_KEY_URL) }
        )
    }

    if (state.showSettingsSheet) {
        SettingsDriveSyncSheet(
            connectedEmail = state.connectedGoogleEmail,
            prefs = state.driveSyncPrefs,
            isBusy = state.isDriveBusy,
            statusMessage = state.driveStatusMessage,
            errorMessage = state.driveErrorMessage,
            pendingRestoreDoc = state.pendingRestoreDoc,
            onDismiss = onDismissSettings,
            onConnectGoogle = onConnectGoogle,
            onDisconnectGoogle = onDisconnectGoogle,
            onUpdatePrefs = onUpdateDrivePrefs,
            onBackupClick = onBackupDrive,
            onFetchRestoreClick = onFetchRestoreDrive,
            onConfirmRestore = onConfirmRestoreDrive,
            onDismissRestore = onDismissRestoreDrive
        )
    }
}
