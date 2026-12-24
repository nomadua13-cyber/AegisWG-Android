package com.aegiswg.vpn.ui.screens

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AltRoute
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aegiswg.vpn.R
import com.aegiswg.vpn.data.DnsPreset
import com.aegiswg.vpn.data.SplitTunnelMode
import com.aegiswg.vpn.ui.MainUiState
import com.aegiswg.vpn.ui.theme.AegisColors
import com.aegiswg.vpn.vpn.QuickTileService

@Composable
fun SettingsScreen(
    state: MainUiState,
    onSelectDnsPreset: (DnsPreset) -> Unit,
    onSaveCustomDns: (String) -> Boolean,
    onToggleAutoReconnect: (Boolean) -> Unit,
    onToggleAutoReconnectOnBoot: (Boolean) -> Unit,
    onOpenSplitTunnel: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var customDnsText by remember(state.settings.customDns) {
        mutableStateOf(state.settings.customDns)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = "Настройки",
                style = MaterialTheme.typography.headlineMedium,
                color = AegisColors.TextPrimary
            )
            Text(
                text = "DNS, раздельное туннелирование и автопереподключение",
                style = MaterialTheme.typography.bodySmall,
                color = AegisColors.TextSecondary
            )
        }

        // Auto-reconnect section
        SettingsCard(
            title = "Автопереподключение",
            icon = Icons.Rounded.Autorenew
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SwitchRow(
                    title = "Восстанавливать при возврате сети",
                    subtitle = "Автоматически переподключает туннель после обрыва или смены Wi-Fi/4G",
                    checked = state.settings.autoReconnect,
                    onCheckedChange = onToggleAutoReconnect
                )
                SwitchRow(
                    title = "Запускать после перезагрузки",
                    subtitle = "Восстанавливает активный VPN после перезагрузки телефона",
                    checked = state.settings.autoReconnectOnBoot,
                    onCheckedChange = onToggleAutoReconnectOnBoot
                )
            }
        }

        // Split Tunneling section
        SettingsCard(
            title = "Split Tunneling",
            icon = Icons.AutoMirrored.Rounded.AltRoute
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AegisColors.SurfaceElevated)
                    .clickable(onClick = onOpenSplitTunnel)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.settings.splitTunnelMode.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = AegisColors.TextPrimary
                    )
                    Text(
                        text = when (state.settings.splitTunnelMode) {
                            SplitTunnelMode.ALL_APPS -> "Все приложения идут через VPN"
                            SplitTunnelMode.EXCLUDE -> "Исключено приложений: ${state.settings.selectedPackages.size}"
                            SplitTunnelMode.INCLUDE -> "Через VPN приложений: ${state.settings.selectedPackages.size}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AegisColors.TextSecondary
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Открыть",
                    tint = AegisColors.TextMuted
                )
            }
        }

        // DNS Selector section
        SettingsCard(
            title = "DNS-серверы",
            icon = Icons.Rounded.Dns
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DnsPreset.entries.forEach { preset ->
                    val selected = state.settings.dnsPreset == preset
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) AegisColors.EmeraldDim.copy(alpha = 0.55f) else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { onSelectDnsPreset(preset) }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSelectDnsPreset(preset) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = AegisColors.Emerald,
                                unselectedColor = AegisColors.TextMuted
                            )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = AegisColors.TextPrimary
                            )
                            Text(
                                text = preset.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = AegisColors.TextSecondary
                            )
                        }
                    }
                }

                if (state.settings.dnsPreset == DnsPreset.CUSTOM) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = customDnsText,
                        onValueChange = { customDnsText = it },
                        label = { Text("IPv4 / IPv6 DNS через запятую") },
                        placeholder = { Text("1.1.1.1, 9.9.9.9") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AegisColors.Emerald,
                            unfocusedBorderColor = AegisColors.Border,
                            focusedTextColor = AegisColors.TextPrimary,
                            unfocusedTextColor = AegisColors.TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onSaveCustomDns(customDnsText) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AegisColors.Emerald,
                            contentColor = AegisColors.Background
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Применить DNS", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // System integration section
        SettingsCard(
            title = "Система и быстрый доступ",
            icon = Icons.Rounded.DashboardCustomize
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionRow(
                    title = "Плитка в шторке (Quick Settings)",
                    subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        "Добавить кнопку AegisWG в панель быстрых настроек"
                    } else {
                        "Откройте шторку → Изменить → перетащите AegisWG VPN"
                    },
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val statusBarManager =
                                context.getSystemService(StatusBarManager::class.java)
                            statusBarManager?.requestAddTileService(
                                ComponentName(context, QuickTileService::class.java),
                                context.getString(R.string.tile_label),
                                Icon.createWithResource(context, R.drawable.ic_vpn_shield),
                                context.mainExecutor
                            ) { resultCode ->
                                if (resultCode == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED) {
                                    onShowToast("Плитка добавлена в шторку")
                                } else if (resultCode == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) {
                                    onShowToast("Плитка уже добавлена в шторку")
                                }
                            }
                        } else {
                            onShowToast("Перетащите плитку AegisWG VPN в настройках шторки Android")
                        }
                    }
                )

                ActionRow(
                    title = "Постоянный VPN / Kill Switch",
                    subtitle = "Настройки Android → VPN → AegisWG → «Блокировать без VPN»",
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS))
                        }.onFailure {
                            onShowToast("Откройте Настройки → Сеть → VPN")
                        }
                    }
                )
            }
        }

        // Security badge card
        SettingsCard(
            title = "Безопасность",
            icon = Icons.Rounded.Security
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = AegisColors.Emerald,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Приватные ключи WireGuard шифруются аппаратным AndroidKeyStore (AES-256-GCM) и исключены из резервного копирования. Движок: official wireguard-go.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AegisColors.TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AegisColors.Surface)
            .border(1.dp, AegisColors.Border, shape)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AegisColors.Emerald,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = AegisColors.TextPrimary
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AegisColors.SurfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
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
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AegisColors.SurfaceElevated)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = AegisColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AegisColors.TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AegisColors.Background,
                checkedTrackColor = AegisColors.Emerald
            )
        )
    }
}
