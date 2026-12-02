package com.cak3d.biscuitmesh.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** What kind of thing the card is describing — picks the wireframe drawn in the card's viewport. */
enum class DeviceKind { WIFI, BLUETOOTH, LAPTOP, SPEAKER, HEADPHONES, WATCH, TV, PRINTER, SATELLITE, CELLULAR, RF, CAMERA, GENERIC }

/**
 * Best-guess the actual device from its broadcast name + OUI vendor so the card draws the right 3D
 * model (a Bluetooth contact might be a phone, laptop, speaker, watch, TV…). [fallback] is the
 * band's generic shape (WIFI = router/AP, BLUETOOTH = phone) used when nothing specific matches.
 */
fun classifyDeviceKind(name: String?, vendor: String?, fallback: DeviceKind): DeviceKind {
    val s = ((name ?: "") + " " + (vendor ?: "")).lowercase()
    fun has(vararg k: String) = k.any { it in s }
    return when {
        has("airpod", "buds", "headphone", "headset", "wh-1000", "wf-", "beats", "earbud", "earphone", "jabra", "soundcore") -> DeviceKind.HEADPHONES
        has("soundbar", "speaker", "boombox", "jbl", "sonos", "homepod", "echo", "soundlink", "bose", "marshall", "megaboom", "wonderboom", "flip ", "charge ") -> DeviceKind.SPEAKER
        has("watch", "mi band", "galaxy watch", "versa", "garmin", "amazfit", "fitbit", "ticwatch", "gizmo", "wearable") -> DeviceKind.WATCH
        has(" tv", "roku", "firestick", "fire tv", "chromecast", "bravia", "vizio", "hisense", "shield tv", "apple tv", "appletv", "webos", "smartcast", "aquos") -> DeviceKind.TV
        has("macbook", "laptop", "thinkpad", "notebook", "imac", "desktop", "surface", "chromebook", "xps", "elitebook", "latitude") -> DeviceKind.LAPTOP
        has("printer", "officejet", "deskjet", "laserjet", "pixma", "ecotank", "workforce", "envy") -> DeviceKind.PRINTER
        has("iphone", "ipad", "pixel", "galaxy s", "galaxy a", "galaxy z", "oneplus", "moto ", "redmi", "phone", "sm-", "nord") -> DeviceKind.BLUETOOTH
        has("router", "gateway", "orbi", "eero", "netgear", "archer", "tp-link", "tplink", "linksys", "asus", "deco", "nest wifi", "velop", "unifi", "ubiquiti", "mikrotik", "fritz", "spectrum", "xfinity") -> DeviceKind.WIFI
        else -> fallback
    }
}

/**
 * Everything the [DeviceDetailCard] needs to render one contact as a HUD/agent-terminal readout.
 * [sig] is 0..1 (drives the signal gauge); [accent] drives the whole card's neon colour; [stats]
 * are monospace key→value rows shown under the header.
 */
data class DeviceCardData(
    val title: String,
    val subtitle: String,
    val kind: DeviceKind,
    val sig: Float,
    val accent: Color,
    val stats: List<Pair<String, String>>,
)

private val CARD_MONO = FontFamily.Monospace

/** A lightweight precomputed wireframe: line segments plus free-standing dots, all in [-1,1]^3. */
private class WireGeometry(
    val segments: List<Pair<FloatArray, FloatArray>>,
    val dots: List<FloatArray>,
)

private fun v(x: Float, y: Float, z: Float) = floatArrayOf(x, y, z)

/** The 12 edges of an axis-aligned box. */
private fun boxEdges(
    x0: Float, x1: Float, y0: Float, y1: Float, z0: Float, z1: Float,
): List<Pair<FloatArray, FloatArray>> {
    val c = listOf(
        v(x0, y0, z0), v(x1, y0, z0), v(x1, y0, z1), v(x0, y0, z1),
        v(x0, y1, z0), v(x1, y1, z0), v(x1, y1, z1), v(x0, y1, z1),
    )
    val e = listOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 0, 4 to 5, 5 to 6, 6 to 7, 7 to 4,
        0 to 4, 1 to 5, 2 to 6, 3 to 7,
    )
    return e.map { (i, j) -> c[i] to c[j] }
}

