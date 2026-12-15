package com.autoquizdz.app.ui.situations

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.autoquizdz.app.ui.graphics.drawCarTop
import com.autoquizdz.app.ui.graphics.drawPedestrianTop
import com.autoquizdz.app.ui.graphics.drawPoliceOfficer
import com.autoquizdz.app.ui.graphics.drawRoadSign
import com.autoquizdz.app.ui.graphics.signText
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Animation / interaction state passed to the renderer. */
data class SceneFrame(
    /** 0..stepCount: integer part = completed steps, fraction = progress of the running step. */
    val progress: Float = 0f,
    val timeS: Float = 0f,
    val selectedId: String? = null,
    val showPaths: Boolean = true,
    /** Vehicle id -> number chosen by the learner in the priority exercise. */
    val chosen: Map<String, Int> = emptyMap(),
    /** Vehicle id -> verdict colour after checking the exercise. */
    val verdict: Map<String, Color> = emptyMap(),
)

private object Pal {
    val Asphalt = Color(0xFF4A5059)
    val AsphaltDark = Color(0xFF3E444C)
    val Mark = Color(0xFFF4F4F2)
    val Sidewalk = Color(0xFFC9C3B6)
    val Kerb = Color(0xFF9A9284)
    val Paving = Color(0xFFD9D3C4)
    val Grass = Color(0xFF9CC27F)
    val GrassDark = Color(0xFF86AE6B)
    val Field = Color(0xFFC9C27F)
    val Water = Color(0xFF4F9CCB)
    val Rock = Color(0xFF8E8478)
    val Roofs = listOf(Color(0xFFF1EEE6), Color(0xFFE4D8C3), Color(0xFFB8664B), Color(0xFFD7CDBE), Color(0xFFEDE7DA), Color(0xFFC07A55))
    val Tree = Color(0xFF3F8F47)
    val TreeDark = Color(0xFF2E6B35)
}

/** Board-to-pixel mapping helper. */
class BoardMap(val s: Float, val ox: Float, val oy: Float) {
    fun p(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)
    fun p(o: Offset) = Offset(ox + o.x * s, oy + o.y * s)
    fun toBoard(px: Offset) = Offset((px.x - ox) / s, (px.y - oy) / s)
    fun r(l: Float, t: Float, rgt: Float, b: Float) = Rect(ox + l * s, oy + t * s, ox + rgt * s, oy + b * s)
}

fun DrawScope.boardMap(): BoardMap {
    val s = min(size.width / BOARD_W, size.height / BOARD_H)
    return BoardMap(s, (size.width - BOARD_W * s) / 2f, (size.height - BOARD_H * s) / 2f)
}

/** Position and heading of every vehicle for the given progress. */
fun SituationScene.vehiclePose(v: SceneVehicle, progress: Float): Pair<Offset, Float> {
    val f = if (v.order < 0) v.wait else {
        val local = (progress - v.order).coerceIn(0f, 1f)
        val e = local * local * (3 - 2 * local) // smoothstep
        v.wait + (v.end - v.wait) * e
    }
    return v.path.at(f)
}

fun DrawScope.drawSituation(scene: SituationScene, frame: SceneFrame) {
    val m = boardMap()
    clipRect(m.ox, m.oy, m.ox + BOARD_W * m.s, m.oy + BOARD_H * m.s) {
        when (scene.layout) {
            SceneLayout.CROSS -> drawCross(m, scene)
            SceneLayout.TEE -> drawTee(m, scene)
            SceneLayout.TEE_SIDE -> drawTeeSide(m)
            SceneLayout.ROUNDABOUT -> drawRoundabout(m, scene)
            SceneLayout.STRAIGHT -> drawStraightUrban(m, scene)
            SceneLayout.STRAIGHT_RURAL -> drawStraightRural(m, scene)
            SceneLayout.ONE_WAY -> drawOneWay(m)
            SceneLayout.BRIDGE -> drawBridge(m)
            SceneLayout.MOUNTAIN -> drawMountain(m)
            SceneLayout.HIGHWAY_MERGE -> drawHighway(m, merge = true)
            SceneLayout.HIGHWAY_EXIT -> drawHighway(m, merge = false)
            SceneLayout.PRIVATE_EXIT -> drawPrivateExit(m)
        }
        if (scene.roadworks) drawWorks(m)
        if (scene.slopeDown) slopeBadge(m, Offset(30f, 60f), "اتجاه النزول", down = false)

        // signs and lights
        scene.signs.forEach { drawSign(m, it) }
        val blink = (frame.timeS % 1f) < 0.55f
        scene.lights.forEach { drawLight(m, it, blink) }

        // intended paths
        for (v in scene.vehicles) {
            if (v.order < 0) continue
            val sel = frame.selectedId == v.id
            if (frame.showPaths || sel) drawIntentPath(m, scene, v, frame.progress, sel)
        }

        // pedestrians
        for (pd in scene.pedestrians) {
            val local = (frame.progress - pd.order).coerceIn(0f, 1f)
            val (pos, hd) = pd.path.at(pd.wait + (1f - pd.wait) * local)
            drawPedestrianTop(m.p(pos).x, m.p(pos).y, 2.3f * m.s, hd, Color(0xFFE53935))
        }

        // vehicles
        for (v in scene.vehicles) {
            val (pos, hd) = scene.vehiclePose(v, frame.progress)
            val c = m.p(pos)
            val waiting = v.order > frame.progress.toInt() || (v.order < 0)
            val highlight = frame.verdict[v.id] ?: if (frame.selectedId == v.id) Color(0xFF60A5FA) else if (v.isPlayer) Color(0xFF3B82F6) else null
            if (v.wheelsToKerb) drawKerbWheels(c, hd, m.s)
            drawCarTop(
                c.x, c.y, 9f * m.s, v.color, hd,
                indicator = v.indicator, blinkOn = blink, braking = waiting && v.order != -1,
                kind = v.kind, highlight = highlight,
            )
            if (v.siren) {
                val col = if (blink) Color(0xFF2979FF) else Color(0xFFFF1744)
                drawCircle(col.copy(alpha = 0.28f), 6f * m.s, c)
            }
            if (v.label.isNotEmpty()) vehicleTag(c, v, m.s, frame.chosen[v.id])
        }

        scene.officer?.let { o ->
            val c = m.p(o.pos)
            drawCircle(Color.White, 4.2f * m.s, c)
            drawCircle(Color(0xFFD32F2F), 4.2f * m.s, c, style = Stroke(0.7f * m.s))
            drawPoliceOfficer(c.x, c.y + 6.5f * m.s, 13f * m.s, armsOut = !o.armUp)
        }

        if (scene.fog) {
            val (pos, _) = scene.vehicles.first { it.isPlayer }.let { scene.vehiclePose(it, frame.progress) }
            val c = m.p(pos)
            // dipped beams, then the fog veil thinning around the car
            val beam = Path().apply {
                moveTo(c.x - 2f * m.s, c.y - 4.5f * m.s); lineTo(c.x - 7f * m.s, c.y - 24f * m.s)
                lineTo(c.x + 7f * m.s, c.y - 24f * m.s); lineTo(c.x + 2f * m.s, c.y - 4.5f * m.s); close()
            }
            drawPath(beam, Brush.verticalGradient(listOf(Color(0x00FFF8E1), Color(0x88FFF8E1)), c.y - 24f * m.s, c.y - 4f * m.s))
            drawRect(Brush.radialGradient(listOf(Color(0x33E8ECEF), Color(0xD9E8ECEF)), c, 26f * m.s), m.r(0f, 0f, BOARD_W, BOARD_H).topLeft, m.r(0f, 0f, BOARD_W, BOARD_H).size)
        }
    }
}

