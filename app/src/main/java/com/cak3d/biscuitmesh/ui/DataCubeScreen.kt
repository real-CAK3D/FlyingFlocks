package com.cak3d.biscuitmesh.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import com.cak3d.biscuitmesh.MainViewModel
import com.cak3d.biscuitmesh.sensors.OuiDb
import com.cak3d.biscuitmesh.sensors.PhoneScanRow
import com.cak3d.biscuitmesh.wardrive.SampleKind
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val MONO = FontFamily.Monospace

/**
 * A layer drawn on one FACE of the cube (top, a side wall, or the bottom) rather than a flat
 * horizontal slice — so the four layers wrap the cube like the reference multilayer diagram. Each
 * plane has a centre and two in-plane unit basis vectors (u, v); a node's (x, z) maps onto them.
 */
private class LayerPlane(
    val name: String, val tint: Color,
    val cx: Float, val cy: Float, val cz: Float,   // plane centre
    val ux: Float, val uy: Float, val uz: Float,   // in-plane basis u
    val vx: Float, val vy: Float, val vz: Float,   // in-plane basis v
)

private val LAYERS = listOf(
    // Wi-Fi 2.4 — TOP face (y = +1)
    LayerPlane("Wi-Fi 2.4", Color(0xFF5FD36A), 0f, 1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f),
    // Wi-Fi 5/6 — LEFT wall (x = -1)
    LayerPlane("Wi-Fi 5/6", Color(0xFF22D3EE), -1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f),
    // Bluetooth — RIGHT wall (x = +1)
    LayerPlane("Bluetooth", Color(0xFFFF6FA5), 1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f),
    // Satellites — BOTTOM face (y = -1)
    LayerPlane("Satellites", Color(0xFFFFD166), 0f, -1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f),
    // Cellular — FRONT face (z = +1)
    LayerPlane("Cellular", Color(0xFFFF9F45), 0f, 0f, 1f, 1f, 0f, 0f, 0f, 1f, 0f),
    // Sub-GHz — BACK face (z = -1)
    LayerPlane("Sub-GHz", Color(0xFFA78BFA), 0f, 0f, -1f, 1f, 0f, 0f, 0f, 1f, 0f),
)

/** 3D point of a node at plane-local (nx, nz) on its layer's face. */
private fun nodePoint(layer: Int, nx: Float, nz: Float): FloatArray {
    val L = LAYERS[layer]
    return floatArrayOf(
        L.cx + L.ux * nx + L.vx * nz,
        L.cy + L.uy * nx + L.vy * nz,
        L.cz + L.uz * nx + L.vz * nz,
    )
}

/** Which related nodes to wire up when one is selected. */
private enum class NeighborMode(val label: String) { VENDOR("Vendor"), LAYER("Layer"), NEARBY("Nearby"), OFF("Off") }

private const val CUBE_TAU = (2.0 * PI).toFloat()

private fun fnv(s: String): Int { var h = 2166136261.toInt(); for (c in s) h = (h xor c.code) * 16777619; return h }

/**
 * A co-location cluster — a group whose contacts appear on TWO OR MORE different layers (a device heard
 * on both Wi-Fi and Bluetooth is one physical thing in one place). It spawns a dot in the CENTRE of the
 * cube, wired to each of its members out on their walls; centre dots that land near each other then link
 * up — so co-located, like devices form a constellation in the middle while the devices stay on their
 * faces. [pos] is a 3D point near the cube centre; [members] are indices into the node list.
 */
private class CenterCluster(val key: String, val tint: Color, val pos: FloatArray, val members: List<Int>)

/** Place a centre dot deterministically near the cube centre from a cluster key. */
private fun centerFor(key: String, nodes: List<CubeNode>, idxs: List<Int>): CenterCluster {
    val gh = fnv(key)
    val theta = ((gh ushr 1) and 0xFFFF) / 65535f * CUBE_TAU
    val phi = (((gh ushr 17) and 0xFFFF) / 65535f).coerceIn(0.2f, 0.8f) * PI.toFloat()
    val rr = 0.12f + ((gh ushr 5) and 0xFF) / 255f * 0.2f        // near the centre, lightly spread out
    val sinP = sin(phi)
    return CenterCluster(key, LAYERS[nodes[idxs[0]].layer].tint,
        floatArrayOf(rr * sinP * cos(theta), rr * cos(phi), rr * sinP * sin(theta)), idxs)
}

