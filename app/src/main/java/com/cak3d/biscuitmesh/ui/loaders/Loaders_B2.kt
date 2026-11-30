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
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Batch B2 ports. Mechanical transcriptions of the signed-off HTML <canvas> loaders, 460-space * s,
 * mirroring LoadersCore.kt. `t` = elapsed seconds (HTML T=(now-t0)/1000). Kit helpers (pt, a, deg,
 * TAU, ArtRnd, loaderText, drawBird, strokePath, ringSet) live in this package.
 *
 * drivestats, feathersboard, fingerprint, games, globalstats, guide.
 */

private const val PI_F = PI.toFloat()

// ---------------- DRIVE STATS : speedo dial + needle + odometer + fuel/temp bars ----------------
fun DrawScope.drawLoader_drivestats(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 196f; val r = 96f
    val a0 = PI_F * 0.75f; val sw = PI_F * 1.5f
    val v = 0.5f + 0.46f * sin(t * 0.9f) + 0.04f * sin(t * 5f)
    val valv = v.coerceIn(0f, 1f)
    // dial ring (faint full arc)
    drawArc(accent.a(0.18f), deg(a0), deg(sw), false, topLeft = pt(cx - r, cy - r, s), size = Size(2 * r * s, 2 * r * s), style = Stroke(3f * s))
    // progress arc to value
    drawArc(accent.a(0.8f), deg(a0), deg(valv * sw), false, topLeft = pt(cx - r, cy - r, s), size = Size(2 * r * s, 2 * r * s), style = Stroke(4f * s))
    // ticks
    for (i in 0..12) {
        val a = a0 + i / 12f * sw; val maj = i % 2 == 0
        val al = if (maj) 0.6f else 0.28f; val lw = if (maj) 2.5f else 1.3f; val inset = if (maj) 14f else 8f
        drawLine(accent.a(al), pt(cx + cos(a) * r, cy + sin(a) * r, s), pt(cx + cos(a) * (r - inset), cy + sin(a) * (r - inset), s), strokeWidth = lw * s)
    }
    // needle
    val na = a0 + valv * sw
    drawLine(accent.a(0.95f), pt(cx - cos(na) * 10f, cy - sin(na) * 10f, s), pt(cx + cos(na) * (r - 16f), cy + sin(na) * (r - 16f), s), strokeWidth = 3f * s, cap = StrokeCap.Round)
    drawCircle(accent.a(0.4f), 9f * s, pt(cx, cy, s), style = Stroke(1f * s))
    drawCircle(accent.a(1f), 4f * s, pt(cx, cy, s))
    // digital speed
    loaderText(accent, "${(valv * 120f).roundToInt()}", cx, cy + 40f, 30f, s, alpha = 0.95f, bold = true)
    loaderText(accent, "MPH", cx, cy + 60f, 10f, s, alpha = 0.6f)
    // odometer + avg
    val od = String.format(java.util.Locale.US, "%.1f", 10428.0 + t * 0.9)
    loaderText(accent, "ODO $od mi", cx - 80f, cy + 86f, 12f, s, alpha = 0.7f, align = android.graphics.Paint.Align.LEFT)
    loaderText(accent, "AVG ${(42f + 8f * sin(t * 0.4f)).roundToInt()} mph", cx + 80f, cy + 86f, 12f, s, alpha = 0.7f, align = android.graphics.Paint.Align.RIGHT)
    // fuel / temp tiny bars
    val fb = arrayOf(Triple("F", 0.62f + 0.05f * sin(t * 0.3f), -46f), Triple("T", 0.48f + 0.08f * sin(t * 0.5f), 46f))
    for ((lab, frac, ox) in fb) {
        val bx = cx + ox
        loaderText(accent, lab, bx, cy + 104f, 9f, s, alpha = 0.5f)
        drawRect(accent.a(0.2f), topLeft = pt(bx - 18f, cy + 110f, s), size = Size(36f * s, 4f * s))
        drawRect(accent.a(0.8f), topLeft = pt(bx - 18f, cy + 110f, s), size = Size(36f * frac * s, 4f * s))
    }
}

