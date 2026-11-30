package com.cak3d.biscuitmesh.ui.loaders

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * Batch B1 native ports (mechanical transcriptions of the signed-off 460x460 HTML <canvas> loaders):
 *   airquality .......... bouncing/merging/splitting molecule physics
 *   alerts .............. perimeter-breach security animation
 *   background-collect .. inward-drifting collected dots + accumulation arc
 *   bluetooth ........... expanding scan ring discovering BT runes
 *   caw ................. cawing crow with sound waves (crow sprite -> drawBird)
 *   chirps .............. nest of twigs with eggs cracking + hatching
 *
 * Everything is in 460-space and multiplied by DrawScope scale `s`. Kit helpers (pt, a, deg, TAU,
 * ArtRnd, loaderText, drawBird, strokePath) live in the same package.
 *
 * APPROXIMATIONS (single-accent rendering, per the shared loader convention):
 *   - airquality is a stateful physics sim; the native loader receives only (t, s), so the sim is
 *     re-stepped deterministically from 0 with a fixed dt and an ArtRnd standing in for Math.random.
 *   - chirps uses several hues in the HTML (egg greens, orange beak, near-black interior/cracks).
 *     Ported to the single `accent` via alpha; the dark interior reads as the app's own dark backdrop.
 *   - caw's base64 crow sprite is drawn with the kit's drawBird crow stand-in.
 */

