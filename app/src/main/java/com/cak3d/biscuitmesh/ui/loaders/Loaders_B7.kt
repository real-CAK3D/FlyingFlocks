package com.cak3d.biscuitmesh.ui.loaders

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * Batch B7 ports. Near-mechanical transcriptions of the HTML <canvas> loaders, all in 460-space * s,
 * matching LoadersCore.kt's style: a scrolling perspective terrain mesh, an inflating flat-bottomed
 * tire with a gauge, a breadcrumb tracker-sighting trail, a drawn-out road-trip route, and a sky-dome
 * of predicted satellite passes. `t` = true elapsed seconds (the HTML's T / dt).
 */

private const val PIf = PI.toFloat()

/** Dashed polyline over 460-space points (approximates canvas setLineDash). */
private fun DrawScope.dashPolyline(accent: Color, s: Float, w: Float, alpha: Float, on: Float, off: Float, pts: List<Offset>) {
    if (pts.size < 2) return
    val path = Path().apply {
        moveTo(pts[0].x * s, pts[0].y * s)
        for (i in 1 until pts.size) lineTo(pts[i].x * s, pts[i].y * s)
    }
    drawPath(path, accent.a(alpha), style = Stroke(width = w * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(on * s, off * s), 0f)))
}

// ---------------- 3D TERRAIN : scrolling perspective wireframe mesh ----------------
fun DrawScope.drawLoader_terrain3d(accent: Color, t: Float, s: Float) {
    val cx = 230f; val rows = 13; val cols = 14; val hor = 150f
    val scroll = t * 1.4f
    // pts[j][i] = [sx, sy, d]
    val pts = Array(rows + 1) { j ->
        val d = (rows - j).toFloat()
        val persp = 150f / (d + 2.1f)
        Array(cols + 1) { i ->
            val wx = i - cols / 2f
            val h = 0.55f * sin(wx * 0.7f + (j + scroll) * 0.6f) * cos((j + scroll) * 0.32f + wx * 0.18f) +
                0.2f * sin(wx * 1.3f - (j + scroll) * 0.4f)
            val sx = cx + wx * persp * 0.28f
            val sy = hor + persp * 1.15f - h * persp * 1.1f
            floatArrayOf(sx, sy, d)
        }
    }
    for (j in 0..rows) for (i in 0..cols) {
        val p = pts[j][i]; val d = p[2]
        val al = max(0.05f, 0.85f - d * 0.065f)
        if (i < cols) {
            val q = pts[j][i + 1]
            drawLine(accent.a(al), pt(p[0], p[1], s), pt(q[0], q[1], s), strokeWidth = 1f * s)
        }
        if (j < rows) {
            val q = pts[j + 1][i]
            drawLine(accent.a(al * 0.8f), pt(p[0], p[1], s), pt(q[0], q[1], s), strokeWidth = 1f * s)
        }
    }
    // horizon glow line
    drawLine(accent.a(0.3f), pt(cx - 130f, hor, s), pt(cx + 130f, hor, s), strokeWidth = 1.5f * s)
}

// ---------------- TIRE PRESSURE : flat-bottomed tire inflating + gauge dial ----------------
private fun ss(a: Float, b: Float, tt: Float): Float {
    val t = ((tt - a) / (b - a)).coerceIn(0f, 1f)
    return t * t * (3 - 2 * t)
}

