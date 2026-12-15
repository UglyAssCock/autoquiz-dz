package com.autoquizdz.app

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.autoquizdz.app.data.preferences.ThemeMode
import com.autoquizdz.app.simulator.SceneryType
import com.autoquizdz.app.simulator.SimConditions
import com.autoquizdz.app.simulator.SimMode
import com.autoquizdz.app.simulator.TimeOfDay
import com.autoquizdz.app.simulator.Weather
import com.autoquizdz.app.ui.simulator.DrivingSimulatorScreen
import com.autoquizdz.app.ui.simulator.SimDriveScreen
import com.autoquizdz.app.ui.simulator.SimSession
import com.autoquizdz.app.ui.theme.AutoQuizTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders real composable screens (Robolectric native graphics) to PNG for visual review.
 * Output: `build/render-previews/screen_*.png`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class ScreenRenderTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val outDir = File(System.getProperty("user.dir"), "build/render-previews").apply { mkdirs() }

    private fun shoot(name: String, dark: Boolean = true, advanceMs: Long = 0, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { rule.activity.actionBar?.hide() }
        rule.setContent { AutoQuizTheme(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT) { content() } }
        var t = 0L
        while (t < advanceMs) { rule.mainClock.advanceTimeBy(32); t += 32 }
        rule.mainClock.advanceTimeBy(32)
        rule.waitForIdle()
        val root = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(android.graphics.Canvas(bmp))
        File(outDir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun driveScreen() {
        shoot("screen_drive", advanceMs = 1500) {
            SimDriveScreen(SimSession(SimMode.FREE_DRIVE, SimConditions(TimeOfDay.DAY, Weather.CLEAR, SceneryType.URBAN)), onSaveRun = { _, _, _, _, _, _, _, _ -> }, onExit = {})
        }
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun driveScreenLearning() {
        shoot("screen_drive_learning", advanceMs = 600) {
            SimDriveScreen(SimSession(SimMode.LEARNING, SimConditions(TimeOfDay.NIGHT, Weather.CLEAR, SceneryType.RURAL), 11), onSaveRun = { _, _, _, _, _, _, _, _ -> }, onExit = {})
        }
    }

    @Test
    @Config(qualifiers = "w392dp-h850dp-port-xhdpi")
    fun lobbyDark() {
        shoot("screen_sim_lobby_dark") { DrivingSimulatorScreen(emptyList(), { _, _, _, _, _, _, _, _ -> }, {}) }
    }

    @Test
    @Config(qualifiers = "w392dp-h850dp-port-xhdpi")
    fun lobbyLight() {
        shoot("screen_sim_lobby_light", dark = false) { DrivingSimulatorScreen(emptyList(), { _, _, _, _, _, _, _, _ -> }, {}) }
    }

    private fun loadSituations(): List<com.autoquizdz.app.data.local.RoadSituationEntity> {
        val json = org.json.JSONObject(File(System.getProperty("user.dir"), "src/main/assets/road_situations.json").readText())
        val arr = json.getJSONArray("situations")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            com.autoquizdz.app.data.local.RoadSituationEntity(
                id = o.getInt("id"), titleAr = o.getString("titleAr"), diagramType = o.getString("diagramType"),
                category = o.getString("category"), descriptionAr = o.getString("descriptionAr"), questionAr = o.getString("questionAr"),
                optionA = o.getString("optionA"), optionB = o.getString("optionB"), optionC = o.getString("optionC"),
                optionD = o.optString("optionD", ""), correctIndex = o.getInt("correctIndex"), explanationAr = o.getString("explanationAr"),
            )
        }
    }

    @Test
    @Config(qualifiers = "w392dp-h1750dp-port-xhdpi")
    fun situationsAnsweredDark() {
        val list = loadSituations().map { if (it.id == 1) it.copy(isSolved = true, selectedOption = 1) else it }
        shoot("screen_situations_dark") {
            com.autoquizdz.app.ui.situations.RoadSituationsRedesignScreen(list, emptyList(), { _, _, _ -> }, {}, {})
        }
    }

    @Test
    @Config(qualifiers = "w392dp-h1100dp-port-xhdpi")
    fun situationsLight() {
        shoot("screen_situations_light", dark = false) {
            com.autoquizdz.app.ui.situations.RoadSituationsRedesignScreen(loadSituations(), emptyList(), { _, _, _ -> }, {}, {})
        }
    }

    private fun loadSigns(): List<com.autoquizdz.app.data.local.TrafficSignEntity> {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<Application>()
        val arr = org.json.JSONObject(ctx.assets.open("traffic_signs.json").bufferedReader().readText()).getJSONArray("signs")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            com.autoquizdz.app.data.local.TrafficSignEntity(
                id = o.getString("id"), orderIndex = o.getInt("orderIndex"), category = o.getString("category"),
                visualCode = o.getString("visualCode"), nameAr = o.getString("nameAr"), nameFr = o.getString("nameFr"),
                meaning = o.getString("meaning"), purpose = o.getString("purpose"), driverAction = o.getString("driverAction"),
                realExample = o.getString("realExample"), relatedRule = o.getString("relatedRule"),
                commonExamQuestion = o.getString("commonExamQuestion"), relatedSignIds = o.optString("relatedSignIds", ""),
            )
        }
    }

    @Test
    @Config(qualifiers = "w392dp-h900dp-port-xhdpi")
    fun signsLibraryDark() {
        val signs = loadSigns()
        shoot("screen_signs_library_dark") {
            com.autoquizdz.app.ui.screens.TrafficSignsLibraryScreen(signs, signs.take(4), emptyList(), true, false, {}, {})
        }
    }

    @Test
    @Config(qualifiers = "w392dp-h900dp-port-xhdpi")
    fun signsLibraryLight() {
        val signs = loadSigns()
        shoot("screen_signs_library_light", dark = false) {
            com.autoquizdz.app.ui.screens.TrafficSignsLibraryScreen(signs, signs.take(4), emptyList(), true, false, {}, {})
        }
    }

    @Test
    @Config(qualifiers = "w392dp-h1900dp-port-xhdpi")
    fun signDetailDark() {
        val signs = loadSigns()
        val sign = signs.first { it.visualCode.contains("STOP") }
        val q = com.autoquizdz.app.data.local.QuestionEntity(
            id = 1, code = "Q1", category = "signs", difficulty = "easy", lessonId = 0, signId = sign.id, diagramType = "",
            questionAr = "ماذا تعني هذه الإشارة؟", optionA = "توقف إجباري عند الخط", optionB = "تخفيف السرعة فقط",
            optionC = "ممنوع الوقوف", optionD = "طريق ذو أولوية", correctIndex = 0,
            explanationAr = "إشارة قف تفرض التوقف التام وإعطاء الأولوية.", sourceType = "test",
        )
        shoot("screen_sign_detail_dark") {
            com.autoquizdz.app.ui.screens.TrafficSignDetailScreen(
                sign, signs, false, com.autoquizdz.app.voice.VoicePlaybackState.IDLE, true, {}, {}, {}, {}, {}, {}, listOf(q),
            )
        }
    }
}