private fun smooth01(a: Float, b: Float, tv: Float): Float {
    var t = ((tv - a) / (b - a)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

// ============================= AIR QUALITY : molecular dynamics =============================

private class AqMol(
    var n: Int, var x: Float, var y: Float, var vx: Float, var vy: Float,
    var ang: Float, var spin: Float, var age: Float, var dead: Boolean = false,
)

/** layout(n): atom positions [x,y,radius], bonds [i,j,order], bounding R. */
private fun aqLayout(n: Int): Triple<List<FloatArray>, List<IntArray>, Float> {
    val ar = 4.2f
    val atoms = ArrayList<FloatArray>()
    val bonds = ArrayList<IntArray>()
    when {
        n <= 1 -> atoms.add(floatArrayOf(0f, 0f, ar + 1f))
        n == 2 -> {
            atoms.add(floatArrayOf(-9f, 0f, ar)); atoms.add(floatArrayOf(9f, 0f, ar))
            bonds.add(intArrayOf(0, 1, 2))
        }
        n == 3 -> {
            atoms.add(floatArrayOf(-15f, 5f, ar)); atoms.add(floatArrayOf(0f, -7f, ar + 1f)); atoms.add(floatArrayOf(15f, 5f, ar))
            bonds.add(intArrayOf(0, 1, 1)); bonds.add(intArrayOf(1, 2, 1))
        }
        n == 4 -> {
            atoms.add(floatArrayOf(0f, 0f, ar + 1.5f)); atoms.add(floatArrayOf(-15f, 11f, ar))
            atoms.add(floatArrayOf(15f, 11f, ar)); atoms.add(floatArrayOf(0f, -18f, ar))
            bonds.add(intArrayOf(0, 1, 1)); bonds.add(intArrayOf(0, 2, 1)); bonds.add(intArrayOf(0, 3, 1))
        }
        else -> {
            val r = 9f + n * 2.3f
            for (i in 0 until n) {
                val a = i.toFloat() / n * 6.2832f - 1.5708f
                atoms.add(floatArrayOf(cos(a) * r, sin(a) * r, ar))
            }
            for (i in 0 until n) bonds.add(intArrayOf(i, (i + 1) % n, if (i % 2 == 1) 1 else 2))
        }
    }
    var rr = 0f
    for (a in atoms) rr = max(rr, hypot(a[0], a[1]) + a[2])
    return Triple(atoms, bonds, rr)
}

fun DrawScope.drawLoader_airquality(accent: Color, t: Float, s: Float) {
    val X0 = 58f; val X1 = 402f; val Y0 = 86f; val Y1 = 364f; val MAXN = 7
    val lay = Array(MAXN + 1) { aqLayout(it) }
    val rnd = ArtRnd(1234)
    val mols = ArrayList<AqMol>()
    fun mk(n: Int, ix: Float, iy: Float, vx: Float, vy: Float): AqMol {
        val ang = rnd.next() * 7f
        val spin = (rnd.next() - 0.5f) * 2.4f
        return AqMol(n, ix, iy, vx, vy, ang, spin, 0f)
    }
    for (i in 0 until 9) {
        val n = 1 + (rnd.next() * 3f).toInt()
        val ix = X0 + rnd.next() * (X1 - X0)
        val iy = Y0 + rnd.next() * (Y1 - Y0)
        val vx = (rnd.next() - 0.5f) * 110f
        val vy = (rnd.next() - 0.5f) * 110f
        mols.add(mk(n, ix, iy, vx, vy))
    }
    val flashes = ArrayList<FloatArray>()
    val DT = 0.045f
    var splitT = 1.2f
    val steps = min((t / DT).toInt(), 600)
    repeat(steps) {
        val dt = DT
        // split event
        splitT -= dt
        if (splitT <= 0f) {
            splitT = 0.8f + rnd.next() * 1.2f
            val e = mols.filter { it.n >= 4 && it.age > 0.4f }
            if (e.isNotEmpty() && mols.size < 16) {
                val m = e[(rnd.next() * e.size).toInt().coerceIn(0, e.size - 1)]
                val a = m.n / 2; val b = m.n - a
                val ux = cos(m.ang); val uy = sin(m.ang); val k = 70f
                mols.add(mk(a, m.x - ux * 10f, m.y - uy * 10f, m.vx - ux * k, m.vy - uy * k))
                mols.add(mk(b, m.x + ux * 10f, m.y + uy * 10f, m.vx + ux * k, m.vy + uy * k))
                flashes.add(floatArrayOf(m.x, m.y, 0f)); m.dead = true
            }
        }
        // move + walls
        for (m in mols) {
            m.age += dt; m.x += m.vx * dt; m.y += m.vy * dt; m.ang += m.spin * dt
            val R = lay[m.n].third
            if (m.x < X0 + R) { m.x = X0 + R; m.vx = abs(m.vx) }
            if (m.x > X1 - R) { m.x = X1 - R; m.vx = -abs(m.vx) }
            if (m.y < Y0 + R) { m.y = Y0 + R; m.vy = abs(m.vy) }
            if (m.y > Y1 - R) { m.y = Y1 - R; m.vy = -abs(m.vy) }
            val sp = hypot(m.vx, m.vy)
            if (sp > 130f) { m.vx *= 130f / sp; m.vy *= 130f / sp }
            if (sp < 40f) { val f = 40f / (if (sp == 0f) 1f else sp); m.vx *= f; m.vy *= f }
        }
        // collisions: bounce or merge
        var anyDead = false
        for (i in mols.indices) for (j in i + 1 until mols.size) {
            val a = mols[i]; val b = mols[j]
            if (a.dead || b.dead) continue
            val Ra = lay[a.n].third; val Rb = lay[b.n].third
            val dx = b.x - a.x; val dy = b.y - a.y; val d = max(hypot(dx, dy), 0.01f)
            if (d < Ra + Rb) {
                val nx = dx / d; val ny = dy / d
                var merged = false
                if (a.n + b.n <= MAXN && a.age > 0.5f && b.age > 0.5f) {
                    if (rnd.next() < 0.5f) {
                        val ma = a.n; val mb = b.n; val M = ma + mb
                        flashes.add(floatArrayOf((a.x + b.x) / 2f, (a.y + b.y) / 2f, 0f))
                        mols.add(mk(M, (a.x * ma + b.x * mb) / M, (a.y * ma + b.y * mb) / M,
                            (a.vx * ma + b.vx * mb) / M, (a.vy * ma + b.vy * mb) / M))
                        a.dead = true; b.dead = true; merged = true; anyDead = true
                    }
                }
                if (!merged) {
                    val ov = Ra + Rb - d
                    a.x -= nx * ov / 2f; a.y -= ny * ov / 2f; b.x += nx * ov / 2f; b.y += ny * ov / 2f
                    val va = a.vx * nx + a.vy * ny; val vb = b.vx * nx + b.vy * ny
                    val ma = a.n.toFloat(); val mb = b.n.toFloat()
                    if (vb - va < 0) {
                        val na2 = ((ma - mb) * va + 2 * mb * vb) / (ma + mb)
                        val nb2 = ((mb - ma) * vb + 2 * ma * va) / (ma + mb)
                        a.vx += (na2 - va) * nx; a.vy += (na2 - va) * ny
                        b.vx += (nb2 - vb) * nx; b.vy += (nb2 - vb) * ny
                    }
                }
            }
        }
        if (anyDead) mols.removeAll { it.dead }
        if (mols.size < 5) {
            val ix = X0 + rnd.next() * (X1 - X0); val iy = Y0 + rnd.next() * (Y1 - Y0)
            val vx = (rnd.next() - 0.5f) * 110f; val vy = (rnd.next() - 0.5f) * 110f
            mols.add(mk(1, ix, iy, vx, vy))
        }
        for (f in flashes) f[2] += dt
        flashes.removeAll { it[2] >= 0.4f }
    }
    // draw molecules
    for (m in mols) {
        val (atoms, bonds, _) = lay[m.n]
        val ca = cos(m.ang); val sa = sin(m.ang)
        val P = atoms.map { floatArrayOf(m.x + it[0] * ca - it[1] * sa, m.y + it[0] * sa + it[1] * ca, it[2]) }
        for (bd in bonds) {
            val p = P[bd[0]]; val q = P[bd[1]]
            val ddx = q[0] - p[0]; val ddy = q[1] - p[1]; val L = max(hypot(ddx, ddy), 1f)
            val nx = -ddy / L; val ny = ddx / L
            if (bd[2] == 2) {
                for (off in floatArrayOf(-2.1f, 2.1f))
                    drawLine(accent.a(0.55f), pt(p[0] + nx * off, p[1] + ny * off, s), pt(q[0] + nx * off, q[1] + ny * off, s), strokeWidth = 1.7f * s)
            } else {
                drawLine(accent.a(0.55f), pt(p[0], p[1], s), pt(q[0], q[1], s), strokeWidth = 1.7f * s)
            }
        }
        for (ap in P) {
            drawCircle(accent.a(0.9f), ap[2] * s, pt(ap[0], ap[1], s))
            drawCircle(accent.a(0.28f), (ap[2] + 2.4f) * s, pt(ap[0], ap[1], s), style = Stroke(1f * s))
        }
    }
    for (f in flashes) {
        val p = f[2] / 0.4f
        if (p < 1f) drawCircle(accent.a((1 - p) * 0.6f), (6f + p * 22f) * s, pt(f[0], f[1], s), style = Stroke(1.6f * s))
    }
}

// ============================= ALERTS : perimeter breach =============================

fun DrawScope.drawLoader_alerts(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 194f; val HW = 104f; val HH = 72f
    // breaches: x, y, dirX, dirY
    val breaches = arrayOf(
        floatArrayOf(cx, cy - HH, 0f, -1f),
        floatArrayOf(cx + HW, cy, 1f, 0f),
        floatArrayOf(cx, cy + HH, 0f, 1f),
        floatArrayOf(cx - HW, cy, -1f, 0f),
    )
    val T = t
    val cyc = (T / 3.4f) % 1f
    val bi = (floor(T / 3.4f).toInt() % breaches.size + breaches.size) % breaches.size
    val b = breaches[bi]
    val approach = smooth01(0.05f, 0.46f, cyc)
    val inside = smooth01(0.52f, 0.84f, cyc)
    val breached = cyc > 0.46f && cyc < 0.92f
    val alarm = cyc > 0.46f

    // perimeter fence (dashed roundRect), dimmed while alarmed
    drawRoundRect(
        accent.a(if (alarm) 0.4f else 0.8f),
        topLeft = pt(cx - HW, cy - HH, s),
        size = Size(2 * HW * s, 2 * HH * s),
        cornerRadius = CornerRadius(14f * s, 14f * s),
        style = Stroke(2.2f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f * s, 5f * s), 0f)),
    )

    // scan dot travelling perimeter (calm state) + SECURE
    if (!alarm) {
        val w = 2 * HW; val h = 2 * HH; val per = 2 * (w + h)
        val dd = (T * 120f) % per
        val px: Float; val py: Float
        when {
            dd < w -> { px = cx - HW + dd; py = cy - HH }
            dd < w + h -> { px = cx + HW; py = cy - HH + (dd - w) }
            dd < 2 * w + h -> { px = cx + HW - (dd - w - h); py = cy + HH }
            else -> { px = cx - HW; py = cy + HH - (dd - 2 * w - h) }
        }
        drawCircle(accent.a(0.9f), 3.5f * s, pt(px, py, s))
        loaderText(accent, "SECURE", cx, cy, 10f, s, alpha = 0.9f)
    }

    // breach flare + chevron gap mark
    val bxp = b[0]; val byp = b[1]
    if (breached) {
        val ang = atan2(b[3], b[2])
        rotate(deg(ang), pivot = pt(bxp, byp, s)) {
            strokePath(accent, s, 3f, 0.9f, listOf(
                Offset(bxp, byp - 14f), Offset(bxp + 6f, byp - 4f),
                Offset(bxp - 4f, byp + 2f), Offset(bxp + 4f, byp + 14f),
            ))
        }
        val ap = (cyc - 0.46f) / 0.46f
        drawCircle(accent.a((1 - ap) * 0.55f), (6f + ap * 80f) * s, pt(bxp, byp, s), style = Stroke(2f * s))
    }

    // intruder
    if (cyc < 0.9f) {
        val ix: Float; val iy: Float
        if (cyc < 0.52f) {
            val o = 70f * (1 - approach); ix = b[0] + b[2] * o; iy = b[1] + b[3] * o
        } else {
            ix = b[0] + (cx - b[0]) * inside; iy = b[1] + (cy - b[1]) * inside
        }
        drawCircle(accent.a(0.3f), 7f * s, pt(ix, iy, s))
        drawCircle(accent.a(1f), 3.4f * s, pt(ix, iy, s))
        drawLine(accent.a(0.25f), pt(ix, iy, s), pt(b[0] + b[2] * 70f, b[1] + b[3] * 70f, s), strokeWidth = 1.4f * s)
    }

    // alarm warning sign + text (blinking)
    if (alarm) {
        val bl = 0.5f + 0.5f * sin(T * 9f)
        val wx = cx; val wy = cy + 108f; val g = 13f
        val al = 0.4f + 0.6f * bl
        val tri = Path().apply {
            moveTo((wx - 54f) * s, wy * s)
            lineTo((wx - 54f + g * 0.85f) * s, (wy + g * 0.7f) * s)
            lineTo((wx - 54f - g * 0.85f) * s, (wy + g * 0.7f) * s)
            close()
        }
        drawPath(tri, accent.a(al), style = Stroke(2f * s))
        drawLine(accent.a(al), pt(wx - 54f, wy - g * 0.3f, s), pt(wx - 54f, wy + g * 0.2f, s), strokeWidth = 2f * s)
        drawCircle(accent.a(al), 1.4f * s, pt(wx - 54f, wy + g * 0.5f, s))
        loaderText(accent, "BREACH DETECTED", wx - 36f, wy + 2f, 13f, s, alpha = al,
            align = android.graphics.Paint.Align.LEFT, bold = true)
    }
}

