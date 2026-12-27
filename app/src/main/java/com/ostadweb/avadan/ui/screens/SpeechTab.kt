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
import com.ostadweb.avadan.ui.components.AvadanAiButton
import com.ostadweb.avadan.ui.components.AvadanPrimaryButton
import com.ostadweb.avadan.ui.components.AvadanSecondaryButton
import com.ostadweb.avadan.ui.components.AvadanSegmentedToggle
import com.ostadweb.avadan.ui.components.DirectPlaybackBanner
import com.ostadweb.avadan.ui.components.FullWidthAccessibleSelector
import com.ostadweb.avadan.ui.components.SectionHeading
import com.ostadweb.avadan.ui.theme.LocalAvadanColors

private data class SampleRateChoice(val hz: Int, val labelFa: String)

private val sampleRateChoices = listOf(
    SampleRateChoice(24000, "۲۴٬۰۰۰ Hz — پیش‌فرض (کیفیت کامل)"),
    SampleRateChoice(16000, "۱۶٬۰۰۰ Hz — سبک‌تر و سریع‌تر")
)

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

        // =========================================================================
        // SECTION 1 (TOP): Voice & Output Settings
        // =========================================================================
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
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    SectionHeading("تنظیمات صدا و خروجی")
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

                // Gender segmented toggle (زن | مرد)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "جنسیت صدا",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AvadanSegmentedToggle(
                        firstLabel = VoiceGender.FEMALE.labelFa,
                        secondLabel = VoiceGender.MALE.labelFa,
                        firstSelected = state.selectedGender == VoiceGender.FEMALE,
                        onSelectFirst = { onSetGender(VoiceGender.FEMALE) },
                        onSelectSecond = { onSetGender(VoiceGender.MALE) }
                    )
                }

                // Prebuilt voices filtered by gender + Preview sample button
                val genderVoices = remember(state.selectedGender) {
                    AppCatalogs.allVoices.filter { it.gender == state.selectedGender }
                }
                val selectedVoiceLabel = genderVoices
                    .firstOrNull { it.id == state.selectedVoiceId }?.displayFa ?: state.selectedVoiceId
                FullWidthAccessibleSelector(
                    label = "صدای گوینده (آماده)",
                    selectedText = selectedVoiceLabel,
                    items = genderVoices,
                    itemLabel = { it.displayFa },
                    onSelect = { onSetVoiceId(it.id) }
                )

                AvadanSecondaryButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (state.isPreviewingVoice) onStopDirectRead() else onPreviewVoice()
                    },
                    enabled = !state.isBusy && !state.isDirectReading,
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

                // Model selector + compact Refresh button side by side
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "مدل TTS (کیفیت خروجی)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val selectedModelObj = state.availableModels.firstOrNull { it.id == state.selectedModelId }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FullWidthAccessibleSelector(
                            label = "",
                            selectedText = selectedModelObj?.let { "${it.displayName} — ${it.note.ifBlank { it.id }}" }
                                ?: state.selectedModelId,
                            items = state.availableModels,
                            itemLabel = { it.displayName },
                            itemSubtitle = { "${it.id} • ${it.note}" },
                            onSelect = { onSetModelId(it.id) },
                            modifier = Modifier.weight(1f)
                        )
                        AvadanSecondaryButton(
                            onClick = onRefreshModels,
                            enabled = !state.isBusy,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 52.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("به‌روزرسانی", maxLines = 1)
                        }
                    }
                }

                // Export format selector (M4A vs WAV)
                FullWidthAccessibleSelector(
                    label = "فرمت فایل",
                    selectedText = state.exportFormat.titleFa,
                    items = AudioExportFormat.entries,
                    itemLabel = { it.titleFa },
                    onSelect = onSetExportFormat
                )

                if (!state.a11y.focusMode) {
                    // Sample rate selector
                    val selectedRateLabel = sampleRateChoices
                        .firstOrNull { it.hz == state.sampleRateHz }?.labelFa
                        ?: "${state.sampleRateHz} Hz"
                    FullWidthAccessibleSelector(
                        label = "نرخ نمونه خروجی",
                        selectedText = selectedRateLabel,
                        items = sampleRateChoices,
                        itemLabel = { it.labelFa },
                        onSelect = { onSetSampleRate(it.hz) }
                    )

                    // Dual speaker expandable section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "دیالوگ دو گوینده (A: و B:)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        AvadanSecondaryButton(
                            onClick = onToggleDualSpeaker,
                            highlighted = state.dualSpeakerExpanded,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(if (state.dualSpeakerExpanded) "فعال ✓" else "فعال‌سازی")
                        }
                    }
                    if (state.dualSpeakerExpanded) {
                        val speakerALabel = AppCatalogs.allVoices
                            .firstOrNull { it.id == state.speakerAVoice }?.displayFa ?: state.speakerAVoice
                        val speakerBLabel = AppCatalogs.allVoices
                            .firstOrNull { it.id == state.speakerBVoice }?.displayFa ?: state.speakerBVoice
                        FullWidthAccessibleSelector(
                            label = "صدای گوینده الف (A)",
                            selectedText = speakerALabel,
                            items = AppCatalogs.allVoices,
                            itemLabel = { it.displayFa },
                            onSelect = { onSetSpeakerAVoice(it.id) }
                        )
                        FullWidthAccessibleSelector(
                            label = "صدای گوینده ب (B)",
                            selectedText = speakerBLabel,
                            items = AppCatalogs.allVoices,
                            itemLabel = { it.displayFa },
                            onSelect = { onSetSpeakerBVoice(it.id) }
                        )
                    }

                    // Saved profiles bar
                    HorizontalDivider(color = extra.cardBorder)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AvadanSecondaryButton(
                            onClick = { showSaveProfileDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ذخیره پروفایل فعلی")
                        }

                        state.savedProfiles.forEach { prof ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AvadanSecondaryButton(
                                    onClick = { onApplyProfile(prof) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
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
            }
        }

        // =========================================================================
        // SECTION 2 (MIDDLE): Speech Style & Tone (6 ready presets + free text)
        // =========================================================================
        if (!state.a11y.focusMode) {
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MovieFilter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            SectionHeading("استایل و لحن گفتار")
                        }
                        AvadanSecondaryButton(
                            onClick = onToggleToneExpanded,
                            highlighted = state.toneExpanded,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(if (state.toneExpanded) "فعال ✓" else "فعال‌سازی")
                        }
                    }
                    if (state.toneExpanded) {
                        Text(
                            text = "الگوهای آماده (با لمس هر الگو، دستور لحن پر می‌شود):",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppCatalogs.tonePresets.forEach { preset ->
                                val selected = state.toneStyle.trim() == preset.instructionFa.trim()
                                AvadanSecondaryButton(
                                    onClick = { onSetToneStyle(preset.instructionFa) },
                                    highlighted = selected,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(preset.titleFa)
                                }
                            }
                        }
                        OutlinedTextField(
                            value = state.toneStyle,
                            onValueChange = onSetToneStyle,
                            label = { Text("توصیف آزاد لحن و سبک خوانش") },
                            placeholder = {
                                Text(
                                    "مثلاً: آرام، شمرده و خبری با مکث‌های طبیعی...",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            },
                            minLines = 3,
                            maxLines = 5,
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
                }
            }
        }

        // =========================================================================
        // SECTION 3 (BOTTOM): Text Input, Tools, Emotions, Diacritics & Main Actions
        // =========================================================================
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(if (extra.isAccessibilityTheme) 1.5.dp else 1.dp, extra.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        SectionHeading("متن")
                    }
                    AvadanSecondaryButton(
                        onClick = onOpenDraftHistory,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تاریخچه (${state.draftHistory.size})")
                    }
                }

                // 2-Column Clean Dark Toolbar Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AvadanSecondaryButton(
                        onClick = onToggleTextDirection,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.textIsLtr) "راست‌به‌چپ" else "چپ‌به‌راست", maxLines = 1)
                    }
                    AvadanSecondaryButton(
                        onClick = onClearText,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("پاک کردن", maxLines = 1)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AvadanAiButton(
                        onClick = onInjectEmotionsAi,
                        enabled = !state.isBusy,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = extra.aiButtonContent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("درج احساسات با AI", maxLines = 1)
                    }
                    AvadanSecondaryButton(
                        onClick = {
                            val list = AppCatalogs.emotionIntensities
                            val next = list[(list.indexOf(state.emotionIntensity) + 1) % list.size]
                            onSetEmotionIntensity(next)
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("شدت: ${state.emotionIntensity}", maxLines = 1)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AvadanSecondaryButton(
                        onClick = { showEmotionPicker = true },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Mood, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("احساسات", maxLines = 1)
                    }
                    AvadanSecondaryButton(
                        onClick = onToggleSplitLongText,
                        highlighted = state.splitLongText,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.ContentCut, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.splitLongText) "تقسیم: روشن" else "تقسیم: خاموش", maxLines = 1)
                    }
                }

                // Diacritics compact row (اعراب)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "اعراب:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AvadanSecondaryButton(
                        onClick = { onAppendSnippet("َ") },
                        modifier = Modifier
                            .weight(1f)
                            .semantics { contentDescription = "درج فتحه" },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) { Text("َ  فتحه") }
                    AvadanSecondaryButton(
                        onClick = { onAppendSnippet("ِ") },
                        modifier = Modifier
                            .weight(1f)
                            .semantics { contentDescription = "درج کسره" },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) { Text("ِ  کسره") }
                    AvadanSecondaryButton(
                        onClick = { onAppendSnippet("ُ") },
                        modifier = Modifier
                            .weight(1f)
                            .semantics { contentDescription = "درج ضمه" },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) { Text("ُ  ضمه") }
                }

                // Dark inset text field (capped at 7 lines so outer scrolling stays smooth)
                val textDir = if (state.textIsLtr) LayoutDirection.Ltr else LayoutDirection.Rtl
                CompositionLocalProvider(LocalLayoutDirection provides textDir) {
                    OutlinedTextField(
                        value = state.text,
                        onValueChange = onUpdateText,
                        placeholder = {
                            Text(
                                "متنی که می‌خواهی به صوت تبدیل شود را بنویس یا از برنامه دیگری به اشتراک بگذار...",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                            )
                        },
                        minLines = 4,
                        maxLines = 7,
                        textStyle = MaterialTheme.typography.bodyLarge,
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

                // Primary Two-Mode Actions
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
                            .defaultMinSize(minHeight = 56.dp)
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

                    AvadanSecondaryButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onGenerateAndSave()
                        },
                        enabled = !state.isBusy && !state.isDirectReading,
                        highlighted = true,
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
                            Text("تولید فایل و ذخیره در کتابخانه (${state.exportFormat.extension.uppercase()})")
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
    }

    if (showEmotionPicker) {
        ModalBottomSheet(
            onDismissRequest = { showEmotionPicker = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeading("درج برچسب احساسی در متن")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppCatalogs.emotionTags.forEach { (snippet, desc) ->
                        AvadanSecondaryButton(
                            onClick = {
                                onAppendSnippet(snippet)
                                showEmotionPicker = false
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.semantics { contentDescription = "$snippet: $desc" }
                        ) { Text(snippet) }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showSaveProfileDialog) {
        AlertDialog(
            onDismissRequest = { showSaveProfileDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("ذخیره پروفایل صدا") },
            text = {
                OutlinedTextField(
                    value = profileNameInput,
                    onValueChange = { profileNameInput = it },
                    label = { Text("نام پروفایل (مثلاً: پادکست فارسی)") },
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
                AvadanSecondaryButton(onClick = { showSaveProfileDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}
