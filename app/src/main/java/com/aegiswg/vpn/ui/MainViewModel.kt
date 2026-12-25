package com.aegiswg.vpn.ui

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aegiswg.vpn.AegisApplication
import com.aegiswg.vpn.data.AppSettings
import com.aegiswg.vpn.data.ConfigParser
import com.aegiswg.vpn.data.ConfigUrlImporter
import com.aegiswg.vpn.data.DnsPreset
import com.aegiswg.vpn.data.InstalledAppInfo
import com.aegiswg.vpn.data.ParseResult
import com.aegiswg.vpn.data.QrCodeDecoder
import com.aegiswg.vpn.data.SplitTunnelMode
import com.aegiswg.vpn.data.TrafficStats
import com.aegiswg.vpn.data.TunnelProfile
import com.aegiswg.vpn.data.TunnelStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MainUiState(
    val profiles: List<TunnelProfile> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val status: TunnelStatus = TunnelStatus.DISCONNECTED,
    val stats: TrafficStats = TrafficStats(),
    val connectedProfileId: String? = null,
    val errorMessage: String? = null,
    val needsVpnPermission: Boolean = false
) {
    val activeProfile: TunnelProfile?
        get() = profiles.firstOrNull { it.id == settings.activeProfileId } ?: profiles.firstOrNull()
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AegisApplication
    private val repository = app.repository
    private val vpnController = app.vpnController

    val uiState: StateFlow<MainUiState> = combine(
        repository.profiles,
        repository.settings,
        vpnController.status,
        vpnController.stats,
        combine(
            vpnController.connectedProfileId,
            vpnController.errorMessage,
            vpnController.needsVpnPermission
        ) { connectedId, error, needsPerm ->
            Triple(connectedId, error, needsPerm)
        }
    ) { profiles, settings, status, stats, extra ->
        MainUiState(
            profiles = profiles,
            settings = settings,
            status = status,
            stats = stats,
            connectedProfileId = extra.first,
            errorMessage = extra.second,
            needsVpnPermission = extra.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(
            profiles = repository.profiles.value,
            settings = repository.settings.value,
            status = vpnController.status.value,
            stats = vpnController.stats.value,
            connectedProfileId = vpnController.connectedProfileId.value
        )
    )

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(false)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage = _toastMessage.asSharedFlow()

    private val iconCache = mutableMapOf<String, Drawable?>()

    fun toggleConnection() {
        vpnController.toggle()
    }

    fun connectProfile(profileId: String) {
        vpnController.connectActiveOrProfile(profileId)
    }

    fun selectProfile(profileId: String) {
        repository.selectActiveProfile(profileId)
    }

    fun clearError() {
        vpnController.clearError()
    }

    fun clearPermissionRequest() {
        vpnController.clearPermissionRequest()
    }

    fun onVpnPermissionGranted() {
        vpnController.clearPermissionRequest()
        vpnController.connectActiveOrProfile()
    }

    fun refreshPing() {
        vpnController.refreshPingNow()
    }

    fun saveProfile(editingId: String?, name: String, rawConfig: String): String? {
        return when (val result = ConfigParser.parse(rawConfig)) {
            is ParseResult.Error -> result.message
            is ParseResult.Success -> {
                if (editingId == null) {
                    val created = repository.addProfile(name, result.normalizedText)
                    repository.selectActiveProfile(created.id)
                    _toastMessage.tryEmit("Профиль «${created.name}» добавлен")
                } else {
                    val updated = repository.updateProfile(editingId, name, result.normalizedText)
                    if (updated != null && vpnController.connectedProfileId.value == updated.id) {
                        vpnController.restartIfConnected()
                    }
                    _toastMessage.tryEmit("Профиль «${name.ifBlank { updated?.name ?: "" }}» сохранён")
                }
                null
            }
        }
    }

    fun deleteProfile(profile: TunnelProfile) {
        val wasConnected = vpnController.connectedProfileId.value == profile.id
        if (wasConnected) {
            vpnController.disconnect()
        }
        repository.deleteProfile(profile.id)
        _toastMessage.tryEmit("Профиль «${profile.name}» удалён")
    }

    fun importConfigText(suggestedName: String, rawText: String, sourceLabel: String) {
        when (val parsed = ConfigParser.parse(rawText)) {
            is ParseResult.Error -> _toastMessage.tryEmit("$sourceLabel: ${parsed.message}")
            is ParseResult.Success -> {
                val cleanName = suggestedName.removeSuffix(".conf").trim()
                    .ifEmpty { "WG-${repository.profiles.value.size + 1}" }
                val profile = repository.addProfile(cleanName, parsed.normalizedText)
                repository.selectActiveProfile(profile.id)
                _toastMessage.tryEmit("Импортирован профиль «${profile.name}»")
            }
        }
    }

    fun importFromConfUri(uri: Uri, displayName: String?) {
        viewModelScope.launch {
            val content = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Файл недоступен для чтения")
                }
            }
            content.onSuccess { text ->
                val name = displayName?.removeSuffix(".conf")
                    ?: uri.lastPathSegment?.substringAfterLast('/')?.removeSuffix(".conf")
                    ?: "Импорт"
                importConfigText(name, text, "Ошибка импорта")
            }.onFailure { err ->
                _toastMessage.tryEmit(err.message ?: "Не удалось прочитать файл .conf")
            }
        }
    }

    fun importFromQrImageUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                QrCodeDecoder.decodeFromUri(app, uri)
            }
            result.onSuccess { decoded ->
                importConfigText("QR-${repository.profiles.value.size + 1}", decoded, "QR-код")
            }.onFailure {
                _toastMessage.tryEmit("QR-код не найден на выбранном изображении")
            }
        }
    }

    fun setDnsPreset(preset: DnsPreset) {
        repository.updateSettings { it.copy(dnsPreset = preset) }
        if (preset != DnsPreset.CUSTOM) {
            vpnController.restartIfConnected()
            _toastMessage.tryEmit("DNS изменён: ${preset.title}")
        }
    }

    fun setCustomDns(dnsInput: String): Boolean {
        val trimmed = dnsInput.trim()
        if (!ConfigParser.validateDnsList(trimmed)) {
            _toastMessage.tryEmit("Введите корректный IPv4/IPv6 DNS (например, 1.1.1.1, 8.8.8.8)")
            return false
        }
        repository.updateSettings {
            it.copy(dnsPreset = DnsPreset.CUSTOM, customDns = trimmed)
        }
        vpnController.restartIfConnected()
        _toastMessage.tryEmit("Свой DNS сохранён")
        return true
    }

    fun saveSplitTunneling(mode: SplitTunnelMode, packages: Set<String>) {
        if (mode == SplitTunnelMode.INCLUDE && packages.isEmpty()) {
            _toastMessage.tryEmit("Выберите хотя бы одно приложение для режима «Только выбранные»")
            return
        }
        repository.updateSettings {
            it.copy(splitTunnelMode = mode, selectedPackages = packages)
        }
        vpnController.restartIfConnected()
        _toastMessage.tryEmit("Split Tunneling обновлён")
    }

    fun loadInstalledAppsIfNeeded() {
        if (_installedApps.value.isNotEmpty() || _isLoadingApps.value) return
        _isLoadingApps.value = true
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                val pm = app.packageManager
                val ownPkg = app.packageName
                pm.getInstalledApplications(PackageManager.GET_META_DATA)
                    .filter { it.packageName != ownPkg }
                    .map { appInfo ->
                        InstalledAppInfo(
                            packageName = appInfo.packageName,
                            label = pm.getApplicationLabel(appInfo).toString(),
                            isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                        )
                    }
                    .sortedWith(compareBy<InstalledAppInfo> { it.isSystem }.thenBy { it.label.lowercase() })
            }
            _installedApps.value = apps
            _isLoadingApps.value = false
        }
    }

    fun getAppIcon(packageName: String): Drawable? {
        return iconCache.getOrPut(packageName) {
            try {
                app.packageManager.getApplicationIcon(packageName)
            } catch (_: Exception) {
                null
            }
        }
    }

    fun showToast(message: String) {
        _toastMessage.tryEmit(message)
    }

    private val _isImportingUrl = MutableStateFlow(false)
    val isImportingUrl: StateFlow<Boolean> = _isImportingUrl.asStateFlow()

    private val _urlImportError = MutableStateFlow<String?>(null)
    val urlImportError: StateFlow<String?> = _urlImportError.asStateFlow()

    fun clearUrlImportError() {
        _urlImportError.value = null
    }

    fun importFromUrl(
        rawUrl: String,
        customName: String,
        toastOnError: Boolean = false,
        onSuccess: () -> Unit
    ) {
        if (_isImportingUrl.value) return
        _isImportingUrl.value = true
        _urlImportError.value = null
        viewModelScope.launch {
            val downloadResult = ConfigUrlImporter.downloadConfig(rawUrl)
            downloadResult.onSuccess { (suggestedName, content) ->
                when (val parsed = ConfigParser.parse(content)) {
                    is ParseResult.Error -> {
                        val errMsg = "Ошибка конфига: ${parsed.message}"
                        _urlImportError.value = errMsg
                        if (toastOnError) _toastMessage.tryEmit(errMsg)
                    }
                    is ParseResult.Success -> {
                        val finalName = customName.trim().ifEmpty { suggestedName }
                        val profile = repository.addProfile(finalName, parsed.normalizedText)
                        repository.selectActiveProfile(profile.id)
                        _toastMessage.tryEmit("Импортирован профиль «${profile.name}»")
                        onSuccess()
                    }
                }
            }.onFailure { err ->
                val msg = err.message ?: "Не удалось загрузить конфигурацию"
                val friendly = if (msg.contains("CLEARTEXT", ignoreCase = true)) {
                    "Android блокирует http:// без шифрования. Используйте https://"
                } else {
                    msg
                }
                _urlImportError.value = friendly
                if (toastOnError) _toastMessage.tryEmit(friendly)
            }
            _isImportingUrl.value = false
        }
    }

    fun setAutoReconnect(enabled: Boolean) {
        repository.updateSettings { it.copy(autoReconnect = enabled) }
    }

    fun setAutoReconnectOnBoot(enabled: Boolean) {
        repository.updateSettings { it.copy(autoReconnectOnBoot = enabled) }
    }

    fun importFromClipboard(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) {
            _toastMessage.tryEmit("Буфер обмена пуст")
            return
        }
        if (text.startsWith("http://", ignoreCase = true) ||
            text.startsWith("https://", ignoreCase = true)
        ) {
            _toastMessage.tryEmit("Загружаю конфиг по ссылке...")
            importFromUrl(text, customName = "", toastOnError = true) {}
        } else {
            importConfigText("Профиль ${repository.profiles.value.size + 1}", text, "Буфер")
        }
    }
}
