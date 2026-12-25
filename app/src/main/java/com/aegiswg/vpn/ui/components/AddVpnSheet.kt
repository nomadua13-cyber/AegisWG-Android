package com.aegiswg.vpn.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aegiswg.vpn.ui.theme.AegisColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddVpnSheet(
    onDismiss: () -> Unit,
    onImportConf: () -> Unit,
    onScanQr: () -> Unit,
    onImportQrGallery: () -> Unit,
    onImportFromClipboard: (String) -> Unit,
    onImportUrl: () -> Unit,
    onAddManual: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AegisColors.Surface,
        contentColor = AegisColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Добавить VPN",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = AegisColors.TextPrimary
            )
            Text(
                text = "Выберите самый удобный способ — лучше всего готовый файл .conf или QR-код.",
                style = MaterialTheme.typography.bodySmall,
                color = AegisColors.TextSecondary
            )

            Spacer(modifier = Modifier.height(2.dp))

            PrimaryMethodCard(
                icon = Icons.Rounded.FileOpen,
                iconBg = AegisColors.EmeraldDim,
                iconTint = AegisColors.Emerald,
                title = "Выбрать файл .conf",
                subtitle = "Рекомендуемый способ — всё подставится само",
                onClick = {
                    onDismiss()
                    onImportConf()
                }
            )

            PrimaryMethodCard(
                icon = Icons.Rounded.QrCodeScanner,
                iconBg = AegisColors.IndigoDim,
                iconTint = AegisColors.Indigo,
                title = "Сканировать QR-код",
                subtitle = "Наведите камеру на QR от сервера или провайдера",
                onClick = {
                    onDismiss()
                    onScanQr()
                }
            )

            PrimaryMethodCard(
                icon = Icons.Rounded.ContentPaste,
                iconBg = AegisColors.AmberDim,
                iconTint = AegisColors.Amber,
                title = "Вставить из буфера",
                subtitle = "Автоматически распознает текст .conf или ссылку",
                onClick = {
                    val text = clipboard.getText()?.text?.trim().orEmpty()
                    onDismiss()
                    onImportFromClipboard(text)
                }
            )

            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SecondaryChip(
                    icon = Icons.Rounded.Image,
                    label = "QR фото",
                    onClick = {
                        onDismiss()
                        onImportQrGallery()
                    },
                    modifier = Modifier.weight(1f)
                )
                SecondaryChip(
                    icon = Icons.Rounded.Link,
                    label = "Ссылка",
                    onClick = {
                        onDismiss()
                        onImportUrl()
                    },
                    modifier = Modifier.weight(1f)
                )
                SecondaryChip(
                    icon = Icons.Rounded.EditNote,
                    label = "Вручную",
                    onClick = {
                        onDismiss()
                        onAddManual()
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = AegisColors.Border)
            Text(
                text = "Нет конфига? Официальные сайты:",
                style = MaterialTheme.typography.labelMedium,
                color = AegisColors.TextMuted,
                modifier = Modifier.padding(top = 4.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TextButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://account.protonvpn.com/login"))
                            )
                        }
                    }
                ) {
                    Text("Proton VPN (Free)", color = AegisColors.Emerald)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = AegisColors.Emerald,
                        modifier = Modifier.size(14.dp)
                    )
                }
                TextButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://mullvad.net/account/wireguard-config/"))
                            )
                        }
                    }
                ) {
                    Text("Mullvad", color = AegisColors.Indigo)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = AegisColors.Indigo,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PrimaryMethodCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AegisColors.SurfaceElevated)
            .border(1.dp, AegisColors.Border, shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = AegisColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AegisColors.TextSecondary
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = AegisColors.TextMuted
        )
    }
}

@Composable
private fun SecondaryChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(shape)
            .background(AegisColors.SurfaceElevated)
            .border(1.dp, AegisColors.Border, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = AegisColors.TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = AegisColors.TextPrimary,
            maxLines = 1
        )
    }
}