// ============================= BACKGROUND COLLECT : inward-drifting dots =============================

fun DrawScope.drawLoader_background_collect(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 230f; val R = 150f; val RMIN = 46f
    val rnd = ArtRnd(23)
    // 16 particles: a, off, sp, turn
    val parts = Array(16) {
        floatArrayOf(rnd.next() * 6.28f, rnd.next(), 0.12f + rnd.next() * 0.1f, 0.6f + rnd.next() * 0.9f)
    }
    // outer boundary ring
    drawCircle(accent.a(0.1f), R * s, pt(cx, cy, s), style = Stroke(1f * s))
    // accumulation arc, fills then resets
    val prog = (t * 0.25f) % 1f
    drawArc(accent.a(0.6f), deg(-PI.toFloat() / 2f), deg(prog * TAU), false,
        topLeft = pt(cx - R, cy - R, s), size = Size(2 * R * s, 2 * R * s), style = Stroke(3f * s))
    // inward-drifting collected dots
    for (p in parts) {
        val frac = (t * p[2] + p[1]) % 1f
        val r = RMIN + (R - RMIN) * (1 - frac)
        val ang = p[0] + frac * p[3] * TAU
        val px = cx + cos(ang) * r; val py = cy + sin(ang) * r
        val al = sin(frac * PI.toFloat())
        drawCircle(accent.a(0.15f + 0.75f * al), (1.6f + 2.4f * (1 - frac)) * s, pt(px, py, s))
        // faint trail
        val r2 = r + 8f
        drawCircle(accent.a(0.12f * al), 1.2f * s, pt(cx + cos(ang - 0.12f) * r2, cy + sin(ang - 0.12f) * r2, s))
    }
    // collection pulse ring around the central icon slot
    val pulse = (t * 0.8f) % 1f
    drawCircle(accent.a((1 - pulse) * 0.4f), (RMIN - 6f + pulse * 10f) * s, pt(cx, cy, s), style = Stroke(2f * s))
    drawCircle(accent.a(0.3f), (RMIN - 6f) * s, pt(cx, cy, s), style = Stroke(1.5f * s))
    // central fisheye glyph (DOM overlay in the HTML, drawn here to keep the sink icon)
    drawCircle(accent.a(0.9f), 6f * s, pt(cx, cy, s))
    drawCircle(accent.a(0.5f), 10f * s, pt(cx, cy, s), style = Stroke(1.5f * s))
}

