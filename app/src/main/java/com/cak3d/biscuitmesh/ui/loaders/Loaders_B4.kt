package com.cak3d.biscuitmesh.ui.loaders

import android.graphics.Paint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Batch B4 native ports — mechanical transcriptions of the six 460x460 HTML <canvas> loaders:
 * misc (Device Lab meters), navigate-compass, orbit, orbitglobe, passport, remote. Every coordinate,
 * radius, width and font size is in 460-space and multiplied by DrawScope scale `s`; `t` is elapsed
 * seconds (matching the HTML `T = (now - t0) / 1000`). The DOM title / "LOADING %" captions that sit
 * BELOW each canvas are not drawn by the canvas and so are not ported here.
 */

// ============================= MISC : Device Lab live meters =============================
private fun DrawScope.miscPanel(accent: Color, px: Float, py: Float, pw: Float, ph: Float, label: String, s: Float) {
    drawRect(accent.a(0.22f), topLeft = pt(px, py, s), size = Size(pw * s, ph * s), style = Stroke(1.2f * s))
    loaderText(accent, label, px + 5f, py + 11f, 8f, s, alpha = 0.5f, align = Paint.Align.LEFT)
}

private fun DrawScope.miscGauge(accent: Color, gx: Float, gy: Float, gr: Float, value: Float, label: String, s: Float) {
    val a0 = (Math.PI * 0.75).toFloat()
    val a1 = (Math.PI * 2.25).toFloat()
    val v = value.coerceIn(0f, 1f)
    // track
    drawArc(
        accent.a(0.18f), deg(a0), deg(a1 - a0), false,
        topLeft = pt(gx - gr, gy - gr, s), size = Size(2 * gr * s, 2 * gr * s), style = Stroke(5f * s),
    )
    // filled value arc (round caps)
    drawArc(
        accent.a(0.9f), deg(a0), deg((a1 - a0) * v), false,
        topLeft = pt(gx - gr, gy - gr, s), size = Size(2 * gr * s, 2 * gr * s), style = Stroke(5f * s, cap = StrokeCap.Round),
    )
    // needle
    val na = a0 + (a1 - a0) * v
    drawLine(accent.a(0.95f), pt(gx, gy, s), pt(gx + cos(na) * (gr - 4f), gy + sin(na) * (gr - 4f), s), strokeWidth = 2f * s)
    drawCircle(accent.a(0.9f), 3f * s, pt(gx, gy, s))
    loaderText(accent, label, gx, gy + gr + 11f, 8f, s, alpha = 0.55f)
}

