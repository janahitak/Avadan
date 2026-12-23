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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ostadweb.avadan.data.AudioLibraryItem
import com.ostadweb.avadan.player.PlayerState
import com.ostadweb.avadan.ui.components.AccessibleAudioPlayerCard
import com.ostadweb.avadan.ui.components.AvadanPrimaryButton
import com.ostadweb.avadan.ui.components.SectionHeading
import com.ostadweb.avadan.ui.theme.LocalAvadanColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioLibraryTab(
    items: List<AudioLibraryItem>,
    playerState: PlayerState,
    onPlayItem: (AudioLibraryItem) -> Unit,
    onRenameItem: (id: String, newTitle: String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onSaveItemToDownloads: (AudioLibraryItem) -> Unit,
    onShareItem: (AudioLibraryItem) -> Unit,
    onTogglePlay: () -> Unit,
    onSeekBack5s: () -> Unit,
    onSeekForward5s: () -> Unit,
    onSeekTo: (Int) -> Unit,
    onCycleSpeed: () -> Unit,
    onSaveActiveToDownloads: () -> Unit,
    onShareActive: () -> Unit
) {
    val extra = LocalAvadanColors.current
    var renamingItem by remember { mutableStateOf<AudioLibraryItem?>(null) }
    var renameInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AccessibleAudioPlayerCard(
            playerState = playerState,
            onTogglePlay = onTogglePlay,
            onSeekBack5s = onSeekBack5s,
            onSeekForward5s = onSeekForward5s,
            onSeekTo = onSeekTo,
            onCycleSpeed = onCycleSpeed,
            onSaveDownloads = onSaveActiveToDownloads,
            onShare = onShareActive
        )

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
                SectionHeading("کتابخانه صوتی آوادان (${items.size})")
                if (items.isEmpty()) {
                    Text(
                        text = "هنوز فایل صوتی ذخیره نشده است. در تب «تولید گفتار» گزینه «تولید و ذخیره در کتابخانه» را بزنید تا فایل‌ها اینجا نگهداری شوند.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    items.forEach { item ->
                        val isCurrentlyLoaded = playerState.loadedFile?.name == item.fileName
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (isCurrentlyLoaded) 2.dp else 1.dp,
                                color = if (isCurrentlyLoaded) extra.buttonBorder else extra.cardBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = item.format.extension.uppercase(Locale.US),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (item.textPreview.isNotBlank()) {
                                    Text(
                                        text = item.textPreview,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Text(
                                    text = "گوینده: ${item.voiceLabel} • ${formatSizeKb(item.sizeBytes)} • ${formatDateShort(item.createdAtMs)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AvadanPrimaryButton(
                                        onClick = { onPlayItem(item) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("پخش")
                                    }

                                    OutlinedButton(
                                        onClick = { onShareItem(item) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("اشتراک")
                                    }

                                    OutlinedButton(
                                        onClick = { onSaveItemToDownloads(item) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Downloads")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            renamingItem = item
                                            renameInput = item.title
                                        },
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .semantics { contentDescription = "تغییر نام ${item.title}" }
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null)
                                    }

                                    OutlinedButton(
                                        onClick = { onDeleteItem(item.id) },
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .semantics { contentDescription = "حذف ${item.title}" }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = extra.danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val targetRename = renamingItem
    if (targetRename != null) {
        AlertDialog(
            onDismissRequest = { renamingItem = null },
            title = { Text("تغییر نام فایل صوتی") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    label = { Text("عنوان جدید") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                AvadanPrimaryButton(
                    onClick = {
                        onRenameItem(targetRename.id, renameInput)
                        renamingItem = null
                    }
                ) { Text("ذخیره") }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { renamingItem = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("انصراف") }
            }
        )
    }
}

private fun formatSizeKb(bytes: Long): String {
    if (bytes <= 0L) return "۰ KB"
    val kb = bytes / 1024.0
    return if (kb >= 1024.0) "%.1f MB".format(kb / 1024.0) else "${kb.toInt().coerceAtLeast(1)} KB"
}

private fun formatDateShort(ms: Long): String =
    SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date(ms))
