package com.autoquizdz.app.ui.simulator

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import com.autoquizdz.app.simulator.AiVehicle
import com.autoquizdz.app.simulator.CenterLine
import com.autoquizdz.app.simulator.LANE_W
import com.autoquizdz.app.simulator.Pedestrian
import com.autoquizdz.app.simulator.SEGMENT_LENGTH
import com.autoquizdz.app.simulator.SceneryType
import com.autoquizdz.app.simulator.Segment
import com.autoquizdz.app.simulator.SimEngine
import com.autoquizdz.app.simulator.Sprite
import com.autoquizdz.app.simulator.SpriteKind
import com.autoquizdz.app.simulator.TimeOfDay
import com.autoquizdz.app.simulator.TrafficLightController
import com.autoquizdz.app.simulator.VehicleKind
import com.autoquizdz.app.simulator.Weather
import com.autoquizdz.app.ui.graphics.VehiclePalette
import com.autoquizdz.app.ui.graphics.drawCarFront
import com.autoquizdz.app.ui.graphics.drawCarRear
import com.autoquizdz.app.ui.graphics.drawCarSide
import com.autoquizdz.app.ui.graphics.drawPedestrian
import com.autoquizdz.app.ui.graphics.drawPoliceOfficer
import com.autoquizdz.app.ui.graphics.drawRoadSign
import com.autoquizdz.app.ui.graphics.signText
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

/**
 * Real-time pseudo-3D renderer ("segment road" projection) for the first-person simulator.
 * Draws sky, parallax background, road surface with markings, roadside scenery built from the
 * shared graphics library, AI traffic, pedestrians and weather. Allocation-light: all per-frame
 * buffers are preallocated.
 */
class SimWorldRenderer {
    private val maxSeg = 110
    private val nX = FloatArray(maxSeg + 2)   // road centre offset (screen independent, metres)
    private val nZ = FloatArray(maxSeg + 2)   // dz (metres)
    private val nY = FloatArray(maxSeg + 2)   // road height (metres)
    private val segRefs = arrayOfNulls<Segment>(maxSeg + 2)
    private val absIndex = IntArray(maxSeg + 2)
    private val vehBuckets = Array(maxSeg + 2) { ArrayList<AiVehicle>(2) }
    private val pedBuckets = Array(maxSeg + 2) { ArrayList<Pedestrian>(1) }
    private val path = Path()

    // per-frame camera
    private var w = 0f
    private var horizon = 0f
    private var focal = 0f
    private var camX = 0f
    private var camY = 0f
    private var camZ = 0f
    private var yawShift = 0f
    private var fogDensity = 0f
    private var fogColor = Color(0xFFCFD8DC)
    private var night = false
    private var headlights = 0
    private var rain = false
    private var drawCount = 0

    // shading state for the object currently drawn
    private var curDz = 0f
    private var curX = 0f
    private var urbanLit = false
    val shade: (Color) -> Color = { c -> shadeAt(c, curDz, curX) }

    private fun shadeAt(c: Color, dz: Float, x: Float): Color {
        var col = c
        if (night) {
            var light = if (urbanLit) 0.42f else 0.16f
            if (headlights > 0) {
                val range = if (headlights == 2) 120f else 55f
                val inBeam = abs(x - camX) < 2.5f + dz * 0.25f
                if (dz < range && inBeam) light += (1f - dz / range) * 0.85f
            }
            light = light.coerceIn(0f, 1f)
            col = Color(col.red * light, col.green * light, col.blue * (light * 0.9f + 0.1f * 0.4f), col.alpha)
        }
        if (fogDensity > 0f) {
            val f = 1f - exp(-dz * fogDensity)
            col = lerp(col, fogColor, f.coerceIn(0f, 0.97f))
        } else if (rain) {
            val f = (1f - exp(-dz * 0.006f)) * 0.55f
            col = lerp(col, fogColor, f)
        } else {
            // atmospheric perspective
            val f = (1f - exp(-dz * 0.0022f)) * 0.5f
            col = lerp(col, if (night) Color(0xFF0B1426) else Color(0xFFBFD7EA), f)
        }
        return col
    }

    fun DrawScope.render(e: SimEngine, viewportH: Float) {
        val track = e.track
        w = size.width
        val h = viewportH
        horizon = h * 0.47f
        focal = (w / 2f) / tan(Math.toRadians(36.0)).toFloat()
        camX = e.x
        camZ = e.z - 1.5f
        camY = track.heightAt(camZ) + 1.22f
        yawShift = -focal * (e.lateralVel / max(abs(e.speed), 4f)) * 0.55f
        night = e.cond.time == TimeOfDay.NIGHT
        headlights = e.input.headlights
        rain = e.cond.weather == Weather.RAIN
        fogDensity = when (e.cond.weather) { Weather.FOG -> 0.032f; else -> 0f }
        fogColor = when {
            e.cond.weather == Weather.FOG && night -> Color(0xFF29323C)
            e.cond.weather == Weather.FOG -> Color(0xFFD5DCE1)
            rain && night -> Color(0xFF1C232B)
            rain -> Color(0xFF8E9AA6)
            else -> Color(0xFFBFD7EA)
        }
        drawCount = if (e.cond.weather == Weather.FOG) 60 else maxSeg
        val sceneryNow = e.segment.scenery
        urbanLit = sceneryNow == SceneryType.URBAN || sceneryNow == SceneryType.HIGHWAY && night

        clipRect(0f, 0f, w, h) {
            drawSky(e, h, sceneryNow)
            projectSegments(e)
            bucketActors(e)
            drawSegmentsFarToNear(e, h)
            if (night && headlights > 0) drawHeadlightBeam(h)
            if (rain) drawRain(e, h)
            if (e.cond.weather == Weather.FOG) drawRect(Brush.verticalGradient(listOf(fogColor.copy(alpha = 0.0f), fogColor.copy(alpha = 0.35f), fogColor.copy(alpha = 0.0f)), 0f, h))
        }
    }

