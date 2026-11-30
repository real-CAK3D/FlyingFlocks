package com.cak3d.biscuitmesh.ui.loaders

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

/*
 * Batch B3 native ports. Mechanical transcriptions of the 460x460 HTML <canvas> loaders; every
 * coordinate / radius / width / font size is multiplied by the DrawScope scale `s` (= size / 460),
 * and `t` is true elapsed seconds (matching the HTML `T = (now - t0) / 1000`). Follows the style of
 * LoadersCore.kt. Kit helpers (pt, a, deg, TAU, ArtRnd, loaderText, strokePath, ...) share the package.
 */

// ---------------- HOLO-TIMELINE : holographic cone with rising time-rings ----------------
fun DrawScope.drawLoader_holotimeline(accent: Color, t: Float, s: Float) {
    val cx = 230f; val baseY = 320f; val CONE = 170f; val TOPW = 112f; val BASEW = 14f
    val flick = 0.9f + 0.1f * sin(t * 30f)
    val topY = baseY - CONE
    // cone fill
    val cone = Path().apply {
        moveTo((cx - BASEW) * s, baseY * s); lineTo((cx - TOPW) * s, topY * s)
        lineTo((cx + TOPW) * s, topY * s); lineTo((cx + BASEW) * s, baseY * s); close()
    }
    drawPath(cone, accent.a(0.06f * flick))
    // cone edges
    drawLine(accent.a(0.22f), pt(cx - BASEW, baseY, s), pt(cx - TOPW, topY, s), strokeWidth = 1.5f * s)
    drawLine(accent.a(0.22f), pt(cx + BASEW, baseY, s), pt(cx + TOPW, topY, s), strokeWidth = 1.5f * s)
    // holo scanlines clipped to cone (clip approximated by the trapezoid half-width at each y)
    var y = topY
    while (y < baseY) {
        val f = (y - topY) / CONE
        val hw = TOPW + (BASEW - TOPW) * f
        drawLine(accent.a(0.05f), pt(cx - hw, y, s), pt(cx + hw, y, s), strokeWidth = 1.5f * s)
        y += 5f
    }
    // rising rotating time-rings
    val n = 5
    for (i in 0 until n) {
        val p = ((t * 0.22f) + i.toFloat() / n) % 1f
        val ry = baseY - p * CONE
        val rx = BASEW + p * (TOPW - BASEW)
        val ey = rx * 0.26f
        val al = sin(p * PI.toFloat()) * flick
        drawOval(
            accent.a(0.15f + 0.5f * al),
            topLeft = pt(cx - rx, ry - ey, s), size = Size(2 * rx * s, 2 * ey * s),
            style = Stroke(1.5f * s),
        )
        // event marker orbiting on the ring
        val a = t * 1.6f + i * 2.1f
        val mx = cx + cos(a) * rx; val my = ry + sin(a) * ey
        drawCircle(accent.a(0.3f + 0.7f * al), 2.6f * s, pt(mx, my, s))
    }
    // emitter base
    drawOval(accent.a(0.5f), topLeft = pt(cx - 18f, baseY - 5.5f, s), size = Size(36f * s, 11f * s))
    drawOval(accent.a(0.25f), topLeft = pt(cx - 26f, baseY - 8f, s), size = Size(52f * s, 16f * s), style = Stroke(1.5f * s))
    drawCircle(accent.a(flick), 4f * s, pt(cx, baseY - 1f, s))
}