/** A closed rectangle in a fixed z plane. */
private fun rectZ(x0: Float, x1: Float, y0: Float, y1: Float, z: Float): List<Pair<FloatArray, FloatArray>> =
    listOf(
        v(x0, y0, z) to v(x1, y0, z), v(x1, y0, z) to v(x1, y1, z),
        v(x1, y1, z) to v(x0, y1, z), v(x0, y1, z) to v(x0, y0, z),
    )

/** Connect a run of points into consecutive segments (a 3D polyline). */
private fun polyline(pts: List<FloatArray>): List<Pair<FloatArray, FloatArray>> =
    pts.zipWithNext().map { (a, b) -> a to b }

/** A circle of radius [r] centred at (cx,cy) in the plane z=[z], as segments. */
private fun circleXY(cx: Float, cy: Float, z: Float, r: Float, n: Int = 22): List<Pair<FloatArray, FloatArray>> =
    polyline((0..n).map { i -> val a = i / n.toFloat() * 2f * PI.toFloat(); v(cx + r * cos(a), cy + r * sin(a), z) })

/** Build the wireframe geometry for a kind once; reused every frame. */
private fun buildGeometry(kind: DeviceKind): WireGeometry {
    val seg = ArrayList<Pair<FloatArray, FloatArray>>()
    val dots = ArrayList<FloatArray>()
    when (kind) {
        DeviceKind.WIFI -> {
            // Router body + two antennas with glowing tips.
            seg += boxEdges(-0.6f, 0.6f, -0.12f, 0.12f, -0.32f, 0.32f)
            seg += v(-0.32f, 0.12f, 0.12f) to v(-0.5f, 0.78f, 0.12f)
            seg += v(0.32f, 0.12f, -0.12f) to v(0.5f, 0.78f, -0.12f)
            dots += v(-0.5f, 0.82f, 0.12f)
            dots += v(0.5f, 0.82f, -0.12f)
        }
        DeviceKind.BLUETOOTH -> {
            // Phone slab with an inset screen and a home dot.
            seg += boxEdges(-0.33f, 0.33f, -0.72f, 0.72f, -0.06f, 0.06f)
            seg += rectZ(-0.24f, 0.24f, -0.5f, 0.58f, 0.07f)
            seg += v(-0.12f, 0.64f, 0.07f) to v(0.12f, 0.64f, 0.07f)   // earpiece
            dots += v(0f, -0.62f, 0.07f)                               // home button
        }
        DeviceKind.SATELLITE -> {
            // Body cube, two solar wings with grid lines, and a tilted orbit ring.
            seg += boxEdges(-0.18f, 0.18f, -0.18f, 0.18f, -0.18f, 0.18f)
            for (sgn in listOf(-1f, 1f)) {
                val inner = 0.2f * sgn; val outer = 0.92f * sgn
                seg += rectZ2(inner, outer, -0.28f, 0.28f)
                seg += v((inner + outer) / 2f, -0.28f, 0f) to v((inner + outer) / 2f, 0.28f, 0f)
                seg += v(inner, 0f, 0f) to v(outer, 0f, 0f)
                seg += v(0.18f * sgn, 0f, 0f) to v(inner, 0f, 0f)       // strut
            }
            val r = 1.05f
            for (i in 0 until 18) {
                val t = i / 18f * (2f * PI.toFloat())
                dots += v(r * cos(t), 0.3f * r * sin(t), 0.85f * r * sin(t))
            }
        }
        DeviceKind.CELLULAR -> {
            // Square-section lattice tower with horizontal rings, a mast and a beacon.
            val bases = listOf(v(-0.33f, -0.9f, -0.33f), v(0.33f, -0.9f, -0.33f), v(0.33f, -0.9f, 0.33f), v(-0.33f, -0.9f, 0.33f))
            val tops = listOf(v(-0.1f, 0.45f, -0.1f), v(0.1f, 0.45f, -0.1f), v(0.1f, 0.45f, 0.1f), v(-0.1f, 0.45f, 0.1f))
            for (i in 0 until 4) seg += bases[i] to tops[i]                       // legs
            for (lv in listOf(0f, 0.4f, 0.75f)) {                                 // horizontal rings
                val ring = (0 until 4).map { lerp3(bases[it], tops[it], lv) }
                for (i in 0 until 4) seg += ring[i] to ring[(i + 1) % 4]
            }
            seg += v(0f, 0.45f, 0f) to v(0f, 0.95f, 0f)                            // mast
            dots += v(0f, 0.98f, 0f)                                              // beacon
        }
        DeviceKind.RF -> {
            // A chip slab with pins, and a 3D RF waveform riding above it.
            seg += boxEdges(-0.45f, 0.45f, -0.5f, -0.3f, -0.45f, 0.45f)
            for (i in -1..1) {
                val z = i * 0.26f
                seg += v(-0.45f, -0.4f, z) to v(-0.62f, -0.4f, z)
                seg += v(0.45f, -0.4f, z) to v(0.62f, -0.4f, z)
            }
            val wave = (0..48).map { i ->
                val x = -0.85f + i / 48f * 1.7f
                v(x, 0.28f * sin(x * 3.4f) + 0.1f * sin(x * 8f), 0f)
            }
            seg += polyline(wave)
        }
        DeviceKind.LAPTOP -> {
            // An open laptop: a thin keyboard base and a screen panel hinged up at the back.
            seg += boxEdges(-0.62f, 0.62f, -0.32f, -0.24f, -0.42f, 0.42f)      // keyboard base
            val hingeL = v(-0.6f, -0.24f, -0.42f); val hingeR = v(0.6f, -0.24f, -0.42f)
            val topL = v(-0.6f, 0.62f, -0.66f); val topR = v(0.6f, 0.62f, -0.66f)
            seg += hingeL to topL; seg += hingeR to topR
            seg += topL to topR; seg += hingeL to hingeR
            seg += v(-0.46f, -0.08f, -0.49f) to v(0.46f, -0.08f, -0.49f)       // screen line
        }
        DeviceKind.SPEAKER -> {
            // A speaker enclosure with a tweeter + woofer on the front face.
            seg += boxEdges(-0.42f, 0.42f, -0.72f, 0.72f, -0.3f, 0.3f)
            seg += circleXY(0f, 0.3f, 0.31f, 0.24f)                            // tweeter
            seg += circleXY(0f, -0.26f, 0.31f, 0.34f)                          // woofer
            dots += v(0f, -0.26f, 0.33f)
        }
        DeviceKind.HEADPHONES -> {
            // A headband arc with two ear cups.
            val band = (0..18).map { i ->
                val a = PI.toFloat() * (i / 18f); v(cos(a) * 0.6f, sin(a) * 0.55f + 0.08f, 0f)
            }
            seg += polyline(band)
            seg += circleXY(-0.6f, -0.12f, 0f, 0.2f)                           // left cup
            seg += circleXY(0.6f, -0.12f, 0f, 0.2f)                            // right cup
            seg += v(-0.6f, 0.08f, 0f) to v(-0.6f, -0.12f, 0f)
            seg += v(0.6f, 0.08f, 0f) to v(0.6f, -0.12f, 0f)
        }
        DeviceKind.WATCH -> {
            // A smartwatch: a rounded case with a screen and two band straps + a crown.
            seg += boxEdges(-0.3f, 0.3f, -0.34f, 0.34f, -0.08f, 0.08f)         // case
            seg += rectZ(-0.22f, 0.22f, -0.24f, 0.24f, 0.09f)                  // screen
            seg += v(-0.18f, 0.34f, 0f) to v(-0.18f, 0.76f, 0f)               // band up
            seg += v(0.18f, 0.34f, 0f) to v(0.18f, 0.76f, 0f)
            seg += v(-0.18f, -0.34f, 0f) to v(-0.18f, -0.76f, 0f)             // band down
            seg += v(0.18f, -0.34f, 0f) to v(0.18f, -0.76f, 0f)
            dots += v(0.33f, 0f, 0f)                                           // crown
        }
        DeviceKind.TV -> {
            // A flat-panel TV on a pedestal stand.
            seg += boxEdges(-0.85f, 0.85f, -0.06f, 0.52f, -0.05f, 0.05f)       // panel
            seg += rectZ(-0.78f, 0.78f, 0.01f, 0.46f, 0.06f)                   // bezel inner
            seg += v(0f, -0.06f, 0f) to v(0f, -0.42f, 0f)                      // neck
            seg += v(-0.32f, -0.45f, 0f) to v(0.32f, -0.45f, 0f)             // stand foot
        }
        DeviceKind.PRINTER -> {
            // A boxy printer with a front output slot, a paper tray and a status light.
            seg += boxEdges(-0.52f, 0.52f, -0.32f, 0.3f, -0.4f, 0.4f)
            seg += v(-0.44f, 0.12f, 0.41f) to v(0.44f, 0.12f, 0.41f)          // output slot
            seg += v(-0.44f, 0.2f, 0.41f) to v(0.44f, 0.2f, 0.41f)
            seg += v(-0.4f, 0.3f, -0.1f) to v(0.4f, 0.3f, -0.1f)            // paper tray
            dots += v(0.3f, 0.32f, 0.22f)                                      // status LED
        }
        DeviceKind.CAMERA -> {
            // A Flock-style surveillance camera: a boxy head with a lens hood, on a mounting pole.
            seg += boxEdges(-0.3f, 0.34f, 0.08f, 0.46f, -0.22f, 0.22f)    // body
            seg += boxEdges(0.34f, 0.56f, 0.14f, 0.4f, -0.14f, 0.14f)     // lens hood (front)
            seg += v(0f, 0.08f, 0f) to v(0f, -0.5f, 0f)                   // mounting pole
            seg += v(-0.26f, -0.5f, 0f) to v(0.26f, -0.5f, 0f)           // base
            dots += v(0.56f, 0.27f, 0f)                                   // lens glint
        }
        DeviceKind.GENERIC -> {
            seg += boxEdges(-0.55f, 0.55f, -0.55f, 0.55f, -0.55f, 0.55f)
            seg += v(-0.55f, 0f, 0f) to v(0.55f, 0f, 0f)
            seg += v(0f, -0.55f, 0f) to v(0f, 0.55f, 0f)
        }
    }
    return WireGeometry(seg, dots)
}