    // ----------------------------------------------------------------------------- projection
    private fun projectSegments(e: SimEngine) {
        val track = e.track
        val n = track.segments.size
        val baseIdx = floor(camZ / SEGMENT_LENGTH).toInt()
        val basePct = (camZ - baseIdx * SEGMENT_LENGTH) / SEGMENT_LENGTH
        val k = 0.0115f
        val base = segAt(track.segments, baseIdx, track.looped)
        var dx = -(base.curve * k * basePct)
        var off = 0f
        for (i in 0..drawCount) {
            val ai = baseIdx + i
            val seg = segAt(track.segments, ai, track.looped)
            segRefs[i] = if (!track.looped && (ai < 0 || ai >= n)) null else seg
            absIndex[i] = ai
            nZ[i] = ai * SEGMENT_LENGTH - camZ
            nX[i] = off
            nY[i] = track.heightAt(ai * SEGMENT_LENGTH)
            off += dx
            dx += seg.curve * k
        }
    }

    private fun segAt(list: List<Segment>, i: Int, looped: Boolean): Segment {
        val n = list.size
        return if (looped) list[((i % n) + n) % n] else list[i.coerceIn(0, n - 1)]
    }

    /** Screen x for world lateral position [x] at node i (with interpolation t towards i+1). */
    private fun sx(i: Int, x: Float): Float {
        val dz = max(nZ[i], 0.35f)
        return w / 2f + yawShift + focal * (x + nX[i] - camX) / dz
    }

    private fun sy(i: Int, yOff: Float = 0f): Float {
        val dz = max(nZ[i], 0.35f)
        return horizon - focal * (nY[i] + yOff - camY) / dz
    }

    private fun ppm(i: Int) = focal / max(nZ[i], 0.35f)

    private fun bucketActors(e: SimEngine) {
        for (b in vehBuckets) b.clear()
        for (b in pedBuckets) b.clear()
        for (v in e.vehicles) {
            if (!v.active && v.dir == 0) continue
            val i = floor((v.z - (absIndex[0] * SEGMENT_LENGTH)) / SEGMENT_LENGTH).toInt()
            if (i in 1 until drawCount) vehBuckets[i].add(v)
        }
        for (p in e.pedestrians) {
            if (p.done && !p.walking && p.x <= p.toX) continue
            val i = floor((p.z - (absIndex[0] * SEGMENT_LENGTH)) / SEGMENT_LENGTH).toInt()
            if (i in 1 until drawCount) pedBuckets[i].add(p)
        }
    }

