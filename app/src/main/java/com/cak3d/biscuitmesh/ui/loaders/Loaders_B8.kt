package com.cak3d.biscuitmesh.ui.loaders

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/*
 * Batch B8 native ports. Mechanical transcriptions of the HTML <canvas> loaders
 * (vision, watchlist, weather, wifi), all authored in 460x460 space and multiplied
 * by DrawScope scale `s`. `t` is true elapsed seconds, matching each file's `dt`.
 * Mirrors the style of LoadersCore.kt. Kit helpers (pt, a, deg, TAU, ArtRnd,
 * loaderText) live in this package.
 */

// ---------------- VISION : scanning cyber-eye with iris spokes, scan line & blink ----------------
private fun eyePath(cx: Float, cy: Float, ew: Float, eh: Float, s: Float): Path = Path().apply {
    moveTo((cx - ew) * s, cy * s)
    quadraticBezierTo(cx * s, (cy - eh) * s, (cx + ew) * s, cy * s)
    quadraticBezierTo(cx * s, (cy + eh) * s, (cx - ew) * s, cy * s)
    close()
}

fun DrawScope.drawLoader_vision(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 222f; val ew = 128f; val eh0 = 66f; val ri = 50f
    val cyc = t % 4f
    val blink = if (cyc < 0.2f) (1f - abs(cyc - 0.1f) / 0.1f) else 0f
    val o = 1f - blink * 0.96f
    val eh = eh0 * o
    val gaze = sin(t * 0.5f) * 20f
    val irx = cx + gaze; val iry = cy
    if (o > 0.14f) {
        clipPath(eyePath(cx, cy, ew, eh, s)) {
            // iris rings
            drawCircle(accent.a(0.25f), ri * s, pt(irx, iry, s), style = Stroke(1.5f * s))
            drawCircle(accent.a(0.18f), ri * 0.66f * s, pt(irx, iry, s), style = Stroke(1.5f * s))
            val rp = 14f + 5f * sin(t * 1.3f)
            // iris spokes
            for (k in 0 until 30) {
                val a = k * TAU / 30f + t * 0.1f
                drawLine(
                    accent.a(0.3f),
                    pt(irx + cos(a) * rp, iry + sin(a) * rp, s),
                    pt(irx + cos(a) * ri, iry + sin(a) * ri, s),
                    strokeWidth = 1f * s,
                )
            }
            // scan line
            val sweep = (t * 0.5f) % 1f
            val scanY = cy - eh0 + sweep * eh0 * 2f
            drawLine(accent.a(0.8f), pt(cx - ew, scanY, s), pt(cx + ew, scanY, s), strokeWidth = 2f * s)
            drawRect(accent.a(0.1f), topLeft = pt(cx - ew, scanY - 10f, s), size = Size(ew * 2f * s, 10f * s))
            // pupil + catchlight (catchlight is a fixed mint highlight in the source)
            drawCircle(accent.a(0.95f), rp * s, pt(irx, iry, s))
            drawCircle(Color(0xFFBFFFD8).a(0.9f), rp * 0.28f * s, pt(irx - rp * 0.3f, iry - rp * 0.3f, s))
        }
    }
    // eyelid outline
    drawPath(eyePath(cx, cy, ew, maxOf(eh, 2f), s), accent.a(0.9f), style = Stroke(2.5f * s))
    // brow / lower lash tick
    val brow = Path().apply {
        moveTo((cx - ew - 10f) * s, (cy - 6f) * s)
        quadraticBezierTo(cx * s, (cy - eh0 - 16f) * s, (cx + ew + 10f) * s, (cy - 6f) * s)
    }
    drawPath(brow, accent.a(0.3f), style = Stroke(1.5f * s))
}

// ---------------- WATCHLIST : scrolling-scan panel of MAC rows, flagged targets ----------------
private fun DrawScope.wlEye(accent: Color, ex: Float, ey: Float, s2: Float, al: Float, s: Float) {
    val p = Path().apply {
        moveTo((ex - s2) * s, ey * s)
        quadraticBezierTo(ex * s, (ey - s2 * 0.8f) * s, (ex + s2) * s, ey * s)
        quadraticBezierTo(ex * s, (ey + s2 * 0.8f) * s, (ex - s2) * s, ey * s)
        close()
    }
    drawPath(p, accent.a(al), style = Stroke(1.6f * s))
    drawCircle(accent.a(al), s2 * 0.34f * s, pt(ex, ey, s))
}