fun DrawScope.drawLoader_misc(accent: Color, t: Float, s: Float) {
    val T = t
    // deterministic waveform history (freeze-style fill, so the scope is a pure function of t)
    val hist = FloatArray(90) { i ->
        val tt = T - (90 - i) * 0.033f
        (0.5f + 0.42f * sin(tt * 3.1f) * sin(tt * 1.3f)).coerceIn(0.03f, 0.97f)
    }
    // ---- top: scrolling packet scope ----
    val sx = 40f; val sy = 40f; val sw = 380f; val sh = 120f
    miscPanel(accent, sx, sy, sw, sh, "PKT/s", s)
    // grid
    for (i in 1..3) drawLine(accent.a(0.06f), pt(sx, sy + sh * i / 4f, s), pt(sx + sw, sy + sh * i / 4f, s), strokeWidth = s)
    // trace + fill
    val pts = ArrayList<Offset>(hist.size)
    for (i in hist.indices) {
        val gx = sx + (i / (hist.size - 1f)) * sw
        val gy = sy + sh - hist[i] * (sh - 10f) - 5f
        pts.add(Offset(gx, gy))
    }
    val fill = Path().apply {
        moveTo(pts[0].x * s, (sy + sh) * s)
        for (p in pts) lineTo(p.x * s, p.y * s)
        lineTo((sx + sw) * s, (sy + sh) * s)
        close()
    }
    drawPath(fill, accent.a(0.09f))
    strokePath(accent, s, 2f, 0.9f, pts)
    // leading dot + pulse
    val lgy = sy + sh - hist[hist.size - 1] * (sh - 10f) - 5f
    drawCircle(accent.a(0.9f), 3f * s, pt(sx + sw, lgy, s))
    drawCircle(accent.a(0.3f + 0.4f * sin(T * 8f)), 6f * s, pt(sx + sw, lgy, s), style = Stroke(1.3f * s))
    // live reading
    loaderText(accent, "${(hist[hist.size - 1] * 420f).toInt()} pps", sx + sw - 6f, sy + 22f, 14f, s, alpha = 0.85f, align = Paint.Align.RIGHT, bold = true)
    // ---- bottom: three gauges ----
    miscGauge(accent, 100f, 250f, 40f, 0.3f + 0.3f * (1 + sin(T * 1.7f)), "PROBES", s)
    miscGauge(accent, 230f, 250f, 40f, 0.4f + 0.35f * (1 + sin(T * 1.1f + 2f)) / 2f, "STA", s)
    miscGauge(accent, 360f, 250f, 40f, 0.2f + 0.25f * (1 + sin(T * 2.3f + 1f)), "RSSI", s)
    // ---- mode chips ----
    val modes = listOf("PKT", "PROBE", "STA", "WARDRIVE", "DEAUTH", "BEACON")
    val cy2 = 340f
    val act = floor(T * 1.2f).toInt().mod(modes.size)
    var cxp = 52f
    for (i in modes.indices) {
        val w = modes[i].length * 6.6f + 14f
        val on = i == act
        drawRoundRect(
            accent.a(if (on) 0.16f else 0.06f), topLeft = pt(cxp, cy2 - 9f, s),
            size = Size(w * s, 18f * s), cornerRadius = CornerRadius(5f * s, 5f * s),
        )
        loaderText(accent, modes[i], cxp + 7f, cy2 + 1f, 9f, s, alpha = if (on) 0.95f else 0.4f, align = Paint.Align.LEFT)
        if (on) drawCircle(accent.a(0.5f + 0.5f * sin(T * 9f)), 2f * s, pt(cxp + w - 6f, cy2, s))
        cxp += w + 8f
    }
}

// ============================= NAVIGATE COMPASS =============================
private fun DrawScope.navTri(accent: Color, cx: Float, cy: Float, a: Float, len: Float, wid: Float, al: Float, s: Float) {
    val tx = cx + cos(a) * len; val ty = cy + sin(a) * len
    val pa = a + (Math.PI / 2).toFloat()
    val path = Path().apply {
        moveTo(tx * s, ty * s)
        lineTo((cx + cos(pa) * wid) * s, (cy + sin(pa) * wid) * s)
        lineTo((cx - cos(pa) * wid) * s, (cy - sin(pa) * wid) * s)
        close()
    }
    drawPath(path, accent.a(al))
}

