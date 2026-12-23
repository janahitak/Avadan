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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ostadweb.avadan.data.A11ySettings
import com.ostadweb.avadan.data.AppThemeMode
import com.ostadweb.avadan.ui.components.SectionHeading
import com.ostadweb.avadan.ui.theme.LocalAvadanColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickA11ySheet(
    settings: A11ySettings,
    onDismiss: () -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onDecreaseFont: () -> Unit,
    onIncreaseFont: () -> Unit,
    onToggleSpacing: () -> Unit,
    onToggleFocusMode: () -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenFeedback: () -> Unit
) {
    val extra = LocalAvadanColors.current
    val haptic = LocalHapticFeedback.current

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
                SectionHeading("ظاهر و دسترس‌پذیری")
                Text(
                    text = "تم مناسب چشم خود را انتخاب کنید؛ تم‌های دسترس‌پذیری از دکمه‌های تیره با نوشته سفید پرکنتراست استفاده می‌کنند تا خیرگی نداشته باشند.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Theme picker
            items(AppThemeMode.entries, key = { it.name }) { mode ->
                val selected = settings.themeMode == mode
                Surface(
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) extra.buttonBorder else extra.cardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .clickable(role = Role.RadioButton) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTheme(mode)
                        }
                        .semantics(mergeDescendants = true) {
                            contentDescription = "${mode.titleFa}. ${if (selected) "انتخاب شده" else "انتخاب نشده"}. ${mode.subtitleFa}"
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.titleFa,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = mode.subtitleFa,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                HorizontalDivider(color = extra.cardBorder)
                Spacer(Modifier.height(4.dp))
                SectionHeading("اندازه متن و خوانایی (${(settings.fontScale * 100).roundToInt()}٪)")
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDecreaseFont()
                        },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 72.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "کوچک کردن اندازه فونت" }
                    ) {
                        Icon(Icons.Default.TextDecrease, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("A-")
                    }

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onIncreaseFont()
                        },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 72.dp, minHeight = 48.dp)
                            .semantics { contentDescription = "بزرگ کردن اندازه فونت تا ۲۰۰ درصد" }
                    ) {
                        Icon(Icons.Default.TextIncrease, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("A+")
                    }

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleSpacing()
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.FormatLineSpacing, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (settings.extraLineSpacing) "فاصله خطوط: زیاد" else "فاصله خطوط: عادی")
                    }

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleFocusMode()
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.CenterFocusStrong, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (settings.focusMode) "حالت تمرکز: روشن" else "حالت تمرکز: خاموش")
                    }
                }
            }

            item {
                HorizontalDivider(color = extra.cardBorder)
                Spacer(Modifier.height(4.dp))
                SectionHeading("راهنما و ارتباط با ما")
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenTutorial,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.PlayCircle, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("ویدیوی آموزش")
                    }
                    OutlinedButton(
                        onClick = onOpenFeedback,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Email, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("گزارش خطا / پیشنهاد")
                    }
                }
            }
        }
    }
}