// ---------------- FEATHERS BOARD : ranked leaderboard rows with feather glyphs ----------------
private fun DrawScope.fbFeather(accent: Color, fx: Float, fy: Float, fsz: Float, al: Float, s: Float) {
    rotate(deg(-0.5f), pt(fx, fy, s)) {
        drawLine(accent.a(al), pt(fx, fy + fsz, s), pt(fx, fy - fsz, s), strokeWidth = 1.4f * s)
        var k = -fsz * 0.7f
        while (k < fsz * 0.8f) {
            val w = (1f - abs(k) / fsz) * fsz * 0.55f
            drawLine(accent.a(al), pt(fx, fy + k, s), pt(fx - w, fy + k - w * 0.5f, s), strokeWidth = 1.4f * s)
            drawLine(accent.a(al), pt(fx, fy + k, s), pt(fx + w, fy + k - w * 0.5f, s), strokeWidth = 1.4f * s)
            k += 2.2f
        }
    }
}

fun DrawScope.drawLoader_feathersboard(accent: Color, t: Float, s: Float) {
    val left = 120f; val barx = 168f; val barw = 186f; val top = 120f; val rowh = 42f; val n = 5
    val rnd = ArtRnd(17)
    // rows: base / amp / sp / ph (Math.random() setup -> fixed seed)
    val base = FloatArray(n); val amp = FloatArray(n); val sp = FloatArray(n); val ph = FloatArray(n)
    for (i in 0 until n) { base[i] = 0.4f + rnd.next() * 0.5f; amp[i] = 0.18f + rnd.next() * 0.16f; sp[i] = 0.4f + rnd.next() * 0.5f; ph[i] = rnd.next() * 7f }
    val vals = FloatArray(n) { i -> maxOf(0.08f, base[i] + amp[i] * sin(t * sp[i] + ph[i])) }
    // sort indices by value descending -> rank (NOTE: HTML eases cy toward rank slot across frames; stateless port snaps to rank)
    val order = (0 until n).sortedByDescending { vals[it] }
    val rankOf = IntArray(n); for (rk in order.indices) rankOf[order[rk]] = rk
    // header line
    drawLine(accent.a(0.25f), pt(left - 10f, top - 16f, s), pt(barx + barw + 20f, top - 16f, s), strokeWidth = 1f * s)
    for (i in 0 until n) {
        val rank = rankOf[i]; val lead = rank == 0; val y = top + rank * rowh
        val vv = vals[i]
        // rank number
        loaderText(accent, "${rank + 1}", left, y, 15f, s, alpha = if (lead) 1f else 0.6f, bold = true)
        // feather
        fbFeather(accent, left + 24f, y, 9f, if (lead) 1f else 0.6f, s)
        // bar track + fill
        drawRect(accent.a(0.12f), topLeft = pt(barx, y - 7f, s), size = Size(barw * s, 14f * s))
        drawRect(accent.a(if (lead) 0.9f else 0.55f), topLeft = pt(barx, y - 7f, s), size = Size(barw * minOf(1f, vv) * s, 14f * s))
        // score
        loaderText(accent, "${(vv * 2480f).toInt()}", barx + barw - 6f, y, 12f, s, alpha = if (lead) 1f else 0.6f, align = android.graphics.Paint.Align.RIGHT)
        // lead highlight box
        if (lead) drawRect(accent.a(0.5f), topLeft = pt(left - 12f, y - rowh / 2f + 3f, s), size = Size((barx + barw + 26f - (left - 12f)) * s, (rowh - 6f) * s), style = Stroke(1.5f * s))
    }
}

// ---------------- FINGERPRINT : dim print, bright scan band + line, then match check ----------------
// The HTML blits a base64 fingerprint PNG; the native port approximates the print with nested ridge
// arcs (whorl), dim overall and bright inside the scan band.
private fun DrawScope.fpRidges(accent: Color, cx: Float, cy: Float, al: Float, s: Float) {
    for (i in 0 until 11) {
        val rw = 12f + i * 7f; val rh = 16f + i * 11f
        val oy = cy - i * 1.6f
        drawArc(accent.a(al), deg(2.4f), deg(4.4f), false, topLeft = pt(cx - rw, oy - rh, s), size = Size(2 * rw * s, 2 * rh * s), style = Stroke(1.8f * s))
    }
}

