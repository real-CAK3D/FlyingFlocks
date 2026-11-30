package com.cak3d.biscuitmesh.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Streetview
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cak3d.biscuitmesh.MainViewModel
import com.cak3d.biscuitmesh.data.HubLayout
import kotlinx.coroutines.delay

private data class HubEntry(val title: String, val sub: String, val icon: ImageVector, val route: String, val tint: Color)
private data class HubSection(val title: String, val accent: Color, val loaderIcon: ImageVector, val theme: LoaderTheme, val entries: List<HubEntry>)

/** A card tap that is showing its own loading screen before the route opens. */
private data class PendingOpen(val route: String, val label: String, val accent: Color, val icon: ImageVector, val seed: Int, val theme: LoaderTheme)

// Each SELECTION gets its own loader, not just each category: a curated theme where one fits, and a
// deterministic hash over all themes otherwise, so no two neighbours look the same.
private val LOADER_THEMES = LoaderTheme.entries
// A fitting loader for every selection, chosen so no two cards in the same section share one and
// the visual suits the content. The hash fallback only covers routes added later.
private val LOADER_OVERRIDES: Map<String, LoaderTheme> = mapOf(
    // Sense & Navigate
    "radar" to LoaderTheme.RADAR,
    "collect" to LoaderTheme.EQUALIZER,
    "trackers" to LoaderTheme.SONAR,
    "watchlist" to LoaderTheme.RINGS,
    "rogueap" to LoaderTheme.PULSAR,
    "targets" to LoaderTheme.SPIRAL,
    "terrain3d" to LoaderTheme.HELIX,
    "fingerprint" to LoaderTheme.WAVEFORM,
    "replay/all" to LoaderTheme.RIPPLE,
    // Live Visuals
    "signals" to LoaderTheme.EQUALIZER,
    "datacube" to LoaderTheme.NETWORK,
    "holotimeline" to LoaderTheme.HELIX,
    // Sky
    "skyar" to LoaderTheme.SPIRAL,
    "orbit" to LoaderTheme.ORBIT,
    "orbitglobe" to LoaderTheme.COMET,
    "satellites" to LoaderTheme.ORBIT,
    "visiblepasses" to LoaderTheme.PULSAR,
    "starlink" to LoaderTheme.WAVEFORM,
    "skyconditions" to LoaderTheme.RINGS,
    "lightmap" to LoaderTheme.RIPPLE,
    "vision" to LoaderTheme.HELIX,
    "sitesurvey" to LoaderTheme.NETWORK,
    // Alerts & feeds
    "alerts" to LoaderTheme.SONAR,
    "spaceevents" to LoaderTheme.PULSAR,
    "weather" to LoaderTheme.RIPPLE,
    "airquality" to LoaderTheme.WAVEFORM,
    "feeds" to LoaderTheme.BROADCAST,
    // Comms
    "meshchat" to LoaderTheme.BROADCAST,
    "squawk" to LoaderTheme.WAVEFORM,
    "whisper" to LoaderTheme.HELIX,
    "crew" to LoaderTheme.COMET,
    // Play & Stats
    "globalstats" to LoaderTheme.BARS,
    "hunts" to LoaderTheme.RADAR,
    "games" to LoaderTheme.GEARS,
    "ledger" to LoaderTheme.NETWORK,
    "tripjournal" to LoaderTheme.COMET,
    "elevation" to LoaderTheme.RINGS,
    "store" to LoaderTheme.SPIRAL,
    "passport" to LoaderTheme.PULSAR,
    "feathersboard" to LoaderTheme.EQUALIZER,
    // Tools
    "tiredash" to LoaderTheme.RINGS,
    "remote" to LoaderTheme.PULSAR,
    "labbench" to LoaderTheme.GEARS,
    "guide" to LoaderTheme.WAVEFORM,
)
private fun themeFor(route: String): LoaderTheme =
    LOADER_OVERRIDES[route] ?: LOADER_THEMES[(route.hashCode() and 0x7fffffff) % LOADER_THEMES.size]