// ---------------- HUNTS (current) : sweeping radar scope with lit blips ----------------
fun DrawScope.drawLoader_hunts_current(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 200f; val R = 110f
    val spin = t * 1.15f
    val blips = listOf(
        floatArrayOf(0.6f, 0.55f), floatArrayOf(2.1f, 0.8f), floatArrayOf(3.5f, 0.4f),
        floatArrayOf(4.8f, 0.68f), floatArrayOf(5.6f, 0.5f),
    )
    drawCircle(accent.a(0.06f), R * s, pt(cx, cy, s))
    for (ring in 1..3) drawCircle(accent.a(0.16f), R * ring / 3f * s, pt(cx, cy, s), style = Stroke(1f * s))
    drawLine(accent.a(0.14f), pt(cx - R, cy, s), pt(cx + R, cy, s), strokeWidth = 1f * s)
    drawLine(accent.a(0.14f), pt(cx, cy - R, s), pt(cx, cy + R, s), strokeWidth = 1f * s)
    // sweep trail
    for (k in 0..20) {
        val a = spin - k * 0.05f
        drawLine(accent.a((1 - k / 20f) * 0.3f), pt(cx, cy, s), pt(cx + cos(a) * R, cy + sin(a) * R, s), strokeWidth = 2f * s)
    }
    // leading edge
    drawLine(accent.a(1f), pt(cx, cy, s), pt(cx + cos(spin) * R, cy + sin(spin) * R, s), strokeWidth = 2.5f * s)
    // blips: fade from last pass
    for (b in blips) {
        val ba = b[0]; val bf = b[1]
        var past = (spin - ba) % TAU
        if (past < 0) past += TAU
        val q = 1 - past / TAU; val lit = q * q * q
        val ox = cx + cos(ba) * R * bf; val oy = cy + sin(ba) * R * bf
        drawCircle(accent.a(0.15f + 0.85f * lit), (2f + 3f * lit) * s, pt(ox, oy, s))
    }
}

// ---------------- LAB BENCH : two beakers pouring liquid back and forth ----------------
private const val LB_BASE_Y = 272f
private const val LB_W = 48f
private const val LB_H = 72f

private fun lbBeakerPath(bx: Float, by: Float, s: Float, close: Boolean): Path {
    val w2 = LB_W / 2f
    return Path().apply {
        moveTo((bx - w2) * s, (by - LB_H) * s)
        lineTo((bx - w2) * s, (by - 9f) * s)
        quadraticBezierTo((bx - w2) * s, by * s, (bx - w2 + 9f) * s, by * s)
        lineTo((bx + w2 - 9f) * s, by * s)
        quadraticBezierTo((bx + w2) * s, by * s, (bx + w2) * s, (by - 9f) * s)
        lineTo((bx + w2) * s, (by - LB_H) * s)
        if (close) close()
    }
}

private fun lbSmooth(a: Float, b: Float, tv: Float): Float {
    val tt = ((tv - a) / (b - a)).coerceIn(0f, 1f)
    return tt * tt * (3f - 2f * tt)
}

private fun lbLip(cxp: Float, oy: Float, tilt: Float, side: Float): Pair<Float, Float> {
    val by = LB_BASE_Y + oy; val dx = side * LB_W / 2f; val dy = -(LB_H - 4f)
    val c = cos(tilt); val sn = sin(tilt)
    return Pair(cxp + dx * c - dy * sn, by + dx * sn + dy * c)
}

private fun DrawScope.lbBeaker(accent: Color, cxp: Float, oy: Float, tilt: Float, fill: Float, t: Float, seed: Float, s: Float) {
    val by = LB_BASE_Y + oy
    rotate(deg(tilt), pt(cxp, by, s)) {
        clipPath(lbBeakerPath(cxp, by, s, close = true)) {
            val lv = by - 9f - (LB_H - 18f) * fill
            // liquid body
            drawRect(accent.a(0.42f), topLeft = pt(cxp - LB_W / 2f - 4f, lv, s), size = Size((LB_W + 8f) * s, (by - lv + 4f) * s))
            // surface wave
            val pts = ArrayList<Offset>()
            for (i in 0..16) {
                val xx = cxp - LB_W / 2f + LB_W * i / 16f
                val yy = lv + sin(i * 0.9f + t * 4f + seed) * 2f
                pts.add(Offset(xx, yy))
            }
            strokePath(accent, s, 2f, 0.85f, pts)
            // rising bubbles
            for (k in 0..3) {
                val bbt = (t * 38f + k * 27f + seed * 20f) % (by - 9f - lv + 1f)
                val byb = by - 9f - bbt
                val bxp = cxp - LB_W / 3f + ((k * 53f) % (LB_W * 0.66f))
                if (byb > lv) drawCircle(accent.a(0.6f), (1.1f + (k % 2)) * s, pt(bxp, byb, s))
            }
        }
        // beaker outline
        drawPath(lbBeakerPath(cxp, by, s, close = false), accent.a(0.9f), style = Stroke(2.2f * s))
        // rim line
        drawLine(accent.a(0.9f), pt(cxp - LB_W / 2f - 4f, by - LB_H, s), pt(cxp + LB_W / 2f + 4f, by - LB_H, s), strokeWidth = 2.2f * s)
        // graduation ticks
        for (i in 1..4) {
            val ty = by - 12f - (LB_H - 20f) * i / 5f
            drawLine(accent.a(0.4f), pt(cxp - LB_W / 2f, ty, s), pt(cxp - LB_W / 2f + 7f, ty, s), strokeWidth = 1f * s)
        }
    }
}

