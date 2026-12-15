package com.autoquizdz.app.ui.simulator

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import com.autoquizdz.app.simulator.FeatureType
import com.autoquizdz.app.simulator.Gear
import com.autoquizdz.app.simulator.SimEngine
import com.autoquizdz.app.simulator.TimeOfDay
import com.autoquizdz.app.simulator.VehicleKind
import com.autoquizdz.app.simulator.Weather
import com.autoquizdz.app.ui.graphics.VehiclePalette
import com.autoquizdz.app.ui.graphics.drawCarFront
import com.autoquizdz.app.ui.graphics.drawRoadSign
import com.autoquizdz.app.ui.graphics.signText
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Cockpit colours: dark premium interior. */
private object Cabin {
    val Dash = Color(0xFF15191F)
    val DashHi = Color(0xFF232932)
    val Trim = Color(0xFF3A4350)
    val Pillar = Color(0xFF1B2027)
    val Hood = Color(0xFF16345E)
    val Accent = Color(0xFF3B82F6)
}

/**
 * Draws windshield overlays (hood, pillars, roof, mirrors, wipers, droplets) on top of the world
 * view, and the dashboard with a working instrument cluster below it.
 */
fun DrawScope.drawCockpit(e: SimEngine, viewportH: Float, interactive: Boolean = false) {
    val w = size.width
    val h = size.height
    val night = e.cond.time == TimeOfDay.NIGHT

    // ---- hood (bonnet) with sky reflection
    val hoodTop = viewportH * 0.9f
    val hood = Path().apply {
        moveTo(-w * 0.05f, viewportH + 2f)
        cubicTo(w * 0.12f, hoodTop, w * 0.88f, hoodTop, w * 1.05f, viewportH + 2f)
        close()
    }
    drawPath(hood, if (night) Color(0xFF0A1424) else Cabin.Hood)
    drawPath(hood, Brush.verticalGradient(listOf(Color.White.copy(alpha = if (night) 0.06f else 0.22f), Color.Transparent), hoodTop, viewportH))
    drawLine(Color.White.copy(alpha = 0.12f), Offset(w * 0.3f, hoodTop + viewportH * 0.035f), Offset(w * 0.7f, hoodTop + viewportH * 0.035f), strokeWidth = 2f)

    // ---- rain droplets and wipers
    if (e.cond.weather == Weather.RAIN) drawWipersAndDrops(e, viewportH)

    // ---- A-pillars and roof liner
    val pillarL = Path().apply { moveTo(0f, 0f); lineTo(w * 0.075f, 0f); lineTo(w * 0.012f, viewportH); lineTo(0f, viewportH); close() }
    val pillarR = Path().apply { moveTo(w, 0f); lineTo(w * 0.925f, 0f); lineTo(w * 0.988f, viewportH); lineTo(w, viewportH); close() }
    drawPath(pillarL, Cabin.Pillar); drawPath(pillarR, Cabin.Pillar)
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2B313A), Cabin.Pillar), 0f, viewportH * 0.06f), Offset.Zero, Size(w, viewportH * 0.05f))

    // ---- rear-view mirror
    val rvW = w * 0.24f
    val rvH = viewportH * 0.13f
    val rvL = w / 2f - rvW / 2f
    val rvT = viewportH * 0.055f
    drawRect(Color(0xFF111418), Offset(w / 2f - 5f, 0f), Size(10f, rvT + 4f))
    drawRoundRect(Color(0xFF0E1013), Offset(rvL - 5f, rvT - 5f), Size(rvW + 10f, rvH + 10f), CornerRadius(rvH * 0.45f))
    val rvRect = Rect(rvL, rvT, rvL + rvW, rvT + rvH)
    val rvClip = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(rvRect, CornerRadius(rvH * 0.4f))) }
    clipPath(rvClip) { drawRearView(e, rvRect, mirrorSide = 0) }
    drawRoundRect(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent), Offset(rvL, rvT), Offset(rvL + rvW * 0.5f, rvT + rvH)), Offset(rvL, rvT), Size(rvW, rvH), CornerRadius(rvH * 0.4f))

    // ---- side mirrors
    val smW = w * 0.13f; val smH = viewportH * 0.17f
    val smT = viewportH * (if (interactive) 0.4f else 0.66f)
    for (side in listOf(-1, 1)) {
        val l = if (side < 0) w * 0.012f else w - w * 0.012f - smW
        drawRoundRect(Color(0xFF101318), Offset(l - 5f, smT - 5f), Size(smW + 10f, smH + 10f), CornerRadius(smH * 0.35f))
        val r = Rect(l, smT, l + smW, smT + smH)
        val clip = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(r, CornerRadius(smH * 0.3f))) }
        clipPath(clip) { drawRearView(e, r, mirrorSide = side) }
        drawRoundRect(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.2f), Color.Transparent), Offset(l, smT), Offset(l + smW, smT + smH)), Offset(l, smT), Size(smW, smH), CornerRadius(smH * 0.3f))
    }

    // ---- dashboard
    drawDashboard(e, viewportH, w, h, interactive)
}