/**
 * The middle constellation: dots in the centre of the cube, each fusing contacts that are "in the
 * same place," wired out to their members on the walls. Two ways a centre dot forms:
 *  1) same OUI vendor heard on >=2 bands — literally one physical device on two radios; and
 *  2) co-location by distance — contacts across >=2 bands at a similar signal (≈ the same distance
 *     from you) fuse into a dot, so a nearby Wi-Fi AP + Bluetooth device + overhead satellite read
 *     as one spot. The strongest few such clusters make the constellation, so it's reliably there.
 */
private fun buildCenterClusters(nodes: List<CubeNode>): List<CenterCluster> {
    if (nodes.size < 2) return emptyList()
    val used = HashSet<Int>()
    val out = ArrayList<CenterCluster>()

    // 1) Shared-vendor cross-band fusion (the strongest signal of co-location).
    val byGroup = HashMap<String, MutableList<Int>>()
    nodes.forEachIndexed { i, n ->
        if (n.group.isNotBlank() && !n.group.startsWith("sat:")) byGroup.getOrPut(n.group) { ArrayList() }.add(i)
    }
    for ((g, idxs) in byGroup) {
        if (idxs.size < 2 || idxs.mapTo(HashSet()) { nodes[it].layer }.size < 2) continue
        idxs.forEach { used.add(it) }
        out.add(centerFor("v:$g", nodes, idxs))
    }

    // 2) Distance-band co-location — bucket the rest by signal (≈ distance); any bucket spanning
    //    >=2 bands fuses. Keep the nearest (strongest) buckets and the strongest few per cluster.
    val remaining = nodes.indices.filter { it !in used }
    remaining.groupBy { (nodes[it].sig * 7f).toInt().coerceIn(0, 7) }
        .filter { (_, idxs) -> idxs.size >= 2 && idxs.mapTo(HashSet()) { nodes[it].layer }.size >= 2 }
        .entries.sortedByDescending { it.key }        // nearest first
        .take(5)
        .forEach { (bucket, idxs) ->
            val members = idxs.sortedByDescending { nodes[it].sig }.take(6)
            out.add(centerFor("d:$bucket", nodes, members))
        }
    return out
}

/** One plotted contact: layer index, position on its plane, signal 0..1, and its detail. */
private data class CubeNode(
    val id: String,
    val label: String,
    val layer: Int,
    val sig: Float,
    val x: Float,
    val z: Float,
    val sub: String,
    /** Grouping key for cross-layer neighbours: OUI vendor (Wi-Fi/BT) or constellation (sats). */
    val group: String,
    val detail: List<Pair<String, String>>,
    /** The 3D model to draw on the detail card — classified from name/vendor, not just the band. */
    val kind: DeviceKind,
)

/** Deterministic position on a plane from an id, so a device keeps its spot frame to frame. */
private fun hashPos(id: String): Pair<Float, Float> {
    var h = 2166136261.toInt()
    for (c in id) h = (h xor c.code) * 16777619
    val a = ((h ushr 1) and 0xFFFF) / 65535f
    val b = ((h ushr 17) and 0xFFFF) / 65535f
    return (a * 2f - 1f) * 0.78f to (b * 2f - 1f) * 0.78f
}

private fun rssiSig(rssi: Int): Float = ((rssi + 100f) / 70f).coerceIn(0.05f, 1f)

private fun ago(ms: Long): String {
    val s = (System.currentTimeMillis() - ms) / 1000
    return when {
        s < 60 -> "${s}s ago"
        s < 3600 -> "${s / 60}m ago"
        else -> "${s / 3600}h ago"
    }
}