// ============================================================================================ layouts
private fun DrawScope.fill(m: BoardMap, c: Color) = drawRect(c, Offset(m.ox, m.oy), Size(BOARD_W * m.s, BOARD_H * m.s))
private fun DrawScope.rect(m: BoardMap, l: Float, t: Float, r: Float, b: Float, c: Color, corner: Float = 0f) =
    drawRoundRect(c, m.p(l, t), Size((r - l) * m.s, (b - t) * m.s), CornerRadius(corner * m.s))

private fun DrawScope.dashed(m: BoardMap, a: Offset, b: Offset, w: Float = 0.55f, dash: Float = 3.2f, gap: Float = 2.6f, c: Color = Pal.Mark) =
    drawLine(c, m.p(a), m.p(b), strokeWidth = w * m.s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash * m.s, gap * m.s)))

private fun DrawScope.solid(m: BoardMap, a: Offset, b: Offset, w: Float = 0.55f, c: Color = Pal.Mark) =
    drawLine(c, m.p(a), m.p(b), strokeWidth = w * m.s)

/** Urban block: paving with kerb, a building and a tree. */
private fun DrawScope.block(m: BoardMap, l: Float, t: Float, r: Float, b: Float, seed: Int) {
    rect(m, l, t, r, b, Pal.Kerb, 3.2f)
    rect(m, l + 0.5f, t + 0.5f, r - 0.5f, b - 0.5f, Pal.Sidewalk, 3f)
    val bl = l + 3f; val bt = t + 3f; val br = r - 3f; val bb = b - 3f
    if (br - bl < 4f || bb - bt < 4f) return
    // garden strip
    rect(m, bl, bt, br, bb, Pal.GrassDark, 1.5f)
    // building footprint(s)
    val w = br - bl; val h = bb - bt
    if (w > 18f) {
        building(m, bl + 1f, bt + 1f, bl + w * 0.55f, bb - 1f, seed)
        building(m, bl + w * 0.6f, bt + 1f, br - 1f, bt + h * 0.55f, seed + 1)
        tree(m, Offset(bl + w * 0.78f, bt + h * 0.78f), 2.6f)
    } else {
        building(m, bl + 1f, bt + 1f, br - 1f, bb - 1f, seed)
    }
}

private fun DrawScope.building(m: BoardMap, l: Float, t: Float, r: Float, b: Float, seed: Int) {
    val roof = Pal.Roofs[(seed % Pal.Roofs.size + Pal.Roofs.size) % Pal.Roofs.size]
    rect(m, l + 0.9f, t + 0.9f, r + 0.9f, b + 0.9f, Color.Black.copy(alpha = 0.22f), 0.6f)
    rect(m, l, t, r, b, lerp(roof, Color.Black, 0.12f), 0.6f)
    rect(m, l + 0.6f, t + 0.6f, r - 0.6f, b - 0.6f, roof, 0.4f)
    // rooftop details typical of Algerian flat roofs: water tanks, stair cage, dish
    val w = r - l; val h = b - t
    if (w > 6f && h > 6f) {
        rect(m, l + w * 0.12f, t + h * 0.14f, l + w * 0.32f, t + h * 0.34f, lerp(roof, Color.Black, 0.25f), 0.3f)
        drawCircle(Color(0xFF90A4AE), 1.0f * m.s, m.p(r - w * 0.22f, b - h * 0.24f))
        drawCircle(Color(0xFFB0BEC5), 0.7f * m.s, m.p(r - w * 0.22f, b - h * 0.24f))
        if (seed % 2 == 0) drawCircle(Color.White, 0.6f * m.s, m.p(l + w * 0.7f, t + h * 0.25f))
    }
}

