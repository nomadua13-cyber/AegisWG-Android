package com.aegiswg.vpn.data

enum class DnsPreset(
    val title: String,
    val subtitle: String,
    val addresses: String
) {
    CONFIG_DEFAULT("Из конфига", "Использовать DNS из профиля .conf", ""),
    CLOUDFLARE("Cloudflare", "Быстрый • 1.1.1.1", "1.1.1.1, 1.0.0.1"),
    CLOUDFLARE_SECURITY("Cloudflare Security", "Защита от угроз • 1.1.1.2", "1.1.1.2, 1.0.0.2"),
    ADGUARD("AdGuard DNS", "Блокировка рекламы и трекеров", "94.140.14.14, 94.140.15.15"),
    QUAD9("Quad9", "Безопасность и приватность • 9.9.9.9", "9.9.9.9, 149.112.112.112"),
    GOOGLE("Google DNS", "Стабильный • 8.8.8.8", "8.8.8.8, 8.8.4.4"),
    CUSTOM("Свой DNS", "Указать IP-адреса вручную", "")
}

enum class SplitTunnelMode(
    val title: String,
    val subtitle: String
) {
    ALL_APPS("Все приложения", "Весь трафик устройства идёт через VPN"),
    EXCLUDE("Кроме выбранных", "Выбранные приложения работают напрямую без VPN"),
    INCLUDE("Только выбранные", "Через VPN идут только отмеченные приложения")
}

enum class TunnelStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    DISCONNECTING,
    ERROR
}

data class TunnelProfile(
    val id: String,
    val name: String,
    val configText: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class ConfigSummary(
    val interfaceAddress: String,
    val dnsServers: String,
    val mtu: String,
    val endpoint: String,
    val peerPublicKey: String,
    val allowedIps: String,
    val persistentKeepalive: String,
    val peerCount: Int
)

data class AppSettings(
    val dnsPreset: DnsPreset = DnsPreset.CONFIG_DEFAULT,
    val customDns: String = "",
    val splitTunnelMode: SplitTunnelMode = SplitTunnelMode.ALL_APPS,
    val selectedPackages: Set<String> = emptySet(),
    val activeProfileId: String? = null,
    val autoReconnect: Boolean = true,
    val autoReconnectOnBoot: Boolean = false,
    val desiredConnected: Boolean = false
) {
    fun effectiveDnsOverride(): String? = when (dnsPreset) {
        DnsPreset.CONFIG_DEFAULT -> null
        DnsPreset.CUSTOM -> customDns.trim().takeIf { it.isNotEmpty() }
        else -> dnsPreset.addresses
    }
}

data class TrafficStats(
    val rxBytes: Long = 0L,
    val txBytes: Long = 0L,
    val rxSpeedBps: Long = 0L,
    val txSpeedBps: Long = 0L,
    val sessionSeconds: Long = 0L,
    val pingMs: Int? = null,
    val latestHandshakeMs: Long = 0L
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSystem: Boolean
)

data class ManualConfigDraft(
    val name: String = "",
    val privateKey: String = "",
    val address: String = "10.0.0.2/32",
    val dns: String = "1.1.1.1",
    val mtu: String = "",
    val peerPublicKey: String = "",
    val presharedKey: String = "",
    val endpoint: String = "",
    val allowedIps: String = "0.0.0.0/0, ::/0",
    val persistentKeepalive: String = "25"
)