    // ----------------------------------------------------------------------------- sky
    private fun DrawScope.drawSky(e: SimEngine, h: Float, scenery: SceneryType) {
        val top: Color; val bottom: Color
        when {
            night -> { top = Color(0xFF020812); bottom = Color(0xFF14243D) }
            e.cond.weather == Weather.FOG -> { top = Color(0xFFB8C3CC); bottom = fogColor }
            rain -> { top = Color(0xFF4A5560); bottom = Color(0xFF8E9AA6) }
            else -> { top = Color(0xFF2F7FD6); bottom = Color(0xFFCFE6F7) }
        }
        drawRect(Brush.verticalGradient(listOf(top, bottom), 0f, horizon + 10f), size = Size(w, h))
        val bg = e.bgOffset * w
        if (night) {
            for (i in 0 until 60) {
                val sx = ((i * 137.5f + bg * 0.2f) % w + w) % w
                val sy = (i * 71.3f) % (horizon * 0.85f)
                drawCircle(Color.White.copy(alpha = 0.35f + (i % 5) * 0.12f), if (i % 7 == 0) 1.6f else 1f, Offset(sx, sy))
            }
            val mx = ((w * 0.75f + bg * 0.3f) % w + w) % w
            drawCircle(Color(0xFFFFF8E1).copy(alpha = 0.18f), 34f, Offset(mx, horizon * 0.3f))
            drawCircle(Color(0xFFFFF8E1), 15f, Offset(mx, horizon * 0.3f))
        } else if (e.cond.weather == Weather.CLEAR) {
            val sunX = ((w * 0.2f + bg * 0.3f) % (w * 1.4f) + w * 1.4f) % (w * 1.4f) - w * 0.2f
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFDE7).copy(alpha = 0.9f), Color(0x00FFFDE7)), Offset(sunX, horizon * 0.22f), 110f), 110f, Offset(sunX, horizon * 0.22f))
            for (c in 0 until 5) {
                val cx = ((c * w * 0.31f + bg * 0.5f + e.time * 4f) % (w * 1.3f) + w * 1.3f) % (w * 1.3f) - w * 0.15f
                val cy = horizon * (0.18f + (c % 3) * 0.12f)
                val s = 1f + (c % 2) * 0.5f
                drawOval(Color.White.copy(alpha = 0.85f), Offset(cx, cy), Size(90f * s, 22f * s))
                drawOval(Color.White.copy(alpha = 0.9f), Offset(cx + 22f * s, cy - 12f * s), Size(50f * s, 28f * s))
            }
        } else if (rain) {
            for (c in 0 until 6) {
                val cx = ((c * w * 0.25f + bg * 0.5f) % (w * 1.3f) + w * 1.3f) % (w * 1.3f) - w * 0.15f
                drawOval(Color(0xFF5D6A76).copy(alpha = 0.8f), Offset(cx, horizon * (0.08f + (c % 3) * 0.1f)), Size(220f, 50f))
            }
        }
        // distant parallax layers
        val ridgeCol = when {
            night -> Color(0xFF0E1A2B)
            e.cond.weather == Weather.FOG -> Color(0xFFC3CCD3)
            rain -> Color(0xFF6B7782)
            scenery == SceneryType.MOUNTAIN -> Color(0xFF5E7A8C)
            else -> Color(0xFF86A2B8)
        }
        path.reset()
        path.moveTo(0f, horizon + 2f)
        var x = 0f
        val amp = if (scenery == SceneryType.MOUNTAIN) horizon * 0.42f else horizon * 0.16f
        while (x <= w + 8f) {
            val u = (x + bg * 0.35f) / w
            val yy = horizon - amp * (0.55f + 0.25f * sin(u * 6.1f) + 0.15f * sin(u * 13.7f + 1.3f) + 0.05f * sin(u * 31f))
            path.lineTo(x, yy)
            x += 8f
        }
        path.lineTo(w, horizon + 2f); path.close()
        drawPath(path, ridgeCol)
        if (scenery == SceneryType.MOUNTAIN && !night && e.cond.weather == Weather.CLEAR) {
            // snow caps of the Djurdjura-like ridge
            path.reset()
            x = 0f
            var started = false
            while (x <= w + 8f) {
                val u = (x + bg * 0.35f) / w
                val yy = horizon - amp * (0.55f + 0.25f * sin(u * 6.1f) + 0.15f * sin(u * 13.7f + 1.3f) + 0.05f * sin(u * 31f))
                if (yy < horizon - amp * 0.78f) {
                    if (!started) { path.moveTo(x, horizon - amp * 0.78f); started = true }
                    path.lineTo(x, yy)
                } else if (started) { path.lineTo(x, horizon - amp * 0.78f); path.close(); started = false }
                x += 8f
            }
            drawPath(path, Color.White.copy(alpha = 0.85f))
        }
        // near hills / city skyline
        val nearCol = when {
            night -> Color(0xFF0A1322)
            e.cond.weather == Weather.FOG -> Color(0xFFC9D1D7)
            scenery == SceneryType.URBAN -> Color(0xFF9AA9B6)
            scenery == SceneryType.RURAL -> Color(0xFF7E9B5E)
            scenery == SceneryType.HIGHWAY -> Color(0xFF8FA06A)
            else -> Color(0xFF4F6B45)
        }
        if (scenery == SceneryType.URBAN) {
            var bx = -((bg * 0.6f) % 70f + 70f) % 70f
            var i = 0
            while (bx < w) {
                val bh = horizon * (0.08f + ((i * 37) % 11) / 60f)
                drawRect(nearCol, Offset(bx, horizon - bh), Size(58f, bh + 2f))
                if (night) for (wy in 0 until 3) drawRect(Color(0xFFFFE082).copy(alpha = 0.5f), Offset(bx + 10f + (wy * 17) % 30, horizon - bh + 8f + wy * 9f), Size(4f, 4f))
                if (i % 9 == 4) { // minaret silhouette
                    drawRect(nearCol, Offset(bx + 24f, horizon - bh - 40f), Size(10f, 42f))
                    drawCircle(nearCol, 7f, Offset(bx + 29f, horizon - bh - 42f))
                }
                bx += 62f + (i % 3) * 10f
                i++
            }
        } else {
            path.reset(); path.moveTo(0f, horizon + 2f); x = 0f
            while (x <= w + 8f) {
                val u = (x + bg * 0.6f) / w
                path.lineTo(x, horizon - horizon * 0.06f * (1.2f + sin(u * 9f) + 0.5f * sin(u * 23f)))
                x += 10f
            }
            path.lineTo(w, horizon + 2f); path.close()
            drawPath(path, nearCol)
        }
    }

    // ----------------------------------------------------------------------------- segments
    private fun DrawScope.drawSegmentsFarToNear(e: SimEngine, h: Float) {
        for (i in drawCount - 1 downTo 0) {
            val seg = segRefs[i] ?: continue
            if (nZ[i + 1] <= 0.4f) continue
            val y1 = sy(i).coerceAtMost(h + 400f)
            val y2 = sy(i + 1)
            curDz = max(nZ[i], 0f)
            curX = camX
            if (y2 < y1) drawSegmentSurface(i, seg, y1, y2, h)
            drawSegmentObjects(e, i, seg)
        }
    }

    private fun groundColor(seg: Segment, alt: Boolean): Color = when (seg.scenery) {
        SceneryType.URBAN -> if (alt) Color(0xFFC9BFAE) else Color(0xFFC3B9A7)
        SceneryType.RURAL -> if (alt) Color(0xFF9DAE5A) else Color(0xFF94A553)
        SceneryType.MOUNTAIN -> if (alt) Color(0xFF6E8B4A) else Color(0xFF668244)
        SceneryType.HIGHWAY -> if (alt) Color(0xFFA9AE6A) else Color(0xFFA1A664)
    }

    private fun DrawScope.quad(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float, x4: Float, y4: Float, c: Color) {
        path.reset()
        path.moveTo(x1, y1); path.lineTo(x2, y2); path.lineTo(x3, y3); path.lineTo(x4, y4); path.close()
        drawPath(path, c)
    }

    /** Quad for a strip between lateral positions a..b on segment i. */
    private fun DrawScope.strip(i: Int, a: Float, b: Float, y1: Float, y2: Float, c: Color) {
        quad(sx(i, a), y1, sx(i, b), y1, sx(i + 1, b), y2, sx(i + 1, a), y2, c)
    }

    private fun DrawScope.drawSegmentSurface(i: Int, seg: Segment, y1: Float, y2: Float, h: Float) {
        val ai = absIndex[i]
        val alt = (ai / 3) % 2 == 0
        val dz = curDz
        val p = seg.profile
        // terrain band
        drawRect(shadeAt(groundColor(seg, alt), dz, camX + 30f), Offset(0f, y2), Size(w, y1 - y2 + 1f))

        val asphalt = when {
            rain -> if (alt) Color(0xFF3A3F45) else Color(0xFF383D43)
            else -> if (alt) Color(0xFF5A5E63) else Color(0xFF575B60)
        }
        val L = p.leftEdge
        val R = p.rightEdge
        // sidewalks (urban) / shoulders
        when (seg.scenery) {
            SceneryType.URBAN -> {
                if (!seg.junction) {
                    val pave = if (alt) Color(0xFFB8B2A7) else Color(0xFFAFA99E)
                    strip(i, R + 0.2f, R + 4.2f, y1, y2, shadeAt(pave, dz, R + 2f))
                    strip(i, L - 4.2f, L - 0.2f, y1, y2, shadeAt(pave, dz, L - 2f))
                    // kerbs: Algerian red & white painted kerb stones near junctions, grey elsewhere
                    val kerbPaint = (ai % 2 == 0) && (seg.speedLimit <= 40 || seg.stopLine)
                    val kerb = if (kerbPaint) Color(0xFFD32F2F) else Color(0xFFE0E0E0)
                    strip(i, R, R + 0.2f, y1, y2, shadeAt(kerb, dz, R))
                    strip(i, L - 0.2f, L, y1, y2, shadeAt(kerb, dz, L))
                } else {
                    // cross street
                    strip(i, -60f, 60f, y1, y2, shadeAt(asphalt, dz, 0f))
                }
            }
            SceneryType.HIGHWAY -> {
                strip(i, R, R + 3.0f, y1, y2, shadeAt(Color(0xFF66696D), dz, R + 1.5f))   // emergency lane
                strip(i, L - 1.2f, L, y1, y2, shadeAt(Color(0xFF66696D), dz, L))
            }
            else -> {
                val shoulder = if (seg.gravelShoulder) Color(0xFF9C8F78) else Color(0xFF8F8A7A)
                strip(i, R, R + 1.2f, y1, y2, shadeAt(shoulder, dz, R))
                strip(i, L - 1.2f, L, y1, y2, shadeAt(shoulder, dz, L))
                if (seg.curve != 0f && seg.scenery == SceneryType.MOUNTAIN) {
                    val rc = if (ai % 2 == 0) Color(0xFFD32F2F) else Color.White
                    strip(i, R + 1.2f, R + 1.5f, y1, y2, shadeAt(rc, dz, R))
                    strip(i, L - 1.5f, L - 1.2f, y1, y2, shadeAt(rc, dz, L))
                }
            }
        }
        if (seg.junction && seg.scenery != SceneryType.URBAN) strip(i, -60f, 60f, y1, y2, shadeAt(asphalt, dz, 0f))
        // carriageway
        strip(i, L, R, y1, y2, shadeAt(asphalt, dz, 0f))
        if (seg.parkingBay) {
            strip(i, R, R + 2.5f, y1, y2, shadeAt(Color(0xFF4F5B6B), dz, R + 1f))
            strip(i, R + 2.4f, R + 2.55f, y1, y2, shadeAt(Color(0xFFE0E0E0), dz, R + 2f))
            if (ai % 4 == 0) {
                val yy = y1
                strip(i, R, R + 2.5f, yy, yy - (y1 - y2) * 0.12f, shadeAt(Color.White, dz, R))
            }
        }
        // wet road reflections
        if (rain && i < 30 && ai % 2 == 0) strip(i, L + 0.5f, R - 0.5f, y1, y2, Color.White.copy(alpha = 0.035f))

        val mark = shadeAt(Color(0xFFF2F2F2), dz, 0f)
        val lw = 0.13f
        if (!seg.junction) {
            if (p.twoWay) {
                val dashOn = ai % 3 == 0
                when (seg.centerLine) {
                    CenterLine.DASHED -> if (dashOn) strip(i, -lw / 2, lw / 2, y1, y2, mark)
                    CenterLine.SOLID -> strip(i, -lw / 2, lw / 2, y1, y2, mark)
                    CenterLine.MIXED_DASHED_MY_SIDE -> { strip(i, -0.22f, -0.22f + lw, y1, y2, mark); if (dashOn) strip(i, 0.09f, 0.09f + lw, y1, y2, mark) }
                    CenterLine.MIXED_SOLID_MY_SIDE -> { if (dashOn) strip(i, -0.22f, -0.22f + lw, y1, y2, mark); strip(i, 0.09f, 0.09f + lw, y1, y2, mark) }
                    CenterLine.NONE -> Unit
                }
                if (seg.scenery != SceneryType.URBAN) {
                    if (ai % 4 != 3) {
                        strip(i, R - 0.3f, R - 0.3f + lw, y1, y2, mark)
                        strip(i, L + 0.3f - lw, L + 0.3f, y1, y2, mark)
                    }
                }
            } else {
                strip(i, L + 0.25f, L + 0.25f + 0.15f, y1, y2, mark)
                strip(i, R - 0.4f, R - 0.25f, y1, y2, mark)
                for (lane in 1 until p.lanesPerDirection) if (ai % 4 == 0) { val u = L + lane * LANE_W; strip(i, u - 0.075f, u + 0.075f, y1, y2, mark) }
            }
        }
        // transverse markings (drawn at the near edge of the segment)
        if (seg.stopLine) {
            val yb = y1; val yt = y1 - (y1 - y2) * 0.12f
            strip(i, 0.1f, R - 0.1f, yb, yt, mark)
        }
        if (seg.yieldLine) {
            val yb = y1; val yt = y1 - (y1 - y2) * 0.1f
            var u = 0.2f
            while (u < R - 0.3f) { strip(i, u, u + 0.5f, yb, yt, mark); u += 0.9f }
            // painted give-way triangle
            if (ppm(i) > 6f) {
                val cx = sx(i, R / 2f); val ty = y2 + (y1 - y2) * 0.35f
                quad(cx - ppm(i) * 0.6f, y2 + (y1 - y2) * 0.2f, cx + ppm(i) * 0.6f, y2 + (y1 - y2) * 0.2f, cx, ty + (y1 - y2) * 0.25f, cx, ty + (y1 - y2) * 0.25f, mark)
            }
        }
        if (seg.crosswalk) {
            val y0 = if (seg.stopLine) y1 - (y1 - y2) * 0.25f else y1
            var u = L + 0.3f
            while (u < R - 0.4f) { strip(i, u, u + 0.5f, y0, y2 + (y1 - y2) * 0.05f, mark); u += 1.0f }
        }
    }

    // ----------------------------------------------------------------------------- objects
    private fun DrawScope.drawSegmentObjects(e: SimEngine, i: Int, seg: Segment) {
        val dz = nZ[i]
        if (dz < 0.6f) return
        val base = sy(i)
        val scale = ppm(i)
        // static sprites: furthest from centre first so near-road objects overlap correctly
        val sprites = seg.sprites
        for (pass in 0..1) for (s in sprites) {
            val farSide = abs(s.x) > 7f
            if ((pass == 0) != farSide) continue
            curDz = dz; curX = s.x
            drawSprite(e, s, sx(i, s.x), base, scale, i, seg)
        }
        // pedestrians
        for (p in pedBuckets[i]) {
            val t = ((p.z - absIndex[i] * SEGMENT_LENGTH) / SEGMENT_LENGTH).coerceIn(0f, 1f)
            val pdz = max(nZ[i] + t * SEGMENT_LENGTH, 0.5f)
            val pp = focal / pdz
            val px = w / 2f + yawShift + focal * (p.x + nX[i] + (nX[i + 1] - nX[i]) * t - camX) / pdz
            val py = horizon - focal * (nY[i] - camY) / pdz
            curDz = pdz; curX = p.x
            drawPedestrian(px, py, 1.72f * pp, p.phase, p.variant, shade)
        }
        // vehicles
        for (v in vehBuckets[i]) {
            val t = ((v.z - absIndex[i] * SEGMENT_LENGTH) / SEGMENT_LENGTH).coerceIn(0f, 1f)
            val vdz = nZ[i] + t * SEGMENT_LENGTH
            if (vdz < 1.2f) continue
            val pp = focal / vdz
            val vx = w / 2f + yawShift + focal * (v.x + nX[i] + (nX[i + 1] - nX[i]) * t - camX) / vdz
            val vy = horizon - focal * (nY[i] - camY) / vdz
            curDz = vdz; curX = v.x
            drawVehicle(e, v, vx, vy, pp)
        }
    }

    private fun DrawScope.drawVehicle(e: SimEngine, v: AiVehicle, x: Float, y: Float, pp: Float) {
        val body = VehiclePalette.body(v.colorIndex)
        when (v.dir) {
            1 -> {
                val amb = v.kind == VehicleKind.AMBULANCE
                drawCarRear(x, y, pp, if (amb) Color.White else body, v.braking, v.indicator, e.blinkOn, night, shade,
                    truck = v.kind == VehicleKind.TRUCK || amb, bus = v.kind == VehicleKind.BUS, ambulance = amb)
                if (amb) {
                    val wv = 2.45f * pp
                    drawRect(Color(0xFFD32F2F), Offset(x - wv / 2, y - 2.2f * pp), Size(wv, 0.25f * pp))
                    val c1 = if (e.blinkOn) Color(0xFF2979FF) else Color(0xFFFF1744)
                    drawCircle(c1.copy(alpha = 0.35f), 1.2f * pp, Offset(x, y - 3.3f * pp))
                    drawRect(c1, Offset(x - wv * 0.35f, y - 3.35f * pp), Size(wv * 0.7f, 0.18f * pp))
                }
            }
            -1 -> drawCarFront(x, y, pp, body, headlights = night || e.cond.weather != Weather.CLEAR, shade = shade,
                truck = v.kind == VehicleKind.TRUCK, taxi = v.kind == VehicleKind.TAXI)
            else -> {
                val facingRight = v.targetX > v.x
                drawCarSide(x, y, pp, body, facingRight, shade, van = v.kind == VehicleKind.VAN, headlights = night, braking = v.braking)
            }
        }
    }

    private fun DrawScope.drawSprite(e: SimEngine, s: Sprite, x: Float, y: Float, ppm: Float, i: Int, seg: Segment) {
        if (ppm < 0.25f) return
        // large roadside structures right beside the camera would fill the windscreen
        if (curDz < 7f && (s.kind == SpriteKind.BUILDING || s.kind == SpriteKind.MOSQUE || s.kind == SpriteKind.SHOP)) return
        val sh = shade
        when (s.kind) {
            SpriteKind.SIGN -> {
                val pole = sh(Color(0xFF8A9199))
                val signSize = (if (s.code.startsWith("G_CITY") || s.code == "RW_END" || s.code.startsWith("TMP_DEV")) 1.3f else 0.9f) * ppm
                val top = y - 2.4f * ppm
                drawLine(pole, Offset(x, y), Offset(x, top), strokeWidth = max(1f, 0.08f * ppm))
                if (signSize > 3f) {
                    drawRoadSign(s.code, Offset(x, top - signSize * 0.32f), signSize)
                    // fog / night veil on the sign face
                    if (fogDensity > 0f) {
                        val f = (1f - exp(-curDz * fogDensity)).coerceIn(0f, 0.95f)
                        drawRect(fogColor.copy(alpha = f), Offset(x - signSize / 2f, top - signSize * 0.85f), Size(signSize, signSize * 1.05f))
                    } else if (night) {
                        val lit = headlights > 0 && curDz < (if (headlights == 2) 140f else 70f)
                        if (!lit) drawRect(Color.Black.copy(alpha = 0.6f), Offset(x - signSize / 2f, top - signSize * 0.85f), Size(signSize, signSize * 1.05f))
                    }
                }
            }
            SpriteKind.TRAFFIC_LIGHT -> {
                val ctrl = e.track.light(s.lightId)
                val st = ctrl?.state() ?: TrafficLightController.State.GREEN
                val pole = sh(Color(0xFF4B5563))
                val top = y - 3.4f * ppm
                drawLine(pole, Offset(x, y), Offset(x, top), strokeWidth = max(1f, 0.12f * ppm))
                // cantilever over the road on the right-hand light
                val headX = if (s.variant == 0) x - 1.6f * ppm else x
                if (s.variant == 0) drawLine(pole, Offset(x, top + 0.2f * ppm), Offset(headX, top + 0.2f * ppm), strokeWidth = max(1f, 0.1f * ppm))
                val hw = 0.36f * ppm; val hh = 1.0f * ppm
                drawRoundRect(sh(Color(0xFF15181C)), Offset(headX - hw / 2, top), Size(hw, hh), CornerRadius(hw * 0.2f))
                val r = hw * 0.32f
                fun lampC(idx: Int, on: Boolean, c: Color) {
                    val cy = top + hh * (0.2f + idx * 0.3f)
                    if (on) {
                        drawCircle(c.copy(alpha = 0.3f), r * 3f, Offset(headX, cy))
                        drawCircle(c, r, Offset(headX, cy))
                    } else drawCircle(sh(c.copy(alpha = 0.25f)), r, Offset(headX, cy))
                }
                lampC(0, st == TrafficLightController.State.RED, Color(0xFFFF3B30))
                lampC(1, st == TrafficLightController.State.YELLOW, Color(0xFFFFB000))
                lampC(2, st == TrafficLightController.State.GREEN, Color(0xFF34C759))
            }
            SpriteKind.LAMP -> {
                val pole = sh(Color(0xFF6B7280))
                val top = y - 8f * ppm
                drawLine(pole, Offset(x, y), Offset(x, top), strokeWidth = max(1f, 0.15f * ppm))
                val dir = if (s.variant == 1) 1f else -1f
                val headX = x + dir * 1.8f * ppm
                drawLine(pole, Offset(x, top), Offset(headX, top), strokeWidth = max(1f, 0.12f * ppm))
                drawRoundRect(sh(Color(0xFF9CA3AF)), Offset(headX - 0.4f * ppm, top - 0.05f * ppm), Size(0.8f * ppm, 0.25f * ppm), CornerRadius(0.1f * ppm))
                if (night) {
                    drawCircle(Color(0xFFFFE0A3).copy(alpha = 0.22f), 3.2f * ppm, Offset(headX, top + 0.4f * ppm))
                    drawCircle(Color(0xFFFFF1C7), 0.25f * ppm, Offset(headX, top + 0.2f * ppm))
                }
            }
            SpriteKind.TREE -> tree(x, y, ppm, Color(0xFF3E7B3A), 1.0f)
            SpriteKind.OLIVE -> tree(x, y, ppm * 0.7f, Color(0xFF7D8F53), 1.25f)
            SpriteKind.BUSH -> {
                drawOval(sh(Color(0xFF55803F)), Offset(x - 1.2f * ppm, y - 1.1f * ppm), Size(2.4f * ppm, 1.2f * ppm))
                drawOval(sh(Color(0xFF6A9750)), Offset(x - 0.8f * ppm, y - 1.4f * ppm), Size(1.4f * ppm, 0.9f * ppm))
            }
            SpriteKind.PINE -> {
                drawRect(sh(Color(0xFF5D4037)), Offset(x - 0.15f * ppm, y - 1.5f * ppm), Size(0.3f * ppm, 1.5f * ppm))
                for (k in 0..2) {
                    val tw = (2.4f - k * 0.6f) * ppm; val ty = y - (1.2f + k * 1.6f) * ppm
                    quad(x - tw / 2, ty, x + tw / 2, ty, x, ty - 2.4f * ppm, x, ty - 2.4f * ppm, sh(Color(0xFF2E5D3A)))
                }
            }
            SpriteKind.PALM -> {
                val top = y - 7f * ppm
                path.reset(); path.moveTo(x, y); path.quadraticBezierTo(x + 0.6f * ppm, y - 4f * ppm, x + 0.2f * ppm, top)
                drawPath(path, sh(Color(0xFF8D6E4F)), style = androidx.compose.ui.graphics.drawscope.Stroke(max(1f, 0.32f * ppm)))
                for (k in 0 until 7) {
                    val a = -2.9f + k * 0.48f
                    val ex = x + 0.2f * ppm + kotlin.math.cos(a) * 2.6f * ppm
                    val ey = top + kotlin.math.sin(a) * 1.1f * ppm + 0.9f * ppm
                    path.reset(); path.moveTo(x + 0.2f * ppm, top)
                    path.quadraticBezierTo((x + ex) / 2, top - 0.9f * ppm, ex, ey)
                    drawPath(path, sh(Color(0xFF3F7D3A)), style = androidx.compose.ui.graphics.drawscope.Stroke(max(1f, 0.28f * ppm), cap = StrokeCap.Round))
                }
            }
            SpriteKind.BUILDING -> building(x, y, ppm, s.variant, s.x < 0)
            SpriteKind.SHOP -> {
                building(x, y, ppm, 2, s.x < 0)
                val bw = 9f * ppm
                drawRect(sh(listOf(Color(0xFF1E88E5), Color(0xFF43A047), Color(0xFFE53935))[s.variant % 3]), Offset(x - bw / 2, y - 3.2f * ppm), Size(bw, 0.6f * ppm))
                if (ppm > 6f) signText(listOf("مخبزة", "مقهى", "صيدلية")[s.variant % 3], x, y - 2.9f * ppm, 0.45f * ppm, Color.White, condensed = false)
            }
            SpriteKind.MOSQUE -> {
                val c = sh(Color(0xFFF4F1EA))
                drawRect(c, Offset(x - 6f * ppm, y - 6f * ppm), Size(12f * ppm, 6f * ppm))
                drawArc(sh(Color(0xFF2E7D6B)), 180f, 180f, true, Offset(x - 3.5f * ppm, y - 9.5f * ppm), Size(7f * ppm, 7f * ppm))
                drawRect(c, Offset(x + 6.5f * ppm, y - 17f * ppm), Size(1.8f * ppm, 17f * ppm))
                drawRect(sh(Color(0xFF2E7D6B)), Offset(x + 6.2f * ppm, y - 17.8f * ppm), Size(2.4f * ppm, 0.9f * ppm))
                drawCircle(sh(Color(0xFFFFC107)), 0.3f * ppm, Offset(x + 7.4f * ppm, y - 18.3f * ppm))
                for (k in 0..3) drawArc(sh(Color(0xFF455A64)), 180f, 180f, true, Offset(x - 5f * ppm + k * 2.6f * ppm, y - 4f * ppm), Size(1.6f * ppm, 2f * ppm))
            }
            SpriteKind.CONE -> {
                val ch = 0.75f * ppm
                quad(x - 0.06f * ppm, y - ch, x + 0.06f * ppm, y - ch, x + 0.22f * ppm, y, x - 0.22f * ppm, y, sh(Color(0xFFFF5722)))
                drawRect(sh(Color.White), Offset(x - 0.13f * ppm, y - ch * 0.55f), Size(0.26f * ppm, ch * 0.16f))
            }
            SpriteKind.BARRIER -> {
                val bw = 2.4f * ppm; val bh = 1.0f * ppm
                drawLine(sh(Color(0xFF424242)), Offset(x - bw * 0.4f, y), Offset(x - bw * 0.4f, y - bh), strokeWidth = max(1f, 0.1f * ppm))
                drawLine(sh(Color(0xFF424242)), Offset(x + bw * 0.4f, y), Offset(x + bw * 0.4f, y - bh), strokeWidth = max(1f, 0.1f * ppm))
                for (k in 0..5) drawRect(sh(if (k % 2 == 0) Color(0xFFD32F2F) else Color.White), Offset(x - bw / 2 + k * bw / 6, y - bh), Size(bw / 6 + 1f, 0.3f * ppm))
            }
            SpriteKind.GUARDRAIL -> {
                // continuous rail between this node and the next
                val gx1 = sx(i, s.x); val gx2 = sx(i + 1, s.x)
                val y1 = sy(i); val y2 = sy(i + 1)
                val p1 = ppm; val p2 = ppm(i + 1)
                val railH = if (s.variant == 1) 0.85f else 0.75f
                quad(gx1, y1 - railH * p1, gx2, y2 - railH * p2, gx2, y2 - (railH - 0.32f) * p2, gx1, y1 - (railH - 0.32f) * p1, sh(Color(0xFFB0BEC5)))
                drawLine(sh(Color(0xFF546E7A)), Offset(gx1, y1), Offset(gx1, y1 - railH * p1), strokeWidth = max(1f, 0.12f * p1))
            }
            SpriteKind.ROCK -> drawOval(sh(Color(0xFF8D8478)), Offset(x - 1.2f * ppm, y - 1.1f * ppm), Size(2.4f * ppm, 1.3f * ppm))
            SpriteKind.FENCE -> {
                drawLine(sh(Color(0xFF795548)), Offset(x, y), Offset(x, y - 1.1f * ppm), strokeWidth = max(1f, 0.1f * ppm))
                drawLine(sh(Color(0xFF9E9E9E)), Offset(x, y - 0.9f * ppm), Offset(sx(i + 1, s.x), sy(i + 1) - 0.9f * ppm(i + 1)), strokeWidth = 1f)
                drawLine(sh(Color(0xFF9E9E9E)), Offset(x, y - 0.5f * ppm), Offset(sx(i + 1, s.x), sy(i + 1) - 0.5f * ppm(i + 1)), strokeWidth = 1f)
            }
            SpriteKind.BILLBOARD -> {
                drawLine(sh(Color(0xFF616161)), Offset(x, y), Offset(x, y - 4f * ppm), strokeWidth = max(1f, 0.2f * ppm))
                drawRect(sh(Color(0xFF0D47A1)), Offset(x - 3f * ppm, y - 7f * ppm), Size(6f * ppm, 3.2f * ppm))
                drawRect(sh(Color(0xFFFFC107)), Offset(x - 2.6f * ppm, y - 6.6f * ppm), Size(2f * ppm, 2.4f * ppm))
            }
            SpriteKind.PARKED_CAR -> drawCarRear(x, y, ppm, VehiclePalette.body(s.variant), night = false, shade = sh)
            SpriteKind.ROUNDABOUT_ISLAND -> {
                val r = 6f * ppm
                drawOval(sh(Color(0xFFE0E0E0)), Offset(x - r, y - r * 0.32f), Size(r * 2f, r * 0.5f))
                drawOval(sh(Color(0xFF5E9A45)), Offset(x - r * 0.93f, y - r * 0.3f), Size(r * 1.86f, r * 0.42f))
                if (s.variant % 6 == 0 || s.variant == 99) {
                    // central monument with Algerian flag colours
                    drawRect(sh(Color(0xFFECEFF1)), Offset(x - 0.5f * ppm, y - 5f * ppm), Size(1f * ppm, 5f * ppm))
                    drawRect(sh(Color(0xFF00843D)), Offset(x + 0.5f * ppm, y - 5f * ppm), Size(1.2f * ppm, 1.6f * ppm))
                    drawRect(sh(Color.White), Offset(x + 1.7f * ppm, y - 5f * ppm), Size(1.2f * ppm, 1.6f * ppm))
                    drawCircle(sh(Color(0xFFD21034)), 0.42f * ppm, Offset(x + 1.75f * ppm, y - 4.2f * ppm), style = androidx.compose.ui.graphics.drawscope.Stroke(0.15f * ppm))
                    tree(x - 3f * ppm, y - 0.1f * ppm, ppm * 0.8f, Color(0xFF3E7B3A), 1f)
                } else tree(x, y - 0.1f * ppm, ppm * 0.6f, Color(0xFF4B8C3F), 1f)
            }
            SpriteKind.BUS_SHELTER -> {
                drawRect(sh(Color(0xFF90A4AE)), Offset(x - 2f * ppm, y - 2.6f * ppm), Size(4f * ppm, 0.2f * ppm))
                drawRect(sh(Color(0xFF90CAF9).copy(alpha = 0.6f)), Offset(x - 1.9f * ppm, y - 2.4f * ppm), Size(3.8f * ppm, 2.2f * ppm))
                drawRoadSign("G_BUS_STOP", Offset(x + 2.3f * ppm, y - 2.8f * ppm), 0.7f * ppm)
            }
            SpriteKind.POLICE_OFFICER -> drawPoliceOfficer(x, y, 1.8f * ppm, armsOut = false, shade = sh)
            SpriteKind.WORKER -> {
                drawPedestrian(x, y, 1.75f * ppm, e.time * 2f, 0, sh, facingLeft = true)
                drawRect(sh(Color(0xFFFFEB3B)), Offset(x - 0.2f * ppm, y - 1.45f * ppm), Size(0.4f * ppm, 0.5f * ppm))
            }
        }
    }

    private fun DrawScope.tree(x: Float, y: Float, ppm: Float, col: Color, wide: Float) {
        val sh = shade
        drawRect(sh(Color(0xFF6D4C41)), Offset(x - 0.18f * ppm, y - 2.2f * ppm), Size(0.36f * ppm, 2.2f * ppm))
        drawCircle(sh(lerp(col, Color.Black, 0.15f)), 1.8f * ppm * wide, Offset(x, y - 3.6f * ppm))
        drawCircle(sh(col), 1.5f * ppm * wide, Offset(x - 0.7f * ppm, y - 4.1f * ppm))
        drawCircle(sh(lerp(col, Color.White, 0.12f)), 1.1f * ppm * wide, Offset(x + 0.6f * ppm, y - 4.4f * ppm))
    }

    /** Algerian urban facade: white/cream walls, blue shutters, balconies (Algiers style). */
    private fun DrawScope.building(x: Float, y: Float, ppm: Float, variant: Int, leftSide: Boolean) {
        val sh = shade
        val walls = listOf(Color(0xFFF7F5EF), Color(0xFFEDE3CF), Color(0xFFF4F1EA), Color(0xFFE6D3B3), Color(0xFFF0EDE6), Color(0xFFDCC8A8), Color(0xFFE8DCC5))
        val floors = 3 + variant % 4
        val bw = (9f + (variant % 3) * 1.5f) * ppm
        val bh = floors * 3.1f * ppm + 1f * ppm
        val l = x - bw / 2
        drawRect(sh(walls[variant % walls.size]), Offset(l, y - bh), Size(bw, bh))
        // side wall in shade to suggest depth
        val sideW = bw * 0.12f
        drawRect(sh(lerp(walls[variant % walls.size], Color.Black, 0.18f)), Offset(if (leftSide) l + bw else l - sideW, y - bh), Size(sideW, bh))
        drawRect(sh(Color(0xFFB0A99A)), Offset(l - bw * 0.02f, y - bh), Size(bw * 1.04f, 0.4f * ppm))
        if (ppm < 1.2f) return
        val shutter = sh(if (variant % 2 == 0) Color(0xFF1E5AA8) else Color(0xFF2E7D9A))
        val cols = 4
        for (f in 0 until floors) {
            val fy = y - bh + 1.2f * ppm + f * 3.1f * ppm
            for (c in 0 until cols) {
                val wx = l + bw * (0.1f + c * 0.22f)
                val winW = bw * 0.13f
                val lit = night && ((variant + f * 3 + c) % 3 == 0)
                drawRect(if (lit) Color(0xFFFFD27A) else sh(Color(0xFF37474F)), Offset(wx, fy), Size(winW, 1.6f * ppm))
                drawRect(shutter, Offset(wx - winW * 0.32f, fy), Size(winW * 0.3f, 1.6f * ppm))
                drawRect(shutter, Offset(wx + winW, fy), Size(winW * 0.3f, 1.6f * ppm))
                if (f > 0 && c % 2 == 1) drawRect(sh(Color(0xFF616161)), Offset(wx - winW * 0.4f, fy + 1.6f * ppm), Size(winW * 1.8f, 0.18f * ppm))
            }
        }
        // ground-floor shop fronts with arches
        drawRect(sh(Color(0xFF8D6E63)), Offset(l, y - 1.2f * ppm), Size(bw, 1.2f * ppm))
        if (variant % 3 == 0 && ppm > 3f) drawCircle(sh(Color(0xFFB0BEC5)), 0.4f * ppm, Offset(l + bw * 0.85f, y - bh + 0.9f * ppm)) // satellite dish
    }

    // ----------------------------------------------------------------------------- effects
    private fun DrawScope.drawHeadlightBeam(h: Float) {
        val cx = w / 2f + yawShift * 0.3f
        path.reset()
        path.moveTo(cx - w * 0.42f, h)
        val far = if (headlights == 2) horizon + 4f else horizon + (h - horizon) * 0.32f
        path.lineTo(cx - w * 0.07f, far)
        path.lineTo(cx + w * 0.09f, far)
        path.lineTo(cx + w * 0.5f, h)
        path.close()
        drawPath(path, Brush.verticalGradient(listOf(Color(0x00FFF3C4), Color(0x40FFF3C4)), far, h))
    }

    private fun DrawScope.drawRain(e: SimEngine, h: Float) {
        val t = e.time
        val speedFactor = 1f + abs(e.speed) * 0.04f
        for (k in 0 until 90) {
            val x0 = ((k * 97.3f + t * 40f * (k % 3 + 1)) % w)
            val y0 = ((k * 53.7f + t * 900f * speedFactor) % h)
            drawLine(Color(0xAAD6E4F0), Offset(x0, y0), Offset(x0 - 4f - e.lateralVel * 3f, y0 + 14f + abs(e.speed) * 0.4f), strokeWidth = 1.2f)
        }
    }
}