fun DrawScope.drawLoader_navigate_compass(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 230f; val R = 150f
    val dt = t
    // bezel
    drawCircle(accent.a(0.18f), R * s, pt(cx, cy, s), style = Stroke(2f * s))
    drawCircle(accent.a(0.1f), R * 0.82f * s, pt(cx, cy, s), style = Stroke(s))
    // ticks
    for (i in 0 until 72) {
        val a = i * (Math.PI / 36).toFloat()
        val card = i % 18 == 0; val maj = i % 9 == 0
        val r1 = R; val r2 = R - (if (card) 22f else if (maj) 14f else 7f)
        val al = if (card) 0.8f else if (maj) 0.4f else 0.2f
        val lw = if (card) 2.5f else 1f
        drawLine(accent.a(al), pt(cx + cos(a) * r1, cy + sin(a) * r1, s), pt(cx + cos(a) * r2, cy + sin(a) * r2, s), strokeWidth = lw * s)
    }
    // cardinal letters
    val cards = listOf("N" to -(Math.PI / 2).toFloat(), "E" to 0f, "S" to (Math.PI / 2).toFloat(), "W" to Math.PI.toFloat())
    for ((ch, a) in cards) {
        loaderText(accent, ch, cx + cos(a) * (R - 38f), cy + sin(a) * (R - 38f), 20f, s, alpha = if (ch == "N") 1f else 0.55f, bold = true)
    }
    // seeking heading (the exp(-x*0.0) term is identically 1)
    val head = dt * 0.7f + sin(dt * 2.2f) * 0.18f + sin(dt * 5f) * 0.03f
    val ang = head - (Math.PI / 2).toFloat()
    navTri(accent, cx, cy, ang, R * 0.74f, 9f, 0.95f, s)
    navTri(accent, cx, cy, ang + Math.PI.toFloat(), R * 0.74f, 9f, 0.35f, s)
    // hub
    drawCircle(accent.a(1f), 7f * s, pt(cx, cy, s))
    drawCircle(accent.a(0.4f), 11f * s, pt(cx, cy, s), style = Stroke(1.5f * s))
    // lubber line (fixed top marker)
    val lub = Path().apply {
        moveTo(cx * s, (cy - R - 2f) * s)
        lineTo((cx - 6f) * s, (cy - R - 14f) * s)
        lineTo((cx + 6f) * s, (cy - R - 14f) * s)
        close()
    }
    drawPath(lub, accent.a(0.9f))
}

// ============================= ORBIT : tilted elliptical satellite orbits =============================
private fun orbitEllipsePt(cx: Float, cy: Float, a: Float, ry: Float, tilt: Float, ang: Float): FloatArray {
    val ex = cos(ang) * a; val ey = sin(ang) * ry
    val c = cos(tilt); val sn = sin(tilt)
    return floatArrayOf(cx + ex * c - ey * sn, cy + ex * sn + ey * c)
}

