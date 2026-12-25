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
            .replace("\u200B", "")
            .replace("\u00A0", " ")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .trim()
    }

    /**
     * Removes accidental whitespace/newlines/invisible characters around a pasted Base64 key.
     */
    fun cleanKey(raw: String): String {
        return raw
            .replace("\uFEFF", "")
            .replace("\u200B", "")
            .replace(Regex("\\s+"), "")
    }

    /**
     * Validates a single WireGuard Base64 key and returns a clear Russian error if invalid.
     */
    fun validateKey(rawKey: String, fieldName: String): String? {
        val key = cleanKey(rawKey)
        if (key.isEmpty()) {
            return "Заполните поле «$fieldName»"
        }
        if (key.contains('<') || key.contains('>')) {
            return "В поле «$fieldName» осталась заглушка <...> — замените её на настоящий ключ"
        }
        if (key.length != 44) {
            return "Неверная длина «$fieldName»: нужно ровно 44 символа (сейчас ${key.length})"
        }
        if (!key.endsWith('=')) {
            return "«$fieldName» должен заканчиваться знаком «=» (проверьте, что ключ скопирован целиком)"
        }
        if (!BASE64_KEY_REGEX.matches(key)) {
            return "«$fieldName» содержит недопустимые символы (нужен стандартный Base64: латиница, цифры, +, /, =)"
        }
        return null
    }

    fun parse(raw: String): ParseResult {
        val normalized = normalizeConfigText(raw)
        if (normalized.isEmpty()) {
            return ParseResult.Error("Конфигурация пуста")
        }
        if (normalized.contains("<ВАШ_", ignoreCase = true) ||
            normalized.contains("<ПУБЛИЧНЫЙ_", ignoreCase = true) ||
            normalized.contains("<IP_", ignoreCase = true)
        ) {
            return ParseResult.Error("Замените заглушки <...> на реальные данные из вашего .conf")
        }

        val cleanedText = sanitizeInlineValues(normalized)

        return try {
            val stream = ByteArrayInputStream(cleanedText.toByteArray(StandardCharsets.UTF_8))
            val config = Config.parse(stream)
            if (config.peers.isEmpty()) {
                return ParseResult.Error("В конфигурации нет секции [Peer] (нужны данные сервера)")
            }

            // Catch the #1 manual input mistake: client pasted their own public key as server key
            val ownPublicKey = config.`interface`.keyPair.publicKey
            for (peer in config.peers) {
                if (peer.publicKey == ownPublicKey) {
                    return ParseResult.Error(
                        "Вы указали свой же ключ клиента в поле «PublicKey сервера». Вставьте публичный ключ удалённого сервера (или импортируйте готовый файл .conf)."
                    )
                }
            }

            ParseResult.Success(config, cleanedText)
        } catch (e: BadConfigException) {
            ParseResult.Error(formatBadConfigMessage(e))
        } catch (e: Exception) {
            ParseResult.Error(e.message ?: "Не удалось разобрать конфигурацию WireGuard")
        }
    }

    /**
     * Checks common problems in a manual draft with friendly Russian messages before parsing.
     */
    fun validateDraft(draft: ManualConfigDraft): String? {
        validateKey(draft.privateKey, "PrivateKey")?.let { return it }
        if (draft.address.isBlank()) {
            return "Заполните поле «Address» (например, 10.0.0.2/32)"
        }
        validateKey(draft.peerPublicKey, "PublicKey сервера")?.let { return it }
        if (draft.presharedKey.isNotBlank()) {
            validateKey(draft.presharedKey, "PresharedKey")?.let { return it }
        }
        val endpoint = draft.endpoint.trim()
        if (endpoint.isEmpty()) {
            return "Укажите «Endpoint» сервера (например, 1.2.3.4:51820)"
        }
        if (endpoint.contains('<') || endpoint.contains('>')) {
            return "В поле «Endpoint» осталась заглушка <...> — введите реальный IP или домен"
        }
        if (!endpoint.contains(':')) {
            return "В поле «Endpoint» не указан порт — добавьте :51820 в конце"
        }
        return null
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
            dns = iface.dnsServers.joinToString(", ") { it.hostAddress ?: "" }
                .filterNot { it == ' ' }.replace(",", ", "),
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
        sb.appendLine("PrivateKey = ${cleanKey(draft.privateKey)}")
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
        sb.appendLine("PublicKey = ${cleanKey(draft.peerPublicKey)}")
        if (draft.presharedKey.isNotBlank()) {
            sb.appendLine("PresharedKey = ${cleanKey(draft.presharedKey)}")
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
                        "В режиме «Только выбранные» отметьте хотя бы одно приложение"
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

    /**
     * Trims stray spaces around keys inside raw INI lines so pasted configs parse cleanly.
     */
    private fun sanitizeInlineValues(text: String): String {
        return text.lines().joinToString("\n") { line ->
            val trimmed = line.trim()
            val eqIdx = trimmed.indexOf('=')
            if (eqIdx > 0 && !trimmed.startsWith("#") && !trimmed.startsWith("[")) {
                val key = trimmed.substring(0, eqIdx).trim()
                val value = trimmed.substring(eqIdx + 1).trim()
                if (key.equals("PrivateKey", ignoreCase = true) ||
                    key.equals("PublicKey", ignoreCase = true) ||
                    key.equals("PresharedKey", ignoreCase = true)
                ) {
                    "$key = ${cleanKey(value)}"
                } else {
                    "$key = $value"
                }
            } else {
                trimmed
            }
        }
    }

    private fun formatBadConfigMessage(e: BadConfigException): String {
        val loc = e.location?.name ?: ""
        return when (loc) {
            "PUBLIC_KEY" -> "Неверный «PublicKey сервера»: нужен 44-символьный Base64 ключ со знаком «=» в конце"
            "PRIVATE_KEY" -> "Неверный «PrivateKey»: нужен 44-символьный Base64 ключ со знаком «=» в конце"
            "PRESHARED_KEY" -> "Неверный «PresharedKey»: нужен 44-символьный Base64 ключ (или оставьте поле пустым)"
            "ENDPOINT" -> "Неверный «Endpoint»: укажите адрес и порт через двоеточие, например 1.2.3.4:51820"
            "ADDRESS" -> "Неверный «Address»: например, 10.0.0.2/32"
            "ALLOWED_IPS" -> "Неверный «AllowedIPs»: например, 0.0.0.0/0"
            "DNS" -> "Неверный «DNS»: укажите IP, например 1.1.1.1"
            "MTU" -> "Неверный «MTU»: обычно 1280 или 1420 (или оставьте пустым)"
            else -> "Ошибка в [${e.section?.name ?: "Config"}] $loc: ${e.reason?.name ?: e.message}"
        }
    }

    private val BASE64_KEY_REGEX = Regex("^[A-Za-z0-9+/]{43}=$")

    private val IP_REGEX = Regex(
        """^((25[0-5]|2[0-4]\d|[01]?\d\d?)(\.(25[0-5]|2[0-4]\d|[01]?\d\d?)){3}|([0-9a-fA-F:]+:+[0-9a-fA-F:]*))$"""
    )
}
