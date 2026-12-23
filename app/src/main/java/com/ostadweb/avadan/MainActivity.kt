package com.ostadweb.avadan

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.ostadweb.avadan.data.GoogleDriveSyncRepository
import com.ostadweb.avadan.ui.screens.SettingsDriveSyncSheet
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.ostadweb.avadan.data.ApiKeyStatus
import com.ostadweb.avadan.data.AppCatalogs
import com.ostadweb.avadan.ui.AvadanViewModel
import com.ostadweb.avadan.ui.components.AvadanA11yBar
import com.ostadweb.avadan.ui.screens.ApiKeysSheet
import com.ostadweb.avadan.ui.screens.SpeechTab
import com.ostadweb.avadan.ui.screens.VoiceDesignTab
import com.ostadweb.avadan.ui.theme.AvadanTheme
import com.ostadweb.avadan.ui.theme.LocalAvadanColors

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(GoogleDriveSyncRepository.DRIVE_FILE_SCOPE))
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)
        setContent {
            val state by vm.ui.collectAsState()
            val playerState by vm.playerState.collectAsState()

            AvadanTheme(settings = state.a11y) {
                AvadanRootScreen(
                    vm = vm,
                    onOpenUrl = { url -> openExternalUrl(url) },
                    onShareAudio = { shareLastAudio() },
                    onConnectGoogle = { googleSignInLauncher.launch(googleSignInClient.signInIntent) },
                    onDisconnectGoogle = {
                        googleSignInClient.signOut().addOnCompleteListener {
                            vm.onGoogleDisconnected()
                        }
                    },
                    playerState = playerState
                )
            }
        }
    }

    private fun openExternalUrl(url: String) {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    private fun shareLastAudio() {
        val file = vm.ui.value.lastGeneratedFile ?: return
        val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/wav"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "اشتراک‌گذاری فایل صوتی آوادان"))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AvadanRootScreen(
    vm: AvadanViewModel,
    onOpenUrl: (String) -> Unit,
    onShareAudio: () -> Unit,
    onConnectGoogle: () -> Unit,
    onDisconnectGoogle: () -> Unit,
    playerState: com.ostadweb.avadan.player.PlayerState
) {
    val state by vm.ui.collectAsState()
    val extra = LocalAvadanColors.current
    val healthyCount = state.apiKeys.count { it.enabled && it.status != ApiKeyStatus.INVALID }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(2.dp, extra.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "آوادان — نسخه ۰.۱.۵",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "مخزن آوا • تبدیل متن به گفتار طبیعی با Gemini (نسخه کم‌بینا WCAG AAA)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { vm.setApiKeysSheetVisible(true) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 52.dp)
                                .semantics { contentDescription = "مدیریت مخزن کلیدهای API. تعداد کلیدهای سالم: $healthyCount" }
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("کلیدهای API ($healthyCount/${state.apiKeys.size})")
                        }

                        OutlinedButton(
                            onClick = { vm.setSettingsSheetVisible(true) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 52.dp)
                                .semantics { contentDescription = "تنظیمات و همگام‌سازی گوگل درایو" }
                        ) {
                            Icon(Icons.Default.CloudSync, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("تنظیمات و درایو")
                        }

                        OutlinedButton(
                            onClick = { onOpenUrl(AppCatalogs.TUTORIAL_VIDEO_URL) },
                            modifier = Modifier.defaultMinSize(minHeight = 52.dp)
                        ) {
                            Icon(Icons.Default.PlayCircle, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("ویدیوی آموزش")
                        }
                    }
                }
            }

            // Accessibility Bar
            AvadanA11yBar(
                settings = state.a11y,
                onDecreaseFont = vm::decreaseFontScale,
                onIncreaseFont = vm::increaseFontScale,
                onCycleTheme = vm::cycleTheme,
                onToggleSpacing = vm::toggleLineSpacing,
                onToggleFocusMode = vm::toggleFocusMode
            )

            // API Key warning banner when empty
            if (state.apiKeys.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(2.dp, extra.warning),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "برای شروع، حداقل یک کلید رایگان Google AI Studio در مخزن کلیدها (تا ۳۰ کلید) ثبت کنید.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = extra.warning
                        )
                        Button(
                            onClick = { vm.setApiKeysSheetVisible(true) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("ورود کلید API") }
                    }
                }
            }

            // Live status or error banner
            if (!state.errorMessage.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(2.dp, extra.danger),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = extra.danger,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else if (state.statusMessage.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(2.dp, extra.success),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.statusMessage,
                        style = MaterialTheme.typography.bodyLarge,
                        color = extra.success,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Two main tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { vm.selectTab(0) },
                    colors = if (state.selectedTab == 0) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors(),
                    border = if (state.selectedTab == 0) null else BorderStroke(2.dp, extra.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 56.dp)
                ) { Text("🎙 تولید گفتار") }

                Button(
                    onClick = { vm.selectTab(1) },
                    colors = if (state.selectedTab == 1) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors(),
                    border = if (state.selectedTab == 1) null else BorderStroke(2.dp, extra.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 56.dp)
                ) { Text("🎤 طراحی صدا") }
            }

            // Active tab body
            if (state.selectedTab == 0) {
                SpeechTab(
                    state = state,
                    playerState = playerState,
                    vm = vm,
                    onShareAudio = onShareAudio
                )
            } else {
                VoiceDesignTab(state = state, vm = vm)
            }

            // Footer feedback link (F-13)
            OutlinedButton(
                onClick = { onOpenUrl(AppCatalogs.FEEDBACK_EMAIL) },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
            ) {
                Icon(Icons.Default.Email, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("گزارش خطا / ارائه پیشنهاد")
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (state.showApiKeysSheet) {
        ApiKeysSheet(
            keys = state.apiKeys,
            activeKeyId = state.activeKeyId,
            onDismiss = { vm.setApiKeysSheetVisible(false) },
            onAddSingle = vm::addSingleKey,
            onAddBulk = vm::addBulkKeys,
            onRemove = vm::removeKey,
            onToggleEnabled = vm::toggleKeyEnabled,
            onTestKey = vm::testKey,
            onResetCooldowns = vm::resetKeyCooldowns,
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
            onDismiss = { vm.setSettingsSheetVisible(false) },
            onConnectGoogle = onConnectGoogle,
            onDisconnectGoogle = onDisconnectGoogle,
            onUpdatePrefs = vm::updateDriveSyncPrefs,
            onBackupClick = vm::performDriveBackup,
            onFetchRestoreClick = vm::fetchDriveBackupPreview,
            onConfirmRestore = vm::confirmDriveRestore,
            onDismissRestore = vm::dismissRestorePreview
        )
    }
}
