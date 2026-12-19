package com.phonekey.vpn.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.VpnService
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.phonekey.vpn.R
import com.phonekey.vpn.SecureCaptureActivity
import com.phonekey.vpn.domain.model.ProtocolPolicy
import com.phonekey.vpn.data.parser.ConfigTexts
import com.phonekey.vpn.domain.model.TunnelStatus
import com.phonekey.vpn.domain.model.VpnProfile
import com.phonekey.vpn.ui.home.HomeScreen
import com.phonekey.vpn.ui.profiles.AddConfigScreen
import com.phonekey.vpn.ui.profiles.DeleteDialog
import com.phonekey.vpn.ui.profiles.EditConfigScreen
import com.phonekey.vpn.ui.profiles.ProfilesScreen
import com.phonekey.vpn.ui.profiles.ProviderConfigScreen
import com.phonekey.vpn.ui.profiles.QrDialog
import com.phonekey.vpn.data.store.InstalledApps
import com.phonekey.vpn.ui.settings.SettingsScreen
import com.phonekey.vpn.ui.theme.PhoneKeyTheme

private data class Tab(val route: String, val label: String, val icon: Int)

private val tabs = listOf(
    Tab("home", "Home", R.drawable.ic_power),
    Tab("profiles", "Profiles", R.drawable.ic_key_small),
    Tab("settings", "Settings", R.drawable.ic_settings),
)