fun DrawScope.drawLoader_orbit(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 196f
    val T = t
    // orbs: a, ry, tilt, sp, ph
    val orbs = arrayOf(
        floatArrayOf(70f, 24f, 0.2f, 0.9f, 0f),
        floatArrayOf(104f, 40f, -0.5f, 0.62f, 1.7f),
        floatArrayOf(138f, 30f, 0.9f, 0.44f, 3.1f),
        floatArrayOf(150f, 66f, -1.3f, 0.36f, 4.6f),
    )
    // background stars (PRNG seed 9)
    val rnd = ArtRnd(9)
    val stars = Array(34) { floatArrayOf(40f + rnd.next() * 380f, 40f + rnd.next() * 300f, 0.4f + rnd.next() * 1.2f) }
    for (st in stars) {
        drawCircle(accent.a(0.1f + 0.1f * sin(T * 2f + st[0])), st[2] * s, pt(st[0], st[1], s))
    }
    // orbit rings (dashed, tilted ellipses)
    val dash = PathEffect.dashPathEffect(floatArrayOf(4f * s, 5f * s))
    for (o in orbs) {
        rotate(deg(o[2]), pivot = pt(cx, cy, s)) {
            drawOval(
                accent.a(0.16f), topLeft = pt(cx - o[0], cy - o[1], s), size = Size(2 * o[0] * s, 2 * o[1] * s),
                style = Stroke(1.2f * s, pathEffect = dash),
            )
        }
    }
    // central dot-globe earth
    val gr = 24f; val spin = T * 0.5f
    drawCircle(accent.a(0.3f), gr * s, pt(cx, cy, s), style = Stroke(s))
    for (i in 0 until 22) {
        val yy = 1f - 2f * (i + 0.5f) / 22f
        val rr = sqrt(max(0f, 1f - yy * yy))
        val th = i * 2.399f + spin
        val x = rr * cos(th); val z = rr * sin(th); val f = (z + 1f) / 2f
        drawCircle(accent.a(0.2f + 0.6f * f), (0.7f + 1.2f * f) * s, pt(cx + x * gr, cy - yy * gr, s))
    }
    drawCircle(accent.a(0.5f), gr * s, pt(cx, cy, s), style = Stroke(1.5f * s))
    // satellites with simple depth sort
    data class Sat(val px: Float, val py: Float, val depth: Float, val oi: Int, val ang: Float)
    val sats = ArrayList<Sat>()
    for (oi in orbs.indices) {
        val o = orbs[oi]; val ang = T * o[3] + o[4]
        val p = orbitEllipsePt(cx, cy, o[0], o[1], o[2], ang)
        sats.add(Sat(p[0], p[1], sin(ang), oi, ang))
    }
    sats.sortBy { it.depth }
    for (st in sats) {
        val o = orbs[st.oi]
        val behind = st.depth < 0f && hypot(st.px - cx, st.py - cy) < o[0] * 0.8f
        val base = if (behind) 0.3f else 0.95f
        // trail
        for (k in 1..6) {
            val tp = orbitEllipsePt(cx, cy, o[0], o[1], o[2], st.ang - k * 0.09f * sign(o[3]))
            drawCircle(accent.a(base * (1 - k / 6f) * 0.4f), 1.6f * s, pt(tp[0], tp[1], s))
        }
        // body + panels
        drawCircle(accent.a(base), 3.2f * s, pt(st.px, st.py, s))
        drawLine(accent.a(base * 0.8f), pt(st.px - 6f, st.py, s), pt(st.px + 6f, st.py, s), strokeWidth = 1.3f * s)
        // uplink ping
        val ping = (T * 0.8f + o[4]) % 1f
        if (ping < 0.5f) drawCircle(accent.a(base * (1 - ping * 2f) * 0.5f), (4f + ping * 10f) * s, pt(st.px, st.py, s), style = Stroke(1.2f * s))
    }
    // readout
    val nObj = 18 + floor(T * 11f).toInt() + floor(3f * sin(T * 5.3f) + 3f * sin(T * 2.1f)).toInt()
    loaderText(accent, "TRACKING $nObj OBJECTS", cx, cy + 150f, 12f, s, alpha = 0.8f, bold = true)
}

// ============================= ORBIT GLOBE : sphere + orbital great circles =============================
private fun ogRot(x: Float, y: Float, z: Float, ay: Float, ax: Float): FloatArray {
    val x1 = x * cos(ay) + z * sin(ay)
    val z1 = -x * sin(ay) + z * cos(ay)
    val y2 = y * cos(ax) - z1 * sin(ax)
    val z2 = y * sin(ax) + z1 * cos(ax)
    return floatArrayOf(x1, y2, z2)
}

private fun ogOrbPt(inc: Float, rad: Float, ang: Float): FloatArray {
    // circle in XZ plane, tilted about X by inclination
    val px = cos(ang) * rad
    val pz = sin(ang) * rad
    val y = -pz * sin(inc)
    val z = pz * cos(inc)
    return floatArrayOf(px, y, z)
}

private fun DrawScope.ogDrawRing(accent: Color, inc: Float, rad: Float, ay: Float, ax: Float, cx: Float, cy: Float, R: Float, bright: Boolean, s: Float) {
    val w = if (bright) 1.6f else 1.2f
    val al = if (bright) 0.5f else 0.14f
    var seg = ArrayList<Offset>()
    var a = 0f
    while (a <= 6.2832f) {
        val q = ogRot(ogOrbPt(inc, rad, a)[0], ogOrbPt(inc, rad, a)[1], ogOrbPt(inc, rad, a)[2], ay, ax)
        val front = q[2] >= 0f
        val onGlobe = (q[0] * q[0] + q[1] * q[1]) < 1f && q[2] < 0f
        val vis = if (bright) front else !front
        if (vis && !onGlobe) {
            seg.add(Offset(cx + q[0] * R, cy - q[1] * R))
        } else {
            if (seg.size >= 2) strokePath(accent, s, w, al, seg)
            seg = ArrayList()
        }
        a += 0.09f
    }
    if (seg.size >= 2) strokePath(accent, s, w, al, seg)
}

