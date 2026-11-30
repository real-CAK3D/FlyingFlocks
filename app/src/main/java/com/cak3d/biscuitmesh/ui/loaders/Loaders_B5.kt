package com.cak3d.biscuitmesh.ui.loaders

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Batch B5 native ports (460-space * s). Mechanical transcriptions of the signed-off HTML <canvas>
 * loaders: rogueap, sitesurvey, skyar, skyconditions, spaceevents. The DOM caption rows under each
 * canvas (title / "INITIALIZING" / "LOADING n%") are HTML, not canvas draws, so they are not ported.
 */

// ---------------- ROGUE AP : router + drifting evil-twin ghost + broadcast waves + warning ----------------
private const val RA_CX = 230f
private const val RA_CY = 214f

private fun DrawScope.rogueRouter(accent: Color, ox: Float, oy: Float, al: Float, s: Float) {
    // body
    drawRect(accent.a(al * 0.12f), topLeft = pt(RA_CX - 46f + ox, RA_CY - 4f + oy, s), size = Size(92f * s, 34f * s))
    drawRoundRect(
        accent.a(al), topLeft = pt(RA_CX - 46f + ox, RA_CY - 4f + oy, s), size = Size(92f * s, 34f * s),
        cornerRadius = CornerRadius(6f * s), style = Stroke(2.2f * s),
    )
    // antennas
    drawLine(accent.a(al), pt(RA_CX - 28f + ox, RA_CY - 4f + oy, s), pt(RA_CX - 40f + ox, RA_CY - 40f + oy, s), strokeWidth = 2.4f * s)
    drawLine(accent.a(al), pt(RA_CX + 28f + ox, RA_CY - 4f + oy, s), pt(RA_CX + 40f + ox, RA_CY - 40f + oy, s), strokeWidth = 2.4f * s)
    drawCircle(accent.a(al), 3f * s, pt(RA_CX - 40f + ox, RA_CY - 43f + oy, s))
    drawCircle(accent.a(al), 3f * s, pt(RA_CX + 40f + ox, RA_CY - 43f + oy, s))
    // LEDs
    for (i in 0 until 4) drawCircle(accent.a(al * 0.8f), 2.2f * s, pt(RA_CX - 30f + i * 10f + ox, RA_CY + 13f + oy, s))
}

fun DrawScope.drawLoader_rogueap(accent: Color, t: Float, s: Float) {
    val cx = RA_CX; val cy = RA_CY
    // ghost clone (evil twin) behind, drifting + pulsing
    val g = 0.12f + 0.14f * (0.5f + 0.5f * sin(t * 1.6f))
    rogueRouter(accent, 10f + sin(t) * 2f, 10f, g, s)
    // broadcast waves from between antennas
    val pulse = (t * 1.1f) % 1f
    for (k in 0 until 3) {
        val p = (pulse + k / 3f) % 1f; val rad = 10f + p * 58f
        drawArc(
            accent.a((1 - p) * 0.55f), deg(-2.5f), deg(-0.64f - (-2.5f)), false,
            topLeft = pt(cx - rad, cy - 6f - rad, s), size = Size(2 * rad * s, 2 * rad * s), style = Stroke(2f * s),
        )
    }
    // main router
    rogueRouter(accent, 0f, 0f, 0.95f, s)
    // warning triangle (blinking)
    val bl = 0.5f + 0.5f * sin(t * 5f)
    val wx = cx + 60f; val wy = cy - 30f; val tri = 15f
    val wa = 0.3f + 0.6f * bl
    val triPath = Path().apply {
        moveTo(wx * s, (wy - tri) * s)
        lineTo((wx + tri * 0.9f) * s, (wy + tri * 0.7f) * s)
        lineTo((wx - tri * 0.9f) * s, (wy + tri * 0.7f) * s)
        close()
    }
    drawPath(triPath, accent.a(wa * 0.18f))
    drawPath(triPath, accent.a(wa), style = Stroke(2.2f * s))
    drawLine(accent.a(wa), pt(wx, wy - tri * 0.3f, s), pt(wx, wy + tri * 0.25f, s), strokeWidth = 2.4f * s)
    drawCircle(accent.a(wa), 1.5f * s, pt(wx, wy + tri * 0.5f, s))
}

