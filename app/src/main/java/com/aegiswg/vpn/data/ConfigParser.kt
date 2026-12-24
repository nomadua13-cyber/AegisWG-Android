package com.aegiswg.vpn.data

import com.wireguard.config.BadConfigException
import com.wireguard.config.Config
import com.wireguard.config.Interface
import com.wireguard.crypto.KeyPair
import java.io.ByteArrayInputStream
import java.net.InetAddress
import java.nio.charset.StandardCharsets

sealed class ParseResult {
    data class Success(val config: Config, val normalizedText: String) : ParseResult()
    data class Error(val message: String) : ParseResult()
}

object ConfigParser {

    fun normalizeConfigText(raw: String): String {
        return raw
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .trim()
    }

    fun parse(raw: String): ParseResult {
        val normalized = normalizeConfigText(raw)
        if (normalized.isEmpty()) {
            return ParseResult.Error("Конфигурация пуста")
        }
        return try {
            val stream = ByteArrayInputStream(normalized.toByteArray(StandardCharsets.UTF_8))
            val config = Config.parse(stream)
            if (config.peers.isEmpty()) {
                return ParseResult.Error("В конфигурации отсутствует секция [Peer]")
            }
            ParseResult.Success(config, normalized)
        } catch (e: BadConfigException) {
            ParseResult.Error(formatBadConfigMessage(e))
        } catch (e: Exception) {
            ParseResult.Error(e.message ?: "Не удалось разобрать конфигурацию WireGuard")
        }
    }

    fun extractSummary(raw: String): ConfigSummary? {
        val parsed = (parse(raw) as? ParseResult.Success)?.config ?: return null
        val iface = parsed.`interface`
        val firstPeer = parsed.peers.firstOrNull()

        return ConfigSummary(
            interfaceAddress = iface.addresses.joinToString(", ") { it.toString() },
            dnsServers = iface.dnsServers.joinToString(", ") { it.hostAddress ?: it.toString() },
            mtu = if (iface.mtu.isPresent) iface.mtu.get().toString() else "Авто",
            endpoint = firstPeer?.endpoint?.map { it.toString() }?.orElse("—") ?: "—",
            peerPublicKey = firstPeer?.publicKey?.toBase64() ?: "—",
            allowedIps = firstPeer?.allowedIps?.joinToString(", ") { it.toString() } ?: "—",
            persistentKeepalive = firstPeer?.persistentKeepalive?.map { "${it} сек" }?.orElse("Выкл") ?: "Выкл",
            peerCount = parsed.peers.size
        )
    }

    fun draftFromConfig(name: String, raw: String): ManualConfigDraft {
        val parsed = (parse(raw) as? ParseResult.Success)?.config
            ?: return ManualConfigDraft(name = name)
        val iface = parsed.`interface`
        val peer = parsed.peers.firstOrNull()

        return ManualConfigDraft(
            name = name,
            privateKey = iface.keyPair.privateKey.toBase64(),
            address = iface.addresses.joinToString(", ") { it.toString() },
            dns = iface.dnsServers.joinToString(", ") { it.hostAddress ?: "" }.filterNot { it == ' ' }.replace(",", ", "),
            mtu = if (iface.mtu.isPresent) iface.mtu.get().toString() else "",
            peerPublicKey = peer?.publicKey?.toBase64() ?: "",
            presharedKey = peer?.preSharedKey?.map { it.toBase64() }?.orElse("") ?: "",
            endpoint = peer?.endpoint?.map { it.toString() }?.orElse("") ?: "",
            allowedIps = peer?.allowedIps?.joinToString(", ") { it.toString() } ?: "0.0.0.0/0, ::/0",
            persistentKeepalive = peer?.persistentKeepalive?.map { it.toString() }?.orElse("") ?: ""
        )
    }

    fun buildFromDraft(draft: ManualConfigDraft): String {
        val sb = StringBuilder()
        sb.appendLine("[Interface]")
        sb.appendLine("PrivateKey = ${draft.privateKey.trim()}")
        if (draft.address.isNotBlank()) {
            sb.appendLine("Address = ${draft.address.trim()}")
        }
        if (draft.dns.isNotBlank()) {
            sb.appendLine("DNS = ${draft.dns.trim()}")
        }
        if (draft.mtu.isNotBlank()) {
            sb.appendLine("MTU = ${draft.mtu.trim()}")
        }
        sb.appendLine()
        sb.appendLine("[Peer]")
        sb.appendLine("PublicKey = ${draft.peerPublicKey.trim()}")
        if (draft.presharedKey.isNotBlank()) {
            sb.appendLine("PresharedKey = ${draft.presharedKey.trim()}")
        }
        if (draft.allowedIps.isNotBlank()) {
            sb.appendLine("AllowedIPs = ${draft.allowedIps.trim()}")
        }
        if (draft.endpoint.isNotBlank()) {
            sb.appendLine("Endpoint = ${draft.endpoint.trim()}")
        }
        if (draft.persistentKeepalive.isNotBlank()) {
            sb.appendLine("PersistentKeepalive = ${draft.persistentKeepalive.trim()}")
        }
        return sb.toString().trim()
    }