/** A hub for the live sensing / sky tools, grouped so the long list doesn't crowd the screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SensorsHubScreen(vm: MainViewModel, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val shipped = listOf(
        HubSection("Sense & Navigate", Color(0xFF22D3EE), Icons.Default.Explore, LoaderTheme.RADAR, listOf(
            HubEntry("Navigate", "Compass, Radar & Locator — flip between them in one view", Icons.Default.Explore, "radar", Color(0xFF22D3EE)),
            HubEntry("Background Collect", "Phone-only — keep catching Wi-Fi & BT with the screen off", Icons.Default.Sensors, "collect", Color(0xFF5FD36A)),
            HubEntry("Tracker Check", "Is a BLE tracker following you? Best-effort anti-stalking", Icons.Default.PersonSearch, "trackers", Color(0xFFFF5470)),
            HubEntry("Watchlist", "Flag MACs or names and spot them in range", Icons.Default.Visibility, "watchlist", Color(0xFF34D399)),
            HubEntry("Rogue AP", "Evil-twin sweep — flags a Wi-Fi name coming from more than one radio, worst when a secured network also shows up open", Icons.Default.Security, "rogueap", Color(0xFFFF5470)),
            HubEntry("Targets", "Networks, devices & locations to locate — scan toggles, local only", Icons.Default.GpsFixed, "targets", Color(0xFFF59E0B)),
            HubEntry("3D Terrain & AR", "Your drive on the real landscape in 3D, or through the camera at street level — toggle between the two in one window", Icons.Default.Terrain, "terrain3d", Color(0xFF8FD694)),
            HubEntry("Place Fingerprint", "Snapshot every Wi-Fi/BT device where you're standing, then compare on return — what's new, what's gone, what's still here. A change-detector for a spot", Icons.Default.Fingerprint, "fingerprint", Color(0xFF34D399)),
            HubEntry("Coverage Heatmap", "Everywhere you've driven, heat-mapped by how much you caught — your whole survey footprint on one map", Icons.Default.Whatshot, "replay/all", Color(0xFFFF8A3D)),
        )),
        HubSection("Live Visuals", Color(0xFFEC4899), Icons.Default.Equalizer, LoaderTheme.EQUALIZER, listOf(
            HubEntry("Signals", "Every live RF visualizer in one window — the 3D scope, live console, device graph, per-device telemetry, dashboard & traffic charts, switchable at the bottom", Icons.Default.Equalizer, "signals", Color(0xFF22D3EE)),
            HubEntry("Data Cube", "The whole live picture in one rotatable 3D diagram — Wi-Fi, Bluetooth & satellites as stacked layers; drag to spin, tap a node for its details", Icons.Default.ViewInAr, "datacube", Color(0xFFFFD166)),
            HubEntry("Holo-Timeline", "A Star Wars–style hologram of every drive on the real ground — repeated commutes stack; drag to rotate, pinch to zoom, scrub the day to watch each signal light up at the time & place it was caught", Icons.Default.Timeline, "holotimeline", Color(0xFF22D3EE)),
        )),
        HubSection("Sky", Color(0xFF8B5CF6), Icons.Default.SatelliteAlt, LoaderTheme.ORBIT, listOf(
            HubEntry("Sky AR", "Point your phone at the sky — satellites, planets, the Moon, constellations & aircraft live on the camera", Icons.Default.CameraAlt, "skyar", Color(0xFFA78BFA)),
            HubEntry("Orbit", "Everything overhead in one window — GPS satellites, ADS-B aircraft & aurora/space weather, switchable", Icons.Default.Public, "orbit", Color(0xFF38BDF8)),
            HubEntry("Orbit Globe", "Native SGP4 globe — the ISS, Tiangong & bright satellites tracked live, color-coded by orbit class. A preview of the native rebuild.", Icons.Default.SatelliteAlt, "orbitglobe", Color(0xFFFFD166)),
            HubEntry("Visible Passes", "Satellites you'll actually SEE soon — bright, sunlit birds against a dark sky, with a countdown to each rise and where to look", Icons.Default.Visibility, "visiblepasses", Color(0xFFFFD166)),
            HubEntry("Starlink Train", "The freshest \"string of pearls\" — just-launched Starlinks still flying low & bunched, with a countdown to when they next cross your sky together", Icons.Default.Train, "starlink", Color(0xFF7DD3FC)),
            HubEntry("Sky Conditions", "Real-time light pollution — how dark your sky is right now, folding in live twilight & the Moon, with what you can see and when it next gets dark", Icons.Default.Nightlight, "skyconditions", Color(0xFF6366F1)),
            HubEntry("Light Pollution Map", "Earth at night around you — NASA VIIRS city-glow tiles show how bright your skies are; pan to find a dark spot", Icons.Default.Map, "lightmap", Color(0xFFFFD166)),
            HubEntry("Site Survey", "One Spot Score for where you're standing — light pollution, air, weather, geomag & RF rolled together. The all-three-pillars read.", Icons.Default.TravelExplore, "sitesurvey", Color(0xFF8FD694)),
            HubEntry("Vision", "God's Eye View forks, live in-app — CAK3Dvision over Tailscale, plus any fork of your own you add", Icons.Default.RemoveRedEye, "vision", Color(0xFF8B5CF6)),
        )),
        HubSection("Alerts & feeds", Color(0xFFFF9500), Icons.Default.Warning, LoaderTheme.SONAR, listOf(
            HubEntry("Alerts & Threats", "Live security feed — NWS warnings for your area, earthquakes & global disasters, tap for detail", Icons.Default.Warning, "alerts", Color(0xFFFF9500)),
            HubEntry("Space Events", "Upcoming rocket launches worldwide with live countdowns, plus the current Kp geomagnetic storm index — native, keyless", Icons.Default.RocketLaunch, "spaceevents", Color(0xFFFFD166)),
            HubEntry("Weather", "Current conditions, animated precipitation radar & the forecast into tomorrow", Icons.Default.Cloud, "weather", Color(0xFF5CB4E8)),
            HubEntry("Air Quality", "US AQI, the main pollutants near you & the UV index — keyless, your location, with a plain-language health note", Icons.Default.Air, "airquality", Color(0xFF6EE7B7)),
            HubEntry("Live Feeds", "Surveillance cams, scanner audio & traffic webcams near you — all public, consume-only", Icons.Default.Videocam, "feeds", Color(0xFFFF5470)),
        )),
        HubSection("Comms", Color(0xFF00E5A0), Icons.Default.Forum, LoaderTheme.BROADCAST, listOf(
            HubEntry("Caw", "Chat over your Meshtastic mesh — off-grid, no internet", Icons.Default.Forum, "meshchat", Color(0xFF00E5A0)),
            HubEntry("Squawk", "Open chat with anyone running the app — online", Icons.Default.Campaign, "squawk", Color(0xFF5FD36A)),
            HubEntry("Chirps", "Private 1:1 chirps — leave a feather, swap Band & Meshtastic info", Icons.Default.Lock, "whisper", Color(0xFF86EFAC)),
            HubEntry("Flock", "Ring a band, see the wings you tail live on the map", Icons.Default.Groups, "crew", Color(0xFF34D399)),
        )),
        HubSection("Play & Stats", Color(0xFFFFD166), Icons.Default.EmojiEvents, LoaderTheme.BARS, listOf(
            HubEntry("Global Stats", "The whole flock's totals and the leaderboard", Icons.Default.Leaderboard, "globalstats", Color(0xFF22D3EE)),
            HubEntry("Feathers Board", "The whole flock ranked by Feathers earned — your balance syncs online", Icons.Default.Leaderboard, "feathersboard", Color(0xFFFFD166)),
            HubEntry("Hunts", "Bounty board — challenges that tick up as you drive", Icons.Default.EmojiEvents, "hunts", Color(0xFFFFD166)),
            HubEntry("Games", "Mini-games — hunt a signal, spot species, beat the clock", Icons.Default.SportsEsports, "games", Color(0xFF34D399)),
            HubEntry("Device Ledger", "Regulars vs transients across all your drives", Icons.Default.ReceiptLong, "ledger", Color(0xFF22D3EE)),
            HubEntry("Store", "Spend your Feathers — profile pictures, avatar overlay rings, titles, premium accent colours & Flock Premium", Icons.Default.Storefront, "store", Color(0xFFFFD166)),
            HubEntry("Passport", "Your collectible stamps — places driven into, rare species caught, sky catches and events, each stamped in with a flourish", Icons.Default.MenuBook, "passport", Color(0xFFE8C06A)),
            HubEntry("Trip Journal", "Every finished drive written up for you — how far, how long, what you caught — with a Share button and your running towns-visited count", Icons.Default.AutoStories, "tripjournal", Color(0xFF8FD694)),
            HubEntry("Drive Stats", "Your latest drive charted — speed, live g-force (bumps/braking/cornering) and the real terrain you climbed and descended", Icons.Default.ShowChart, "elevation", Color(0xFF8FD694)),
        )),
        HubSection("Tools", Color(0xFFF59E0B), Icons.Default.Science, LoaderTheme.GEARS, listOf(
            HubEntry("Tire Pressure", "Learn your car's TPMS sensors, watch live pressure", Icons.Default.DirectionsCar, "tiredash", Color(0xFF38BDF8)),
            HubEntry("Universal Remote", "TV power/volume/channel over the node's IR LED — Flipper-style", Icons.Default.SettingsRemote, "remote", Color(0xFFFF5470)),
            HubEntry("Lab Bench", "MAC decoder, signal→distance, crack-time, quiz", Icons.Default.Science, "labbench", Color(0xFFF59E0B)),
            HubEntry("Guide", "The whole app explained — what each feature is, when to use it and how. Searchable in-app manual", Icons.Default.Help, "guide", Color(0xFF22D3EE)),

        )),
    )
    val layout by vm.hubLayout.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }

    // Apply the user's saved arrangement (section order, card order) over the shipped list.
    val sections = remember(shipped, layout) {
        val byTitle = shipped.associateBy { it.title }
        val titles = LinkedHashSet<String>().apply {
            layout.sections.forEach { if (it in byTitle) add(it) }
            shipped.forEach { add(it.title) }
        }
        titles.mapNotNull { byTitle[it] }.map { sec ->
            val saved = layout.order[sec.title] ?: return@map sec
            val byRoute = sec.entries.associateBy { it.route }
            val used = LinkedHashSet<HubEntry>()
            saved.forEach { r -> byRoute[r]?.let { used.add(it) } }
            sec.entries.forEach { used.add(it) }   // anything new keeps its shipped spot at the end
            sec.copy(entries = used.toList())
        }
    }

    fun moveSection(i: Int, dir: Int) {
        val j = i + dir
        if (j !in sections.indices) return
        val t = sections.map { it.title }.toMutableList()
        t[i] = t[j].also { t[j] = t[i] }
        vm.setHubSections(t)
    }
    fun moveEntry(sec: HubSection, j: Int, dir: Int) {
        val k = j + dir
        if (k !in sec.entries.indices) return
        val r = sec.entries.map { it.route }.toMutableList()
        r[j] = r[k].also { r[k] = r[j] }
        vm.setHubSectionOrder(sec.title, r)
    }

    var pending by remember { mutableStateOf<PendingOpen?>(null) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (editing) "Arrange" else "Sensors & Sky") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    if (editing && !layout.isDefault) TextButton(onClick = { vm.resetHubLayout() }) { Text("Reset") }
                    IconButton(onClick = { editing = !editing }) {
                        Icon(if (editing) Icons.Default.Check else Icons.Default.Edit,
                            contentDescription = if (editing) "Done arranging" else "Rearrange cards")
                    }
                    HelpButton(
                        "Sensors & Sky",
                        "A hub that gathers the app's extra screens — the sky view, chat, stats, games " +
                            "and tools — into one place. Tap any card to open that feature. Tap the pencil " +
                            "to rearrange: move sections and cards up or down, or hide the ones you don't use. " +
                            "Reset puts everything back.",
                    )
                },
            )
        },
    ) { padding ->
      Box(Modifier.fillMaxSize().padding(padding)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (editing) item(key = "edit-hint") {
                Text("Reorder sections and cards with ▲▼, or tap the eye to hide a card. Your layout is saved.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
            }
            sections.forEachIndexed { si, section ->
                item(key = "sec-${section.title}") {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            section.title.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f).padding(start = 4.dp),
                        )
                        if (editing) {
                            IconButton(onClick = { moveSection(si, -1) }, enabled = si > 0) {
                                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move section up")
                            }
                            IconButton(onClick = { moveSection(si, 1) }, enabled = si < sections.lastIndex) {
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move section down")
                            }
                        }
                    }
                }
                val visible = if (editing) section.entries
                    else section.entries.filterNot { it.route in layout.hidden }
                itemsIndexed(visible, key = { _, e -> e.route }) { vi, e ->
                    HubCard(
                        e = e, editing = editing, hidden = e.route in layout.hidden,
                        canUp = vi > 0, canDown = vi < section.entries.lastIndex,
                        onOpen = {
                            if (!editing && pending == null)
                                pending = PendingOpen(e.route, e.title, e.tint, e.icon, e.route.hashCode(), themeFor(e.route))
                        },
                        onUp = { moveEntry(section, vi, -1) },
                        onDown = { moveEntry(section, vi, 1) },
                        onToggleHide = { vm.setHubHidden(e.route, e.route !in layout.hidden) },
                    )
                }
            }
        }

        // Branded, per-section loading screen shown briefly when a card is tapped.
        pending?.let { p ->
            LaunchedEffect(p.route) {
                delay(1500)
                onOpen(p.route)
                // Keep the loader up across the nav transition so the hub never flashes back
                // into view for a frame before the chosen screen draws.
                delay(450)
                pending = null
            }
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background.copy(alpha = 0.97f)),
            ) {
                SectionLoader(title = p.label, accent = p.accent, icon = p.icon, seed = p.seed, theme = p.theme, route = p.route)
            }
        }
      }
    }
}

/** One hub card. In edit mode it shows reorder arrows and a hide toggle instead of opening. */
@Composable
private fun HubCard(
    e: HubEntry,
    editing: Boolean,
    hidden: Boolean,
    canUp: Boolean,
    canDown: Boolean,
    onOpen: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onToggleHide: () -> Unit,
) {
    Card(
        onClick = { if (!editing) onOpen() },
        modifier = Modifier.fillMaxWidth().alpha(if (hidden && editing) 0.5f else 1f),
        shape = com.cak3d.biscuitmesh.ui.theme.appCardShape(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(e.icon, contentDescription = null, tint = e.tint, modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f)) {
                Text(e.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(if (hidden && editing) "Hidden — tap the eye to show" else e.sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
            }
            if (editing) {
                IconButton(onClick = onToggleHide) {
                    Icon(if (hidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (hidden) "Show" else "Hide",
                        tint = if (hidden) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f) else e.tint)
                }
                IconButton(onClick = onUp, enabled = canUp) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move up")
                }
                IconButton(onClick = onDown, enabled = canDown) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move down")
                }
            } else {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                    modifier = Modifier.padding(end = 10.dp))
            }
        }
    }
}
