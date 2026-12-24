package com.aegiswg.vpn

import android.app.Application
import com.aegiswg.vpn.data.SecureStorage
import com.aegiswg.vpn.data.TunnelRepository
import com.aegiswg.vpn.vpn.VpnController

class AegisApplication : Application() {

    lateinit var repository: TunnelRepository
        private set

    lateinit var vpnController: VpnController
        private set

    override fun onCreate() {
        super.onCreate()
        val storage = SecureStorage(this)
        repository = TunnelRepository(storage)
        vpnController = VpnController(this, repository)
    }
}