private class WlLcg(seed: Long) {
    private var st = seed and 0xffffffffL
    fun raw(): Long { st = (st * 1664525L + 1013904223L) and 0xffffffffL; return st }
    fun hx(): String = (raw() and 0xffL).toString(16).padStart(2, '0').uppercase()
}

fun DrawScope.drawLoader_watchlist(accent: Color, t: Float, s: Float) {
    val px = 104f; val py = 112f; val pw = 252f; val ph = 196f
    val hdr = py + 30f; val rowh = 27f; val n = 6
    // rows (deterministic; recomputed each frame to match the one-time JS build)
    data class WRow(val id: String, val flag: Boolean, val sig: Int)
    val rng = WlLcg(5L)
    val rows = ArrayList<WRow>(n)
    for (i in 0 until n) {
        val id = rng.hx() + ":" + rng.hx() + ":" + rng.hx()
        val flag = i == 1 || i == 4
        val sig = 1 + (rng.raw() % 4L).toInt()
        rows.add(WRow(id, flag, sig))
    }
    // panel
    drawRect(accent.a(0.06f), topLeft = pt(px, py, s), size = Size(pw * s, ph * s))
    drawRect(accent.a(0.35f), topLeft = pt(px, py, s), size = Size(pw * s, ph * s), style = Stroke(1.4f * s))
    // header
    wlEye(accent, px + 16f, py + 15f, 8f, 0.9f, s)
    loaderText(accent, "WATCHING ${rows.count { it.flag }}", px + 30f, py + 15f, 11f, s, alpha = 0.8f, align = android.graphics.Paint.Align.LEFT, bold = true)
    drawLine(accent.a(0.3f), pt(px + 8f, hdr, s), pt(px + pw - 8f, hdr, s), strokeWidth = 1.4f * s)
    // scan band
    val scanY = hdr + ((t * 44f) % (ph - (hdr - py) + rowh)) - rowh / 2f
    drawRect(accent.a(0.1f), topLeft = pt(px + 2f, scanY - rowh / 2f, s), size = Size((pw - 4f) * s, rowh * s))
    drawLine(accent.a(0.7f), pt(px + 2f, scanY + rowh / 2f, s), pt(px + pw - 2f, scanY + rowh / 2f, s), strokeWidth = 1.5f * s)
    // rows (clipped to the body)
    val clipH = ph - (hdr - py)
    clipRect(left = px * s, top = hdr * s, right = (px + pw) * s, bottom = (hdr + clipH) * s) {
        rows.forEachIndexed { i, r ->
            val y = hdr + 14f + i * rowh
            val near = abs(y - scanY) < rowh / 2f
            val lit = near || r.flag
            // status dot
            drawCircle(accent.a(if (r.flag) 1f else 0.4f), (if (r.flag) 3f else 2.2f) * s, pt(px + 16f, y, s))
            // id
            loaderText(accent, r.id, px + 28f, y, 12f, s, alpha = if (lit) 0.95f else 0.5f, align = android.graphics.Paint.Align.LEFT)
            // signal bars
            for (b in 0 until 4) {
                val al = if (b < r.sig) (if (lit) 0.9f else 0.5f) else 0.15f
                drawRect(accent.a(al), topLeft = pt(px + 150f + b * 7f, y + 2f - b * 2f, s), size = Size(5f * s, (4f + b * 2f) * s))
            }
            // flagged target marker (pulsing crosshair)
            if (r.flag) {
                val pl = 0.5f + 0.5f * sin(t * 4f + i)
                val al = 0.4f + 0.5f * pl
                val mx = px + pw - 18f
                drawCircle(accent.a(al), (6f + pl * 2f) * s, pt(mx, y, s), style = Stroke(1.4f * s))
                drawLine(accent.a(al), pt(mx - 9f, y, s), pt(mx - 4f, y, s), strokeWidth = 1.4f * s)
                drawLine(accent.a(al), pt(mx + 4f, y, s), pt(mx + 9f, y, s), strokeWidth = 1.4f * s)
                drawLine(accent.a(al), pt(mx, y - 9f, s), pt(mx, y - 4f, s), strokeWidth = 1.4f * s)
                drawLine(accent.a(al), pt(mx, y + 4f, s), pt(mx, y + 9f, s), strokeWidth = 1.4f * s)
            }
        }
    }
}