// ---------------- SITE SURVEY : LIDAR raycast point-cloud sweep of an irregular room ----------------
fun DrawScope.drawLoader_sitesurvey(accent: Color, t: Float, s: Float) {
    val cx = 224f; val cy = 196f
    // room walls (absolute coords)
    val wallsRel = arrayOf(
        floatArrayOf(-112f, -72f, 112f, -72f), floatArrayOf(112f, -72f, 112f, 18f), floatArrayOf(112f, 18f, 42f, 18f),
        floatArrayOf(42f, 18f, 42f, 82f), floatArrayOf(42f, 82f, -112f, 82f), floatArrayOf(-112f, 82f, -112f, -72f),
        floatArrayOf(-60f, -40f, -20f, -40f), floatArrayOf(-20f, -40f, -20f, -10f), floatArrayOf(-20f, -10f, -60f, -10f),
        floatArrayOf(-60f, -10f, -60f, -40f),
    )
    val walls = wallsRel.map { floatArrayOf(cx + it[0], cy + it[1], cx + it[2], cy + it[3]) }
    val n = 280
    val rnd = ArtRnd(3)
    val hits = Array(n) { i ->
        val a = i.toFloat() / n * TAU; val dx = cos(a); val dy = sin(a)
        var best = 1e9f; var hx = cx + dx * 200f; var hy = cy + dy * 200f
        for (w in walls) {
            val ex = w[2] - w[0]; val ey = w[3] - w[1]; val den = dx * ey - dy * ex
            if (abs(den) < 1e-6f) continue
            val diffx = w[0] - cx; val diffy = w[1] - cy
            val tt = (diffx * ey - diffy * ex) / den; val u = (diffx * dy - diffy * dx) / den
            if (tt > 2f && u >= 0f && u <= 1f && tt < best) { best = tt; hx = cx + dx * tt; hy = cy + dy * tt }
        }
        floatArrayOf(hx + (rnd.next() - 0.5f) * 2.5f, hy + (rnd.next() - 0.5f) * 2.5f, a)
    }
    // range rings
    for (k in 1..3) drawCircle(accent.a(0.06f), 40f * k * s, pt(cx, cy, s), style = Stroke(s))
    val rot = t / 2.6f; val cur = (rot % 1f) * n; val beamA = (cur / n) * TAU
    // accumulated point cloud for this scan pass
    run {
        var i = 0
        while (i < cur) {
            val h = hits[i]; val age = (cur - i) / n
            drawCircle(accent.a(0.3f + 0.6f * (1 - age)), 1.4f * s, pt(h[0], h[1], s))
            i++
        }
    }
    // connect recent points (surface forming)
    run {
        val path = Path(); var started = false; var i = 0
        while (i < cur) {
            val h = hits[i]
            if (i == 0) { path.moveTo(h[0] * s, h[1] * s); started = true } else {
                val pr = hits[i - 1]
                if (hypot(h[0] - pr[0], h[1] - pr[1]) < 34f) path.lineTo(h[0] * s, h[1] * s)
                else path.moveTo(h[0] * s, h[1] * s)
            }
            i++
        }
        if (started) drawPath(path, accent.a(0.25f), style = Stroke(s))
    }
    // beam line
    val tip = hits[floor(cur).toInt() % n]
    drawLine(accent.a(0.5f), pt(cx, cy, s), pt(tip[0], tip[1], s), strokeWidth = 2f * s)
    // beam cone (approximated wedge)
    val cone = Path().apply {
        moveTo(cx * s, cy * s)
        val steps = 10
        for (i in 0..steps) { val ang = (beamA - 0.14f) + (0.16f) * i / steps; lineTo((cx + cos(ang) * 180f) * s, (cy + sin(ang) * 180f) * s) }
        close()
    }
    drawPath(cone, accent.a(0.1f))
    // scanner
    drawCircle(accent.a(1f), 4f * s, pt(cx, cy, s))
    drawCircle(accent.a(0.4f), 7f * s, pt(cx, cy, s), style = Stroke(1.4f * s))
    // readout
    val pts = floor(cur).toInt()
    loaderText(accent, "LIDAR · $pts pts", cx - 110f, cy + 110f, 10f, s, alpha = 0.6f, align = android.graphics.Paint.Align.LEFT)
    loaderText(accent, "${((cur / n) * 100f).roundToInt()}% MAPPED", cx + 112f, cy + 110f, 10f, s, alpha = 0.6f, align = android.graphics.Paint.Align.RIGHT)
}