fun DrawScope.drawLoader_orbitglobe(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 180f; val R = 62f
    val T = t
    val ay = T * 0.35f; val ax = 0.42f
    // globe surface dots (fibonacci), front/back shaded
    for (i in 0 until 150) {
        val yy = 1f - 2f * (i + 0.5f) / 150f
        val rr = sqrt(max(0f, 1f - yy * yy))
        val th = i * 2.399f
        val p = ogRot(rr * cos(th), yy, rr * sin(th), ay, ax)
        val f = (p[2] + 1f) / 2f
        drawCircle(accent.a(0.12f + 0.55f * f), (0.6f + 1.2f * f) * s, pt(cx + p[0] * R, cy - p[1] * R, s))
    }
    drawCircle(accent.a(0.35f), R * s, pt(cx, cy, s), style = Stroke(1.3f * s))
    // orbital great circles: back half dim first, front half bright
    val orbs = arrayOf(
        floatArrayOf(0.0f, 1.28f, 1.0f, 0f),
        floatArrayOf(1.1f, 1.5f, 0.72f, 1.5f),
        floatArrayOf(-0.8f, 1.38f, 0.9f, 3.0f),
        floatArrayOf(2.1f, 1.62f, 0.58f, 4.2f),
    )
    for (o in orbs) ogDrawRing(accent, o[0], o[1], ay, ax, cx, cy, R, false, s)
    for (o in orbs) ogDrawRing(accent, o[0], o[1], ay, ax, cx, cy, R, true, s)
    // satellites
    for (o in orbs) {
        val ang = T * o[2] + o[3]
        val q = ogRot(ogOrbPt(o[0], o[1], ang)[0], ogOrbPt(o[0], o[1], ang)[1], ogOrbPt(o[0], o[1], ang)[2], ay, ax)
        val front = q[2] >= 0f
        val behindGlobe = (q[0] * q[0] + q[1] * q[1]) < 1f && q[2] < 0f
        val px = cx + q[0] * R; val py = cy - q[1] * R
        val base = if (behindGlobe) 0f else if (front) 0.95f else 0.4f
        if (base <= 0f) continue
        // trail
        for (k in 1..7) {
            val tq = ogRot(ogOrbPt(o[0], o[1], ang - k * 0.08f)[0], ogOrbPt(o[0], o[1], ang - k * 0.08f)[1], ogOrbPt(o[0], o[1], ang - k * 0.08f)[2], ay, ax)
            val tbg = (tq[0] * tq[0] + tq[1] * tq[1]) < 1f && tq[2] < 0f
            if (tbg) continue
            drawCircle(accent.a(base * (1 - k / 7f) * 0.5f), 1.5f * s, pt(cx + tq[0] * R, cy - tq[1] * R, s))
        }
        drawCircle(accent.a(base), 3f * s, pt(px, py, s))
        drawLine(accent.a(base * 0.8f), pt(px - 5f, py, s), pt(px + 5f, py, s), strokeWidth = 1.2f * s)
        // ground track (projection onto surface, rad=1)
        val gq = ogRot(ogOrbPt(o[0], 1f, ang)[0], ogOrbPt(o[0], 1f, ang)[1], ogOrbPt(o[0], 1f, ang)[2], ay, ax)
        if (gq[2] >= -0.05f) {
            drawCircle(accent.a(0.5f), 2f * s, pt(cx + gq[0] * R, cy - gq[1] * R, s))
            drawLine(accent.a(0.2f), pt(px, py, s), pt(cx + gq[0] * R, cy - gq[1] * R, s), strokeWidth = s)
        }
    }
    // readout
    val nObj = 24 + floor(T * 9f).toInt() + floor(4f * sin(T * 4.1f) + 2f * sin(T * 1.7f)).toInt()
    loaderText(accent, "MAPPED $nObj IN ORBIT", cx, cy + R + 50f, 12f, s, alpha = 0.8f, bold = true)
}

