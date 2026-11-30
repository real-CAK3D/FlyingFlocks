package com.cak3d.biscuitmesh.ui.loaders

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared toolkit for the bespoke native loaders. Every design we signed off in preview was authored
 * as a 460x460 HTML <canvas>; each native port is a near-mechanical transcription of that JS, where
 * every coordinate and radius is multiplied by [DrawScope] scale `s` (= canvasSize / 460) so the art
 * lands in the same place it did in the browser. `t` is true elapsed seconds (see the frame clock in
 * SectionLoader), matching the HTML's `T = (now - t0) / 1000`.
 *
 * Canvas2D -> Compose che/at-a-glance:
 *   fillStyle=AC; globalAlpha=a; arc(px,py,rad); fill()  ->  drawCircle(AC.a(a), rad*s, pt(px,py,s))
 *   stroke circle                                        ->  drawCircle(c, rad*s, ctr, style=Stroke(w*s))
 *   moveTo/lineTo... stroke()                            ->  Path{..}.let { drawPath(it, c, style=Stroke(w*s)) }
 *   single segment                                       ->  drawLine(c, a, b, strokeWidth = w*s)
 *   arc(px,py,rad, startRad, endRad) stroke              ->  drawArc(c, deg(startRad), deg(end-start), false, ...)
 *   fillText                                             ->  loaderText(...)
 *   drawImage(birdSprite)                                ->  drawBird(...)
 */

const val TAU = (2.0 * PI).toFloat()

/** A point in 460-space, scaled to the canvas. */
fun pt(x: Float, y: Float, s: Float) = Offset(x * s, y * s)

/** Alpha-adjusted copy, the globalAlpha of canvas2d. */
fun Color.a(alpha: Float): Color = copy(alpha = alpha.coerceIn(0f, 1f))

/** Radians (canvas arc angles) -> degrees (Compose drawArc). */
fun deg(rad: Float) = (rad * 180f / PI.toFloat())

/** A deterministic LCG matching the `s=(s*1664525+1013904223)>>>0` PRNG used throughout the designs. */
class ArtRnd(seed: Int) {
    private var s = seed.toLong() and 0xffffffffL
    /** 0..1, like `(s>>>8)/16777216`. */
    fun next(): Float {
        s = (s * 1664525L + 1013904223L) and 0xffffffffL
        return (s ushr 8).toFloat() / 16777216f
    }
    fun range(lo: Float, hi: Float) = lo + next() * (hi - lo)
}

/** Monospace canvas text. [px]/[py] and [sizePx] are in 460-space; HTML textBaseline 'middle' is approximated. */
fun DrawScope.loaderText(
    accent: Color,
    text: String,
    px: Float,
    py: Float,
    sizePx: Float,
    s: Float,
    alpha: Float = 1f,
    align: Paint.Align = Paint.Align.CENTER,
    bold: Boolean = false,
) {
    val p = Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.argb(
            (alpha.coerceIn(0f, 1f) * 255).toInt(),
            (accent.red * 255).toInt(), (accent.green * 255).toInt(), (accent.blue * 255).toInt(),
        )
        textSize = sizePx * s
        textAlign = align
        typeface = if (bold) Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) else Typeface.MONOSPACE
    }
    // Canvas text baseline vs HTML 'middle' baseline: nudge down ~0.35em.
    drawContext.canvas.nativeCanvas.drawText(text, px * s, py * s + p.textSize * 0.35f, p)
}

/**
 * A single bird in flight, the native stand-in for the base64 crow sprites in flock / crow-globe.
 * [cx]/[cy]/[sizePx] are 460-space (pre-multiply by `s` at the call site, OR pass scaled values and
 * s=1f). [flap] in -1..1 raises (>0) or lowers (<0) the wingtips; [rot] radians; [flip] mirrors.
 */
fun DrawScope.drawBird(
    accent: Color,
    cx: Float,
    cy: Float,
    sizePx: Float,
    flap: Float,
    rot: Float = 0f,
    flip: Boolean = false,
    alpha: Float = 1f,
) {
    val w = sizePx
    val dir = if (flip) -1f else 1f
    val droop = w * 0.42f * flap
    rotate(deg(rot), Offset(cx, cy)) {
        val wing = Path().apply {
            moveTo(cx - dir * w, cy + droop)
            quadraticBezierTo(cx - dir * w * 0.32f, cy - w * 0.14f, cx, cy)
            quadraticBezierTo(cx + dir * w * 0.32f, cy - w * 0.14f, cx + dir * w, cy + droop)
        }
        drawPath(wing, accent.a(alpha), style = Stroke(width = w * 0.14f))
        drawCircle(accent.a(alpha), w * 0.12f, Offset(cx, cy))
    }
}

/** Convenience: a faint concentric range-ring set, a recurring motif. */
fun DrawScope.ringSet(accent: Color, cx: Float, cy: Float, s: Float, step: Float, count: Int, alpha: Float, w: Float = 1f) {
    for (k in 1..count) drawCircle(accent.a(alpha), step * k * s, Offset(cx * s, cy * s), style = Stroke(w * s))
}

/** Build and stroke a polyline given 460-space points. */
fun DrawScope.strokePath(accent: Color, s: Float, w: Float, alpha: Float, pts: List<Offset>) {
    if (pts.size < 2) return
    val path = Path().apply {
        moveTo(pts[0].x * s, pts[0].y * s)
        for (i in 1 until pts.size) lineTo(pts[i].x * s, pts[i].y * s)
    }
    drawPath(path, accent.a(alpha), style = Stroke(width = w * s))
}
