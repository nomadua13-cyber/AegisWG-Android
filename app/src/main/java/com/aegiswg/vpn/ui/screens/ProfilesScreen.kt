package com.aegiswg.vpn.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aegiswg.vpn.data.ConfigParser
import com.aegiswg.vpn.data.TunnelProfile
import com.aegiswg.vpn.data.TunnelStatus
import com.aegiswg.vpn.ui.MainUiState
import com.aegiswg.vpn.ui.theme.AegisColors

@Composable
fun ProfilesScreen(
    state: MainUiState,
    onImportConf: () -> Unit,
    onImportUrl: () -> Unit,
    onScanQr: () -> Unit,
    onImportQrGallery: () -> Unit,
    onAddManual: () -> Unit,
    onSelectProfile: (TunnelProfile) -> Unit,
    onConnectProfile: (TunnelProfile) -> Unit,
    onEditProfile: (TunnelProfile) -> Unit,
    onExportProfile: (TunnelProfile) -> Unit,
    onDeleteProfile: (TunnelProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<TunnelProfile?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = "Профили WireGuard",
            style = MaterialTheme.typography.headlineMedium,
            color = AegisColors.TextPrimary
        )
        Text(
            text = "Импортируйте конфиги или управляйте подключениями",
            style = MaterialTheme.typography.bodySmall,
            color = AegisColors.TextSecondary
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Import actions grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ImportActionTile(Icons.Rounded.FileOpen, ".conf", onImportConf, Modifier.weight(1f))
                ImportActionTile(Icons.Rounded.Link, "Ссылка", onImportUrl, Modifier.weight(1f))
                ImportActionTile(Icons.Rounded.QrCodeScanner, "Камера", onScanQr, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ImportActionTile(Icons.Rounded.Image, "QR из галереи", onImportQrGallery, Modifier.weight(1f))
                ImportActionTile(Icons.Rounded.Add, "Создать вручную", onAddManual, Modifier.weight(1f))
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (state.profiles.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Text(
                    text = "Пока нет ни одного профиля.\nИспользуйте кнопки выше для добавления.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AegisColors.TextMuted
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(state.profiles, key = { it.id }) { profile ->
                    val isSelected = profile.id == state.activeProfile?.id
                    val isConnected = profile.id == state.connectedProfileId &&
                        state.status == TunnelStatus.CONNECTED
                    val summary = remember(profile.configText) {
                        ConfigParser.extractSummary(profile.configText)
                    }

                    ProfileCard(
                        profile = profile,
                        endpoint = summary?.endpoint ?: "—",
                        address = summary?.interfaceAddress ?: "—",
                        dns = summary?.dnsServers ?: "—",
                        isSelected = isSelected,
                        isConnected = isConnected,
                        onSelect = { onSelectProfile(profile) },
                        onConnect = { onConnectProfile(profile) },
                        onEdit = { onEditProfile(profile) },
                        onExport = { onExportProfile(profile) },
                        onDelete = { pendingDelete = profile }
                    )
                }
            }
        }
    }

    pendingDelete?.let { profile ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = AegisColors.SurfaceElevated,
            title = { Text("Удалить профиль?", color = AegisColors.TextPrimary) },
            text = {
                Text(
                    "Конфигурация «${profile.name}» будет удалена с устройства.",
                    color = AegisColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteProfile(profile)
                    pendingDelete = null
                }) {
                    Text("Удалить", color = AegisColors.Coral, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Отмена", color = AegisColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ImportActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(shape)
            .background(AegisColors.Surface)
            .border(1.dp, AegisColors.Border, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = AegisColors.Emerald,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = AegisColors.TextPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun ProfileCard(
    profile: TunnelProfile,
    endpoint: String,
    address: String,
    dns: String,
    isSelected: Boolean,
    isConnected: Boolean,
    onSelect: () -> Unit,
    onConnect: () -> Unit,
    onEdit: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AegisColors.Surface)
            .border(
                width = if (isConnected || isSelected) 1.5.dp else 1.dp,
                color = when {
                    isConnected -> AegisColors.Emerald
                    isSelected -> AegisColors.Indigo.copy(alpha = 0.7f)
                    else -> AegisColors.Border
                },
                shape = shape
            )
            .clickable(onClick = onSelect)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = AegisColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isSelected) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Активный",
                            tint = if (isConnected) AegisColors.Emerald else AegisColors.Indigo,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Сервер: $endpoint",
                    style = MaterialTheme.typography.bodySmall,
                    color = AegisColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "IP: $address  •  DNS: ${dns.ifBlank { "—" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AegisColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onConnect,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isConnected) AegisColors.EmeraldDim else AegisColors.SurfaceElevated)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = "Подключить",
                    tint = if (isConnected) AegisColors.Emerald else AegisColors.TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = "Изменить",
                    tint = AegisColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onExport, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Rounded.Share,
                    contentDescription = "Экспорт .conf",
                    tint = AegisColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Удалить",
                    tint = AegisColors.Coral,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