private fun DrawScope.drawWipersAndDrops(e: SimEngine, viewportH: Float) {
    val w = size.width
    val wipe = (sin(e.wiperPhase * 2.4f) * 0.5f + 0.5f)
    val angle = 8f + wipe * 112f
    for (k in 0 until 46) {
        val dx = ((k * 211.7f) % w)
        val dy = ((k * 97.1f) % (viewportH * 0.85f)) + viewportH * 0.04f
        val age = ((e.time * 0.9f + k * 0.37f) % 1f)
        drawCircle(Color.White.copy(alpha = 0.12f + age * 0.22f), 1.5f + (k % 4) + age * 2f, Offset(dx, dy))
    }
    for (pivotX in listOf(w * 0.27f, w * 0.63f)) {
        val pivot = Offset(pivotX, viewportH * 1.02f)
        val len = w * 0.36f
        val a = Math.toRadians((180.0 + angle))
        val tip = Offset(pivot.x + (len * cos(a)).toFloat() * -1f, pivot.y + (len * sin(a)).toFloat())
        drawLine(Color(0xFF0B0D10), pivot, tip, strokeWidth = 7f, cap = StrokeCap.Round)
        drawLine(Color(0xFF2A2F36), pivot, Offset((pivot.x + tip.x) / 2f, (pivot.y + tip.y) / 2f), strokeWidth = 10f, cap = StrokeCap.Round)
    }
}

/** Simplified rear camera for mirrors: road behind with the following vehicles. */
private fun DrawScope.drawRearView(e: SimEngine, r: Rect, mirrorSide: Int) {
    val night = e.cond.time == TimeOfDay.NIGHT
    val fog = e.cond.weather == Weather.FOG
    drawRect(if (night) Color(0xFF0A1220) else if (fog) Color(0xFFD5DCE1) else Color(0xFF9CC7EA), r.topLeft, r.size)
    val hz = r.top + r.height * 0.5f
    drawRect(if (night) Color(0xFF101A14) else Color(0xFF8FA071), Offset(r.left, hz), Size(r.width, r.height / 2f))
    // road trapezoid (behind the car the road converges towards the mirror horizon)
    val cx = r.left + r.width * (0.5f - mirrorSide * 0.55f)
    val road = Path().apply {
        moveTo(cx - r.width * 0.06f, hz); lineTo(cx + r.width * 0.06f, hz)
        lineTo(cx + r.width * 0.9f, r.bottom); lineTo(cx - r.width * 0.9f, r.bottom); close()
    }
    drawPath(road, if (night) Color(0xFF22262B) else Color(0xFF5B5F64))
    drawLine(Color.White.copy(alpha = 0.7f), Offset(cx, hz), Offset(cx + r.width * 0.25f * (if (mirrorSide == 0) 1f else -mirrorSide.toFloat()), r.bottom), strokeWidth = 1.5f)
    // vehicles behind
    for (v in e.vehicles) {
        if (v.dir != 1 || v.z > e.z || e.z - v.z > 120f) continue
        val dist = max(e.z - v.z, 3f)
        val ppm = r.height * 1.6f / dist
        val lateral = (v.x - e.x)
        // mirror image: things on our left appear on the left of the mirror
        var vx = cx + lateral * ppm * 0.9f
        if (mirrorSide != 0) vx = r.left + r.width * (0.5f - mirrorSide * 0.15f) + lateral * ppm * 0.9f
        val vy = hz + (r.height * 0.5f) * (6f / dist).coerceAtMost(1f)
        val amb = v.kind == VehicleKind.AMBULANCE
        drawCarFront(vx, vy, ppm, if (amb) Color.White else VehiclePalette.body(v.colorIndex), headlights = night || amb, truck = v.kind == VehicleKind.TRUCK || amb)
        if (amb) {
            val c = if (e.blinkOn) Color(0xFF2979FF) else Color(0xFFFF1744)
            drawCircle(c.copy(alpha = 0.4f), 2.5f * ppm, Offset(vx, vy - 3.2f * ppm))
            drawRect(c, Offset(vx - 0.8f * ppm, vy - 3.3f * ppm), Size(1.6f * ppm, 0.25f * ppm))
        }
    }
    if (e.cond.weather == Weather.FOG) drawRect(Color(0xFFD5DCE1).copy(alpha = 0.45f), r.topLeft, r.size)
}

