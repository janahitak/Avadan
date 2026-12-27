package com.ostadweb.avadan.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ostadweb.avadan.data.AppCatalogs
import com.ostadweb.avadan.data.VoiceGender
import com.ostadweb.avadan.player.PlayerState
import com.ostadweb.avadan.ui.AvadanUiState
import com.ostadweb.avadan.ui.AvadanViewModel
import com.ostadweb.avadan.ui.components.AccessibleAudioPlayerCard
import com.ostadweb.avadan.ui.components.FullWidthAccessibleSelector
import com.ostadweb.avadan.ui.components.SectionHeading
import com.ostadweb.avadan.ui.theme.LocalAvadanColors

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SpeechTab(
    state: AvadanUiState,
    playerState: PlayerState,
    vm: AvadanViewModel,
    onShareAudio: () -> Unit
) {
    val extra = LocalAvadanColors.current
    var showEmotionPicker by remember { mutableStateOf(false) }
    var showSaveProfileDialog by remember { mutableStateOf(false) }
    var profileNameInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // STEP 1: Text & Diacritics & Emotions
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(2.dp, extra.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeading("۱. متن و ابزارهای خوانش")

                // Large 48dp+ accessible toolbar (replaces small icons & Alt+Click)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { vm.appendAtEndOrSpace("َ") },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "درج فتحه" }
                    ) { Text("َ فتحه") }

                    OutlinedButton(
                        onClick = { vm.appendAtEndOrSpace("ِ") },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "درج کسره" }
                    ) { Text("ِ کسره") }

                    OutlinedButton(
                        onClick = { vm.appendAtEndOrSpace("ُ") },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "درج ضمه" }
                    ) { Text("ُ ضمه") }

                    OutlinedButton(
                        onClick = { showEmotionPicker = true },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text("😊 درج احساس") }

                    OutlinedButton(
                        onClick = vm::injectEmotionsWithAi,
                        enabled = !state.isBusy,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text("✨ احساسات با AI") }

                    OutlinedButton(
                        onClick = vm::toggleTextDirection,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text(if (state.textIsLtr) "⇄ راست‌به‌چپ" else "⇄ چپ‌به‌راست") }

                    OutlinedButton(
                        onClick = vm::toggleSplitLongText,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text(if (state.splitLongText) "✂ تقسیم متن: روشن" else "✂ تقسیم متن: خاموش") }

                    OutlinedButton(
                        onClick = vm::clearText,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text("🧹 پاک کردن") }
                }

                // Emotion intensity selector
                if (!state.a11y.focusMode) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("شدت احساسات:", style = MaterialTheme.typography.labelLarge)
                        AppCatalogs.emotionIntensities.forEach { level ->
                            FilterChip(
                                selected = state.emotionIntensity == level,
                                onClick = { vm.setEmotionIntensity(level) },
                                label = { Text(level) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }

                val textDir = if (state.textIsLtr) LayoutDirection.Ltr else LayoutDirection.Rtl
                CompositionLocalProvider(LocalLayoutDirection provides textDir) {
                    OutlinedTextField(
                        value = state.text,
                        onValueChange = vm::updateText,
                        label = { Text("متن خود را اینجا بنویسید (ذخیره خودکار)") },
                        minLines = 5,
                        maxLines = 12,
                        textStyle = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // STEP 2: Voice, Language, Model & Output Settings
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(2.dp, extra.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionHeading("۲. تنظیمات صدا و خروجی")

                // Saved profiles quick bar
                if (state.savedProfiles.isNotEmpty() || !state.a11y.focusMode) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showSaveProfileDialog = true },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("💾 ذخیره پروفایل فعلی") }

                        state.savedProfiles.forEach { prof ->
                            InputChip(
                                selected = false,
                                onClick = { vm.applyProfile(prof) },
                                label = { Text(prof.name) },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { vm.deleteProfile(prof.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "حذف پروفایل ${prof.name}")
                                    }
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }

                // Language selector (17 languages)
                val selectedLangLabel = AppCatalogs.speechLanguages
                    .firstOrNull { it.code == state.selectedLanguage }?.labelFa ?: state.selectedLanguage
                FullWidthAccessibleSelector(
                    label = "زبان متن",
                    selectedText = selectedLangLabel,
                    items = AppCatalogs.speechLanguages,
                    itemLabel = { it.labelFa },
                    itemSubtitle = { it.code },
                    onSelect = { vm.setLanguage(it.code) }
                )

                // Gender toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(VoiceGender.FEMALE, VoiceGender.MALE).forEach { g ->
                        val selected = state.selectedGender == g
                        Button(
                            onClick = { vm.setGender(g) },
                            colors = if (selected) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors(),
                            border = if (selected) null else BorderStroke(2.dp, extra.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 52.dp)
                        ) {
                            Text(if (selected) "✓ گوینده ${g.labelFa}" else "گوینده ${g.labelFa}")
                        }
                    }
                }

                // Prebuilt voices filtered by gender
                val genderVoices = remember(state.selectedGender) {
                    AppCatalogs.allVoices.filter { it.gender == state.selectedGender }
                }
                val selectedVoiceLabel = genderVoices
                    .firstOrNull { it.id == state.selectedVoiceId }?.displayFa ?: state.selectedVoiceId
                FullWidthAccessibleSelector(
                    label = "صدای گوینده آماده",
                    selectedText = selectedVoiceLabel,
                    items = genderVoices,
                    itemLabel = { it.displayFa },
                    onSelect = { vm.setVoiceId(it.id) }
                )

                // Custom designed voices selector
                if (state.customVoices.isNotEmpty()) {
                    val customChoices = listOf<String?>(null) + state.customVoices.map { it.id }
                    val selectedCustomName = state.customVoices
                        .firstOrNull { it.id == state.selectedCustomVoiceId }?.name
                        ?: "— استفاده نشود (صدای آماده بالا) —"
                    FullWidthAccessibleSelector(
                        label = "صداهای من (طراحی‌شده)",
                        selectedText = selectedCustomName,
                        items = customChoices,
                        itemLabel = { id ->
                            if (id == null) "— استفاده نشود (صدای آماده بالا) —"
                            else state.customVoices.first { it.id == id }.name
                        },
                        onSelect = { vm.setCustomVoiceId(it) }
                    )
                }

                // Model selector + Refresh
                val selectedModelObj = state.availableModels.firstOrNull { it.id == state.selectedModelId }
                FullWidthAccessibleSelector(
                    label = "مدل Gemini TTS",
                    selectedText = selectedModelObj?.let { "${it.displayName} (${it.id})" } ?: state.selectedModelId,
                    items = state.availableModels,
                    itemLabel = { it.displayName },
                    itemSubtitle = { "${it.id} • ${it.note}" },
                    onSelect = { vm.setModelId(it.id) }
                )

                OutlinedButton(
                    onClick = vm::refreshModelsFromServer,
                    enabled = !state.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("به‌روزرسانی فهرست مدل‌ها از گوگل")
                }

                // Sample rate & advanced collapsibles
                if (!state.a11y.focusMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(24000 to "۲۴٬۰۰۰ Hz (استاندارد)", 16000 to "۱۶٬۰۰۰ Hz (سبک‌تر)").forEach { (rate, title) ->
                            FilterChip(
                                selected = state.sampleRateHz == rate,
                                onClick = { vm.setSampleRate(rate) },
                                label = { Text(title) },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }

                    // Tone & reading style collapsible (F-06)
                    OutlinedButton(
                        onClick = vm::toggleToneExpanded,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                    ) {
                        Text(if (state.toneExpanded) "▼ لحن و سبک خوانش (فعال)" else "◀ فعال‌سازی لحن و سبک خوانش")
                    }
                    if (state.toneExpanded) {
                        OutlinedTextField(
                            value = state.toneStyle,
                            onValueChange = vm::setToneStyle,
                            label = { Text("توصیف لحن (مثلاً: آرام، شمرده و خبری)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Dual speaker dialogue collapsible (F-10)
                    OutlinedButton(
                        onClick = vm::toggleDualSpeaker,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                    ) {
                        Text(if (state.dualSpeakerExpanded) "▼ دیالوگ دو گوینده (فعال)" else "◀ فعال‌سازی دیالوگ دو گوینده")
                    }
                    if (state.dualSpeakerExpanded) {
                        Text(
                            text = "در متن، خطوط هر گوینده را با «Speaker A:» و «Speaker B:» شروع کنید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FullWidthAccessibleSelector(
                            label = "صدای گوینده A",
                            selectedText = AppCatalogs.allVoices.firstOrNull { it.id == state.speakerAVoice }?.displayFa ?: state.speakerAVoice,
                            items = AppCatalogs.allVoices,
                            itemLabel = { it.displayFa },
                            onSelect = { vm.setSpeakerAVoice(it.id) }
                        )
                        FullWidthAccessibleSelector(
                            label = "صدای گوینده B",
                            selectedText = AppCatalogs.allVoices.firstOrNull { it.id == state.speakerBVoice }?.displayFa ?: state.speakerBVoice,
                            items = AppCatalogs.allVoices,
                            itemLabel = { it.displayFa },
                            onSelect = { vm.setSpeakerBVoice(it.id) }
                        )
                    }
                }
            }
        }

        // STEP 3: Generate Button & Player
        Button(
            onClick = vm::generateSpeech,
            enabled = !state.isBusy,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
        ) {
            if (state.isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 3.dp
                )
                Spacer(Modifier.width(12.dp))
                Text("در حال پردازش...")
            } else {
                Icon(Icons.Default.GraphicEq, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text("تولید گفتار (آوادان)")
            }
        }

        AccessibleAudioPlayerCard(
            playerState = playerState,
            onTogglePlay = vm.player::togglePlayPause,
            onSeekBack5s = { vm.player.seekBy(-5000) },
            onSeekForward5s = { vm.player.seekBy(5000) },
            onSeekTo = vm.player::seekTo,
            onCycleSpeed = vm::cyclePlaybackSpeedAndSave,
            onSaveDownloads = vm::saveLastAudioToDownloads,
            onShare = onShareAudio
        )
    }

    // Accessible Emotion Picker Bottom Sheet (replaces Alt+Click)
    if (showEmotionPicker) {
        ModalBottomSheet(
            onDismissRequest = { showEmotionPicker = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeading("انتخاب برچسب احساسات")
                AppCatalogs.emotionTags.forEach { (tag, desc) ->
                    OutlinedButton(
                        onClick = {
                            vm.appendAtEndOrSpace(tag)
                            showEmotionPicker = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                    ) {
                        Text("$tag — $desc")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Save Profile Dialog
    if (showSaveProfileDialog) {
        AlertDialog(
            onDismissRequest = { showSaveProfileDialog = false },
            title = { Text("ذخیره پروفایل صدا و تنظیمات") },
            text = {
                OutlinedTextField(
                    value = profileNameInput,
                    onValueChange = { profileNameInput = it },
                    label = { Text("نام پروفایل (مثلاً کتاب صوتی)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.saveCurrentProfile(profileNameInput)
                        profileNameInput = ""
                        showSaveProfileDialog = false
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("ذخیره") }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showSaveProfileDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("انصراف") }
            }
        )
    }
}
