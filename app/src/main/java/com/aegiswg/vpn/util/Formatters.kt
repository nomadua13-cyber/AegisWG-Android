package com.aegiswg.vpn.util

import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow

object Formatters {

    fun formatBytes(bytes: Long): String {
        if (bytes < 0L) return "0 Б"
        if (bytes < 1024L) return "$bytes Б"
        val units = arrayOf("КБ", "МБ", "ГБ", "ТБ")
        val exp = (ln(bytes.toDouble()) / ln(1024.0)).toInt().coerceIn(1, units.size)
        val value = bytes / 1024.0.pow(exp.toDouble())
        return if (value >= 100) {
            String.format(Locale.US, "%.0f %s", value, units[exp - 1])
        } else {
            String.format(Locale.US, "%.1f %s", value, units[exp - 1])
        }
    }

    fun formatSpeed(bytesPerSec: Long): String {
        return "${formatBytes(bytesPerSec.coerceAtLeast(0L))}/с"
    }

    fun formatDuration(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatHandshakeAgo(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        if (epochMillis <= 0L) return "Ожидание..."
        val diffSec = ((nowMillis - epochMillis) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 5 -> "Только что"
            diffSec < 60 -> "$diffSec сек назад"
            diffSec < 3600 -> "${diffSec / 60} мин назад"
            else -> "${diffSec / 3600} ч назад"
        }
    }

    fun parseHostFromEndpoint(endpoint: String): String? {
        val trimmed = endpoint.trim()
        if (trimmed.isEmpty() || trimmed == "—") return null
        return if (trimmed.startsWith("[")) {
            trimmed.substringAfter("[").substringBefore("]", missingDelimiterValue = "").ifEmpty { null }
        } else {
            trimmed.substringBeforeLast(":", missingDelimiterValue = trimmed).ifEmpty { null }
        }
    }
}
