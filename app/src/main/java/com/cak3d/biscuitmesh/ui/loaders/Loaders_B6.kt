package com.cak3d.biscuitmesh.ui.loaders

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Batch B6. Near-mechanical transcriptions of the HTML <canvas> loaders, all in 460-space * s.
 * Only on-canvas drawing is ported; the HTML's DOM title / "INITIALIZING" / "LOADING n%" lines live
 * outside the <canvas> and are intentionally not drawn here.
 *
 * Approximations:
 *  - squawk: the base64 "traced wire scene" PNG and the base64 crow-flap sprites cannot be embedded,
 *    so the perched flock is drawn as drawBird() crows on a power line and the fly-by crow as a single
 *    flapping drawBird(); the squawk sound-wave arcs over the perched crows are faithful.
 *  - starlink / subghz / store gradients are translucent solid approximations (spectrum fill, etc.).
 */

// ---------------- SQUAWK : perched crows on a wire, squawk-wave arcs, a crow flying past ----------------
fun DrawScope.drawLoader_squawk(accent: Color, t: Float, s: Float) {
    val sx0 = 8f; val sw = 444f; val sh = 444f * 289f / 640f; val sy0 = 128f
    val crows = arrayOf(
        floatArrayOf(0.4219f, 0.1799f), floatArrayOf(0.4375f, 0.1903f), floatArrayOf(0.4773f, 0.173f),
        floatArrayOf(0.5422f, 0.1557f), floatArrayOf(0.6711f, 0.1869f), floatArrayOf(0.7984f, 0.1903f),
        floatArrayOf(0.8391f, 0.1869f), floatArrayOf(0.8625f, 0.1799f), floatArrayOf(0.9039f, 0.1799f),
        floatArrayOf(0.9664f, 0.1938f), floatArrayOf(0.9797f, 0.1903f),
    )
    val perched = crows.map { Offset(sx0 + it[0] * sw, sy0 + it[1] * sh) }
    // approximated scene: a power line the crows perch on
    drawLine(accent.a(0.3f), pt(150f, 171f, s), pt(458f, 171f, s), strokeWidth = 1.4f * s)
    for (p in perched) drawBird(accent, p.x * s, (p.y - 1f) * s, 7f * s, 0.12f * sin(t * 1.6f + p.x), flip = true, alpha = 0.55f)

    // flying crow across the sky (right -> left), faces left
    val fc = min(1f, t * 0.6f)
    if (fc < 1f) {
        val fx = 470f - fc * 540f; val fy = 96f + sin(t * 2.2f) * 5f
        val flap = sin(t * (TAU * 6f / 4f))
        drawBird(accent, fx * s, fy * s, 35f * s, flap, flip = true, alpha = 0.9f)
    }

    // squawk waves cycling through perched crows
    val idx = (t / 1.25f).toInt() % crows.size
    val sp = (t / 1.25f) % 1f
    val c = crows[idx]
    val bx = sx0 + c[0] * sw; val by = sy0 + c[1] * sh - 3f
    for (w in 0 until 3) {
        val q = (sp / 0.5f) - w * 0.16f
        if (q > 0f && q < 1f) {
            val rad = 5f + q * 17f
            drawArc(
                accent.a((1 - q) * 0.8f), deg(PI.toFloat()), deg(PI.toFloat()), false,
                topLeft = pt(bx - rad, by - rad, s), size = Size(2 * rad * s, 2 * rad * s), style = Stroke(1.6f * s),
            )
        }
    }
}

