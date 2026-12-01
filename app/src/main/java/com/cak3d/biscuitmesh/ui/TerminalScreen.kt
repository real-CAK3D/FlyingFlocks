package com.cak3d.biscuitmesh.ui

import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.filled.Palette
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.text.style.TextAlign
import com.cak3d.biscuitmesh.R
import com.cak3d.biscuitmesh.ui.theme.AppAccent
import com.cak3d.biscuitmesh.ui.theme.LocalAppAccent
import com.cak3d.biscuitmesh.ui.theme.LocalCustomAccent
import com.cak3d.biscuitmesh.ui.theme.LocalNightVision
import com.cak3d.biscuitmesh.ui.theme.NightRed
import kotlinx.coroutines.delay
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.withFrameNanos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cak3d.biscuitmesh.MainViewModel
import com.cak3d.biscuitmesh.model.BiscuitDevice
import com.cak3d.biscuitmesh.model.LogEntry
import com.cak3d.biscuitmesh.protocol.BiscuitMessage
import kotlinx.coroutines.flow.MutableStateFlow

private val TERM_BG = Color(0xFF05080A)
private val T_GREEN = Color(0xFF5FD36A)
private val T_CYAN = Color(0xFF22D3EE)
private val T_AMBER = Color(0xFFF0B429)
private val T_RED = Color(0xFFFF5470)
private val T_MUTED = Color(0xFF7E8C8A)
private val T_INK = Color(0xFFE9F0EE)
private val TERM_PURPLE = Color(0xFFA855F7)     // terminal / crow default accent (changeable in Settings)
private val MONO = FontFamily.Monospace

/** The terminal accent — the app's chosen accent, defaulting to purple (matches the loaders). */
@Composable
private fun termAccent(): Color = when {
    LocalNightVision.current -> NightRed
    LocalCustomAccent.current != null -> LocalCustomAccent.current!!
    LocalAppAccent.current != AppAccent.GOLD -> LocalAppAccent.current.color
    else -> TERM_PURPLE
}

private enum class TermMode(val label: String) { BOARD("BOARDS"), APP("APP"), SHELL("SHELL") }

/** One line in the terminal scrollback. */
private data class TermLine(val text: String, val tint: Color, val ts: Long)

/** An app-palette destination: a keyword the user types, the nav route it opens, a human label. */
private data class TermDest(val key: String, val route: String, val label: String)

// Curated command palette — the destinations worth jumping to by name.
private val DESTS = listOf(
    TermDest("fleet", "fleet", "Fleet / boards"),
    TermDest("dashboard", "dashboard", "Owner dashboard"),
    TermDest("signals", "signals", "Signals (RF scope)"),
    TermDest("live", "live", "Live console"),
    TermDest("wardrive", "wardrive", "Wardrive"),
    TermDest("wifi", "wifi", "Wi-Fi"),
    TermDest("bluetooth", "bluetooth", "Bluetooth"),
    TermDest("subghz", "subghz", "Sub-GHz"),
    TermDest("misc", "misc", "Misc / tools"),
    TermDest("sensors", "sensors", "Sensors & Sky"),
    TermDest("datacube", "datacube", "Data Cube"),
    TermDest("rogueap", "rogueap", "Rogue AP"),
    TermDest("orbitglobe", "orbitglobe", "Orbit Globe"),
    TermDest("skyconditions", "skyconditions", "Sky Conditions"),
    TermDest("lightmap", "lightmap", "Light Pollution map"),
    TermDest("sitesurvey", "sitesurvey", "Site Survey"),
    TermDest("airquality", "airquality", "Air Quality"),
    TermDest("spaceevents", "spaceevents", "Space Events"),
    TermDest("visiblepasses", "visiblepasses", "Visible Passes"),
    TermDest("skyar", "skyar", "Sky AR"),
    TermDest("satellites", "satellites", "Satellites"),
    TermDest("vision", "vision", "Vision portals"),
    TermDest("globe", "globe", "Globe"),
    TermDest("aircraft", "aircraft", "Aircraft"),
    TermDest("weather", "weather", "Weather"),
    TermDest("alerts", "alerts", "Alerts"),
    TermDest("aurora", "aurora", "Aurora"),
    TermDest("feeds", "feeds", "Feeds"),
    TermDest("places", "places", "Places"),
    TermDest("drives", "drives", "Drives"),
    TermDest("stats", "stats", "Stats"),
    TermDest("games", "games", "Games"),
    TermDest("remote", "remote", "Universal remote"),
    TermDest("meshchat", "meshchat", "Mesh chat"),
    TermDest("squawk", "squawk", "Flock / Squawk"),
    TermDest("profile", "profile", "Profile"),
    TermDest("settings", "settings", "Settings"),
    TermDest("rarebirds", "rarebirds", "Field guide"),
)

