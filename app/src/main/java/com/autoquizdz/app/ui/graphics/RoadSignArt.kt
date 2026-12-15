package com.autoquizdz.app.ui.graphics

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Centralised road-sign artwork used by the sign library, quizzes, lessons, road situations and
 * the driving simulator. Signs follow the Vienna-Convention / French-derived system used on
 * Algerian roads (Code de la route — loi 01-14, décret 04-381): red-bordered triangles for danger,
 * red-ringed discs for prohibitions, blue discs for obligations, grey end-of-restriction discs with
 * a black diagonal band, the octagonal STOP, the inverted triangle "Cédez le passage", the yellow
 * priority diamond, blue rectangular information signs and yellow temporary (roadworks) signs.
 *
 * Everything is vector-drawn, resolution-independent and allocation-light so it can be rendered
 * every frame inside the simulator.
 */
object SignPalette {
    val Red = Color(0xFFC8102E)
    val Blue = Color(0xFF0055A5)
    val Yellow = Color(0xFFFFCD00)
    val Black = Color(0xFF141414)
    val White = Color(0xFFFFFFFF)
    val Grey = Color(0xFF8A8D91)
    val Green = Color(0xFF00843D)
    val Orange = Color(0xFFF68D2E)
    val Rim = Color(0xFFDADDE1)
}

/** Composable wrapper: draws [code] centred in the available box. */
@Composable
fun RoadSign(code: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = minOf(size.width, size.height)
        drawRoadSign(code, Offset(size.width / 2f, size.height / 2f), s * 0.98f)
    }
}

/** Whether [code] is rendered by [drawRoadSign] (police signals use photographs instead). */
fun isVectorSign(code: String): Boolean = !code.startsWith("PO_")

private val signTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
}
private val signTextPaintCondensed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
}