fun DrawScope.drawLoader_fingerprint(accent: Color, t: Float, s: Float) {
    val pw = 168f; val ph = 168f * 145f / 96f; val cx = 230f; val cy = 225f
    val py = cy - ph / 2f
    val topY = py + 6f; val botY = py + ph - 6f
    val sweep = (t * 0.4f) % 1f
    val scanY = topY + (botY - topY) * sweep
    val matched = sweep > 0.9f
    // dim base print
    fpRidges(accent, cx, cy, if (matched) 0.92f else 0.22f, s)
    // bright scan band
    clipRect(left = 0f, top = (scanY - 19f) * s, right = 460f * s, bottom = (scanY + 19f) * s) {
        fpRidges(accent, cx, cy, 1f, s)
    }
    if (!matched) {
        drawLine(accent.a(0.85f), pt(cx - pw / 2f - 6f, scanY, s), pt(cx + pw / 2f + 6f, scanY, s), strokeWidth = 2f * s)
        drawRect(accent.a(0.12f), topLeft = pt(cx - pw / 2f - 6f, scanY - 13f, s), size = Size((pw + 12f) * s, 13f * s))
    } else {
        val p = (sweep - 0.9f) / 0.1f
        drawCircle(accent.a((1f - p) * 0.6f), pw * (0.5f + p * 0.5f) * s, pt(cx, cy, s), style = Stroke(2f * s))
        val chk = Path().apply {
            moveTo((cx - 16f) * s, cy * s); lineTo((cx - 4f) * s, (cy + 13f) * s); lineTo((cx + 18f) * s, (cy - 12f) * s)
        }
        drawPath(chk, accent.a(1f), style = Stroke(width = 5f * s, cap = StrokeCap.Round))
    }
}

// ---------------- GAMES : gamepad with cycling button presses + wiggling thumbsticks ----------------
fun DrawScope.drawLoader_games(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 206f
    // body
    drawRoundRect(accent.a(0.1f), topLeft = pt(cx - 80f, cy - 32f, s), size = Size(160f * s, 62f * s), cornerRadius = CornerRadius(20f * s))
    drawRoundRect(accent.a(0.9f), topLeft = pt(cx - 80f, cy - 32f, s), size = Size(160f * s, 62f * s), cornerRadius = CornerRadius(20f * s), style = Stroke(2.4f * s))
    // shoulder buttons
    for (sx in floatArrayOf(cx - 52f, cx + 52f))
        drawRoundRect(accent.a(0.6f), topLeft = pt(sx - 14f, cy - 40f, s), size = Size(28f * s, 8f * s), cornerRadius = CornerRadius(4f * s), style = Stroke(2f * s))
    // press sequence
    val seq = arrayOf("du", "dr", "dd", "dl", "by", "bb", "ba", "bx")
    val act = seq[(floor(t * 5f).toInt() % seq.size + seq.size) % seq.size]
    // D-pad
    val dx = cx - 48f; val dy = cy - 6f; val arm = 9f; val th = 8f
    fun dpad(id: String, ox: Float, oy: Float, w: Float, h: Float) {
        val on = act == id
        val tl = pt(dx + ox - w / 2f, dy + oy - h / 2f, s); val sz = Size(w * s, h * s); val cr = CornerRadius(2f * s)
        if (on) drawRoundRect(accent.a(0.9f), topLeft = tl, size = sz, cornerRadius = cr)
        drawRoundRect(accent.a(if (on) 1f else 0.5f), topLeft = tl, size = sz, cornerRadius = cr, style = Stroke(2f * s))
    }
    dpad("du", 0f, -arm, th, 2 * arm); dpad("dd", 0f, arm, th, 2 * arm); dpad("dl", -arm, 0f, 2 * arm, th); dpad("dr", arm, 0f, 2 * arm, th)
    // face buttons
    val fx = cx + 46f; val fy = cy - 4f; val rr = 13f
    val fbtn = arrayOf(Triple("by", 0f, -rr), Triple("bb", rr, 0f), Triple("ba", 0f, rr), Triple("bx", -rr, 0f))
    for ((id, ox, oy) in fbtn) {
        val on = act == id
        if (on) drawCircle(accent.a(0.9f), 6.5f * s, pt(fx + ox, fy + oy, s))
        else drawCircle(accent.a(0.5f), 6.5f * s, pt(fx + ox, fy + oy, s), style = Stroke(2f * s))
    }
    // center buttons
    for (sx in floatArrayOf(cx - 8f, cx + 8f))
        drawRoundRect(accent.a(0.5f), topLeft = pt(sx - 4f, cy - 18f, s), size = Size(8f * s, 5f * s), cornerRadius = CornerRadius(2f * s), style = Stroke(1.6f * s))
    // thumbsticks
    for (st in arrayOf(Triple(cx - 20f, cy + 15f, 0f), Triple(cx + 20f, cy + 15f, 2.1f))) {
        val (sx, sy, phs) = st
        drawCircle(accent.a(0.55f), 8f * s, pt(sx, sy, s), style = Stroke(2f * s))
        val a = t * 2.4f + phs
        drawCircle(accent.a(0.95f), 3.6f * s, pt(sx + cos(a) * 3f, sy + sin(a) * 3f, s))
    }
}

