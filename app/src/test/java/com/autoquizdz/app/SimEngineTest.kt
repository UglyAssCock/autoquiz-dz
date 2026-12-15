package com.autoquizdz.app

import com.autoquizdz.app.simulator.Gear
import com.autoquizdz.app.simulator.SceneryType
import com.autoquizdz.app.simulator.SimConditions
import com.autoquizdz.app.simulator.SimEngine
import com.autoquizdz.app.simulator.SimMode
import com.autoquizdz.app.simulator.SimTrackFactory
import com.autoquizdz.app.simulator.TimeOfDay
import com.autoquizdz.app.simulator.Weather
import com.autoquizdz.app.ui.screens.SimulatorScenariosCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure-JVM tests of the driving-simulator physics and rules engine. */
class SimEngineTest {

    private fun lesson(i: Int): SimEngine {
        val cond = SimTrackFactory.lessonConditions(i)
        return SimEngine(SimTrackFactory.build(SimMode.LEARNING, cond, i), SimMode.LEARNING, cond)
    }

    private fun SimEngine.ready() {
        input.engineOn = true; input.seatbelt = true; input.handbrake = false; input.gear = Gear.D
        if (lightsRequired) input.headlights = 1
    }

    /** Drives with a simple speed controller; [policy] can override throttle/brake per step. */
    private fun SimEngine.drive(seconds: Float, targetKmh: Float, policy: (SimEngine) -> Boolean = { false }) {
        var t = 0f
        while (t < seconds && !finished) {
            val custom = policy(this)
            if (!custom) {
                input.throttle = speedKmh < targetKmh - 2f
                input.brake = speedKmh > targetKmh + 4f
            }
            update(1f / 30f); t += 1f / 30f
            pendingQuestion?.let { answerQuestion(true) }
        }
    }

    private fun SimEngine.codes() = events.map { it.code }.toSet()

    @Test
    fun allModesBuildTracks() {
        for (m in SimMode.entries) for (s in SceneryType.entries) {
            val cond = SimConditions(TimeOfDay.DAY, Weather.CLEAR, s)
            val track = SimTrackFactory.build(m, cond, 0)
            assertTrue("${m.name} track has segments", track.segments.size > 50)
        }
        assertEquals(SimulatorScenariosCatalog.scenarios.size, SimTrackFactory.learningLessons.size)
    }

    @Test
    fun parkedCarDoesNotMoveWithoutEngine() {
        val e = lesson(0)
        e.input.throttle = true
        repeat(120) { e.update(1f / 30f) }
        assertEquals(0f, e.speedKmh, 0.01f)
    }

    @Test
    fun throttleAcceleratesAndBrakeStops() {
        val e = lesson(0)
        e.ready()
        e.drive(6f, 60f)
        assertTrue("accelerates, got ${e.speedKmh}", e.speedKmh > 30f)
        e.input.throttle = false; e.input.brake = true
        repeat(30 * 6) { e.update(1f / 30f) }
        assertEquals(0f, e.speedKmh, 0.5f)
    }

    @Test
    fun drivingWithoutSeatbeltIsAViolation() {
        val e = lesson(0)
        e.ready(); e.input.seatbelt = false
        e.drive(8f, 40f)
        assertTrue(e.codes().contains("SEATBELT"))
    }

    @Test
    fun runningTheStopSignIsPenalised() {
        val e = lesson(1)
        e.ready()
        e.drive(40f, 40f)
        assertTrue("events: ${e.codes()}", e.codes().contains("STOP_RUN"))
        assertTrue(e.score < 100)
    }

    @Test
    fun fullStopAtTheStopLineIsRewarded() {
        val e = lesson(1)
        e.ready()
        val stop = e.track.features.first { it.type.name == "STOP_SIGN" }
        var stoppedFor = 0f
        e.drive(60f, 30f) { s ->
            val d = stop.z - s.z
            if (d in 0f..14f && stoppedFor < 2f) {
                s.input.throttle = false; s.input.brake = true
                if (s.speedKmh < 0.5f) stoppedFor += 1f / 30f
                true
            } else false
        }
        assertTrue("events: ${e.codes()}", e.codes().contains("STOP_OK"))
        assertFalse(e.codes().contains("STOP_RUN"))
    }

    @Test
    fun runningARedLightIsCritical() {
        val e = lesson(2)
        e.ready()
        e.drive(40f, 45f)
        assertTrue("events: ${e.codes()}", e.codes().contains("RED_LIGHT"))
    }

    @Test
    fun speedingIsDetected() {
        val e = lesson(1) // urban, 50 km/h
        e.ready()
        e.drive(14f, 85f)
        assertTrue("events: ${e.codes()}", e.codes().contains("SPEEDING"))
    }

    @Test
    fun nightDrivingWithoutLightsIsAViolation() {
        val e = lesson(11)
        e.ready(); e.input.headlights = 0
        e.drive(12f, 50f)
        assertTrue("events: ${e.codes()}", e.codes().contains("LIGHTS"))
    }

    @Test
    fun learningLessonAsksItsCheckpointQuestion() {
        val e = lesson(4)
        e.ready()
        var asked = -1
        var t = 0f
        while (t < 60f && !e.finished) {
            e.input.throttle = e.speedKmh < 30f
            e.update(1f / 30f); t += 1f / 30f
            e.pendingQuestion?.let { asked = it.questionIndex; e.answerQuestion(true) }
        }
        assertEquals(4, asked)
    }
}
