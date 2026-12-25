package com.aegiswg.vpn.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AltRoute
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aegiswg.vpn.data.ConfigParser
import com.aegiswg.vpn.data.DnsPreset
import com.aegiswg.vpn.data.SplitTunnelMode
import com.aegiswg.vpn.data.TunnelProfile
import com.aegiswg.vpn.data.TunnelStatus
import com.aegiswg.vpn.ui.MainUiState
import com.aegiswg.vpn.ui.components.ConnectionOrb
import com.aegiswg.vpn.ui.components.StatsPanel
import com.aegiswg.vpn.ui.theme.AegisColors
import com.aegiswg.vpn.util.Formatters

@Composable
fun HomeScreen(
    state: MainUiState,
    onToggleConnection: () -> Unit,
    onRefreshPing: () -> Unit,
    onOpenAddSheet: () -> Unit,
    onImportConf: () -> Unit,
    onScanQr: () -> Unit,
    onSelectProfile: (TunnelProfile) -> Unit,
    onEditProfile: (TunnelProfile) -> Unit,
    onExportProfile: (TunnelProfile) -> Unit,
    onDeleteProfile: (TunnelProfile) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSplitTunnel: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeProfile = state.activeProfile
    val summary = remember(activeProfile?.configText) {
        activeProfile?.let { ConfigParser.extractSummary(it.configText) }
    }
    val isConnected = state.status == TunnelStatus.CONNECTED
    val noHandshakeYet = isConnected && state.stats.latestHandshakeMs == 0L && state.stats.sessionSeconds >= 8L
    var pendingDelete by remember { mutableStateOf<TunnelProfile?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Simple top header with + button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AegisColors.EmeraldDim)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = AegisColors.Emerald,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "AegisWG",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = AegisColors.TextPrimary
                    )
                    Text(
                        text = when (state.status) {
                            TunnelStatus.CONNECTED -> if (noHandshakeYet) "Ждём ответ сервера..." else "Защищено • ${Formatters.formatDuration(state.stats.sessionSeconds)}"
                            TunnelStatus.CONNECTING -> "Подключение..."
                            TunnelStatus.DISCONNECTING -> "Отключение..."
                            TunnelStatus.ERROR -> "Ошибка"
                            TunnelStatus.DISCONNECTED -> "Отключено"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            noHandshakeYet -> AegisColors.Amber
                            isConnected -> AegisColors.Emerald
                            state.status == TunnelStatus.ERROR -> AegisColors.Coral
                            else -> AegisColors.TextMuted
                        }
                    )
                }
            }

            Button(
                onClick = onOpenAddSheet,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AegisColors.SurfaceElevated,
                    contentColor = AegisColors.Emerald
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Добавить", fontWeight = FontWeight.SemiBold)
            }
        }

        if (state.errorMessage != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AegisColors.CoralDim)
                    .border(1.dp, AegisColors.Coral.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = AegisColors.Coral,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = AegisColors.Coral,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onDismissError) {
                    Text("ОК", color = AegisColors.TextPrimary)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Main connect/disconnect orb
        ConnectionOrb(
            status = state.status,
            enabled = activeProfile != null &&
                state.status != TunnelStatus.CONNECTING &&
                state.status != TunnelStatus.DISCONNECTING,
            onClick = onToggleConnection
        )

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = when {
                activeProfile == null -> "Добавьте VPN-профиль, чтобы начать"
                isConnected && !noHandshakeYet -> "Подключено: ${activeProfile.name}"
                noHandshakeYet -> "Нет ответа от сервера"
                state.status == TunnelStatus.CONNECTING -> "Запуск туннеля..."
                state.status == TunnelStatus.DISCONNECTING -> "Отключение..."
                else -> "Нажмите кнопку для подключения"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = when {
                noHandshakeYet -> AegisColors.Amber
                isConnected -> AegisColors.Emerald
                else -> AegisColors.TextSecondary
            }
        )

        // Friendly diagnostic card when tunnel is UP but server isn't responding
        if (noHandshakeYet && activeProfile != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AegisColors.AmberDim)
                    .border(1.dp, AegisColors.Amber.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = AegisColors.Amber,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Нет хендшейка с сервером",
                        style = MaterialTheme.typography.titleMedium,
                        color = AegisColors.Amber
                    )
                }
                Text(
                    text = "• Проверьте, что указан PublicKey самого сервера (не ваш).\n" +
                        "• Убедитесь, что на сервере открыт порт UDP.\n" +
                        "• Проверьте, что ваш PublicKey добавлен на сервере.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AegisColors.TextPrimary
                )
                TextButton(onClick = { onEditProfile(activeProfile) }) {
                    Text("Проверить профиль", color = AegisColors.Emerald, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (activeProfile == null) {
            // Ultra-simple empty state
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(AegisColors.Surface)
                    .border(1.dp, AegisColors.Border, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Быстрый старт",
                    style = MaterialTheme.typography.titleMedium,
                    color = AegisColors.TextPrimary
                )
                Text(
                    text = "Загрузите готовый файл .conf или отсканируйте QR-код — ничего вручную вводить не нужно.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AegisColors.TextSecondary
                )
                Button(
                    onClick = onImportConf,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AegisColors.Emerald,
                        contentColor = AegisColors.Background
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Выбрать файл .conf", fontWeight = FontWeight.SemiBold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onScanQr,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("QR-код")
                    }
                    OutlinedButton(
                        onClick = onOpenAddSheet,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Другие способы")
                    }
                }
            }
        } else {
            // Live stats
            StatsPanel(
                stats = state.stats,
                isConnected = isConnected,
                onRefreshPing = onRefreshPing
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Quick DNS & Split Tunnel chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickChip(
                    icon = Icons.Rounded.Dns,
                    title = "DNS",
                    value = when (state.settings.dnsPreset) {
                        DnsPreset.CUSTOM -> state.settings.customDns.ifBlank { "Свой" }
                        DnsPreset.CONFIG_DEFAULT -> summary?.dnsServers?.ifBlank { "Авто" } ?: "Авто"
                        else -> state.settings.dnsPreset.title
                    },
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f)
                )
                QuickChip(
                    icon = Icons.AutoMirrored.Rounded.AltRoute,
                    title = "Приложения",
                    value = when (state.settings.splitTunnelMode) {
                        SplitTunnelMode.ALL_APPS -> "Все"
                        SplitTunnelMode.EXCLUDE -> "−${state.settings.selectedPackages.size} прил."
                        SplitTunnelMode.INCLUDE -> "Только ${state.settings.selectedPackages.size}"
                    },
                    onClick = onOpenSplitTunnel,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Inline compact profile list (no separate tab needed!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Мои профили (${state.profiles.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = AegisColors.TextPrimary
                )
                TextButton(onClick = onOpenAddSheet) {
                    Text("+ Добавить", color = AegisColors.Emerald)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.profiles.forEach { profile ->
                    val isSelected = profile.id == activeProfile.id
                    val isProfileConnected = profile.id == state.connectedProfileId && isConnected
                    val profileSummary = remember(profile.configText) {
                        ConfigParser.extractSummary(profile.configText)
                    }
                    CompactProfileRow(
                        profile = profile,
                        endpoint = profileSummary?.endpoint ?: "—",
                        isSelected = isSelected,
                        isConnected = isProfileConnected,
                        onSelect = { onSelectProfile(profile) },
                        onEdit = { onEditProfile(profile) },
                        onExport = { onExportProfile(profile) },
                        onDelete = { pendingDelete = profile }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    pendingDelete?.let { profile ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = AegisColors.SurfaceElevated,
            title = { Text("Удалить профиль?", color = AegisColors.TextPrimary) },
            text = {
                Text(
                    "«${profile.name}» будет удалён с устройства.",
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
private fun CompactProfileRow(
    profile: TunnelProfile,
    endpoint: String,
    isSelected: Boolean,
    isConnected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AegisColors.Surface)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = when {
                    isConnected -> AegisColors.Emerald
                    isSelected -> AegisColors.Indigo.copy(alpha = 0.7f)
                    else -> AegisColors.Border
                },
                shape = shape
            )
            .clickable(onClick = onSelect)
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (isConnected) AegisColors.EmeraldDim else AegisColors.SurfaceElevated)
        ) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Router,
                contentDescription = null,
                tint = when {
                    isConnected -> AegisColors.Emerald
                    isSelected -> AegisColors.Indigo
                    else -> AegisColors.TextMuted
                },
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = profile.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = AegisColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = endpoint,
                style = MaterialTheme.typography.bodySmall,
                color = AegisColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
                contentDescription = "Экспорт",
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

@Composable
private fun QuickChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(AegisColors.Surface)
            .border(1.dp, AegisColors.Border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AegisColors.Indigo,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = AegisColors.TextMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = AegisColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
