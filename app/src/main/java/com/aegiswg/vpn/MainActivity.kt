package com.aegiswg.vpn

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.aegiswg.vpn.data.TunnelProfile
import com.aegiswg.vpn.ui.AegisApp
import com.aegiswg.vpn.ui.MainViewModel
import com.aegiswg.vpn.ui.QrCaptureActivity
import com.aegiswg.vpn.ui.theme.AegisTheme
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private var pendingExportProfile: TunnelProfile? = null

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onVpnPermissionGranted()
        } else {
            viewModel.showToast("Для работы VPN необходимо разрешение системы")
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Optional enhancement */ }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchQrScanner()
        } else {
            viewModel.showToast("Разрешите доступ к камере для сканирования QR-кода")
        }
    }

    private val confPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importFromConfUri(uri, queryDisplayName(uri))
        }
    }

    private val qrGalleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.importFromQrImageUri(uri)
        }
    }

    private val qrScannerLauncher = registerForActivityResult(ScanContract()) { result ->
        val contents = result.contents
        if (!contents.isNullOrBlank()) {
            viewModel.importConfigText("QR-профиль", contents, "QR-код")
        }
    }

    private val exportConfLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val profile = pendingExportProfile
        pendingExportProfile = null
        if (uri != null && profile != null) {
            runCatching {
                contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(profile.configText)
                } ?: error("Не удалось открыть файл для записи")
            }.onSuccess {
                viewModel.showToast("Профиль «${profile.name}» сохранён")
            }.onFailure {
                viewModel.showToast("Ошибка экспорта файла .conf")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        requestNotificationPermissionIfNeeded()
        handleIncomingConfIntent(intent)

        setContent {
            AegisTheme {
                AegisApp(
                    viewModel = viewModel,
                    onRequestVpnPermission = { requestVpnConsent() },
                    onImportConf = {
                        confPickerLauncher.launch(arrayOf("*/*"))
                    },
                    onScanQr = { startQrScanFlow() },
                    onImportQrGallery = {
                        qrGalleryLauncher.launch("image/*")
                    },
                    onExportProfile = { profile ->
                        pendingExportProfile = profile
                        val safeName = profile.name.replace(Regex("[^a-zA-Z0-9а-яА-ЯёЁ._-]"), "_")
                        exportConfLauncher.launch("$safeName.conf")
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingConfIntent(intent)
    }

    private fun handleIncomingConfIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val uri = intent.data ?: return
            viewModel.importFromConfUri(uri, queryDisplayName(uri))
        }
    }

    private fun requestVpnConsent() {
        val intent = (application as AegisApplication).vpnController.prepareVpnIntent()
        if (intent != null) {
            vpnPermissionLauncher.launch(intent)
        } else {
            viewModel.onVpnPermissionGranted()
        }
    }

    private fun startQrScanFlow() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchQrScanner()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchQrScanner() {
        val options = ScanOptions().apply {
            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            setPrompt(getString(R.string.qr_prompt))
            setBeepEnabled(false)
            setOrientationLocked(true)
            setCaptureActivity(QrCaptureActivity::class.java)
        }
        qrScannerLauncher.launch(options)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }
}
