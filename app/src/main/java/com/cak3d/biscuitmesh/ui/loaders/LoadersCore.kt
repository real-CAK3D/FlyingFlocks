package com.cak3d.biscuitmesh.ui.loaders

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Canonical native ports. These are the reference transcriptions the rest of the loaders follow:
 * a rotating 3-D wireframe (datacube), a particle collector with live text (signals), a perspective
 * road (wardrive) and the two bird designs (flock, crow-globe splash). All in 460-space * s.
 */

// ---------------- DATA CUBE : rotating wireframe cube + inner data nodes ----------------
private val CUBE_V = buildList {
    for (sx in intArrayOf(-1, 1)) for (sy in intArrayOf(-1, 1)) for (sz in intArrayOf(-1, 1))
        add(floatArrayOf(sx.toFloat(), sy.toFloat(), sz.toFloat()))
}
private val CUBE_E = arrayOf(
    0 to 1, 1 to 3, 3 to 2, 2 to 0, 4 to 5, 5 to 7, 7 to 6, 6 to 4, 0 to 4, 1 to 5, 2 to 6, 3 to 7,
)

private fun cubeProj(p: FloatArray, ax: Float, ay: Float): FloatArray {
    val foc = 4.2f; val sc = 86f; val cx = 230f; val cy = 206f
    val x = p[0]; val y = p[1]; val z = p[2]
    val x1 = x * cos(ay) - z * sin(ay)
    val z1 = x * sin(ay) + z * cos(ay)
    val y1 = y * cos(ax) - z1 * sin(ax)
    val z2 = y * sin(ax) + z1 * cos(ax)
    val pp = foc / (foc + z2)
    return floatArrayOf(cx + x1 * pp * sc, cy + y1 * pp * sc, z2)
}

fun DrawScope.drawLoader_datacube(accent: Color, t: Float, s: Float) {
    val rnd = ArtRnd(7)
    val nodes = Array(9) { floatArrayOf(rnd.range(-0.75f, 0.75f), rnd.range(-0.75f, 0.75f), rnd.range(-0.75f, 0.75f), rnd.next() * 7f) }
    val ax = t * 0.45f; val ay = t * 0.6f
    val pv = CUBE_V.map { cubeProj(it, ax, ay) }
    for ((a, b) in CUBE_E) {
        val f = ((pv[a][2] + pv[b][2]) / 2f + 1.6f) / 3.2f
        drawLine(accent.a(0.2f + 0.6f * f), pt(pv[a][0], pv[a][1], s), pt(pv[b][0], pv[b][1], s), strokeWidth = (1f + f) * s)
    }
    for (p in pv) {
        val f = (p[2] + 1.6f) / 3.2f
        drawCircle(accent.a(0.3f + 0.6f * f), (1.5f + 2f * f) * s, pt(p[0], p[1], s))
    }
    val pn = nodes.map { val q = cubeProj(it, ax, ay); floatArrayOf(q[0], q[1], q[2], it[3]) }
    for (n in pn) {
        val f = (n[2] + 1.2f) / 2.4f; val tw = 0.4f + 0.4f * sin(t * 3f + n[3])
        drawCircle(accent.a((0.3f + 0.6f * f) * tw + 0.2f), (1.4f + 1.8f * f) * s, pt(n[0], n[1], s))
    }
    for (i in pn.indices) for (j in i + 1 until pn.size) {
        if (hypot(pn[i][0] - pn[j][0], pn[i][1] - pn[j][1]) < 48f)
            drawLine(accent.a(0.12f), pt(pn[i][0], pn[i][1], s), pt(pn[j][0], pn[j][1], s), strokeWidth = s)
    }
}

