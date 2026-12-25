package com.aegiswg.vpn.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aegiswg.vpn.data.TunnelProfile
import com.aegiswg.vpn.ui.components.AddVpnSheet
import com.aegiswg.vpn.ui.components.ImportUrlDialog
import com.aegiswg.vpn.ui.components.ProfileEditorSheet
import com.aegiswg.vpn.ui.screens.HomeScreen
import com.aegiswg.vpn.ui.screens.SettingsScreen
import com.aegiswg.vpn.ui.screens.SplitTunnelScreen
import com.aegiswg.vpn.ui.theme.AegisColors

private enum class MainTab(val label: String, val icon: ImageVector) {
    VPN("VPN", Icons.Rounded.Shield),
    SETTINGS("Настройки", Icons.Rounded.Settings)
}

@Composable
fun AegisApp(
    viewModel: MainViewModel,
    onRequestVpnPermission: () -> Unit,
    onImportConf: () -> Unit,
    onScanQr: () -> Unit,
    onImportQrGallery: () -> Unit,
    onExportProfile: (TunnelProfile) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()
    val isImportingUrl by viewModel.isImportingUrl.collectAsStateWithLifecycle()
    val urlImportError by viewModel.urlImportError.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.VPN) }
    var showSplitTunnel by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var showUrlDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<TunnelProfile?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(state.needsVpnPermission) {
        if (state.needsVpnPermission) {
            viewModel.clearPermissionRequest()
            onRequestVpnPermission()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        containerColor = AegisColors.Background,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = AegisColors.SurfaceElevated,
                    contentColor = AegisColors.TextPrimary
                )
            }
        },
        bottomBar = {
            if (!showSplitTunnel) {
                NavigationBar(
                    containerColor = AegisColors.Surface,
                    contentColor = AegisColors.TextPrimary
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AegisColors.Emerald,
                                selectedTextColor = AegisColors.Emerald,
                                indicatorColor = AegisColors.EmeraldDim,
                                unselectedIconColor = AegisColors.TextMuted,
                                unselectedTextColor = AegisColors.TextMuted
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showSplitTunnel) {
                SplitTunnelScreen(
                    initialMode = state.settings.splitTunnelMode,
                    initialSelectedPackages = state.settings.selectedPackages,
                    apps = installedApps,
                    isLoading = isLoadingApps,
                    onLoadApps = { viewModel.loadInstalledAppsIfNeeded() },
                    getAppIcon = { viewModel.getAppIcon(it) },
                    onBack = { showSplitTunnel = false },
                    onSave = { mode, pkgs -> viewModel.saveSplitTunneling(mode, pkgs) }
                )
            } else {
                when (currentTab) {
                    MainTab.VPN -> HomeScreen(
                        state = state,
                        onToggleConnection = { viewModel.toggleConnection() },
                        onRefreshPing = { viewModel.refreshPing() },
                        onOpenAddSheet = { showAddSheet = true },
                        onImportConf = onImportConf,
                        onScanQr = onScanQr,
                        onSelectProfile = { profile -> viewModel.selectProfile(profile.id) },
                        onEditProfile = { profile ->
                            editingProfile = profile
                            showEditor = true
                        },
                        onExportProfile = onExportProfile,
                        onDeleteProfile = { profile -> viewModel.deleteProfile(profile) },
                        onOpenSettings = { currentTab = MainTab.SETTINGS },
                        onOpenSplitTunnel = { showSplitTunnel = true },
                        onDismissError = { viewModel.clearError() }
                    )

                    MainTab.SETTINGS -> SettingsScreen(
                        state = state,
                        onSelectDnsPreset = { viewModel.setDnsPreset(it) },
                        onSaveCustomDns = { viewModel.setCustomDns(it) },
                        onToggleAutoReconnect = { viewModel.setAutoReconnect(it) },
                        onToggleAutoReconnectOnBoot = { viewModel.setAutoReconnectOnBoot(it) },
                        onOpenSplitTunnel = { showSplitTunnel = true },
                        onShowToast = { viewModel.showToast(it) }
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        AddVpnSheet(
            onDismiss = { showAddSheet = false },
            onImportConf = onImportConf,
            onScanQr = onScanQr,
            onImportQrGallery = onImportQrGallery,
            onImportFromClipboard = { text ->
                viewModel.importFromClipboard(text)
            },
            onImportUrl = {
                viewModel.clearUrlImportError()
                showUrlDialog = true
            },
            onAddManual = {
                editingProfile = null
                showEditor = true
            }
        )
    }

    if (showEditor) {
        ProfileEditorSheet(
            editingProfile = editingProfile,
            onDismiss = { showEditor = false },
            onSave = { id, name, raw -> viewModel.saveProfile(id, name, raw) }
        )
    }

    if (showUrlDialog) {
        ImportUrlDialog(
            isLoading = isImportingUrl,
            errorMessage = urlImportError,
            onDismiss = {
                viewModel.clearUrlImportError()
                showUrlDialog = false
            },
            onImport = { url, name ->
                viewModel.importFromUrl(url, name) {
                    showUrlDialog = false
                }
            }
        )
    }
}
