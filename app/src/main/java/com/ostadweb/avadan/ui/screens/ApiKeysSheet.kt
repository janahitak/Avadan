package com.ostadweb.avadan.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ostadweb.avadan.data.ApiKeyEntry
import com.ostadweb.avadan.data.ApiKeyStatus
import com.ostadweb.avadan.data.AppCatalogs
import com.ostadweb.avadan.ui.components.AvadanPrimaryButton
import com.ostadweb.avadan.ui.components.AvadanSecondaryButton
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
    var showKeyText by remember { mutableStateOf(false) }
    var bulkMode by remember { mutableStateOf(false) }
    var bulkInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Card 1: Exact visual match to live tools.skillvid.com/voice/ API Key panel
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(if (extra.isAccessibilityTheme) 1.5.dp else 1.dp, extra.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top row: Title + clickable AI Studio link (matches site header row)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = null,
                                    tint = extra.warning
                                )
                                SectionHeading("کلید API گوگل (${keys.size} از ${AppCatalogs.MAX_API_KEYS})")
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable(role = Role.Button, onClick = onOpenAiStudio)
                                    .padding(vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInNew,
                                    contentDescription = null,
                                    tint = extra.primaryLink,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "ساخت کلید رایگان در aistudio.google.com/apikey",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = extra.primaryLink,
                                    textDecoration = TextDecoration.Underline
                                )
                            }
                        }

                        if (!bulkMode) {
                            // Site-style horizontal input row: LTR password field + square eye button + save
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        OutlinedTextField(
                                            value = keyInput,
                                            onValueChange = { keyInput = it },
                                            placeholder = {
                                                Text(
                                                    "AIza...",
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                                )
                                            },
                                            singleLine = true,
                                            visualTransformation = if (showKeyText) {
                                                VisualTransformation.None
                                            } else {
                                                PasswordVisualTransformation()
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = extra.inputContainer,
                                                unfocusedContainerColor = extra.inputContainer,
                                                focusedBorderColor = extra.accentBorder,
                                                unfocusedBorderColor = extra.cardBorder,
                                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    AvadanSecondaryButton(
                                        onClick = { showKeyText = !showKeyText },
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier
                                            .size(52.dp)
                                            .semantics {
                                                contentDescription = if (showKeyText) "مخفی کردن کلید" else "نمایش کلید"
                                            }
                                    ) {
                                        Icon(
                                            imageVector = if (showKeyText) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = null
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = labelInput,
                                    onValueChange = { labelInput = it },
                                    placeholder = {
                                        Text(
                                            "برچسب اختیاری (مثلاً ایمیل ۱)",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = extra.inputContainer,
                                        unfocusedContainerColor = extra.inputContainer,
                                        focusedBorderColor = extra.accentBorder,
                                        unfocusedBorderColor = extra.cardBorder,
                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                AvadanPrimaryButton(
                                    onClick = {
                                        onAddSingle(labelInput, keyInput)
                                        labelInput = ""
                                        keyInput = ""
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("ذخیره کلید")
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "هر کلید را در یک خط وارد کنید (اختیاری: «برچسب: کلید»):",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    OutlinedTextField(
                                        value = bulkInput,
                                        onValueChange = { bulkInput = it },
                                        minLines = 4,
                                        maxLines = 8,
                                        placeholder = { Text("Email1: AIza...\nEmail2: AIza...") },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = extra.inputContainer,
                                            unfocusedContainerColor = extra.inputContainer,
                                            focusedBorderColor = extra.accentBorder,
                                            unfocusedBorderColor = extra.cardBorder,
                                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                        ),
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

                        // Privacy note matching tools.skillvid.com/voice/
                        Text(
                            text = "کلیدها فقط روی همین گوشی و به‌صورت محلی ذخیره می‌شوند. همهٔ درخواست‌ها مستقیم از همین گوشی به سرور گوگل می‌روند؛ کلید شما روی هیچ سروری ذخیره نمی‌شود. آوادان روی کلید فعال می‌ماند (Sticky-Key) و فقط در محدودیت 429 به کلید بعدی می‌رود.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AvadanSecondaryButton(
                                onClick = { bulkMode = !bulkMode },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(if (bulkMode) "حالت افزودن تکی" else "افزودن گروهی (چندخطی)")
                            }
                            if (keys.isNotEmpty()) {
                                AvadanSecondaryButton(
                                    onClick = onResetCooldowns,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) { Text("ریست محدودیت‌ها") }
                            }
                        }
                    }
                }
            }

            if (isEncryptionFallbackActive) {
                item {
                    Surface(
                        color = extra.bannerWarningContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, extra.bannerWarningBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = extra.bannerWarningContent)
                            Text(
                                text = "توجه امنیتی: حافظه رمزنگاری‌شده اندروید (Keystore) روی این دستگاه در دسترس نبود و کلیدها در حافظه خصوصی استاندارد برنامه نگهداری می‌شوند.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extra.bannerWarningContent
                            )
                        }
                    }
                }
            }

            if (keys.isEmpty()) {
                item {
                    Text(
                        text = "هنوز هیچ کلیدی در مخزن ثبت نشده است.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = extra.bannerWarningContent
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
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) extra.accentBorder else extra.cardBorder),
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
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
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
                                AvadanSecondaryButton(
                                    onClick = { onTestKey(entry) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) { Text("تست کلید") }

                                AvadanSecondaryButton(
                                    onClick = { onToggleEnabled(entry.id) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) { Text(if (entry.enabled) "غیرفعال" else "فعال‌سازی") }

                                AvadanSecondaryButton(
                                    onClick = { onRemove(entry.id) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.semantics { contentDescription = "حذف کلید ${entry.label}" }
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