/** Rectangle spanning x in [xa,xb] (either order), y in [y0,y1], at z=0 — for solar wings. */
private fun rectZ2(xa: Float, xb: Float, y0: Float, y1: Float): List<Pair<FloatArray, FloatArray>> {
    val x0 = minOf(xa, xb); val x1 = maxOf(xa, xb)
    return rectZ(x0, x1, y0, y1, 0f)
}

private fun lerp3(a: FloatArray, b: FloatArray, t: Float) =
    v(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t)

/**
 * The wicked detail card: a dark glass HUD panel with a neon accent border, `+` corner ticks, an
 * auto-spinning 3D wireframe of the device, a signal gauge, and the device's stats as a monospace
 * agent-terminal readout. Close via the X (or by tapping outside, handled by the caller).
 */
@Composable
fun DeviceDetailCard(data: DeviceCardData, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val accent = data.accent
    val shape = RoundedCornerShape(16.dp)
    val geometry = remember(data.kind) { buildGeometry(data.kind) }

    // Auto-spin the wireframe from the frame clock (light per-frame work: just a timestamp).
    var frameNanos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) withFrameNanos { frameNanos = it } }
    val angY = (frameNanos / 1_000_000_000f) * 0.7f

    Box(modifier.fillMaxWidth().padding(12.dp)) {
        Box(
            Modifier.fillMaxWidth()
                .clip(shape)
                .background(Color(0xD9060A0E))
                .border(1.5.dp, accent.copy(alpha = 0.85f), shape),
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Header: title + subtitle, close affordance.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            data.title, fontFamily = CARD_MONO, fontWeight = FontWeight.Bold,
                            fontSize = 16.sp, color = accent,
                        )
                        if (data.subtitle.isNotBlank()) {
                            Text(
                                data.subtitle, fontFamily = CARD_MONO, fontSize = 11.sp,
                                color = accent.copy(alpha = 0.6f),
                            )
                        }
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = accent.copy(alpha = 0.8f))
                    }
                }

                // 3D rotating wireframe viewport.
                Box(Modifier.fillMaxWidth().height(150.dp)) {
                    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
                        drawWireframe(geometry, angY, accent)
                    }
                    Text(
                        data.kind.name, fontFamily = CARD_MONO, fontSize = 9.sp,
                        color = accent.copy(alpha = 0.45f),
                        modifier = Modifier.align(Alignment.TopStart),
                    )
                }

                // Signal gauge.
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Canvas(Modifier.size(width = 96.dp, height = 52.dp)) {
                        drawSignalGauge(data.sig.coerceIn(0f, 1f), accent)
                    }
                    Column {
                        Text("SIGNAL", fontFamily = CARD_MONO, fontSize = 9.sp, color = accent.copy(alpha = 0.55f))
                        Text(
                            "${(data.sig.coerceIn(0f, 1f) * 100).toInt()}%", fontFamily = CARD_MONO,
                            fontWeight = FontWeight.Bold, fontSize = 18.sp, color = accent,
                        )
                    }
                }

                // Stats as monospace key→value rows.
                if (data.stats.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        data.stats.forEach { (k, value) ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(k, fontFamily = CARD_MONO, fontSize = 11.sp, color = Color(0xFF8A9896))
                                Spacer(Modifier.width(12.dp))
                                Text(value, fontFamily = CARD_MONO, fontSize = 11.sp, color = Color(0xFFD8E6E2))
                            }
                        }
                    }
                }

                Text(
                    "tap outside to close", fontFamily = CARD_MONO, fontSize = 9.sp,
                    color = Color(0xFF55615F),
                )
            }

            // HUD border accents: neon `+` corner ticks over the panel.
            Canvas(Modifier.matchParentSize()) { drawCornerTicks(accent) }
        }
    }
}