private fun DrawScope.tree(m: BoardMap, c: Offset, r: Float) {
    drawCircle(Color.Black.copy(alpha = 0.22f), r * m.s, m.p(c.x + 0.7f, c.y + 0.8f))
    drawCircle(Pal.TreeDark, r * m.s, m.p(c))
    drawCircle(Pal.Tree, r * 0.78f * m.s, m.p(c.x - r * 0.12f, c.y - r * 0.12f))
    drawCircle(Color.White.copy(alpha = 0.12f), r * 0.35f * m.s, m.p(c.x - r * 0.3f, c.y - r * 0.3f))
}

private fun DrawScope.zebraAcrossVertical(m: BoardMap, x0: Float, x1: Float, y0: Float, y1: Float) {
    var x = x0 + 0.6f
    while (x < x1 - 0.8f) { rect(m, x, y0, x + 1.1f, y1, Pal.Mark); x += 2.1f }
}

private fun DrawScope.zebraAcrossHorizontal(m: BoardMap, y0: Float, y1: Float, x0: Float, x1: Float) {
    var y = y0 + 0.6f
    while (y < y1 - 0.8f) { rect(m, x0, y, x1, y + 1.1f, Pal.Mark); y += 2.1f }
}

/** Yield line: a row of white triangles ("dents de requin") across the given segment. */
private fun DrawScope.yieldLine(m: BoardMap, a: Offset, b: Offset) = dashed(m, a, b, w = 0.9f, dash = 1.4f, gap = 1.0f)

private fun DrawScope.drawCross(m: BoardMap, scene: SituationScene) {
    fill(m, Pal.Sidewalk)
    block(m, -4f, -4f, 38f, 24f, 0); block(m, 62f, -4f, 104f, 24f, 1)
    block(m, -4f, 48f, 38f, 76f, 2); block(m, 62f, 48f, 104f, 76f, 3)
    rect(m, 43f, -2f, 57f, 74f, Pal.Asphalt)
    rect(m, -2f, 29f, 102f, 43f, Pal.Asphalt)
    // centre lines outside the junction box
    dashed(m, Offset(50f, -2f), Offset(50f, 27f)); dashed(m, Offset(50f, 45f), Offset(50f, 74f))
    dashed(m, Offset(-2f, 36f), Offset(41f, 36f)); dashed(m, Offset(59f, 36f), Offset(102f, 36f))
    approachMarks(m, scene)
}

private fun DrawScope.approachMarks(m: BoardMap, scene: SituationScene) {
    for ((dir, mark) in scene.marks) {
        when (dir) {
            'S' -> when (mark) {
                ApproachMark.STOP_LINE -> solid(m, Offset(50f, 45.5f), Offset(57f, 45.5f), 1.0f)
                ApproachMark.YIELD_LINE -> yieldLine(m, Offset(50f, 45.5f), Offset(57f, 45.5f))
                ApproachMark.CROSSWALK, ApproachMark.STOP_AND_CROSSWALK -> zebraAcrossVertical(m, 43f, 57f, 44.5f, 49.5f)
                ApproachMark.LIGHT_LINE -> { zebraAcrossVertical(m, 43f, 57f, 44f, 48.5f); solid(m, Offset(50f, 50f), Offset(57f, 50f), 0.9f) }
                ApproachMark.NONE -> Unit
            }
            'N' -> when (mark) {
                ApproachMark.STOP_LINE -> solid(m, Offset(43f, 26.5f), Offset(50f, 26.5f), 1.0f)
                ApproachMark.YIELD_LINE -> yieldLine(m, Offset(43f, 26.5f), Offset(50f, 26.5f))
                ApproachMark.LIGHT_LINE -> { zebraAcrossVertical(m, 43f, 57f, 23.5f, 28f); solid(m, Offset(43f, 22f), Offset(50f, 22f), 0.9f) }
                else -> zebraAcrossVertical(m, 43f, 57f, 22.5f, 27.5f)
            }
            'E' -> when (mark) {
                ApproachMark.YIELD_LINE -> yieldLine(m, Offset(58.5f, 29f), Offset(58.5f, 36f))
                ApproachMark.STOP_LINE -> solid(m, Offset(58.5f, 29f), Offset(58.5f, 36f), 1.0f)
                else -> zebraAcrossHorizontal(m, 29f, 43f, 58f, 62.5f)
            }
            'W' -> when (mark) {
                ApproachMark.YIELD_LINE -> yieldLine(m, Offset(41.5f, 36f), Offset(41.5f, 43f))
                ApproachMark.STOP_LINE -> solid(m, Offset(41.5f, 36f), Offset(41.5f, 43f), 1.0f)
                else -> zebraAcrossHorizontal(m, 29f, 43f, 37.5f, 42f)
            }
        }
    }
}

