package com.autoquizdz.app.ui.graphics

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import kotlin.math.sin

/**
 * Reusable vehicle and people artwork (centralised asset library).
 * All functions take pixel positions and a "pixels per metre" scale, so the same art is used
 * by the pseudo-3D simulator (rear / front / side views) and by top-down situation diagrams.
 */
object VehiclePalette {
    val bodies = listOf(
        Color(0xFFE8ECEF), // white (most common in Algeria)
        Color(0xFF1F4E8C), // blue
        Color(0xFFB71C1C), // red
        Color(0xFF9EA7B0), // silver
        Color(0xFF263238), // black
        Color(0xFFF2C230), // yellow (taxi / school)
    )
    val Glass = Color(0xFF1B2A38)
    val Tyre = Color(0xFF121416)
    val Brake = Color(0xFFFF2A1F)
    val Indicator = Color(0xFFFFA000)
    val Head = Color(0xFFFFF6D5)

    fun body(i: Int) = bodies[((i % bodies.size) + bodies.size) % bodies.size]
}

/** Pass-through colour shading (fog / night). */
typealias Shade = (Color) -> Color

val NoShade: Shade = { it }

// ------------------------------------------------------------------------------------- rear view
/**
 * Car seen from behind, bottom centre at (x, y). [ppm] = pixels per metre.
 */