// ============================= BLUETOOTH : scan ring + BT runes =============================

private fun DrawScope.btRune(accent: Color, bx: Float, by: Float, h: Float, al: Float, s: Float) {
    val w = h * 0.52f
    val lw = if (h > 12f) 2.4f else 1.6f
    strokePath(accent, s, lw, al, listOf(
        Offset(bx - w, by + h * 0.5f), Offset(bx + w, by - h * 0.5f), Offset(bx, by - h),
        Offset(bx, by + h), Offset(bx + w, by + h * 0.5f), Offset(bx - w, by - h * 0.5f),
    ))
}

fun DrawScope.drawLoader_bluetooth(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 196f; val R = 120f
    val rnd = ArtRnd(8) // matches the HTML LCG seeded s=8
    val devs = Array(11) { floatArrayOf(rnd.next() * 6.2832f, 0.24f + rnd.next() * 0.72f, rnd.next() * 7f) }
    val T = t
    val p = (T * 0.5f) % 1f
    val ringR = p * R
    // two expanding scan rings
    for (k in 0 until 2) {
        val pp = (p + k * 0.5f) % 1f
        drawCircle(accent.a((1 - pp) * 0.4f), pp * R * s, pt(cx, cy, s), style = Stroke(2f * s))
    }
    // faint range rings
    for (k in 1..3) drawCircle(accent.a(0.06f), R * k / 3f * s, pt(cx, cy, s), style = Stroke(1f * s))
    // discovered devices
    var found = 0
    for (dv in devs) {
        val dr = dv[1] * R
        val isf = ringR >= dr
        if (isf) found++
        if (!isf) continue
        val px = cx + cos(dv[0]) * dr; val py = cy + sin(dv[0]) * dr
        val age = min(1f, (ringR - dr) / 18f); val al = 0.4f + 0.5f * age
        // advertising pulse
        val adv = ((T * 1.2f) + dv[2]) % 1f
        drawCircle(accent.a((1 - adv) * 0.4f * age), (4f + adv * 12f) * s, pt(px, py, s), style = Stroke(1.4f * s))
        btRune(accent, px, py, 7f, al, s)
        // discovery flare
        if (ringR - dr < 12f)
            drawCircle(accent.a((1 - (ringR - dr) / 12f) * 0.6f), (6f + (ringR - dr)) * s, pt(px, py, s), style = Stroke(1.6f * s))
    }
    // central BT rune emitting
    val advc = (T * 1.4f) % 1f
    drawCircle(accent.a((1 - advc) * 0.5f), (14f + advc * 22f) * s, pt(cx, cy, s), style = Stroke(2f * s))
    btRune(accent, cx, cy, 15f, 0.95f, s)
    // count
    loaderText(accent, "DEVICES $found", cx, cy + R + 22f, 13f, s, alpha = 0.8f, bold = true)
}

