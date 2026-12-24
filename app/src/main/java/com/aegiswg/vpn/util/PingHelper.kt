package com.aegiswg.vpn.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

object PingHelper {

    /**
     * Measures real TCP round-trip latency (ms) through the active VPN tunnel.
     * Uses common DNS/HTTPS targets rather than ICMP, which is often blocked on Android.
     */
    suspend fun measureTunnelPingMs(preferredDnsIp: String? = null): Int? =
        withContext(Dispatchers.IO) {
            val targets = buildList {
                if (!preferredDnsIp.isNullOrBlank()) {
                    val firstIp = preferredDnsIp.split(',', ';', ' ')
                        .map { it.trim() }
                        .firstOrNull { it.isNotEmpty() }
                    if (firstIp != null) {
                        add(firstIp to 53)
                        add(firstIp to 443)
                    }
                }
                add("1.1.1.1" to 443)
                add("8.8.8.8" to 53)
            }

            for ((host, port) in targets) {
                val rtt = tcpPing(host, port, timeoutMs = 2000)
                if (rtt != null) return@withContext rtt
            }
            null
        }

    private fun tcpPing(host: String, port: Int, timeoutMs: Int): Int? {
        return try {
            Socket().use { socket ->
                val startNs = System.nanoTime()
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt()
                elapsedMs.coerceAtLeast(1)
            }
        } catch (_: Exception) {
            null
        }
    }
}