// ===================================================================================== dashboard
private fun DrawScope.drawDashboard(e: SimEngine, top: Float, w: Float, h: Float, interactive: Boolean) {
    val dashH = h - top
    // dash top lip
    val lip = Path().apply {
        moveTo(0f, top + dashH * 0.06f)
        cubicTo(w * 0.25f, top - dashH * 0.06f, w * 0.75f, top - dashH * 0.06f, w, top + dashH * 0.06f)
        lineTo(w, h); lineTo(0f, h); close()
    }
    drawPath(lip, Brush.verticalGradient(listOf(Cabin.DashHi, Cabin.Dash, Color(0xFF0D1014)), top - dashH * 0.05f, h))
    // stitching
    val stitch = Path().apply {
        moveTo(w * 0.02f, top + dashH * 0.1f)
        cubicTo(w * 0.25f, top + dashH * 0.0f, w * 0.75f, top + dashH * 0.0f, w * 0.98f, top + dashH * 0.1f)
    }
    drawPath(stitch, Color(0xFF5A6270), style = Stroke(1.2f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f, 5f))))
    // air vents
    for (vx in listOf(w * 0.035f, w * 0.895f)) {
        drawRoundRect(Color(0xFF0A0C0F), Offset(vx, top + dashH * 0.18f), Size(w * 0.07f, dashH * 0.22f), CornerRadius(8f))
        for (k in 0..3) drawLine(Color(0xFF2D333C), Offset(vx + 4f, top + dashH * (0.21f + k * 0.05f)), Offset(vx + w * 0.07f - 4f, top + dashH * (0.21f + k * 0.05f)), strokeWidth = 2f)
    }
    // instrument cluster binnacle
    val cl = w * 0.30f
    val cw = w * 0.40f
    val ct = top + dashH * (if (interactive) 0.03f else 0.05f)
    val ch = dashH * (if (interactive) 0.6f else 0.64f)
    drawRoundRect(Color(0xFF07090C), Offset(cl, ct), Size(cw, ch), CornerRadius(ch * 0.35f))
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF2E3540), Color(0xFF07090C)), ct, ct + ch * 0.3f), Offset(cl, ct), Size(cw, ch), CornerRadius(ch * 0.35f), style = Stroke(2.5f))
    val engineOn = e.input.engineOn
    val gaugeR = min(ch * 0.46f, cw * 0.19f)
    val tachC = Offset(cl + cw * 0.2f, ct + ch * 0.53f)
    val speedC = Offset(cl + cw * 0.8f, ct + ch * 0.53f)
    drawGauge(tachC, gaugeR, value = e.rpm / 1000f, max = 7f, majorStep = 1, redFrom = 6f, label = "x1000 rpm", lit = engineOn)
    drawGauge(speedC, gaugeR, value = abs(e.speedKmh), max = 200f, majorStep = 20, redFrom = 999f, label = "km/h", lit = engineOn, limit = e.currentLimit.toFloat())
    // fuel arc inside tacho, temperature inside speedo
    smallArc(tachC, gaugeR * 0.52f, e.fuel, Color(0xFF60A5FA), "F", "E", engineOn)
    smallArc(speedC, gaugeR * 0.52f, e.engineTemp, Color(0xFFF59E0B), "H", "C", engineOn)

    // centre display: gear, digital speed, limit, hints
    val mid = Offset(cl + cw * 0.5f, ct + ch * 0.5f)
    val mw = cw * 0.24f
    drawRoundRect(Color(0xFF0E1520), Offset(mid.x - mw / 2, ct + ch * 0.12f), Size(mw, ch * 0.78f), CornerRadius(10f))
    if (engineOn) {
        signText("${abs(e.speedKmh).toInt()}", mid.x, ct + ch * 0.36f, ch * 0.26f, Color.White)
        signText("km/h", mid.x, ct + ch * 0.52f, ch * 0.08f, Color(0xFF94A3B8))
        // PRND strip
        val gears = Gear.entries
        val gw = mw * 0.22f
        gears.forEachIndexed { i, g ->
            val gx = mid.x - gw * 1.5f + i * gw
            val active = e.input.gear == g
            if (active) drawRoundRect(Cabin.Accent, Offset(gx - gw * 0.45f, ct + ch * 0.62f), Size(gw * 0.9f, ch * 0.14f), CornerRadius(5f))
            signText(g.label, gx, ct + ch * 0.69f, ch * 0.1f, if (active) Color.White else Color(0xFF64748B))
        }
        val gearInfo = if (e.input.gear == Gear.D && e.autoGear > 0) "D${e.autoGear}" else e.input.gear.label
        signText(gearInfo, mid.x, ct + ch * 0.83f, ch * 0.09f, Color(0xFF34D399))
    } else {
        signText("OFF", mid.x, ct + ch * 0.45f, ch * 0.14f, Color(0xFF475569))
    }

    // warning / tell-tale lamps row above the gauges
    val ty = ct + ch * 0.06f
    val tSize = ch * 0.11f
    val lamps = listOf(
        Telltale.LEFT to ((e.input.indicator < 0 || e.input.hazard) && e.blinkOn),
        Telltale.LOW_BEAM to (e.input.headlights == 1),
        Telltale.HIGH_BEAM to (e.input.headlights == 2),
        Telltale.HANDBRAKE to e.input.handbrake,
        Telltale.SEATBELT to !e.input.seatbelt,
        Telltale.ENGINE to (!engineOn || e.crashed),
        Telltale.BATTERY to !engineOn,
        Telltale.FUEL to (e.fuel < 0.15f),
        Telltale.RIGHT to ((e.input.indicator > 0 || e.input.hazard) && e.blinkOn),
    )
    val startX = cl + cw * 0.5f - (lamps.size - 1) * tSize * 0.75f
    lamps.forEachIndexed { i, (t, on) -> drawTelltale(t, Offset(startX + i * tSize * 1.5f, ty + tSize * 0.4f), tSize, on) }

    // infotainment: route map with next feature + speed-limit reminder
    // (in the interactive layout the pedals sit here; the HUD shows the same information)
    if (interactive) return
    val il = w * 0.715f
    val iw = w * 0.165f
    val it = top + dashH * 0.12f
    val ih = dashH * 0.44f
    drawRoundRect(Color(0xFF050608), Offset(il - 3f, it - 3f), Size(iw + 6f, ih + 6f), CornerRadius(10f))
    drawRoundRect(if (e.cond.time == TimeOfDay.NIGHT) Color(0xFF0F1B2D) else Color(0xFF1C2A3E), Offset(il, it), Size(iw, ih), CornerRadius(8f))
    clipRect(il, it, il + iw, it + ih) { drawMiniMap(e, Rect(il, it, il + iw, it + ih)) }
    drawRoadSign("P_SPEED_${e.currentLimit}", Offset(il + iw * 0.14f, it + ih * 0.22f), ih * 0.34f)
}