/**
 * Data Cube — the whole live picture in one rotatable 3D diagram. Four stacked layers (Wi-Fi 2.4,
 * Wi-Fi 5/6, Bluetooth, satellites), each a plane of contacts the app is hearing right now, sized by
 * signal and wired to their nearest neighbour. Drag to spin the cube; tap any node to read it —
 * name, vendor, signal, channel and when it was last seen. A living map of everything collected.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataCubeScreen(vm: MainViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { OuiDb.ensureLoaded(ctx) }
    DisposableEffect(vm) {
        vm.startPhoneScan(wifi = true, ble = true)
        vm.startGnss()
        vm.startCell()
        onDispose { vm.stopPhoneScan(); vm.stopGnss(); vm.stopCell() }
    }
    val rows by vm.phoneScanResults.collectAsState()
    val gnss by vm.gnssState.collectAsState()
    val cell by vm.cellState.collectAsState()
    val rfFlow = remember(vm) {
        vm.wardriveSamples ?: kotlinx.coroutines.flow.MutableStateFlow(emptyMap())
    }
    val rfMap by rfFlow.collectAsState()

    // Session sightings history: first/last seen + how many scan cycles each contact appeared in.
    val history = remember { HashMap<String, Sighting>() }
    val nodes = remember(rows, gnss, cell, rfMap) {
        updateHistory(history, rows, gnss)
        buildNodes(rows, gnss, cell.cells, rfMap, history)
    }
    // Nearest-neighbour edges within each layer (index pairs into [nodes]).
    val edges = remember(nodes) { buildEdges(nodes) }
    // Co-location clusters: a device heard on >=2 bands spawns a linked dot in the cube's centre.
    val centers = remember(nodes) { buildCenterClusters(nodes) }

    var rotY by remember { mutableFloatStateOf(0.6f) }
    var rotX by remember { mutableFloatStateOf(0.5f) }
    var cubeZoom by remember { mutableFloatStateOf(1f) }     // pinch-to-zoom scale
    var autoSpin by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf<CubeNode?>(null) }
    var neighborMode by remember { mutableStateOf(NeighborMode.VENDOR) }

    // Which nodes to wire to the selected one (shared vendor, same layer, or none).
    val neighborIds = remember(selected, neighborMode, nodes) {
        val s = selected
        when {
            s == null || neighborMode == NeighborMode.OFF -> emptySet()
            neighborMode == NeighborMode.VENDOR -> if (s.group.isBlank()) emptySet()
                else nodes.asSequence().filter { it.id != s.id && it.group == s.group }.map { it.id }.toSet()
            // Similar signal strength ≈ similar distance from you (the cube's "relative distance").
            neighborMode == NeighborMode.NEARBY ->
                nodes.asSequence().filter { it.id != s.id && kotlin.math.abs(it.sig - s.sig) < 0.12f }.map { it.id }.toSet()
            else -> nodes.asSequence().filter { it.id != s.id && it.layer == s.layer }.map { it.id }.toSet()
        }
    }

    LaunchedEffect(autoSpin) { while (autoSpin) { rotY += 0.004f; delay(33) } }

    Scaffold(
        containerColor = Color(0xFF04070A),
        topBar = {
            TopAppBar(
                title = { Text("Data Cube", fontFamily = MONO) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    HelpButton(
                        "Data Cube",
                        "Everything the app is hearing, inside one rotatable, see-through 3D cube. Six " +
                            "layers wrap the cube's faces — Wi-Fi 2.4 on top, satellites on the floor, " +
                            "Wi-Fi 5/6 and Bluetooth on the side walls, Cellular on the front and Sub-GHz on " +
                            "the back — each a plane of live contacts sized by signal and linked to their " +
                            "nearest neighbour. The cube " +
                            "is drawn as a wireframe so the front and back never hide the sides. Drag to spin; " +
                            "tap a node to read its name, vendor, signal, channel, when it was last seen, when " +
                            "you first saw it and how many times this session. The LINK control wires a tapped " +
                            "node to its neighbours — everything from the same vendor across all layers, or " +
                            "everything on its own layer. When one device is heard on more than one band " +
                            "(Wi-Fi and Bluetooth, say) it's one thing in one place, so a bright dot forms in " +
                            "the CENTRE wired out to each of its faces; centre dots near each other link into " +
                            "a constellation in the middle, while the devices stay on their walls.",
                    )
                },
            )
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            val hits = remember { ArrayList<Triple<Float, Float, CubeNode>>() }

            Canvas(
                Modifier.fillMaxSize()
                    .help("The cube", "Everything you're hearing now as a rotatable 3D diagram — Wi-Fi 2.4/5, Bluetooth, satellites & sub-GHz as stacked layers. Drag to spin; tap a glowing node for its details.")
                    .pointerInput(Unit) {
                        // One finger spins the cube; two fingers pinch to zoom in on the layers.
                        detectTransformGestures { _, pan, zoom, _ ->
                            autoSpin = false
                            rotY += pan.x * 0.006f
                            rotX = (rotX + pan.y * 0.006f).coerceIn(-1.3f, 1.3f)
                            cubeZoom = (cubeZoom * zoom).coerceIn(0.6f, 4f)
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { tap ->
                            val hit = hits.minByOrNull { (x, y, _) ->
                                val dx = x - tap.x; val dy = y - tap.y; dx * dx + dy * dy
                            }?.takeIf { (x, y, _) ->
                                val dx = x - tap.x; val dy = y - tap.y; dx * dx + dy * dy < 80f * 80f
                            }?.third
                            selected = hit
                            if (hit != null) autoSpin = false
                        }
                    },
            ) {
                hits.clear()
                val cx = cos(rotX); val sx = sin(rotX)
                val cy = cos(rotY); val sy = sin(rotY)
                val scale = size.minDimension * 0.34f * cubeZoom
                val center = Offset(size.width / 2f, size.height * 0.46f)

                fun project(x: Float, y: Float, z: Float): Triple<Float, Float, Float> {
                    val x1 = x * cy + z * sy; val z1 = -x * sy + z * cy
                    val y1 = y * cx - z1 * sx; val z2 = y * sx + z1 * cx
                    val persp = 1f / (1f + z2 * 0.22f)
                    return Triple(center.x + x1 * scale * persp, center.y - y1 * scale * persp, z2)
                }

                // The containing cube: 12 edges only (no face fills), so the front and rear are
                // see-through and you read the layers inside accurately. Near edges draw brighter.
                val corners = listOf(
                    Triple(-1f, -1.1f, -1f), Triple(1f, -1.1f, -1f), Triple(1f, -1.1f, 1f), Triple(-1f, -1.1f, 1f),
                    Triple(-1f, 1.1f, -1f), Triple(1f, 1.1f, -1f), Triple(1f, 1.1f, 1f), Triple(-1f, 1.1f, 1f),
                ).map { (x, y, z) -> project(x, y, z) }
                val cubeEdges = listOf(
                    0 to 1, 1 to 2, 2 to 3, 3 to 0, 4 to 5, 5 to 6, 6 to 7, 7 to 4,
                    0 to 4, 1 to 5, 2 to 6, 3 to 7,
                )
                cubeEdges.forEach { (i, j) ->
                    val a = corners[i]; val b = corners[j]
                    val depth = (a.third + b.third) / 2f
                    val alpha = (0.5f - depth * 0.24f).coerceIn(0.1f, 0.6f)
                    drawLine(Color(0xFF9FB4C9).copy(alpha = alpha),
                        Offset(a.first, a.second), Offset(b.first, b.second), strokeWidth = 1.5f)
                }

                fun proj(p: FloatArray) = project(p[0], p[1], p[2])
                fun wall(n: CubeNode) = proj(nodePoint(n.layer, n.x, n.z))

                // Layer planes — each laid on a cube face.
                for (li in LAYERS.indices) {
                    val tint = LAYERS[li].tint
                    val p0 = proj(nodePoint(li, -0.95f, -0.95f)); val p1 = proj(nodePoint(li, 0.95f, -0.95f))
                    val p2 = proj(nodePoint(li, 0.95f, 0.95f)); val p3 = proj(nodePoint(li, -0.95f, 0.95f))
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(p0.first, p0.second); lineTo(p1.first, p1.second)
                        lineTo(p2.first, p2.second); lineTo(p3.first, p3.second); close()
                    }
                    drawPath(path, tint.copy(alpha = 0.06f))
                    drawPath(path, tint.copy(alpha = 0.35f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f))
                }

                // Intra-layer nearest-neighbour edges (on the walls).
                edges.forEach { (i, j) ->
                    val a = nodes[i]; val b = nodes[j]
                    val pa = wall(a); val pb = wall(b)
                    drawLine(LAYERS[a.layer].tint.copy(alpha = 0.22f),
                        Offset(pa.first, pa.second), Offset(pb.first, pb.second), strokeWidth = 1f)
                }

                // Co-location constellation: a centre dot per cross-band cluster, spoked out to each of
                // its members on the walls; centre dots that land near each other link into a middle
                // constellation. (Pulse the spokes so the live links read.)
                val centerProj = centers.map { project(it.pos[0], it.pos[1], it.pos[2]) }
                val spokePulse = 0.38f + 0.22f * (0.5f + 0.5f * sin(rotY * 3f))
                centers.forEachIndexed { ci, c ->
                    val cp = centerProj[ci]
                    c.members.forEach { mi ->
                        val wp = wall(nodes[mi])
                        drawLine(c.tint.copy(alpha = spokePulse), Offset(cp.first, cp.second),
                            Offset(wp.first, wp.second), strokeWidth = 1.4f)
                    }
                    // Bright web between the centre dots — the actual middle constellation.
                    for (cj in ci + 1 until centers.size) {
                        val o = centers[cj]
                        val dx = c.pos[0] - o.pos[0]; val dy = c.pos[1] - o.pos[1]; val dz = c.pos[2] - o.pos[2]
                        if (dx * dx + dy * dy + dz * dz < 0.42f * 0.42f) {
                            val op = centerProj[cj]
                            drawLine(Color(0xFFCFFBE8).copy(alpha = 0.2f), Offset(cp.first, cp.second),
                                Offset(op.first, op.second), strokeWidth = 4f)
                            drawLine(Color(0xFFEFFFF8).copy(alpha = 0.7f), Offset(cp.first, cp.second),
                                Offset(op.first, op.second), strokeWidth = 1.5f)
                        }
                    }
                }

                // Nodes, painter-sorted back to front.
                val projected = nodes.map { n -> n to wall(n) }
                    .sortedBy { it.second.third }
                val sel = selected
                val linkCol = sel?.let { LAYERS[it.layer].tint }

                // Tapped-node neighbour links fan out brightly in its layer colour.
                if (sel != null && linkCol != null && neighborIds.isNotEmpty()) {
                    val sp = projected.firstOrNull { it.first.id == sel.id }?.second
                    if (sp != null) {
                        projected.forEach { (n, p) ->
                            if (n.id in neighborIds) {
                                drawLine(linkCol.copy(alpha = 0.85f), Offset(sp.first, sp.second),
                                    Offset(p.first, p.second), strokeWidth = 2f)
                            }
                        }
                    }
                }

                projected.forEach { (n, p) ->
                    val tint = LAYERS[n.layer].tint
                    val isSel = sel?.id == n.id
                    val isNbr = n.id in neighborIds
                    val r = (2.5f + n.sig * 6f) * (if (isSel) 1.7f else if (isNbr) 1.3f else 1f)
                    drawCircle(tint, radius = r, center = Offset(p.first, p.second))
                    if (isSel) drawCircle(tint.copy(alpha = 0.4f), radius = r + 7f,
                        center = Offset(p.first, p.second),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))
                    else if (isNbr && linkCol != null) drawCircle(linkCol.copy(alpha = 0.6f), radius = r + 4f,
                        center = Offset(p.first, p.second),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f))
                    hits.add(Triple(p.first, p.second, n))
                }

                // Centre co-location dots on top — bright white cores haloed in their band tint,
                // sized by how many bands share the spot, so the middle constellation pops.
                centers.forEachIndexed { ci, c ->
                    val cp = centerProj[ci]
                    val rad = 4f + c.members.size * 0.9f
                    drawCircle(c.tint.copy(alpha = 0.3f), rad + 9f, Offset(cp.first, cp.second))
                    drawCircle(c.tint.copy(alpha = 0.5f), rad + 3f, Offset(cp.first, cp.second))
                    drawCircle(Color.White, rad, Offset(cp.first, cp.second))
                    drawCircle(Color.White.copy(alpha = 0.5f), rad + 2.5f, Offset(cp.first, cp.second),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2f))
                }
            }

            // Layer legend / counts.
            Column(Modifier.align(Alignment.TopStart).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                LAYERS.indices.forEach { li ->
                    val name = LAYERS[li].name; val tint = LAYERS[li].tint
                    val n = nodes.count { it.layer == li }
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Canvas(Modifier.size(9.dp)) { drawCircle(tint) }
                        Text("$name  $n", color = tint, fontFamily = MONO, fontSize = 10.sp)
                    }
                }
            }
            if (selected == null) {
                val co = if (centers.isEmpty()) "" else " · ${centers.size} co-located"
                Text("${nodes.size} contacts$co · drag to spin · pinch to zoom · tap a node",
                    color = Color(0xFF8A9896), fontFamily = MONO, fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.BottomStart).padding(12.dp))
            }

            // Neighbour-link mode — what a tapped node wires to (like the reference's Select Neighbors).
            Row(
                Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
                    .help("Link mode", "After you tap a node, this draws lines to its neighbours — by Vendor (same maker), Layer (same band), or Nearby (similar signal ≈ similar distance from you). Off hides them."),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("LINK", color = Color(0xFF8A9896), fontFamily = MONO, fontSize = 9.sp)
                NeighborMode.entries.forEach { m ->
                    val on = neighborMode == m
                    Surface(
                        color = if (on) Color(0x33FFD166) else Color(0x1AFFFFFF),
                        shape = RoundedCornerShape(5.dp),
                        modifier = Modifier.clickable { neighborMode = m },
                    ) {
                        Text(m.label, Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            color = if (on) Color(0xFFFFD166) else Color(0xFFBFC9C7),
                            fontFamily = MONO, fontSize = 10.sp,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }

            selected?.let { n ->
                val linkStat = if (neighborMode != NeighborMode.OFF && neighborIds.isNotEmpty())
                    listOf("linked" to "${neighborIds.size} by ${neighborMode.label.lowercase()}") else emptyList()
                DeviceDetailCard(
                    data = DeviceCardData(
                        title = n.label,
                        subtitle = if (n.sub.isBlank()) LAYERS[n.layer].name else "${LAYERS[n.layer].name} · ${n.sub}",
                        kind = n.kind,
                        sig = n.sig,
                        accent = LAYERS[n.layer].tint,
                        stats = linkStat + n.detail,
                    ),
                    onClose = { selected = null },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}

/** One contact's session history: when first/last seen and how many scan cycles it appeared in. */
private class Sighting(val firstMs: Long, var lastMs: Long, var count: Int)