fun DrawScope.drawLoader_tirepressure(accent: Color, t: Float, s: Float) {
    val cx = 214f; val cy = 196f; val rrim = 38f; val ro = 58f
    val cyc = (t / 3.4f) % 1f
    val f = ss(0.08f, 0.82f, cyc)
    val flat = (1 - f) * 16f
    val contactY = cy + ro
    val tcy = cy + flat
    // flat-bottomed tire outline (ground fixed, tire rises as it fills)
    val outer = ArrayList<Offset>(); val clamped = ArrayList<Boolean>()
    for (k in 0..80) {
        val a = k / 80f * TAU
        var px = cx + cos(a) * ro; var py = tcy + sin(a) * ro
        val cl = py > contactY
        if (cl) py = contactY
        outer.add(Offset(px, py)); clamped.add(cl)
    }
    // hose from pump to valve
    val noz0 = cx + 76f; val noz1 = cy + 120f
    val hose = Path().apply {
        moveTo(cx * s, (tcy + rrim + 3f) * s)
        cubicTo((cx + 6f) * s, (contactY + 36f) * s, (cx + 76f) * s, (cy + 74f) * s, noz0 * s, noz1 * s)
    }
    drawPath(hose, accent.a(0.5f), style = Stroke(3f * s))
    drawRoundRect(accent.a(0.8f), topLeft = pt(noz0 - 6f, noz1 - 2f, s), size = Size(26f * s, 12f * s), cornerRadius = CornerRadius(3f * s), style = Stroke(2f * s))
    // tire fill ring (outer outline minus rim hole, even-odd)
    val ring = Path().apply {
        moveTo(outer[0].x * s, outer[0].y * s)
        for (p in outer) lineTo(p.x * s, p.y * s)
        close()
        addOval(Rect((cx - (rrim + 3f)) * s, (tcy - (rrim + 3f)) * s, (cx + (rrim + 3f)) * s, (tcy + (rrim + 3f)) * s))
        fillType = PathFillType.EvenOdd
    }
    drawPath(ring, accent.a(0.16f))
    // outer outline stroke
    val outline = Path().apply {
        moveTo(outer[0].x * s, outer[0].y * s)
        for (p in outer) lineTo(p.x * s, p.y * s)
        close()
    }
    drawPath(outline, accent.a(0.9f), style = Stroke(2.4f * s))
    // tread blocks (skip flat contact)
    var k = 0
    while (k < 80) {
        if (!clamped[k]) {
            val a = k / 80f * TAU
            drawLine(accent.a(0.5f), pt(cx + cos(a) * ro, tcy + sin(a) * ro, s), pt(cx + cos(a) * (ro - 7f), tcy + sin(a) * (ro - 7f), s), strokeWidth = 2f * s)
        }
        k += 2
    }
    // rim + hub + bolts
    drawCircle(accent.a(0.9f), rrim * s, pt(cx, tcy, s), style = Stroke(2.2f * s))
    drawCircle(accent.a(0.3f), 12f * s, pt(cx, tcy, s), style = Stroke(1f * s))
    for (b in 0 until 5) {
        val a = -1.5708f + b * TAU / 5f
        drawCircle(accent.a(0.7f), 3f * s, pt(cx + cos(a) * 22f, tcy + sin(a) * 22f, s))
    }
    drawCircle(accent.a(0.7f), 3.5f * s, pt(cx, tcy, s))
    // valve stem
    drawLine(accent.a(0.9f), pt(cx, tcy + rrim + 1f, s), pt(cx, contactY + 2f, s), strokeWidth = 3f * s)
    // ground line (fixed)
    drawLine(accent.a(0.3f), pt(cx - ro - 10f, contactY + 2f, s), pt(cx + ro + 10f, contactY + 2f, s), strokeWidth = 1.5f * s)
    // gauge dial + PSI (top-right)
    val gx = cx + 118f; val gy = cy - 40f; val gr = 34f
    drawArc(accent.a(0.2f), deg(PIf), deg(PIf), false, topLeft = pt(gx - gr, gy - gr, s), size = Size(2 * gr * s, 2 * gr * s), style = Stroke(3f * s))
    for (i in 0..8) {
        val a = PIf + i / 8f * PIf
        val odd = i % 2 == 1
        val len = if (odd) 5f else 9f
        drawLine(accent.a(if (odd) 0.25f else 0.5f), pt(gx + cos(a) * gr, gy + sin(a) * gr, s), pt(gx + cos(a) * (gr - len), gy + sin(a) * (gr - len), s), strokeWidth = (if (odd) 1f else 2f) * s)
    }
    val na = PIf + f * PIf
    drawLine(accent.a(0.95f), pt(gx, gy, s), pt(gx + cos(na) * (gr - 5f), gy + sin(na) * (gr - 5f), s), strokeWidth = 2.2f * s)
    drawCircle(accent.a(0.95f), 4f * s, pt(gx, gy, s))
    loaderText(accent, (f * 35f).roundToInt().toString(), gx, gy + 22f, 20f, s, alpha = 0.95f, bold = true)
    loaderText(accent, "PSI", gx, gy + 38f, 10f, s, alpha = 0.6f)
}