private fun DrawScope.drawMiniMap(e: SimEngine, r: Rect) {
    // route as a vertical ribbon that follows curvature ahead
    val path = Path()
    var x = r.center.x
    var y = r.bottom - r.height * 0.15f
    var heading = 0f
    path.moveTo(x, y)
    val step = r.height / 34f
    for (k in 0 until 40) {
        val seg = e.track.segmentAt(e.z + k * 10f)
        heading += seg.curve * 0.018f
        x += sin(heading) * step
        y -= cos(heading) * step
        path.lineTo(x, y)
    }
    drawPath(path, Color(0xFF64748B), style = Stroke(r.width * 0.09f, cap = StrokeCap.Round))
    drawPath(path, Color(0xFF3B82F6), style = Stroke(r.width * 0.045f, cap = StrokeCap.Round))
    // player arrow
    val px = r.center.x; val py = r.bottom - r.height * 0.15f
    val arrow = Path().apply { moveTo(px, py - 9f); lineTo(px + 7f, py + 7f); lineTo(px, py + 3f); lineTo(px - 7f, py + 7f); close() }
    drawPath(arrow, Color.White)
    e.nextFeatureHint()?.let { (label, dist) ->
        drawRoundRect(Color(0xCC0B1220), Offset(r.left + 4f, r.bottom - r.height * 0.34f), Size(r.width - 8f, r.height * 0.18f), CornerRadius(6f))
        signText("$label • ${dist.toInt()} م", r.center.x, r.bottom - r.height * 0.25f, r.height * 0.1f, Color.White, condensed = false)
    }
    if (e.track.features.any { it.type == FeatureType.FINISH } && !e.track.looped) {
        drawRect(Color(0xFF34D399), Offset(r.left, r.top), Size(r.width * e.progress, 4f))
    }
}