fun DrawScope.drawCarRear(
    x: Float, y: Float, ppm: Float, body: Color,
    braking: Boolean = false, indicator: Int = 0, blinkOn: Boolean = false, night: Boolean = false,
    shade: Shade = NoShade, truck: Boolean = false, bus: Boolean = false, ambulance: Boolean = false,
) {
    val w = (if (truck || bus) 2.45f else 1.78f) * ppm
    val h = (if (bus) 3.0f else if (truck) 3.2f else 1.45f) * ppm
    if (w < 1.5f) return
    val l = x - w / 2
    // shadow
    drawOval(Color.Black.copy(alpha = 0.35f), Offset(l - w * 0.05f, y - h * 0.06f), Size(w * 1.1f, h * 0.12f))
    // tyres
    drawRoundRect(shade(VehiclePalette.Tyre), Offset(l + w * 0.04f, y - h * 0.16f), Size(w * 0.16f, h * 0.16f), CornerRadius(w * 0.03f))
    drawRoundRect(shade(VehiclePalette.Tyre), Offset(l + w * 0.80f, y - h * 0.16f), Size(w * 0.16f, h * 0.16f), CornerRadius(w * 0.03f))
    if (truck || bus) {
        val boxCol = if (ambulance) Color.White else if (bus) body else Color(0xFFE0E0E0)
        drawRoundRect(shade(boxCol), Offset(l, y - h), Size(w, h * 0.88f), CornerRadius(w * 0.05f))
        drawRect(shade(Color.Black.copy(alpha = 0.18f)), Offset(l, y - h * 0.2f), Size(w, h * 0.08f))
        if (bus) {
            drawRoundRect(shade(VehiclePalette.Glass), Offset(l + w * 0.08f, y - h * 0.93f), Size(w * 0.84f, h * 0.3f), CornerRadius(w * 0.03f))
            drawRect(shade(Color(0xFF2E7D32)), Offset(l, y - h * 0.55f), Size(w, h * 0.06f))
        } else {
            // roll-up door ribs
            for (i in 1..6) drawLine(shade(Color(0xFFBDBDBD)), Offset(l + w * 0.06f, y - h + h * 0.12f * i), Offset(l + w * 0.94f, y - h + h * 0.12f * i), strokeWidth = (ppm * 0.03f).coerceAtLeast(1f))
            drawLine(shade(Color(0xFF9E9E9E)), Offset(x, y - h * 0.95f), Offset(x, y - h * 0.15f), strokeWidth = (ppm * 0.04f).coerceAtLeast(1f))
        }
        val lampY = y - h * 0.3f
        lamp(l + w * 0.08f, lampY, w * 0.1f, if (braking) VehiclePalette.Brake else Color(0xFF7A1010), braking || night, shade)
        lamp(l + w * 0.82f, lampY, w * 0.1f, if (braking) VehiclePalette.Brake else Color(0xFF7A1010), braking || night, shade)
        if (indicator != 0 && blinkOn) lamp(if (indicator < 0) l + w * 0.08f else l + w * 0.82f, lampY - w * 0.12f, w * 0.1f, VehiclePalette.Indicator, true, shade)
        drawRect(shade(Color(0xFFF5F5F5)), Offset(x - w * 0.14f, y - h * 0.2f), Size(w * 0.28f, w * 0.08f))
        return
    }
    // lower body
    val bodyPath = Path().apply {
        moveTo(l, y - h * 0.12f)
        lineTo(l, y - h * 0.52f)
        quadraticBezierTo(l + w * 0.02f, y - h * 0.6f, l + w * 0.12f, y - h * 0.62f)
        lineTo(l + w * 0.88f, y - h * 0.62f)
        quadraticBezierTo(l + w * 0.98f, y - h * 0.6f, l + w, y - h * 0.52f)
        lineTo(l + w, y - h * 0.12f)
        close()
    }
    drawPath(bodyPath, shade(body))
    // cabin / rear window
    val cabin = Path().apply {
        moveTo(l + w * 0.1f, y - h * 0.62f)
        lineTo(l + w * 0.2f, y - h * 0.97f)
        quadraticBezierTo(x, y - h * 1.02f, l + w * 0.8f, y - h * 0.97f)
        lineTo(l + w * 0.9f, y - h * 0.62f)
        close()
    }
    drawPath(cabin, shade(lerp(body, Color.Black, 0.15f)))
    val glass = Path().apply {
        moveTo(l + w * 0.17f, y - h * 0.66f)
        lineTo(l + w * 0.25f, y - h * 0.92f)
        quadraticBezierTo(x, y - h * 0.96f, l + w * 0.75f, y - h * 0.92f)
        lineTo(l + w * 0.83f, y - h * 0.66f)
        close()
    }
    drawPath(glass, shade(VehiclePalette.Glass))
    drawPath(glass, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent), y - h * 0.96f, y - h * 0.7f))
    // bumper + plate
    drawRoundRect(shade(lerp(body, Color.Black, 0.35f)), Offset(l - w * 0.01f, y - h * 0.24f), Size(w * 1.02f, h * 0.12f), CornerRadius(w * 0.03f))
    drawRect(shade(Color(0xFFF5F5F5)), Offset(x - w * 0.15f, y - h * 0.4f), Size(w * 0.3f, h * 0.1f))
    if (ppm > 14f) drawRect(shade(Color(0xFF263238)), Offset(x - w * 0.11f, y - h * 0.365f), Size(w * 0.22f, h * 0.03f))
    // tail lamps
    val tlY = y - h * 0.5f
    val tlCol = if (braking) VehiclePalette.Brake else Color(0xFF8B1A10)
    lamp(l + w * 0.03f, tlY, w * 0.2f, tlCol, braking || night, shade, hRatio = 0.45f)
    lamp(l + w * 0.77f, tlY, w * 0.2f, tlCol, braking || night, shade, hRatio = 0.45f)
    if (indicator != 0 && blinkOn) {
        lamp(if (indicator < 0) l + w * 0.03f else l + w * 0.77f, tlY + w * 0.09f, w * 0.2f, VehiclePalette.Indicator, true, shade, hRatio = 0.25f)
    }
    if (braking) drawRect(VehiclePalette.Brake, Offset(x - w * 0.12f, y - h * 0.985f), Size(w * 0.24f, h * 0.025f))
}

private fun DrawScope.lamp(lx: Float, ly: Float, w: Float, col: Color, glow: Boolean, shade: Shade, hRatio: Float = 0.6f) {
    val h = w * hRatio
    if (glow) drawOval(col.copy(alpha = 0.28f), Offset(lx - w * 0.4f, ly - h * 0.9f), Size(w * 1.8f, h * 2.8f))
    drawRoundRect(if (glow) col else shade(col), Offset(lx, ly), Size(w, h), CornerRadius(h * 0.3f))
}