// ---------------- TRACKER CHECK : breadcrumb trail of BLE tracker sightings ----------------
private fun DrawScope.tcTag(accent: Color, tx: Float, ty: Float, sz: Float, al: Float, s: Float) {
    drawCircle(accent.a(al), sz * s, pt(tx, ty, s), style = Stroke(1.8f * s))
    drawCircle(accent.a(al * 0.15f), sz * s, pt(tx, ty, s))
    drawCircle(accent.a(al), sz * 0.28f * s, pt(tx, ty, s))
}

fun DrawScope.drawLoader_trackercheck(accent: Color, t: Float, s: Float) {
    val cx = 238f; val cy = 190f
    val trail = listOf(
        Offset(cx - 96f, cy + 96f), Offset(cx - 70f, cy + 58f), Offset(cx - 34f, cy + 40f),
        Offset(cx - 2f, cy + 8f), Offset(cx, cy),
    )
    // Reveal one sighting roughly every ~0.22 s, then hold on the full trail. The old
    // (t / 3.4f) % 1f cycle took ~2.7 s to expose the final dot — longer than the loader stays on
    // screen — and then wrapped straight back to the start, so the last sighting (where the tracker
    // catches up to "you") was never reached before the loader dismissed. Clamping instead of
    // wrapping guarantees the whole trail, including that final dot, is reached and stays revealed.
    val seen = (1 + floor(t / 0.22f).toInt()).coerceAtMost(trail.size)
    // path (dotted)
    dashPolyline(accent, s, 1.5f, 0.3f, 2f, 5f, trail)
    // "you" marker at start
    drawCircle(accent.a(0.5f), 3f * s, pt(trail[0].x, trail[0].y, s))
    // sightings revealed over cycle, each one pinging BLE
    val nseen = minOf(seen, trail.size)
    for (i in 1 until nseen) {
        val latest = i == nseen - 1
        val px = trail[i].x; val py = trail[i].y
        val pp = (t * 1.4f + i * 0.25f) % 1f
        val nw = if (latest) 3 else 2
        for (kk in 0 until nw) {
            val p = (pp + kk.toFloat() / nw) % 1f
            drawCircle(
                accent.a((1 - p) * (if (latest) 0.55f else 0.4f)),
                ((if (latest) 12f else 7f) + p * (if (latest) 40f else 22f)) * s,
                pt(px, py, s), style = Stroke((if (latest) 2f else 1.4f) * s),
            )
        }
        tcTag(accent, px, py, if (latest) 13f else 7f, if (latest) 0.95f else 0.5f, s)
        if (!latest) loaderText(accent, "+${i * 2}m", px + 10f, py, 8f, s, alpha = 0.3f, align = android.graphics.Paint.Align.LEFT)
    }
    // following warning (blinks once following confirmed)
    if (seen >= 3) {
        val bl = 0.5f + 0.5f * sin(t * 6f)
        val wy = cy + 96f; val sz = 13f; val wx = cx - 30f
        val warn = Path().apply {
            moveTo(wx * s, (wy - sz) * s); lineTo((wx + sz * 0.9f) * s, (wy + sz * 0.7f) * s)
            lineTo((wx - sz * 0.9f) * s, (wy + sz * 0.7f) * s); close()
        }
        drawPath(warn, accent.a(0.4f + 0.5f * bl), style = Stroke(2f * s))
        drawLine(accent.a(0.4f + 0.5f * bl), pt(wx, wy - sz * 0.3f, s), pt(wx, wy + sz * 0.2f, s), strokeWidth = 2f * s)
        drawCircle(accent.a(0.4f + 0.5f * bl), 1.4f * s, pt(wx, wy + sz * 0.5f, s))
        loaderText(accent, "FOLLOWING", wx + 16f, wy - 4f, 13f, s, alpha = 0.5f + 0.5f * bl, align = android.graphics.Paint.Align.LEFT, bold = true)
        loaderText(accent, "SEEN ${minOf(seen, trail.size) - 1}×", wx + 16f, wy + 12f, 10f, s, alpha = 0.6f, align = android.graphics.Paint.Align.LEFT)
    }
}