private fun DrawScope.lbPour(accent: Color, lx: Float, ly: Float, ry: Float, t: Float, s: Float) {
    for (k in 0..6) {
        val f = ((t * 1.4f) + k / 7f) % 1f
        val dyp = ly + (ry - ly) * f
        val al = (f * 5f).coerceAtMost(1f) * ((1 - f) * 5f).coerceAtMost(1f)
        val r = 1.7f - f * 0.5f
        drawOval(accent.a(0.85f * al), topLeft = pt(lx - r * 0.8f, dyp - r * 1.5f, s), size = Size(2 * r * 0.8f * s, 2 * r * 1.5f * s))
    }
    drawOval(accent.a(0.7f), topLeft = pt(lx - 1.5f, ly + 3f - 3.5f, s), size = Size(3f * s, 7f * s))
}

fun DrawScope.drawLoader_labbench(accent: Color, t: Float, s: Float) {
    val cx = 230f
    val ax = cx - 48f; val bx = cx + 48f
    // bench surface
    drawLine(accent.a(0.3f), pt(cx - 120f, LB_BASE_Y + 6f, s), pt(cx + 120f, LB_BASE_Y + 6f, s), strokeWidth = 1.5f * s)
    val p = (t / 4f) % 1f
    val pourAB = lbSmooth(0.12f, 0.24f, p) - lbSmooth(0.33f, 0.45f, p)
    val pourBA = lbSmooth(0.62f, 0.74f, p) - lbSmooth(0.83f, 0.95f, p)
    val tiltA = pourAB * 0.72f; val tiltB = -pourBA * 0.72f
    val oxA = 34f * pourAB; val oyA = -54f * pourAB; val oxB = -34f * pourBA; val oyB = -54f * pourBA
    val fillA = 0.7f - 0.34f * (lbSmooth(0.12f, 0.45f, p) - lbSmooth(0.62f, 0.95f, p))
    val fillB = 0.34f + 0.34f * (lbSmooth(0.12f, 0.45f, p) - lbSmooth(0.62f, 0.95f, p))
    val surfB = LB_BASE_Y - 9f - (LB_H - 18f) * fillB
    val surfA = LB_BASE_Y - 9f - (LB_H - 18f) * fillA
    if (pourAB > 0.5f) {
        lbBeaker(accent, bx, 0f, 0f, fillB, t, 1.7f, s)
        val (lx, ly) = lbLip(ax + oxA, oyA, tiltA, 1f)
        lbPour(accent, lx, ly, surfB, t, s)
        lbBeaker(accent, ax + oxA, oyA, tiltA, fillA, t, 0.3f, s)
    } else if (pourBA > 0.5f) {
        lbBeaker(accent, ax, 0f, 0f, fillA, t, 0.3f, s)
        val (lx, ly) = lbLip(bx + oxB, oyB, tiltB, -1f)
        lbPour(accent, lx, ly, surfA, t, s)
        lbBeaker(accent, bx + oxB, oyB, tiltB, fillB, t, 1.7f, s)
    } else {
        lbBeaker(accent, ax, 0f, 0f, fillA, t, 0.3f, s)
        lbBeaker(accent, bx, 0f, 0f, fillB, t, 1.7f, s)
    }
}