// ---------------- SIGNALS : sources streaming glyphs into a central collector ----------------
private fun DrawScope.sigWifi(accent: Color, gx: Float, gy: Float, sz: Float, al: Float, s: Float) {
    for (k in 1..3) drawArc(
        accent.a(al), deg(-2.2f), deg(-0.94f - (-2.2f)), false,
        topLeft = pt(gx - sz * 0.45f * k, gy + sz * 0.6f - sz * 0.45f * k, s),
        size = Size(2 * sz * 0.45f * k * s, 2 * sz * 0.45f * k * s), style = Stroke(1.4f * s),
    )
    drawCircle(accent.a(al), 1.4f * s, pt(gx, gy + sz * 0.6f, s))
}
private fun DrawScope.sigBt(accent: Color, gx: Float, gy: Float, sz: Float, al: Float, s: Float) {
    val w = sz * 0.5f; val h = sz
    strokePath(accent, s, 1.5f, al, listOf(
        Offset(gx - w, gy + h * 0.5f), Offset(gx + w, gy - h * 0.5f), Offset(gx, gy - h),
        Offset(gx, gy + h), Offset(gx + w, gy + h * 0.5f), Offset(gx - w, gy - h * 0.5f),
    ))
}
private fun DrawScope.sigRf(accent: Color, gx: Float, gy: Float, sz: Float, al: Float, s: Float) {
    val pts = ArrayList<Offset>()
    var i = -sz
    while (i <= sz) { pts.add(Offset(gx + i, gy + sin(i * 0.6f) * sz * 0.5f)); i += 1.5f }
    strokePath(accent, s, 1.5f, al, pts)
}
private fun DrawScope.sigGlyph(kind: Int, accent: Color, gx: Float, gy: Float, sz: Float, al: Float, s: Float) {
    when (kind) { 0 -> sigWifi(accent, gx, gy, sz, al, s); 1 -> sigBt(accent, gx, gy, sz, al, s); else -> sigRf(accent, gx, gy, sz, al, s) }
}

fun DrawScope.drawLoader_signals(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 196f
    val rnd = ArtRnd(3)
    data class Src(val a: Float, val r0: Float, val kind: Int, val off: Float, val sp: Float)
    val srcs = List(12) { Src(rnd.next() * TAU, 118f + rnd.next() * 34f, (rnd.next() * 3f).toInt(), rnd.next(), 0.42f + rnd.next() * 0.3f) }
    for (k in 1..3) drawCircle(accent.a(0.05f), 48f * k * s, pt(cx, cy, s), style = Stroke(s))
    // sweeping collector wedge (gradient approximated by a soft wedge)
    val bA = (t * 0.9f) % TAU
    val wedge = Path().apply {
        moveTo(cx * s, cy * s)
        val steps = 12
        for (i in 0..steps) { val ang = bA - 0.5f + 0.5f * i / steps; lineTo((cx + cos(ang) * 150f) * s, (cy + sin(ang) * 150f) * s) }
        close()
    }
    drawPath(wedge, accent.a(0.12f))
    for (c in srcs) {
        val p = ((t * c.sp) + c.off) % 1f
        val r = c.r0 * (1 - p)
        val gx = cx + cos(c.a) * r; val gy = cy + sin(c.a) * r
        val near = 1 - r / c.r0; val al = 0.25f + 0.6f * near; val sz = 5f + near * 4f
        drawLine(accent.a(0.08f + 0.12f * near), pt(cx + cos(c.a) * c.r0, cy + sin(c.a) * c.r0, s), pt(gx, gy, s), strokeWidth = s)
        sigGlyph(c.kind, accent, gx, gy, sz, al, s)
        if (p > 0.9f) { val ab = (p - 0.9f) / 0.1f; drawCircle(accent.a((1 - ab) * 0.5f), (10f + ab * 16f) * s, pt(cx, cy, s), style = Stroke(1.4f * s)) }
    }
    val pulse = (t * 2f) % 1f
    drawCircle(accent.a((1 - pulse) * 0.4f), (12f + pulse * 20f) * s, pt(cx, cy, s), style = Stroke(1.6f * s))
    drawCircle(accent.a(0.9f), 7f * s, pt(cx, cy, s))
    drawCircle(accent.a(0.3f), 12f * s, pt(cx, cy, s), style = Stroke(2f * s))
    val tot = floor(t * 7f).toInt() + 12
    loaderText(accent, "$tot SIGNALS", cx, cy + 150f, 12f, s, alpha = 0.85f, bold = true)
    val leg = listOf(0 to "WIFI", 1 to "BT", 2 to "RF"); var lx = 66f
    for ((k, nm) in leg) {
        sigGlyph(k, accent, lx, 58f, 7f, 0.9f, s)
        loaderText(accent, nm, lx + 12f, 58f, 10f, s, alpha = 0.6f, align = android.graphics.Paint.Align.LEFT)
        lx += 110f
    }
}