// ---------------- STARLINK TRAIN : wireframe globe + two orbiting rings of satellites ----------------
private fun DrawScope.drawSat(accent: Color, px: Float, py: Float, scl: Float, a: Float, dir: Float, s: Float) {
    withTransform({
        translate(px * s, py * s)
        rotate(deg(dir), Offset.Zero)
        scale(scl, scl, Offset.Zero)
    }) {
        // mast
        drawLine(accent.a(a), Offset(0f, -7f * s), Offset(0f, 7f * s), strokeWidth = 1.3f * s)
        // body
        drawRect(accent.a(a), topLeft = Offset(-2.6f * s, -2.6f * s), size = Size(5.2f * s, 5.2f * s))
        // solar panels
        drawRect(accent.a(a * 0.7f), topLeft = Offset(-9f * s, -1.8f * s), size = Size(5.5f * s, 3.6f * s))
        drawRect(accent.a(a * 0.7f), topLeft = Offset(3.5f * s, -1.8f * s), size = Size(5.5f * s, 3.6f * s))
    }
}

private fun DrawScope.satRing(accent: Color, sp: Float, tilt: Float, cnt: Int, phase: Float, cx: Float, cy: Float, or: Float, s: Float) {
    val ct = cos(tilt); val st = sin(tilt)
    data class SatP(val x: Float, val y: Float, val z: Float, val dir: Float)
    val pts = ArrayList<SatP>()
    for (k in 0 until cnt) {
        val a = sp + phase + k * TAU / cnt
        val vx = cos(a) * or; val vy = sin(a) * or * st; val vz = sin(a) * ct
        val da = a + 0.02f; val tx = cos(da) * or; val ty = sin(da) * or * st
        pts.add(SatP(cx + vx, cy + vy, vz, atan2(ty - vy, tx - vx)))
    }
    pts.sortBy { it.z }
    for (p in pts) {
        val f = (p.z + 1f) / 2f; val scl = 0.6f + 0.7f * f; val al = 0.4f + 0.6f * f
        drawSat(accent, p.x, p.y, scl, al, p.dir, s)
    }
}

fun DrawScope.drawLoader_starlink(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 230f; val r = 94f; val or = 140f; val n = 30
    val golden = (PI * (3.0 - sqrt(5.0))).toFloat()
    val nodes = Array(n) { i ->
        val y = 1f - 2f * (i + 0.5f) / n; val rr = sqrt(max(0f, 1f - y * y)); val th = i * golden
        floatArrayOf(rr * cos(th), y, rr * sin(th))
    }
    val sp = t * 0.45f; val ca = cos(sp); val sa = sin(sp)
    val px = FloatArray(n); val py = FloatArray(n); val pz = FloatArray(n)
    for (k in 0 until n) {
        val x = nodes[k][0]; val yy = nodes[k][1]; val z = nodes[k][2]
        val xx = x * ca + z * sa; val zz = -x * sa + z * ca
        px[k] = cx + xx * r; py[k] = cy - yy * r; pz[k] = zz
    }
    drawCircle(accent.a(0.1f), r * s, pt(cx, cy, s), style = Stroke(s))
    for (i in 0 until n) for (j in i + 1 until n) {
        val dd = nodes[i][0] * nodes[j][0] + nodes[i][1] * nodes[j][1] + nodes[i][2] * nodes[j][2]
        if (dd > 0.68f) {
            val f = ((pz[i] + pz[j]) / 2f + 1f) / 2f
            if (f < 0.3f) continue
            drawLine(accent.a(0.04f + 0.14f * f), pt(px[i], py[i], s), pt(px[j], py[j], s), strokeWidth = s)
        }
    }
    for (i in 0 until n) {
        val f = (pz[i] + 1f) / 2f
        drawCircle(accent.a(0.15f + 0.5f * f), (1f + 1.6f * f) * s, pt(px[i], py[i], s))
    }
    satRing(accent, sp, 0.95f, 6, 0f, cx, cy, or, s)
    satRing(accent, -sp * 1.1f, -0.95f, 5, 0.5f, cx, cy, or, s)
}