// ------------------------------------------------------------------------------------ front view
fun DrawScope.drawCarFront(
    x: Float, y: Float, ppm: Float, body: Color, headlights: Boolean,
    shade: Shade = NoShade, truck: Boolean = false, indicator: Int = 0, blinkOn: Boolean = false, taxi: Boolean = false,
) {
    val w = (if (truck) 2.45f else 1.78f) * ppm
    val h = (if (truck) 3.0f else 1.45f) * ppm
    if (w < 1.5f) return
    val l = x - w / 2
    drawOval(Color.Black.copy(alpha = 0.35f), Offset(l - w * 0.05f, y - h * 0.06f), Size(w * 1.1f, h * 0.12f))
    drawRoundRect(shade(VehiclePalette.Tyre), Offset(l + w * 0.04f, y - h * 0.16f), Size(w * 0.16f, h * 0.16f), CornerRadius(w * 0.03f))
    drawRoundRect(shade(VehiclePalette.Tyre), Offset(l + w * 0.80f, y - h * 0.16f), Size(w * 0.16f, h * 0.16f), CornerRadius(w * 0.03f))
    if (truck) {
        drawRoundRect(shade(body), Offset(l, y - h), Size(w, h * 0.88f), CornerRadius(w * 0.06f))
        drawRoundRect(shade(VehiclePalette.Glass), Offset(l + w * 0.08f, y - h * 0.92f), Size(w * 0.84f, h * 0.32f), CornerRadius(w * 0.04f))
        drawRect(shade(Color(0xFF37474F)), Offset(l + w * 0.25f, y - h * 0.45f), Size(w * 0.5f, h * 0.2f))
    } else {
        val bodyPath = Path().apply {
            moveTo(l, y - h * 0.12f); lineTo(l, y - h * 0.5f)
            quadraticBezierTo(l + w * 0.03f, y - h * 0.6f, l + w * 0.14f, y - h * 0.62f)
            lineTo(l + w * 0.86f, y - h * 0.62f)
            quadraticBezierTo(l + w * 0.97f, y - h * 0.6f, l + w, y - h * 0.5f)
            lineTo(l + w, y - h * 0.12f); close()
        }
        drawPath(bodyPath, shade(body))
        val cabin = Path().apply {
            moveTo(l + w * 0.12f, y - h * 0.62f); lineTo(l + w * 0.24f, y - h * 0.98f)
            lineTo(l + w * 0.76f, y - h * 0.98f); lineTo(l + w * 0.88f, y - h * 0.62f); close()
        }
        drawPath(cabin, shade(VehiclePalette.Glass))
        drawPath(cabin, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), Offset(l, y - h), Offset(x, y - h * 0.6f)))
        drawRect(shade(Color(0xFF263238)), Offset(x - w * 0.22f, y - h * 0.42f), Size(w * 0.44f, h * 0.12f))
        drawRoundRect(shade(lerp(body, Color.Black, 0.35f)), Offset(l - w * 0.01f, y - h * 0.24f), Size(w * 1.02f, h * 0.12f), CornerRadius(w * 0.03f))
        if (taxi) drawRoundRect(shade(Color(0xFFFFEB3B)), Offset(x - w * 0.12f, y - h * 1.1f), Size(w * 0.24f, h * 0.1f), CornerRadius(w * 0.02f))
    }
    val hlY = y - h * (if (truck) 0.3f else 0.46f)
    val hlCol = if (headlights) VehiclePalette.Head else shade(Color(0xFFCFD8DC))
    if (headlights) {
        drawCircle(VehiclePalette.Head.copy(alpha = 0.22f), w * 0.4f, Offset(l + w * 0.14f, hlY + w * 0.04f))
        drawCircle(VehiclePalette.Head.copy(alpha = 0.22f), w * 0.4f, Offset(l + w * 0.86f, hlY + w * 0.04f))
    }
    drawRoundRect(hlCol, Offset(l + w * 0.04f, hlY), Size(w * 0.2f, w * 0.08f), CornerRadius(w * 0.03f))
    drawRoundRect(hlCol, Offset(l + w * 0.76f, hlY), Size(w * 0.2f, w * 0.08f), CornerRadius(w * 0.03f))
    if (indicator != 0 && blinkOn) {
        val ix = if (indicator > 0) l + w * 0.02f else l + w * 0.9f // their right is our left
        drawRoundRect(VehiclePalette.Indicator, Offset(ix, hlY + w * 0.09f), Size(w * 0.08f, w * 0.05f), CornerRadius(w * 0.02f))
    }
}