private fun DrawScope.drawGauge(c: Offset, r: Float, value: Float, max: Float, majorStep: Int, redFrom: Float, label: String, lit: Boolean, limit: Float = -1f) {
    drawCircle(Brush.radialGradient(listOf(Color(0xFF161D28), Color(0xFF07090C)), c, r), r, c)
    drawCircle(Color(0xFF39424F), r, c, style = Stroke(2f))
    val start = 135f
    val sweep = 270f
    val tickCol = if (lit) Color(0xFFE2E8F0) else Color(0xFF475569)
    // red zone
    if (redFrom < max) drawArc(Color(0xFFEF4444), start + sweep * (redFrom / max), sweep * (1f - redFrom / max), false, Offset(c.x - r * 0.86f, c.y - r * 0.86f), Size(r * 1.72f, r * 1.72f), style = Stroke(r * 0.07f))
    if (lit) drawArc(Brush.sweepGradient(listOf(Color(0x003B82F6), Color(0x993B82F6)), c), start, sweep * (value / max).coerceIn(0f, 1f), false, Offset(c.x - r * 0.93f, c.y - r * 0.93f), Size(r * 1.86f, r * 1.86f), style = Stroke(r * 0.05f))
    var v = 0
    while (v <= max.toInt()) {
        val a = Math.toRadians((start + sweep * v / max).toDouble())
        val o = Offset(c.x + (r * 0.92f * cos(a)).toFloat(), c.y + (r * 0.92f * sin(a)).toFloat())
        val i = Offset(c.x + (r * 0.78f * cos(a)).toFloat(), c.y + (r * 0.78f * sin(a)).toFloat())
        drawLine(tickCol, i, o, strokeWidth = 2f)
        val tp = Offset(c.x + (r * 0.63f * cos(a)).toFloat(), c.y + (r * 0.63f * sin(a)).toFloat())
        if (r > 30f) signText("$v", tp.x, tp.y, r * 0.13f, tickCol)
        // minor ticks
        if (v < max) {
            val am = Math.toRadians((start + sweep * (v + majorStep / 2f) / max).toDouble())
            drawLine(tickCol.copy(alpha = 0.5f), Offset(c.x + (r * 0.85f * cos(am)).toFloat(), c.y + (r * 0.85f * sin(am)).toFloat()), Offset(c.x + (r * 0.92f * cos(am)).toFloat(), c.y + (r * 0.92f * sin(am)).toFloat()), strokeWidth = 1.2f)
        }
        v += majorStep
    }
    if (limit > 0f && lit) {
        val a = Math.toRadians((start + sweep * limit / max).toDouble())
        drawCircle(Color(0xFFF59E0B), r * 0.045f, Offset(c.x + (r * 0.97f * cos(a)).toFloat(), c.y + (r * 0.97f * sin(a)).toFloat()))
    }
    signText(label, c.x, c.y + r * 0.42f, r * 0.11f, Color(0xFF94A3B8))
    // needle
    val na = start + sweep * (value / max).coerceIn(0f, 1.02f)
    rotate(na, c) {
        drawLine(Color(0x55EF4444), c, Offset(c.x + r * 0.86f, c.y), strokeWidth = r * 0.08f, cap = StrokeCap.Round)
        drawLine(Color(0xFFFF4D4D), Offset(c.x - r * 0.12f, c.y), Offset(c.x + r * 0.86f, c.y), strokeWidth = r * 0.035f, cap = StrokeCap.Round)
    }
    drawCircle(Color(0xFF1F2937), r * 0.11f, c)
    drawCircle(Color(0xFF4B5563), r * 0.11f, c, style = Stroke(1.5f))
}