    /**
     * Produces a runtime [Config] with optional DNS and Split Tunneling overrides applied cleanly.
     */
    fun buildEffectiveConfig(
        rawConfig: String,
        dnsOverride: String?,
        splitTunnelMode: SplitTunnelMode,
        selectedPackages: Set<String>
    ): Config {
        val base = when (val result = parse(rawConfig)) {
            is ParseResult.Success -> result.config
            is ParseResult.Error -> throw IllegalArgumentException(result.message)
        }

        val srcIface = base.`interface`
        val ifaceBuilder = Interface.Builder()
            .setKeyPair(srcIface.keyPair)
            .addAddresses(srcIface.addresses)
            .addDnsSearchDomains(srcIface.dnsSearchDomains)

        srcIface.listenPort.ifPresent { ifaceBuilder.setListenPort(it) }
        srcIface.mtu.ifPresent { ifaceBuilder.setMtu(it) }

        if (!dnsOverride.isNullOrBlank()) {
            val cleaned = dnsOverride
                .split(',', ';', ' ')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            if (cleaned.isNotEmpty()) {
                ifaceBuilder.parseDnsServers(cleaned.joinToString(","))
            } else {
                ifaceBuilder.addDnsServers(srcIface.dnsServers)
            }
        } else {
            ifaceBuilder.addDnsServers(srcIface.dnsServers)
        }

        when (splitTunnelMode) {
            SplitTunnelMode.ALL_APPS -> {
                // Keep whatever the profile itself specified (if anything).
                if (srcIface.includedApplications.isNotEmpty()) {
                    ifaceBuilder.includeApplications(srcIface.includedApplications)
                } else if (srcIface.excludedApplications.isNotEmpty()) {
                    ifaceBuilder.excludeApplications(srcIface.excludedApplications)
                }
            }

            SplitTunnelMode.EXCLUDE -> {
                if (selectedPackages.isNotEmpty()) {
                    ifaceBuilder.excludeApplications(selectedPackages)
                }
            }

            SplitTunnelMode.INCLUDE -> {
                if (selectedPackages.isEmpty()) {
                    throw IllegalArgumentException(
                        "В режиме «Только выбранные» отметьте хотя бы одно приложение в настройках Split Tunneling"
                    )
                }
                ifaceBuilder.includeApplications(selectedPackages)
            }
        }

        return Config.Builder()
            .setInterface(ifaceBuilder.build())
            .addPeers(base.peers)
            .build()
    }

    fun generateKeyPair(): Pair<String, String> {
        val kp = KeyPair()
        return kp.privateKey.toBase64() to kp.publicKey.toBase64()
    }

    fun validateDnsList(input: String): Boolean {
        val tokens = input.split(',', ';', ' ').map { it.trim() }.filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return false
        return tokens.all { token ->
            try {
                // Reject hostnames without explicit IP format to avoid unexpected DNS loops
                if (!IP_REGEX.matches(token)) return@all false
                InetAddress.getByName(token)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun sanitizeTunnelName(rawName: String): String {
        val cleaned = rawName
            .replace(Regex("[^a-zA-Z0-9_=+.-]"), "_")
            .trim('_')
            .take(15)
        return cleaned.ifEmpty { "aegis_wg" }
    }

    private fun formatBadConfigMessage(e: BadConfigException): String {
        val section = e.section?.name ?: "Config"
        val loc = e.location?.name ?: ""
        return "Ошибка в [$section] $loc: ${e.reason?.name ?: e.message}"
    }

    private val IP_REGEX = Regex(
        """^((25[0-5]|2[0-4]\d|[01]?\d\d?)(\.(25[0-5]|2[0-4]\d|[01]?\d\d?)){3}|([0-9a-fA-F:]+:+[0-9a-fA-F:]*))$"""
    )
}