// ---------------- STORE : items arc into a shopping cart, a feather price ticks up ----------------
private fun DrawScope.storeCart(accent: Color, cx: Float, cy: Float, s: Float) {
    // basket trapezoid
    strokePath(accent, s, 2.4f, 0.9f, listOf(
        Offset(cx - 36f, cy + 12f), Offset(cx + 42f, cy + 12f), Offset(cx + 28f, cy + 44f),
        Offset(cx - 22f, cy + 44f), Offset(cx - 36f, cy + 12f),
    ))
    // mesh diagonals
    for (i in 1..3) {
        val tt = i / 4f
        drawLine(accent.a(0.3f), pt(cx - 36f + 78f * tt, cy + 12f, s), pt(cx - 22f + 50f * tt, cy + 44f, s), strokeWidth = s)
    }
    // mesh horizontals
    drawLine(accent.a(0.3f), pt(cx - 32f, cy + 23f, s), pt(cx + 39f, cy + 23f, s), strokeWidth = s)
    drawLine(accent.a(0.3f), pt(cx - 27f, cy + 34f, s), pt(cx + 33f, cy + 34f, s), strokeWidth = s)
    // handle
    strokePath(accent, s, 2.4f, 0.9f, listOf(
        Offset(cx - 36f, cy + 12f), Offset(cx - 50f, cy - 18f), Offset(cx - 62f, cy - 18f),
    ))
    // wheels
    for (wx in floatArrayOf(cx - 20f, cx + 22f)) drawCircle(accent.a(0.9f), 6f * s, pt(wx, cy + 54f, s), style = Stroke(2.4f * s))
    for (wx in floatArrayOf(cx - 20f, cx + 22f)) drawCircle(accent.a(0.5f), 2f * s, pt(wx, cy + 54f, s))
}

fun DrawScope.drawLoader_store(accent: Color, t: Float, s: Float) {
    val cx = 232f; val cy = 214f
    val rnd = ArtRnd(5)
    data class Item(val sx: Float, val ph: Float, val sz: Float, val rate: Float)
    val items = List(5) { i ->
        val sx = cx - 70f + rnd.next() * 40f; val sz = 9f + rnd.next() * 5f; val rate = 0.45f + rnd.next() * 0.1f
        Item(sx, i / 5f, sz, rate)
    }
    val bx = cx + 4f; val by = cy + 6f

    // items arcing into the cart (behind cart front)
    for (it in items) {
        val p = ((t * it.rate) + it.ph) % 1f
        if (p < 0.86f) {
            val ix = it.sx + (bx - it.sx) * p
            val iy = (cy - 78f) + (by - (cy - 78f)) * p - 70f * sin(p * PI.toFloat())
            val al = if (p < 0.1f) p / 0.1f else if (p > 0.75f) (0.86f - p) / 0.11f else 1f
            val hs = it.sz / 2f
            withTransform({
                translate(ix * s, iy * s)
                rotate(deg(p * 3f), Offset.Zero)
            }) {
                drawRect(accent.a(0.15f * al), topLeft = Offset(-hs * s, -hs * s), size = Size(it.sz * s, it.sz * s))
                drawRect(accent.a(0.85f * al), topLeft = Offset(-hs * s, -hs * s), size = Size(it.sz * s, it.sz * s), style = Stroke(1.6f * s))
                drawLine(accent.a(0.85f * al), Offset(-hs * s, -it.sz / 6f * s), Offset(hs * s, -it.sz / 6f * s), strokeWidth = 1.6f * s)
            }
        }
    }
    storeCart(accent, cx, cy, s)

    // feather glyph + price ticking up
    val total = 1240 + (t * 53f).toInt()
    val fx = cx - 54f; val fy = cy + 86f
    withTransform({
        translate(fx * s, fy * s)
        rotate(deg(-0.5f), Offset.Zero)
    }) {
        drawLine(accent.a(0.85f), Offset(0f, 8f * s), Offset(0f, -8f * s), strokeWidth = 1.3f * s)
        var k = -5
        while (k < 6) {
            val kf = k.toFloat(); val w = (1f - abs(kf) / 8f) * 4.5f
            drawLine(accent.a(0.85f), Offset(0f, kf * s), Offset(-w * s, (kf - w * 0.5f) * s), strokeWidth = 1.3f * s)
            drawLine(accent.a(0.85f), Offset(0f, kf * s), Offset(w * s, (kf - w * 0.5f) * s), strokeWidth = 1.3f * s)
            k += 2
        }
    }
    loaderText(accent, String.format("%,d", total), cx - 40f, cy + 86f, 15f, s, alpha = 0.85f, align = android.graphics.Paint.Align.LEFT, bold = true)
}