// ============================= CAW : cawing crow + sound waves =============================

fun DrawScope.drawLoader_caw(accent: Color, t: Float, s: Float) {
    val cx = 232f; val cy = 214f; val BEAT = 1.4f; val FPS = 5f
    val T = t
    val fi = (floor(T * FPS).toInt() % 4 + 4) % 4
    val tb = T % BEAT
    val thrust = if (tb < 0.3f) sin(tb / 0.3f * PI.toFloat()) * 6f else 0f
    // sound waves from the beak (right side)
    val beakX = cx + 54f + thrust; val beakY = cy - 2f
    for (k in 0 until 4) {
        val q = (tb / 0.95f) - k * 0.14f
        if (q > 0f && q < 1f) {
            val rad = 10f + q * 54f
            drawArc(accent.a((1 - q) * 0.7f), deg(-0.9f), deg(1.8f), false,
                topLeft = pt(beakX - rad, beakY - rad, s), size = Size(2 * rad * s, 2 * rad * s), style = Stroke(2f * s))
        }
    }
    // crow (4-frame flapping sprite -> drawBird crow stand-in), facing right
    val flap = sin(fi * PI.toFloat() / 2f)
    drawBird(accent, (cx + thrust) * s, cy * s, 75f * s, flap, flip = true, alpha = 0.97f)
}

