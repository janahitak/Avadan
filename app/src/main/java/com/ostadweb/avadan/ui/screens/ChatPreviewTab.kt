package com.ostadweb.avadan.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ostadweb.avadan.ui.components.SectionHeading
import com.ostadweb.avadan.ui.theme.LocalAvadanColors

@Composable
fun ChatPreviewTab(
    healthyKeyCount: Int,
    onOpenApiKeys: () -> Unit
) {
    val extra = LocalAvadanColors.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Header & Coming Soon Card
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(if (extra.isAccessibilityTheme) 1.5.dp else 1.dp, extra.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Forum,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "چت هوشمند جمینای در آوادان",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, extra.buttonBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "پیش‌نمایش • به‌زودی در نسخه بعدی فعال می‌شود",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Text(
                    text = "به‌زودی می‌توانید مستقیماً در همین بخش با مدل‌های متنی Gemini و با استفاده از همان کلیدهای Google AI Studio خود گفت‌وگو کنید و هر پاسخ را با یک لمس به‌صورت صوتی بشنوید.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Planned features card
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
                SectionHeading("امکانات در دست ساخت برای بخش چت")

                PlannedFeatureRow(
                    icon = Icons.Default.Key,
                    title = "اتصال به مخزن کلیدهای فعلی ($healthyKeyCount کلید آماده)",
                    subtitle = "چرخش خودکار بین کلیدهای AI Studio بدون نیاز به تنظیم جداگانه"
                )
                PlannedFeatureRow(
                    icon = Icons.Default.RecordVoiceOver,
                    title = "خوانش فوری پاسخ‌ها با یک لمس",
                    subtitle = "شنیدن هر پاسخ جمینای با صدای فارسی دلخواه و بدون ذخیره فایل"
                )
                PlannedFeatureRow(
                    icon = Icons.Default.Visibility,
                    title = "طراحی اختصاصی برای کاربران کم‌بینا",
                    subtitle = "هماهنگ با تم کم‌خیرگی، AMOLED، فونت وزیرمتن و بزرگ‌نمایی تا ۲۰۰٪"
                )

                if (healthyKeyCount == 0) {
                    OutlinedButton(
                        onClick = onOpenApiKeys,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("آماده‌سازی کلید API از همین حالا")
                    }
                }
            }
        }

        // Disabled preview composer
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, extra.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = "",
                    onValueChange = {},
                    enabled = false,
                    label = { Text("پیام شما به جمینای (در نسخه بعدی فعال می‌شود)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp)
                ) {
                    Icon(Icons.Default.Send, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("ارسال پیام (فعلاً غیرفعال)")
                }
            }
        }
    }
}

@Composable
private fun PlannedFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 2.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