// ------------------------------------------------------------------------------------- side view
fun DrawScope.drawCarSide(
    x: Float, y: Float, ppm: Float, body: Color, facingRight: Boolean, shade: Shade = NoShade,
    van: Boolean = false, headlights: Boolean = false, braking: Boolean = false,
) {
    val len = (if (van) 4.8f else 4.3f) * ppm
    val h = (if (van) 2.0f else 1.45f) * ppm
    if (len < 2f) return
    val m = if (facingRight) 1f else -1f
    fun px(f: Float) = x + (f - 0.5f) * len * m
    drawOval(Color.Black.copy(alpha = 0.35f), Offset(x - len * 0.52f, y - h * 0.07f), Size(len * 1.04f, h * 0.14f))
    val p = Path().apply {
        moveTo(px(0f), y - h * 0.14f)
        lineTo(px(0f), y - h * 0.5f)
        lineTo(px(0.06f), y - h * 0.56f)
        if (van) { lineTo(px(0.1f), y - h); lineTo(px(0.82f), y - h); lineTo(px(0.97f), y - h * 0.62f) }
        else {
            lineTo(px(0.24f), y - h * 0.62f); lineTo(px(0.36f), y - h * 0.98f); lineTo(px(0.7f), y - h * 0.98f)
            lineTo(px(0.82f), y - h * 0.64f); lineTo(px(0.98f), y - h * 0.58f)
        }
        lineTo(px(1f), y - h * 0.14f)
        close()
    }
    drawPath(p, shade(body))
    val win = Path().apply {
        if (van) { moveTo(px(0.62f), y - h * 0.62f); lineTo(px(0.62f), y - h * 0.93f); lineTo(px(0.8f), y - h * 0.93f); lineTo(px(0.93f), y - h * 0.62f) }
        else { moveTo(px(0.28f), y - h * 0.64f); lineTo(px(0.38f), y - h * 0.93f); lineTo(px(0.68f), y - h * 0.93f); lineTo(px(0.79f), y - h * 0.64f) }
        close()
    }
    drawPath(win, shade(VehiclePalette.Glass))
    for (f in listOf(0.2f, 0.8f)) {
        drawCircle(shade(VehiclePalette.Tyre), h * 0.2f, Offset(px(f), y - h * 0.16f))
        drawCircle(shade(Color(0xFFB0BEC5)), h * 0.09f, Offset(px(f), y - h * 0.16f))
    }
    drawRoundRect(if (headlights) VehiclePalette.Head else shade(Color(0xFFFFF59D)), Offset(if (facingRight) px(0.98f) - len * 0.03f else px(0.98f), y - h * 0.5f), Size(len * 0.03f, h * 0.1f))
    drawRoundRect(if (braking) VehiclePalette.Brake else shade(Color(0xFF8B1A10)), Offset(if (facingRight) px(0f) else px(0f) - len * 0.025f, y - h * 0.5f), Size(len * 0.025f, h * 0.1f))
}

// ------------------------------------------------------------------------------------- top-down
/**
 * Top-down car for situation diagrams. (x, y) centre, [heading] in degrees (0 = pointing up / north).
 */