/** Project a 3D point, spin around Y by [angY] with a fixed downward tilt, return screen x/y + depth. */
private fun DrawScope.project(p: FloatArray, angY: Float, scale: Float, cx: Float, cy: Float): Triple<Float, Float, Float> {
    val sy = sin(angY); val cyy = cos(angY)
    val tilt = 0.5f
    val st = sin(tilt); val ct = cos(tilt)
    val x1 = p[0] * cyy + p[2] * sy
    val z1 = -p[0] * sy + p[2] * cyy
    val y1 = p[1] * ct - z1 * st
    val z2 = p[1] * st + z1 * ct
    val persp = 1f / (1f + z2 * 0.22f)
    return Triple(cx + x1 * scale * persp, cy - y1 * scale * persp, z2)
}

private fun DrawScope.drawWireframe(geo: WireGeometry, angY: Float, accent: Color) {
    val scale = size.minDimension * 0.42f
    val cx = size.width / 2f; val cy = size.height / 2f

    // A faint holographic ground grid under the model, so it reads as sitting in 3D space.
    val g = 5
    for (i in -g..g) {
        val f = i / g.toFloat()
        val a0 = project(v(f, -0.62f, -1f), angY, scale, cx, cy)
        val a1 = project(v(f, -0.62f, 1f), angY, scale, cx, cy)
        val b0 = project(v(-1f, -0.62f, f), angY, scale, cx, cy)
        val b1 = project(v(1f, -0.62f, f), angY, scale, cx, cy)
        drawLine(accent.copy(alpha = 0.06f), Offset(a0.first, a0.second), Offset(a1.first, a1.second), 1f)
        drawLine(accent.copy(alpha = 0.06f), Offset(b0.first, b0.second), Offset(b1.first, b1.second), 1f)
    }

    // Edges: a soft wide glow underlay, then a crisp line on top; nearer edges brighter.
    geo.segments.forEach { (a, b) ->
        val pa = project(a, angY, scale, cx, cy)
        val pb = project(b, angY, scale, cx, cy)
        val depth = (pa.third + pb.third) / 2f
        val alpha = (0.75f - depth * 0.3f).coerceIn(0.2f, 0.95f)
        drawLine(accent.copy(alpha = alpha * 0.22f), Offset(pa.first, pa.second), Offset(pb.first, pb.second), 4.5f)
        drawLine(accent.copy(alpha = alpha), Offset(pa.first, pa.second), Offset(pb.first, pb.second), 1.6f)
    }

    // Free-standing glow dots (antenna tips, beacons, lens glints) — bright white cores.
    geo.dots.forEach { p ->
        val pp = project(p, angY, scale, cx, cy)
        val c = Offset(pp.first, pp.second)
        drawCircle(accent.copy(alpha = 0.22f), 8f, c)
        drawCircle(accent.copy(alpha = 0.5f), 4.5f, c)
        drawCircle(Color.White.copy(alpha = 0.9f), 2.2f, c)
    }
}