// ---------------- SKY AR : alt-az dome, drifting stars, progressively-drawn constellation ----------------
private val SKYAR_CON = arrayOf(
    floatArrayOf(-62f, -18f), floatArrayOf(-34f, -36f), floatArrayOf(-4f, -24f), floatArrayOf(22f, -40f),
    floatArrayOf(44f, -14f), floatArrayOf(20f, 10f), floatArrayOf(-14f, -2f),
)

fun DrawScope.drawLoader_skyar(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 225f; val r = 130f
    val rnd = ArtRnd(17)
    // stars: bx, by, r, tw
    val stars = Array(40) {
        val a = rnd.next() * 7f; val rr = rnd.next() * r
        floatArrayOf(cos(a) * rr, sin(a) * rr, 0.5f + rnd.next() * 1.7f, rnd.next() * 7f)
    }
    val panx = sin(t * 0.18f) * 14f; val pany = -((t * 5f) % 40f) + 10f
    val clip = Path().apply { addOval(Rect(pt(cx - (r - 4f), cy - (r - 4f), s), Size(2 * (r - 4f) * s, 2 * (r - 4f) * s))) }
    clipPath(clip) {
        // alt-az grid
        val zx = cx; val zy = cy - 150f
        for (k in 1..5) {
            val rad = 70f + k * 44f
            drawArc(
                accent.a(0.06f), deg((PI * 0.2f).toFloat()), deg((PI * 0.6f).toFloat()), false,
                topLeft = pt(zx - rad, zy - rad, s), size = Size(2 * rad * s, 2 * rad * s), style = Stroke(s),
            )
        }
        for (k in -3..3) {
            val a = (PI / 2f + k * 0.22f).toFloat()
            drawLine(accent.a(0.05f), pt(zx, zy, s), pt(zx + cos(a) * 320f, zy + sin(a) * 320f, s), strokeWidth = s)
        }
        // drifting stars
        for (st in stars) {
            var sx = cx + st[0] + panx; var sy = cy + st[1] + pany
            if (sy > cy + r) sy -= 2 * r
            drawCircle(accent.a(0.3f + 0.4f * abs(sin(t * 2f + st[3]))), st[2] * s, pt(sx, sy, s))
        }
        // constellation: progressively connect
        val cyc = (t * 0.2f) % 1f; val nn = SKYAR_CON.size; val segF = kotlin.math.min(nn - 1f, cyc * (nn + 1))
        val cp = SKYAR_CON.map { floatArrayOf(cx + it[0] + panx, cy + it[1]) }
        for (i in 0 until nn - 1) {
            val f = max(0f, kotlin.math.min(1f, segF - i)); if (f <= 0f) break
            drawLine(
                accent.a(0.7f), pt(cp[i][0], cp[i][1], s),
                pt(cp[i][0] + (cp[i + 1][0] - cp[i][0]) * f, cp[i][1] + (cp[i + 1][1] - cp[i][1]) * f, s),
                strokeWidth = 1.6f * s,
            )
        }
        for (i in 0 until nn) {
            val on = i <= segF + 0.5f
            drawCircle(accent.a(if (on) 1f else 0.4f), (if (on) 2.6f else 1.8f) * s, pt(cp[i][0], cp[i][1], s))
            if (on) drawCircle(accent.a(0.3f), 6f * s, pt(cp[i][0], cp[i][1], s), style = Stroke(s))
        }
    }
    // scope rim + compass ticks
    drawCircle(accent.a(0.3f), r * s, pt(cx, cy, s), style = Stroke(2f * s))
    for (i in 0 until 24) {
        val a = (i * PI / 12f).toFloat(); val inset = if (i % 6 == 0) 8f else 4f
        drawLine(
            accent.a(0.5f), pt(cx + cos(a) * r, cy + sin(a) * r, s),
            pt(cx + cos(a) * (r - inset), cy + sin(a) * (r - inset), s), strokeWidth = s,
        )
    }
}