// ---------------- SUB-GHZ : live spectrum analyzer with sweeping tuner + waterfall ----------------
private fun subghzAmp(nx: Float, t: Float): Float {
    var a = 0.08f + 0.05f * sin(nx * 60f + t * 6f) + 0.04f * sin(nx * 130f - t * 4f)
    val peaks = arrayOf(
        floatArrayOf(0.12f, 0.6f), floatArrayOf(0.42f, 1.0f), floatArrayOf(0.70f, 0.55f), floatArrayOf(0.86f, 0.8f),
    )
    for (p in peaks) {
        val d = (nx - p[0]) * 14f
        a += p[1] * exp(-d * d) * (0.85f + 0.15f * sin(t * 3f + p[0] * 20f))
    }
    return min(1f, a)
}

fun DrawScope.drawLoader_subghz(accent: Color, t: Float, s: Float) {
    val gx = 96f; val gy = 130f; val gw = 268f; val gh = 96f
    val peaks = arrayOf(
        floatArrayOf(0.12f, 0.6f), floatArrayOf(0.42f, 1.0f), floatArrayOf(0.70f, 0.55f), floatArrayOf(0.86f, 0.8f),
    )
    val labels = arrayOf("315", "433", "868", "915")
    // grid
    for (i in 0..4) {
        val gyl = gy + gh * i / 4f
        drawLine(accent.a(0.08f), pt(gx, gyl, s), pt(gx + gw, gyl, s), strokeWidth = s)
    }
    drawRect(accent.a(0.3f), topLeft = pt(gx, gy, s), size = Size(gw * s, gh * s), style = Stroke(1.3f * s))

    // spectrum trace + translucent fill under it
    val tracePts = ArrayList<Offset>()
    val fill = Path()
    run {
        var i = 0; var first = true
        while (i <= gw) {
            val nx = i / gw; val a = subghzAmp(nx, t); val px = gx + i; val py = gy + gh - a * gh
            tracePts.add(Offset(px, py))
            if (first) { fill.moveTo(px * s, (gy + gh) * s); fill.lineTo(px * s, py * s); first = false } else fill.lineTo(px * s, py * s)
            i += 2
        }
    }
    fill.lineTo((gx + gw) * s, (gy + gh) * s); fill.close()
    drawPath(fill, accent.a(0.1f))
    strokePath(accent, s, 2f, 0.9f, tracePts)

    // peak markers + labels
    for (idx in peaks.indices) {
        val p = peaks[idx]
        val px = gx + p[0] * gw; val py = gy + gh - subghzAmp(p[0], t) * gh
        drawCircle(accent.a(0.6f), 2.4f * s, pt(px, py, s))
        loaderText(accent, labels[idx], px, gy + gh + 12f, 9f, s, alpha = 0.4f)
    }

    // tuning cursor sweeping
    val sweep = (t * 0.18f) % 1f; val cxp = gx + sweep * gw; val freq = 300f + sweep * 660f
    var onPeak = 0f
    for (p in peaks) if (abs(sweep - p[0]) < 0.03f) onPeak = p[1]
    drawLine(accent.a(0.85f), pt(cxp, gy - 4f, s), pt(cxp, gy + gh + 4f, s), strokeWidth = 1.8f * s)
    drawRect(accent.a(0.1f), topLeft = pt(cxp - 5f, gy, s), size = Size(10f * s, gh * s))
    if (onPeak > 0f) {
        drawCircle(accent.a((0.5f + 0.5f * sin(t * 10f)) * 0.7f), 6f * s, pt(cxp, gy + gh - onPeak * gh, s), style = Stroke(1.8f * s))
    }

    // readout
    loaderText(accent, String.format("%.2f", freq) + " MHz", gx, gy + gh + 34f, 15f, s, alpha = 0.9f, align = android.graphics.Paint.Align.LEFT, bold = true)
    loaderText(accent, if (onPeak > 0f) "▲ SIGNAL" else "noise floor", gx + gw, gy + gh + 34f, 10f, s, alpha = 0.5f, align = android.graphics.Paint.Align.RIGHT)

    // faux waterfall strip
    val wy = gy + gh + 46f
    for (r in 0 until 7) {
        val yy = wy + r * 5f
        var i = 0
        while (i < gw) {
            val nx = i / gw; val a = subghzAmp(nx, t - r * 0.3f)
            drawRect(accent.a(a * 0.5f), topLeft = pt(gx + i, yy, s), size = Size(4f * s, 4f * s))
            i += 5
        }
    }
}