// ---------------- WEATHER : cycling sun / cloud / rain / wind vignette ----------------
private fun ramp(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
private fun pulse(t: Float, a: Float, b: Float, c: Float, d: Float) = minOf(ramp(t, a, b), 1f - ramp(t, c, d))
private fun lerpf(a: Float, b: Float, t: Float) = a + (b - a) * t

private fun cloudPath(ccx: Float, ccy: Float, s: Float): Path = Path().apply {
    for (lobe in listOf(
        floatArrayOf(-40f, -6f, 30f), floatArrayOf(-6f, -22f, 37f),
        floatArrayOf(34f, -8f, 28f), floatArrayOf(8f, 4f, 32f),
    )) {
        val a = lobe[0]; val b = lobe[1]; val r = lobe[2]
        addOval(Rect((ccx + a - r) * s, (ccy + b - r) * s, (ccx + a + r) * s, (ccy + b + r) * s))
    }
    addRect(Rect((ccx - 48f) * s, (ccy - 2f) * s, (ccx + 48f) * s, (ccy + 20f) * s))
}

fun DrawScope.drawLoader_weather(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 205f
    val phase = (t % 3f) / 3f
    // drops (fixed-seed stand-in for the Math.random() setup)
    val rnd = ArtRnd(23)
    data class Drop(val dx: Float, val off: Float, val sp: Float, val len: Float)
    val drops = List(20) { Drop(-60f + rnd.next() * 120f, rnd.next(), 0.55f + rnd.next() * 0.4f, 7f + rnd.next() * 7f) }

    val cloudA = pulse(phase, 0.20f, 0.32f, 0.70f, 0.84f)
    val cloudX = when {
        phase < 0.2f -> cx - 250f
        phase < 0.4f -> lerpf(cx - 250f, cx, ramp(phase, 0.2f, 0.4f))
        phase < 0.66f -> cx
        phase < 0.86f -> lerpf(cx, cx + 280f, ramp(phase, 0.66f, 0.86f))
        else -> cx - 250f
    }
    val rainA = pulse(phase, 0.42f, 0.52f, 0.66f, 0.76f)
    val windA = pulse(phase, 0.64f, 0.72f, 0.82f, 0.90f)
    val sunA = 1f - cloudA * (1f - abs(cloudX - cx) / 120f).coerceAtLeast(0f)

    // sun
    val sx = cx; val sy = cy - 26f
    if (sunA > 0.01f) {
        for (k in 0 until 12) {
            val a = t * 0.6f + k * (PI.toFloat() / 6f)
            val rr = 34f + 3f * sin(t * 2f + k)
            drawLine(
                accent.a(0.85f * sunA),
                pt(sx + cos(a) * 25f, sy + sin(a) * 25f, s),
                pt(sx + cos(a) * rr, sy + sin(a) * rr, s),
                strokeWidth = 2.4f * s,
            )
        }
        drawCircle(accent.a(0.32f * sunA), 19f * s, pt(sx, sy, s))
        drawCircle(accent.a(0.9f * sunA), 19f * s, pt(sx, sy, s), style = Stroke(2.4f * s))
    }
    // rain (under cloud)
    if (rainA > 0.01f) {
        val base = cy + 20f; val span = 120f
        for (d in drops) {
            val y = ((t * d.sp + d.off) % 1f) * span
            val al = (y / 18f).coerceAtMost(1f) * (1f - y / span)
            drawLine(
                accent.a((0.3f + 0.5f * al) * rainA),
                pt(cloudX + d.dx, base + y, s),
                pt(cloudX + d.dx - 3f, base + y + d.len, s),
                strokeWidth = 2f * s,
            )
        }
    }
    // cloud (single uniform fill)
    if (cloudA > 0.01f) {
        drawPath(cloudPath(cloudX, cy - 14f, s), accent.a(0.8f * cloudA))
    }
    // wind gusts blowing across
    if (windA > 0.01f) {
        for (i in 0 until 4) {
            val ph = ((t * 1.3f) + i * 0.27f) % 1f
            val gx = lerpf(cx - 130f, cx + 180f, ph)
            val gy = cy - 40f + i * 18f
            val al = sin(ph * PI.toFloat()) * windA
            val gust = Path().apply {
                moveTo((gx - 40f) * s, gy * s)
                quadraticBezierTo(gx * s, (gy - 6f) * s, (gx + 34f) * s, gy * s)
                quadraticBezierTo((gx + 46f) * s, (gy + 5f) * s, (gx + 34f) * s, (gy + 9f) * s)
            }
            drawPath(gust, accent.a(0.7f * al), style = Stroke(2.2f * s, cap = StrokeCap.Round))
        }
    }
}

// ---------------- WIFI : expanding scan rings revealing roaming access points ----------------
private fun DrawScope.wifiFan(accent: Color, fx: Float, fy: Float, s2: Float, al: Float, s: Float) {
    for (k in 1..3) {
        val rad = s2 * 0.5f * k
        drawArc(
            accent.a(al), deg(-2.2f), deg(-0.94f - (-2.2f)), false,
            topLeft = pt(fx - rad, fy + s2 * 0.7f - rad, s),
            size = Size(2 * rad * s, 2 * rad * s), style = Stroke(1.4f * s),
        )
    }
    drawCircle(accent.a(al), 1.5f * s, pt(fx, fy + s2 * 0.7f, s))
}

fun DrawScope.drawLoader_wifi(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 196f; val r = 120f
    val rnd = ArtRnd(6)
    data class Ap(val a: Float, val d: Float, val sig: Int)
    val aps = List(12) { Ap(rnd.next() * TAU, 0.22f + rnd.next() * 0.74f, 1 + (rnd.next() * 3f).toInt()) }
    val p = (t * 0.5f) % 1f; val ringR = p * r
    // scan rings
    for (k in 0 until 2) {
        val pp = (p + k * 0.5f) % 1f
        drawCircle(accent.a((1f - pp) * 0.4f), pp * r * s, pt(cx, cy, s), style = Stroke(2f * s))
    }
    // static range rings
    for (k in 1..3) drawCircle(accent.a(0.06f), r * k / 3f * s, pt(cx, cy, s), style = Stroke(2f * s))
    // found APs
    var found = 0
    for (ap in aps) {
        val apr = ap.d * r
        val isf = ringR >= apr
        if (isf) found++
        val px = cx + cos(ap.a) * apr; val py = cy + sin(ap.a) * apr - 6f
        val age = ((ringR - apr) / 18f).coerceAtMost(1f)
        val al = if (isf) 0.4f + 0.5f * age else 0f
        if (al <= 0f) continue
        wifiFan(accent, px, py, 7f, al, s)
        // signal bars
        for (b in 0 until 3) {
            drawRect(accent.a(al * (if (b < ap.sig) 0.9f else 0.2f)), topLeft = pt(px + 8f + b * 4f, py + 6f - b * 2f, s), size = Size(3f * s, (4f + b * 2f) * s))
        }
        // just-found ping
        if (ringR - apr < 12f && ringR >= apr) {
            drawCircle(accent.a((1f - (ringR - apr) / 12f) * 0.6f), (6f + (ringR - apr)) * s, pt(px, py + 4f, s), style = Stroke(1.6f * s))
        }
    }
    // central device
    drawRoundRect(
        accent.a(0.9f), topLeft = pt(cx - 7f, cy - 11f, s), size = Size(14f * s, 22f * s),
        cornerRadius = CornerRadius(3f * s), style = Stroke(2f * s),
    )
    drawRect(accent.a(0.5f), topLeft = pt(cx - 4f, cy - 8f, s), size = Size(8f * s, 13f * s))
    // count
    loaderText(accent, "NETWORKS $found", cx, cy + r + 22f, 13f, s, alpha = 0.8f, bold = true)
}