// ---------------- SKY CONDITIONS : all-sky dome, twinkling stars, moon, drifting clouds ----------------
private val SC_PUFFS = arrayOf(
    floatArrayOf(-26f, 2f, 15f), floatArrayOf(-6f, -7f, 19f), floatArrayOf(14f, -1f, 15f), floatArrayOf(30f, 4f, 13f),
)

private fun DrawScope.scCloud(accent: Color, ccx: Float, ccy: Float, cs: Float, al: Float, s: Float) {
    for (p in SC_PUFFS) drawCircle(accent.a(al), p[2] * cs * s, pt(ccx + p[0] * cs, ccy + p[1] * cs, s))
    drawRect(accent.a(al), topLeft = pt(ccx - 30f * cs, ccy + 2f * cs, s), size = Size(60f * cs * s, 9f * cs * s))
}

fun DrawScope.drawLoader_skyconditions(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 196f; val r = 122f
    val rnd = ArtRnd(29)
    // stars: x, y, size, tw
    val stars = Array(60) {
        val a = rnd.next() * 7f; val rr = sqrt(rnd.next()) * r * 0.96f
        floatArrayOf(cos(a) * rr, sin(a) * rr, 0.5f + rnd.next() * 1.7f, rnd.next() * 7f)
    }
    // clouds: y, sp, off, scale
    val clouds = Array(4) {
        floatArrayOf(-r * 0.6f + rnd.next() * r * 1.2f, 10f + rnd.next() * 14f, rnd.next() * 460f, 0.8f + rnd.next() * 0.7f)
    }
    // dome rim
    drawCircle(accent.a(0.35f), r * s, pt(cx, cy, s), style = Stroke(2.4f * s))
    val clip = Path().apply { addOval(Rect(pt(cx - (r - 2f), cy - (r - 2f), s), Size(2 * (r - 2f) * s, 2 * (r - 2f) * s))) }
    clipPath(clip) {
        // alt-az grid
        for (k in 1 until 4) drawCircle(accent.a(0.07f), r * k / 4f * s, pt(cx, cy, s), style = Stroke(s))
        for (k in 0 until 8) {
            val a = (k * PI / 4f).toFloat()
            drawLine(accent.a(0.07f), pt(cx, cy, s), pt(cx + cos(a) * r, cy + sin(a) * r, s), strokeWidth = s)
        }
        // stars
        for (st in stars) drawCircle(accent.a(0.25f + 0.45f * abs(sin(t * 2f + st[3]))), st[2] * s, pt(cx + st[0], cy + st[1], s))
        // moon (accent disc + dark cutout)
        drawCircle(accent.a(0.85f), 16f * s, pt(cx + 52f, cy - 54f, s))
        drawCircle(Color(0xFF05140C), 14f * s, pt(cx + 44f, cy - 56f, s))
        // drifting clouds
        for (c in clouds) {
            val px = ((c[2] + t * c[1]) % (2 * r + 120f)) - 60f - r + cx
            scCloud(accent, px, cy + c[0], c[3], 0.13f, s)
        }
    }
    // cardinal labels
    loaderText(accent, "N", cx, cy - r - 10f, 12f, s, alpha = 0.7f, bold = true)
    loaderText(accent, "S", cx, cy + r + 11f, 12f, s, alpha = 0.7f, bold = true)
    loaderText(accent, "E", cx - r - 11f, cy, 12f, s, alpha = 0.7f, bold = true)
    loaderText(accent, "W", cx + r + 11f, cy, 12f, s, alpha = 0.7f, bold = true)
    // overlay readout
    val cloudPct = 22 + (8f * sin(t * 0.4f)).roundToInt()
    loaderText(accent, "ALL-SKY · CLOUD $cloudPct%", cx - r + 4f, cy + r - 8f, 9f, s, alpha = 0.5f, align = android.graphics.Paint.Align.LEFT)
}