// ---------------- DEVICE LEDGER : scrolling table of logged devices ----------------
private fun ledgerHx(idx: Int): String {
    val n = (idx.toLong() * 2654435761L) and 0xffffffffL
    fun h(i: Int): String {
        val v = ((n shr (i * 5)) and 0xffL).toInt()
        return v.toString(16).padStart(2, '0').uppercase()
    }
    return "${h(0)}:${h(1)}:${h(2)}"
}

fun DrawScope.drawLoader_ledger(accent: Color, t: Float, s: Float) {
    val PX = 98f; val PY = 108f; val PW = 264f; val PH = 224f; val ROWH = 26f; val HDR = PY + 26f
    val kinds = arrayOf("WiFi", "BT", "RF", "STA")
    // panel
    drawRect(accent.a(0.06f), topLeft = pt(PX, PY, s), size = Size(PW * s, PH * s))
    drawRect(accent.a(0.35f), topLeft = pt(PX, PY, s), size = Size(PW * s, PH * s), style = Stroke(1.4f * s))
    // header
    loaderText(accent, "ID", PX + 12f, PY + 13f, 11f, s, alpha = 0.8f, align = android.graphics.Paint.Align.LEFT, bold = true)
    loaderText(accent, "TYPE", PX + 108f, PY + 13f, 11f, s, alpha = 0.8f, align = android.graphics.Paint.Align.LEFT, bold = true)
    loaderText(accent, "SIG", PX + 168f, PY + 13f, 11f, s, alpha = 0.8f, align = android.graphics.Paint.Align.LEFT, bold = true)
    loaderText(accent, "#", PX + PW - 12f, PY + 13f, 11f, s, alpha = 0.8f, align = android.graphics.Paint.Align.RIGHT, bold = true)
    drawLine(accent.a(0.3f), pt(PX + 8f, HDR, s), pt(PX + PW - 8f, HDR, s), strokeWidth = 1.4f * s)
    val speed = 26f; val scroll = t * speed; val base = floor(scroll / ROWH).toInt(); val frac = scroll - base * ROWH
    val visible = ceil((PH - (HDR - PY)) / ROWH).toInt() + 1
    // scrolling rows (clipped to the body)
    clipRect(PX * s, HDR * s, (PX + PW) * s, (PY + PH) * s) {
        for (i in 0..visible) {
            val idx = base + (visible - i)
            val y = HDR + 8f + (i * ROWH) - frac + 6f
            if (y < HDR || y > PY + PH) continue
            val newest = i == visible
            val al = if (newest) 1f else 0.6f
            val id = ledgerHx(idx); val kind = kinds[idx % 4]; val sig = -30 - (idx * 37 % 60)
            drawCircle(accent.a(if (newest) 1f else 0.22f), 2.6f * s, pt(PX + 14f, y, s))
            loaderText(accent, id, PX + 26f, y, 12f, s, alpha = al, align = android.graphics.Paint.Align.LEFT)
            loaderText(accent, kind, PX + 108f, y, 12f, s, alpha = al * 0.8f, align = android.graphics.Paint.Align.LEFT)
            loaderText(accent, "${sig}d", PX + 168f, y, 12f, s, alpha = al * 0.8f, align = android.graphics.Paint.Align.LEFT)
            loaderText(accent, "#${1000 + idx}", PX + PW - 12f, y, 12f, s, alpha = al * 0.6f, align = android.graphics.Paint.Align.RIGHT)
            // check tick
            strokePath(accent, s, 1.6f, al, listOf(Offset(PX + PW - 54f, y), Offset(PX + PW - 50f, y + 3f), Offset(PX + PW - 44f, y - 4f)))
            if (newest) drawRect(accent.a(0.12f), topLeft = pt(PX + 2f, y - 11f, s), size = Size((PW - 4f) * s, 22f * s))
        }
    }
    // count footer
    val logged = 1000 + base + ceil((PH - (HDR - PY)) / ROWH).toInt()
    loaderText(accent, "LOGGED $logged", PX + 10f, PY + PH + 14f, 11f, s, alpha = 0.5f, align = android.graphics.Paint.Align.LEFT)
}