private fun DrawScope.drawTee(m: BoardMap, scene: SituationScene) {
    fill(m, Pal.Sidewalk)
    block(m, -4f, -4f, 104f, 18f, 4)
    block(m, -4f, 42f, 38f, 76f, 5); block(m, 62f, 42f, 104f, 76f, 0)
    rect(m, -2f, 23f, 102f, 37f, Pal.Asphalt)
    rect(m, 43f, 36f, 57f, 74f, Pal.Asphalt)
    dashed(m, Offset(-2f, 30f), Offset(102f, 30f))
    dashed(m, Offset(50f, 43f), Offset(50f, 74f))
    when (scene.marks['S']) {
        ApproachMark.STOP_LINE -> solid(m, Offset(50f, 39.5f), Offset(57f, 39.5f), 1.0f)
        ApproachMark.YIELD_LINE -> yieldLine(m, Offset(50f, 39.5f), Offset(57f, 39.5f))
        else -> Unit
    }
}

private fun DrawScope.drawTeeSide(m: BoardMap) {
    fill(m, Pal.Sidewalk)
    block(m, -4f, -4f, 38f, 76f, 1)
    block(m, 62f, -4f, 104f, 24f, 2); block(m, 62f, 48f, 104f, 76f, 3)
    rect(m, 43f, -2f, 57f, 74f, Pal.Asphalt)
    rect(m, 56f, 29f, 102f, 43f, Pal.Asphalt)
    dashed(m, Offset(50f, -2f), Offset(50f, 74f))
    dashed(m, Offset(59f, 36f), Offset(102f, 36f))
}

private fun DrawScope.drawRoundabout(m: BoardMap, scene: SituationScene) {
    fill(m, Pal.Sidewalk)
    block(m, -4f, -4f, 30f, 18f, 0); block(m, 70f, -4f, 104f, 18f, 1)
    block(m, -4f, 54f, 30f, 76f, 2); block(m, 70f, 54f, 104f, 76f, 3)
    // park-like corners around the ring
    for ((x, y) in listOf(26f to 14f, 74f to 14f, 26f to 58f, 74f to 58f)) tree(m, Offset(x, y), 2.4f)
    rect(m, 43f, -2f, 57f, 74f, Pal.Asphalt)
    rect(m, -2f, 29f, 102f, 43f, Pal.Asphalt)
    val c = m.p(Lanes.RB_C)
    drawCircle(Pal.Kerb, 22.3f * m.s, c)
    drawCircle(Pal.Asphalt, 21.5f * m.s, c)
    rect(m, 43f, 55f, 57f, 74f, Pal.Asphalt); rect(m, 43f, -2f, 57f, 17f, Pal.Asphalt)
    rect(m, -2f, 29f, 30f, 43f, Pal.Asphalt); rect(m, 70f, 29f, 102f, 43f, Pal.Asphalt)
    // splitter islands
    rect(m, 48.9f, 58f, 51.1f, 74f, Pal.Sidewalk, 1f); rect(m, 48.9f, -2f, 51.1f, 14f, Pal.Sidewalk, 1f)
    rect(m, -2f, 34.9f, 14f, 37.1f, Pal.Sidewalk, 1f); rect(m, 86f, 34.9f, 102f, 37.1f, Pal.Sidewalk, 1f)
    // central island: cobbled apron, lawn, palms and the national flag
    drawCircle(Color(0xFFBDB5A6), 10.2f * m.s, c)
    drawCircle(Color(0xFFA79E8E), 10.2f * m.s, c, style = Stroke(0.4f * m.s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.8f * m.s, 0.6f * m.s))))
    drawCircle(Pal.Grass, 8f * m.s, c)
    for (a in 0 until 4) {
        val ang = Math.toRadians(45.0 + a * 90)
        tree(m, Offset(50f + 4.8f * cos(ang).toFloat(), 36f + 4.8f * sin(ang).toFloat()), 1.7f)
    }
    drawCircle(Color(0xFF6B6B6B), 0.6f * m.s, c)
    rect(m, 50f, 33.6f, 53.6f, 36.1f, Color.White); rect(m, 50f, 33.6f, 51.8f, 36.1f, Color(0xFF006233))
    drawCircle(Color(0xFFD21034), 0.55f * m.s, m.p(51.8f, 34.85f))
    // ring lane separator
    drawCircle(Pal.Mark.copy(alpha = 0.8f), 16f * m.s, c, style = Stroke(0.4f * m.s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.4f * m.s, 2.2f * m.s))))
    // yield lines on all four entries, centre lines on the arms
    yieldLine(m, Offset(51.2f, 58.2f), Offset(57f, 58.2f)); yieldLine(m, Offset(43f, 13.8f), Offset(48.8f, 13.8f))
    yieldLine(m, Offset(13.8f, 37.2f), Offset(13.8f, 43f)); yieldLine(m, Offset(86.2f, 29f), Offset(86.2f, 34.8f))
}

private fun DrawScope.drawStraightUrban(m: BoardMap, scene: SituationScene) {
    fill(m, Pal.Sidewalk)
    block(m, -4f, -4f, 36f, 30f, 2); block(m, -4f, 34f, 36f, 76f, 4)
    block(m, 68f, -4f, 104f, 26f, 1); block(m, 68f, 30f, 104f, 76f, 3)
    for (y in listOf(10f, 32f, 54f)) { tree(m, Offset(39.5f, y), 2.2f); tree(m, Offset(60.5f, y + 8f), 2.2f) }
    rect(m, 43f, -2f, 57f, 74f, Pal.Asphalt)
    rect(m, 42.4f, -2f, 43f, 74f, Pal.Kerb); rect(m, 57f, -2f, 57.6f, 74f, Pal.Kerb)
    if (scene.marks['S'] == ApproachMark.CROSSWALK) {
        zebraAcrossVertical(m, 43f, 57f, 29.5f, 36.5f)
        dashed(m, Offset(50f, -2f), Offset(50f, 27f)); dashed(m, Offset(50f, 39f), Offset(50f, 74f))
        solid(m, Offset(50f, 39f), Offset(57f, 39f), 0.5f)
    } else when (scene.centreLine) {
        CentreLine.NONE -> Unit
        CentreLine.SOLID -> solid(m, Offset(50f, -2f), Offset(50f, 74f))
        else -> dashed(m, Offset(50f, -2f), Offset(50f, 74f))
    }
    if (scene.slopeDown) {
        // hatching on the pavement showing the street falls away towards the top
        for (k in 0 until 6) {
            val y = 8f + k * 11f
            chevron(m, Offset(65f, y), down = false, c = Color(0x66000000))
        }
    }
}