fun DrawScope.drawCarTop(
    x: Float, y: Float, lengthPx: Float, body: Color, heading: Float,
    indicator: Int = 0, blinkOn: Boolean = true, braking: Boolean = false,
    kind: TopVehicleKind = TopVehicleKind.CAR, highlight: Color? = null, label: String? = null,
) {
    val len = lengthPx * when (kind) { TopVehicleKind.TRUCK, TopVehicleKind.BUS -> 1.55f; TopVehicleKind.BIKE -> 0.5f; else -> 1f }
    val w = if (kind == TopVehicleKind.BIKE) len * 0.35f else lengthPx * 0.46f * (if (kind == TopVehicleKind.TRUCK || kind == TopVehicleKind.BUS) 1.15f else 1f)
    rotate(heading, Offset(x, y)) {
        val l = x - w / 2
        val t = y - len / 2
        if (highlight != null) {
            drawRoundRect(highlight.copy(alpha = 0.35f), Offset(l - w * 0.3f, t - w * 0.3f), Size(w * 1.6f, len + w * 0.6f), CornerRadius(w * 0.5f))
        }
        drawRoundRect(Color.Black.copy(alpha = 0.3f), Offset(l + w * 0.08f, t + w * 0.12f), Size(w, len), CornerRadius(w * 0.3f))
        when (kind) {
            TopVehicleKind.BIKE -> {
                drawRoundRect(Color(0xFF212121), Offset(x - w * 0.18f, t), Size(w * 0.36f, len), CornerRadius(w * 0.18f))
                drawCircle(body, w * 0.42f, Offset(x, y))
                drawCircle(Color(0xFF37474F), w * 0.28f, Offset(x, y - len * 0.05f))
            }
            TopVehicleKind.TRUCK, TopVehicleKind.BUS -> {
                drawRoundRect(lerp(body, Color.Black, 0.1f), Offset(l, t), Size(w, len), CornerRadius(w * 0.12f))
                if (kind == TopVehicleKind.TRUCK) {
                    drawRoundRect(Color(0xFFECEFF1), Offset(l + w * 0.05f, t + len * 0.25f), Size(w * 0.9f, len * 0.72f), CornerRadius(w * 0.06f))
                    drawRoundRect(VehiclePalette.Glass, Offset(l + w * 0.12f, t + len * 0.05f), Size(w * 0.76f, len * 0.1f), CornerRadius(w * 0.05f))
                } else {
                    drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(l + w * 0.12f, t + len * 0.1f), Size(w * 0.76f, len * 0.8f), CornerRadius(w * 0.08f))
                    drawRoundRect(VehiclePalette.Glass, Offset(l + w * 0.1f, t + len * 0.03f), Size(w * 0.8f, len * 0.06f), CornerRadius(w * 0.05f))
                }
            }
            else -> {
                drawRoundRect(body, Offset(l, t), Size(w, len), CornerRadius(w * 0.32f))
                // windscreen, roof, rear window
                drawRoundRect(VehiclePalette.Glass, Offset(l + w * 0.12f, t + len * 0.2f), Size(w * 0.76f, len * 0.17f), CornerRadius(w * 0.12f))
                drawRoundRect(lerp(body, Color.White, 0.12f), Offset(l + w * 0.14f, t + len * 0.39f), Size(w * 0.72f, len * 0.3f), CornerRadius(w * 0.1f))
                drawRoundRect(VehiclePalette.Glass, Offset(l + w * 0.15f, t + len * 0.71f), Size(w * 0.7f, len * 0.12f), CornerRadius(w * 0.1f))
                drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent), t, t + len * 0.3f), Offset(l, t), Size(w, len * 0.3f), CornerRadius(w * 0.32f))
                if (kind == TopVehicleKind.TAXI) drawRoundRect(Color(0xFFFFEB3B), Offset(x - w * 0.18f, t + len * 0.5f), Size(w * 0.36f, len * 0.08f), CornerRadius(w * 0.05f))
                if (kind == TopVehicleKind.AMBULANCE) {
                    drawRect(Color(0xFFD32F2F), Offset(l + w * 0.42f, t + len * 0.42f), Size(w * 0.16f, len * 0.24f))
                    drawRect(Color(0xFFD32F2F), Offset(l + w * 0.26f, t + len * 0.5f), Size(w * 0.48f, len * 0.08f))
                    drawRect(if (blinkOn) Color(0xFF2196F3) else Color(0xFFFF1744), Offset(l + w * 0.2f, t + len * 0.37f), Size(w * 0.6f, len * 0.04f))
                }
                if (kind == TopVehicleKind.POLICE) {
                    drawRect(Color(0xFF0D47A1), Offset(l, t + len * 0.45f), Size(w, len * 0.1f))
                    drawRect(if (blinkOn) Color(0xFF2196F3) else Color(0xFFFF1744), Offset(l + w * 0.2f, t + len * 0.37f), Size(w * 0.6f, len * 0.04f))
                }
            }
        }
        // headlights & tail lights
        drawRoundRect(VehiclePalette.Head, Offset(l + w * 0.06f, t + len * 0.005f), Size(w * 0.22f, len * 0.035f), CornerRadius(w * 0.05f))
        drawRoundRect(VehiclePalette.Head, Offset(l + w * 0.72f, t + len * 0.005f), Size(w * 0.22f, len * 0.035f), CornerRadius(w * 0.05f))
        val tail = if (braking) VehiclePalette.Brake else Color(0xFFB71C1C)
        drawRoundRect(tail, Offset(l + w * 0.06f, t + len * 0.96f), Size(w * 0.22f, len * 0.035f), CornerRadius(w * 0.05f))
        drawRoundRect(tail, Offset(l + w * 0.72f, t + len * 0.96f), Size(w * 0.22f, len * 0.035f), CornerRadius(w * 0.05f))
        if (braking) drawRoundRect(VehiclePalette.Brake.copy(alpha = 0.35f), Offset(l - w * 0.1f, t + len * 0.95f), Size(w * 1.2f, len * 0.12f), CornerRadius(w * 0.2f))
        if (indicator != 0 && blinkOn) {
            val ix = if (indicator > 0) l + w * 0.82f else l - w * 0.06f
            drawCircle(VehiclePalette.Indicator.copy(alpha = 0.45f), w * 0.22f, Offset(ix + w * 0.12f, t + len * 0.04f))
            drawCircle(VehiclePalette.Indicator.copy(alpha = 0.45f), w * 0.22f, Offset(ix + w * 0.12f, t + len * 0.95f))
            drawCircle(VehiclePalette.Indicator, w * 0.1f, Offset(ix + w * 0.12f, t + len * 0.04f))
            drawCircle(VehiclePalette.Indicator, w * 0.1f, Offset(ix + w * 0.12f, t + len * 0.95f))
        }
    }
    if (label != null) {
        val r = lengthPx * 0.2f
        drawCircle(Color.White, r, Offset(x, y))
        drawCircle(Color(0xFF0F172A), r * 0.86f, Offset(x, y))
        signText(label, x, y, r * 1.25f, Color.White)
    }
}

