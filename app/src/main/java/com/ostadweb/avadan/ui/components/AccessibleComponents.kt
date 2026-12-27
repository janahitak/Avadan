package com.ostadweb.avadan.ui.components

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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ostadweb.avadan.data.A11ySettings
import com.ostadweb.avadan.player.PlayerState
import com.ostadweb.avadan.ui.theme.LocalAvadanColors
import kotlin.math.roundToInt

@Composable
fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .padding(vertical = 4.dp)
            .semantics { heading() }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AvadanA11yBar(
    settings: A11ySettings,
    onDecreaseFont: () -> Unit,
    onIncreaseFont: () -> Unit,
    onCycleTheme: () -> Unit,
    onToggleSpacing: () -> Unit,
    onToggleFocusMode: () -> Unit
) {
    val extra = LocalAvadanColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(2.dp, extra.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "نوار دسترس‌پذیری (${(settings.fontScale * 100).roundToInt()}٪ • ${settings.themeMode.titleFa})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDecreaseFont,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                        .semantics { contentDescription = "کوچک کردن اندازه فونت" }
                ) { Text("A-") }

                OutlinedButton(
                    onClick = onIncreaseFont,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                        .semantics { contentDescription = "بزرگ کردن اندازه فونت تا ۲۰۰ درصد" }
                ) { Text("A+") }

                OutlinedButton(
                    onClick = onCycleTheme,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .semantics { contentDescription = "تغییر تم کنتراست بالا" }
                ) {
                    Icon(Icons.Default.Contrast, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("تم")
                }

                OutlinedButton(
                    onClick = onToggleSpacing,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .semantics { contentDescription = "تغییر فاصله خطوط" }
                ) {
                    Text(if (settings.extraLineSpacing) "فاصله خطوط: زیاد" else "فاصله خطوط: عادی")
                }

                OutlinedButton(
                    onClick = onToggleFocusMode,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .semantics { contentDescription = "تغییر حالت تمرکز" }
                ) {
                    Text(if (settings.focusMode) "حالت تمرکز: روشن" else "حالت تمرکز: خاموش")
                }
            }
        }
    }
}

/**
 * Full-width accessible selector that opens a spacious bottom sheet,
 * preventing any text truncation (like 'emini 3.8') even at 200% font scale.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> FullWidthAccessibleSelector(
    label: String,
    selectedText: String,
    items: List<T>,
    itemLabel: (T) -> String,
    itemSubtitle: ((T) -> String)? = null,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    val extra = LocalAvadanColors.current

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(2.dp, extra.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .clickable { open = true }
                .semantics { contentDescription = "$label: $selectedText. برای تغییر ضربه بزنید" }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selectedText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    if (open) {
        ModalBottomSheet(
            onDismissRequest = { open = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                ) {
                    items(items) { item ->
                        val title = itemLabel(item)
                        val sub = itemSubtitle?.invoke(item).orEmpty()
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, extra.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp)
                                .clickable {
                                    onSelect(item)
                                    open = false
                                }
                                .semantics(mergeDescendants = true) {}
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (sub.isNotBlank()) {
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccessibleAudioPlayerCard(
    playerState: PlayerState,
    onTogglePlay: () -> Unit,
    onSeekBack5s: () -> Unit,
    onSeekForward5s: () -> Unit,
    onSeekTo: (Int) -> Unit,
    onCycleSpeed: () -> Unit,
    onSaveDownloads: () -> Unit,
    onShare: () -> Unit
) {
    val extra = LocalAvadanColors.current
    if (playerState.loadedFile == null) return

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeading("پخش‌کننده صوتی آوادان")
            Text(
                text = "${formatMs(playerState.positionMs)} از ${formatMs(playerState.durationMs)} • سرعت ${playerState.speed}x",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Slider(
                value = playerState.positionMs.toFloat(),
                onValueChange = { onSeekTo(it.toInt()) },
                valueRange = 0f..playerState.durationMs.coerceAtLeast(1).toFloat(),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "نوار پیشرفت پخش صدا" }
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onTogglePlay,
                    modifier = Modifier.defaultMinSize(minWidth = 120.dp, minHeight = 56.dp)
                ) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (playerState.isPlaying) "توقف" else "پخش")
                }

                OutlinedButton(
                    onClick = onSeekBack5s,
                    modifier = Modifier.defaultMinSize(minWidth = 96.dp, minHeight = 56.dp)
                ) { Text("۵- ثانیه") }

                OutlinedButton(
                    onClick = onSeekForward5s,
                    modifier = Modifier.defaultMinSize(minWidth = 96.dp, minHeight = 56.dp)
                ) { Text("۵+ ثانیه") }

                OutlinedButton(
                    onClick = onCycleSpeed,
                    modifier = Modifier.defaultMinSize(minWidth = 96.dp, minHeight = 56.dp)
                ) { Text("سرعت ${playerState.speed}x") }
            }

            HorizontalDivider(color = extra.cardBorder)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSaveDownloads,
                    modifier = Modifier.defaultMinSize(minWidth = 140.dp, minHeight = 52.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("ذخیره در Downloads")
                }
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.defaultMinSize(minWidth = 140.dp, minHeight = 52.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("اشتراک‌گذاری")
                }
            }
        }
    }
}

private fun formatMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%02d:%02d".format(min, sec)
}
