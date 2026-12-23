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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ostadweb.avadan.data.AppCatalogs
import com.ostadweb.avadan.data.AudioExportFormat
import com.ostadweb.avadan.data.SavedProfile
import com.ostadweb.avadan.data.VoiceGender
import com.ostadweb.avadan.player.PlayerState
import com.ostadweb.avadan.ui.AvadanUiState
import com.ostadweb.avadan.ui.components.AccessibleAudioPlayerCard
import com.ostadweb.avadan.ui.components.AvadanPrimaryButton
import com.ostadweb.avadan.ui.components.DirectPlaybackBanner
import com.ostadweb.avadan.ui.components.FullWidthAccessibleSelector
import com.ostadweb.avadan.ui.components.SectionHeading
import com.ostadweb.avadan.ui.theme.LocalAvadanColors

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SpeechTab(
    state: AvadanUiState,
    playerState: PlayerState,
    onUpdateText: (String) -> Unit,
    onAppendSnippet: (String) -> Unit,
    onInjectEmotionsAi: () -> Unit,
    onToggleTextDirection: () -> Unit,
    onToggleSplitLongText: () -> Unit,
    onClearText: () -> Unit,
    onOpenDraftHistory: () -> Unit,
    onSetEmotionIntensity: (String) -> Unit,
    onSaveProfile: (String) -> Unit,
    onApplyProfile: (SavedProfile) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetGender: (VoiceGender) -> Unit,
    onSetVoiceId: (String) -> Unit,
    onSetCustomVoiceId: (String?) -> Unit,
    onPreviewVoice: () -> Unit,
    onSetModelId: (String) -> Unit,
    onRefreshModels: () -> Unit,
    onSetExportFormat: (AudioExportFormat) -> Unit,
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
    onSaveDownloads: () -> Unit,
    onShareAudio: () -> Unit
) {
    val extra = LocalAvadanColors.current
    val haptic = LocalHapticFeedback.current
    var showEmotionPicker by remember { mutableStateOf(false) }
    var showSaveProfileDialog by remember { mutableStateOf(false) }
    var profileNameInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Active Direct RAM Playback Banner
        if (playerState.isDirectPlaying || state.isDirectReading) {
            DirectPlaybackBanner(
                label = playerState.directStatusLabel.ifBlank { state.statusMessage },
                onStop = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onStopDirectRead()
                }
            )
        }

        // STEP 1: Text & Diacritics & Instant Actions right at the top
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(if (extra.isAccessibilityTheme) 1.5.dp else 1.dp, extra.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeading("۱. متن خوانش")
                    OutlinedButton(
                        onClick = onOpenDraftHistory,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.History, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("تاریخچه (${state.draftHistory.size})")
                    }
                }

                val textDir = if (state.textIsLtr) LayoutDirection.Ltr else LayoutDirection.Rtl
                CompositionLocalProvider(LocalLayoutDirection provides textDir) {
                    OutlinedTextField(
                        value = state.text,
                        onValueChange = onUpdateText,
                        label = { Text("متن خود را اینجا بنویسید یا از اپ دیگری به اشتراک بگذارید") },
                        minLines = 4,
                        maxLines = 10,
                        textStyle = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Primary Two-Mode Actions: Instant Direct Read (No File) + Generate & Save File
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AvadanPrimaryButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (state.isDirectReading || playerState.isDirectPlaying) {
                                onStopDirectRead()
                            } else {
                                onReadAloudDirect()
                            }
                        },
                        enabled = !state.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 58.dp)
                    ) {
                        if (state.isDirectReading || playerState.isDirectPlaying) {
                            Icon(Icons.Default.Stop, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("توقف خوانش فوری")
                        } else {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("خوانش فوری (بدون ذخیره فایل)")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onGenerateAndSave()
                        },
                        enabled = !state.isBusy && !state.isDirectReading,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, extra.buttonBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 54.dp)
                    ) {
                        if (state.isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("در حال تولید و ذخیره...")
                        } else {
                            Icon(Icons.Default.GraphicEq, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("تولید و ذخیره در کتابخانه (${state.exportFormat.extension.uppercase()})")
                        }
                    }
                }

                // Diacritics & Editing Toolbar (Clean vector icons, >= 48dp)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onAppendSnippet("َ") },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "درج فتحه" }
                    ) { Text("َ فتحه") }

                    OutlinedButton(
                        onClick = { onAppendSnippet("ِ") },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "درج کسره" }
                    ) { Text("ِ کسره") }

                    OutlinedButton(
                        onClick = { onAppendSnippet("ُ") },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "درج ضمه" }
                    ) { Text("ُ ضمه") }

                    OutlinedButton(
                        onClick = { showEmotionPicker = true },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Mood, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("درج احساس")
                    }

                    OutlinedButton(
                        onClick = onInjectEmotionsAi,
                        enabled = !state.isBusy,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("احساسات با AI")
                    }

                    OutlinedButton(
                        onClick = onToggleTextDirection,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (state.textIsLtr) "راست‌به‌چپ" else "چپ‌به‌راست")
                    }

                    OutlinedButton(
                        onClick = onToggleSplitLongText,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.ContentCut, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (state.splitLongText) "تقسیم متن: روشن" else "تقسیم متن: خاموش")
                    }

                    OutlinedButton(
                        onClick = onClearText,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.ClearAll, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("پاک کردن")
                    }
                }

                if (!state.a11y.focusMode) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "شدت احساسات AI:",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        AppCatalogs.emotionIntensities.forEach { level ->
                            FilterChip(
                                selected = state.emotionIntensity == level,
                                onClick = { onSetEmotionIntensity(level) },
                                label = { Text(level) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }
            }
        }

        // Audio player card for last generated / loaded file
        AccessibleAudioPlayerCard(
            playerState = playerState,
            onTogglePlay = onTogglePlay,
            onSeekBack5s = onSeekBack5s,
            onSeekForward5s = onSeekForward5s,
            onSeekTo = onSeekTo,
            onCycleSpeed = onCycleSpeed,
            onSaveDownloads = onSaveDownloads,
            onShare = onShareAudio
        )

        // STEP 2: Voice, Language, Model & Output Settings
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(if (extra.isAccessibilityTheme) 1.5.dp else 1.dp, extra.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionHeading("۲. تنظیمات صدا و خروجی")

                // Saved profiles quick bar (all touch targets >= 48dp)
                if (state.savedProfiles.isNotEmpty() || !state.a11y.focusMode) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showSaveProfileDialog = true },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("ذخیره پروفایل فعلی")
                        }

                        state.savedProfiles.forEach { prof ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onApplyProfile(prof) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text(prof.name) }
                                IconButton(
                                    onClick = { onDeleteProfile(prof.id) },
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "حذف پروفایل ${prof.name}",
                                        tint = extra.danger
                                    )
                                }
                            }
                        }
                    }
                }

                // Language selector
                val selectedLangLabel = AppCatalogs.speechLanguages
                    .firstOrNull { it.code == state.selectedLanguage }?.labelFa ?: state.selectedLanguage
                FullWidthAccessibleSelector(
                    label = "زبان متن",
                    selectedText = selectedLangLabel,
                    items = AppCatalogs.speechLanguages,
                    itemLabel = { it.labelFa },
                    itemSubtitle = { it.code },
                    onSelect = { onSetLanguage(it.code) }
                )

                // Gender toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(VoiceGender.FEMALE, VoiceGender.MALE).forEach { g ->
                        val selected = state.selectedGender == g
                        if (selected) {
                            AvadanPrimaryButton(
                                onClick = { onSetGender(g) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("گوینده ${g.labelFa}")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onSetGender(g) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 52.dp)
                            ) {
                                Text("گوینده ${g.labelFa}")
                            }
                        }
                    }
                }

                // Prebuilt voices filtered by gender + Preview sample button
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
                    onSelect = { onSetVoiceId(it.id) }
                )

                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (state.isPreviewingVoice) onStopDirectRead() else onPreviewVoice()
                    },
                    enabled = !state.isBusy && !state.isDirectReading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp)
                ) {
                    if (state.isPreviewingVoice) {
                        Icon(Icons.Default.Stop, contentDescription = null, tint = extra.danger)
                        Spacer(Modifier.width(8.dp))
                        Text("توقف پیش‌شنید صدا", color = extra.danger)
                    } else {
                        Icon(Icons.Default.VolumeUp, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("پیش‌شنید نمونه صدا (بدون ذخیره فایل)")
                    }
                }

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
                            else state.customVoices.firstOrNull { it.id == id }?.name.orEmpty()
                        },
                        onSelect = { onSetCustomVoiceId(it) }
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
                    onSelect = { onSetModelId(it.id) }
                )

                OutlinedButton(
                    onClick = onRefreshModels,
                    enabled = !state.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("به‌روزرسانی فهرست مدل‌ها از گوگل")
                }

                // Export format selector (M4A vs WAV)
                FullWidthAccessibleSelector(
                    label = "فرمت ذخیره فایل در کتابخانه",
                    selectedText = state.exportFormat.titleFa,
                    items = AudioExportFormat.entries,
                    itemLabel = { it.titleFa },
                    onSelect = onSetExportFormat
                )

                // Sample rate & advanced collapsibles
                if (!state.a11y.focusMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(24000 to "۲۴٬۰۰۰ Hz (استاندارد)", 16000 to "۱۶٬۰۰۰ Hz (سبک‌تر)").forEach { (rate, title) ->
                            FilterChip(
                                selected = state.sampleRateHz == rate,
                                onClick = { onSetSampleRate(rate) },
                                label = { Text(title) },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onToggleToneExpanded,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 50.dp)
                    ) {
                        Icon(
                            imageVector = if (state.toneExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.toneExpanded) "لحن و سبک خوانش (فعال)" else "فعال‌سازی لحن و سبک خوانش")
                    }
                    if (state.toneExpanded) {
                        OutlinedTextField(
                            value = state.toneStyle,
                            onValueChange = onSetToneStyle,
                            label = { Text("توصیف لحن (مثلاً: آرام، شمرده و خبری)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedButton(
                        onClick = onToggleDualSpeaker,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 50.dp)
                    ) {
                        Icon(
                            imageVector = if (state.dualSpeakerExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.dualSpeakerExpanded) "دیالوگ دو گوینده (فعال)" else "فعال‌سازی دیالوگ دو گوینده")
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
                            onSelect = { onSetSpeakerAVoice(it.id) }
                        )
                        FullWidthAccessibleSelector(
                            label = "صدای گوینده B",
                            selectedText = AppCatalogs.allVoices.firstOrNull { it.id == state.speakerBVoice }?.displayFa ?: state.speakerBVoice,
                            items = AppCatalogs.allVoices,
                            itemLabel = { it.displayFa },
                            onSelect = { onSetSpeakerBVoice(it.id) }
                        )
                    }
                }
            }
        }
    }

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
                            onAppendSnippet(tag)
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
                AvadanPrimaryButton(
                    onClick = {
                        onSaveProfile(profileNameInput)
                        profileNameInput = ""
                        showSaveProfileDialog = false
                    }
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
