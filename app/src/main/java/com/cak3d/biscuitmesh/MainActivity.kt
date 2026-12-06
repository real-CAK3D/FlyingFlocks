package com.cak3d.biscuitmesh

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SpaceDashboard
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.cak3d.biscuitmesh.nav.NavCatalog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cak3d.biscuitmesh.ui.BluetoothScreen
import com.cak3d.biscuitmesh.ui.WebLoaderGate
import com.cak3d.biscuitmesh.ui.DebugScreen
import com.cak3d.biscuitmesh.ui.FeedsScreen
import com.cak3d.biscuitmesh.ui.OrbitGlobeScreen
import com.cak3d.biscuitmesh.ui.SkyConditionsScreen
import com.cak3d.biscuitmesh.ui.SpaceEventsScreen
import com.cak3d.biscuitmesh.ui.WeatherScreen
import com.cak3d.biscuitmesh.ui.Terrain3DScreen
import com.cak3d.biscuitmesh.ui.TrafficDashboardScreen
import com.cak3d.biscuitmesh.ui.DeviceDetailScreen
import com.cak3d.biscuitmesh.ui.MirrorScreen
import com.cak3d.biscuitmesh.ui.DrivesScreen
import com.cak3d.biscuitmesh.ui.FindsScreen
import com.cak3d.biscuitmesh.ui.FleetHealthScreen
import com.cak3d.biscuitmesh.ui.FleetScreen
import com.cak3d.biscuitmesh.ui.AircraftScreen
import com.cak3d.biscuitmesh.ui.AuroraScreen
import com.cak3d.biscuitmesh.ui.BackgroundCollectScreen
import com.cak3d.biscuitmesh.ui.BandBlitzScreen
import com.cak3d.biscuitmesh.ui.DeviceSafariScreen
import com.cak3d.biscuitmesh.ui.GamesScreen
import com.cak3d.biscuitmesh.ui.SignalHuntScreen
import com.cak3d.biscuitmesh.ui.NavigateScreen
import com.cak3d.biscuitmesh.ui.NavMode
import com.cak3d.biscuitmesh.ui.GlobeScreen
import com.cak3d.biscuitmesh.ui.OrbitScreen
import com.cak3d.biscuitmesh.ui.GlobalStatsScreen
import com.cak3d.biscuitmesh.ui.AlertsScreen
import com.cak3d.biscuitmesh.ui.CockpitScreen
import com.cak3d.biscuitmesh.ui.LandMode
import com.cak3d.biscuitmesh.ui.LandscapeScreen
import com.cak3d.biscuitmesh.ui.AirQualityScreen
import com.cak3d.biscuitmesh.ui.DataCubeScreen
import com.cak3d.biscuitmesh.ui.LightMapScreen
import com.cak3d.biscuitmesh.ui.RogueApScreen
import com.cak3d.biscuitmesh.ui.ScopeScreen
import com.cak3d.biscuitmesh.ui.SiteSurveyScreen
import com.cak3d.biscuitmesh.ui.VisiblePassesScreen
import com.cak3d.biscuitmesh.ui.StarlinkScreen
import com.cak3d.biscuitmesh.ui.TripJournalScreen
import com.cak3d.biscuitmesh.ui.HoloTimelineScreen
import com.cak3d.biscuitmesh.ui.FingerprintScreen
import com.cak3d.biscuitmesh.ui.ElevationScreen
import com.cak3d.biscuitmesh.ui.StoreScreen
import com.cak3d.biscuitmesh.ui.PassportScreen
import com.cak3d.biscuitmesh.ui.FeathersBoardScreen
import com.cak3d.biscuitmesh.ui.GuideScreen
import com.cak3d.biscuitmesh.ui.help
import com.cak3d.biscuitmesh.ui.TerminalScreen
import com.cak3d.biscuitmesh.ui.SignalsScreen
import com.cak3d.biscuitmesh.ui.SignalsView
import com.cak3d.biscuitmesh.ui.DashboardScreen
import com.cak3d.biscuitmesh.ui.CrewScreen
import com.cak3d.biscuitmesh.ui.DeadZonesScreen
import com.cak3d.biscuitmesh.ui.LabBenchScreen
import com.cak3d.biscuitmesh.ui.DriveReplayScreen
import com.cak3d.biscuitmesh.ui.HuntsScreen
import com.cak3d.biscuitmesh.ui.LedgerScreen
import com.cak3d.biscuitmesh.ui.LiveScreen
import com.cak3d.biscuitmesh.ui.FlockChatScreen
import com.cak3d.biscuitmesh.ui.MeshChatScreen
import com.cak3d.biscuitmesh.ui.MeshNodeDetailScreen
import com.cak3d.biscuitmesh.ui.WtfDetailScreen
import com.cak3d.biscuitmesh.ui.ProfileScreen
import com.cak3d.biscuitmesh.ui.WhisperListScreen
import com.cak3d.biscuitmesh.ui.WhisperThreadScreen
import com.cak3d.biscuitmesh.ui.SignalDetailScreen
import com.cak3d.biscuitmesh.ui.TpmsScreen
import com.cak3d.biscuitmesh.ui.WatchlistScreen
import com.cak3d.biscuitmesh.ui.TargetsScreen
import com.cak3d.biscuitmesh.ui.RemoteScreen
import com.cak3d.biscuitmesh.ui.ProximityBanner
import com.cak3d.biscuitmesh.ui.SatellitesScreen
import com.cak3d.biscuitmesh.ui.SensorsHubScreen
import com.cak3d.biscuitmesh.ui.NavLayoutScreen
import com.cak3d.biscuitmesh.ui.TrackerScreen
import com.cak3d.biscuitmesh.ui.WigleStatsScreen
import com.cak3d.biscuitmesh.ui.ConstellationBackground
import com.cak3d.biscuitmesh.ui.EyesightArScreen
import com.cak3d.biscuitmesh.ui.ForceGraphScreen
import com.cak3d.biscuitmesh.ui.MiscScreen
import com.cak3d.biscuitmesh.ui.SkyArScreen
import com.cak3d.biscuitmesh.ui.PlacesScreen
import com.cak3d.biscuitmesh.ui.RareBirdsScreen
import com.cak3d.biscuitmesh.ui.RunToolScreen
import com.cak3d.biscuitmesh.ui.SettingsScreen
import com.cak3d.biscuitmesh.ui.StatsScreen
import com.cak3d.biscuitmesh.ui.AudioScreen
import com.cak3d.biscuitmesh.ui.SavedDevicesScreen
import com.cak3d.biscuitmesh.ui.SubGhzScreen
import com.cak3d.biscuitmesh.ui.VisionScreen
import com.cak3d.biscuitmesh.ui.WardriveScreen
import com.cak3d.biscuitmesh.ui.WifiScreen
import com.cak3d.biscuitmesh.ui.theme.BiscuitMeshTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleUsbIntent(intent)
        // The crow's call on a fresh launch (not on rotation / config recreate).
        if (savedInstanceState == null) com.cak3d.biscuitmesh.audio.CrowCaw.play()
        setContent {
            val app = application as BiscuitMeshApp
            val feelName by app.settingsStore.appFeel.collectAsStateWithLifecycle(initialValue = "ROUNDED")
            val accentName by app.settingsStore.appAccent.collectAsStateWithLifecycle(initialValue = "GOLD")
            val feel = runCatching { com.cak3d.biscuitmesh.ui.theme.AppFeel.valueOf(feelName) }
                .getOrDefault(com.cak3d.biscuitmesh.ui.theme.AppFeel.ROUNDED)
            val accent = runCatching { com.cak3d.biscuitmesh.ui.theme.AppAccent.valueOf(accentName) }
                .getOrDefault(com.cak3d.biscuitmesh.ui.theme.AppAccent.GOLD)
            val nightVision by app.settingsStore.nightVision.collectAsStateWithLifecycle(initialValue = false)
            val customAccent by app.inventoryStore.equippedAccent.collectAsStateWithLifecycle(initialValue = "")
            BiscuitMeshTheme(feel, accent, nightVision, customAccent) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    val vm: MainViewModel = viewModel()
                    val keepAwake by vm.keepAwake.collectAsStateWithLifecycle()
                    // Also hold the screen on whenever a board is live, so a BLE session / mirror
                    // isn't cut off by the phone dozing and dropping the link mid-task.
                    val devMap by remember(vm) {
                        vm.devices ?: kotlinx.coroutines.flow.MutableStateFlow(emptyMap())
                    }.collectAsStateWithLifecycle(initialValue = emptyMap())
                    val boardLive = devMap.values.any { it.isLive }
                    val stayAwake = keepAwake || boardLive
                    androidx.compose.runtime.DisposableEffect(stayAwake) {
                        if (stayAwake) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        onDispose { }
                    }
                    val helpCtrl = remember { com.cak3d.biscuitmesh.ui.HelpController() }
                    androidx.compose.runtime.CompositionLocalProvider(com.cak3d.biscuitmesh.ui.LocalHelp provides helpCtrl) {
                        PermissionGate { MainShell(vm) }
                    }
                    val tourSeen by vm.tourSeen.collectAsStateWithLifecycle(initialValue = true)
                    if (!tourSeen) {
                        com.cak3d.biscuitmesh.ui.OnboardingScreen(vm = vm, onDone = { vm.dismissTour() })
                    }
                    // In-app update check (GitHub Releases) — one check per process, banner at top.
                    androidx.compose.runtime.LaunchedEffect(Unit) { vm.checkForUpdate() }
                    val update by vm.update.collectAsStateWithLifecycle(initialValue = null)
                    update?.let { rel ->
                        com.cak3d.biscuitmesh.ui.UpdateBanner(rel, onLater = { vm.dismissUpdate() })
                    }
                    // Town / county / state crossing alerts — piggybacks on the live fix when enabled.
                    val crossingOn by vm.crossingAlerts.collectAsStateWithLifecycle()
                    var crossing by remember { mutableStateOf<com.cak3d.biscuitmesh.BoundaryCrossing?>(null) }
                    if (crossingOn) {
                        androidx.compose.runtime.LaunchedEffect(Unit) {
                            vm.boundaryCrossings.collect { c ->
                                crossing = c
                                vm.awardCrossing(c)
                                vm.speak("Now entering ${c.label}", flush = true)
                                runCatching {
                                    val vib = getSystemService(android.content.Context.VIBRATOR_SERVICE) as? android.os.Vibrator
                                    vib?.vibrate(android.os.VibrationEffect.createOneShot(90, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
                                }
                            }
                        }
                    }
                    crossing?.let { com.cak3d.biscuitmesh.ui.CrossingBanner(it, onDismiss = { crossing = null }) }
                    // Animated passport stamp when a new collectible lands.
                    val newStamp by vm.newStamp.collectAsStateWithLifecycle()
                    newStamp?.let { com.cak3d.biscuitmesh.ui.PassportStampOverlay(it, onDone = { vm.clearNewStamp() }) }
                    // Interactive help — "tap to learn" overlay, on top of everything.
                    com.cak3d.biscuitmesh.ui.HelpOverlay(helpCtrl)
                    // Branded launch splash — only on a fresh start, not on rotation / config change.
                    var showSplash by remember { mutableStateOf(savedInstanceState == null) }
                    if (showSplash) {
                        com.cak3d.biscuitmesh.ui.FlockedUpSplash(onDone = { showSplash = false })
                    }
                }
            }
        }
    }

    // singleTask: a dongle plugged in while we're running re-delivers through onNewIntent.
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleUsbIntent(intent)
    }

    /** Plugging in the WTF dongle launches/foregrounds us with this action — auto-connect. */
    private fun handleUsbIntent(intent: android.content.Intent?) {
        if (intent?.action == android.hardware.usb.UsbManager.ACTION_USB_DEVICE_ATTACHED) {
            (application as? BiscuitMeshApp)?.wtfSerial?.connect()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainShell(vm: MainViewModel) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val navLayout by vm.navLayout.collectAsStateWithLifecycle()
    // Core screens are headerless — the shell draws their title bar and always gives them the nav
    // bar (even one the user dropped from the tabs, so the start screen can never strand them). Any
    // other page the user puts on a tab keeps its own header, with the tab bar still beneath it.
    val onCoreScreen = currentRoute?.let { NavCatalog.isCore(it) } == true
    val onBottomTab = currentRoute != null && currentRoute in navLayout.bottom
    val showShellTop = onCoreScreen
    val showBottomBar = onBottomTab || onCoreScreen
    val currentDest = currentRoute?.let { NavCatalog.byId(it) }
    val onMap = currentRoute == "wardrive"
    val scanning by vm.scanning.collectAsStateWithLifecycle()

    // On a wide screen — a Fold opened flat — jump straight to the dashboard once, so
    // unfolding the phone lands you on the full map + tools + device view. Opens only
    // from the home screen and only once per unfold, so it never fights your navigation.
    val wideScreen = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 640
    val autoOpened = remember { mutableStateOf(false) }
    LaunchedEffect(wideScreen, currentRoute) {
        if (wideScreen && currentRoute == "fleet" && !autoOpened.value) {
            autoOpened.value = true
            nav.navigate("dashboard")
        }
        if (!wideScreen) autoOpened.value = false
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            if (showShellTop) {
              // Legibility scrim: the title + icons sit over the live constellation,
              // so back them with the app background fading to clear — on a narrow
              // phone (S24) the plain transparent bar left text unreadable over stars.
              Box(
                  Modifier.fillMaxWidth().background(
                      Brush.verticalGradient(
                          0f to MaterialTheme.colorScheme.background,
                          0.75f to MaterialTheme.colorScheme.background,
                          1f to MaterialTheme.colorScheme.background.copy(alpha = 0f),
                      )
                  )
              ) {
                TopAppBar(
                    // Single line, sized to clear the action icons so long tabs
                    // ("BLUETOOTH", "SUB-GHZ") don't wrap to two lines.
                    title = {
                        Text(
                            (currentDest?.label ?: "").uppercase(),
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    actions = {
                        navLayout.top.forEach { id ->
                            if (id == NavCatalog.HELP) {
                                com.cak3d.biscuitmesh.ui.HelpButton(
                                    "This screen",
                                    "Tap \"Explore this page\", then tap any highlighted part of the screen to learn what it is and how to use it. The bottom tabs and these top icons are tagged on every screen. Rearrange them all in Settings → Navigation.",
                                    compact = true)
                            } else {
                                val d = NavCatalog.byId(id) ?: return@forEach
                                // Compact so the screen title (FLEET, BLUETOOTH, …) still fits
                                // beside a full row of top icons on narrower phones (e.g. S24).
                                IconButton(
                                    onClick = { if (currentRoute != d.id) nav.navigate(d.id) },
                                    modifier = Modifier.size(38.dp).help(d.label, "Opens ${d.label}. Rearrange the top icons in Settings → Navigation."),
                                ) { Icon(d.icon, contentDescription = d.label, modifier = Modifier.size(22.dp)) }
                            }
                        }
                    },
                )
              }
            }
        },
        floatingActionButton = {
            if (currentRoute == "fleet") {
                ExtendedFloatingActionButton(
                    modifier = Modifier.help("Scan", "Starts/stops a phone-only wardrive right now — the phone's own Wi-Fi & BT radios, no board needed. Catches feed your totals and Feathers."),
                    onClick = { vm.toggleScan() },
                    icon = {
                        Icon(
                            if (scanning) Icons.Default.Stop else Icons.Default.BluetoothSearching,
                            contentDescription = null,
                        )
                    },
                    text = { Text(if (scanning) "Stop" else "Scan") },
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = NavigationBarDefaults.containerColor.copy(alpha = 0.97f)) {
                    navLayout.bottom.forEach { id ->
                        if (id == NavCatalog.HELP) return@forEach
                        val d = NavCatalog.byId(id) ?: return@forEach
                        NavigationBarItem(
                            modifier = Modifier.help(d.label, com.cak3d.biscuitmesh.ui.tabHelp(d.id)),
                            selected = currentRoute == d.id,
                            onClick = {
                                if (currentRoute != d.id) {
                                    nav.navigate(d.id) {
                                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(d.icon, contentDescription = d.label) },
                            // Smaller so full labels ("Wardrive", "Bluetooth", "Sub-GHz")
                            // fit one line on a narrow phone instead of clipping to "Bluetoo".
                            label = { Text(d.label, maxLines = 1, softWrap = false, fontSize = 10.sp) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        var touch by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Offset?>(null) }
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .then(
                    if (!onMap) {
                        Modifier.pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull()
                                    touch = if (change != null && change.pressed) change.position else null
                                }
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            // Living constellation backdrop behind everything except the live map.
            if (!onMap) ConstellationBackground(Modifier.fillMaxSize(), touch)
            NavHost(navController = nav, startDestination = "fleet") {
                composable("fleet") {
                    FleetScreen(vm, onOpen = { address ->
                        vm.open(address)
                        nav.navigate("device")
                    }, onHealth = { nav.navigate("fleethealth") },
                        onOpenMesh = { num -> nav.navigate("meshnode/$num") },
                        onOpenWtf = { nav.navigate("wtfdongle") })
                }
                composable("wtfdongle") { WtfDetailScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("meshnode/{num}") { entry ->
                    val num = entry.arguments?.getString("num")?.toLongOrNull()
                    MeshNodeDetailScreen(vm = vm, num = num, onBack = { nav.popBackStack() })
                }
                composable("fleethealth") { FleetHealthScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("wardrive") { WebLoaderGate("wardrive.html") { WardriveScreen(vm, onOpenEyesight = { nav.navigate("terrain3d") }) } }
                composable("wifi") {
                    WebLoaderGate("wifi.html") {
                        WifiScreen(vm, onOpenTool = { nav.navigate("runtool/$it") },
                            onLocate = { nav.navigate("navlocate/${java.net.URLEncoder.encode(it, "UTF-8")}") })
                    }
                }
                composable("bluetooth") {
                    WebLoaderGate("bluetooth.html") {
                        BluetoothScreen(vm, onOpenTool = { nav.navigate("runtool/$it") },
                            onLocate = { nav.navigate("navlocate/${java.net.URLEncoder.encode(it, "UTF-8")}") })
                    }
                }
                composable("navlocate/{id}") { entry ->
                    val id = java.net.URLDecoder.decode(entry.arguments?.getString("id") ?: "", "UTF-8")
                    NavigateScreen(vm = vm, onBack = { nav.popBackStack() }, startMode = NavMode.LOCATOR, startTargetId = id)
                }
                composable("subghz") {
                    WebLoaderGate("subghz.html") {
                        SubGhzScreen(vm, onOpenMap = {
                            nav.navigate("wardrive") {
                                popUpTo("fleet") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }, onOpenSaved = { nav.navigate("saveddevices") },
                           onOpenAudio = { nav.navigate("audio") })
                    }
                }
                composable("saveddevices") {
                    SavedDevicesScreen(vm, onBack = { nav.popBackStack() })
                }
                composable("audio") {
                    AudioScreen(vm, onBack = { nav.popBackStack() })
                }
                composable("misc") { WebLoaderGate("misc.html") { MiscScreen(vm, onOpenTool = { nav.navigate("runtool/$it") }) } }
                composable("rarebirds") {
                    RareBirdsScreen(
                        vm = vm,
                        onBack = { nav.popBackStack() },
                        onOpenFinds = { kind -> nav.navigate("finds/$kind") },
                        onOpenStats = { nav.navigate("stats") },
                    )
                }
                composable("finds/{kind}") { entry ->
                    FindsScreen(vm = vm, kind = entry.arguments?.getString("kind") ?: "WIFI",
                        onBack = { nav.popBackStack() })
                }
                composable("places") {
                    PlacesScreen(
                        vm = vm,
                        onBack = { nav.popBackStack() },
                        onRouteStarted = {
                            nav.navigate("wardrive") {
                                popUpTo("fleet") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    )
                }
                composable("settings") {
                    SettingsScreen(vm = vm, onBack = { nav.popBackStack() },
                        onOpenDeadZones = { nav.navigate("deadzones") },
                        onOpenWigle = { nav.navigate("wiglestats") },
                        onOpenProfile = { nav.navigate("profile") },
                        onOpenPlaces = { nav.navigate("places") },
                        onOpenStats = { nav.navigate("stats") },
                        onOpenFlock = { nav.navigate("crew") },
                        onOpenStore = { nav.navigate("store") },
                        onOpenNav = { nav.navigate("navlayout") })
                }
                composable("navlayout") { NavLayoutScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("wiglestats") { WigleStatsScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("deadzones") { DeadZonesScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("labbench") { LabBenchScreen(onBack = { nav.popBackStack() }) }
                composable("sensors") { SensorsHubScreen(vm = vm, onBack = { nav.popBackStack() }, onOpen = { nav.navigate(it) }) }
                composable("satellites") {
                    SatellitesScreen(vm = vm, onBack = { nav.popBackStack() }, onOpenGlobe = { nav.navigate("globe") })
                }
                composable("devicegraph") { ForceGraphScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("skyar") { SkyArScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("feeds") { FeedsScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("vision") { VisionScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("weather") { WeatherScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("airquality") { AirQualityScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("rogueap") { RogueApScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("datacube") { DataCubeScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("alerts") { AlertsScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("traffic") { TrafficDashboardScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("terrain3d") { LandscapeScreen(vm = vm, onBack = { nav.popBackStack() }, startMode = LandMode.TERRAIN) }
                composable("eyesight") { LandscapeScreen(vm = vm, onBack = { nav.popBackStack() }, startMode = LandMode.EYESIGHT) }
                composable("globe") { GlobeScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("orbit") { OrbitScreen(vm = vm, onBack = { nav.popBackStack() }, onOpenCockpit = { nav.navigate("cockpit/$it") }) }
                composable("orbitglobe") { OrbitGlobeScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("skyconditions") { SkyConditionsScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("lightmap") { LightMapScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("sitesurvey") { SiteSurveyScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("spaceevents") { SpaceEventsScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("visiblepasses") { VisiblePassesScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("starlink") { StarlinkScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("tripjournal") { TripJournalScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("holotimeline") { HoloTimelineScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("fingerprint") { FingerprintScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("elevation") { ElevationScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("store") { StoreScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("passport") { PassportScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("feathersboard") { FeathersBoardScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("guide") { GuideScreen(onBack = { nav.popBackStack() }) }
                composable("cockpit/{hex}") { entry ->
                    CockpitScreen(vm = vm, hex = entry.arguments?.getString("hex") ?: "", onBack = { nav.popBackStack() })
                }
                composable("globalstats") { GlobalStatsScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("scope") { ScopeScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("terminal") { TerminalScreen(vm = vm, onNavigate = { nav.navigate(it) }, onBack = { nav.popBackStack() }) }
                composable("dashboard") { DashboardScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("collect") { BackgroundCollectScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("games") { GamesScreen(onBack = { nav.popBackStack() }, onOpen = { nav.navigate(it) }) }
                composable("game/signalhunt") { SignalHuntScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("game/safari") { DeviceSafariScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("game/blitz") { BandBlitzScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("compass") { NavigateScreen(vm = vm, onBack = { nav.popBackStack() }, startMode = NavMode.COMPASS, onOpenTargets = { nav.navigate("targets") }) }
                composable("radar") { NavigateScreen(vm = vm, onBack = { nav.popBackStack() }, startMode = NavMode.RADAR, onOpenTargets = { nav.navigate("targets") }) }
                composable("aircraft") { AircraftScreen(vm = vm, onBack = { nav.popBackStack() }, onOpenCockpit = { nav.navigate("cockpit/$it") }) }
                composable("aurora") { AuroraScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("locator") { NavigateScreen(vm = vm, onBack = { nav.popBackStack() }, startMode = NavMode.LOCATOR, onOpenTargets = { nav.navigate("targets") }) }
                composable("trackers") { TrackerScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("crew") { CrewScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("drives") {
                    DrivesScreen(vm = vm, onBack = { nav.popBackStack() },
                        onOpenReplay = { nav.navigate("replay/$it") })
                }
                composable("replay/{id}") { entry ->
                    DriveReplayScreen(vm = vm, driveId = entry.arguments?.getString("id") ?: "",
                        onBack = { nav.popBackStack() })
                }
                composable("stats") { StatsScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("live") {
                    LiveScreen(vm = vm, onBack = { nav.popBackStack() },
                        onOpenSignal = { nav.navigate("signaldetail/${java.net.URLEncoder.encode(it, "UTF-8")}") })
                }
                composable("signals") {
                    SignalsScreen(vm = vm, onBack = { nav.popBackStack() },
                        onOpenSignal = { nav.navigate("signaldetail/${java.net.URLEncoder.encode(it, "UTF-8")}") })
                }
                composable("signals/{view}") { entry ->
                    val v = runCatching { SignalsView.valueOf(entry.arguments?.getString("view") ?: "SCOPE") }
                        .getOrDefault(SignalsView.SCOPE)
                    SignalsScreen(vm = vm, onBack = { nav.popBackStack() }, startView = v,
                        onOpenSignal = { nav.navigate("signaldetail/${java.net.URLEncoder.encode(it, "UTF-8")}") })
                }
                composable("hunts") { HuntsScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("tiredash") { TpmsScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("ledger") { LedgerScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("meshchat") { MeshChatScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("squawk") { FlockChatScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("whisper") {
                    WhisperListScreen(vm = vm, onBack = { nav.popBackStack() },
                        onOpen = { id, h ->
                            nav.navigate("dm/${java.net.URLEncoder.encode(id, "UTF-8")}/${java.net.URLEncoder.encode(h, "UTF-8")}")
                        })
                }
                composable("dm/{id}/{handle}") { entry ->
                    val id = java.net.URLDecoder.decode(entry.arguments?.getString("id") ?: "", "UTF-8")
                    val h = java.net.URLDecoder.decode(entry.arguments?.getString("handle") ?: "", "UTF-8")
                    WhisperThreadScreen(vm = vm, otherId = id, otherHandle = h, onBack = { nav.popBackStack() })
                }
                composable("profile") {
                    ProfileScreen(vm = vm, onBack = { nav.popBackStack() },
                        onOpenStats = { nav.navigate("stats") },
                        onOpenFlock = { nav.navigate("crew") })
                }
                composable("watchlist") { WatchlistScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("targets") { TargetsScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("remote") { RemoteScreen(vm = vm, onBack = { nav.popBackStack() }) }
                composable("signaldetail/{id}") { entry ->
                    val id = java.net.URLDecoder.decode(entry.arguments?.getString("id") ?: "", "UTF-8")
                    SignalDetailScreen(vm = vm, id = id, onBack = { nav.popBackStack() })
                }
                composable("device") {
                    val address by vm.selected.collectAsStateWithLifecycle()
                    DeviceDetailScreen(vm = vm, address = address, onBack = { nav.popBackStack() },
                        onMirror = { nav.navigate("mirror") }, onDebug = { nav.navigate("debug") })
                }
                composable("mirror") {
                    val address by vm.selected.collectAsStateWithLifecycle()
                    MirrorScreen(vm = vm, address = address, onBack = { nav.popBackStack() })
                }
                composable("debug") {
                    val address by vm.selected.collectAsStateWithLifecycle()
                    DebugScreen(vm = vm, address = address, onBack = { nav.popBackStack() })
                }
                composable("runtool/{key}") { entry ->
                    RunToolScreen(
                        vm = vm,
                        toolKey = entry.arguments?.getString("key"),
                        onBack = { nav.popBackStack() },
                    )
                }
            }
            // Global proximity alert — slides in at the top when near a mapped device
            // (Meshtastic node or camera). Doubles as a locator; taps jump to the map.
            ProximityBanner(vm) {
                if (currentRoute != "wardrive") nav.navigate("wardrive") {
                    popUpTo("fleet") { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }
}

/**
 * Core permissions the app can't run without: location (GPS wardriving + BLE scan
 * results) and, on Android 12+, the granular Bluetooth scan/connect permissions.
 */
private fun corePermissions(): Array<String> {
    val perms = mutableListOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        perms += Manifest.permission.BLUETOOTH_SCAN
        perms += Manifest.permission.BLUETOOTH_CONNECT
    }
    return perms.toTypedArray()
}

/** Core permissions plus the nice-to-haves (notifications) requested in the same prompt. */
private fun allRequestedPermissions(): Array<String> {
    val perms = corePermissions().toMutableList()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        perms += Manifest.permission.POST_NOTIFICATIONS
        perms += Manifest.permission.NEARBY_WIFI_DEVICES
    }
    return perms.toTypedArray()
}

@Composable
private fun PermissionGate(content: @Composable () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    // Only the CORE set gates the app; notifications being denied must not block it.
    fun hasCore() = corePermissions().all {
        context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
    }

    var granted by remember { mutableStateOf(hasCore()) }
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { granted = hasCore() }

    if (granted) {
        content()
    } else {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Permissions needed", style = MaterialTheme.typography.titleLarge)
            Text(
                "Flying Flocks needs Location (for GPS wardriving and to read nearby Wi-Fi/BLE) " +
                    "and Bluetooth (to find your boards and sense nearby devices). It never uses " +
                    "Bluetooth scans for location, and notifications are used for camera and speed alerts.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(
                onClick = { launcher.launch(allRequestedPermissions()) },
                modifier = Modifier.padding(top = 16.dp),
            ) { Text("Grant permissions") }
        }
    }
}
