package com.ostadweb.avadan.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.ostadweb.avadan.data.AvadanBackupDocument
import com.ostadweb.avadan.data.DriveSyncPreferences
import com.ostadweb.avadan.ui.components.SectionHeading
import com.ostadweb.avadan.ui.theme.LocalAvadanColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsDriveSyncSheet(
    connectedEmail: String?,
    prefs: DriveSyncPreferences,
    isBusy: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    pendingRestoreDoc: AvadanBackupDocument?,
    onDismiss: () -> Unit,
    onConnectGoogle: () -> Unit,
    onDisconnectGoogle: () -> Unit,
    onUpdatePrefs: ((DriveSyncPreferences) -> DriveSyncPreferences) -> Unit,
    onBackupClick: (passphrase: String) -> Unit,
    onFetchRestoreClick: () -> Unit,
    onConfirmRestore: (passphrase: String) -> Unit,
    onDismissRestore: () -> Unit
) {
    val extra = LocalAvadanColors.current
    var backupPassphrase by remember { mutableStateOf("") }
    var showBackupPass by remember { mutableStateOf(false) }
    var restorePassphrase by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            item {
                SectionHeading("همگام‌سازی با گوگل درایو")
                Text(
                    text = "اتصال حساب گوگل کاملاً اختیاری است و فقط با حداقل مجوز (drive.file) انجام می‌شود؛ یعنی آوادان تنها به پوشه اختصاصی «آوادان» دسترسی دارد و هیچ دسترسی به سایر فایل‌های شما ندارد.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Connection Status Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(2.dp, if (connectedEmail != null) extra.success else extra.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (connectedEmail != null) "حساب متصل: $connectedEmail" else "وضعیت: متصل نیست (اختیاری)",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (connectedEmail != null) extra.success else MaterialTheme.colorScheme.onSurface
                        )
                        if (!prefs.lastBackupIso.isNullOrBlank()) {
                            Text(
                                text = "آخرین پشتیبان‌گیری موفق: ${prefs.lastBackupIso}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (connectedEmail == null) {
                            Button(
                                onClick = onConnectGoogle,
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 54.dp)
                            ) {
                                Icon(Icons.Default.CloudQueue, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("اتصال حساب گوگل (حداقل دسترسی)")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onDisconnectGoogle,
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 50.dp)
                            ) {
                                Icon(Icons.Default.Logout, contentDescription = null, tint = extra.danger)
                                Spacer(Modifier.width(8.dp))
                                Text("قطع اتصال حساب گوگل", color = extra.danger)
                            }
                        }
                    }
                }
            }

            // Status / Error banners
            if (!errorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(2.dp, extra.danger),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = extra.danger,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else if (!statusMessage.isNullOrBlank()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(2.dp, extra.success),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = extra.success,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            // Selective Backup Checkboxes (All >= 48dp + TalkBack merged semantics)
            item {
                SectionHeading("انتخاب بخش‌های مجاز برای پشتیبان‌گیری")
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccessibleCheckRow(
                        title = "کلیدهای API ذخیره‌شده",
                        subtitle = "پیش از آپلود با رمز دلخواه شما (AES-256-GCM) رمزنگاری می‌شود.",
                        checked = prefs.includeApiKeys,
                        onToggle = { onUpdatePrefs { it.copy(includeApiKeys = !it.includeApiKeys) } }
                    )
                    AccessibleCheckRow(
                        title = "پروفایل‌های آماده کاربر",
                        subtitle = "ترکیب‌های ذخیره‌شده گوینده، مدل و زبان.",
                        checked = prefs.includeProfiles,
                        onToggle = { onUpdatePrefs { it.copy(includeProfiles = !it.includeProfiles) } }
                    )
                    AccessibleCheckRow(
                        title = "تنظیمات برنامه و دسترس‌پذیری",
                        subtitle = "تم کنتراست بالا، بزرگ‌نمایی فونت، فاصله خطوط، حالت تمرکز و سرعت پخش.",
                        checked = prefs.includeSettings,
                        onToggle = { onUpdatePrefs { it.copy(includeSettings = !it.includeSettings) } }
                    )
                    AccessibleCheckRow(
                        title = "پیش‌نویس و تاریخچه متون",
                        subtitle = "متن فعلی و تاریخچه متون اخیر شما.",
                        checked = prefs.includeDrafts,
                        onToggle = { onUpdatePrefs { it.copy(includeDrafts = !it.includeDrafts) } }
                    )
                    AccessibleCheckRow(
                        title = "صداهای سفارشی ذخیره‌شده",
                        subtitle = "صداهایی که در تب «طراحی صدا» ساخته‌اید.",
                        checked = prefs.includeCustomVoices,
                        onToggle = { onUpdatePrefs { it.copy(includeCustomVoices = !it.includeCustomVoices) } }
                    )
                }
            }

            // Passphrase input when API keys backup is selected
            if (prefs.includeApiKeys) {
                item {
                    OutlinedTextField(
                        value = backupPassphrase,
                        onValueChange = { backupPassphrase = it },
                        label = { Text("عبارت عبور رمزنگاری کلیدهای API (حداقل ۴ کاراکتر)") },
                        singleLine = true,
                        visualTransformation = if (showBackupPass) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { showBackupPass = !showBackupPass },
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .semantics { contentDescription = if (showBackupPass) "مخفی کردن عبارت عبور" else "نمایش عبارت عبور" }
                            ) {
                                Icon(
                                    imageVector = if (showBackupPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Backup & Restore Buttons
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onBackupClick(backupPassphrase) },
                        enabled = !isBusy && connectedEmail != null,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 58.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 3.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("در حال همگام‌سازی...")
                        } else {
                            Icon(Icons.Default.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("پشتیبان‌گیری در گوگل درایو")
                        }
                    }

                    OutlinedButton(
                        onClick = onFetchRestoreClick,
                        enabled = !isBusy && connectedEmail != null,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("بازیابی از گوگل درایو")
                    }
                }
            }
        }
    }

    // Restore Preview & Confirmation Dialog
    if (pendingRestoreDoc != null) {
        AlertDialog(
            onDismissRequest = {
                restorePassphrase = ""
                onDismissRestore()
            },
            title = { Text("تأیید بازیابی پشتیبان آوادان") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "تاریخ پشتیبان: ${pendingRestoreDoc.createdAtIso} (نسخه ${pendingRestoreDoc.appVersion})",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "بخش‌های موجود در این فایل:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    pendingRestoreDoc.includedSections.forEach { sec ->
                        Text("• $sec", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (pendingRestoreDoc.encryptedApiKeys != null) {
                        OutlinedTextField(
                            value = restorePassphrase,
                            onValueChange = { restorePassphrase = it },
                            label = { Text("عبارت عبور برای رمزگشایی کلیدهای API") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirmRestore(restorePassphrase)
                        restorePassphrase = ""
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("تأیید و بازیابی") }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        restorePassphrase = ""
                        onDismissRestore()
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun AccessibleCheckRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val extra = LocalAvadanColors.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(if (checked) 2.dp else 1.dp, if (checked) MaterialTheme.colorScheme.primary else extra.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .semantics(mergeDescendants = true) {
                contentDescription = "$title. ${if (checked) "انتخاب شده" else "انتخاب نشده"}. $subtitle"
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.labelLarge)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
