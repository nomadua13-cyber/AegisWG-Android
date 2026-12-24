package com.aegiswg.vpn.vpn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aegiswg.vpn.AegisApplication

class VpnActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? AegisApplication ?: return
        when (intent.action) {
            ACTION_DISCONNECT -> app.vpnController.disconnect()
            ACTION_CONNECT -> app.vpnController.connectActiveOrProfile()
        }
    }

    companion object {
        const val ACTION_DISCONNECT = "com.aegiswg.vpn.ACTION_DISCONNECT"
        const val ACTION_CONNECT = "com.aegiswg.vpn.ACTION_CONNECT"
    }
}
