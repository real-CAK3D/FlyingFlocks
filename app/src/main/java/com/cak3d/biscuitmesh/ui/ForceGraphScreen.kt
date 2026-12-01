package com.cak3d.biscuitmesh.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cak3d.biscuitmesh.MainViewModel
import com.cak3d.biscuitmesh.model.LogEntry
import com.cak3d.biscuitmesh.protocol.BiscuitMessage
import com.cak3d.biscuitmesh.sensors.OuiDb
import com.cak3d.biscuitmesh.sensors.PhoneScanRow
import com.cak3d.biscuitmesh.wardrive.SampleKind
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// The Signals "Graph" window: a live constellation of every radio device around you.
// Three selectable views share one device/edge model drawn from the phone's Wi-Fi/BLE
// scan and the board's DATA:STA station sniff:
//   CONSTELLATION — devices grouped into labelled clusters (by vendor / type / band),
//                   each a little star-figure with a bright anchor and spokes to its
//                   members, so "these relate" reads at a glance.
//   SKY           — every device as a twinkling star, scattered and sized/brightened by
//                   signal, no links: a calm overview of everything heard.
//   GRAPH         — the original force-directed who-talks-to-whom graph (STA↔AP springs).

private const val AP = 0
private const val STA = 1
private const val BT = 2

private val NODE_AP = Color(0xFF22D3EE)
private val NODE_STA = Color(0xFFFF5470)
private val NODE_BT = Color(0xFF7C9CFF)
private val EDGE = Color(0x33FFFFFF)

// Green-forward accent palette for constellation clusters — reads on-brand on dark.
private val GROUP_COLORS = listOf(
    Color(0xFF34D399), Color(0xFF22D3EE), Color(0xFF86EFAC), Color(0xFF5EEAD4),
    Color(0xFFA3E635), Color(0xFF7C9CFF), Color(0xFFFF5470), Color(0xFFFBBF24),
    Color(0xFF2DD4BF), Color(0xFF4ADE80), Color(0xFF38BDF8), Color(0xFFF472B6),
)

private const val TAU = 6.2831855f

private fun nodeColor(t: Int) = when (t) { AP -> NODE_AP; STA -> NODE_STA; else -> NODE_BT }
private fun typeName(t: Int) = when (t) { AP -> "Wi-Fi"; STA -> "Client"; else -> "Bluetooth" }

/** 0 (weak) .. 1 (strong) from an RSSI in dBm. */
private fun signalNorm(rssi: Int): Float = ((rssi + 95f) / 65f).coerceIn(0f, 1f)

// ── Shared device model ───────────────────────────────────────────────────────

private class Dev(
    val id: String, val type: Int, val label: String,
    val rssi: Int, val vendor: String?, val band: Int, // band: 0 unknown, 24, 5
)

private class DeviceSet(val devs: List<Dev>, val edges: List<Pair<Int, Int>>)

private fun buildDevices(scan: List<PhoneScanRow>, log: List<LogEntry>): DeviceSet {
    val list = ArrayList<Dev>()
    val index = LinkedHashMap<String, Int>()
    fun ensure(id: String, type: Int, label: String, rssi: Int, band: Int): Int {
        val k = id.lowercase()
        index[k]?.let { return it }
        val i = list.size
        list.add(Dev(k, type, label, rssi, OuiDb.vendor(k), band))
        index[k] = i
        return i
    }

    scan.filter { it.kind == SampleKind.AP }.sortedByDescending { it.rssi }.take(40)
        .forEach { ensure(it.id, AP, it.label.ifBlank { "(hidden)" }, it.rssi, if (it.is5GHz) 5 else if (it.channel > 0) 24 else 0) }
    scan.filter { it.kind == SampleKind.BT }.sortedByDescending { it.rssi }.take(30)
        .forEach { ensure(it.id, BT, it.label.ifBlank { "·" }, it.rssi, 0) }

    val edges = ArrayList<Pair<Int, Int>>()
    log.asSequence()
        .filter { it.message.type == BiscuitMessage.Type.DATA && it.message.subtype == "STA" }
        .mapNotNull {
            val f = it.message.payload.split(",")
            val mac = f.getOrNull(0)?.takeIf { s -> s.isNotBlank() } ?: return@mapNotNull null
            val bssid = f.getOrNull(1)?.takeIf { s -> s.isNotBlank() } ?: return@mapNotNull null
            mac.lowercase() to bssid.lowercase()
        }
        .distinct().take(80)
        .forEach { (mac, bssid) ->
            val sta = ensure(mac, STA, OuiDb.vendor(mac) ?: "client", -75, 0)
            val ap = ensure(bssid, AP, "AP", -80, 0)
            edges.add(sta to ap)
        }

    return DeviceSet(list, edges)
}