// ---------------- TRIP JOURNAL : Catmull-Rom road route drawn out over waypoints ----------------
private fun cr(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val t2 = t * t; val t3 = t2 * t
    return Offset(
        0.5f * (2 * p1.x + (-p0.x + p2.x) * t + (2 * p0.x - 5 * p1.x + 4 * p2.x - p3.x) * t2 + (-p0.x + 3 * p1.x - 3 * p2.x + p3.x) * t3),
        0.5f * (2 * p1.y + (-p0.y + p2.y) * t + (2 * p0.y - 5 * p1.y + 4 * p2.y - p3.y) * t2 + (-p0.y + 3 * p1.y - 3 * p2.y + p3.y) * t3),
    )
}

fun DrawScope.drawLoader_tripjournal(accent: Color, t: Float, s: Float) {
    val wp = arrayOf(
        Offset(112f, 268f), Offset(150f, 206f), Offset(214f, 236f),
        Offset(262f, 172f), Offset(318f, 214f), Offset(352f, 150f),
    )
    // build smooth curved path (Catmull-Rom through waypoints)
    val path = ArrayList<Offset>()
    val ext = ArrayList<Offset>().apply { add(wp[0]); addAll(wp); add(wp[wp.size - 1]) }
    for (i in 1 until ext.size - 2) for (ti in 0 until 18) path.add(cr(ext[i - 1], ext[i], ext[i + 1], ext[i + 2], ti / 18f))
    path.add(wp[wp.size - 1])
    val wpIdx = IntArray(wp.size) { minOf(path.size - 1, it * 18) }
    // organic wobble (perpendicular jitter)
    for (i in 1 until path.size - 1) {
        val dx = path[i + 1].x - path[i - 1].x; val dy = path[i + 1].y - path[i - 1].y
        val l = hypot(dx, dy).let { if (it == 0f) 1f else it }
        val j = sin(i * 0.55f) * 2.4f + sin(i * 0.17f + 2f) * 3.2f + sin(i * 1.31f + 0.5f) * 1.5f
        path[i] = Offset(path[i].x - dy / l * j, path[i].y + dx / l * j)
    }
    // map grid
    var gx = 90f
    while (gx <= 380f) { drawLine(accent.a(0.06f), pt(gx, 120f, s), pt(gx, 300f, s), strokeWidth = 1f * s); gx += 28f }
    var gy = 120f
    while (gy <= 300f) { drawLine(accent.a(0.06f), pt(90f, gy, s), pt(380f, gy, s), strokeWidth = 1f * s); gy += 28f }
    val cyc = (t / 2.3f) % 1f
    val p = (cyc / 0.82f).coerceIn(0f, 1f)
    val head = floor(p * (path.size - 1)).toInt()
    // faint full route
    strokePath(accent, s, 2f, 0.12f, path)
    // drawn portion
    if (head >= 1) strokePath(accent, s, 2.4f, 0.9f, path.subList(0, head + 1))
    // waypoint pins (lit when passed)
    for (i in wp.indices) {
        val w = path[wpIdx[i]]
        val lit = head >= wpIdx[i]
        val rect = Rect((w.x - 6f) * s, (w.y - 8f - 6f) * s, (w.x + 6f) * s, (w.y - 8f + 6f) * s)
        val pin = Path().apply { arcTo(rect, 135f, 270f, true); lineTo(w.x * s, w.y * s); close() }
        drawPath(pin, accent.a(if (lit) 0.95f else 0.3f), style = Stroke(1.8f * s))
        if (lit) drawCircle(accent.a(0.95f), 2.4f * s, pt(w.x, w.y - 8f, s))
        else drawCircle(accent.a(0.3f), 2.4f * s, pt(w.x, w.y - 8f, s), style = Stroke(1.8f * s))
    }
    // moving marker (car dot)
    val m = path[minOf(head, path.size - 1)]
    drawCircle(accent.a(0.3f), 7f * s, pt(m.x, m.y, s))
    drawCircle(accent.a(1f), 3.4f * s, pt(m.x, m.y, s))
    // distance counter
    loaderText(accent, "${(p * 128f).toInt()} mi", 112f, 304f, 15f, s, alpha = 0.8f, align = android.graphics.Paint.Align.LEFT, bold = true)
    loaderText(accent, "TRIP #${1040 + floor(t / 2.3f).toInt()}", 356f, 304f, 10f, s, alpha = 0.5f, align = android.graphics.Paint.Align.RIGHT)
}