private fun DrawScope.chevron(m: BoardMap, at: Offset, down: Boolean, c: Color) {
    val d = if (down) 1f else -1f
    val p = Path().apply {
        moveTo(m.p(at.x - 1.6f, at.y - d * 1f).x, m.p(at.x - 1.6f, at.y - d * 1f).y)
        lineTo(m.p(at.x, at.y + d * 0.8f).x, m.p(at.x, at.y + d * 0.8f).y)
        lineTo(m.p(at.x + 1.6f, at.y - d * 1f).x, m.p(at.x + 1.6f, at.y - d * 1f).y)
    }
    drawPath(p, c, style = Stroke(0.55f * m.s, cap = StrokeCap.Round))
}

private fun DrawScope.ruralBackground(m: BoardMap) {
    fill(m, Pal.Grass)
    // fields with crop rows
    rect(m, -2f, -2f, 34f, 30f, Pal.Field, 2f)
    for (k in 0 until 9) solid(m, Offset(0f, 2f + k * 3.2f), Offset(32f, 2f + k * 3.2f), 0.35f, Color(0x33000000))
    rect(m, 68f, 38f, 102f, 74f, Color(0xFFB9C98A), 2f)
    for (k in 0 until 10) solid(m, Offset(70f + k * 3.2f, 40f), Offset(70f + k * 3.2f, 72f), 0.35f, Color(0x33000000))
    for ((x, y) in listOf(36f to 40f, 38f to 54f, 36.5f to 66f, 64f to 8f, 62.5f to 22f, 64f to 32f, 20f to 46f, 12f to 60f, 86f to 14f, 80f to 24f)) tree(m, Offset(x, y), 2.1f)
}

private fun DrawScope.drawStraightRural(m: BoardMap, scene: SituationScene) {
    ruralBackground(m)
    rect(m, 41f, -2f, 59f, 74f, Color(0xFFBFB39A))
    rect(m, 43f, -2f, 57f, 74f, Pal.Asphalt)
    solid(m, Offset(43.6f, -2f), Offset(43.6f, 74f), 0.4f); solid(m, Offset(56.4f, -2f), Offset(56.4f, 74f), 0.4f)
    when (scene.centreLine) {
        CentreLine.NONE -> Unit
        CentreLine.SOLID -> solid(m, Offset(50f, -2f), Offset(50f, 74f))
        CentreLine.MIXED_DASHED_RIGHT -> {
            // the line on the learner's side (right, x > 50) is dashed; the other side is solid
            solid(m, Offset(49.4f, -2f), Offset(49.4f, 74f), 0.45f)
            dashed(m, Offset(50.6f, -2f), Offset(50.6f, 74f), w = 0.45f)
        }
        CentreLine.DASHED -> dashed(m, Offset(50f, -2f), Offset(50f, 74f))
    }
}

private fun DrawScope.drawOneWay(m: BoardMap) {
    fill(m, Pal.Sidewalk)
    block(m, -4f, 27f, 38f, 76f, 0); block(m, 62f, 27f, 104f, 76f, 5)
    block(m, -4f, -10f, 104f, 3f, 2)
    rect(m, 43f, 6f, 57f, 74f, Pal.Asphalt)
    rect(m, -2f, 8f, 102f, 22f, Pal.Asphalt)
    dashed(m, Offset(-2f, 15f), Offset(41f, 15f)); dashed(m, Offset(59f, 15f), Offset(102f, 15f))
    dashed(m, Offset(50f, 26f), Offset(50f, 74f))
    // painted arrows (both lanes northbound)
    for (x in listOf(46.5f, 53.5f)) roadArrow(m, Offset(x, 62f))
    solid(m, Offset(43f, 24.5f), Offset(57f, 24.5f), 0.8f)
}

private fun DrawScope.roadArrow(m: BoardMap, at: Offset) {
    rect(m, at.x - 0.45f, at.y - 2f, at.x + 0.45f, at.y + 3.5f, Pal.Mark)
    val p = Path().apply {
        moveTo(m.p(at.x - 1.6f, at.y - 1.8f).x, m.p(at.x - 1.6f, at.y - 1.8f).y)
        lineTo(m.p(at.x, at.y - 4.4f).x, m.p(at.x, at.y - 4.4f).y)
        lineTo(m.p(at.x + 1.6f, at.y - 1.8f).x, m.p(at.x + 1.6f, at.y - 1.8f).y); close()
    }
    drawPath(p, Pal.Mark)
}