/** A speedometer-style signal arc across the top: faint track + accent fill proportional to [sig]. */
private fun DrawScope.drawSignalGauge(sig: Float, accent: Color) {
    val cx = size.width / 2f
    val cy = size.height * 0.92f
    val r = size.minDimension * 0.78f
    val steps = 40
    // θ runs π (left) → 0 (right); -sin puts the arc over the top.
    fun pt(theta: Float) = Offset(cx + r * cos(theta), cy - r * sin(theta))
    // Faint full track.
    for (i in 0 until steps) {
        val t0 = PI.toFloat() * (1f - i / steps.toFloat())
        val t1 = PI.toFloat() * (1f - (i + 1) / steps.toFloat())
        drawLine(accent.copy(alpha = 0.18f), pt(t0), pt(t1), strokeWidth = 3f)
    }
    // Bright fill from the left up to sig.
    val filled = (steps * sig).toInt().coerceIn(0, steps)
    for (i in 0 until filled) {
        val t0 = PI.toFloat() * (1f - i / steps.toFloat())
        val t1 = PI.toFloat() * (1f - (i + 1) / steps.toFloat())
        drawLine(accent, pt(t0), pt(t1), strokeWidth = 3.5f)
    }
    // Needle tip marker.
    val tipTheta = PI.toFloat() * (1f - sig)
    drawCircle(accent, 3.2f, pt(tipTheta))
}

/** Small neon `+` ticks at each corner of the panel — the HUD frame accent. */
private fun DrawScope.drawCornerTicks(accent: Color) {
    val arm = 7f
    val inset = 7f
    val col = accent.copy(alpha = 0.9f)
    val corners = listOf(
        Offset(inset, inset), Offset(size.width - inset, inset),
        Offset(inset, size.height - inset), Offset(size.width - inset, size.height - inset),
    )
    corners.forEach { c ->
        drawLine(col, Offset(c.x - arm, c.y), Offset(c.x + arm, c.y), strokeWidth = 1.5f)
        drawLine(col, Offset(c.x, c.y - arm), Offset(c.x, c.y + arm), strokeWidth = 1.5f)
    }
}