// ---------------- WARDRIVE : perspective night road, roadside captures rushing past ----------------
fun DrawScope.drawLoader_wardrive(accent: Color, t: Float, s: Float) {
    val cx = 230f; val hz = 150f; val bot = 300f; val hb = 118f; val ht = 6f
    fun yOf(d: Float) = hz + (bot - hz) * (1 - d)
    fun halfOf(d: Float) = hb + (ht - hb) * d
    val rnd = ArtRnd(91)
    for (i in 0 until 30) {
        val sx = 80f + rnd.next() * 300f; val sy = 40f + rnd.next() * (hz - 46f); val sr = 0.5f + rnd.next() * 1.3f
        drawCircle(accent.a(0.12f + 0.1f * sin(t * 2f + sx)), sr * s, pt(sx, sy, s))
    }
    drawLine(accent.a(0.3f), pt(90f, hz, s), pt(370f, hz, s), strokeWidth = 1.4f * s)
    val road = Path().apply { moveTo((cx - hb) * s, bot * s); lineTo((cx - ht) * s, hz * s); lineTo((cx + ht) * s, hz * s); lineTo((cx + hb) * s, bot * s); close() }
    drawPath(road, accent.a(0.07f))
    drawLine(accent.a(0.8f), pt(cx - hb, bot, s), pt(cx - ht, hz, s), strokeWidth = 2.4f * s)
    drawLine(accent.a(0.8f), pt(cx + hb, bot, s), pt(cx + ht, hz, s), strokeWidth = 2.4f * s)
    for (k in 0 until 7) {
        val d = 1 - (((t * 0.55f) + k / 7f) % 1f)
        val y = yOf(d); val h = halfOf(d); val w = max(1.4f, h * 0.12f); val len = max(3f, (bot - hz) * 0.05f * (1.2f - d))
        drawRect(accent.a(0.25f + 0.5f * (1 - d)), topLeft = pt(cx - w / 2f, y - len / 2f, s), size = Size(w * s, len * s))
    }
    val caps = ArtRnd(5)
    data class Cap(val off: Float, val side: Float)
    val list = List(7) { Cap(caps.next(), if (caps.next() < 0.5f) -1f else 1f).also { caps.next() } }
    for (c in list) {
        val d = 1 - (((t * 0.55f) + c.off) % 1f)
        if (d > 0.98f) continue
        val y = yOf(d); val h = halfOf(d)
        val px = cx + c.side * (h + 8f + (1 - d) * 70f); val sz = 1.5f + (1 - d) * 9f
        drawCircle(accent.a(0.3f + 0.6f * (1 - d)), sz * 0.5f * s, pt(px, y, s))
        for (rr in 1..3) drawArc(
            accent.a((0.3f + 0.6f * (1 - d)) * 0.8f), deg(-2.3f), deg(-0.84f - (-2.3f)), false,
            topLeft = pt(px - sz * 0.55f * rr, y + sz * 0.5f - sz * 0.55f * rr, s),
            size = Size(2 * sz * 0.55f * rr * s, 2 * sz * 0.55f * rr * s), style = Stroke(1.3f * s),
        )
        val adv = ((t * 2f) + c.off) % 1f
        drawCircle(accent.a((1 - adv) * 0.4f * (1 - d)), (sz + adv * sz * 2f) * s, pt(px, y, s), style = Stroke(1.3f * s))
    }
    val got = floor(t * 0.55f * 7f).toInt()
    loaderText(accent, "CAPTURED $got", 96f, bot + 20f, 13f, s, alpha = 0.85f, align = android.graphics.Paint.Align.LEFT, bold = true)
    loaderText(accent, "${38 + (6 * sin(t)).toInt()} MPH", 364f, bot + 20f, 11f, s, alpha = 0.6f, align = android.graphics.Paint.Align.RIGHT)
}