// ============================= PASSPORT : stamping tool + inked marks =============================
private val PASS_SPOTS = arrayOf(
    floatArrayOf(0.26f, 0.3f, -0.3f),
    floatArrayOf(0.68f, 0.26f, 0.2f),
    floatArrayOf(0.44f, 0.55f, 0.5f),
    floatArrayOf(0.74f, 0.62f, -0.25f),
    floatArrayOf(0.3f, 0.74f, 0.15f),
)

private fun DrawScope.passStampMark(accent: Color, px: Float, py: Float, rot: Float, al: Float, s: Float) {
    rotate(deg(rot), pivot = pt(px, py, s)) {
        drawCircle(accent.a(al), 20f * s, pt(px, py, s), style = Stroke(1.6f * s))
        drawCircle(accent.a(al * 0.6f), 14f * s, pt(px, py, s), style = Stroke(1.6f * s))
        // central star
        val star = Path()
        for (k in 0 until 10) {
            val ang = -1.5708f + k * (Math.PI / 5).toFloat()
            val r = if (k % 2 != 0) 3f else 7f
            val sx = (px + cos(ang) * r) * s; val sy = (py + sin(ang) * r) * s
            if (k == 0) star.moveTo(sx, sy) else star.lineTo(sx, sy)
        }
        star.close()
        drawPath(star, accent.a(al))
        // tick ring
        for (k in 0 until 12) {
            val ang = k * (Math.PI / 6).toFloat()
            drawLine(
                accent.a(al * 0.5f),
                pt(px + cos(ang) * 14f, py + sin(ang) * 14f, s),
                pt(px + cos(ang) * 18f, py + sin(ang) * 18f, s),
                strokeWidth = 1.6f * s,
            )
        }
    }
}

private fun DrawScope.passDrawDie(accent: Color, mx: Float, dieY: Float, s: Float) {
    // handle knob (ellipse)
    drawOval(accent.a(0.85f), topLeft = pt(mx - 13f, dieY - 42f - 9f, s), size = Size(2 * 13f * s, 2 * 9f * s))
    // stem
    drawLine(accent.a(0.7f), pt(mx, dieY - 36f, s), pt(mx, dieY - 18f, s), strokeWidth = 5f * s)
    // trapezoid body
    val body = Path().apply {
        moveTo((mx - 20f) * s, (dieY - 18f) * s)
        lineTo((mx + 20f) * s, (dieY - 18f) * s)
        lineTo((mx + 16f) * s, dieY * s)
        lineTo((mx - 16f) * s, dieY * s)
        close()
    }
    drawPath(body, accent.a(0.9f), style = Stroke(2f * s))
    drawRect(accent.a(0.15f), topLeft = pt(mx - 18f, dieY - 18f, s), size = Size(36f * s, 16f * s))
}