// ============================= CHIRPS : nest with cracking + hatching eggs =============================

private class ChEgg(val x: Float, val y: Float, val tl: Float, val off: Float, val sp: List<FloatArray>)

private fun chEggArc(ex: Float, ey: Float, ew: Float, eh: Float, a0: Float, a1: Float, steps: Int): List<Offset> {
    val p = ArrayList<Offset>(steps + 1)
    for (i in 0..steps) {
        val ang = a0 + (a1 - a0) * i.toFloat() / steps
        var rx = ew; val sn = sin(ang); if (sn < 0) rx *= (1 + 0.16f * sn)
        p.add(Offset(ex + rx * cos(ang), ey + eh * sn))
    }
    return p
}

private fun chSeamPts(ex: Float, sy: Float, xl: Float, xr: Float, crack: Float): List<Offset> {
    val n = 7; val p = ArrayList<Offset>(n + 1)
    for (i in 0..n) {
        val tt = i.toFloat() / n; val X = xl + (xr - xl) * tt
        val off = (if (i % 2 == 1) 1f else -1f) * 3f * crack
        p.add(Offset(X, sy + off))
    }
    return p
}

/** Rotate+lift transform for the lifting egg cap (HTML translate/rotate about the seam pivot). */
private fun chCapXf(o: Offset, pvx: Float, pvy: Float, ang: Float, dy: Float): Offset {
    val dx0 = o.x - pvx; val dy0 = o.y - pvy; val c = cos(ang); val sn = sin(ang)
    return Offset(pvx + dx0 * c - dy0 * sn, (pvy + dy) + dx0 * sn + dy0 * c)
}

private fun closedPath(pts: List<Offset>, s: Float): Path = Path().apply {
    if (pts.isEmpty()) return@apply
    moveTo(pts[0].x * s, pts[0].y * s)
    for (i in 1 until pts.size) lineTo(pts[i].x * s, pts[i].y * s)
    close()
}