// ---------------- GLOBAL STATS : spinning dot-globe, ticking counter, animated bars ----------------
private fun fmtCommas(n: Int): String {
    val neg = n < 0; val digits = (if (neg) -n else n).toString(); val sb = StringBuilder()
    for (i in digits.indices) { if (i > 0 && (digits.length - i) % 3 == 0) sb.append(','); sb.append(digits[i]) }
    return (if (neg) "-" else "") + sb
}

fun DrawScope.drawLoader_globalstats(accent: Color, t: Float, s: Float) {
    val cx = 230f; val cy = 196f; val n = 9
    val rnd = ArtRnd(4)
    val base = FloatArray(n); val amp = FloatArray(n); val sp = FloatArray(n); val ph = FloatArray(n)
    for (i in 0 until n) { base[i] = 0.3f + rnd.next() * 0.5f; amp[i] = 0.15f + rnd.next() * 0.2f; sp[i] = 0.5f + rnd.next() * 0.6f; ph[i] = rnd.next() * 7f }
    // dot-globe node field
    val gn = Array(16) { i ->
        val yy = 1f - 2f * (i + 0.5f) / 16f; val rr = sqrt(maxOf(0f, 1f - yy * yy)); val th = i * 2.399f
        floatArrayOf(rr * cos(th), yy, rr * sin(th))
    }
    // tiny globe
    val spin = t * 0.8f; val gx = cx - 92f; val gy = cy - 66f; val gr = 18f
    drawCircle(accent.a(0.14f), gr * s, pt(gx, gy, s), style = Stroke(1f * s))
    for (nd in gn) {
        val xx = nd[0] * cos(spin) + nd[2] * sin(spin); val zz = -nd[0] * sin(spin) + nd[2] * cos(spin); val f = (zz + 1f) / 2f
        drawCircle(accent.a(0.2f + 0.6f * f), (0.8f + 1.3f * f) * s, pt(gx + xx * gr, gy - nd[1] * gr, s))
    }
    // big ticking counter
    val tot = fmtCommas(2481002 + floor(t * 137f).toInt())
    loaderText(accent, tot, cx - 56f, cy - 84f, 24f, s, alpha = 0.95f, align = android.graphics.Paint.Align.LEFT, bold = true)
    loaderText(accent, "DEVICES SEEN", cx - 56f, cy - 68f, 9f, s, alpha = 0.5f, align = android.graphics.Paint.Align.LEFT)
    // bars (no top line)
    val span = 236f; val bw = span / n * 0.62f; val baseY = cy + 86f; val leftX = cx - span / 2f
    for (i in 0 until n) {
        val h = 140f * (base[i] + amp[i] * sin(t * sp[i] + ph[i])); val bx = leftX + (i + 0.5f) * (span / n)
        drawRoundRect(accent.a(0.35f + 0.5f * (h / 140f)), topLeft = pt(bx - bw / 2f, baseY - h, s), size = Size(bw * s, h * s), cornerRadius = CornerRadius(3f * s))
    }
    // baseline
    drawLine(accent.a(0.25f), pt(leftX, baseY, s), pt(leftX + span, baseY, s), strokeWidth = 1.5f * s)
    // mini stat rows
    loaderText(accent, "NODES ${1200 + floor(t * 2f).toInt()}", cx + 28f, cy - 62f, 10f, s, alpha = 0.6f, align = android.graphics.Paint.Align.LEFT)
    loaderText(accent, "+${floor(t * 3f).toInt() % 90}/s", cx + 112f, cy - 62f, 10f, s, alpha = 0.6f, align = android.graphics.Paint.Align.RIGHT)
    loaderText(accent, "COUNTRIES 47", cx + 28f, cy - 46f, 10f, s, alpha = 0.45f, align = android.graphics.Paint.Align.LEFT)
}

