package com.aegiswg.vpn.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aegiswg.vpn.data.TrafficStats
import com.aegiswg.vpn.ui.theme.AegisColors
import com.aegiswg.vpn.util.Formatters

@Composable
fun StatsPanel(
    stats: TrafficStats,
    isConnected: Boolean,
    onRefreshPing: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                icon = Icons.Rounded.ArrowDownward,
                iconTint = AegisColors.Emerald,
                label = "Загрузка",
                primary = if (isConnected) Formatters.formatSpeed(stats.rxSpeedBps) else "0 Б/с",
                secondary = "Всего: ${Formatters.formatBytes(stats.rxBytes)}",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                icon = Icons.Rounded.ArrowUpward,
                iconTint = AegisColors.Indigo,
                label = "Отдача",
                primary = if (isConnected) Formatters.formatSpeed(stats.txSpeedBps) else "0 Б/с",
                secondary = "Всего: ${Formatters.formatBytes(stats.txBytes)}",
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val pingValue = when {
                !isConnected -> "—"
                stats.pingMs == null -> "..."
                else -> "${stats.pingMs} мс"
            }
            val pingColor = when {
                stats.pingMs == null -> AegisColors.TextMuted
                stats.pingMs < 80 -> AegisColors.Emerald
                stats.pingMs < 180 -> AegisColors.Amber
                else -> AegisColors.Coral
            }
            StatCard(
                icon = Icons.Rounded.Speed,
                iconTint = pingColor,
                label = "Пинг (нажмите)",
                primary = pingValue,
                secondary = if (isConnected) "Через туннель" else "Нет подключения",
                onClick = if (isConnected) onRefreshPing else null,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                icon = Icons.Rounded.Handshake,
                iconTint = AegisColors.Amber,
                label = "Handshake",
                primary = if (isConnected) Formatters.formatHandshakeAgo(stats.latestHandshakeMs) else "—",
                secondary = "Сессия: ${Formatters.formatDuration(stats.sessionSeconds)}",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatCard(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    primary: String,
    secondary: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(AegisColors.Surface)
            .border(1.dp, AegisColors.Border, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = AegisColors.TextSecondary,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = primary,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = AegisColors.TextPrimary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = secondary,
            style = MaterialTheme.typography.bodySmall,
            color = AegisColors.TextMuted,
            maxLines = 1
        )
    }
}
