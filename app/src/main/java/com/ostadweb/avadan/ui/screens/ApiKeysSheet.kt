package com.ostadweb.avadan.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ostadweb.avadan.data.ApiKeyEntry
import com.ostadweb.avadan.data.ApiKeyStatus
import com.ostadweb.avadan.data.AppCatalogs
import com.ostadweb.avadan.ui.components.AvadanPrimaryButton
import com.ostadweb.avadan.ui.components.SectionHeading
import com.ostadweb.avadan.ui.theme.LocalAvadanColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ApiKeysSheet(
    keys: List<ApiKeyEntry>,
    activeKeyId: String?,
    isEncryptionFallbackActive: Boolean,
    onDismiss: () -> Unit,
    onAddSingle: (label: String, key: String) -> Unit,
    onAddBulk: (multiline: String) -> Unit,
    onRemove: (String) -> Unit,
    onToggleEnabled: (String) -> Unit,
    onTestKey: (ApiKeyEntry) -> Unit,
    onResetCooldowns: () -> Unit,
    onOpenAiStudio: () -> Unit
) {
    val extra = LocalAvadanColors.current
    var labelInput by remember { mutableStateOf("") }
    var keyInput by remember { mutableStateOf("") }
    var bulkMode by remember { mutableStateOf(false) }
    var bulkInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                SectionHeading("مخزن کلیدهای API (${keys.size} از ${AppCatalogs.MAX_API_KEYS})")
                Text(
                    text = "کلیدها فقط روی گوشی شما ذخیره می‌شوند. آوادان روی کلید فعال می‌ماند و فقط هنگام محدودیت (429) یا خطا به کلید آماده بعدی سوئیچ می‌کند.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isEncryptionFallbackActive) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, extra.warning),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = extra.warning)
                            Text(
                                text = "توجه امنیتی: حافظه رمزنگاری‌شده اندروید (Keystore) روی این دستگاه در دسترس نبود و کلیدها در حافظه خصوصی استاندارد برنامه نگهداری می‌شوند.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extra.warning
                            )
                        }
                    }
                }
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenAiStudio,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("دریافت کلید از AI Studio")
                    }
                    OutlinedButton(
                        onClick = { bulkMode = !bulkMode },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(if (bulkMode) "حالت افزودن تکی" else "افزودن گروهی (چندخطی)")
                    }
                    if (keys.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onResetCooldowns,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("ریست محدودیت‌ها") }
                    }
                }
            }

            item {
                if (!bulkMode) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = labelInput,
                            onValueChange = { labelInput = it },
                            label = { Text("نام برچسب (مثلاً ایمیل ۱)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = keyInput,
                                onValueChange = { keyInput = it },
                                label = { Text("AIza...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        AvadanPrimaryButton(
                            onClick = {
                                onAddSingle(labelInput, keyInput)
                                labelInput = ""
                                keyInput = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("ذخیره کلید در مخزن")
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "هر کلید را در یک خط وارد کنید (اختیاری: «برچسب: کلید»):",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = bulkInput,
                                onValueChange = { bulkInput = it },
                                minLines = 4,
                                maxLines = 8,
                                placeholder = { Text("Email1: AIza...\nEmail2: AIza...") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        AvadanPrimaryButton(
                            onClick = {
                                onAddBulk(bulkInput)
                                bulkInput = ""
                                bulkMode = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("ثبت همه کلیدها") }
                    }
                }
            }

            if (keys.isEmpty()) {
                item {
                    Text(
                        text = "هنوز هیچ کلیدی ثبت نشده است.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = extra.warning
                    )
                }
            } else {
                items(keys, key = { it.id }) { entry ->
                    val isActive = entry.id == activeKeyId
                    val statusColor = when (entry.status) {
                        ApiKeyStatus.ACTIVE, ApiKeyStatus.READY -> extra.success
                        ApiKeyStatus.COOLDOWN -> extra.warning
                        ApiKeyStatus.INVALID -> extra.danger
                        ApiKeyStatus.DISABLED -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(if (isActive) 2.5.dp else 1.dp, if (isActive) extra.focusRing else extra.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isActive) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = "کلید فعال",
                                            tint = extra.focusRing,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = entry.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = entry.status.labelFa,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = statusColor
                                )
                            }
                            Text(
                                text = "کلید: ${entry.maskedKey()} • درخواست‌های موفق: ${entry.successCount}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!entry.lastError.isNullOrBlank()) {
                                Text(
                                    text = "آخرین پیام: ${entry.lastError}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = extra.danger
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onTestKey(entry) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("تست کلید") }

                                OutlinedButton(
                                    onClick = { onToggleEnabled(entry.id) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text(if (entry.enabled) "غیرفعال" else "فعال‌سازی") }

                                OutlinedButton(
                                    onClick = { onRemove(entry.id) },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .semantics { contentDescription = "حذف کلید ${entry.label}" }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = extra.danger)
                                    Spacer(Modifier.width(4.dp))
                                    Text("حذف", color = extra.danger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