// ── Force-directed graph (GRAPH view) ─────────────────────────────────────────

private class GNode(var x: Float, var y: Float, var vx: Float = 0f, var vy: Float = 0f, val type: Int, val label: String)
private class Graph(val nodes: List<GNode>, val edges: List<Pair<Int, Int>>)

private fun buildGraph(set: DeviceSet): Graph {
    val rnd = Random(1234)
    fun pos() = 0.35f + rnd.nextFloat() * 0.30f
    val nodes = set.devs.map { GNode(pos(), pos(), type = it.type, label = it.label) }
    return Graph(nodes, set.edges)
}

private fun step(g: Graph, alpha: Float) {
    val n = g.nodes
    val kRep = 0.00035f
    for (i in n.indices) {
        var fx = 0f; var fy = 0f
        val a = n[i]
        for (j in n.indices) {
            if (i == j) continue
            val b = n[j]
            var dx = a.x - b.x; var dy = a.y - b.y
            var d2 = dx * dx + dy * dy
            if (d2 < 1e-4f) { dx = (Random.nextFloat() - 0.5f) * 0.01f; dy = (Random.nextFloat() - 0.5f) * 0.01f; d2 = 1e-4f }
            val f = kRep / d2
            val inv = 1f / sqrt(d2)
            fx += dx * inv * f; fy += dy * inv * f
        }
        fx += (0.5f - a.x) * 0.012f
        fy += (0.5f - a.y) * 0.012f
        a.vx = (a.vx + fx) * 0.82f
        a.vy = (a.vy + fy) * 0.82f
    }
    for ((ai, bi) in g.edges) {
        val a = n[ai]; val b = n[bi]
        val dx = b.x - a.x; val dy = b.y - a.y
        val d = sqrt(dx * dx + dy * dy).coerceAtLeast(1e-3f)
        val f = (d - 0.12f) * 0.06f
        val ux = dx / d; val uy = dy / d
        a.vx += ux * f; a.vy += uy * f
        b.vx -= ux * f; b.vy -= uy * f
    }
    val maxStep = 0.012f
    for (node in n) {
        var mvx = node.vx * alpha
        var mvy = node.vy * alpha
        val m = sqrt(mvx * mvx + mvy * mvy)
        if (m > maxStep) { val k = maxStep / m; mvx *= k; mvy *= k }
        node.x = (node.x + mvx).coerceIn(0.04f, 0.96f)
        node.y = (node.y + mvy).coerceIn(0.04f, 0.96f)
    }
}

// ── Sky layout (SKY view) ─────────────────────────────────────────────────────

private fun hash(s: String): Int {
    var h = -1028477387
    for (c in s) h = 31 * h + c.code
    return h
}
private fun frac01(h: Int): Float = (((h and 0x7fffffff) % 100000) / 100000f)

private class SkyLayout(val x: FloatArray, val y: FloatArray, val phase: FloatArray)

private fun buildSky(set: DeviceSet): SkyLayout {
    val n = set.devs.size
    val x = FloatArray(n); val y = FloatArray(n); val phase = FloatArray(n)
    set.devs.forEachIndexed { i, d ->
        x[i] = 0.05f + frac01(hash(d.id)) * 0.90f
        y[i] = 0.08f + frac01(hash(d.id + "#y")) * 0.84f
        phase[i] = frac01(hash(d.id + "#p")) * TAU
    }
    return SkyLayout(x, y, phase)
}

// ── Constellation layout (CONSTELLATION view) ─────────────────────────────────

private enum class GroupBy(val label: String) { VENDOR("Vendor"), TYPE("Type"), BAND("Band") }