// ---------------- TARGETS BULLSEYE : range rings, rotating ticks, contracting lock-on reticle ----------------
fun DrawScope.drawLoader_targets_bullseye(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 230f; val r = 150f
    // bullseye rings
    for (i in 4 downTo 1) {
        drawCircle(accent.a(0.1f + 0.12f * (i % 2)), r * i / 4f * s, pt(cx, cy, s), style = Stroke(1.5f * s))
    }
    // crosshair
    drawLine(accent.a(0.25f), pt(cx - r, cy, s), pt(cx - 30f, cy, s), strokeWidth = s)
    drawLine(accent.a(0.25f), pt(cx + 30f, cy, s), pt(cx + r, cy, s), strokeWidth = s)
    drawLine(accent.a(0.25f), pt(cx, cy - r, s), pt(cx, cy - 30f, s), strokeWidth = s)
    drawLine(accent.a(0.25f), pt(cx, cy + 30f, s), pt(cx, cy + r, s), strokeWidth = s)
    // rotating outer ticks
    val rot = t * 0.5f
    for (i in 0 until 24) {
        val a = rot + i * (PI.toFloat() / 12f)
        val major = i % 6 == 0
        val inset = if (major) 16f else 8f
        drawLine(
            accent.a(if (major) 0.6f else 0.2f),
            pt(cx + cos(a) * r, cy + sin(a) * r, s),
            pt(cx + cos(a) * (r - inset), cy + sin(a) * (r - inset), s),
            strokeWidth = (if (major) 2f else 1f) * s,
        )
    }
    // lock-on reticle: corner brackets contract then snap + flash
    val lf = (t * 0.6f) % 1f
    val sq = r * (0.92f - 0.55f * lf); val bl = sq * 0.3f
    val snap = lf > 0.92f
    val al = if (snap) 1f else 0.4f + 0.4f * lf
    val lw = if (snap) 3f else 2f
    for (sgx in intArrayOf(-1, 1)) for (sgy in intArrayOf(-1, 1)) {
        val x = cx + sgx * sq; val y = cy + sgy * sq
        drawLine(accent.a(al), pt(x, y, s), pt(x - sgx * bl, y, s), strokeWidth = lw * s)
        drawLine(accent.a(al), pt(x, y, s), pt(x, y - sgy * bl, s), strokeWidth = lw * s)
    }
    if (snap) {
        drawCircle(accent.a((1f - (lf - 0.92f) / 0.08f) * 0.5f), sq * 1.4f * s, pt(cx, cy, s), style = Stroke(2f * s))
    }
    // center bullseye dot
    drawCircle(accent.a(0.9f), 4f * s, pt(cx, cy, s))
}