private fun DrawScope.drawBridge(m: BoardMap) {
    ruralBackground(m)
    // river with banks
    rect(m, -2f, 25f, 102f, 47f, Color(0xFFB8A986))
    rect(m, -2f, 27.5f, 102f, 44.5f, Pal.Water)
    for (k in 0 until 6) {
        val y = 30f + k * 2.6f
        dashed(m, Offset(-2f + (k % 2) * 3f, y), Offset(102f, y), w = 0.3f, dash = 2.5f, gap = 6f, c = Color.White.copy(alpha = 0.35f))
    }
    // approaches narrowing to the bridge
    val road = Path().apply {
        fun mv(x: Float, y: Float) = m.p(x, y)
        moveTo(mv(43f, 74f).x, mv(43f, 74f).y); lineTo(mv(43f, 52f).x, mv(43f, 52f).y); lineTo(mv(45f, 47f).x, mv(45f, 47f).y)
        lineTo(mv(45f, 25f).x, mv(45f, 25f).y); lineTo(mv(43f, 20f).x, mv(43f, 20f).y); lineTo(mv(43f, -2f).x, mv(43f, -2f).y)
        lineTo(mv(57f, -2f).x, mv(57f, -2f).y); lineTo(mv(57f, 20f).x, mv(57f, 20f).y); lineTo(mv(55f, 25f).x, mv(55f, 25f).y)
        lineTo(mv(55f, 47f).x, mv(55f, 47f).y); lineTo(mv(57f, 52f).x, mv(57f, 52f).y); lineTo(mv(57f, 74f).x, mv(57f, 74f).y); close()
    }
    drawPath(road, Pal.Asphalt)
    // parapets
    rect(m, 43.9f, 25f, 45f, 47f, Color(0xFFD7D2C8)); rect(m, 55f, 25f, 56.1f, 47f, Color(0xFFD7D2C8))
    rect(m, 43.9f, 25f, 45f, 47f, Color(0x33000000))
    dashed(m, Offset(50f, -2f), Offset(50f, 19f)); dashed(m, Offset(50f, 53f), Offset(50f, 74f))
}

private fun DrawScope.drawMountain(m: BoardMap) {
    // rock face (west) and valley (east)
    fill(m, Pal.Rock)
    for (k in 0 until 14) {
        val y = k * 5.5f
        drawLine(Color(0x33000000), m.p(2f + (k % 3) * 9f, y), m.p(14f + (k % 4) * 7f, y + 3f), strokeWidth = 0.5f * m.s)
        drawLine(Color(0x22FFFFFF), m.p(20f + (k % 2) * 6f, y + 1f), m.p(34f, y + 4f), strokeWidth = 0.4f * m.s)
    }
    drawRect(Brush.horizontalGradient(listOf(Color(0xFF6F8F5A), Color(0xFF3E5A35)), m.p(56f, 0f).x, m.p(102f, 0f).x), m.p(57f, -2f), Size(46f * m.s, 76f * m.s))
    for ((x, y) in listOf(66f to 10f, 74f to 26f, 68f to 44f, 82f to 58f, 90f to 18f, 86f to 40f, 64f to 64f)) tree(m, Offset(x, y), 2.3f)
    // lay-by notch cut into the rock
    rect(m, 35.5f, 20f, 45f, 36f, Pal.AsphaltDark, 2f)
    rect(m, 43f, -2f, 57f, 74f, Pal.Asphalt)
    solid(m, Offset(56.3f, -2f), Offset(56.3f, 74f), 0.35f)
    // guard-rail with posts
    solid(m, Offset(57.4f, -2f), Offset(57.4f, 74f), 0.6f, Color(0xFFCFD8DC))
    for (k in 0 until 16) rect(m, 57f, k * 5f, 57.8f, k * 5f + 0.8f, Color(0xFF78909C))
    slopeBadge(m, Offset(25f, 62f), "صعود", down = false)
}

private fun DrawScope.slopeBadge(m: BoardMap, at: Offset, text: String, down: Boolean) {
    val half = 4.5f + text.length * 0.9f
    rect(m, at.x - half, at.y - 3.6f, at.x + half, at.y + 3.6f, Color(0xCC0B1526), 2.5f)
    signText(text, m.p(at.x + 2f, at.y).x, m.p(at.x + 2f, at.y).y, 3.2f * m.s, Color.White, condensed = false)
    chevron(m, Offset(at.x - half + 2.6f, at.y), down = down, c = Color(0xFFFFC107))
}