private fun bandLabel(d: Dev) = when {
    d.band == 5 -> "5 GHz"; d.band == 24 -> "2.4 GHz"; d.type == BT -> "Bluetooth"; else -> "Unknown band"
}
private fun groupKey(d: Dev, by: GroupBy) = when (by) {
    GroupBy.VENDOR -> d.vendor ?: "Unknown vendor"
    GroupBy.TYPE -> typeName(d.type)
    GroupBy.BAND -> bandLabel(d)
}

private class Cluster(val name: String, val color: Color, val cx: Float, val cy: Float, val members: List<Int>)
private class ConstLayout(val x: FloatArray, val y: FloatArray, val clusters: List<Cluster>)

private fun buildConstellation(set: DeviceSet, by: GroupBy): ConstLayout {
    val n = set.devs.size
    val x = FloatArray(n); val y = FloatArray(n)
    val grouped = set.devs.indices.groupBy { groupKey(set.devs[it], by) }
    val sorted = grouped.entries.sortedByDescending { it.value.size }
    val top = sorted.take(14).map { it.key to it.value }
    val rest = sorted.drop(14).flatMap { it.value }
    val groups = if (rest.isNotEmpty()) top + ("Other" to rest) else top

    val clusters = ArrayList<Cluster>(groups.size)
    val g = groups.size.coerceAtLeast(1)
    groups.forEachIndexed { gi, (name, membersRaw) ->
        // Phyllotaxis placement of cluster centres — evenly spread, never overlapping badly.
        val r = 0.09f + 0.40f * sqrt((gi + 0.5f) / g)
        val ang = gi * 2.399963f
        val cx = (0.5f + r * cos(ang)).coerceIn(0.1f, 0.9f)
        val cy = (0.5f + r * sin(ang)).coerceIn(0.12f, 0.9f)
        // Strongest signal is the anchor at centre; the rest ring around it.
        val members = membersRaw.sortedByDescending { set.devs[it].rssi }
        val count = members.size
        val ringR = (0.028f + 0.013f * count).coerceAtMost(0.12f)
        val seed = frac01(hash(name)) * TAU
        members.forEachIndexed { mi, dev ->
            if (mi == 0) { x[dev] = cx; y[dev] = cy }
            else {
                val a = seed + (mi - 1) * TAU / (count - 1).coerceAtLeast(1)
                x[dev] = (cx + ringR * cos(a)).coerceIn(0.03f, 0.97f)
                y[dev] = (cy + ringR * sin(a)).coerceIn(0.05f, 0.97f)
            }
        }
        clusters.add(Cluster(name, GROUP_COLORS[gi % GROUP_COLORS.size], cx, cy, members))
    }
    return ConstLayout(x, y, clusters)
}

// ── Screen ────────────────────────────────────────────────────────────────────