fun DrawScope.drawLoader_passport(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 206f
    val pgx = cx - 108f; val pgy = cy - 92f; val pgw = 216f; val pgh = 184f
    val n = PASS_SPOTS.size
    val highY = pgy - 104f
    val cl = 2.7f; val td = 0.5f; val te = 0.22f; val ta = 0.5f
    val tStampEnd = td + n * te
    fun sm(i: Int) = floatArrayOf(pgx + PASS_SPOTS[i][0] * pgw, pgy + PASS_SPOTS[i][1] * pgh)
    val T = t
    // page
    drawRect(accent.a(0.07f), topLeft = pt(pgx, pgy, s), size = Size(pgw * s, pgh * s))
    drawRect(accent.a(0.3f), topLeft = pt(pgx, pgy, s), size = Size(pgw * s, pgh * s), style = Stroke(1.4f * s))
    drawLine(accent.a(0.18f), pt(cx, pgy + 8f, s), pt(cx, pgy + pgh - 8f, s), strokeWidth = s)
    for (i in 0 until 4) {
        val ly = pgy + 20f + i * 12f
        drawLine(accent.a(0.14f), pt(pgx + 14f, ly, s), pt(pgx + 70f, ly, s), strokeWidth = s)
    }
    drawRect(accent.a(0.14f), topLeft = pt(pgx + pgw - 74f, pgy + 16f, s), size = Size(52f * s, 60f * s), style = Stroke(s))
    // tool animation state
    val ptc = T % cl
    var dx: Float; var dy: Float; var placed = 0; var impactK = -1; var impactR = 0f
    if (ptc < td) {
        val p = ptc / td; val m = sm(0); dx = m[0]; dy = highY + ((m[1] - 11f) - highY) * p
    } else if (ptc < tStampEnd) {
        val u = ptc - td
        val k = min(n - 1, floor(u / te).toInt())
        val local = (u - k * te) / te
        val cur = sm(k); val prev = sm(max(0, k - 1))
        placed = k
        if (local < 0.4f) {
            val q = local / 0.4f
            dx = prev[0] + (cur[0] - prev[0]) * q
            dy = (prev[1] - 11f) + ((cur[1] - 11f) - (prev[1] - 11f)) * q
        } else {
            val pl = (local - 0.4f) / 0.6f
            dx = cur[0]
            dy = (cur[1] - 11f) + 11f * sin(pl * Math.PI.toFloat())
            if (pl > 0.5f) {
                placed = k + 1
                if (pl < 0.8f) { impactK = k; impactR = (pl - 0.5f) / 0.3f }
            }
        }
    } else if (ptc < tStampEnd + ta) {
        val p = (ptc - tStampEnd) / ta; val m = sm(n - 1)
        dx = m[0]; dy = (m[1] - 11f) + (highY - (m[1] - 11f)) * p; placed = n
    } else {
        dx = sm(n - 1)[0]; dy = highY; placed = n
    }
    for (j in 0 until placed) {
        val m = sm(j); passStampMark(accent, m[0], m[1], PASS_SPOTS[j][2], 0.55f, s)
    }
    if (impactK >= 0) {
        val m = sm(impactK)
        drawCircle(accent.a((1 - impactR) * 0.6f), (22f + impactR * 22f) * s, pt(m[0], m[1], s), style = Stroke(1.6f * s))
    }
    passDrawDie(accent, dx, dy, s)
}

// ============================= REMOTE : universal remote with IR + button sweep =============================
private class RBtn(val t: Char, val x: Float, val y: Float, val r: Float = 0f, val bigR: Float = 0f, val w: Float = 0f, val h: Float = 0f)