private fun DrawScope.drawHighway(m: BoardMap, merge: Boolean) {
    fill(m, Pal.Grass)
    for ((x, y) in listOf(6f to 8f, 8f to 30f, 5f to 56f, 80f to 20f, 88f to 50f, 76f to 62f)) tree(m, Offset(x, y), 2.4f)
    // southbound carriageway (faded) and the median barrier
    rect(m, 13f, -2f, 30f, 74f, Pal.Asphalt.copy(alpha = 0.85f))
    dashed(m, Offset(21.5f, -2f), Offset(21.5f, 74f), w = 0.45f, dash = 4f, gap = 4f)
    rect(m, 30f, -2f, 36f, 74f, Pal.GrassDark)
    solid(m, Offset(33f, -2f), Offset(33f, 74f), 0.7f, Color(0xFFCFD8DC))
    // northbound carriageway: two lanes 36..50
    rect(m, 36f, -2f, 50f, 74f, Pal.Asphalt)
    solid(m, Offset(36.6f, -2f), Offset(36.6f, 74f), 0.45f)
    dashed(m, Offset(43f, -2f), Offset(43f, 74f), w = 0.45f, dash = 4f, gap = 4f)
    if (merge) {
        // acceleration lane 50..57.5 tapering away at the top, ramp from bottom-right
        val lane = Path().apply {
            moveTo(m.p(50f, 74f).x, m.p(50f, 74f).y); lineTo(m.p(57.5f, 74f).x, m.p(57.5f, 74f).y)
            lineTo(m.p(57.5f, 28f).x, m.p(57.5f, 28f).y); lineTo(m.p(50f, 14f).x, m.p(50f, 14f).y); close()
        }
        drawPath(lane, Pal.Asphalt)
        solid(m, Offset(57f, 74f), Offset(57f, 28f), 0.45f); solid(m, Offset(57f, 28f), Offset(50.3f, 14.5f), 0.45f)
        dashed(m, Offset(50f, 74f), Offset(50f, 16f), w = 0.8f, dash = 1.6f, gap = 1.6f)
        solid(m, Offset(50f, 14f), Offset(50f, -2f), 0.45f)
    } else {
        val lane = Path().apply {
            moveTo(m.p(50f, 52f).x, m.p(50f, 52f).y); lineTo(m.p(57.5f, 38f).x, m.p(57.5f, 38f).y)
            lineTo(m.p(57.5f, 18f).x, m.p(57.5f, 18f).y); quadraticBezierTo(m.p(58f, 6f).x, m.p(58f, 6f).y, m.p(72f, -6f).x, m.p(72f, -6f).y)
            lineTo(m.p(62f, -6f).x, m.p(62f, -6f).y); quadraticBezierTo(m.p(50f, 4f).x, m.p(50f, 4f).y, m.p(50f, 18f).x, m.p(50f, 18f).y); close()
        }
        drawPath(lane, Pal.Asphalt)
        solid(m, Offset(50f, 74f), Offset(50f, 52f), 0.45f)
        dashed(m, Offset(50f, 52f), Offset(50f, 18f), w = 0.8f, dash = 1.6f, gap = 1.6f)
        solid(m, Offset(50f, 18f), Offset(50f, -2f), 0.45f)
        solid(m, Offset(50.3f, 51.5f), Offset(57f, 38.5f), 0.45f); solid(m, Offset(57f, 38f), Offset(57f, 18f), 0.45f)
    }
}

private fun DrawScope.drawPrivateExit(m: BoardMap) {
    fill(m, Pal.Sidewalk)
    block(m, -4f, -4f, 104f, 18f, 3)
    rect(m, -2f, 23f, 102f, 37f, Pal.Asphalt)
    dashed(m, Offset(-2f, 30f), Offset(102f, 30f))
    // private property behind a wall with a gate
    rect(m, -2f, 42f, 102f, 74f, Pal.Paving)
    rect(m, 4f, 48f, 38f, 70f, Pal.GrassDark, 2f); building(m, 8f, 52f, 34f, 68f, 4)
    rect(m, 62f, 48f, 96f, 70f, Pal.GrassDark, 2f); tree(m, Offset(70f, 58f), 3f); tree(m, Offset(84f, 62f), 2.6f)
    rect(m, -2f, 42f, 44f, 43.4f, Color(0xFFE0D7C6)); rect(m, 56f, 42f, 102f, 43.4f, Color(0xFFE0D7C6))
    rect(m, 43f, 41.2f, 44.6f, 44.2f, Color(0xFF8D6E63)); rect(m, 55.4f, 41.2f, 57f, 44.2f, Color(0xFF8D6E63))
    rect(m, 44.6f, 43.4f, 55.4f, 74f, Color(0xFF9E9E9E))
    signText("ملكية خاصة", m.p(80f, 46f).x, m.p(80f, 46f).y, 2.6f * m.s, Color(0xFF5D4037), condensed = false)
}

private fun DrawScope.drawWorks(m: BoardMap) {
    // work area closing the north-bound lane
    rect(m, 50.4f, 22f, 57f, 40f, Color(0xFFE0B25A))
    for (k in 0 until 7) solid(m, Offset(50.6f, 23f + k * 2.6f), Offset(56.8f, 25f + k * 2.6f), 0.5f, Color(0x55000000))
    // temporary barrier and cones on the taper
    for (k in 0 until 6) {
        val y = 44f - k * 1.2f
        val x = 56f - k * 1.1f
        drawCircle(Color(0xFFFF6F00), 0.75f * m.s, m.p(x, y)); drawCircle(Color.White, 0.3f * m.s, m.p(x, y))
    }
    for (k in 0 until 7) { drawCircle(Color(0xFFFF6F00), 0.7f * m.s, m.p(50.6f, 22f + k * 3f)); drawCircle(Color.White, 0.28f * m.s, m.p(50.6f, 22f + k * 3f)) }
    rect(m, 51f, 20.5f, 56.6f, 21.6f, Color(0xFFD32F2F)); rect(m, 52.4f, 20.5f, 53.6f, 21.6f, Color.White); rect(m, 54.8f, 20.5f, 56f, 21.6f, Color.White)
    // worker (orange vest) and a sand heap
    drawPedestrianTop(m.p(54.5f, 30f).x, m.p(54.5f, 30f).y, 1.5f * m.s, 200f, Color(0xFFFF9800))
    drawCircle(Color(0xFFC8A26B), 2f * m.s, m.p(53f, 35.5f))
}

// ============================================================================================ objects
private fun DrawScope.drawSign(m: BoardMap, sgn: SceneSign) {
    val c = m.p(sgn.pos)
    val s = sgn.size * m.s
    drawOval(Color.Black.copy(alpha = 0.25f), Offset(c.x - s * 0.22f, c.y + s * 0.78f), Size(s * 0.44f, s * 0.14f))
    drawLine(Color(0xFF6B7280), Offset(c.x, c.y + s * 0.4f), Offset(c.x, c.y + s * 0.84f), strokeWidth = s * 0.07f)
    drawRoadSign(sgn.code, c, s)
}