// Common board console verbs offered as quick chips (free-text is still allowed).
private val BOARD_CHIPS = listOf("status", "scanap", "scansta", "scanall", "wardrive", "stopscan", "dev:list", "caw", "reboot")
private val APP_CHIPS = listOf("help", "dashboard", "signals", "orbitglobe", "vision", "wardrive", "settings", "clear")
// SHELL quick chips — Termux and Kali get their own, so each view offers the right verbs.
private val TERMUX_CHIPS = listOf("whoami", "uname -a", "ip a", "ls", "pwd", "ps", "df -h", "setup", "clear")
private val KALI_CHIPS = listOf("kali-setup", "netmap", "dnsmap", "hostscan", "webcheck", "profiles", "whoami", "setup", "clear")

// Bundled Kali scripts (shipped in assets, deployed to /sdcard) runnable by name from SHELL.
private val KALI_SCRIPTS = setOf("netmap", "kali-setup", "hostscan", "dnsmap", "webcheck")

// The authentic Kali NetHunter banner (as printed by `nethunter` on first run). Shown as a
// width-fitted header in the KALI view (not pushed as scrollback), so it stretches to the screen.
private val KALI_ART = listOf(
    "##################################################",
    "##                                              ##",
    "## 88          a8P     db      88        88     ##",
    "## 88        .88'     d88b     88        88     ##",
    "## 88      88'       d8''8b    88        88     ##",
    "## 88    d88        d8'  '8b   88        88     ##",
    "## 8888'88.        d8YaaaaY8b  88        88     ##",
    "## 88P   Y8b      d8''''''''8b 88        88     ##",
    "## 88     '88.   d8'        '8b 88       88     ##",
    "## 88       Y8b d8'          '8b 88888888 88    ##",
    "##                                              ##",
    "####  ############# NetHunter ################# ##",
)

private fun logTint(type: BiscuitMessage.Type): Color = when (type) {
    BiscuitMessage.Type.DATA -> T_GREEN
    BiscuitMessage.Type.RSP -> T_CYAN
    BiscuitMessage.Type.STATUS -> T_AMBER
    BiscuitMessage.Type.TIME -> T_MUTED
    BiscuitMessage.Type.ERROR -> T_RED
    BiscuitMessage.Type.CMD -> T_INK
    BiscuitMessage.Type.UNKNOWN -> T_MUTED
}

