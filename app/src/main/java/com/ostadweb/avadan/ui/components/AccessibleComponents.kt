package com.ostadweb.avadan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ostadweb.avadan.player.PlayerState
import com.ostadweb.avadan.ui.theme.LocalAvadanColors

@Composable
fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .padding(vertical = 2.dp)
            .semantics { heading() }
    )
}

@Composable
fun AvadanPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val extra = LocalAvadanColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        border = if (extra.isAccessibilityTheme) BorderStroke(1.5.dp, extra.buttonBorder) else null,
        colors = ButtonDefaults.buttonColors(
            containerColor = extra.primaryButtonContainer,
            contentColor = extra.primaryButtonContent,
            disabledContainerColor = extra.primaryButtonContainer.copy(alpha = 0.45f),
            disabledContentColor = extra.primaryButtonContent.copy(alpha = 0.7f)
        ),
        contentPadding = contentPadding,
        modifier = modifier.defaultMinSize(minHeight = 50.dp),
        content = content
    )
}

/**
 * Ghost / secondary button matching tools.skillvid.com/voice/ (.btn.ghost: #171D2B + crisp text).
 */
@Composable
fun AvadanSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    highlighted: Boolean = false,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val extra = LocalAvadanColors.current
    val borderColor = if (highlighted) extra.accentBorder else extra.buttonBorder
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(if (highlighted || extra.isAccessibilityTheme) 1.5.dp else 1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = extra.secondaryButtonContainer,
            contentColor = extra.secondaryButtonContent,
            disabledContainerColor = extra.secondaryButtonContainer.copy(alpha = 0.5f),
            disabledContentColor = extra.secondaryButtonContent.copy(alpha = 0.5f)
        ),
        contentPadding = contentPadding,
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
        content = content
    )
}

/**
 * Translucent violet AI action button matching tools.skillvid.com/voice/ (.btn.ai).
 */
@Composable
fun AvadanAiButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val extra = LocalAvadanColors.current
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, extra.aiButtonBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = extra.aiButtonContainer,
            contentColor = extra.aiButtonContent,
            disabledContainerColor = extra.aiButtonContainer.copy(alpha = 0.45f),
            disabledContentColor = extra.aiButtonContent.copy(alpha = 0.5f)
        ),
        contentPadding = contentPadding,
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
        content = content
    )
}

/**
 * Clean 2-option segmented toggle matching .app-tabs on tools.skillvid.com/voice/ (#0E1119 track + violet active pill).
 */
@Composable
fun AvadanSegmentedToggle(
    firstLabel: String,
    secondLabel: String,
    firstSelected: Boolean,
    onSelectFirst: () -> Unit,
    onSelectSecond: () -> Unit,
    modifier: Modifier = Modifier,
    firstIcon: ImageVector? = null,
    secondIcon: ImageVector? = null
) {
    val extra = LocalAvadanColors.current
    Surface(
        color = extra.inputContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (extra.isAccessibilityTheme) 1.5.dp else 1.dp, extra.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SegmentPillItem(
                label = firstLabel,
                icon = firstIcon,
                isSelected = firstSelected,
                onClick = onSelectFirst,
                modifier = Modifier.weight(1f)
            )
            SegmentPillItem(
                label = secondLabel,
                icon = secondIcon,
                isSelected = !firstSelected,
                onClick = onSelectSecond,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SegmentPillItem(
    label: String,
    icon: ImageVector?,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalAvadanColors.current
    val bgColor = if (isSelected) extra.primaryButtonContainer else Color.Transparent
    val fgColor = if (isSelected) extra.primaryButtonContent else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(10.dp),
        border = if (isSelected && extra.isAccessibilityTheme) BorderStroke(1.dp, extra.buttonBorder) else null,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics(mergeDescendants = true) { selected = isSelected }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Full-width accessible selector styled like --bg-soft (#0E1119) select boxes on tools.skillvid.com/voice/,
 * opening a spacious bottom sheet to prevent text truncation at 200% font scale.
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
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            color = extra.inputContainer,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(if (extra.isAccessibilityTheme) 1.5.dp else 1.dp, extra.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .clickable(onClickLabel = "تغییر $label") { open = true }
                .semantics { contentDescription = "$label: $selectedText" }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selectedText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                SectionHeading(label.ifBlank { "انتخاب گزینه" }, modifier = Modifier.padding(bottom = 12.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                ) {
                    itemsIndexed(
                        items = items,
                        key = { index, item -> "${index}_${itemLabel(item)}" }
                    ) { _, item ->
                        val title = itemLabel(item)
                        val sub = itemSubtitle?.invoke(item).orEmpty()
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, extra.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 54.dp)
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

@Composable
fun DirectPlaybackBanner(
    label: String,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalAvadanColors.current
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, extra.accentBorder),
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = label.ifBlank { "در حال خوانش فوری (بدون ذخیره فایل)..." },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = onStop,
                border = BorderStroke(1.5.dp, extra.danger),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.Stop, contentDescription = null, tint = extra.danger)
                Spacer(Modifier.width(4.dp))
                Text("توقف", color = extra.danger)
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
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (extra.isAccessibilityTheme) 2.dp else 1.dp, extra.accentBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SectionHeading(
                    text = playerState.loadedTitle.ifBlank { "پخش‌کننده صوتی آوادان" },
                    modifier = Modifier.weight(1f)
                )
                if (playerState.isPreparing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp
                    )
                }
            }
            Text(
                text = "${formatMs(playerState.positionMs)} از ${formatMs(playerState.durationMs)} • سرعت ${playerState.speed}x",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AvadanPrimaryButton(
                    onClick = onTogglePlay,
                    enabled = !playerState.isPreparing,
                    modifier = Modifier.defaultMinSize(minWidth = 112.dp, minHeight = 52.dp)
                ) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (playerState.isPlaying) "توقف" else "پخش")
                }

                AvadanSecondaryButton(
                    onClick = onSeekBack5s,
                    modifier = Modifier.defaultMinSize(minWidth = 88.dp, minHeight = 52.dp)
                ) { Text("۵- ثانیه") }

                AvadanSecondaryButton(
                    onClick = onSeekForward5s,
                    modifier = Modifier.defaultMinSize(minWidth = 88.dp, minHeight = 52.dp)
                ) { Text("۵+ ثانیه") }

                AvadanSecondaryButton(
                    onClick = onCycleSpeed,
                    modifier = Modifier.defaultMinSize(minWidth = 88.dp, minHeight = 52.dp)
                ) { Text("${playerState.speed}x") }
            }

            HorizontalDivider(color = extra.cardBorder)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AvadanPrimaryButton(
                    onClick = onSaveDownloads,
                    modifier = Modifier.defaultMinSize(minWidth = 140.dp, minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("ذخیره در Downloads")
                }
                AvadanSecondaryButton(
                    onClick = onShare,
                    modifier = Modifier.defaultMinSize(minWidth = 132.dp, minHeight = 48.dp)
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