// ---------------- FLOCK : a loose hovering cluster of flapping birds ----------------
fun DrawScope.drawLoader_flock(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 206f
    val form = arrayOf(
        floatArrayOf(2f, -2f, 1.0f, 0f), floatArrayOf(-48f, -28f, 0.82f, 1.2f), floatArrayOf(46f, -22f, 0.8f, 2.3f),
        floatArrayOf(-64f, 24f, 0.72f, 3.2f), floatArrayOf(56f, 30f, 0.7f, 0.7f), floatArrayOf(-12f, 40f, 0.64f, 4.1f),
        floatArrayOf(16f, -42f, 0.66f, 2.6f),
    )
    val bg = ArtRnd(44)
    for (i in 0 until 18) { val bx = bg.next() * 460f; val by = bg.next() * 300f + 40f; val br = 0.5f + bg.next() * 1.1f; drawCircle(accent.a(0.09f + 0.07f * sin(t * 2f + bx)), br * s, pt(bx, by, s)) }
    val gy = sin(t * 2.2f) * 3f
    for (f in form) {
        val w = 58f * f[2]
        val px = cx + f[0] + cos(t * 2.6f + f[3]) * 2.5f
        val py = cy + gy + f[1] + sin(t * 3.3f + f[3]) * 4f
        val fi = (t * 5.5f + f[3] * 2f).toInt().mod(4)
        drawSprite(CROW_FLAP[fi], px * s, py * s, w * s, flip = true, alpha = 0.96f)
    }
}

// ---------------- CROW GLOBE SPLASH : wireframe sphere + orbiting crows + spread crow ----------------
fun DrawScope.drawLoader_crow_globe_splash(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 230f; val r = 94f; val or = 140f; val n = 30
    val golden = (kotlin.math.PI * (3.0 - sqrt(5.0))).toFloat()
    val nodes = Array(n) { i ->
        val y = 1f - 2f * (i + 0.5f) / n; val rr = sqrt(max(0f, 1f - y * y)); val th = i * golden
        floatArrayOf(rr * cos(th), y, rr * sin(th))
    }
    val sp = t * 0.9f; val ca = cos(sp); val sa = sin(sp)
    val px = FloatArray(n); val py = FloatArray(n); val pz = FloatArray(n)
    for (k in 0 until n) { val x = nodes[k][0]; val y = nodes[k][1]; val z = nodes[k][2]; val xx = x * ca + z * sa; val zz = -x * sa + z * ca; px[k] = cx + xx * r; py[k] = cy - y * r; pz[k] = zz }
    drawCircle(accent.a(0.1f), r * s, pt(cx, cy, s), style = Stroke(s))
    for (i in 0 until n) for (j in i + 1 until n) {
        val dd = nodes[i][0] * nodes[j][0] + nodes[i][1] * nodes[j][1] + nodes[i][2] * nodes[j][2]
        if (dd > 0.68f) { val f = ((pz[i] + pz[j]) / 2f + 1f) / 2f; if (f < 0.3f) continue; drawLine(accent.a(0.04f + 0.14f * f), pt(px[i], py[i], s), pt(px[j], py[j], s), strokeWidth = s) }
    }
    for (k in 0 until n) { val f = (pz[k] + 1f) / 2f; drawCircle(accent.a(0.15f + 0.5f * f), (1f + 1.6f * f) * s, pt(px[k], py[k], s)) }
    fun ring(spd: Float, tilt: Float, crows: Int, phase: Float, flapOff: Float) {
        data class B(val x: Float, val y: Float, val z: Float, val dir: Float, val k: Int)
        val pts = ArrayList<B>()
        for (k in 0 until crows) {
            val a = spd + phase + k * TAU / crows
            val vx = cos(a) * or; val vy = sin(a) * or * sin(tilt); val vz = sin(a) * cos(tilt)
            val da = a + 0.02f; val tx = cos(da) * or; val ty = sin(da) * or * sin(tilt)
            pts.add(B(cx + vx, cy + vy, vz, kotlin.math.atan2(ty - vy, tx - vx), k))
        }
        pts.sortBy { it.z }
        for (b in pts) {
            val f = (b.z + 1f) / 2f; val al = 0.45f + 0.55f * f
            val up = sin(spd * 5f + flapOff + b.k) > 0f
            val im = if (up) CROW_DOWN else CROW_UP      // HTML: up ? fb(down) : fa(up)
            val scl = (0.42f + 0.5f * f) * 0.5f
            drawSprite(im, b.x * s, b.y * s, im.width * scl * s, rot = b.dir, flip = cos(b.dir) < 0, alpha = al)
        }
    }
    ring(sp, 0.95f, 4, 0f, 0f)
    ring(-sp * 1.1f, -0.95f, 3, 0.6f, 2.2f)
    val bob = sin(t * 2f) * 3f
    drawSprite(CROW_SPREAD, cx * s, (cy - 6f + bob) * s, 120f * s, alpha = 1f)
}