// ---------------- VISIBLE PASSES : sky-dome of predicted satellite passes ----------------
private fun bez(p: Array<Offset>, t: Float): Offset {
    val u = 1 - t
    return Offset(
        u * u * p[0].x + 2 * u * t * p[1].x + t * t * p[2].x,
        u * u * p[0].y + 2 * u * t * p[1].y + t * t * p[2].y,
    )
}

fun DrawScope.drawLoader_visiblepasses(accent: Color, t: Float, s: Float) {
    val cx = 230f; val hz = 296f; val r = 124f
    val passes = arrayOf(
        arrayOf(Offset(cx - 112f, hz), Offset(cx - 24f, hz - 158f), Offset(cx + 104f, hz)),
        arrayOf(Offset(cx - 92f, hz), Offset(cx + 34f, hz - 116f), Offset(cx + 120f, hz)),
        arrayOf(Offset(cx - 58f, hz), Offset(cx + 14f, hz - 84f), Offset(cx + 76f, hz)),
    )
    // stars (Math.random setup -> fixed seed)
    val rnd = ArtRnd(17)
    val stars = Array(40) {
        val a = rnd.next() * PIf; val rr = rnd.next() * r * 0.95f
        floatArrayOf(cx + cos(a) * rr, hz - sin(a) * rr, 0.5f + rnd.next() * 1.4f, rnd.next() * 7f)
    }
    // dome
    drawArc(accent.a(0.3f), deg(PIf), deg(PIf), false, topLeft = pt(cx - r, hz - r, s), size = Size(2 * r * s, 2 * r * s), style = Stroke(1.6f * s))
    drawLine(accent.a(0.4f), pt(cx - r - 8f, hz, s), pt(cx + r + 8f, hz, s), strokeWidth = 1.6f * s)
    // altitude rings
    for (k in 1 until 3) {
        val rk = r * k / 3f
        drawArc(accent.a(0.1f), deg(PIf), deg(PIf), false, topLeft = pt(cx - rk, hz - rk, s), size = Size(2 * rk * s, 2 * rk * s), style = Stroke(1.6f * s))
    }
    // stars
    for (st in stars) drawCircle(accent.a(0.2f + 0.3f * abs(sin(t * 2f + st[3]))), st[2] * s, pt(st[0], st[1], s))
    // predicted passes (faint dashed)
    for (pz in passes) {
        val pts = ArrayList<Offset>().apply { add(pz[0]) }
        var tt = 0.05f
        while (tt <= 1f) { pts.add(bez(pz, tt)); tt += 0.05f }
        dashPolyline(accent, s, 1.4f, 0.18f, 3f, 4f, pts)
    }
    // active satellite travelling a pass
    val pi = (floor(t / 1.4f).toInt()) % passes.size
    val tt = (t / 1.4f) % 1f
    val p = passes[pi]
    // drawn arc up to tt (bright)
    val arcPts = ArrayList<Offset>().apply { add(p[0]) }
    var ta = 0.02f
    while (ta <= tt) { arcPts.add(bez(p, ta)); ta += 0.02f }
    strokePath(accent, s, 2.2f, 0.85f, arcPts)
    // trail dots + sat
    for (k in 0 until 8) {
        val tk = tt - k * 0.025f
        if (tk < 0) break
        val q = bez(p, tk)
        drawCircle(accent.a((1 - k / 8f) * 0.7f), (3f - k * 0.3f) * s, pt(q.x, q.y, s))
    }
    val sat = bez(p, tt)
    drawCircle(accent.a(0.3f), 8f * s, pt(sat.x, sat.y, s))
    // little sat glyph
    drawRect(accent.a(1f), topLeft = pt(sat.x - 2.5f, sat.y - 2.5f, s), size = Size(5f * s, 5f * s))
    drawRect(accent.a(0.7f), topLeft = pt(sat.x - 7f, sat.y - 1.4f, s), size = Size(4f * s, 2.8f * s))
    drawRect(accent.a(0.7f), topLeft = pt(sat.x + 3f, sat.y - 1.4f, s), size = Size(4f * s, 2.8f * s))
}