enum class TopVehicleKind { CAR, TRUCK, BUS, TAXI, AMBULANCE, POLICE, BIKE }

// ------------------------------------------------------------------------------------- people
/** Walking pedestrian (front/side), feet at (x, y), [hPx] full height. */
fun DrawScope.drawPedestrian(x: Float, y: Float, hPx: Float, phase: Float, variant: Int, shade: Shade = NoShade, facingLeft: Boolean = true) {
    if (hPx < 3f) return
    val shirt = listOf(Color(0xFF1565C0), Color(0xFFC62828), Color(0xFF2E7D32), Color(0xFF6A1B9A))[variant % 4]
    val trousers = listOf(Color(0xFF263238), Color(0xFF37474F), Color(0xFF3E2723), Color(0xFF1A237E))[variant % 4]
    val skin = Color(0xFFC68B59)
    val swing = sin(phase) * hPx * 0.12f
    val m = if (facingLeft) -1f else 1f
    drawOval(Color.Black.copy(alpha = 0.3f), Offset(x - hPx * 0.15f, y - hPx * 0.03f), Size(hPx * 0.3f, hPx * 0.06f))
    val hip = Offset(x, y - hPx * 0.48f)
    drawLine(shade(trousers), hip, Offset(x + swing * m, y), strokeWidth = hPx * 0.11f, cap = StrokeCap.Round)
    drawLine(shade(trousers), hip, Offset(x - swing * m, y), strokeWidth = hPx * 0.11f, cap = StrokeCap.Round)
    drawRoundRect(shade(shirt), Offset(x - hPx * 0.11f, y - hPx * 0.82f), Size(hPx * 0.22f, hPx * 0.38f), CornerRadius(hPx * 0.06f))
    drawLine(shade(shirt), Offset(x, y - hPx * 0.76f), Offset(x - swing * m * 0.8f, y - hPx * 0.5f), strokeWidth = hPx * 0.07f, cap = StrokeCap.Round)
    drawLine(shade(shirt), Offset(x, y - hPx * 0.76f), Offset(x + swing * m * 0.8f, y - hPx * 0.5f), strokeWidth = hPx * 0.07f, cap = StrokeCap.Round)
    drawCircle(shade(skin), hPx * 0.085f, Offset(x, y - hPx * 0.9f))
    drawArc(shade(Color(0xFF212121)), 180f, 180f, true, Offset(x - hPx * 0.085f, y - hPx * 0.985f), Size(hPx * 0.17f, hPx * 0.15f))
}