private fun DrawScope.smallArc(c: Offset, r: Float, fraction: Float, col: Color, hi: String, lo: String, lit: Boolean) {
    val start = 60f; val sweep = 60f
    drawArc(Color(0xFF2B3340), start, sweep, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(r * 0.12f, cap = StrokeCap.Round))
    if (lit) drawArc(col, start + sweep * (1f - fraction.coerceIn(0f, 1f)), sweep * fraction.coerceIn(0f, 1f), false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(r * 0.12f, cap = StrokeCap.Round))
    signText(lo, c.x + r * 0.95f * cos(Math.toRadians(120.0)).toFloat() - 6f, c.y + r * 0.95f * sin(Math.toRadians(120.0)).toFloat() + 4f, r * 0.2f, Color(0xFF64748B))
    signText(hi, c.x + r * 0.95f * cos(Math.toRadians(60.0)).toFloat() + 6f, c.y + r * 0.95f * sin(Math.toRadians(60.0)).toFloat() + 4f, r * 0.2f, Color(0xFF64748B))
}

private enum class Telltale { LEFT, RIGHT, LOW_BEAM, HIGH_BEAM, HANDBRAKE, SEATBELT, ENGINE, BATTERY, FUEL }

private fun DrawScope.drawTelltale(t: Telltale, c: Offset, s: Float, on: Boolean) {
    val off = Color(0xFF263040)
    val col = when (t) {
        Telltale.LEFT, Telltale.RIGHT, Telltale.LOW_BEAM -> Color(0xFF22C55E)
        Telltale.HIGH_BEAM -> Color(0xFF3B82F6)
        Telltale.HANDBRAKE, Telltale.SEATBELT, Telltale.BATTERY -> Color(0xFFEF4444)
        Telltale.ENGINE, Telltale.FUEL -> Color(0xFFF59E0B)
    }.let { if (on) it else off }
    if (on) drawCircle(col.copy(alpha = 0.22f), s * 0.75f, c)
    val half = s / 2f
    when (t) {
        Telltale.LEFT, Telltale.RIGHT -> {
            val m = if (t == Telltale.LEFT) -1f else 1f
            val p = Path().apply {
                moveTo(c.x + m * half, c.y); lineTo(c.x, c.y - half * 0.8f); lineTo(c.x, c.y - half * 0.35f)
                lineTo(c.x - m * half, c.y - half * 0.35f); lineTo(c.x - m * half, c.y + half * 0.35f)
                lineTo(c.x, c.y + half * 0.35f); lineTo(c.x, c.y + half * 0.8f); close()
            }
            drawPath(p, col)
        }
        Telltale.LOW_BEAM, Telltale.HIGH_BEAM -> {
            drawArc(col, 90f, 180f, true, Offset(c.x - half * 0.2f, c.y - half * 0.6f), Size(half * 1.0f, half * 1.2f))
            for (k in 0..3) {
                val yy = c.y - half * 0.45f + k * half * 0.3f
                val drop = if (t == Telltale.LOW_BEAM) half * 0.25f else 0f
                drawLine(col, Offset(c.x + half * 0.45f, yy), Offset(c.x + half * 1.05f, yy + drop), strokeWidth = s * 0.08f)
            }
        }
        Telltale.HANDBRAKE -> {
            drawCircle(col, half * 0.7f, c, style = Stroke(s * 0.09f))
            signText("P", c.x, c.y, s * 0.6f, col)
        }
        Telltale.SEATBELT -> {
            drawCircle(col, half * 0.22f, Offset(c.x, c.y - half * 0.6f))
            drawLine(col, Offset(c.x, c.y - half * 0.3f), Offset(c.x, c.y + half * 0.7f), strokeWidth = s * 0.16f)
            drawLine(col, Offset(c.x - half * 0.5f, c.y - half * 0.4f), Offset(c.x + half * 0.5f, c.y + half * 0.5f), strokeWidth = s * 0.08f)
        }
        Telltale.ENGINE -> {
            drawRoundRect(col, Offset(c.x - half * 0.7f, c.y - half * 0.4f), Size(half * 1.4f, half * 0.9f), CornerRadius(2f))
            drawRect(col, Offset(c.x - half * 0.25f, c.y - half * 0.65f), Size(half * 0.5f, half * 0.25f))
            drawRect(col, Offset(c.x + half * 0.7f, c.y - half * 0.2f), Size(half * 0.25f, half * 0.4f))
        }
        Telltale.BATTERY -> {
            drawRoundRect(col, Offset(c.x - half * 0.75f, c.y - half * 0.45f), Size(half * 1.5f, half), CornerRadius(2f), style = Stroke(s * 0.08f))
            drawLine(col, Offset(c.x - half * 0.45f, c.y), Offset(c.x - half * 0.1f, c.y), strokeWidth = s * 0.07f)
            drawLine(col, Offset(c.x + half * 0.15f, c.y), Offset(c.x + half * 0.5f, c.y), strokeWidth = s * 0.07f)
            drawLine(col, Offset(c.x + half * 0.32f, c.y - half * 0.17f), Offset(c.x + half * 0.32f, c.y + half * 0.17f), strokeWidth = s * 0.07f)
        }
        Telltale.FUEL -> {
            drawRoundRect(col, Offset(c.x - half * 0.55f, c.y - half * 0.7f), Size(half * 0.8f, half * 1.4f), CornerRadius(2f))
            drawLine(col, Offset(c.x + half * 0.25f, c.y - half * 0.3f), Offset(c.x + half * 0.6f, c.y + half * 0.3f), strokeWidth = s * 0.08f)
        }
    }
}

