package com.aegiswg.vpn

import com.aegiswg.vpn.data.ConfigParser
import com.aegiswg.vpn.data.ParseResult
import com.aegiswg.vpn.data.SplitTunnelMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigParserTest {

    private fun sampleConfig(): String {
        val (clientPriv, _) = ConfigParser.generateKeyPair()
        val (_, serverPub) = ConfigParser.generateKeyPair()
        return """
            [Interface]
            PrivateKey = $clientPriv
            Address = 10.8.0.2/32
            DNS = 1.1.1.1
            MTU = 1420

            [Peer]
            PublicKey = $serverPub
            AllowedIPs = 0.0.0.0/0, ::/0
            Endpoint = vpn.example.com:51820
            PersistentKeepalive = 25
        """.trimIndent()
    }

    @Test
    fun parseValidConfigWithBomAndCrlf() {
        val raw = "\uFEFF" + sampleConfig().replace("\n", "\r\n")
        val result = ConfigParser.parse(raw)
        assertTrue(result is ParseResult.Success)
        val summary = ConfigParser.extractSummary(raw)
        assertNotNull(summary)
        assertEquals("10.8.0.2/32", summary?.interfaceAddress)
        assertEquals("vpn.example.com:51820", summary?.endpoint)
        assertEquals("1420", summary?.mtu)
        assertEquals("25 сек", summary?.persistentKeepalive)
        assertEquals(1, summary?.peerCount)
    }

    @Test
    fun rejectEmptyAndPeerlessConfigs() {
        assertTrue(ConfigParser.parse("   ") is ParseResult.Error)
        val (clientPriv, _) = ConfigParser.generateKeyPair()
        val peerless = """
            [Interface]
            PrivateKey = $clientPriv
            Address = 10.8.0.2/32
        """.trimIndent()
        assertTrue(ConfigParser.parse(peerless) is ParseResult.Error)
    }

    @Test
    fun applyDnsAndExcludeSplitTunnelOverrides() {
        val raw = sampleConfig()
        val config = ConfigParser.buildEffectiveConfig(
            rawConfig = raw,
            dnsOverride = "94.140.14.14, 94.140.15.15",
            splitTunnelMode = SplitTunnelMode.EXCLUDE,
            selectedPackages = setOf("com.example.bank", "com.example.local")
        )
        val dnsIps = config.`interface`.dnsServers.map { it.hostAddress }
        assertEquals(listOf("94.140.14.14", "94.140.15.15"), dnsIps)
        assertEquals(setOf("com.example.bank", "com.example.local"), config.`interface`.excludedApplications)
        assertTrue(config.`interface`.includedApplications.isEmpty())
    }

    @Test
    fun includeModeAppliesOnlySelectedAndRejectsEmpty() {
        val raw = sampleConfig()
        val config = ConfigParser.buildEffectiveConfig(
            rawConfig = raw,
            dnsOverride = null,
            splitTunnelMode = SplitTunnelMode.INCLUDE,
            selectedPackages = setOf("org.telegram.messenger")
        )
        assertEquals(setOf("org.telegram.messenger"), config.`interface`.includedApplications)
        assertTrue(config.`interface`.excludedApplications.isEmpty())

        var threw = false
        try {
            ConfigParser.buildEffectiveConfig(
                rawConfig = raw,
                dnsOverride = null,
                splitTunnelMode = SplitTunnelMode.INCLUDE,
                selectedPackages = emptySet()
            )
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun roundTripDraftAndValidateDns() {
        val raw = sampleConfig()
        val draft = ConfigParser.draftFromConfig("Germany", raw)
        val rebuilt = ConfigParser.buildFromDraft(draft)
        assertTrue(ConfigParser.parse(rebuilt) is ParseResult.Success)

        assertTrue(ConfigParser.validateDnsList("1.1.1.1, 8.8.8.8"))
        assertTrue(ConfigParser.validateDnsList("2606:4700:4700::1111"))
        assertFalse(ConfigParser.validateDnsList(""))
        assertFalse(ConfigParser.validateDnsList("not-an-ip"))
        assertEquals("aegis_wg", ConfigParser.sanitizeTunnelName("!!!"))
        assertEquals("Germany_VPS", ConfigParser.sanitizeTunnelName("Germany VPS"))
    }
}
