package com.ostadweb.avadan.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ostadweb.avadan.data.AppCatalogs
import com.ostadweb.avadan.data.VoiceGender
import com.ostadweb.avadan.ui.AvadanUiState
import com.ostadweb.avadan.ui.AvadanViewModel
import com.ostadweb.avadan.ui.components.FullWidthAccessibleSelector
import com.ostadweb.avadan.ui.components.SectionHeading
import com.ostadweb.avadan.ui.theme.LocalAvadanColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceDesignTab(
    state: AvadanUiState,
    vm: AvadanViewModel
) {
    val extra = LocalAvadanColors.current

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(2.dp, extra.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionHeading("طراحی صدای سفارشی")
                Text(
                    text = "با انتخاب یکی از پیش‌فرض‌ها یا نوشتن توصیف شخصیت صوتی، صدای اختصاصی خود را بسازید و در تب تولید گفتار استفاده کنید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("پیش‌فرض‌های آماده:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppCatalogs.voiceDesignPresets.forEach { preset ->
                        OutlinedButton(
                            onClick = { vm.applyVoicePreset(preset) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text(preset.titleFa) }
                    }
                }

                OutlinedTextField(
                    value = state.designName,
                    onValueChange = vm::setDesignName,
                    label = { Text("نام صدا (مثلاً: راوی گرم)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.designDescription,
                    onValueChange = vm::setDesignDescription,
                    label = { Text("توصیف صدا (سن، لهجه، لحن و سبک)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )

                FullWidthAccessibleSelector(
                    label = "جنسیت صدا",
                    selectedText = state.designGender.labelFa,
                    items = VoiceGender.entries,
                    itemLabel = { it.labelFa },
                    onSelect = vm::setDesignGender
                )

                val langLabel = AppCatalogs.voiceDesignLanguages
                    .firstOrNull { it.code == state.designLanguage }?.labelFa ?: state.designLanguage
                FullWidthAccessibleSelector(
                    label = "زبان صدا",
                    selectedText = langLabel,
                    items = AppCatalogs.voiceDesignLanguages,
                    itemLabel = { it.labelFa },
                    onSelect = { vm.setDesignLanguage(it.code) }
                )

                val baseVoiceLabel = AppCatalogs.allVoices
                    .firstOrNull { it.id == state.designBaseVoice }?.displayFa ?: state.designBaseVoice
                FullWidthAccessibleSelector(
                    label = "صدای پایه Gemini",
                    selectedText = baseVoiceLabel,
                    items = AppCatalogs.allVoices,
                    itemLabel = { it.displayFa },
                    onSelect = { vm.setDesignBaseVoice(it.id) }
                )

                Row(modifier = Modifier.fillMaxWidth()) {
                    Checkbox(
                        checked = state.designSaveOnGoogle,
                        onCheckedChange = { vm.toggleDesignSaveOnGoogle() }
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "ذخیره در پروفایل صداهای من (آماده استفاده در تولید گفتار)",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                Button(
                    onClick = vm::createCustomVoice,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 58.dp)
                ) { Text("🎨 ساخت و ذخیره صدا") }
            }
        }

        // Saved custom voices list
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(2.dp, extra.cardBorder),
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
                            color = MaterialTheme.colorScheme.surfaceVariant,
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
                                    Button(
                                        onClick = {
                                            vm.setCustomVoiceId(cv.id)
                                            vm.selectTab(0)
                                        },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) { Text("استفاده در گفتار") }
                                    OutlinedButton(
                                        onClick = { vm.deleteCustomVoice(cv.id) },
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