// ---------------- LIGHT POLLUTION MAP : city glow blooms on a grid map ----------------
fun DrawScope.drawLoader_lightmap(accent: Color, t: Float, s: Float) {
    val MX = 96f; val MY = 112f; val MW = 268f; val MH = 180f
    // cities: [x, y, radius, intensity, phase]
    val cities = arrayOf(
        floatArrayOf(0.32f, 0.42f, 46f, 1.0f, 0f), floatArrayOf(0.62f, 0.3f, 34f, 0.8f, 1.3f),
        floatArrayOf(0.5f, 0.62f, 40f, 0.9f, 2.4f), floatArrayOf(0.78f, 0.6f, 26f, 0.6f, 3.1f),
        floatArrayOf(0.2f, 0.72f, 24f, 0.55f, 0.7f), floatArrayOf(0.68f, 0.82f, 20f, 0.5f, 4.0f),
        floatArrayOf(0.44f, 0.2f, 18f, 0.45f, 2.0f),
    )
    // frame + grid
    drawRect(accent.a(0.3f), topLeft = pt(MX, MY, s), size = Size(MW * s, MH * s), style = Stroke(1.4f * s))
    var gx = MX
    while (gx <= MX + MW) { drawLine(accent.a(0.06f), pt(gx, MY, s), pt(gx, MY + MH, s), strokeWidth = 1f * s); gx += 30f }
    var gy = MY
    while (gy <= MY + MH) { drawLine(accent.a(0.06f), pt(MX, gy, s), pt(MX + MW, gy, s), strokeWidth = 1f * s); gy += 30f }
    // faint coastline curve
    val coast = Path().apply {
        moveTo(MX * s, (MY + 60f) * s)
        cubicTo((MX + 70f) * s, (MY + 20f) * s, (MX + 150f) * s, (MY + 120f) * s, (MX + MW) * s, (MY + 70f) * s)
    }
    drawPath(coast, accent.a(0.14f), style = Stroke(1.5f * s))
    clipRect(MX * s, MY * s, (MX + MW) * s, (MY + MH) * s) {
        // faint roads linking nearby cities
        for (i in cities.indices) for (j in i + 1 until cities.size) {
            val ci = cities[i]; val cj = cities[j]
            val d = hypot(ci[0] - cj[0], ci[1] - cj[1])
            if (d < 0.33f) drawLine(
                accent.a(0.12f),
                pt(MX + ci[0] * MW, MY + ci[1] * MH, s), pt(MX + cj[0] * MW, MY + cj[1] * MH, s), strokeWidth = 1f * s,
            )
        }
        // glow blooms (radial gradient approximated by stacked translucent discs)
        for (c in cities) {
            val px = MX + c[0] * MW; val py = MY + c[1] * MH
            val br = c[3] * (0.78f + 0.22f * sin(t * 1.8f + c[4]))
            val rad = c[2] * (0.92f + 0.08f * sin(t * 1.8f + c[4]))
            drawCircle(accent.a(0.1f * br), rad * s, pt(px, py, s))
            drawCircle(accent.a(0.22f * br), rad * 0.55f * s, pt(px, py, s))
            drawCircle(accent.a(0.3f * br), rad * 0.3f * s, pt(px, py, s))
            // bright core (HTML '#d8ffe6' approximated with the accent)
            drawCircle(accent.a(0.9f * br), (1.6f + 1.4f * c[3]) * s, pt(px, py, s))
        }
    }
    // legend bar (linear gradient approximated by slices)
    for (seg in 0 until 10) {
        val fx = MX + seg * 7f
        val a = 0.1f + 0.8f * (seg / 9f)
        drawRect(accent.a(a), topLeft = pt(fx, MY + MH + 10f, s), size = Size(7f * s, 6f * s))
    }
    loaderText(accent, "LOW", MX, MY + MH + 24f, 9f, s, alpha = 0.5f, align = android.graphics.Paint.Align.LEFT)
    loaderText(accent, "HIGH", MX + 70f, MY + MH + 24f, 9f, s, alpha = 0.5f, align = android.graphics.Paint.Align.RIGHT)
}