fun DrawScope.drawLoader_remote(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 210f
    val T = t
    val btns = ArrayList<RBtn>()
    btns.add(RBtn('c', cx - 20f, cy - 80f, r = 5f))       // power
    btns.add(RBtn('c', cx + 20f, cy - 80f, r = 5f))       // source
    btns.add(RBtn('d', cx, cy - 36f, bigR = 20f))         // dpad
    btns.add(RBtn('p', cx - 19f, cy + 12f, w = 12f, h = 32f)) // vol rocker
    btns.add(RBtn('p', cx + 19f, cy + 12f, w = 12f, h = 32f)) // ch rocker
    for (r in 0 until 3) for (c in 0 until 3) btns.add(RBtn('n', cx - 20f + c * 20f, cy + 48f + r * 18f, w = 13f, h = 11f))
    val seq = intArrayOf(0, 2, 3, 2, 1, 5, 8, 2, 4, 6, 2, 7, 10, 2)
    val act = seq[floor(T * 3.2f).toInt().mod(seq.size)]
    // body
    drawRoundRect(accent.a(0.09f), topLeft = pt(cx - 40f, cy - 100f, s), size = Size(80f * s, 196f * s), cornerRadius = CornerRadius(24f * s, 24f * s))
    drawRoundRect(accent.a(0.85f), topLeft = pt(cx - 40f, cy - 100f, s), size = Size(80f * s, 196f * s), cornerRadius = CornerRadius(24f * s, 24f * s), style = Stroke(2.4f * s))
    // IR emitter + waves
    drawRoundRect(accent.a(0.7f), topLeft = pt(cx - 6f, cy - 104f, s), size = Size(12f * s, 6f * s), cornerRadius = CornerRadius(2f * s, 2f * s), style = Stroke(2f * s))
    val pulse = (T * 1.3f) % 1f
    for (k in 0 until 3) {
        val p = (pulse + k / 3f) % 1f; val rad = 6f + p * 34f
        drawArc(
            accent.a((1 - p) * 0.7f), deg(-2.3f), deg(-0.84f - (-2.3f)), false,
            topLeft = pt(cx - rad, cy - 104f - rad, s), size = Size(2 * rad * s, 2 * rad * s), style = Stroke(2f * s),
        )
    }
    // buttons
    for (i in btns.indices) {
        val b = btns[i]; val on = i == act
        when (b.t) {
            'c' -> {
                if (on) drawCircle(accent.a(0.9f), b.r * s, pt(b.x, b.y, s))
                else drawCircle(accent.a(0.55f), b.r * s, pt(b.x, b.y, s), style = Stroke(1.8f * s))
            }
            'd' -> {
                drawCircle(accent.a(if (on) 0.9f else 0.45f), b.bigR * s, pt(b.x, b.y, s), style = Stroke(2f * s))
                if (on) drawCircle(accent.a(1f), 7f * s, pt(b.x, b.y, s))
                else drawCircle(accent.a(0.6f), 7f * s, pt(b.x, b.y, s), style = Stroke(1.8f * s))
                for (k in 0 until 4) {
                    val a = k * (Math.PI / 2).toFloat()
                    drawLine(accent.a(0.4f), pt(b.x + cos(a) * 12f, b.y + sin(a) * 12f, s), pt(b.x + cos(a) * 17f, b.y + sin(a) * 17f, s), strokeWidth = 1.8f * s)
                }
            }
            'p' -> {
                if (on) drawRoundRect(accent.a(0.3f), topLeft = pt(b.x - b.w / 2f, b.y - b.h / 2f, s), size = Size(b.w * s, b.h * s), cornerRadius = CornerRadius(b.w / 2f * s, b.w / 2f * s))
                drawRoundRect(
                    accent.a(if (on) 0.9f else 0.5f), topLeft = pt(b.x - b.w / 2f, b.y - b.h / 2f, s),
                    size = Size(b.w * s, b.h * s), cornerRadius = CornerRadius(b.w / 2f * s, b.w / 2f * s), style = Stroke(1.8f * s),
                )
                drawLine(accent.a(0.5f), pt(b.x - 4f, b.y - 10f, s), pt(b.x + 4f, b.y - 10f, s), strokeWidth = 1.4f * s)
                drawLine(accent.a(0.5f), pt(b.x, b.y - 14f, s), pt(b.x, b.y - 6f, s), strokeWidth = 1.4f * s)
                drawLine(accent.a(0.5f), pt(b.x - 4f, b.y + 10f, s), pt(b.x + 4f, b.y + 10f, s), strokeWidth = 1.4f * s)
            }
            else -> {
                if (on) drawRoundRect(accent.a(0.85f), topLeft = pt(b.x - b.w / 2f, b.y - b.h / 2f, s), size = Size(b.w * s, b.h * s), cornerRadius = CornerRadius(3f * s, 3f * s))
                else drawRoundRect(accent.a(0.5f), topLeft = pt(b.x - b.w / 2f, b.y - b.h / 2f, s), size = Size(b.w * s, b.h * s), cornerRadius = CornerRadius(3f * s, 3f * s), style = Stroke(1.8f * s))
            }
        }
    }
}
