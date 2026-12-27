package com.ostadweb.avadan.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ostadweb.avadan.data.AppCatalogs
import com.ostadweb.avadan.data.ChatMessage
import com.ostadweb.avadan.data.ChatRole
import com.ostadweb.avadan.ui.AvadanUiState
import com.ostadweb.avadan.ui.components.AvadanPrimaryButton
import com.ostadweb.avadan.ui.components.AvadanSecondaryButton
import com.ostadweb.avadan.ui.components.FullWidthAccessibleSelector
import com.ostadweb.avadan.ui.components.SectionHeading
import com.ostadweb.avadan.ui.theme.LocalAvadanColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatTab(
    state: AvadanUiState,
    healthyKeyCount: Int,
    onSelectChatModel: (String) -> Unit,
    onUpdateInput: (String) -> Unit,
    onSendMessage: () -> Unit,
    onStopStreaming: () -> Unit,
    onNewChat: () -> Unit,
    onReadMessageAloud: (ChatMessage) -> Unit,
    onStopReadAloud: () -> Unit,
    onToggleVoiceRecording: () -> Unit,
    onCancelVoiceRecording: () -> Unit,
    onLaunchSystemSpeechFallback: () -> Unit,
    onOpenApiKeys: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalAvadanColors.current
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    val lastMsgLength = state.chatMessages.lastOrNull()?.text?.length ?: 0
    LaunchedEffect(state.chatMessages.size, lastMsgLength) {
        if (state.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.chatMessages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top compact chat header: Model selector + New Chat button
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(if (extra.isAccessibilityTheme) 1.5.dp else 1.dp, extra.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val activeModel = AppCatalogs.defaultChatModels
                    .firstOrNull { it.id == state.selectedChatModelId }
                FullWidthAccessibleSelector(
                    label = "",
                    selectedText = activeModel?.displayName ?: state.selectedChatModelId,
                    items = AppCatalogs.defaultChatModels,
                    itemLabel = { it.displayName },
                    itemSubtitle = { it.note },
                    onSelect = { onSelectChatModel(it.id) },
                    modifier = Modifier.weight(1f)
                )
                AvadanSecondaryButton(
                    onClick = onNewChat,
                    enabled = state.chatMessages.isNotEmpty() && !state.isChatStreaming,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 52.dp)
                        .semantics { contentDescription = "شروع گفت‌وگوی جدید" }
                ) {
                    Icon(Icons.Default.AddComment, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("جدید", maxLines = 1)
                }
            }
        }

        // Empty API key amber banner matching tools.skillvid.com/voice/
        if (healthyKeyCount == 0) {
            Surface(
                color = extra.bannerWarningContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, extra.bannerWarningBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "برای گفت‌وگو با جمینای حداقل یک کلید API فعال ثبت کنید.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extra.bannerWarningContent,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    AvadanPrimaryButton(
                        onClick = onOpenApiKeys,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) { Text("ورود کلید") }
                }
            }
        }

        // Messages area
        if (state.chatMessages.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(if (extra.isAccessibilityTheme) 1.5.dp else 1.dp, extra.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            SectionHeading("سلام! چطور کمکت کنم؟")
                        }
                        Text(
                            text = "با مدل‌های رایگان Gemini به‌صورت زنده گفت‌وگو کن، پیام صوتی فارسی بفرست و هر پاسخ را با یک لمس با صدای انتخابی آوادان بشنو.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val prompts = listOf(
                                "یک متن کوتاه تبلیغاتی برای پادکست بنویس",
                                "خلاصه خبرهای مهم فناوری امروز چیه؟",
                                "یک داستان کوتاه آرامش‌بخش برای شب تعریف کن"
                            )
                            prompts.forEach { sample ->
                                AvadanSecondaryButton(
                                    onClick = { onUpdateInput(sample) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(sample, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(state.chatMessages, key = { it.id }) { msg ->
                    val isReadingThis = state.readingChatMessageId == msg.id && state.isDirectReading
                    ChatMessageBubble(
                        message = msg,
                        isReadingThis = isReadingThis,
                        onReadAloud = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (isReadingThis) onStopReadAloud() else onReadMessageAloud(msg)
                        },
                        onCopy = {
                            clipboard.setText(AnnotatedString(msg.text))
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    )
                }
            }
        }

        // Voice recording / transcribing live banner
        if (state.isRecordingVoice || state.isTranscribingVoice) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, extra.accentBorder),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (state.isTranscribingVoice) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "در حال تبدیل گفتار به متن با جمینای...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.FiberManualRecord,
                                contentDescription = null,
                                tint = extra.danger,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "در حال ضبط صدا (${state.recordingElapsedSec} ثانیه)...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    if (state.isRecordingVoice) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AvadanSecondaryButton(
                                onClick = onCancelVoiceRecording,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("لغو", color = extra.danger) }
                            AvadanPrimaryButton(
                                onClick = onToggleVoiceRecording,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) { Text("تبدیل به متن") }
                        }
                    }
                }
            }
        }

        // Bottom Gemini-style input composer
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(if (extra.isAccessibilityTheme) 1.5.dp else 1.dp, extra.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.chatInput,
                        onValueChange = onUpdateInput,
                        placeholder = {
                            Text(
                                "از جمینای بپرس...",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                            )
                        },
                        minLines = 1,
                        maxLines = 4,
                        textStyle = MaterialTheme.typography.bodyLarge,
                        shape = RoundedCornerShape(14.dp),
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

                    // Microphone button (Gemini multimodal audio recording)
                    AvadanSecondaryButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleVoiceRecording()
                        },
                        enabled = !state.isTranscribingVoice && !state.isChatStreaming,
                        highlighted = state.isRecordingVoice,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .size(52.dp)
                            .semantics {
                                contentDescription = if (state.isRecordingVoice) {
                                    "توقف ضبط و تبدیل گفتار به متن با جمینای"
                                } else {
                                    "ضبط صدای فارسی برای تبدیل به متن با جمینای"
                                }
                            }
                    ) {
                        Icon(
                            imageVector = if (state.isRecordingVoice) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = null,
                            tint = if (state.isRecordingVoice) extra.danger else extra.secondaryButtonContent
                        )
                    }

                    // Send or Stop streaming button
                    AvadanPrimaryButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (state.isChatStreaming) onStopStreaming() else onSendMessage()
                        },
                        enabled = state.isChatStreaming || (state.chatInput.isNotBlank() && !state.isRecordingVoice && !state.isTranscribingVoice),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .size(52.dp)
                            .semantics {
                                contentDescription = if (state.isChatStreaming) "توقف تولید پاسخ" else "ارسال پیام"
                            }
                    ) {
                        Icon(
                            imageVector = if (state.isChatStreaming) Icons.Default.Stop else Icons.AutoMirrored.Filled.Send,
                            contentDescription = null
                        )
                    }
                }

                // Compact row for system SpeechRecognizer fallback
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "میکروفون: تبدیل صوت به متن با Gemini AI",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = onLaunchSystemSpeechFallback,
                        enabled = !state.isRecordingVoice && !state.isTranscribingVoice,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardVoice,
                            contentDescription = null,
                            tint = extra.primaryLink,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "تشخیص گفتار سیستم",
                            style = MaterialTheme.typography.labelMedium,
                            color = extra.primaryLink
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isReadingThis: Boolean,
    onReadAloud: () -> Unit,
    onCopy: () -> Unit
) {
    val extra = LocalAvadanColors.current
    val isUser = message.role == ChatRole.USER

    val containerColor = when {
        message.isError -> MaterialTheme.colorScheme.surfaceContainerHigh
        isUser -> extra.secondaryButtonContainer
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val borderColor = when {
        message.isError -> extra.danger
        isUser -> extra.accentBorder
        else -> extra.cardBorder
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 6.dp else 18.dp,
                bottomEnd = if (isUser) 18.dp else 6.dp
            ),
            border = BorderStroke(if (extra.isAccessibilityTheme || message.isError) 1.5.dp else 1.dp, borderColor),
            modifier = Modifier.fillMaxWidth(if (isUser) 0.88f else 0.96f)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isUser) Icons.Default.Person else Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = if (message.isError) extra.danger else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isUser) "شما" else "جمینای",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (message.isError) extra.danger else MaterialTheme.colorScheme.primary
                    )
                    if (message.isStreaming) {
                        Spacer(Modifier.width(4.dp))
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Text(
                    text = message.text.ifBlank { if (message.isStreaming) "در حال نوشتن..." else "" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (message.isError) extra.danger else MaterialTheme.colorScheme.onSurface
                )

                // Action buttons for completed Gemini responses
                if (!isUser && !message.isStreaming && !message.isError && message.text.isNotBlank()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AvadanSecondaryButton(
                            onClick = onReadAloud,
                            highlighted = isReadingThis,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (isReadingThis) Icons.Default.Stop else Icons.Default.RecordVoiceOver,
                                contentDescription = null,
                                tint = if (isReadingThis) extra.danger else extra.secondaryButtonContent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isReadingThis) "توقف خوانش" else "خوانش فوری",
                                color = if (isReadingThis) extra.danger else extra.secondaryButtonContent
                            )
                        }
                        AvadanSecondaryButton(
                            onClick = onCopy,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.semantics { contentDescription = "کپی متن پاسخ" }
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("کپی")
                        }
                    }
                }
            }
        }
    }
}
