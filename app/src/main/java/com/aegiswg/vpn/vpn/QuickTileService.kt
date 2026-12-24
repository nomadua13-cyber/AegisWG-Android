package com.aegiswg.vpn.vpn

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.aegiswg.vpn.AegisApplication
import com.aegiswg.vpn.MainActivity
import com.aegiswg.vpn.data.TunnelStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class QuickTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observerJob: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        val app = application as? AegisApplication ?: return
        updateTile(
            app.vpnController.status.value,
            app.repository.getActiveProfile()?.name
        )
        observerJob?.cancel()
        observerJob = scope.launch {
            combine(
                app.vpnController.status,
                app.repository.settings,
                app.repository.profiles
            ) { status, _, _ ->
                status to app.repository.getActiveProfile()?.name
            }.collect { (status, profileName) ->
                updateTile(status, profileName)
            }
        }
    }

    override fun onStopListening() {
        observerJob?.cancel()
        observerJob = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val app = application as? AegisApplication ?: return
        val controller = app.vpnController

        // If no profile exists or VPN system permission has not been granted yet, open the app.
        if (app.repository.getActiveProfile() == null || controller.prepareVpnIntent() != null) {
            openMainActivity()
            return
        }

        if (isLocked) {
            unlockAndRun { controller.toggle() }
        } else {
            controller.toggle()
        }
    }

    private fun openMainActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = android.app.PendingIntent.getActivity(
                this,
                42,
                intent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun updateTile(status: TunnelStatus, profileName: String?) {
        val tile = qsTile ?: return
        tile.label = profileName ?: "AegisWG VPN"

        when (status) {
            TunnelStatus.CONNECTED -> {
                tile.state = Tile.STATE_ACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Подключено"
                }
            }

            TunnelStatus.CONNECTING -> {
                tile.state = Tile.STATE_ACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Подключение..."
                }
            }

            TunnelStatus.DISCONNECTING -> {
                tile.state = Tile.STATE_INACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Отключение..."
                }
            }

            TunnelStatus.ERROR -> {
                tile.state = Tile.STATE_INACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Ошибка"
                }
            }

            TunnelStatus.DISCONNECTED -> {
                tile.state = if (profileName == null) Tile.STATE_UNAVAILABLE else Tile.STATE_INACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = if (profileName == null) "Нет профиля" else "Отключено"
                }
            }
        }
        tile.updateTile()
    }
}