private fun DrawScope.chDrawEgg(accent: Color, cx: Float, cy: Float, e: ChEgg, crack: Float, open: Float, s: Float) {
    val ex = cx + e.x; val ey = cy + e.y; val ew = 16f; val eh = 22f
    val sy = ey - eh * 0.12f
    val aR = asin(-0.12f); val aL = PI.toFloat() - aR
    val bottom = chEggArc(ex, ey, ew, eh, aR, aL, 26)
    val top = chEggArc(ex, ey, ew, eh, aL, 2 * PI.toFloat() + aR, 26)
    val xl = bottom[bottom.size - 1].x; val xr = bottom[0].x
    val seam = chSeamPts(ex, sy, xl, xr, crack)

    // interior + beak + eye when opening (dark interior reads as the app backdrop)
    if (open > 0.02f) {
        val iry = 6f + open * 6f
        drawOval(accent.a(0.06f), topLeft = pt(ex - ew * 0.8f, sy - iry, s), size = Size(2 * ew * 0.8f * s, 2 * iry * s))
        if (open > 0.35f) {
            val bk = (open - 0.35f) / 0.65f
            val beak = Path().apply {
                moveTo((ex - 4f) * s, (sy - 2f) * s); lineTo(ex * s, (sy - 6f - bk * 7f) * s); lineTo((ex + 4f) * s, (sy - 2f) * s); close()
            }
            drawPath(beak, accent.a(0.95f))
            drawCircle(accent.a(0.85f), 1.4f * s, pt(ex - 5f, sy - 3f - bk * 3f, s))
        }
    }

    // bottom shell: bottom arc + reversed seam, filled & outlined; speckles
    val bottomPath = closedPath(bottom + seam.reversed(), s)
    drawPath(bottomPath, accent.a(0.22f))
    drawPath(bottomPath, accent.a(0.7f), style = Stroke(1.6f * s))
    for (sp in e.sp) drawCircle(accent.a(0.4f), 1.5f * s, pt(ex + sp[0], ey + sp[1], s))

    // lifting top cap
    val capAng = e.tl + open * 0.25f; val capDy = -open * 13f
    val topXf = (top + seam.reversed()).map { chCapXf(it, ex, sy, capAng, capDy) }
    val topPath = closedPath(topXf, s)
    drawPath(topPath, accent.a(0.24f))
    drawPath(topPath, accent.a(0.7f), style = Stroke(1.6f * s))

    // crack lines (dark in HTML, approximated via accent alpha)
    if (crack > 0.05f && open < 0.5f) {
        val ca = max(0f, 1 - open * 2f); val al = crack * ca * 0.95f
        strokePath(accent, s, 1.8f, al, seam)
        strokePath(accent, s, 1.8f, al, listOf(Offset(ex, sy), Offset(ex - 3f, sy - 8f * crack), Offset(ex + 2f, sy - 15f * crack)))
    }
}

fun DrawScope.drawLoader_chirps(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 214f; val CYCLE = 3.0f
    val rnd = ArtRnd(11)
    // 150 twigs (consume RNG in HTML order: a, r, len, ang-jitter)
    val twigs = Array(150) {
        val a = rnd.next() * 6.2832f
        val r = 92f + rnd.next() * 44f
        val len = 10f + rnd.next() * 14f
        val ang = a + 1.5708f + (rnd.next() - 0.5f) * 0.9f
        floatArrayOf(cx + cos(a) * r, cy + sin(a) * r * 0.72f, ang, len)
    }
    // eggs (speckles consume RNG after all twigs, per egg)
    val eggDefs = arrayOf(
        floatArrayOf(-40f, 10f, -0.25f, 0f),
        floatArrayOf(38f, 16f, 0.2f, 0.34f),
        floatArrayOf(-4f, -20f, 0.05f, 0.67f),
    )
    val eggs = eggDefs.map { d ->
        val sp = ArrayList<FloatArray>(7)
        for (k in 0 until 7) sp.add(floatArrayOf((rnd.next() - 0.5f) * 18f, (rnd.next() - 0.5f) * 26f))
        ChEgg(d[0], d[1], d[2], d[3], sp)
    }
    // nest base
    drawOval(accent.a(0.1f), topLeft = pt(cx - 116f, cy + 6f - 80f, s), size = Size(232f * s, 160f * s))
    // twigs
    for (tw in twigs) {
        val al = 0.16f + 0.12f * sin(tw[2] * 3f)
        val hx = cos(tw[2]) * tw[3] / 2f; val hy = sin(tw[2]) * tw[3] / 2f
        drawLine(accent.a(al), pt(tw[0] - hx, tw[1] - hy, s), pt(tw[0] + hx, tw[1] + hy, s), strokeWidth = 1.4f * s)
    }
    // eggs, far (smaller y) first
    val order = eggs.sortedBy { it.y }
    for (e in order) {
        val p = ((t / CYCLE) + e.off) % 1f
        val crack = smooth01(0.25f, 0.5f, p) * (1 - smooth01(0.9f, 1f, p))
        val open = max(0f, smooth01(0.5f, 0.72f, p) - smooth01(0.86f, 1f, p))
        chDrawEgg(accent, cx, cy, e, crack, open, s)
    }
}