/** Draws text centred at (x, baseline-centre y). */
fun DrawScope.signText(text: String, x: Float, y: Float, sizePx: Float, color: Color, condensed: Boolean = true) {
    val p = if (condensed) signTextPaintCondensed else signTextPaint
    p.color = android.graphics.Color.argb(
        (color.alpha * 255).toInt(), (color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt()
    )
    p.textSize = sizePx
    val fm = p.fontMetrics
    drawContext.canvas.nativeCanvas.drawText(text, x, y - (fm.ascent + fm.descent) / 2f, p)
}

/**
 * Draws a road sign centred at [c] fitting in a [s] x [s] box.
 */
fun DrawScope.drawRoadSign(code: String, c: Offset, s: Float) {
    val k = SignCtx(this, c.x, c.y, s)
    when {
        code == "PR_STOP" -> k.stop()
        code == "PR_YIELD" -> k.yieldSign()
        code == "PR_STOP_150M" -> k.stop150()
        code == "PR_PRIORITY_ROAD" -> k.priorityDiamond(end = false)
        code == "PR_END_PRIORITY" -> k.priorityDiamond(end = true)
        code == "PR_RIGHT_RULE" -> { k.triangle(SignPalette.White); k.rightRuleCross() }
        code == "PR_NEXT_ONLY" -> { k.triangle(SignPalette.White); k.nextOnlyPriority() }
        code == "PR_TRAM_PRIORITY" -> { k.triangle(SignPalette.White); k.tram() }
        code == "PR_YIELD_ONCOMING" -> { k.prohibitionDisc(); k.oncomingArrows(blueSquare = false) }
        code == "PR_HAVE_ONCOMING" -> { k.blueSquare(); k.oncomingArrows(blueSquare = true) }
        code.startsWith("D_") -> { k.triangle(SignPalette.White); k.dangerPictogram(code) }
        code == "RW_END" -> k.endOfWorks()
        code.startsWith("RW_") -> { k.triangle(SignPalette.Yellow); k.dangerPictogram(code) }
        code == "P_NO_ENTRY" -> k.noEntry()
        code.startsWith("P_SPEED_") -> { k.prohibitionDisc(); k.speedNumber(code.removePrefix("P_SPEED_"), SignPalette.Black) }
        code.startsWith("P_") -> { k.prohibitionDisc(); k.prohibitionPictogram(code) }
        code.startsWith("M_") -> { k.mandatoryDisc(); k.mandatoryPictogram(code) }
        code == "E_MIN_SPEED_30" -> { k.mandatoryDisc(); k.speedNumber("30", SignPalette.White); k.redBar() }
        code == "E_LIGHTS_OFF" -> { k.mandatoryDisc(); k.headlamp(SignPalette.White); k.redBar() }
        code.startsWith("E_") -> k.endSign(code)
        code.startsWith("G_") -> k.guidance(code)
        code.startsWith("PK_") -> k.parking(code)
        code == "TMP_SPEED_40" -> { k.prohibitionDisc(); k.speedNumber("40", SignPalette.Black) }
        code == "TMP_LIGHTS" -> { k.triangle(SignPalette.Yellow); k.trafficLightPicto(0f, 0.1f, 0.42f) }
        code == "TMP_ACCIDENT" -> { k.triangle(SignPalette.Yellow); k.accidentPicto() }
        code.startsWith("TMP_") -> k.temporary(code)
        code.startsWith("MK_") -> k.marking(code)
        code.startsWith("LT_") -> k.lights(code)
        else -> { k.triangle(SignPalette.White); k.genericExclamation() }
    }
}

/** Drawing context in sign-local units: (0,0) is the centre, ±0.5 the box edges. */
private class SignCtx(val d: DrawScope, val cx: Float, val cy: Float, val s: Float) {
    fun X(u: Float) = cx + u * s
    fun Y(v: Float) = cy + v * s
    fun P(u: Float, v: Float) = Offset(X(u), Y(v))
    fun L(v: Float) = v * s
    private val black = SignPalette.Black
    private val white = SignPalette.White
    private val red = SignPalette.Red

    fun path(block: Path.() -> Unit) = Path().apply(block)
    fun Path.m(u: Float, v: Float) = moveTo(X(u), Y(v))
    fun Path.l(u: Float, v: Float) = lineTo(X(u), Y(v))
    fun Path.q(u1: Float, v1: Float, u: Float, v: Float) = quadraticBezierTo(X(u1), Y(v1), X(u), Y(v))
    fun Path.c(u1: Float, v1: Float, u2: Float, v2: Float, u: Float, v: Float) = cubicTo(X(u1), Y(v1), X(u2), Y(v2), X(u), Y(v))

    fun fill(p: Path, col: Color) = d.drawPath(p, col)
    fun stroke(p: Path, col: Color, w: Float, cap: StrokeCap = StrokeCap.Butt) =
        d.drawPath(p, col, style = Stroke(width = L(w), cap = cap, join = StrokeJoin.Round))
    fun line(u1: Float, v1: Float, u2: Float, v2: Float, col: Color, w: Float, cap: StrokeCap = StrokeCap.Butt) =
        d.drawLine(col, P(u1, v1), P(u2, v2), strokeWidth = L(w), cap = cap)
    fun circle(u: Float, v: Float, r: Float, col: Color) = d.drawCircle(col, L(r), P(u, v))
    fun ring(u: Float, v: Float, r: Float, col: Color, w: Float) = d.drawCircle(col, L(r), P(u, v), style = Stroke(L(w)))
    fun rect(u: Float, v: Float, w: Float, h: Float, col: Color, r: Float = 0f) =
        d.drawRoundRect(col, P(u, v), Size(L(w), L(h)), CornerRadius(L(r), L(r)))
    fun text(t: String, u: Float, v: Float, size: Float, col: Color, condensed: Boolean = true) = d.signText(t, X(u), Y(v), L(size), col, condensed)

    /** Soft drop shadow so signs read well on any background. */
    fun shadowCircle(r: Float) = circle(0.012f, 0.018f, r, Color.Black.copy(alpha = 0.18f))

    // ------------------------------------------------------------------ base shapes
    private fun roundedPolygon(pts: List<Pair<Float, Float>>, radius: Float): Path {
        val p = Path()
        val n = pts.size
        for (i in 0 until n) {
            val (x0, y0) = pts[(i - 1 + n) % n]
            val (x1, y1) = pts[i]
            val (x2, y2) = pts[(i + 1) % n]
            val d1 = sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0))
            val d2 = sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1))
            val a = Pair(x1 + (x0 - x1) / d1 * radius, y1 + (y0 - y1) / d1 * radius)
            val b = Pair(x1 + (x2 - x1) / d2 * radius, y1 + (y2 - y1) / d2 * radius)
            if (i == 0) p.m(a.first, a.second) else p.l(a.first, a.second)
            p.q(x1, y1, b.first, b.second)
        }
        p.close()
        return p
    }

    private fun triPts(scale: Float, inverted: Boolean, dy: Float = 0f): List<Pair<Float, Float>> {
        val h = scale * sqrt(3f) / 2f
        return if (!inverted) listOf(0f to (-h * 0.62f + dy), (scale / 2f) to (h * 0.38f + dy), (-scale / 2f) to (h * 0.38f + dy))
        else listOf((-scale / 2f) to (-h * 0.38f + dy), (scale / 2f) to (-h * 0.38f + dy), 0f to (h * 0.62f + dy))
    }

    /** Danger triangle (point up). Pictogram area centre ≈ (0, 0.06). */
    fun triangle(field: Color) {
        fill(roundedPolygon(triPts(1.0f, false, 0.03f), 0.05f), Color.Black.copy(alpha = 0.16f).let { it })
        fill(roundedPolygon(triPts(0.98f, false, 0.0f), 0.05f), SignPalette.Rim)
        fill(roundedPolygon(triPts(0.95f, false, 0.0f), 0.045f), red)
        fill(roundedPolygon(triPts(0.68f, false, 0.0f), 0.02f), field)
    }

    fun prohibitionDisc() {
        shadowCircle(0.49f)
        circle(0f, 0f, 0.49f, SignPalette.Rim)
        circle(0f, 0f, 0.475f, red)
        circle(0f, 0f, 0.38f, white)
    }

    fun mandatoryDisc() {
        shadowCircle(0.49f)
        circle(0f, 0f, 0.49f, white)
        circle(0f, 0f, 0.47f, SignPalette.Blue)
    }

    fun blueSquare(field: Color = SignPalette.Blue) {
        rect(-0.47f, -0.45f, 0.95f, 0.95f, Color.Black.copy(alpha = 0.16f), 0.07f)
        rect(-0.48f, -0.48f, 0.96f, 0.96f, white, 0.07f)
        rect(-0.455f, -0.455f, 0.91f, 0.91f, field, 0.05f)
    }

    fun redBar() = line(-0.29f, -0.29f, 0.29f, 0.29f, red, 0.085f)

    // ------------------------------------------------------------------ priority family
    fun stop() {
        val r = 0.49f
        val pts = (0 until 8).map { i -> val a = PI / 8 + i * PI / 4; (r * cos(a)).toFloat() to (r * sin(a)).toFloat() }
        val shadow = pts.map { it.first + 0.012f to it.second + 0.018f }
        fill(roundedPolygon(shadow, 0.03f), Color.Black.copy(alpha = 0.18f))
        fill(roundedPolygon(pts, 0.03f), white)
        val inner = pts.map { it.first * 0.92f to it.second * 0.92f }
        fill(roundedPolygon(inner, 0.025f), red)
        text("STOP", 0f, 0.005f, 0.30f, white)
    }

    fun yieldSign(dy: Float = 0f, scale: Float = 1f) {
        fill(roundedPolygon(triPts(1.0f * scale, true, 0.03f + dy), 0.05f * scale), Color.Black.copy(alpha = 0.16f))
        fill(roundedPolygon(triPts(0.98f * scale, true, dy), 0.05f * scale), SignPalette.Rim)
        fill(roundedPolygon(triPts(0.95f * scale, true, dy), 0.045f * scale), red)
        fill(roundedPolygon(triPts(0.66f * scale, true, dy), 0.02f * scale), white)
    }

    fun stop150() {
        yieldSign(dy = -0.08f, scale = 0.84f)
        // mini STOP octagon in the triangle
        val r = 0.12f
        val pts = (0 until 8).map { i -> val a = PI / 8 + i * PI / 4; (r * cos(a)).toFloat() to (r * sin(a) - 0.12f).toFloat() }
        fill(roundedPolygon(pts, 0.008f), red)
        text("STOP", 0f, -0.12f, 0.07f, white)
        // distance plate
        rect(-0.24f, 0.33f, 0.48f, 0.15f, black, 0.02f)
        rect(-0.23f, 0.34f, 0.46f, 0.13f, white, 0.015f)
        text("150 m", 0f, 0.405f, 0.10f, black)
    }

    fun priorityDiamond(end: Boolean) {
        val o = listOf(0f to -0.5f, 0.5f to 0f, 0f to 0.5f, -0.5f to 0f)
        fill(roundedPolygon(o.map { it.first + 0.012f to it.second + 0.018f }, 0.04f), Color.Black.copy(alpha = 0.18f))
        fill(roundedPolygon(o, 0.04f), Color(0xFF555555))
        fill(roundedPolygon(o.map { it.first * 0.95f to it.second * 0.95f }, 0.035f), white)
        val inner = o.map { it.first * 0.62f to it.second * 0.62f }
        fill(roundedPolygon(inner, 0.02f), if (end) Color(0xFFE8D58A) else SignPalette.Yellow)
        if (end) {
            val clip = roundedPolygon(o.map { it.first * 0.93f to it.second * 0.93f }, 0.03f)
            d.clipPath(clip) {
                for (i in -3..3) {
                    val off = i * 0.04f
                    line(-0.5f + off, 0.5f + off, 0.5f + off, -0.5f + off, black, 0.016f)
                }
            }
        }
    }

    fun rightRuleCross() {
        // Saint-Andrew-style black cross (intersection with priority to the right)
        val cy = 0.09f
        line(-0.15f, cy - 0.15f, 0.15f, cy + 0.15f, black, 0.085f)
        line(0.15f, cy - 0.15f, -0.15f, cy + 0.15f, black, 0.085f)
    }

    fun nextOnlyPriority() {
        val cy = 0.08f
        // thick vertical (priority road) with thin crossing road
        fill(path { m(-0.045f, cy - 0.22f); l(0.045f, cy - 0.22f); l(0.07f, cy + 0.22f); l(-0.07f, cy + 0.22f); close() }, black)
        line(-0.17f, cy - 0.02f, 0.17f, cy - 0.02f, black, 0.04f)
    }

    fun oncomingArrows(blueSquare: Boolean) {
        if (blueSquare) {
            // C18: large white arrow up (right), smaller red arrow down (left)
            arrowUp(0.13f, 0.30f, -0.30f, 0.11f, white)
            arrowDown(-0.13f, -0.24f, 0.24f, 0.075f, red)
        } else {
            // B15: black arrow down (oncoming, left) has priority, red arrow up (your direction, right)
            arrowDown(-0.11f, -0.25f, 0.25f, 0.08f, black)
            arrowUp(0.11f, 0.25f, -0.25f, 0.08f, red)
        }
    }

    fun arrowUp(u: Float, vBottom: Float, vTop: Float, w: Float, col: Color) {
        val head = w * 1.25f
        fill(path {
            m(u - w / 2, vBottom); l(u - w / 2, vTop + head); l(u - w * 1.15f, vTop + head); l(u, vTop)
            l(u + w * 1.15f, vTop + head); l(u + w / 2, vTop + head); l(u + w / 2, vBottom); close()
        }, col)
    }

    fun arrowDown(u: Float, vTop: Float, vBottom: Float, w: Float, col: Color) {
        val head = w * 1.25f
        fill(path {
            m(u - w / 2, vTop); l(u - w / 2, vBottom - head); l(u - w * 1.15f, vBottom - head); l(u, vBottom)
            l(u + w * 1.15f, vBottom - head); l(u + w / 2, vBottom - head); l(u + w / 2, vTop); close()
        }, col)
    }

    // ------------------------------------------------------------------ danger pictograms
    fun dangerPictogram(code: String) {
        d.scale(1.22f, P(0f, 0.1f)) { dangerPictogramRaw(code) }
    }

    private fun dangerPictogramRaw(code: String) {
        val cy = 0.085f
        when (code) {
            "D_CURVE_R", "D_CURVE_L" -> {
                val m = if (code == "D_CURVE_R") 1f else -1f
                stroke(path { m(-0.06f * m, cy + 0.2f); l(-0.06f * m, cy + 0.0f); c(-0.06f * m, cy - 0.12f, 0.0f, cy - 0.17f, 0.1f * m, cy - 0.17f) }, black, 0.075f)
            }
            "D_DOUBLE_CURVE_R", "D_DOUBLE_CURVE_L" -> {
                val m = if (code == "D_DOUBLE_CURVE_R") 1f else -1f
                stroke(path {
                    m(-0.02f * m, cy + 0.21f); c(-0.02f * m, cy + 0.10f, 0.10f * m, cy + 0.10f, 0.10f * m, cy + 0.02f)
                    c(0.10f * m, cy - 0.07f, -0.09f * m, cy - 0.05f, -0.09f * m, cy - 0.14f); l(-0.09f * m, cy - 0.19f)
                }, black, 0.065f)
            }
            "D_STEEP_DOWN", "D_STEEP_UP" -> {
                val down = code == "D_STEEP_DOWN"
                fill(path {
                    if (down) { m(-0.22f, cy - 0.02f); l(0.22f, cy + 0.18f); l(-0.22f, cy + 0.18f) }
                    else { m(-0.22f, cy + 0.18f); l(0.22f, cy - 0.02f); l(0.22f, cy + 0.18f) }
                    close()
                }, black)
                text("10%", if (down) 0.06f else -0.06f, cy - 0.09f, 0.11f, black)
            }
            "D_NARROW_BOTH", "RW_NARROW" -> {
                stroke(path { m(-0.12f, cy + 0.21f); l(-0.12f, cy + 0.07f); l(-0.05f, cy - 0.04f); l(-0.05f, cy - 0.19f) }, black, 0.05f)
                stroke(path { m(0.12f, cy + 0.21f); l(0.12f, cy + 0.07f); l(0.05f, cy - 0.04f); l(0.05f, cy - 0.19f) }, black, 0.05f)
            }
            "D_NARROW_R", "RW_LANE_CLOSED" -> {
                line(-0.1f, cy + 0.21f, -0.1f, cy - 0.19f, black, 0.05f)
                stroke(path { m(0.12f, cy + 0.21f); l(0.12f, cy + 0.07f); l(0.02f, cy - 0.04f); l(0.02f, cy - 0.19f) }, black, 0.05f)
            }
            "D_SLIPPERY", "RW_SLIPPERY" -> {
                carRear(0f, cy - 0.06f, 0.22f, black, tilt = -12f)
                stroke(path { m(-0.11f, cy + 0.21f); c(-0.15f, cy + 0.14f, -0.03f, cy + 0.12f, -0.08f, cy + 0.05f) }, black, 0.025f)
                stroke(path { m(0.07f, cy + 0.21f); c(0.03f, cy + 0.14f, 0.15f, cy + 0.12f, 0.10f, cy + 0.05f) }, black, 0.025f)
            }
            "D_BUMP", "RW_BUMP" -> {
                fill(path { m(-0.24f, cy + 0.17f); l(-0.13f, cy + 0.17f); c(-0.07f, cy - 0.02f, 0.07f, cy - 0.02f, 0.13f, cy + 0.17f); l(0.24f, cy + 0.17f); l(0.24f, cy + 0.2f); l(-0.24f, cy + 0.2f); close() }, black)
            }
            "D_PEDESTRIAN" -> {
                for (i in 0..3) fill(path {
                    val v = cy + 0.13f + i * 0.0f
                    m(-0.22f + i * 0.115f, v + 0.07f); l(-0.16f + i * 0.115f, v + 0.07f); l(-0.14f + i * 0.115f, v); l(-0.20f + i * 0.115f, v); close()
                }, black)
                walker(0f, cy - 0.03f, 0.28f, black)
            }
            "D_CHILDREN" -> {
                walker(-0.08f, cy - 0.01f, 0.30f, black)
                walker(0.1f, cy + 0.04f, 0.22f, black, mirror = false)
            }
            "D_TWO_WAY" -> {
                arrowDown(-0.07f, cy - 0.21f, cy + 0.2f, 0.05f, black)
                arrowUp(0.07f, cy + 0.21f, cy - 0.2f, 0.05f, black)
            }
            "D_TRAFFIC_LIGHT_AHEAD" -> trafficLightPicto(0f, cy, 0.38f)
            "D_RAIL_GUARDED" -> {
                // barrier gate: fence with posts
                rect(-0.2f, cy - 0.06f, 0.4f, 0.05f, black)
                rect(-0.2f, cy + 0.06f, 0.4f, 0.05f, black)
                for (u in listOf(-0.19f, -0.06f, 0.07f, 0.17f)) rect(u, cy - 0.12f, 0.035f, 0.3f, black)
            }
            "D_RAIL_UNGUARDED" -> steamTrain(0f, cy + 0.04f)
            "RW_MEN_AT_WORK" -> {
                // worker with shovel and spoil heap
                fill(path { m(0.02f, cy + 0.20f); q(0.12f, cy + 0.05f, 0.24f, cy + 0.20f); close() }, black)
                circle(-0.07f, cy - 0.14f, 0.04f, black)
                stroke(path { m(-0.08f, cy - 0.09f); l(-0.04f, cy + 0.03f) }, black, 0.06f, StrokeCap.Round)
                stroke(path { m(-0.04f, cy + 0.03f); l(-0.11f, cy + 0.19f) }, black, 0.045f, StrokeCap.Round)
                stroke(path { m(-0.04f, cy + 0.03f); l(0.01f, cy + 0.19f) }, black, 0.045f, StrokeCap.Round)
                stroke(path { m(-0.07f, cy - 0.05f); l(0.05f, cy + 0.02f) }, black, 0.035f, StrokeCap.Round)
                line(0.05f, cy + 0.02f, 0.11f, cy + 0.14f, black, 0.02f)
                fill(path { m(0.09f, cy + 0.12f); l(0.15f, cy + 0.15f); l(0.12f, cy + 0.19f); close() }, black)
            }
            "RW_GRAVEL" -> {
                carRear(0f, cy + 0.06f, 0.2f, black)
                listOf(-0.16f to cy - 0.10f, -0.07f to cy - 0.16f, 0.04f to cy - 0.13f, 0.14f to cy - 0.09f, -0.02f to cy - 0.05f, 0.1f to cy - 0.17f)
                    .forEach { (u, v) -> circle(u, v, 0.022f, black) }
            }
            "RW_TRUCKS" -> {
                truckSide(0f, cy + 0.04f, 0.42f, black)
            }
            else -> genericExclamation()
        }
    }

    fun genericExclamation() {
        rect(-0.03f, -0.07f, 0.06f, 0.2f, black, 0.02f)
        circle(0f, 0.2f, 0.035f, black)
    }

    fun trafficLightPicto(u: Float, v: Float, h: Float) {
        val w = h * 0.38f
        rect(u - w / 2, v - h / 2, w, h, black, w * 0.25f)
        val r = w * 0.32f
        circle(u, v - h * 0.3f, r, Color(0xFFE4002B))
        circle(u, v, r, Color(0xFFFFB000))
        circle(u, v + h * 0.3f, r, Color(0xFF00A651))
    }

    fun accidentPicto() {
        val cy = 0.08f
        d.rotate(-25f, P(-0.07f, cy)) { carSide(-0.07f, cy, 0.2f, black) }
        d.rotate(20f, P(0.09f, cy + 0.06f)) { carSide(0.09f, cy + 0.06f, 0.2f, black) }
    }

    fun walker(u: Float, v: Float, h: Float, col: Color, mirror: Boolean = false) {
        val m = if (mirror) -1f else 1f
        circle(u + 0.02f * m * h / 0.3f, v - h * 0.43f, h * 0.11f, col)
        stroke(path { m(u + 0.015f * m, v - h * 0.28f); l(u - 0.01f * m, v + h * 0.05f) }, col, h * 0.2f, StrokeCap.Round)
        stroke(path { m(u - 0.01f * m, v + h * 0.03f); l(u - h * 0.2f * m, v + h * 0.47f) }, col, h * 0.13f, StrokeCap.Round)
        stroke(path { m(u - 0.01f * m, v + h * 0.03f); l(u + h * 0.08f * m, v + h * 0.22f); l(u + h * 0.18f * m, v + h * 0.47f) }, col, h * 0.13f, StrokeCap.Round)
        stroke(path { m(u + 0.01f * m, v - h * 0.22f); l(u - h * 0.2f * m, v - h * 0.02f) }, col, h * 0.09f, StrokeCap.Round)
        stroke(path { m(u + 0.01f * m, v - h * 0.22f); l(u + h * 0.18f * m, v - h * 0.06f) }, col, h * 0.09f, StrokeCap.Round)
    }

    fun carRear(u: Float, v: Float, w: Float, col: Color, tilt: Float = 0f) {
        d.rotate(tilt, P(u, v)) {
            fill(path {
                m(u - w * 0.5f, v + w * 0.22f); l(u - w * 0.5f, v - w * 0.02f); l(u - w * 0.36f, v - w * 0.1f)
                l(u - w * 0.26f, v - w * 0.36f); l(u + w * 0.26f, v - w * 0.36f); l(u + w * 0.36f, v - w * 0.1f)
                l(u + w * 0.5f, v - w * 0.02f); l(u + w * 0.5f, v + w * 0.22f); close()
            }, col)
            rect(u - w * 0.46f, v + w * 0.2f, w * 0.16f, w * 0.12f, col)
            rect(u + w * 0.3f, v + w * 0.2f, w * 0.16f, w * 0.12f, col)
            rect(u - w * 0.21f, v - w * 0.31f, w * 0.42f, w * 0.15f, white, w * 0.02f)
        }
    }

    fun carFront(u: Float, v: Float, w: Float, col: Color) {
        fill(path {
            m(u - w * 0.5f, v + w * 0.25f); l(u - w * 0.5f, v); l(u - w * 0.38f, v - w * 0.08f); l(u - w * 0.3f, v - w * 0.34f)
            l(u + w * 0.3f, v - w * 0.34f); l(u + w * 0.38f, v - w * 0.08f); l(u + w * 0.5f, v); l(u + w * 0.5f, v + w * 0.25f); close()
        }, col)
        rect(u - w * 0.24f, v - w * 0.29f, w * 0.48f, w * 0.17f, white, w * 0.02f)
        circle(u - w * 0.34f, v + w * 0.07f, w * 0.06f, white)
        circle(u + w * 0.34f, v + w * 0.07f, w * 0.06f, white)
        rect(u - w * 0.47f, v + w * 0.23f, w * 0.16f, w * 0.13f, col)
        rect(u + w * 0.31f, v + w * 0.23f, w * 0.16f, w * 0.13f, col)
    }

    fun truckFront(u: Float, v: Float, w: Float, col: Color) {
        rect(u - w * 0.45f, v - w * 0.55f, w * 0.9f, w * 0.75f, col, w * 0.06f)
        rect(u - w * 0.36f, v - w * 0.46f, w * 0.72f, w * 0.26f, white, w * 0.03f)
        rect(u - w * 0.45f, v + w * 0.18f, w * 0.2f, w * 0.16f, col)
        rect(u + w * 0.25f, v + w * 0.18f, w * 0.2f, w * 0.16f, col)
        circle(u - w * 0.3f, v + w * 0.02f, w * 0.06f, white)
        circle(u + w * 0.3f, v + w * 0.02f, w * 0.06f, white)
    }

    fun carSide(u: Float, v: Float, w: Float, col: Color) {
        fill(path {
            m(u - w * 0.5f, v + w * 0.1f); l(u - w * 0.5f, v - w * 0.05f); l(u - w * 0.3f, v - w * 0.1f); l(u - w * 0.18f, v - w * 0.3f)
            l(u + w * 0.18f, v - w * 0.3f); l(u + w * 0.32f, v - w * 0.1f); l(u + w * 0.5f, v - w * 0.07f); l(u + w * 0.5f, v + w * 0.1f); close()
        }, col)
        circle(u - w * 0.3f, v + w * 0.12f, w * 0.12f, col)
        circle(u + w * 0.3f, v + w * 0.12f, w * 0.12f, col)
        circle(u - w * 0.3f, v + w * 0.12f, w * 0.05f, white)
        circle(u + w * 0.3f, v + w * 0.12f, w * 0.05f, white)
    }

    fun truckSide(u: Float, v: Float, w: Float, col: Color) {
        rect(u - w * 0.5f, v - w * 0.3f, w * 0.66f, w * 0.36f, col, w * 0.02f)
        fill(path { m(u + w * 0.19f, v + w * 0.06f); l(u + w * 0.19f, v - w * 0.22f); l(u + w * 0.38f, v - w * 0.22f); l(u + w * 0.5f, v - w * 0.06f); l(u + w * 0.5f, v + w * 0.06f); close() }, col)
        rect(u + w * 0.25f, v - w * 0.18f, w * 0.12f, w * 0.1f, white, w * 0.01f)
        for (cxw in listOf(-0.36f, -0.2f, 0.36f)) { circle(u + w * cxw, v + w * 0.09f, w * 0.08f, col); circle(u + w * cxw, v + w * 0.09f, w * 0.03f, white) }
    }

    fun steamTrain(u: Float, v: Float) {
        rect(u - 0.2f, v - 0.06f, 0.26f, 0.12f, black)                   // boiler
        rect(u + 0.06f, v - 0.15f, 0.14f, 0.21f, black)                   // cab
        rect(u + 0.08f, v - 0.12f, 0.08f, 0.06f, white)
        rect(u - 0.16f, v - 0.15f, 0.05f, 0.09f, black)                   // chimney
        fill(path { m(u - 0.2f, v + 0.06f); l(u - 0.25f, v + 0.12f); l(u - 0.2f, v + 0.12f); close() }, black)
        for (cw in listOf(-0.15f, -0.05f, 0.05f, 0.15f)) circle(u + cw, v + 0.1f, 0.04f, black)
        line(u - 0.25f, v + 0.155f, u + 0.22f, v + 0.155f, black, 0.012f)
    }

    fun tram() {
        val cy = 0.1f
        rect(-0.13f, cy - 0.17f, 0.26f, 0.3f, black, 0.04f)
        rect(-0.1f, cy - 0.13f, 0.2f, 0.1f, white, 0.01f)
        line(0f, cy - 0.17f, 0f, cy - 0.24f, black, 0.015f)
        line(-0.06f, cy - 0.24f, 0.06f, cy - 0.24f, black, 0.015f)
        circle(-0.07f, cy + 0.06f, 0.025f, white); circle(0.07f, cy + 0.06f, 0.025f, white)
        line(-0.2f, cy + 0.17f, 0.2f, cy + 0.17f, black, 0.02f)
    }

    // ------------------------------------------------------------------ prohibition
    fun noEntry() {
        shadowCircle(0.49f)
        circle(0f, 0f, 0.49f, SignPalette.Rim)
        circle(0f, 0f, 0.475f, red)
        rect(-0.33f, -0.075f, 0.66f, 0.15f, white, 0.01f)
    }

    fun speedNumber(n: String, col: Color) {
        val size = if (n.length >= 3) 0.29f else 0.38f
        text(n, 0f, 0.01f, size, col)
    }

    fun prohibitionPictogram(code: String) {
        when (code) {
            "P_CLOSED_BOTH" -> Unit
            "P_NO_LEFT", "P_NO_RIGHT" -> {
                val m = if (code == "P_NO_RIGHT") 1f else -1f
                stroke(path { m(-0.06f * m, 0.24f); l(-0.06f * m, -0.02f); q(-0.06f * m, -0.09f, 0.01f * m, -0.09f); l(0.06f * m, -0.09f) }, black, 0.075f)
                fill(path { m(0.04f * m, -0.19f); l(0.2f * m, -0.09f); l(0.04f * m, 0.01f); close() }, black)
                redBar()
            }
            "P_NO_UTURN" -> {
                stroke(path { m(0.1f, 0.24f); l(0.1f, -0.05f); c(0.1f, -0.2f, -0.12f, -0.2f, -0.12f, -0.05f); l(-0.12f, 0.06f) }, black, 0.065f)
                fill(path { m(-0.21f, 0.04f); l(-0.03f, 0.04f); l(-0.12f, 0.18f); close() }, black)
                redBar()
            }
            "P_NO_OVERTAKE" -> {
                carFront(-0.13f, 0.03f, 0.22f, red)
                carFront(0.13f, 0.03f, 0.22f, black)
            }
            "P_NO_OVERTAKE_TRUCK" -> {
                truckFront(-0.13f, 0.05f, 0.24f, red)
                carFront(0.14f, 0.05f, 0.2f, black)
            }
            "P_NO_HORN" -> { horn(black); redBar() }
            "P_NO_TRUCKS" -> truckSide(0f, 0.03f, 0.5f, black)
            "P_MIN_DIST_70" -> {
                truckSide(0f, -0.1f, 0.38f, black)
                line(-0.2f, 0.12f, 0.2f, 0.12f, black, 0.02f)
                fill(path { m(-0.24f, 0.12f); l(-0.18f, 0.08f); l(-0.18f, 0.16f); close() }, black)
                fill(path { m(0.24f, 0.12f); l(0.18f, 0.08f); l(0.18f, 0.16f); close() }, black)
                text("70 m", 0f, 0.24f, 0.11f, black)
            }
            else -> genericExclamation()
        }
    }

    fun horn(col: Color) {
        fill(path { m(-0.22f, -0.05f); l(0.02f, -0.05f); l(0.2f, -0.16f); l(0.2f, 0.16f); l(0.02f, 0.05f); l(-0.22f, 0.05f); close() }, col)
        rect(-0.25f, -0.08f, 0.05f, 0.16f, col, 0.01f)
    }

    // ------------------------------------------------------------------ end of restriction
    fun endSign(code: String) {
        shadowCircle(0.49f)
        circle(0f, 0f, 0.49f, Color(0xFFBDBDBD))
        circle(0f, 0f, 0.475f, white)
        val grey = SignPalette.Grey
        when (code) {
            "E_SPEED_50" -> speedNumber("50", grey)
            "E_SPEED_80" -> speedNumber("80", grey)
            "E_NO_OVERTAKE" -> { carFront(-0.13f, 0.03f, 0.22f, grey); carFront(0.13f, 0.03f, 0.22f, grey) }
            "E_NO_OVERTAKE_TRUCK" -> { truckFront(-0.13f, 0.05f, 0.24f, grey); carFront(0.14f, 0.05f, 0.2f, grey) }
            "E_NO_HORN" -> horn(grey)
            else -> Unit
        }
        // diagonal band of thin black lines (bottom-left to top-right), clipped to the disc
        val disc = Path().apply { addOval(androidx.compose.ui.geometry.Rect(X(-0.47f), Y(-0.47f), X(0.47f), Y(0.47f))) }
        d.clipPath(disc) {
            for (i in -2..2) {
                val o = i * 0.032f
                line(-0.5f + o, 0.5f + o, 0.5f + o, -0.5f + o, black, 0.013f)
            }
        }
    }

    // ------------------------------------------------------------------ mandatory
    fun mandatoryPictogram(code: String) {
        when (code) {
            "M_STRAIGHT" -> arrowUp(0f, 0.28f, -0.28f, 0.11f, white)
            "M_TURN_R", "M_TURN_L" -> {
                val m = if (code == "M_TURN_R") 1f else -1f
                stroke(path { m(-0.07f * m, 0.28f); l(-0.07f * m, -0.0f); q(-0.07f * m, -0.1f, 0.03f * m, -0.1f); l(0.08f * m, -0.1f) }, white, 0.11f)
                fill(path { m(0.06f * m, -0.24f); l(0.27f * m, -0.1f); l(0.06f * m, 0.04f); close() }, white)
            }
            "M_KEEP_R" -> {
                d.rotate(135f, P(0f, 0f)) { arrowUp(0f, 0.27f, -0.27f, 0.11f, white) }
            }
            "M_ROUNDABOUT" -> {
                val r = 0.205f
                for (i in 0 until 3) {
                    val a0 = 100f + i * 120f
                    val sweep = -78f
                    val arc = Path().apply {
                        arcTo(androidx.compose.ui.geometry.Rect(X(-r), Y(-r), X(r), Y(r)), a0, sweep, true)
                    }
                    stroke(arc, white, 0.075f)
                    val a1 = Math.toRadians((a0 + sweep).toDouble()).toFloat()
                    val px = r * cos(a1); val py = r * sin(a1)
                    val tx = sin(a1); val ty = -cos(a1)          // anticlockwise tangent (screen space)
                    val rx = cos(a1); val ry = sin(a1)
                    fill(path {
                        m(px + tx * 0.12f, py + ty * 0.12f)
                        l(px + rx * 0.085f, py + ry * 0.085f)
                        l(px - rx * 0.085f, py - ry * 0.085f); close()
                    }, white)
                }
            }
            "M_MIN_SPEED_30" -> speedNumber("30", white)
            "M_CYCLE_LANE" -> bicycle(white)
            "M_PEDESTRIAN_PATH" -> walker(0f, 0.02f, 0.5f, white)
            "M_SNOW_CHAINS" -> {
                ring(0f, 0f, 0.22f, white, 0.08f)
                for (i in 0 until 8) {
                    val a = (i * PI / 4).toFloat()
                    line(0.13f * cos(a), 0.13f * sin(a), 0.3f * cos(a), 0.3f * sin(a), white, 0.03f)
                }
            }
            "M_LIGHTS_ON" -> headlamp(white)
            else -> arrowUp(0f, 0.28f, -0.28f, 0.11f, white)
        }
    }

    fun bicycle(col: Color) {
        ring(-0.16f, 0.1f, 0.11f, col, 0.03f)
        ring(0.16f, 0.1f, 0.11f, col, 0.03f)
        stroke(path { m(-0.16f, 0.1f); l(-0.04f, -0.08f); l(0.1f, -0.08f); l(0.16f, 0.1f); m(-0.04f, -0.08f); l(0.02f, 0.1f); l(0.1f, -0.08f); m(-0.06f, -0.12f); l(0.0f, -0.12f); m(0.1f, -0.08f); l(0.08f, -0.15f); l(0.13f, -0.15f) }, col, 0.03f, StrokeCap.Round)
    }

    fun headlamp(col: Color) {
        fill(path { m(-0.02f, -0.15f); c(-0.2f, -0.15f, -0.2f, 0.15f, -0.02f, 0.15f); close() }, col)
        for (i in 0..4) {
            val v = -0.12f + i * 0.06f
            line(0.02f, v, 0.2f, v + 0.05f, col, 0.03f)
        }
    }

    // ------------------------------------------------------------------ guidance / information
    fun guidance(code: String) {
        when (code) {
            "G_CITY_START", "G_CITY_END" -> {
                rect(-0.49f, -0.3f, 0.98f, 0.6f, Color.Black.copy(alpha = 0.15f), 0.04f)
                rect(-0.5f, -0.31f, 1f, 0.6f, white, 0.04f)
                d.drawRoundRect(red, P(-0.47f, -0.28f), Size(L(0.94f), L(0.54f)), CornerRadius(L(0.03f)), style = Stroke(L(0.04f)))
                text("الجزائر", 0f, -0.08f, 0.17f, black, condensed = false)
                text("ALGER", 0f, 0.12f, 0.15f, black)
                if (code == "G_CITY_END") line(-0.43f, 0.22f, 0.43f, -0.22f, red, 0.06f)
            }
            "G_HIGHWAY_START", "G_HIGHWAY_END" -> {
                blueSquare()
                // motorway pictogram: carriageways passing under a bridge
                rect(-0.32f, -0.2f, 0.64f, 0.08f, white)
                fill(path { m(-0.08f, -0.12f); l(-0.27f, 0.32f); l(-0.15f, 0.32f); l(-0.02f, -0.12f); close() }, white)
                fill(path { m(0.08f, -0.12f); l(0.27f, 0.32f); l(0.15f, 0.32f); l(0.02f, -0.12f); close() }, white)
                rect(-0.006f, 0.0f, 0.012f, 0.06f, white); rect(-0.006f, 0.12f, 0.012f, 0.08f, white)
                if (code == "G_HIGHWAY_END") line(-0.36f, 0.36f, 0.36f, -0.36f, red, 0.07f)
            }
            "G_PARKING" -> { blueSquare(); text("P", 0f, 0.02f, 0.62f, white) }
            "G_HOSPITAL" -> { blueSquare(); text("H", 0f, 0.02f, 0.62f, white) }
            "G_ONE_WAY" -> { blueSquare(); arrowUp(0f, 0.34f, -0.34f, 0.13f, white) }
            "G_DEAD_END" -> {
                blueSquare()
                rect(-0.07f, -0.12f, 0.14f, 0.46f, white)
                rect(-0.24f, -0.3f, 0.48f, 0.15f, red)
            }
            "G_PED_CROSSING" -> {
                blueSquare()
                fill(roundedPolygon(listOf(0f to -0.38f, 0.38f to 0.3f, -0.38f to 0.3f), 0.03f), white)
                for (i in 0..3) rect(-0.25f + i * 0.13f, 0.2f, 0.07f, 0.06f, black)
                walker(0.0f, 0.0f, 0.34f, black)
            }
            "G_BUS_STOP" -> {
                blueSquare()
                rect(-0.3f, -0.22f, 0.6f, 0.36f, white, 0.06f)
                rect(-0.26f, -0.17f, 0.52f, 0.14f, SignPalette.Blue, 0.02f)
                circle(-0.17f, 0.15f, 0.06f, white); circle(0.17f, 0.15f, 0.06f, white)
                text("BUS", 0f, 0.29f, 0.11f, white)
            }
            "G_FUEL" -> {
                blueSquare()
                rect(-0.3f, -0.3f, 0.6f, 0.6f, white, 0.02f)
                rect(-0.16f, -0.2f, 0.2f, 0.4f, black, 0.02f)
                rect(-0.13f, -0.16f, 0.14f, 0.1f, white)
                stroke(path { m(0.04f, -0.12f); l(0.12f, -0.06f); l(0.12f, 0.12f); l(0.17f, 0.12f); l(0.17f, -0.1f) }, black, 0.025f)
                rect(-0.2f, 0.18f, 0.28f, 0.04f, black)
            }
            "G_SOS_PHONE" -> {
                blueSquare()
                rect(-0.3f, -0.3f, 0.6f, 0.6f, white, 0.02f)
                fill(path { m(-0.16f, -0.06f); q(0f, -0.2f, 0.16f, -0.06f); l(0.12f, 0.0f); q(0f, -0.08f, -0.12f, 0.0f); close() }, black)
                rect(-0.09f, -0.02f, 0.18f, 0.12f, black, 0.02f)
                text("SOS", 0f, 0.2f, 0.12f, red)
            }
            else -> { blueSquare(); text("i", 0f, 0.02f, 0.5f, white) }
        }
    }

    // ------------------------------------------------------------------ parking
    private fun parkingDisc(cx: Float = 0f, cy: Float = 0f, r: Float = 0.49f) {
        circle(cx + 0.012f, cy + 0.018f, r, Color.Black.copy(alpha = 0.18f))
        circle(cx, cy, r, SignPalette.Rim)
        circle(cx, cy, r * 0.97f, red)
        circle(cx, cy, r * 0.76f, SignPalette.Blue)
    }

    fun parking(code: String) {
        when (code) {
            "PK_NO_PARKING" -> { parkingDisc(); line(-0.27f, -0.27f, 0.27f, 0.27f, red, 0.09f) }
            "PK_NO_STOP_PARK" -> { parkingDisc(); line(-0.27f, -0.27f, 0.27f, 0.27f, red, 0.09f); line(0.27f, -0.27f, -0.27f, 0.27f, red, 0.09f) }
            "PK_ALT_1_15" -> { parkingDisc(); line(-0.27f, -0.27f, 0.27f, 0.27f, red, 0.09f); rect(-0.03f, -0.2f, 0.06f, 0.4f, white) }
            "PK_ALT_16_31" -> { parkingDisc(); line(-0.27f, -0.27f, 0.27f, 0.27f, red, 0.09f); rect(-0.1f, -0.2f, 0.06f, 0.4f, white); rect(0.04f, -0.2f, 0.06f, 0.4f, white) }
            "PK_BEFORE_AFTER" -> {
                parkingDisc(cy = -0.1f, r = 0.38f); line(-0.21f, -0.31f, 0.21f, 0.11f, red, 0.07f)
                rect(-0.3f, 0.32f, 0.6f, 0.16f, white, 0.02f)
                d.drawRoundRect(black, P(-0.3f, 0.32f), Size(L(0.6f), L(0.16f)), CornerRadius(L(0.02f)), style = Stroke(L(0.01f)))
                arrowUp(-0.1f, 0.46f, 0.34f, 0.03f, black); arrowDown(0.1f, 0.34f, 0.46f, 0.03f, black)
            }
            "PK_ZONE_NO_PARK", "PK_END_ZONE" -> {
                rect(-0.42f, -0.5f, 0.84f, 1f, Color.Black.copy(alpha = 0.15f), 0.04f)
                rect(-0.43f, -0.5f, 0.86f, 0.99f, white, 0.04f)
                d.drawRoundRect(Color(0xFF9E9E9E), P(-0.43f, -0.5f), Size(L(0.86f), L(0.99f)), CornerRadius(L(0.04f)), style = Stroke(L(0.012f)))
                parkingDisc(cy = -0.12f, r = 0.3f); line(-0.165f, -0.285f, 0.165f, 0.045f, red, 0.06f)
                text("ZONE", 0f, 0.33f, 0.17f, black)
                if (code == "PK_END_ZONE") for (i in -2..2) line(-0.38f + i * 0.03f, 0.44f + i * 0.03f, 0.38f + i * 0.03f, -0.44f + i * 0.03f, black, 0.012f)
            }
            "PK_DISABLED" -> {
                blueSquare(); text("P", -0.13f, -0.06f, 0.5f, white)
                // wheelchair symbol
                circle(0.2f, -0.2f, 0.04f, white)
                stroke(path { m(0.19f, -0.14f); l(0.19f, 0.02f); l(0.3f, 0.02f); l(0.33f, 0.12f) }, white, 0.035f, StrokeCap.Round)
                ring(0.16f, 0.12f, 0.1f, white, 0.03f)
            }
            "PK_PAID" -> {
                blueSquare(); text("P", 0f, -0.06f, 0.52f, white)
                rect(-0.34f, 0.22f, 0.68f, 0.16f, white, 0.02f)
                text("PAYANT", 0f, 0.3f, 0.12f, SignPalette.Blue)
            }
            "PK_EMERGENCY_BAY" -> {
                blueSquare()
                text("SOS", 0f, -0.18f, 0.2f, white)
                carSide(0f, 0.1f, 0.5f, white)
            }
            else -> { parkingDisc(); line(-0.27f, -0.27f, 0.27f, 0.27f, red, 0.09f) }
        }
    }

    // ------------------------------------------------------------------ roadworks & temporary
    fun endOfWorks() {
        rect(-0.47f, -0.33f, 0.96f, 0.66f, Color.Black.copy(alpha = 0.15f), 0.04f)
        rect(-0.48f, -0.34f, 0.96f, 0.66f, SignPalette.Yellow, 0.04f)
        d.drawRoundRect(black, P(-0.46f, -0.32f), Size(L(0.92f), L(0.62f)), CornerRadius(L(0.03f)), style = Stroke(L(0.02f)))
        text("نهاية الأشغال", 0f, -0.1f, 0.14f, black, condensed = false)
        text("FIN DE CHANTIER", 0f, 0.13f, 0.11f, black)
    }

    fun temporary(code: String) {
        when (code) {
            "TMP_CONE" -> {
                fill(path { m(-0.05f, -0.4f); l(0.05f, -0.4f); l(0.2f, 0.32f); l(-0.2f, 0.32f); close() }, SignPalette.Red)
                fill(path { m(-0.085f, -0.2f); l(0.085f, -0.2f); l(0.115f, -0.05f); l(-0.115f, -0.05f); close() }, white)
                fill(path { m(-0.14f, 0.07f); l(0.14f, 0.07f); l(0.17f, 0.2f); l(-0.17f, 0.2f); close() }, white)
                rect(-0.3f, 0.3f, 0.6f, 0.08f, Color(0xFF263238), 0.02f)
            }
            "TMP_BARRIER" -> {
                rect(-0.48f, -0.14f, 0.96f, 0.24f, white, 0.02f)
                d.drawContext.canvas.save()
                d.drawContext.canvas.clipRect(X(-0.48f), Y(-0.14f), X(0.48f), Y(0.1f))
                var u = -0.6f
                while (u < 0.6f) {
                    fill(path { m(u, 0.1f); l(u + 0.1f, 0.1f); l(u + 0.22f, -0.14f); l(u + 0.12f, -0.14f); close() }, red)
                    u += 0.2f
                }
                d.drawContext.canvas.restore()
                rect(-0.42f, 0.1f, 0.05f, 0.3f, Color(0xFF424242)); rect(0.37f, 0.1f, 0.05f, 0.3f, Color(0xFF424242))
            }
            "TMP_MANUAL_ALT" -> {
                line(-0.17f, 0.05f, -0.17f, 0.46f, Color(0xFF424242), 0.035f)
                line(0.17f, 0.05f, 0.17f, 0.46f, Color(0xFF424242), 0.035f)
                circle(-0.17f, -0.14f, 0.2f, white); circle(-0.17f, -0.14f, 0.18f, red)
                circle(0.17f, -0.14f, 0.2f, white); circle(0.17f, -0.14f, 0.18f, SignPalette.Green)
            }
            "TMP_CHEVRON" -> {
                rect(-0.48f, -0.25f, 0.96f, 0.5f, white, 0.03f)
                for (i in 0..2) {
                    val u = -0.3f + i * 0.25f
                    fill(path { m(u, -0.2f); l(u + 0.12f, -0.2f); l(u + 0.24f, 0f); l(u + 0.12f, 0.2f); l(u, 0.2f); l(u + 0.12f, 0f); close() }, red)
                }
                d.drawRoundRect(red, P(-0.48f, -0.25f), Size(L(0.96f), L(0.5f)), CornerRadius(L(0.03f)), style = Stroke(L(0.02f)))
            }
            "TMP_DEVIATION" -> {
                rect(-0.49f, -0.3f, 0.98f, 0.6f, SignPalette.Yellow, 0.04f)
                d.drawRoundRect(black, P(-0.47f, -0.28f), Size(L(0.94f), L(0.56f)), CornerRadius(L(0.03f)), style = Stroke(L(0.02f)))
                text("انحراف", 0.0f, -0.11f, 0.15f, black, condensed = false)
                text("DEVIATION", -0.05f, 0.12f, 0.12f, black)
                fill(path { m(0.3f, 0.04f); l(0.42f, 0.12f); l(0.3f, 0.2f); close() }, black)
                rect(0.22f, 0.1f, 0.09f, 0.04f, black)
            }
            else -> { triangle(SignPalette.Yellow); genericExclamation() }
        }
    }

    // ------------------------------------------------------------------ road markings (top-down snippets)
    fun marking(code: String) {
        rect(-0.5f, -0.5f, 1f, 1f, Color(0xFF3D4248), 0.08f)
        // subtle asphalt grain
        for (i in 0..9) circle(-0.4f + (i * 37 % 80) / 100f, -0.4f + (i * 53 % 80) / 100f, 0.01f, Color.White.copy(alpha = 0.06f))
        val w = white
        when (code) {
            "MK_SOLID_LINE" -> rect(-0.025f, -0.5f, 0.05f, 1f, w)
            "MK_DASHED_LINE" -> for (i in 0..2) rect(-0.025f, -0.45f + i * 0.34f, 0.05f, 0.2f, w)
            "MK_MIXED_ALLOW" -> { rect(-0.09f, -0.5f, 0.05f, 1f, w); for (i in 0..2) rect(0.04f, -0.45f + i * 0.34f, 0.05f, 0.2f, w); carTop(0.28f, 0.2f, w) }
            "MK_MIXED_FORBID" -> { for (i in 0..2) rect(-0.09f, -0.45f + i * 0.34f, 0.05f, 0.2f, w); rect(0.04f, -0.5f, 0.05f, 1f, w); carTop(0.28f, 0.2f, w) }
            "MK_STOP_LINE" -> { rect(-0.5f, 0.05f, 1f, 0.09f, w); text("STOP", 0f, 0.32f, 0.16f, w) }
            "MK_YIELD_LINE" -> {
                for (i in 0..4) rect(-0.47f + i * 0.2f, 0.05f, 0.12f, 0.07f, w)
                fill(path { m(-0.12f, 0.22f); l(0.12f, 0.22f); l(0f, 0.44f); close() }, w)
                fill(path { m(-0.06f, 0.26f); l(0.06f, 0.26f); l(0f, 0.37f); close() }, Color(0xFF3D4248))
            }
            "MK_ARROWS_RETURN" -> {
                for (i in 0..2) rect(-0.025f, -0.45f + i * 0.34f, 0.05f, 0.2f, w)
                d.rotate(-28f, P(0.12f, 0f)) { arrowUp(0.12f, 0.3f, -0.25f, 0.06f, w) }
            }
            "MK_YELLOW_CURB" -> {
                rect(0.2f, -0.5f, 0.3f, 1f, Color(0xFFBDBDBD))
                for (i in 0..4) rect(0.2f, -0.5f + i * 0.22f, 0.05f, 0.14f, SignPalette.Yellow)
                carTop(-0.12f, 0f, Color(0xFF90A4AE))
            }
            else -> rect(-0.025f, -0.5f, 0.05f, 1f, w)
        }
    }

    private fun carTop(u: Float, v: Float, col: Color) {
        rect(u - 0.08f, v - 0.15f, 0.16f, 0.3f, col, 0.04f)
        rect(u - 0.06f, v - 0.08f, 0.12f, 0.06f, Color(0xFF263238), 0.01f)
    }

    // ------------------------------------------------------------------ traffic lights
    fun lights(code: String) {
        when (code) {
            "LT_PED_RED", "LT_PED_GREEN" -> {
                rect(-0.2f, -0.46f, 0.4f, 0.92f, Color(0xFF1C1F24), 0.06f)
                val redOn = code == "LT_PED_RED"
                circle(0f, -0.2f, 0.15f, if (redOn) Color(0xFF3A0A0A) else Color(0xFF151515))
                circle(0f, 0.2f, 0.15f, if (!redOn) Color(0xFF062A14) else Color(0xFF151515))
                if (redOn) {
                    // standing figure
                    val col = Color(0xFFFF3B30)
                    circle(0f, -0.31f, 0.03f, col)
                    rect(-0.045f, -0.275f, 0.09f, 0.11f, col, 0.015f)
                    rect(-0.04f, -0.17f, 0.033f, 0.1f, col); rect(0.007f, -0.17f, 0.033f, 0.1f, col)
                } else walker(0f, 0.21f, 0.2f, Color(0xFF34C759))
            }
            "LT_LANE_GREEN", "LT_LANE_RED_X" -> {
                rect(-0.36f, -0.36f, 0.72f, 0.72f, Color(0xFF1C1F24), 0.06f)
                circle(0f, 0f, 0.3f, Color(0xFF0B0C0E))
                if (code == "LT_LANE_GREEN") {
                    circle(0f, 0f, 0.34f, Color(0xFF34C759).copy(alpha = 0.18f))
                    arrowDown(0f, -0.22f, 0.22f, 0.09f, Color(0xFF34C759))
                } else {
                    circle(0f, 0f, 0.34f, Color(0xFFFF3B30).copy(alpha = 0.18f))
                    line(-0.18f, -0.18f, 0.18f, 0.18f, Color(0xFFFF3B30), 0.08f)
                    line(0.18f, -0.18f, -0.18f, 0.18f, Color(0xFFFF3B30), 0.08f)
                }
            }
            else -> {
                val arrow = code == "LT_GREEN_ARROW_R"
                val hx = if (arrow) -0.28f else -0.17f
                rect(hx, -0.48f, 0.34f, 0.96f, Color(0xFF1C1F24), 0.07f)
                val lx = hx + 0.17f
                val redOn = code == "LT_RED" || code == "LT_RED_BLINK" || arrow
                val yOn = code == "LT_YELLOW_FIXED" || code == "LT_YELLOW_BLINK"
                val gOn = code == "LT_GREEN"
                lamp(lx, -0.3f, redOn, Color(0xFFFF3B30))
                lamp(lx, 0f, yOn, Color(0xFFFFB000))
                lamp(lx, 0.3f, gOn, Color(0xFF34C759))
                if (code == "LT_YELLOW_BLINK" || code == "LT_RED_BLINK") {
                    // blink rays
                    val cyy = if (code == "LT_RED_BLINK") -0.3f else 0f
                    for (a in listOf(-30f, 0f, 30f)) {
                        val r = Math.toRadians(a.toDouble()).toFloat()
                        line(lx + 0.16f * cos(r), cyy + 0.16f * sin(r), lx + 0.24f * cos(r), cyy + 0.24f * sin(r), if (cyy < 0) Color(0xFFFF3B30) else Color(0xFFFFB000), 0.025f, StrokeCap.Round)
                    }
                }
                if (arrow) {
                    rect(hx + 0.34f, 0.18f, 0.22f, 0.24f, Color(0xFF1C1F24), 0.05f)
                    circle(hx + 0.45f, 0.3f, 0.09f, Color(0xFF0C2E16))
                    glow(hx + 0.45f, 0.3f, 0.1f, Color(0xFF34C759))
                    fill(path { m(hx + 0.39f, 0.28f); l(hx + 0.45f, 0.28f); l(hx + 0.45f, 0.25f); l(hx + 0.51f, 0.3f); l(hx + 0.45f, 0.35f); l(hx + 0.45f, 0.32f); l(hx + 0.39f, 0.32f); close() }, Color(0xFF34C759))
                }
            }
        }
    }

    private fun lamp(u: Float, v: Float, on: Boolean, col: Color) {
        circle(u, v, 0.115f, Color(0xFF0B0C0E))
        if (on) glow(u, v, 0.1f, col) else circle(u, v, 0.1f, col.copy(alpha = 0.16f))
    }

    private fun glow(u: Float, v: Float, r: Float, col: Color) {
        circle(u, v, r * 1.5f, col.copy(alpha = 0.18f))
        circle(u, v, r, col)
        circle(u - r * 0.3f, v - r * 0.3f, r * 0.3f, Color.White.copy(alpha = 0.35f))
    }
}
