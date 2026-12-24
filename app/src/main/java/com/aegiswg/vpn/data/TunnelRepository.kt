package com.aegiswg.vpn.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class TunnelRepository(private val storage: SecureStorage) {

    private val _profiles = MutableStateFlow<List<TunnelProfile>>(emptyList())
    val profiles: StateFlow<List<TunnelProfile>> = _profiles.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    init {
        loadFromDisk()
    }

    @Synchronized
    fun addProfile(name: String, configText: String): TunnelProfile {
        val normalized = ConfigParser.normalizeConfigText(configText)
        val profile = TunnelProfile(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifEmpty { "Профиль ${_profiles.value.size + 1}" },
            configText = normalized,
            createdAt = System.currentTimeMillis()
        )
        val updated = _profiles.value + profile
        _profiles.value = updated
        if (_settings.value.activeProfileId == null) {
            _settings.value = _settings.value.copy(activeProfileId = profile.id)
        }
        persist()
        return profile
    }

    @Synchronized
    fun updateProfile(id: String, name: String, configText: String): TunnelProfile? {
        val normalized = ConfigParser.normalizeConfigText(configText)
        var result: TunnelProfile? = null
        val updated = _profiles.value.map { profile ->
            if (profile.id == id) {
                val edited = profile.copy(
                    name = name.trim().ifEmpty { profile.name },
                    configText = normalized
                )
                result = edited
                edited
            } else {
                profile
            }
        }
        _profiles.value = updated
        persist()
        return result
    }

    @Synchronized
    fun deleteProfile(id: String) {
        val updated = _profiles.value.filterNot { it.id == id }
        _profiles.value = updated
        if (_settings.value.activeProfileId == id) {
            _settings.value = _settings.value.copy(activeProfileId = updated.firstOrNull()?.id)
        }
        persist()
    }

    @Synchronized
    fun selectActiveProfile(id: String) {
        if (_profiles.value.any { it.id == id }) {
            _settings.value = _settings.value.copy(activeProfileId = id)
            persist()
        }
    }

    @Synchronized
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _settings.value = transform(_settings.value)
        persist()
    }

    fun getActiveProfile(): TunnelProfile? {
        val currentId = _settings.value.activeProfileId
        return _profiles.value.firstOrNull { it.id == currentId } ?: _profiles.value.firstOrNull()
    }

    fun getProfileById(id: String): TunnelProfile? = _profiles.value.firstOrNull { it.id == id }

    private fun loadFromDisk() {
        val raw = try {
            storage.read()
        } catch (_: Exception) {
            null
        } ?: return

        try {
            val root = JSONObject(raw)
            val profilesArray = root.optJSONArray("profiles") ?: JSONArray()
            val loadedProfiles = buildList {
                for (i in 0 until profilesArray.length()) {
                    val obj = profilesArray.getJSONObject(i)
                    add(
                        TunnelProfile(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            configText = obj.getString("configText"),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val settingsObj = root.optJSONObject("settings") ?: JSONObject()
            val dnsName = settingsObj.optString("dnsPreset", DnsPreset.CONFIG_DEFAULT.name)
            val dnsPreset = DnsPreset.entries.firstOrNull { it.name == dnsName }
                ?: DnsPreset.CONFIG_DEFAULT

            val splitName = settingsObj.optString("splitTunnelMode", SplitTunnelMode.ALL_APPS.name)
            val splitMode = SplitTunnelMode.entries.firstOrNull { it.name == splitName }
                ?: SplitTunnelMode.ALL_APPS

            val pkgsArray = settingsObj.optJSONArray("selectedPackages") ?: JSONArray()
            val pkgs = buildSet {
                for (i in 0 until pkgsArray.length()) {
                    add(pkgsArray.getString(i))
                }
            }

            val activeId = settingsObj.optString("activeProfileId", "")
                .takeIf { it.isNotEmpty() && loadedProfiles.any { p -> p.id == it } }
                ?: loadedProfiles.firstOrNull()?.id

            _profiles.value = loadedProfiles
            _settings.value = AppSettings(
                dnsPreset = dnsPreset,
                customDns = settingsObj.optString("customDns", ""),
                splitTunnelMode = splitMode,
                selectedPackages = pkgs,
                activeProfileId = activeId,
                autoReconnect = settingsObj.optBoolean("autoReconnect", true),
                autoReconnectOnBoot = settingsObj.optBoolean("autoReconnectOnBoot", false),
                desiredConnected = settingsObj.optBoolean("desiredConnected", false)
            )
        } catch (_: Exception) {
            // Leave empty defaults if corrupted
        }
    }

    private fun persist() {
        val root = JSONObject()
        val profilesArray = JSONArray()
        for (p in _profiles.value) {
            profilesArray.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("configText", p.configText)
                    .put("createdAt", p.createdAt)
            )
        }
        root.put("profiles", profilesArray)

        val s = _settings.value
        val pkgsArray = JSONArray()
        s.selectedPackages.sorted().forEach { pkgsArray.put(it) }

        val settingsObj = JSONObject()
            .put("dnsPreset", s.dnsPreset.name)
            .put("customDns", s.customDns)
            .put("splitTunnelMode", s.splitTunnelMode.name)
            .put("selectedPackages", pkgsArray)
            .put("activeProfileId", s.activeProfileId ?: "")
            .put("autoReconnect", s.autoReconnect)
            .put("autoReconnectOnBoot", s.autoReconnectOnBoot)
            .put("desiredConnected", s.desiredConnected)

        root.put("settings", settingsObj)
        storage.write(root.toString())
    }
}