/**
 * Terminal — the app's command surface, replacing the old Live-Scope top-bar shortcut. Two modes:
 *
 *  • BOARD — a serial-style console to the mesh. Type a raw command (e.g. `scanap`, `wardrive`,
 *    `attack:type=deauth`); it is framed as `CMD:` and sent to the whole fleet, or to one board when
 *    a board chip is selected. The live board log streams back in-line, colour-coded by message type.
 *  • APP — a command palette for the app itself. `help` lists it; a destination keyword (or `go
 *    <name>` / `open <name>`) jumps there; `clear` wipes the scrollback; `version` prints the build.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminalScreen(vm: MainViewModel, onNavigate: (String) -> Unit, onBack: () -> Unit) {
    var mode by remember { mutableStateOf(TermMode.BOARD) }
    var input by remember { mutableStateOf("") }
    var target by remember { mutableStateOf<String?>(null) } // null == ALL (broadcast)
    var kali by remember { mutableStateOf(false) }           // SHELL: wrap commands in Kali proot
    var lastCmd by remember { mutableStateOf("") }           // SHELL: last command, for `save <name>`
    var lastOut by remember { mutableStateOf("") }           // SHELL: its combined output
    var classicHeader by rememberSaveable { mutableStateOf(false) } // palette: mode-image header vs classic crow-trail
    // Each view keeps its OWN scrollback so BOARDS / APP / TERMUX / KALI never bleed into each other.
    val histBoard = remember { mutableStateListOf<TermLine>() }
    val histApp = remember { mutableStateListOf<TermLine>() }
    val histTermux = remember { mutableStateListOf<TermLine>() }
    val histKali = remember { mutableStateListOf<TermLine>() }
    val active = when { mode == TermMode.BOARD -> histBoard; mode == TermMode.APP -> histApp; kali -> histKali; else -> histTermux }
    val accent = termAccent()
    var booting by remember { mutableStateOf(true) }   // opening splash (FlockedUp terminal image + fake script)

    val ctx = LocalContext.current
    // Remember once Kali has actually run here, so the "set it up" prompt stops nagging.
    val shellPrefs = remember { ctx.getSharedPreferences("flock_shell", android.content.Context.MODE_PRIVATE) }
    var kaliReady by remember { mutableStateOf(shellPrefs.getBoolean("kali_ready", false)) }
    val termuxPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    val logFlow = remember(vm) { vm.log ?: MutableStateFlow(emptyList<LogEntry>()) }
    val devFlow = remember(vm) { vm.devices ?: MutableStateFlow(emptyMap<String, BiscuitDevice>()) }
    val entries by logFlow.collectAsState()
    val devMap by devFlow.collectAsState()
    val liveBoards = devMap.values.filter { it.isLive }

    fun push(text: String, tint: Color) { active += TermLine(text, tint, System.currentTimeMillis()) }

    // Arming KALI drops a short note into the KALI view only (the NetHunter dragon is a fitted header).
    var kaliArmed by remember { mutableStateOf(false) }
    LaunchedEffect(kali) {
        if (kali && !kaliArmed) {
            kaliArmed = true
            val note = if (kaliReady) "nethunter armed — Kali ready." else "nethunter armed — run 'kali-setup' once, 'exit' leaves Kali."
            histKali += TermLine(note, T_CYAN, System.currentTimeMillis())
        } else if (!kali && kaliArmed) kaliArmed = false
    }

    fun runApp(raw: String) {
        val c = raw.trim()
        if (c.isEmpty()) return
        push("> $c", T_CYAN)
        val lower = c.lowercase()
        when {
            lower == "help" || lower == "?" -> {
                push("app commands:", T_AMBER)
                push("  help · clear · version · board · go <name> · open <name>", T_MUTED)
                push("destinations (type the name):", T_AMBER)
                DESTS.chunked(3).forEach { row ->
                    push("  " + row.joinToString("  ·  ") { it.key }, T_MUTED)
                }
            }
            lower == "clear" || lower == "cls" -> active.clear()
            lower == "version" || lower == "ver" || lower == "about" ->
                push("FlockedUp v${com.cak3d.biscuitmesh.BuildConfig.VERSION_NAME}", T_GREEN)
            lower == "board" -> { mode = TermMode.BOARD; push("switched to BOARD console", T_GREEN) }
            else -> {
                val q = lower.removePrefix("go ").removePrefix("open ").trim()
                val dest = DESTS.firstOrNull { it.key == q }
                    ?: DESTS.firstOrNull { it.key.startsWith(q) && q.isNotEmpty() }
                    ?: DESTS.firstOrNull { it.label.lowercase().contains(q) && q.isNotEmpty() }
                if (dest != null) {
                    push("→ opening ${dest.label}", T_GREEN)
                    onNavigate(dest.route)
                } else {
                    push("unknown command '$c' — type 'help'", T_RED)
                }
            }
        }
    }

    fun runBoard(raw: String) {
        val c = raw.trim()
        if (c.isEmpty()) return
        val dest = if (target == null) "ALL" else vm.nameFor(target!!)
        push("[$dest] › $c", T_GREEN)
        val t = target
        if (t == null) vm.broadcast(c) else vm.send(t, c)
    }

    fun shellSetupHelp() {
        push("SHELL runs commands in Termux on this phone (Kali via proot).", T_AMBER)
        push("one-time Termux setup — paste in Termux:", T_AMBER)
        push("  mkdir -p ~/.termux", T_MUTED)
        push("  echo 'allow-external-apps=true' >> ~/.termux/termux.properties", T_MUTED)
        push("  termux-reload-settings", T_MUTED)
        push("then allow this app's Termux 'RUN_COMMAND' permission when asked.", T_AMBER)
        push("for Kali:  pkg install proot-distro && proot-distro install kali", T_MUTED)
        push("toggle TERMUX / KALI below; 'setup' reprints this.", T_AMBER)
        push("KALI recon scripts (run 'kali-setup' once first):", T_AMBER)
        push("  kali-setup        update Kali + install the tools", T_MUTED)
        push("  netmap [fast|full] [subnet]   map hosts/MAC/ports", T_MUTED)
        push("  dnsmap [subnet]   names on the LAN (DNS/NetBIOS/mDNS)", T_MUTED)
        push("  hostscan <ip>     deep service/version scan of one host", T_MUTED)
        push("  webcheck <host>   HTTP headers + whatweb fingerprint", T_MUTED)
        push("network profiles — group recon per network:", T_AMBER)
        push("  run a scan (e.g. nmap), then  save <name>", T_MUTED)
        push("  profiles · show <name> · forget <name>", T_MUTED)
    }

    fun runShell(raw: String) {
        val c = raw.trim()
        if (c.isEmpty()) return
        when (c.lowercase()) {
            "clear", "cls" -> { active.clear(); return }
            "setup", "help", "?" -> { shellSetupHelp(); return }
        }
        // Network Profiles — local commands, no Termux needed. Group saved recon per network.
        val lc = c.lowercase()
        when {
            lc.substringBefore(' ') in KALI_SCRIPTS -> {
                // A bundled Kali recon/setup script (on /sdcard). Run through the normal Kali path so
                // its output is captured for 'save <name>'. e.g. netmap [fast|full], hostscan <ip>.
                val name = lc.substringBefore(' ')
                runShell("bash /sdcard/$name.sh " + c.substring(name.length).trim())
                return
            }
            lc == "profiles" || lc == "profile list" -> {
                push("> $c", T_CYAN)
                val all = NetProfiles.loadAll(ctx)
                if (all.isEmpty()) push("no network profiles yet — run a scan, then 'save <name>'", T_MUTED)
                else all.forEach { p -> push("  ◈ ${p.name}  ·  ${p.entries.size} saved", T_GREEN) }
                push("  'show <name>' to view  ·  'forget <name>' to delete", T_MUTED)
                return
            }
            lc.startsWith("save ") -> {
                push("> $c", T_CYAN)
                val name = c.substring(5).trim()
                when {
                    name.isEmpty() -> push("usage: save <profile-name>", T_AMBER)
                    lastOut.isBlank() -> push("nothing to save yet — run a command first", T_AMBER)
                    else -> {
                        val n = NetProfiles.add(ctx, name, lastCmd, lastOut)
                        push("✓ saved to network profile '$name'  ($n entr${if (n == 1) "y" else "ies"})", T_GREEN)
                    }
                }
                return
            }
            lc.startsWith("show ") || lc.startsWith("open ") -> {
                push("> $c", T_CYAN)
                val name = c.substring(5).trim()
                val p = NetProfiles.get(ctx, name)
                if (p == null) { push("no profile '$name' — type 'profiles'", T_AMBER); return }
                push("╭─ ${p.name}  ·  ${p.entries.size} entr${if (p.entries.size == 1) "y" else "ies"}", T_CYAN)
                p.entries.forEach { e ->
                    push("├ \$ ${e.cmd}", T_INK)
                    e.out.trimEnd().split("\n").take(50).forEach { push("│ $it", T_GREEN) }
                }
                push("╰─", T_CYAN)
                return
            }
            lc.startsWith("forget ") -> {
                push("> $c", T_CYAN)
                val name = c.substring(7).trim()
                val gone = NetProfiles.remove(ctx, name)
                push(if (gone) "✓ forgot '$name'" else "no profile '$name'", if (gone) T_MUTED else T_AMBER)
                return
            }
        }
        if (!TermuxRunner.isInstalled(ctx)) {
            push("> $c", T_CYAN)
            push("Termux not installed — get it from F-Droid, then type 'setup'.", T_RED)
            return
        }
        // KALI: run inside Kali whichever way it's installed.
        // NetHunter rootless's `nethunter` is TTY-oriented and swallows inherited stdout when run
        // headlessly (via RUN_COMMAND, no TTY). So run the command redirecting to a file inside
        // Kali's /tmp — which is the shared ~/kali-ar*64/tmp — then read it back from Termux.
        // Fall back to proot-distro, else print how to install Kali.
        val inner = TermuxRunner.shq(c)
        val wrapped = if (kali)
            "R=\$(ls -d \$HOME/kali-ar*64 2>/dev/null | head -1); " +
                "if command -v nethunter >/dev/null 2>&1 && [ -n \"\$R\" ]; then " +
                "O=\"\$R/tmp/.flockedup.out\"; " +
                "nethunter bash -c \"sh -c $inner > /tmp/.flockedup.out 2>&1\" </dev/null; " +
                "cat \"\$O\" 2>/dev/null; rm -f \"\$O\"; " +
                "elif proot-distro list 2>/dev/null | grep -qiw kali; then proot-distro login kali -- sh -c $inner; " +
                "else echo 'Kali not installed. In Termux run:  pkg install wget && wget -O - https://offs.ec/2MceZWr | bash'; fi"
        else c
        push((if (kali) "kali" else "termux") + " \$ $c", T_CYAN)
        TermuxRunner.run(ctx, wrapped) { r ->
            // Termux uses err == -1 (ERRNO_SUCCESS) for success; only > 0 is a real plugin error.
            if (r.err > 0) {
                push("✗ ${r.errmsg ?: "Termux error ${r.err}"}", T_RED)
                push("  if first run: type 'setup' (allow-external-apps + RUN_COMMAND).", T_MUTED)
            }
            r.stdout.trimEnd().let { if (it.isNotEmpty()) it.split("\n").forEach { l -> push(l, T_GREEN) } }
            r.stderr.trimEnd().let { if (it.isNotEmpty()) it.split("\n").forEach { l -> push(l, T_AMBER) } }
            r.exit?.let { if (it != 0) push("exit $it", T_MUTED) }
            // Remember the last run so `save <name>` can file it under a network profile.
            val outText = (r.stdout.trimEnd() + (if (r.stderr.isNotBlank()) "\n" + r.stderr.trimEnd() else "")).trim()
            lastCmd = c
            lastOut = outText
            // Kali actually produced output here → it's set up; stop showing the setup prompt.
            if (kali && r.err <= 0 && outText.isNotBlank() && !outText.contains("Kali not installed") && !kaliReady) {
                kaliReady = true
                shellPrefs.edit().putBoolean("kali_ready", true).apply()
            }
            val recon = Regex("nmap|netdiscover|arp|masscan|nbtscan|iwlist|airodump|ip +neigh").containsMatchIn(c.lowercase())
            if (outText.isNotBlank() && recon) push("↳ 'save <name>' to file this under a network profile", T_MUTED)
        }
    }

    fun submit() {
        val line = input
        input = ""
        when (mode) {
            TermMode.APP -> runApp(line)
            TermMode.BOARD -> runBoard(line)
            TermMode.SHELL -> runShell(line)
        }
    }

    // When SHELL is opened, request the Termux RUN_COMMAND permission if we don't hold it yet.
    LaunchedEffect(mode) {
        if (mode == TermMode.SHELL && TermuxRunner.isInstalled(ctx) &&
            ContextCompat.checkSelfPermission(ctx, TermuxRunner.PERMISSION) != PackageManager.PERMISSION_GRANTED
        ) {
            termuxPerm.launch(TermuxRunner.PERMISSION)
        }
    }

    // Each view shows only ITS OWN scrollback; BOARDS additionally merges the live board log.
    val combined = remember(active.toList(), entries, mode, kali, target) {
        if (mode != TermMode.BOARD) {
            active.toList()
        } else {
            val boardLines = entries
                .filter { target == null || it.address == target }
                .map { e ->
                    val m = e.message
                    val body = if (m.payload.isBlank()) "${m.type}:${m.subtype}" else "${m.type}:${m.subtype} ${m.payload}"
                    TermLine("${vm.nameFor(e.address)}  $body", logTint(m.type), e.timeMs)
                }
            (active.toList() + boardLines).sortedBy { it.ts }.takeLast(400)
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(combined.size) {
        if (combined.isNotEmpty()) listState.animateScrollToItem(combined.lastIndex)
    }

    Scaffold(
        containerColor = TERM_BG,
        topBar = {
            TopAppBar(
                title = { Text("Terminal", fontFamily = MONO) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { classicHeader = !classicHeader }) {
                        Icon(Icons.Default.Palette, contentDescription = "Terminal header", tint = accent)
                    }
                    HelpButton(
                        "Terminal",
                        "Two modes. BOARD is a serial-style console to the mesh — type a raw command " +
                            "like 'scanap', 'wardrive' or 'attack:type=deauth' and it is framed as CMD: and " +
                            "sent to the whole fleet (or one board when you pick a board chip); the live board " +
                            "log streams back, colour-coded. APP is a command palette for the app itself: " +
                            "type 'help', a destination name, or 'go <name>' to jump anywhere; 'clear' and " +
                            "'version' do what they say. SHELL runs real commands through Termux on this " +
                            "phone (toggle KALI to run them inside Kali via proot) — type 'setup' for the " +
                            "one-time Termux steps.",
                    )
                },
            )
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
        Column(Modifier.fillMaxSize()) {
            // Header — each mode gets its own agent-terminal art (tinted to the accent), framed with a
            // HUD border; the palette icon flips to the classic light-trail crow as a backup.
            if (!classicHeader) {
                // Kali gets the NetHunter dragon; otherwise the mode's own agent art. No frame box —
                // just the image tinted to the accent with HUD `+` corner ticks, like the references.
                val shellKali = mode == TermMode.SHELL && kali
                val headerImg = when {
                    mode == TermMode.BOARD -> R.drawable.board_xiao_mono
                    mode == TermMode.APP -> R.drawable.app_flock_mono
                    shellKali -> R.drawable.kali_dragon_mono
                    else -> R.drawable.agent_crow_mono
                }
                val headerLabel = when {
                    mode == TermMode.BOARD -> "BOARDS"
                    mode == TermMode.APP -> "FLYING FLOCKS"
                    shellKali -> "KALI"
                    else -> "AGENT SHELL"
                }
                Box(
                    Modifier.fillMaxWidth().height(150.dp).padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painterResource(headerImg), contentDescription = null,
                        modifier = Modifier.fillMaxSize().padding(14.dp), contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.tint(accent),
                    )
                    Canvas(Modifier.matchParentSize()) { drawHudTicks(accent) }
                    Text(
                        "FLOCK ⟐ $headerLabel", Modifier.align(Alignment.TopStart).padding(2.dp),
                        color = accent, fontFamily = MONO, fontSize = 10.sp, letterSpacing = 2.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else {
                CrowTrailHeader(Modifier.fillMaxWidth().height(110.dp))
            }

            // Mode toggle.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TermMode.entries.forEach { m ->
                    val on = m == mode
                    Surface(
                        color = if (on) accent.copy(alpha = 0.18f) else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                            .border(1.dp, (if (on) accent else T_MUTED).copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable { mode = m },
                    ) {
                        Text(
                            m.label,
                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            color = if (on) accent else T_MUTED,
                            fontFamily = MONO, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }

            // BOARD target selector.
            if (mode == TermMode.BOARD) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TargetChip("ALL", target == null, T_AMBER) { target = null }
                    liveBoards.forEach { d ->
                        TargetChip(vm.nameFor(d.address), target == d.address, T_CYAN) { target = d.address }
                    }
                    if (liveBoards.isEmpty()) {
                        Text("no board connected — commands queue to the fleet", color = T_MUTED,
                            fontFamily = MONO, fontSize = 10.sp)
                    }
                }
            }

            // SHELL target: run in plain Termux or wrap into Kali (proot).
            if (mode == TermMode.SHELL) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TargetChip("TERMUX", !kali, T_CYAN) { kali = false }
                    TargetChip("KALI", kali, accent) { kali = true }
                    val ready = TermuxRunner.isInstalled(ctx)
                    Text(
                        if (ready) "→ runs on this phone via Termux" else "Termux not installed",
                        color = if (ready) T_MUTED else T_RED, fontFamily = MONO, fontSize = 10.sp,
                    )
                }
                // If the backend isn't present, say so and link how to get it.
                if (!TermuxRunner.isInstalled(ctx)) {
                    InstallNotice(accent, "Termux needed for SHELL", "f-droid.org/en/packages/com.termux", ctx)
                } else if (kali && !kaliReady) {
                    InstallNotice(accent, "Kali not set up? run 'kali-setup'", "kali.org/docs/nethunter/nethunter-rootless", ctx)
                }
            }

            // KALI armed: the NetHunter dragon as a header stretched to fill the width.
            if (mode == TermMode.SHELL && kali) {
                FittedAsciiBanner(KALI_ART, T_CYAN, Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp))
            }

            // Scrollback.
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth()
                    .horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp),
                contentPadding = PaddingValues(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                items(combined) { ln ->
                    // softWrap off so wide ASCII banners (the NetHunter dragon) stay intact; the column
                    // scrolls horizontally to read long lines.
                    Text(ln.text, color = ln.tint, fontFamily = MONO, fontSize = 12.sp, softWrap = false, maxLines = 1)
                }
            }

            // Quick chips.
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val chips = when (mode) {
                    TermMode.BOARD -> BOARD_CHIPS
                    TermMode.APP -> APP_CHIPS
                    TermMode.SHELL -> if (kali) KALI_CHIPS else TERMUX_CHIPS
                }
                chips.forEach { chip ->
                    Surface(
                        color = T_INK.copy(alpha = 0.06f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.clickable {
                            when (mode) {
                                TermMode.BOARD -> runBoard(chip)
                                TermMode.APP -> runApp(chip)
                                TermMode.SHELL -> runShell(chip)
                            }
                        },
                    ) {
                        Text(chip, Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            color = T_INK.copy(alpha = 0.85f), fontFamily = MONO, fontSize = 11.sp)
                    }
                }
            }

            // Input line.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MONO),
                    placeholder = {
                        Text(
                            when (mode) {
                                TermMode.BOARD -> "command to the mesh…"
                                TermMode.APP -> "app command or destination…"
                                TermMode.SHELL -> if (kali) "kali command → Termux…" else "shell command → Termux…"
                            },
                            fontFamily = MONO, fontSize = 13.sp, color = T_MUTED,
                        )
                    },
                    leadingIcon = {
                        Text(if (mode == TermMode.APP) ">" else "›", color = accent, fontFamily = MONO,
                            fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submit() }, onDone = { submit() }),
                )
                Surface(
                    color = accent.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(52.dp).clickable { submit() },
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = accent,
                            modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
            // Opening splash: the FlockedUp terminal image + fake script, then reveal.
            if (booting) TerminalBootOverlay(accent) { booting = false }
        }
    }
}

/** A monospace ASCII banner scaled so its widest line fills the available width. */
@Composable
private fun FittedAsciiBanner(lines: List<String>, accent: Color, modifier: Modifier = Modifier) {
    val maxLen = (lines.maxOfOrNull { it.length } ?: 1).coerceAtLeast(1)
    BoxWithConstraints(modifier) {
        val fontSp = (maxWidth.value / (maxLen * 0.62f)).coerceIn(5f, 15f)
        Column {
            lines.forEach { ln ->
                Text(ln, color = accent, fontFamily = MONO, fontSize = fontSp.sp,
                    softWrap = false, maxLines = 1, lineHeight = (fontSp * 1.08f).sp)
            }
        }
    }
}

