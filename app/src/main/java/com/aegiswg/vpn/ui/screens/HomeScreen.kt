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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aegiswg.vpn.data.ConfigParser
import com.aegiswg.vpn.data.DnsPreset
import com.aegiswg.vpn.data.SplitTunnelMode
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
    onOpenProfiles: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSplitTunnel: () -> Unit,
    onImportConf: () -> Unit,
    onImportUrl: () -> Unit,
    onScanQr: () -> Unit,
    onAddManual: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeProfile = state.activeProfile
    val summary = remember(activeProfile?.configText) {
        activeProfile?.let { ConfigParser.extractSummary(it.configText) }
    }
    val isConnected = state.status == TunnelStatus.CONNECTED

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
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
                        text = "WireGuard клиент",
                        style = MaterialTheme.typography.bodySmall,
                        color = AegisColors.TextMuted
                    )
                }
            }

            // Status pill
            val pillColor = when (state.status) {
                TunnelStatus.CONNECTED -> AegisColors.Emerald
                TunnelStatus.CONNECTING, TunnelStatus.DISCONNECTING -> AegisColors.Amber
                TunnelStatus.ERROR -> AegisColors.Coral
                TunnelStatus.DISCONNECTED -> AegisColors.TextMuted
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(AegisColors.Surface)
                    .border(1.dp, AegisColors.Border, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(pillColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when (state.status) {
                        TunnelStatus.CONNECTED -> Formatters.formatDuration(state.stats.sessionSeconds)
                        TunnelStatus.CONNECTING -> "Связь..."
                        TunnelStatus.DISCONNECTING -> "Стоп..."
                        TunnelStatus.ERROR -> "Ошибка"
                        TunnelStatus.DISCONNECTED -> "Оффлайн"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = AegisColors.TextPrimary
                )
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

        Spacer(modifier = Modifier.height(22.dp))

        // Animated connect/disconnect orb
        ConnectionOrb(
            status = state.status,
            enabled = activeProfile != null &&
                state.status != TunnelStatus.CONNECTING &&
                state.status != TunnelStatus.DISCONNECTING,
            onClick = onToggleConnection
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = when {
                activeProfile == null -> "Добавьте профиль для начала работы"
                state.status == TunnelStatus.CONNECTED -> "Трафик зашифрован WireGuard"
                state.status == TunnelStatus.CONNECTING -> "Установка защищённого туннеля..."
                state.status == TunnelStatus.DISCONNECTING -> "Завершение сессии..."
                else -> "Нажмите для подключения"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (isConnected) AegisColors.Emerald else AegisColors.TextSecondary
        )

        Spacer(modifier = Modifier.height(22.dp))

        if (activeProfile == null) {
            // Empty state onboarding card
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
                    text = "Импорт конфигурации",
                    style = MaterialTheme.typography.titleMedium,
                    color = AegisColors.TextPrimary
                )
                Text(
                    text = "Загрузите готовый файл WireGuard (.conf), отсканируйте QR-код с сервера или введите параметры вручную.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AegisColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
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
                        onClick = onImportUrl,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("По ссылке")
                    }
                }
                OutlinedButton(
                    onClick = onAddManual,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Создать вручную")
                }
            }
        } else {
            // Active profile card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(AegisColors.Surface)
                    .border(
                        width = 1.dp,
                        color = if (isConnected) AegisColors.Emerald.copy(alpha = 0.45f) else AegisColors.Border,
                        shape = RoundedCornerShape(18.dp)
                    )
                    .clickable(onClick = onOpenProfiles)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isConnected) AegisColors.EmeraldDim else AegisColors.SurfaceElevated)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Router,
                        contentDescription = null,
                        tint = if (isConnected) AegisColors.Emerald else AegisColors.Indigo
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeProfile.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = AegisColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = summary?.endpoint ?: "—",
                        style = MaterialTheme.typography.bodySmall,
                        color = AegisColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Сменить профиль",
                    tint = AegisColors.TextMuted
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live stats panel
            StatsPanel(
                stats = state.stats,
                isConnected = isConnected,
                onRefreshPing = onRefreshPing
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Quick DNS & Split Tunneling chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickSettingChip(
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
                QuickSettingChip(
                    icon = Icons.AutoMirrored.Rounded.AltRoute,
                    title = "Split Tunnel",
                    value = when (state.settings.splitTunnelMode) {
                        SplitTunnelMode.ALL_APPS -> "Все"
                        SplitTunnelMode.EXCLUDE -> "−${state.settings.selectedPackages.size} прил."
                        SplitTunnelMode.INCLUDE -> "Только ${state.settings.selectedPackages.size}"
                    },
                    onClick = onOpenSplitTunnel,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun QuickSettingChip(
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