// ---------------- LIVE FEEDS : grid of CCTV tiles, one active ----------------
private class LfTile(val x: Float, val y: Float, val ph: Float, val sp: Float)

fun DrawScope.drawLoader_livefeeds(accent: Color, t: Float, s: Float) {
    val TW = 120f; val TH = 82f; val GAP = 10f; val X0 = 230f - TW - GAP / 2f; val Y0 = 118f
    val rnd = ArtRnd(1)
    val tiles = ArrayList<LfTile>()
    for (r in 0..1) for (c in 0..1) {
        val ph = rnd.next() * 7f
        val sp = 0.3f + rnd.next() * 0.3f
        rnd.next() // subY (unused, consumed to keep the sequence aligned)
        tiles.add(LfTile(X0 + c * (TW + GAP), Y0 + r * (TH + GAP), ph, sp))
    }
    val active = floor(t / 1.6f).toInt() % 4
    tiles.forEachIndexed { i, tl ->
        val on = i == active
        clipRect(tl.x * s, tl.y * s, (tl.x + TW) * s, (tl.y + TH) * s) {
            drawRect(accent.a(0.06f), topLeft = pt(tl.x, tl.y, s), size = Size(TW * s, TH * s))
            // scanlines
            var yy = tl.y
            while (yy < tl.y + TH) { drawLine(accent.a(0.05f), pt(tl.x, yy, s), pt(tl.x + TW, yy, s), strokeWidth = 1f * s); yy += 4f }
            // scan sweep
            val sy = tl.y + ((t * tl.sp * TH * 1.4f + tl.ph * 20f) % (TH + 10f))
            drawRect(accent.a(0.12f), topLeft = pt(tl.x, sy - 6f, s), size = Size(TW * s, 8f * s))
            // subject blip
            val bx = tl.x + 10f + ((t * 18f + tl.ph * 30f) % (TW - 20f))
            val by = tl.y + TH * 0.5f + sin(t * 1.5f + tl.ph) * 12f
            drawCircle(accent.a(0.5f), 3f * s, pt(bx, by, s))
            drawRect(accent.a(0.15f), topLeft = pt(bx - 7f, by - 9f, s), size = Size(14f * s, 18f * s), style = Stroke(1f * s))
        }
        // border
        drawRect(
            accent.a(if (on) 0.95f else 0.4f),
            topLeft = pt(tl.x, tl.y, s), size = Size(TW * s, TH * s), style = Stroke((if (on) 2.4f else 1.5f) * s),
        )
        // REC indicator
        val bl = 0.5f + 0.5f * sin(t * 4f + i)
        drawCircle(accent.a(0.5f + 0.5f * bl), 3f * s, pt(tl.x + 8f, tl.y + 9f, s))
        loaderText(accent, "REC", tl.x + 15f, tl.y + 9f, 8f, s, alpha = 0.7f, align = android.graphics.Paint.Align.LEFT)
        loaderText(accent, "CAM${i + 1}", tl.x + TW - 6f, tl.y + 9f, 8f, s, alpha = 0.5f, align = android.graphics.Paint.Align.RIGHT)
        // timestamp
        loaderText(
            accent, "00:${(floor(t).toInt() % 60).toString().padStart(2, '0')}",
            tl.x + 6f, tl.y + TH - 8f, 8f, s, alpha = 0.5f, align = android.graphics.Paint.Align.LEFT,
        )
        // active corner brackets
        if (on) {
            val b = 10f
            for (sx in 0..1) for (sry in 0..1) {
                val X = tl.x + sx * TW; val Y = tl.y + sry * TH
                val dx = if (sx == 1) -1f else 1f; val dy = if (sry == 1) -1f else 1f
                drawLine(accent.a(0.9f), pt(X, Y, s), pt(X + dx * b, Y, s), strokeWidth = 2f * s)
                drawLine(accent.a(0.9f), pt(X, Y, s), pt(X, Y + dy * b, s), strokeWidth = 2f * s)
            }
        }
    }
}
