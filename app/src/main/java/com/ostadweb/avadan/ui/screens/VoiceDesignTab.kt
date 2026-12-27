package com.ostadweb.avadan.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ostadweb.avadan.data.AppCatalogs
import com.ostadweb.avadan.data.VoiceGender
import com.ostadweb.avadan.data.VoicePreset
import com.ostadweb.avadan.ui.AvadanUiState
import com.ostadweb.avadan.ui.components.AvadanPrimaryButton
import com.ostadweb.avadan.ui.components.AvadanSecondaryButton
import com.ostadweb.avadan.ui.components.FullWidthAccessibleSelector
import com.ostadweb.avadan.ui.components.SectionHeading
import com.ostadweb.avadan.ui.theme.LocalAvadanColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceDesignTab(
    state: AvadanUiState,
    onApplyPreset: (VoicePreset) -> Unit,
    onSetDesignName: (String) -> Unit,
    onSetDesignDescription: (String) -> Unit,
    onSetDesignGender: (VoiceGender) -> Unit,
    onSetDesignLanguage: (String) -> Unit,
    onSetDesignBaseVoice: (String) -> Unit,
    onToggleAutoSelect: () -> Unit,
    onCreateCustomVoice: () -> Unit,
    onUseCustomVoice: (String) -> Unit,
    onDeleteCustomVoice: (String) -> Unit
) {
    val extra = LocalAvadanColors.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(if (extra.isAccessibilityTheme) 1.5.dp else 1.dp, extra.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RecordVoiceOver,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    SectionHeading("صدای من — طراحی صدا")
                }

                Text(
                    text = "یک صدای کاملاً جدید با توضیح متنی بسازید؛ سن، جنسیت، جنس صدا، لهجه و سبک را در یک یا دو جمله روشن توصیف کنید و در بخش تولید گفتار استفاده کنید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Preset chips matching reference video 2
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppCatalogs.voiceDesignPresets.forEach { preset ->
                        AvadanSecondaryButton(
                            onClick = { onApplyPreset(preset) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) { Text(preset.titleFa) }
                    }
                }

                // Voice description first (matching video 2 order)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "توصیف صدا",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = state.designDescription,
                        onValueChange = onSetDesignDescription,
                        placeholder = {
                            Text(
                                "مثلاً: یک راوی گرم و آرام با صدای پخته و شمرده برای کتاب صوتی فارسی...",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                            )
                        },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            focusedBorderColor = extra.accentBorder,
                            unfocusedBorderColor = extra.cardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                FullWidthAccessibleSelector(
                    label = "جنسیت صدا",
                    selectedText = state.designGender.labelFa,
                    items = VoiceGender.entries,
                    itemLabel = { it.labelFa },
                    onSelect = onSetDesignGender
                )

                val langLabel = AppCatalogs.voiceDesignLanguages
                    .firstOrNull { it.code == state.designLanguage }?.labelFa ?: state.designLanguage
                FullWidthAccessibleSelector(
                    label = "زبان صدا",
                    selectedText = langLabel,
                    items = AppCatalogs.voiceDesignLanguages,
                    itemLabel = { it.labelFa },
                    onSelect = { onSetDesignLanguage(it.code) }
                )

                val baseVoiceLabel = AppCatalogs.allVoices
                    .firstOrNull { it.id == state.designBaseVoice }?.displayFa ?: state.designBaseVoice
                FullWidthAccessibleSelector(
                    label = "صدای پایه Gemini",
                    selectedText = baseVoiceLabel,
                    items = AppCatalogs.allVoices,
                    itemLabel = { it.displayFa },
                    onSelect = { onSetDesignBaseVoice(it.id) }
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "نام صدا",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = state.designName,
                        onValueChange = onSetDesignName,
                        placeholder = {
                            Text(
                                "مثلاً: راوی گرم",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            focusedBorderColor = extra.accentBorder,
                            unfocusedBorderColor = extra.cardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, extra.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .clickable(role = Role.Checkbox, onClick = onToggleAutoSelect)
                        .semantics(mergeDescendants = true) {
                            contentDescription = "انتخاب خودکار این صدا پس از ساخت. ${if (state.designAutoSelectAfterCreate) "فعال" else "غیرفعال"}"
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = state.designAutoSelectAfterCreate,
                            onCheckedChange = null
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "انتخاب خودکار این صدا در بخش گفتار پس از ساخت",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }

                AvadanPrimaryButton(
                    onClick = onCreateCustomVoice,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("ساخت صدا")
                }
            }
        }

        // Saved custom voices list (matching video 2 bottom card)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(if (extra.isAccessibilityTheme) 1.5.dp else 1.dp, extra.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeading("صداهای من (${state.customVoices.size})")
                if (state.customVoices.isEmpty()) {
                    Text(
                        text = "هنوز صدایی ساخته نشده است.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    state.customVoices.forEach { cv ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, extra.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(cv.name, style = MaterialTheme.typography.titleMedium)
                                Text(cv.description, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "پایه: ${cv.baseVoiceId} • زبان: ${cv.languageCode}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AvadanPrimaryButton(
                                        onClick = { onUseCustomVoice(cv.id) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("استفاده در گفتار")
                                    }
                                    AvadanSecondaryButton(
                                        onClick = { onDeleteCustomVoice(cv.id) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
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
}