/**
 * Leather three-spoke steering wheel, used by the interactive steering control.
 * [angleDeg] rotates the whole wheel.
 */
fun DrawScope.drawSteeringWheel(angleDeg: Float, active: Boolean, honking: Boolean = false) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = min(size.width, size.height) / 2f * 0.94f
    drawCircle(Color.Black.copy(alpha = 0.35f), r * 1.02f, c.copy(y = c.y + 6f))
    rotate(angleDeg, c) {
        // rim
        drawCircle(Brush.sweepGradient(listOf(Color(0xFF2A2F36), Color(0xFF15181C), Color(0xFF2A2F36), Color(0xFF15181C), Color(0xFF2A2F36)), c), r, c, style = Stroke(r * 0.17f))
        drawCircle(Color.White.copy(alpha = 0.08f), r * 1.04f, c, style = Stroke(1.5f))
        // stitching on the rim
        drawCircle(Color(0xFF5B6470), r * 0.92f, c, style = Stroke(1f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4f, 4f))))
        // top centre marker
        drawArc(Color(0xFF3B82F6), 262f, 16f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(r * 0.17f))
        // spokes
        val spoke = Color(0xFF3A414B)
        drawLine(spoke, Offset(c.x - r * 0.9f, c.y + r * 0.05f), Offset(c.x - r * 0.28f, c.y + r * 0.1f), strokeWidth = r * 0.22f, cap = StrokeCap.Round)
        drawLine(spoke, Offset(c.x + r * 0.9f, c.y + r * 0.05f), Offset(c.x + r * 0.28f, c.y + r * 0.1f), strokeWidth = r * 0.22f, cap = StrokeCap.Round)
        drawLine(spoke, Offset(c.x, c.y + r * 0.9f), Offset(c.x, c.y + r * 0.3f), strokeWidth = r * 0.2f, cap = StrokeCap.Round)
        // spoke buttons
        drawCircle(Color(0xFF59626E), r * 0.05f, Offset(c.x - r * 0.58f, c.y + r * 0.07f))
        drawCircle(Color(0xFF59626E), r * 0.05f, Offset(c.x + r * 0.58f, c.y + r * 0.07f))
        // airbag hub
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF353C46), Color(0xFF1A1E24)), c.y - r * 0.34f, c.y + r * 0.34f), Offset(c.x - r * 0.36f, c.y - r * 0.3f), Size(r * 0.72f, r * 0.62f), CornerRadius(r * 0.2f))
        if (honking) drawCircle(Color(0xFFFFB020).copy(alpha = 0.35f), r * 0.3f, c)
        drawCircle(if (honking) Color(0xFFFFB020) else if (active) Color(0xFF3B82F6) else Color(0xFF8A94A3), r * 0.1f, c, style = Stroke(r * 0.03f))
        signText("DZ", c.x, c.y, r * 0.09f, Color(0xFFB0B8C4))
    }
}