private enum class GraphView(val label: String) {
    CONSTELLATION("Constellation"), SKY("Sky"), GRAPH("Graph")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForceGraphScreen(vm: MainViewModel, onBack: () -> Unit) {
    val scan by vm.phoneScanResults.collectAsStateWithLifecycle(initialValue = emptyList())
    val logFlow = vm.log ?: remember { MutableStateFlow(emptyList<LogEntry>()) }
    val log by logFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    var view by remember { mutableStateOf(GraphView.CONSTELLATION) }
    var groupBy by remember { mutableStateOf(GroupBy.VENDOR) }

    // Rebuild the device set only when the heard devices/edges actually change.
    val signature = remember(scan, log) {
        val ids = scan.filter { it.kind == SampleKind.AP || it.kind == SampleKind.BT }.map { it.id }
        val staIds = log.count { it.message.type == BiscuitMessage.Type.DATA && it.message.subtype == "STA" }
        ids.sorted().joinToString() + "|" + staIds
    }
    val set = remember(signature) { buildDevices(scan, log) }
    val sky = remember(signature) { buildSky(set) }
    val constellation = remember(signature, groupBy) { buildConstellation(set, groupBy) }
    val graph = remember(signature) { buildGraph(set) }

    var frame by remember { mutableLongStateOf(0L) }
    LaunchedEffect(view, graph) {
        // One animation loop: GRAPH cools a force sim then idles; SKY/CONSTELLATION just
        // need frame ticks to twinkle. Reading `frame` in the Canvas drives the redraw.
        var alpha = if (view == GraphView.GRAPH) 1f else 0f
        while (true) {
            withFrameNanos { t -> frame = t }
            if (view == GraphView.GRAPH) {
                if (graph.nodes.isNotEmpty() && alpha > 0.02f) { step(graph, alpha); alpha *= 0.985f }
                else delay(200) // settled: stop spinning the CPU
            }
        }
    }
    val tSec = frame / 1_000_000_000f

    val subtitle = when (view) {
        GraphView.CONSTELLATION -> "Devices grouped into constellations by ${groupBy.label.lowercase()} — the bright star anchors each cluster."
        GraphView.SKY -> "Every radio device near you as a star, brighter the stronger its signal — a calm overview."
        GraphView.GRAPH -> "Every radio device, linked by who's talking to whom — not a map."
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Constellations") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    HelpButton(
                        "Device Constellations",
                        "A live sky of the radio devices around you — not a geographic map. Each dot is one device " +
                            "the phone (or a connected board) can hear: Wi-Fi access points, the clients talking to them, " +
                            "and loose Bluetooth gadgets, sized by signal strength.\n\n" +
                            "CONSTELLATION groups devices that belong together — switch the grouping between Vendor, Type " +
                            "and Band — and links each cluster into a little star-figure around its strongest member. " +
                            "SKY scatters everything as twinkling stars for a calm overview. GRAPH is the force-directed " +
                            "web where a line means a board's sniff caught a client using a particular access point.\n\n" +
                            "It fills in as you scan Wi-Fi/Bluetooth or run a station sniff on a board.",
                    )
                },
            )
        },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            // VIEW switcher.
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GraphView.entries.forEach { v -> Chip(v.label, v == view) { view = v } }
            }
            // Group-by sub-switcher, only in constellation mode.
            if (view == GraphView.CONSTELLATION) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("GROUP", fontFamily = FontFamily.Monospace, fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f))
                    GroupBy.entries.forEach { gb -> Chip(gb.label, gb == groupBy, small = true) { groupBy = gb } }
                }
            }

            Box(Modifier.fillMaxSize()) {
                Canvas(Modifier.fillMaxSize()) {
                    if (frame < 0L) return@Canvas // touch the frame tick so each step redraws
                    val w = size.width; val h = size.height
                    fun px(nx: Float) = nx * w
                    fun py(ny: Float) = ny * h

                    when (view) {
                        GraphView.GRAPH -> {
                            for ((ai, bi) in graph.edges) {
                                val a = graph.nodes[ai]; val b = graph.nodes[bi]
                                drawLine(EDGE, Offset(px(a.x), py(a.y)), Offset(px(b.x), py(b.y)), strokeWidth = 1.5f)
                            }
                            for (node in graph.nodes) {
                                val c = nodeColor(node.type)
                                val r = when (node.type) { AP -> 9f; STA -> 5f; else -> 6f }
                                drawCircle(c.copy(alpha = 0.22f), r + 4f, Offset(px(node.x), py(node.y)))
                                drawCircle(c, r, Offset(px(node.x), py(node.y)))
                            }
                            drawContext.canvas.nativeCanvas.apply {
                                val paint = android.graphics.Paint().apply {
                                    color = android.graphics.Color.argb(200, 180, 220, 255)
                                    textSize = 22f; isAntiAlias = true
                                }
                                graph.nodes.filter { it.type == AP }.forEach { node ->
                                    drawText(node.label.take(16), px(node.x) + 11f, py(node.y) + 7f, paint)
                                }
                            }
                        }

                        GraphView.SKY -> {
                            set.devs.forEachIndexed { i, d ->
                                val bright = 0.25f + 0.75f * signalNorm(d.rssi)
                                val tw = 0.55f + 0.45f * sin(tSec * 2.2f + sky.phase[i])
                                val a = (bright * tw).coerceIn(0.06f, 1f)
                                val r = 1.2f + 4.6f * signalNorm(d.rssi)
                                val c = nodeColor(d.type)
                                val cx = px(sky.x[i]); val cy = py(sky.y[i])
                                drawCircle(c.copy(alpha = a * 0.18f), r + 5f, Offset(cx, cy))
                                drawCircle(Color.White.copy(alpha = a * 0.85f), r, Offset(cx, cy))
                                drawCircle(c.copy(alpha = a), r * 0.6f, Offset(cx, cy))
                            }
                        }

                        GraphView.CONSTELLATION -> {
                            val pulse = 0.85f + 0.15f * sin(tSec * 1.6f)
                            for (cl in constellation.clusters) {
                                val anchor = cl.members.first()
                                val ax = px(constellation.x[anchor]); val ay = py(constellation.y[anchor])
                                // Spokes from the anchor to each member.
                                for (k in 1 until cl.members.size) {
                                    val m = cl.members[k]
                                    drawLine(cl.color.copy(alpha = 0.22f), Offset(ax, ay),
                                        Offset(px(constellation.x[m]), py(constellation.y[m])), strokeWidth = 1.4f, cap = StrokeCap.Round)
                                }
                                // Faint ring joining the outer members, closing the figure.
                                if (cl.members.size >= 3) {
                                    for (k in 1 until cl.members.size) {
                                        val m0 = cl.members[k]
                                        val m1 = cl.members[if (k + 1 < cl.members.size) k + 1 else 1]
                                        drawLine(cl.color.copy(alpha = 0.10f),
                                            Offset(px(constellation.x[m0]), py(constellation.y[m0])),
                                            Offset(px(constellation.x[m1]), py(constellation.y[m1])), strokeWidth = 1f)
                                    }
                                }
                                // Stars.
                                cl.members.forEachIndexed { mi, m ->
                                    val d = set.devs[m]
                                    val base = 2.6f + 5f * signalNorm(d.rssi)
                                    val r = if (mi == 0) base + 2.5f else base
                                    val cx = px(constellation.x[m]); val cy = py(constellation.y[m])
                                    drawCircle(cl.color.copy(alpha = 0.18f * pulse), r + 5f, Offset(cx, cy))
                                    drawCircle(cl.color, r, Offset(cx, cy))
                                    if (mi == 0) drawCircle(Color.White.copy(alpha = 0.9f), r * 0.45f, Offset(cx, cy))
                                }
                            }
                            // Cluster labels, drawn last so they sit on top.
                            drawContext.canvas.nativeCanvas.apply {
                                val paint = android.graphics.Paint().apply {
                                    color = android.graphics.Color.argb(220, 210, 240, 220)
                                    textSize = 24f; isAntiAlias = true; isFakeBoldText = true
                                }
                                for (cl in constellation.clusters) {
                                    val anchor = cl.members.first()
                                    val label = cl.name.take(16) + "  " + cl.members.size
                                    drawText(label, px(constellation.x[anchor]) + 12f, py(constellation.y[anchor]) - 10f, paint)
                                }
                            }
                        }
                    }
                }

                Text(
                    subtitle,
                    Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )

                if (set.devs.isEmpty()) {
                    Text(
                        "No devices yet. Scan on the Wi-Fi or Bluetooth tab, or run a station sniff on a board, and the stars fill in.",
                        Modifier.align(Alignment.Center).fillMaxWidth().padding(24.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    )
                } else {
                    Column(
                        Modifier.align(Alignment.BottomStart).padding(12.dp).padding(bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            LegendDot(NODE_AP, "Wi-Fi AP")
                            LegendDot(NODE_STA, "Client")
                            LegendDot(NODE_BT, "Bluetooth")
                        }
                        Text(
                            "${set.devs.count { it.type == AP }} APs · ${set.devs.count { it.type == STA }} clients · ${set.devs.count { it.type == BT }} BLE" +
                                if (view == GraphView.GRAPH) " · ${graph.edges.size} links"
                                else if (view == GraphView.CONSTELLATION) " · ${constellation.clusters.size} clusters" else "",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, small: Boolean = false, onClick: () -> Unit) {
    val bg = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
    Text(
        label.uppercase(),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
        fontFamily = FontFamily.Monospace,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        fontSize = if (small) 11.sp else 13.sp,
        modifier = Modifier
            .clickable { onClick() }
            .background(bg, RoundedCornerShape(50))
            .padding(horizontal = if (small) 10.dp else 14.dp, vertical = if (small) 4.dp else 7.dp),
    )
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).background(color, CircleShape))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
    }
}