private fun DrawScope.drawLight(m: BoardMap, l: SceneLight, blink: Boolean) {
    val c = m.p(l.pos)
    val w = 3.4f * m.s; val h = 8.6f * m.s
    drawLine(Color(0xFF4B5563), Offset(c.x, c.y + h / 2), Offset(c.x, c.y + h / 2 + 2f * m.s), strokeWidth = 0.6f * m.s)
    drawRoundRect(Color(0xFF111827), Offset(c.x - w / 2, c.y - h / 2), Size(w, h), CornerRadius(w * 0.3f))
    val on = when (l.state) {
        LightState.RED -> 0
        LightState.YELLOW -> 1
        LightState.YELLOW_BLINK -> if (blink) 1 else -1
        LightState.GREEN -> 2
    }
    val cols = listOf(Color(0xFFEF4444), Color(0xFFF59E0B), Color(0xFF22C55E))
    for (i in 0..2) {
        val cc = Offset(c.x, c.y - h / 2 + h * (0.19f + i * 0.31f))
        if (i == on) drawCircle(cols[i].copy(alpha = 0.35f), w * 0.6f, cc)
        drawCircle(if (i == on) cols[i] else lerp(cols[i], Color.Black, 0.72f), w * 0.3f, cc)
    }
}

private fun DrawScope.drawKerbWheels(c: Offset, heading: Float, s: Float) {
    rotate(heading, c) {
        // front wheels steered towards the right-hand kerb
        for (side in listOf(-1f, 1f)) {
            val wc = Offset(c.x + side * 2.25f * s, c.y - 2.9f * s)
            rotate(28f, wc) { drawRoundRect(Color(0xFF111111), Offset(wc.x - 0.55f * s, wc.y - 1.1f * s), Size(1.1f * s, 2.2f * s), CornerRadius(0.3f * s)) }
        }
    }
}

private fun DrawScope.drawIntentPath(m: BoardMap, scene: SituationScene, v: SceneVehicle, progress: Float, selected: Boolean) {
    val local = (progress - v.order).coerceIn(0f, 1f)
    val from = v.wait + (v.end - v.wait) * local
    if (from >= v.end - 0.01f) return
    val path = Path()
    var started = false
    var lastP = Offset.Zero; var lastH = 0f
    val n = 60
    for (k in 0..n) {
        val f = from + (v.end - from) * k / n
        val (p, h) = v.path.at(f)
        val px = m.p(p)
        // stop the arrow just before the board edge so the head stays visible
        if (p.x < 2f || p.x > BOARD_W - 2f || p.y < 2f || p.y > BOARD_H - 2f) { if (started) break else continue }
        if (!started) { path.moveTo(px.x, px.y); started = true } else path.lineTo(px.x, px.y)
        lastP = px; lastH = h
    }
    if (!started) return
    val col = if (v.isPlayer) Color(0xFF2563EB) else lerp(v.color, Color.Black, 0.25f)
    val w = (if (selected) 1.2f else 0.8f) * m.s
    drawPath(path, Color.White.copy(alpha = 0.85f), style = Stroke(w + 0.6f * m.s, cap = StrokeCap.Round))
    drawPath(path, col.copy(alpha = if (selected) 1f else 0.85f), style = Stroke(w, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.2f * m.s, 1.4f * m.s))))
    rotate(lastH, lastP) {
        val head = Path().apply {
            moveTo(lastP.x, lastP.y - 2.2f * m.s); lineTo(lastP.x + 1.7f * m.s, lastP.y + 0.6f * m.s); lineTo(lastP.x - 1.7f * m.s, lastP.y + 0.6f * m.s); close()
        }
        drawPath(head, Color.White, style = Stroke(0.6f * m.s))
        drawPath(head, col)
    }
}

private fun DrawScope.vehicleTag(c: Offset, v: SceneVehicle, s: Float, chosen: Int?) {
    val text = v.label
    val wdt = (2.6f + text.length * 1.5f) * s
    val h = 3.6f * s
    val at = Offset(c.x + 4.4f * s, c.y - 4.4f * s)
    drawRoundRect(Color(0xE60B1526), Offset(at.x - wdt / 2, at.y - h / 2), Size(wdt, h), CornerRadius(h / 2))
    drawRoundRect(if (v.isPlayer) Color(0xFF3B82F6) else v.color, Offset(at.x - wdt / 2, at.y - h / 2), Size(wdt, h), CornerRadius(h / 2), style = Stroke(0.35f * s))
    signText(text, at.x, at.y, 2.4f * s, Color.White, condensed = false)
    if (chosen != null) {
        val b = Offset(c.x - 4.4f * s, c.y - 4.4f * s)
        drawCircle(Color(0xFFF59E0B), 2.2f * s, b)
        drawCircle(Color.White, 2.2f * s, b, style = Stroke(0.35f * s))
        signText("$chosen", b.x, b.y, 2.6f * s, Color(0xFF111827), condensed = false)
    }
}

/** Returns the id of the vehicle at [px] (screen pixels), if any. */
fun SituationScene.hitTest(map: BoardMap, px: Offset, progress: Float): String? {
    val b = map.toBoard(px)
    return vehicles
        .filter { it.label.isNotEmpty() }
        .map { it to dist(vehiclePose(it, progress).first, b) }
        .filter { it.second < 7.5f }
        .minByOrNull { it.second }?.first?.id
}

/** Utility for previews / tests: the rendering never depends on Compose state. */
fun previewFrame(scene: SituationScene) = SceneFrame(progress = 0f, timeS = 0.2f, showPaths = true)
