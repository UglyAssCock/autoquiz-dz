package com.autoquizdz.app

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.autoquizdz.app.simulator.Gear
import com.autoquizdz.app.simulator.SceneryType
import com.autoquizdz.app.simulator.SimConditions
import com.autoquizdz.app.simulator.SimEngine
import com.autoquizdz.app.simulator.SimMode
import com.autoquizdz.app.simulator.SimTrackFactory
import com.autoquizdz.app.simulator.TimeOfDay
import com.autoquizdz.app.simulator.Weather
import com.autoquizdz.app.ui.graphics.drawRoadSign
import com.autoquizdz.app.ui.simulator.SimWorldRenderer
import com.autoquizdz.app.ui.simulator.drawCockpit
import com.autoquizdz.app.ui.graphics.signText
import com.autoquizdz.app.ui.situations.SceneFrame
import com.autoquizdz.app.ui.situations.drawSituation
import androidx.compose.ui.graphics.drawscope.withTransform
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders the vector graphics library off-screen (Robolectric native graphics) so every sign and
 * illustration can be inspected as PNG. Output goes to `build/render-previews`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class GraphicsRenderTest {

    companion object {
        val outDir: File = File(System.getProperty("user.dir"), "build/render-previews").apply { mkdirs() }

        fun render(w: Int, h: Int, name: String, bg: Color = Color(0xFFECEFF3), block: DrawScope.() -> Unit): File {
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp.asImageBitmap())
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, canvas, Size(w.toFloat(), h.toFloat())) {
                drawRect(bg)
                block()
            }
            val f = File(outDir, "$name.png")
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            return f
        }
    }

    private fun signCodes(): List<Pair<String, String>> {
        val json = File("src/main/assets/traffic_signs.json").readText()
        val arr = JSONObject(json).getJSONArray("signs")
        return (0 until arr.length()).map { arr.getJSONObject(it).let { o -> o.getString("visualCode") to o.getString("id") } }
    }

    @Test
    fun renderAllSignsSheet() {
        val codes = signCodes().filterNot { it.first.startsWith("PO_") } + listOf("P_SPEED_120" to "sim")
        val cell = 150
        val cols = 10
        val rows = (codes.size + cols - 1) / cols
        val f = render(cols * cell, rows * cell, "signs_sheet") {
            codes.forEachIndexed { i, (code, id) ->
                val cx = (i % cols) * cell + cell / 2f
                val cy = (i / cols) * cell + cell / 2f - 8f
                drawRoadSign(code, Offset(cx, cy), 112f)
                signText("$id $code", cx, cy + 66f, 10f, Color.DarkGray)
            }
        }
        assertTrue(f.length() > 1000)
    }

    private fun simFrame(name: String, mode: SimMode, cond: SimConditions, driveSeconds: Float, lesson: Int = -1, steer: Float = 0f) {
        val track = SimTrackFactory.build(mode, cond, lesson)
        val e = SimEngine(track, mode, cond)
        e.input.engineOn = true; e.input.seatbelt = true; e.input.handbrake = false; e.input.gear = Gear.D
        if (cond.time == TimeOfDay.NIGHT || cond.weather != Weather.CLEAR) e.input.headlights = 1
        e.input.throttle = true
        var t = 0f
        while (t < driveSeconds) {
            e.input.throttle = e.speedKmh < 45f
            e.input.steer = steer
            e.update(1f / 30f); t += 1f / 30f
            if (e.pendingQuestion != null) e.answerQuestion(true)
        }
        val r = SimWorldRenderer()
        render(1600, 740, name) {
            val vh = size.height * 0.66f
            with(r) { render(e, vh) }
            drawCockpit(e, vh)
        }
    }

    @Test
    fun renderSimulatorFrames() {
        simFrame("sim_urban_day", SimMode.RULES_CHALLENGE, SimConditions(), 9f)
        simFrame("sim_urban_night", SimMode.FINAL_CHALLENGE, SimConditions(TimeOfDay.NIGHT), 6f)
        simFrame("sim_rural_rain", SimMode.FREE_DRIVE, SimConditions(TimeOfDay.DAY, Weather.RAIN, SceneryType.RURAL), 12f)
        simFrame("sim_mountain_fog", SimMode.FREE_DRIVE, SimConditions(TimeOfDay.DAY, Weather.FOG, SceneryType.MOUNTAIN), 7f)
        simFrame("sim_highway", SimMode.HIGHWAY, SimConditions(), 14f, steer = -0.1f)
        simFrame("sim_roundabout", SimMode.ROUNDABOUTS, SimConditions(), 7f)
    }

    @Test
    fun renderSituationScenes() {
        val types = listOf(
            "CROSS_RIGHT_PRIORITY_2", "CROSS_3_CARS", "ROUNDABOUT_YIELD", "STOP_INTERSECTION", "PEDESTRIAN_CROSSING",
            "MOUNTAIN_MEETING", "OVERTAKE_MIXED_LINE", "TRAFFIC_LIGHT_YELLOW", "HIGHWAY_MERGE", "LEFT_TURN_ONCOMING",
            "POLICE_VS_GREEN_LIGHT", "EMERGENCY_VEHICLE", "OVERTAKE_RIGHT_EXCEPTION", "FOG_DRIVING_LIGHTS", "BLINKING_YELLOW_YIELD",
            "PARKING_DOWNHILL", "PRIORITY_ROAD_CROSS", "T_RIGHT_PRIORITY", "YIELD_JUNCTION", "ROUNDABOUT_ENTRY",
            "ROUNDABOUT_EXIT", "NARROW_BRIDGE", "OBSTACLE_MEETING", "ONE_WAY_LEFT_TURN", "GREEN_LIGHT_BLOCKED",
            "EXIT_PRIVATE", "HIGHWAY_EXIT", "STOP_T_TWO_CARS", "POLICE_ARM_RAISED", "ROADWORKS_DETOUR",
        )
        val cw = 600; val ch = 432
        for (page in 0 until (types.size + 5) / 6) {
            val slice = types.drop(page * 6).take(6)
            render(cw * 2, ch * 3, "situations_$page", Color(0xFF0B1526)) {
                slice.forEachIndexed { i, t ->
                    val scene = com.autoquizdz.app.ui.situations.SituationCatalog.sceneFor(t)
                    val ox = (i % 2) * cw.toFloat(); val oy = (i / 2) * ch.toFloat()
                    withTransform({ translate(ox, oy); clipRect(0f, 0f, cw - 6f, ch - 6f) }) {
                        drawContext.size = Size(cw - 6f, ch - 6f)
                        drawSituation(scene, SceneFrame(timeS = 0.2f))
                    }
                    drawContext.size = Size(cw * 2f, ch * 3f)
                    signText(t, ox + 120f, oy + 14f, 16f, Color.Yellow, condensed = false)
                }
            }
        }
        // progress mid-animation for one scene
        render(cw, ch, "situation_anim", Color(0xFF0B1526)) {
            val scene = com.autoquizdz.app.ui.situations.SituationCatalog.sceneFor("CROSS_3_CARS")
            drawSituation(scene, SceneFrame(progress = 1.5f, timeS = 0.2f, chosen = mapOf("yellow" to 1, "me" to 2)))
        }
    }
}
