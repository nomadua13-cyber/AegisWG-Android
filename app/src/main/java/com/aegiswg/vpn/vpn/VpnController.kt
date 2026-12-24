package com.aegiswg.vpn.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.service.quicksettings.TileService
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.aegiswg.vpn.MainActivity
import com.aegiswg.vpn.R
import com.aegiswg.vpn.data.ConfigParser
import com.aegiswg.vpn.data.TrafficStats
import com.aegiswg.vpn.data.TunnelProfile
import com.aegiswg.vpn.data.TunnelRepository
import com.aegiswg.vpn.data.TunnelStatus
import com.aegiswg.vpn.util.Formatters
import com.aegiswg.vpn.util.PingHelper
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class VpnController(
    private val context: Context,
    private val repository: TunnelRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val backend: GoBackend by lazy { GoBackend(context.applicationContext) }
    private val mutex = Mutex()
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _status = MutableStateFlow(TunnelStatus.DISCONNECTED)
    val status: StateFlow<TunnelStatus> = _status.asStateFlow()

    private val _stats = MutableStateFlow(TrafficStats())
    val stats: StateFlow<TrafficStats> = _stats.asStateFlow()

    private val _connectedProfileId = MutableStateFlow<String?>(null)
    val connectedProfileId: StateFlow<String?> = _connectedProfileId.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _needsVpnPermission = MutableStateFlow(false)
    val needsVpnPermission: StateFlow<Boolean> = _needsVpnPermission.asStateFlow()

    private var activeTunnel: WireGuardTunnel? = null
    private var monitorJob: Job? = null
    private var pingJob: Job? = null
    private var reconnectJob: Job? = null
    private var connectedAtMs: Long = 0L
    private var lastRxBytes: Long = 0L
    private var lastTxBytes: Long = 0L
    private var lastSampleMs: Long = 0L
    @Volatile
    private var explicitDisconnect = false
    @Volatile
    private var hadNetworkLoss = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (hadNetworkLoss) {
                hadNetworkLoss = false
                scheduleAutoReconnect(delayMs = 1500L)
            }
        }

        override fun onLost(network: Network) {
            if (_status.value == TunnelStatus.CONNECTED || repository.settings.value.desiredConnected) {
                hadNetworkLoss = true
            }
        }
    }

    init {
        ensureNotificationChannel()
        registerNetworkCallback()
    }

    fun prepareVpnIntent(): Intent? = GoBackend.VpnService.prepare(context)

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearPermissionRequest() {
        _needsVpnPermission.value = false
    }

    fun onBootOrPackageReplaced() {
        val settings = repository.settings.value
        if (!settings.autoReconnectOnBoot || !settings.desiredConnected) return
        if (prepareVpnIntent() != null) return
        if (repository.getActiveProfile() == null) return
        scheduleAutoReconnect(delayMs = 3000L)
    }

    fun connectActiveOrProfile(profileId: String? = null) {
        scope.launch {
            val target = if (profileId != null) {
                repository.getProfileById(profileId)
            } else {
                repository.getActiveProfile()
            }

            if (target == null) {
                _errorMessage.value = "Сначала добавьте хотя бы один профиль WireGuard"
                _status.value = TunnelStatus.ERROR
                notifyTileUpdate()
                return@launch
            }

            repository.selectActiveProfile(target.id)
            connectInternal(target)
        }
    }

    fun disconnect() {
        scope.launch {
            disconnectInternal(userInitiated = true)
        }
    }

    fun toggle() {
        scope.launch {
            when (_status.value) {
                TunnelStatus.CONNECTED, TunnelStatus.CONNECTING -> disconnectInternal(userInitiated = true)
                else -> {
                    val active = repository.getActiveProfile()
                    if (active == null) {
                        _errorMessage.value = "Нет выбранного профиля WireGuard"
                        _status.value = TunnelStatus.ERROR
                        notifyTileUpdate()
                    } else {
                        connectInternal(active)
                    }
                }
            }
        }
    }

    /**
     * Re-applies DNS or Split Tunneling settings immediately if a tunnel is currently running.
     */
    fun restartIfConnected() {
        val currentId = _connectedProfileId.value ?: return
        if (_status.value != TunnelStatus.CONNECTED) return
        scope.launch {
            val profile = repository.getProfileById(currentId) ?: return@launch
            connectInternal(profile, forceReconnect = true)
        }
    }

    fun refreshPingNow() {
        if (_status.value != TunnelStatus.CONNECTED) return
        scope.launch {
            val preferredDns = repository.settings.value.effectiveDnsOverride()
                ?: _connectedProfileId.value
                    ?.let { repository.getProfileById(it) }
                    ?.let { ConfigParser.extractSummary(it.configText)?.dnsServers }
            val rtt = PingHelper.measureTunnelPingMs(preferredDns)
            _stats.value = _stats.value.copy(pingMs = rtt)
        }
    }

    private fun scheduleAutoReconnect(delayMs: Long) {
        val settings = repository.settings.value
        if (!settings.autoReconnect || !settings.desiredConnected || explicitDisconnect) return
        if (prepareVpnIntent() != null) return
        val profile = repository.getActiveProfile() ?: return

        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(delayMs)
            val currentSettings = repository.settings.value
            if (!currentSettings.autoReconnect || !currentSettings.desiredConnected || explicitDisconnect) {
                return@launch
            }
            if (_status.value == TunnelStatus.CONNECTED || _status.value == TunnelStatus.CONNECTING) {
                return@launch
            }
            connectInternal(profile, forceReconnect = true)
        }
    }

    private suspend fun connectInternal(profile: TunnelProfile, forceReconnect: Boolean = false) {
        mutex.withLock {
            if (prepareVpnIntent() != null) {
                _needsVpnPermission.value = true
                _status.value = TunnelStatus.DISCONNECTED
                notifyTileUpdate()
                return
            }

            if (!forceReconnect &&
                _status.value == TunnelStatus.CONNECTED &&
                _connectedProfileId.value == profile.id
            ) {
                return
            }

            reconnectJob?.cancel()
            explicitDisconnect = false
            repository.updateSettings { it.copy(desiredConnected = true) }

            _errorMessage.value = null
            _status.value = TunnelStatus.CONNECTING
            updateNotification(profile.name, TunnelStatus.CONNECTING, TrafficStats())
            notifyTileUpdate()

            try {
                activeTunnel?.let { previous ->
                    try {
                        backend.setState(previous, Tunnel.State.DOWN, null)
                    } catch (_: Exception) {
                        // Best-effort cleanup
                    }
                }
                stopMonitors()

                val settings = repository.settings.value
                val effectiveConfig = ConfigParser.buildEffectiveConfig(
                    rawConfig = profile.configText,
                    dnsOverride = settings.effectiveDnsOverride(),
                    splitTunnelMode = settings.splitTunnelMode,
                    selectedPackages = settings.selectedPackages
                )

                val tunnelName = ConfigParser.sanitizeTunnelName(profile.name)
                val tunnel = WireGuardTunnel(tunnelName) { state ->
                    if (state == Tunnel.State.DOWN && _connectedProfileId.value == profile.id &&
                        _status.value == TunnelStatus.CONNECTED
                    ) {
                        stopMonitors()
                        _connectedProfileId.value = null
                        _stats.value = TrafficStats()
                        _status.value = TunnelStatus.DISCONNECTED
                        cancelNotification()
                        notifyTileUpdate()
                        if (!explicitDisconnect) {
                            scheduleAutoReconnect(delayMs = 2500L)
                        }
                    }
                }

                activeTunnel = tunnel
                _connectedProfileId.value = profile.id
                backend.setState(tunnel, Tunnel.State.UP, effectiveConfig)

                connectedAtMs = System.currentTimeMillis()
                lastRxBytes = 0L
                lastTxBytes = 0L
                lastSampleMs = connectedAtMs
                _stats.value = TrafficStats()
                _status.value = TunnelStatus.CONNECTED

                updateNotification(profile.name, TunnelStatus.CONNECTED, _stats.value)
                startMonitors(tunnel, profile)
                notifyTileUpdate()
            } catch (e: Exception) {
                stopMonitors()
                activeTunnel = null
                _connectedProfileId.value = null
                _stats.value = TrafficStats()
                _status.value = TunnelStatus.ERROR
                _errorMessage.value = e.message ?: "Не удалось установить WireGuard-соединение"
                cancelNotification()
                notifyTileUpdate()
                if (!explicitDisconnect && repository.settings.value.autoReconnect) {
                    scheduleAutoReconnect(delayMs = 5000L)
                }
            }
        }
    }

    private suspend fun disconnectInternal(userInitiated: Boolean) {
        mutex.withLock {
            reconnectJob?.cancel()
            if (userInitiated) {
                explicitDisconnect = true
                hadNetworkLoss = false
                repository.updateSettings { it.copy(desiredConnected = false) }
            }

            if (_status.value == TunnelStatus.DISCONNECTED && activeTunnel == null) {
                return
            }
            _status.value = TunnelStatus.DISCONNECTING
            notifyTileUpdate()

            stopMonitors()
            try {
                activeTunnel?.let { tunnel ->
                    backend.setState(tunnel, Tunnel.State.DOWN, null)
                }
            } catch (_: Exception) {
                // Ensure UI transitions back to disconnected
            } finally {
                activeTunnel = null
                _connectedProfileId.value = null
                _stats.value = TrafficStats()
                _status.value = TunnelStatus.DISCONNECTED
                cancelNotification()
                notifyTileUpdate()
            }
        }
    }

    private fun startMonitors(tunnel: WireGuardTunnel, profile: TunnelProfile) {
        stopMonitors()
        monitorJob = scope.launch {
            while (isActive && _status.value == TunnelStatus.CONNECTED) {
                delay(1000L)
                try {
                    val wgStats = backend.getStatistics(tunnel)
                    val rx = wgStats.totalRx()
                    val tx = wgStats.totalTx()
                    val now = System.currentTimeMillis()
                    val elapsedMs = (now - lastSampleMs).coerceAtLeast(1L)

                    val rxSpeed = ((rx - lastRxBytes).coerceAtLeast(0L) * 1000L) / elapsedMs
                    val txSpeed = ((tx - lastTxBytes).coerceAtLeast(0L) * 1000L) / elapsedMs

                    val latestHandshake = wgStats.peers()
                        .mapNotNull { key -> wgStats.peer(key)?.latestHandshakeEpochMillis }
                        .maxOrNull() ?: 0L

                    lastRxBytes = rx
                    lastTxBytes = tx
                    lastSampleMs = now

                    val durationSec = ((now - connectedAtMs) / 1000L).coerceAtLeast(0L)
                    val updated = _stats.value.copy(
                        rxBytes = rx,
                        txBytes = tx,
                        rxSpeedBps = rxSpeed,
                        txSpeedBps = txSpeed,
                        sessionSeconds = durationSec,
                        latestHandshakeMs = latestHandshake
                    )
                    _stats.value = updated
                    updateNotification(profile.name, TunnelStatus.CONNECTED, updated)
                } catch (_: Exception) {
                    // Ignore transient stats polling errors while tunnel settles
                }
            }
        }

        pingJob = scope.launch {
            delay(800L)
            while (isActive && _status.value == TunnelStatus.CONNECTED) {
                val preferredDns = repository.settings.value.effectiveDnsOverride()
                    ?: ConfigParser.extractSummary(profile.configText)?.dnsServers
                val rtt = PingHelper.measureTunnelPingMs(preferredDns)
                _stats.value = _stats.value.copy(pingMs = rtt)
                delay(8000L)
            }
        }
    }

    private fun stopMonitors() {
        monitorJob?.cancel()
        monitorJob = null
        pingJob?.cancel()
        pingJob = null
    }

    private fun registerNetworkCallback() {
        val cm = connectivityManager ?: return
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, networkCallback)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun canPostNotifications(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }

    private fun updateNotification(profileName: String, state: TunnelStatus, stats: TrafficStats) {
        if (!canPostNotifications()) return

        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val disconnectIntent = PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, VpnActionReceiver::class.java).apply {
                action = VpnActionReceiver.ACTION_DISCONNECT
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = when (state) {
            TunnelStatus.CONNECTING -> "Подключение к $profileName..."
            TunnelStatus.CONNECTED -> {
                val pingPart = stats.pingMs?.let { " • $it мс" } ?: ""
                "↓ ${Formatters.formatSpeed(stats.rxSpeedBps)}  ↑ ${Formatters.formatSpeed(stats.txSpeedBps)}$pingPart"
            }
            else -> profileName
        }

        val notification: Notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_vpn_shield)
            .setContentTitle(
                if (state == TunnelStatus.CONNECTED) "AegisWG • Защищено ($profileName)"
                else "AegisWG • Подключение..."
            )
            .setContentText(contentText)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .addAction(
                R.drawable.ic_vpn_shield,
                context.getString(R.string.action_disconnect),
                disconnectIntent
            )
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun cancelNotification() {
        notificationManager.cancel(NOTIFICATION_ID)
    }

    private fun notifyTileUpdate() {
        try {
            TileService.requestListeningState(
                context,
                ComponentName(context, QuickTileService::class.java)
            )
        } catch (_: Exception) {
            // Safe ignore on older OEMs
        }
    }

    companion object {
        private const val CHANNEL_ID = "aegiswg_status"
        private const val NOTIFICATION_ID = 1001
    }
}