/** Fold the current scan into the running session history (one tick per new scan emission). */
private fun updateHistory(
    store: MutableMap<String, Sighting>, rows: List<PhoneScanRow>,
    gnss: com.cak3d.biscuitmesh.sensors.GnssSnapshot,
) {
    val now = System.currentTimeMillis()
    val ids = ArrayList<String>()
    rows.forEach { if (it.kind == SampleKind.AP || it.kind == SampleKind.BT) ids.add(it.id) }
    gnss.sats.forEach { if (it.cn0 > 0f) ids.add("${it.constellation}-${it.svid}") }
    ids.forEach { id ->
        val s = store[id]
        if (s == null) store[id] = Sighting(now, now, 1) else { s.lastMs = now; s.count++ }
    }
}

private val DATE_FMT = java.text.SimpleDateFormat("MMM d · h:mm a", java.util.Locale.US)
private fun fmtDate(ms: Long): String = DATE_FMT.format(java.util.Date(ms))

/** Session history rows for a contact's detail card. */
private fun histDetail(h: Sighting?): List<Pair<String, String>> =
    if (h == null) emptyList() else listOf(
        "first seen" to fmtDate(h.firstMs),
        "times seen" to "${h.count} (session)",
    )

private fun buildNodes(
    rows: List<PhoneScanRow>, gnss: com.cak3d.biscuitmesh.sensors.GnssSnapshot,
    cells: List<com.cak3d.biscuitmesh.sensors.CellTower>,
    rf: Map<String, com.cak3d.biscuitmesh.wardrive.WardriveSample>,
    history: Map<String, Sighting>,
): List<CubeNode> {
    val out = ArrayList<CubeNode>()
    fun wifiNode(r: PhoneScanRow, layer: Int) {
        val (x, z) = hashPos(r.id)
        val vendor = OuiDb.vendor(r.id) ?: if (OuiDb.isRandom(r.id)) "randomized" else "unknown"
        out.add(CubeNode(
            id = r.id, label = r.label.ifBlank { r.id }, layer = layer, sig = rssiSig(r.rssi), x = x, z = z,
            sub = "${r.rssi} dBm · ch ${r.channel}",
            group = OuiDb.vendor(r.id) ?: "",
            detail = listOf(
                "BSSID" to r.id, "vendor" to vendor,
                "security" to r.security.ifBlank { "—" },
                "band" to if (r.is5GHz) "5/6 GHz" else "2.4 GHz",
                "last seen" to ago(r.lastSeenMs),
            ) + histDetail(history[r.id]),
            kind = classifyDeviceKind(r.label, vendor, DeviceKind.WIFI),
        ))
    }
    rows.asSequence().filter { it.kind == SampleKind.AP && it.channel in 1..14 }
        .sortedByDescending { it.rssi }.take(45).forEach { wifiNode(it, 0) }
    rows.asSequence().filter { it.kind == SampleKind.AP && it.channel >= 32 }
        .sortedByDescending { it.rssi }.take(45).forEach { wifiNode(it, 1) }
    rows.asSequence().filter { it.kind == SampleKind.BT }
        .sortedByDescending { it.rssi }.take(45).forEach { r ->
            val (x, z) = hashPos(r.id)
            val vendor = OuiDb.vendor(r.id) ?: if (OuiDb.isRandom(r.id)) "randomized" else "unknown"
            out.add(CubeNode(
                id = r.id, label = r.label.ifBlank { r.id }, layer = 2, sig = rssiSig(r.rssi), x = x, z = z,
                sub = "${r.rssi} dBm", group = OuiDb.vendor(r.id) ?: "",
                detail = listOf("MAC" to r.id, "vendor" to vendor, "last seen" to ago(r.lastSeenMs)) +
                    histDetail(history[r.id]),
                kind = classifyDeviceKind(r.label, vendor, DeviceKind.BLUETOOTH),
            ))
        }
    gnss.sats.asSequence().filter { it.cn0 > 0f }.sortedByDescending { it.cn0 }.take(45).forEach { s ->
        val id = "${s.constellation}-${s.svid}"
        val (x, z) = hashPos(id)
        out.add(CubeNode(
            id = id, label = "${s.constellation} ${s.svid}", layer = 3,
            sig = (s.cn0 / 48f).coerceIn(0.05f, 1f), x = x, z = z,
            sub = "${s.cn0.toInt()} dB-Hz${if (s.usedInFix) " · in fix" else ""}",
            group = "sat:${s.constellation}",
            detail = listOf(
                "constellation" to s.constellation, "svid" to s.svid.toString(),
                "C/N0" to "${s.cn0.toInt()} dB-Hz", "elevation" to "${s.elevationDeg.toInt()}°",
                "azimuth" to "${s.azimuthDeg.toInt()}°", "in fix" to if (s.usedInFix) "yes" else "no",
            ) + histDetail(history[id]),
            kind = DeviceKind.SATELLITE,
        ))
    }
    // Cellular — FRONT face (layer 4).
    cells.sortedByDescending { it.dbm }.take(30).forEachIndexed { i, t ->
        val id = "cell-$i-${t.tech}-${t.tier}"
        val (x, z) = hashPos(id)
        out.add(CubeNode(
            id = id, label = t.tech + if (t.registered) " · serving" else "", layer = 4,
            sig = ((t.dbm + 120f) / 70f).coerceIn(0.05f, 1f), x = x, z = z,
            sub = "${t.dbm} dBm", group = "",
            detail = listOf(
                "tech" to t.tech,
                "band" to listOf("low", "mid", "high").getOrElse(t.tier) { "—" },
                "signal" to "${t.dbm} dBm",
                "role" to if (t.registered) "serving cell" else "neighbour",
            ),
            kind = DeviceKind.CELLULAR,
        ))
    }
    // Sub-GHz — BACK face (layer 5). Board-sourced RF samples (needs a connected board).
    rf.entries.asSequence().filter { it.value.kind == SampleKind.RF }
        .sortedByDescending { it.value.rssi }.take(30).forEach { (key, s) ->
            val (x, z) = hashPos(key)
            out.add(CubeNode(
                id = key, label = s.label.ifBlank { "RF" }, layer = 5,
                sig = rssiSig(s.rssi), x = x, z = z,
                sub = "${s.rssi} dBm", group = "",
                detail = listOf("freq" to s.label, "signal" to "${s.rssi} dBm"),
                kind = DeviceKind.RF,
            ))
        }
    return out
}

/** For each node, link it to the nearest other node on the same plane. Returns index pairs. */
private fun buildEdges(nodes: List<CubeNode>): List<Pair<Int, Int>> {
    val edges = HashSet<Long>()
    val out = ArrayList<Pair<Int, Int>>()
    for (i in nodes.indices) {
        val a = nodes[i]
        var best = -1; var bestD = Float.MAX_VALUE
        for (j in nodes.indices) {
            if (j == i) continue
            val b = nodes[j]
            if (b.layer != a.layer) continue
            val dx = a.x - b.x; val dz = a.z - b.z; val d = dx * dx + dz * dz
            if (d < bestD) { bestD = d; best = j }
        }
        if (best >= 0) {
            val key = (minOf(i, best).toLong() shl 32) or maxOf(i, best).toLong()
            if (edges.add(key)) out.add(i to best)
        }
    }
    return out
}