/**
 * Terminal opening splash — a native spinning emblem of shimmering dots (the terminal "booting up")
 * with startup prompts typing in keystroke-by-keystroke and a blinking cursor. No static image.
 */
@Composable
private fun TerminalBootOverlay(accent: Color, onDone: () -> Unit) {
    var frameNanos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) withFrameNanos { frameNanos = it } }
    val t = frameNanos / 1_000_000_000f

    val shown = remember { mutableStateListOf<String>() }
    var typing by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val seq = listOf(
            "booting flock agent terminal",
            "mounting mesh bridge … ok",
            "probing termux backend …",
            "arming kali proot …",
            "loading recon toolkit … ok",
            "link established. welcome, agent.",
        )
        for (s in seq) {
            typing = ""
            for (ch in s) { typing += ch; delay(13) }
            shown += "> $s"
            typing = ""
            delay(110)
        }
        delay(480); onDone()
    }

    Box(Modifier.fillMaxSize().background(TERM_BG), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Canvas(Modifier.size(180.dp)) { drawBootEmblem(t, accent) }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 30.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                shown.forEach {
                    Text(it, color = accent.copy(alpha = 0.9f), fontFamily = MONO, fontSize = 12.sp)
                }
                if (typing.isNotEmpty()) {
                    val blink = (t * 2f).toInt() % 2 == 0
                    Text(
                        "> $typing" + (if (blink) "▋" else " "),
                        color = accent, fontFamily = MONO, fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

/** The boot emblem: concentric rings of shimmering dots, counter-rotating, with a scan sweep. */
private fun DrawScope.drawBootEmblem(t: Float, accent: Color) {
    val cx = size.width / 2f; val cy = size.height / 2f
    val md = size.minDimension
    for (ri in 0 until 5) {
        val rr = md * (0.12f + ri * 0.084f)
        val count = 10 + ri * 6
        val spin = t * (0.5f + ri * 0.12f) * (if (ri % 2 == 0) 1f else -1f)
        for (i in 0 until count) {
            val a = i.toFloat() / count * (2f * PI.toFloat()) + spin
            val x = cx + rr * cos(a); val y = cy + rr * sin(a)
            val sh = 0.35f + 0.65f * (0.5f + 0.5f * sin(a * 3f + t * 2.4f))
            val dot = 1.4f + sh * 2.2f
            drawCircle(accent.copy(alpha = 0.14f * sh), dot + 2.5f, Offset(x, y))
            drawCircle(accent.copy(alpha = sh), dot, Offset(x, y))
        }
    }
    drawCircle(accent.copy(alpha = 0.18f), md * 0.08f, Offset(cx, cy))
    drawCircle(accent, md * 0.026f, Offset(cx, cy))
    val sa = t * 1.6f
    drawLine(
        accent.copy(alpha = 0.5f), Offset(cx, cy),
        Offset(cx + md * 0.52f * cos(sa), cy + md * 0.52f * sin(sa)), strokeWidth = 1.5f,
    )
}

/** HUD `+` corner ticks inset into a box — the terminal/reference-image frame accent. */
private fun DrawScope.drawHudTicks(accent: Color) {
    val arm = 9f; val inset = 4f; val col = accent.copy(alpha = 0.85f)
    listOf(
        Offset(inset + arm, inset + arm), Offset(size.width - inset - arm, inset + arm),
        Offset(inset + arm, size.height - inset - arm), Offset(size.width - inset - arm, size.height - inset - arm),
    ).forEach { c ->
        drawLine(col, Offset(c.x - arm, c.y), Offset(c.x + arm, c.y), strokeWidth = 1.6f)
        drawLine(col, Offset(c.x, c.y - arm), Offset(c.x, c.y + arm), strokeWidth = 1.6f)
    }
}

/** A tappable "tool not installed → here's how to get it" notice with a link. */
@Composable
private fun InstallNotice(accent: Color, title: String, url: String, ctx: android.content.Context) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp).clickable {
            runCatching {
                ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://$url")))
            }
        },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("⚠ $title", color = T_AMBER, fontFamily = MONO, fontSize = 11.sp)
        Text("get it ↗ $url", color = accent, fontFamily = MONO, fontSize = 11.sp,
            textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline, maxLines = 1)
    }
}

@Composable
private fun TargetChip(name: String, on: Boolean, tint: Color, onClick: () -> Unit) {
    Surface(
        color = if (on) tint.copy(alpha = 0.18f) else Color.Transparent,
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
            .border(1.dp, (if (on) tint else T_MUTED).copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
    ) {
        Text(name.uppercase(), Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            color = if (on) tint else T_MUTED, fontFamily = MONO, fontSize = 10.sp,
            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
    }
}