// ---------------- SPACE EVENTS : floating/flaring star field + ringed planet ----------------
private fun wrapF(v: Float, min: Float, span: Float): Float {
    var r = (v - min) % span; if (r < 0f) r += span; return min + r
}

fun DrawScope.drawLoader_spaceevents(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 225f
    val xmin = 66f; val ymin = 78f; val fw = 328f; val fh = 294f
    val rnd = ArtRnd(53)
    // x, y, r, tw, vx, vy, w, p, fl
    val stars = Array(60) {
        floatArrayOf(
            xmin + rnd.next() * fw, ymin + rnd.next() * fh, 0.5f + rnd.next() * 1.7f, rnd.next() * 7f,
            (rnd.next() - 0.5f) * 9f, (rnd.next() - 0.5f) * 9f, 0.3f + rnd.next() * 0.6f, rnd.next() * 7f, rnd.next(),
        )
    }
    val pr = 24f
    val pcx = cx + 66f + sin(t * 0.3f) * 9f; val pcy = cy + 62f + cos(t * 0.24f) * 7f
    // drifting, floating stars
    for (st in stars) {
        val tw = 0.3f + 0.5f * abs(sin(t * 1.6f + st[3]))
        val sx = wrapF(st[0] + st[4] * t + sin(t * st[6] + st[7]) * 5f, xmin, fw)
        val sy = wrapF(st[1] + st[5] * t + cos(t * st[6] + st[7]) * 5f, ymin, fh)
        val fp = (t * 0.08f + st[8]) % 1f; val flare = if (fp < 0.05f) (1f - fp / 0.05f) else 0f
        drawCircle(accent.a(tw), (st[2] + flare * 2f) * s, pt(sx, sy, s))
        if (flare > 0.1f) {
            drawCircle(accent.a(flare * 0.6f), (4f + (1 - flare) * 14f) * s, pt(sx, sy, s), style = Stroke(1.2f * s))
            drawLine(accent.a(flare), pt(sx - 6f, sy, s), pt(sx + 6f, sy, s), strokeWidth = s)
            drawLine(accent.a(flare), pt(sx, sy - 6f, s), pt(sx, sy + 6f, s), strokeWidth = s)
        }
    }
    // ringed planet
    drawCircle(accent.a(0.5f), pr * s, pt(pcx, pcy, s), style = Stroke(1.5f * s))
    drawCircle(accent.a(0.12f), pr * s, pt(pcx, pcy, s))
    for (k in 1..3) {
        val yy = pcy - pr * 0.4f + k * pr * 0.3f
        val half = sqrt(max(0f, pr * pr - (yy - pcy) * (yy - pcy)))
        drawLine(accent.a(0.2f), pt(pcx - half, yy, s), pt(pcx + half, yy, s), strokeWidth = s)
    }
    rotate(deg(-0.45f), Offset(pcx * s, pcy * s)) {
        drawOval(
            accent.a(0.7f), topLeft = pt(pcx - pr * 1.8f, pcy - pr * 0.5f, s),
            size = Size(2 * pr * 1.8f * s, 2 * pr * 0.5f * s), style = Stroke(2f * s),
        )
    }
}