@Composable
fun PhoneKeyRoot(
    connectTick: Int = 0,
    vm: PhoneKeyViewModel = viewModel(),
    incomingUris: List<Uri> = emptyList(),
    onIncomingHandled: () -> Unit = {},
) {
    PhoneKeyTheme {
        val context = LocalContext.current
        val nav = rememberNavController()
        val snackbar = remember { SnackbarHostState() }
        val session by vm.session.collectAsStateWithLifecycle()
        val profiles by vm.profiles.collectAsStateWithLifecycle()
        val broken by vm.brokenProfiles.collectAsStateWithLifecycle()
        val profilesLoading by vm.profilesLoading.collectAsStateWithLifecycle()
        val profileError by vm.profileError.collectAsStateWithLifecycle()
        val recoveryAvailable by vm.recoveryAvailable.collectAsStateWithLifecycle()
        val duplicate by vm.pendingDuplicate.collectAsStateWithLifecycle()
        val importResults by vm.fileImportResults.collectAsStateWithLifecycle()
        var pendingFiles by rememberSaveable { mutableStateOf(arrayListOf<Uri>()) }
        val filesToConfirm = incomingUris.ifEmpty { pendingFiles }
        fun clearPendingFiles() {
            pendingFiles = arrayListOf()
            onIncomingHandled()
        }
        var confirmRecovery by remember { mutableStateOf(false) }
        val settings by vm.settings.collectAsStateWithLifecycle()
        val selected by vm.selected.collectAsStateWithLifecycle()
        val backStack by nav.currentBackStackEntryAsState()
        val route = backStack?.destination?.route ?: "home"
        var pendingConnect by rememberSaveable { mutableStateOf(false) }
        var pendingLocalNetwork by rememberSaveable { mutableStateOf(false) }
        var qrProfile by remember { mutableStateOf<VpnProfile?>(null) }
        var deleteProfile by remember { mutableStateOf<VpnProfile?>(null) }
        var askedLaunchConnect by rememberSaveable { mutableStateOf(false) }
        var handledConnectTick by rememberSaveable { mutableStateOf(0) }
        fun needsLocalNetwork() = selected?.let { profile ->
            ConfigTexts.endpoints(profile.rawConfig).any { ProtocolPolicy.needsLocalNetwork(it) }
        } == true

        val vpnPermission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK && pendingConnect) vm.connectSelected()
            else if (pendingConnect) vm.note("VPN permission is required to connect.")
            pendingConnect = false
        }
        fun continueConnect() {
            val prepare = VpnService.prepare(context)
            if (prepare != null) {
                pendingConnect = true
                vpnPermission.launch(prepare)
            } else {
                vm.connectSelected()
            }
        }
        val localNetwork = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            pendingLocalNetwork = false
            if (!granted && needsLocalNetwork()) {
                vm.note("Local network access is required for this profile’s LAN server.")
            } else {
                continueConnect()
            }
        }
        val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            if (uris.isNotEmpty()) pendingFiles = ArrayList(uris)
        }
        val scan = rememberLauncherForActivityResult(ScanContract()) { result ->
            result.contents?.let { vm.importQr(it) }
        }
        lateinit var launchScan: () -> Unit
        val camera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) launchScan() else vm.note("Camera permission is only used to scan a config QR code.")
        }
        launchScan = {
            scan.launch(
                ScanOptions().apply {
                    setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                    setPrompt("Scan a WireGuard config")
                    setBeepEnabled(false)
                    setOrientationLocked(false)
                    setCaptureActivity(SecureCaptureActivity::class.java)
                },
            )
        }
        val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
        val exportFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            vm.exportTo(uri)
        }
        val importBundle = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            if (uris.isNotEmpty()) pendingFiles = ArrayList(uris)
        }

        fun startScan() {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
            if (granted) launchScan() else camera.launch(Manifest.permission.CAMERA)
        }

        fun connect() {
            if (pendingConnect || pendingLocalNetwork) return
            if (
                Build.VERSION.SDK_INT >= 37 &&
                needsLocalNetwork() &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_LOCAL_NETWORK) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                pendingLocalNetwork = true
                localNetwork.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                return
            }
            continueConnect()
        }

        LaunchedEffect(Unit) {
            if (Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        LaunchedEffect(connectTick, profilesLoading, selected?.id) {
            if (connectTick <= handledConnectTick || profilesLoading || selected == null) return@LaunchedEffect
            handledConnectTick = connectTick
            connect()
        }
        LaunchedEffect(settings.autoConnectOnLaunch, selected?.id, profilesLoading) {
            if (askedLaunchConnect || profilesLoading || !settings.autoConnectOnLaunch || selected == null) return@LaunchedEffect
            askedLaunchConnect = true
            if (session.status == TunnelStatus.DISCONNECTED && VpnService.prepare(context) == null) {
                connect()
            }
        }
        LaunchedEffect(Unit) {
            vm.banner.collect { message ->
                if (message != null) {
                    snackbar.showSnackbar(message)
                    vm.dismissBanner()
                }
            }
        }

        val showBars = route == "home" || route == "profiles" || route == "settings"
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (showBars) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = route == tab.route,
                                onClick = {
                                    nav.navigate(tab.route) {
                                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (route == "profiles") {
                    FloatingActionButton(onClick = { nav.navigate("add") }) {
                        Icon(painterResource(R.drawable.ic_add), contentDescription = "Add profile")
                    }
                }
            },
        ) { padding ->
            NavHost(nav, startDestination = "home", modifier = Modifier.padding(padding)) {
                composable("home") {
                    HomeScreen(
                        session = session,
                        selected = selected,
                        profileNotice = when {
                            profilesLoading -> "Loading profiles…"
                            broken.isNotEmpty() ->
                                "Could not open ${broken.size} profile(s): " +
                                    broken.joinToString { it.name } +
                                    ". The encrypted file was kept."
                            !profileError.isNullOrBlank() -> profileError
                            else -> null
                        },
                        onRecoverStorage = if (recoveryAvailable) ({ confirmRecovery = true }) else null,
                        onToggle = {
                            if (session.status == TunnelStatus.CONNECTED || session.status == TunnelStatus.CONNECTING || session.killSwitchHold || session.reconnecting) {
                                vm.disconnect()
                            } else if (selected == null) {
                                nav.navigate("profiles")
                            } else {
                                connect()
                            }
                        },
                        onChooseProfile = { nav.navigate("profiles") },
                    )
                }
                composable("profiles") {
                    ProfilesScreen(
                        profiles = profiles,
                        selectedId = settings.selectedProfileId,
                        onSelect = vm::select,
                        onEdit = { nav.navigate("edit/$it") },
                        onDelete = { id -> deleteProfile = profiles.firstOrNull { it.id == id } },
                        onQr = { qrProfile = it },
                        onAdd = { nav.navigate("add") },
                        onProviders = { nav.navigate("providers") },
                    )
                }
                composable("settings") {
                    SettingsScreen(
                        settings = settings,
                        apps = remember { InstalledApps.list(context) },
                        onChange = vm::updateSettings,
                        onExport = { exportFile.launch("phonekey-profiles.json") },
                        onImport = { importBundle.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    )
                }
                composable("add") {
                    AddConfigScreen(
                        vm = vm,
                        onBack = { nav.popBackStack() },
                        onFile = {
                            openFile.launch(arrayOf("*/*", "text/plain", "application/json"))
                        },
                        onQr = { startScan() },
                        onProviders = {
                            nav.navigate("providers") { popUpTo("add") { inclusive = true } }
                        },
                    )
                }
                composable("providers") {
                    ProviderConfigScreen(
                        vm = vm,
                        onBack = { nav.popBackStack() },
                        onFile = { openFile.launch(arrayOf("*/*")) },
                        onQr = { startScan() },
                    )
                }
                composable("edit/{id}") { entry ->
                    val id = entry.arguments?.getString("id")
                    EditConfigScreen(
                        vm = vm,
                        profile = profiles.firstOrNull { it.id == id },
                        onBack = { nav.popBackStack() },
                    )
                }
            }
        }
        if (filesToConfirm.isNotEmpty()) {
            AlertDialog(
                onDismissRequest = { clearPendingFiles() },
                title = { Text("Import selected files?") },
                text = { Text("Import ${filesToConfirm.size} selected content document(s). PhoneKey will validate each and show the result. Matching configs can be skipped or replaced; profile lists skip matching entries.") },
                confirmButton = { TextButton(onClick = {
                    val files = filesToConfirm.toList()
                    clearPendingFiles()
                    vm.importUris(files, replaceDuplicates = false)
                }) { Text("Skip duplicates") } },
                dismissButton = {
                    Column {
                        TextButton(onClick = {
                            val files = filesToConfirm.toList()
                            clearPendingFiles()
                            vm.importUris(files, replaceDuplicates = true)
                        }) { Text("Replace duplicates") }
                        TextButton(onClick = { clearPendingFiles() }) { Text("Cancel") }
                    }
                },
            )
        }
        importResults?.let { results ->
            AlertDialog(
                onDismissRequest = { vm.dismissFileImportResults() },
                title = { Text("Import results") },
                text = {
                    Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                        Text(results.joinToString("\n\n"))
                    }
                },
                confirmButton = { TextButton(onClick = { vm.dismissFileImportResults() }) { Text("Close") } },
            )
        }
        duplicate?.let { match ->
            AlertDialog(
                onDismissRequest = { vm.resolveDuplicate(false) },
                title = { Text("Matching profile already exists") },
                text = { Text("This config matches ${match.existing.name}. Skip it or replace that saved profile?") },
                confirmButton = { TextButton(onClick = { vm.resolveDuplicate(true) }) { Text("Replace") } },
                dismissButton = { TextButton(onClick = { vm.resolveDuplicate(false) }) { Text("Skip") } },
            )
        }
        if (confirmRecovery) {
            AlertDialog(
                onDismissRequest = { confirmRecovery = false },
                title = { Text("Move unreadable profiles aside?") },
                text = { Text("PhoneKey will create an encrypted backup of the current file before resetting profile storage. If a backup cannot be created, the original file is kept. You will need to import profiles again.") },
                confirmButton = { TextButton(onClick = { confirmRecovery = false; vm.recoverProfiles() }) { Text("Back up and reset") } },
                dismissButton = { TextButton(onClick = { confirmRecovery = false }) { Text("Cancel") } },
            )
        }
        QrDialog(qrProfile) { qrProfile = null }
        DeleteDialog(
            profile = deleteProfile,
            onConfirm = {
                deleteProfile?.let { vm.delete(it.id) }
                deleteProfile = null
            },
            onDismiss = { deleteProfile = null },
        )
    }
}