// ---------------- GUIDE : open book with a flipping page ----------------
private fun ssmooth(a: Float, b: Float, tt: Float): Float {
    val u = ((tt - a) / (b - a)).coerceIn(0f, 1f)
    return u * u * (3f - 2f * u)
}

private const val G_PW = 60f
private const val G_PT = 200f - 132f / 2f   // cy - Ph/2
private const val G_PB = 200f + 132f / 2f

private fun DrawScope.guideContent(accent: Color, x0: Float, w: Float, seed: Int, s: Float) {
    if (seed % 2 == 0) {
        // title block
        drawRect(accent.a(0.5f), topLeft = pt(x0 + 8f, G_PT + 12f, s), size = Size((w - 16f) * s, 7f * s))
        // little leaf/emblem icon
        val px = x0 + w / 2f; val py = G_PT + 44f
        val ico = Path().apply {
            arcTo(Rect((px - 7f) * s, (py - 7f - 7f) * s, (px + 7f) * s, (py - 7f + 7f) * s), 135f, 270f, true)
            lineTo(px * s, py * s); close()
        }
        drawPath(ico, accent.a(0.8f), style = Stroke(1.8f * s))
        drawCircle(accent.a(0.8f), 2.8f * s, pt(px, py - 7f, s))
        // 4 text lines
        for (i in 0 until 4) {
            val frac = if (i % 2 != 0) 0.7f else 1f
            drawLine(accent.a(0.5f), pt(x0 + 9f, G_PT + 64f + i * 9f, s), pt(x0 + 9f + (w - 18f) * frac, G_PT + 64f + i * 9f, s), strokeWidth = 1.4f * s)
        }
    } else {
        for (i in 0 until 9) {
            val frac = if (i % 3 == 2) 0.6f else 1f
            drawLine(accent.a(0.5f), pt(x0 + 9f, G_PT + 16f + i * 11f, s), pt(x0 + 9f + (w - 18f) * frac, G_PT + 16f + i * 11f, s), strokeWidth = 1.4f * s)
        }
    }
}

fun DrawScope.drawLoader_guide(accent: Color, t: Float, s: Float) {
    val cx = 230f; val pw = G_PW; val ph = 132f; val pt_ = G_PT; val pb = G_PB
    // book thickness (back edge)
    drawRoundRect(accent.a(0.25f), topLeft = pt(cx - pw - 3f, pt_ + 3f, s), size = Size((2 * pw + 6f) * s, ph * s), cornerRadius = CornerRadius(4f * s), style = Stroke(1.5f * s))
    // left + right pages
    drawRect(accent.a(0.08f), topLeft = pt(cx - pw, pt_, s), size = Size(2 * pw * s, ph * s))
    drawRect(accent.a(0.9f), topLeft = pt(cx - pw, pt_, s), size = Size(pw * s, ph * s), style = Stroke(2.2f * s))
    drawRect(accent.a(0.9f), topLeft = pt(cx, pt_, s), size = Size(pw * s, ph * s), style = Stroke(2.2f * s))
    val page = floor(t / 1.3f).toInt()
    guideContent(accent, cx - pw, pw, page, s)
    guideContent(accent, cx, pw, page + 1, s)
    // flipping page
    val cyc = (t / 1.3f) % 1f
    val flipT = ssmooth(0f, 0.74f, cyc)
    val ang = flipT * PI_F
    val freeX = cx + pw * cos(ang)
    if (cyc < 0.76f) {
        val curl = 6f * sin(flipT * PI_F)
        val quad = Path().apply {
            moveTo(cx * s, pt_ * s); lineTo(freeX * s, (pt_ + curl) * s); lineTo(freeX * s, (pb - curl) * s); lineTo(cx * s, pb * s); close()
        }
        drawPath(quad, accent.a(0.2f))
        clipPath(quad) {
            guideContent(accent, minOf(cx, freeX), abs(freeX - cx), page + (if (ang < PI_F / 2f) 2 else 1), s)
        }
        drawPath(quad, accent.a(0.9f), style = Stroke(2f * s))
        // leading edge highlight
        drawLine(accent.a(1f), pt(freeX, pt_ + curl, s), pt(freeX, pb - curl, s), strokeWidth = 2.4f * s)
    }
    // spine
    drawLine(accent.a(0.5f), pt(cx, pt_, s), pt(cx, pb, s), strokeWidth = 2f * s)
}
