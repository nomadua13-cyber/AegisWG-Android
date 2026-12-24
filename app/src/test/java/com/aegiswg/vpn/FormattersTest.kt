package com.aegiswg.vpn

import com.aegiswg.vpn.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormattersTest {

    @Test
    fun formatBytesAndSpeed() {
        assertEquals("0 Б", Formatters.formatBytes(0))
        assertEquals("512 Б", Formatters.formatBytes(512))
        assertEquals("1.0 КБ", Formatters.formatBytes(1024))
        assertEquals("2.5 МБ", Formatters.formatBytes((2.5 * 1024 * 1024).toLong()))
        assertEquals("1.0 КБ/с", Formatters.formatSpeed(1024))
    }

    @Test
    fun formatDurationAndHandshake() {
        assertEquals("00:00", Formatters.formatDuration(0))
        assertEquals("02:05", Formatters.formatDuration(125))
        assertEquals("01:02:03", Formatters.formatDuration(3723))

        assertEquals("Ожидание...", Formatters.formatHandshakeAgo(0, 10_000))
        assertEquals("Только что", Formatters.formatHandshakeAgo(9_000, 10_000))
        assertEquals("30 сек назад", Formatters.formatHandshakeAgo(10_000, 40_000))
        assertEquals("2 мин назад", Formatters.formatHandshakeAgo(1_000, 121_000))
    }

    @Test
    fun parseEndpointHosts() {
        assertEquals("vpn.example.com", Formatters.parseHostFromEndpoint("vpn.example.com:51820"))
        assertEquals("185.10.20.30", Formatters.parseHostFromEndpoint("185.10.20.30:51820"))
        assertEquals("2001:db8::1", Formatters.parseHostFromEndpoint("[2001:db8::1]:51820"))
        assertNull(Formatters.parseHostFromEndpoint("—"))
    }
}