/** Algerian traffic police officer (white cap, dark blue uniform, white gloves/sleeves). */
fun DrawScope.drawPoliceOfficer(x: Float, y: Float, hPx: Float, armsOut: Boolean = true, shade: Shade = NoShade) {
    if (hPx < 3f) return
    val navy = Color(0xFF0D1B4C)
    drawOval(Color.Black.copy(alpha = 0.3f), Offset(x - hPx * 0.15f, y - hPx * 0.03f), Size(hPx * 0.3f, hPx * 0.06f))
    drawLine(shade(navy), Offset(x - hPx * 0.05f, y - hPx * 0.48f), Offset(x - hPx * 0.06f, y), strokeWidth = hPx * 0.1f)
    drawLine(shade(navy), Offset(x + hPx * 0.05f, y - hPx * 0.48f), Offset(x + hPx * 0.06f, y), strokeWidth = hPx * 0.1f)
    drawRoundRect(shade(navy), Offset(x - hPx * 0.13f, y - hPx * 0.82f), Size(hPx * 0.26f, hPx * 0.38f), CornerRadius(hPx * 0.05f))
    drawLine(shade(Color.White), Offset(x - hPx * 0.13f, y - hPx * 0.8f), Offset(x + hPx * 0.13f, y - hPx * 0.5f), strokeWidth = hPx * 0.03f) // belt strap
    val arm = Color.White
    if (armsOut) {
        drawLine(shade(arm), Offset(x - hPx * 0.12f, y - hPx * 0.76f), Offset(x - hPx * 0.42f, y - hPx * 0.76f), strokeWidth = hPx * 0.07f, cap = StrokeCap.Round)
        drawLine(shade(arm), Offset(x + hPx * 0.12f, y - hPx * 0.76f), Offset(x + hPx * 0.42f, y - hPx * 0.76f), strokeWidth = hPx * 0.07f, cap = StrokeCap.Round)
    } else {
        drawLine(shade(arm), Offset(x + hPx * 0.12f, y - hPx * 0.76f), Offset(x + hPx * 0.16f, y - hPx * 1.12f), strokeWidth = hPx * 0.07f, cap = StrokeCap.Round)
        drawLine(shade(arm), Offset(x - hPx * 0.12f, y - hPx * 0.76f), Offset(x - hPx * 0.16f, y - hPx * 0.5f), strokeWidth = hPx * 0.07f, cap = StrokeCap.Round)
    }
    drawCircle(shade(Color(0xFFC68B59)), hPx * 0.08f, Offset(x, y - hPx * 0.9f))
    drawRoundRect(shade(Color.White), Offset(x - hPx * 0.1f, y - hPx * 1.02f), Size(hPx * 0.2f, hPx * 0.07f), CornerRadius(hPx * 0.03f))
    drawRect(shade(Color.Black), Offset(x - hPx * 0.1f, y - hPx * 0.965f), Size(hPx * 0.2f, hPx * 0.015f))
}

/** Top-down pedestrian for diagrams. */
fun DrawScope.drawPedestrianTop(x: Float, y: Float, r: Float, heading: Float, color: Color = Color(0xFFE53935)) {
    rotate(heading, Offset(x, y)) {
        drawOval(Color.Black.copy(alpha = 0.3f), Offset(x - r * 0.9f, y - r * 0.4f), Size(r * 2f, r * 1.1f))
        drawOval(color, Offset(x - r, y - r * 0.55f), Size(r * 2f, r * 1.1f))
        drawCircle(Color(0xFF3E2723), r * 0.48f, Offset(x, y))
    }
}
