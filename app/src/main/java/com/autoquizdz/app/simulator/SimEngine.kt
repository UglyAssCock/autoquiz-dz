package com.autoquizdz.app.simulator

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign

enum class Gear(val label: String) { P("P"), R("R"), N("N"), D("D") }

enum class VehicleKind { CAR, TRUCK, BUS, AMBULANCE, VAN, TAXI }

/** AI controlled vehicle. dir = +1 same direction as player, -1 oncoming, 0 crossing (moves along x at fixed z). */
class AiVehicle(
    val id: Int,
    var z: Float,
    var x: Float,
    var speed: Float,
    val dir: Int,
    val kind: VehicleKind,
    val colorIndex: Int,
    val cruise: Float,
    val featureId: Int = -1,
) {
    var braking = false
    var indicator = 0
    var targetX = x
    var waitTimer = 0f
    var active = true
    var hasYielded = false
    var siren = kind == VehicleKind.AMBULANCE
}

class Pedestrian(val featureId: Int, val z: Float, var x: Float, val fromX: Float, val toX: Float, val variant: Int) {
    var walking = false
    var done = false
    var phase = 0f
}

enum class Severity(val penalty: Int) { INFO(0), MINOR(5), MAJOR(10), CRITICAL(25) }

data class SimEvent(
    val code: String,
    val titleAr: String,
    val explanationAr: String,
    val severity: Severity,
    val positive: Boolean,
    val timeS: Float,
)

/** Everything the driver can touch. Written by the UI, read by the engine each frame. */
class DriverInputs {
    var steer = 0f            // -1 (full left) .. +1 (full right)
    var throttle = false
    var brake = false
    var handbrake = true
    var gear = Gear.P
    var engineOn = false
    var seatbelt = false
    var indicator = 0         // -1 left, +1 right
    var hazard = false
    var headlights = 0        // 0 off, 1 dipped (code), 2 main beam
    var horn = false
    var wipers = false
}

/**
 * Lightweight educational driving simulation: longitudinal + lateral vehicle dynamics on the
 * segment road, AI traffic, pedestrians, traffic lights and a rule checker that produces
 * educational [SimEvent]s.
 */
class SimEngine(
    val track: Track,
    val mode: SimMode,
    val cond: SimConditions,
) {
    val input = DriverInputs()

    // -------- vehicle state
    var z = 2f; private set
    var x = track.segments.first().profile.rightLaneCenter; private set
    var speed = 0f; private set              // m/s, negative when reversing
    var throttleLevel = 0f; private set
    var brakeLevel = 0f; private set
    var rpm = 0f; private set
    var autoGear = 1; private set
    var fuel = 0.82f; private set
    var engineTemp = 0.15f; private set
    var time = 0f; private set
    var blinkOn = false; private set
    var lateralVel = 0f; private set
    var crashed = false; private set
    var crashTimer = 0f; private set
    var bgOffset = 0f; private set
    var wiperPhase = 0f; private set
    var finished = false; private set
    var failed = false; private set
    var parkedOk = false; private set
    var pendingQuestion: Feature? = null; private set
    var coachMessage: String = ""; private set
    var coachTimer = 0f; private set
    var currentLimit = track.segments.first().speedLimit; private set
    var maxSpeedSeen = 0f; private set

    val speedKmh: Float get() = speed * 3.6f
    val segment: Segment get() = track.segmentAt(z)

    val vehicles = ArrayList<AiVehicle>()
    val pedestrians = ArrayList<Pedestrian>()
    val events = ArrayList<SimEvent>()
    /** Latest event shown as a toast by the UI (null when nothing new). */
    var latestEvent: SimEvent? = null; private set
    var latestEventAge = 99f; private set

    var score = 100; private set
    var rulesPassed = 0; private set
    val mistakes: Int get() = events.count { !it.positive && it.severity != Severity.INFO }
    val criticalCount: Int get() = events.count { !it.positive && it.severity == Severity.CRITICAL }

    // -------- rule bookkeeping
    private val doneFeatures = HashSet<Int>()
    private val spawnedCross = HashSet<Int>()
    private val rightPassed = HashSet<Int>()
    private val coachedFeatures2 = HashSet<Int>()
    private val warnedFeatures = HashSet<Int>()
    private val coachedFeatures = HashSet<Int>()
    private val minSpeedNearLine = HashMap<Int, Float>()
    private val indicatorSeen = HashMap<Int, Boolean>()
    private var overSpeedTimer = 0f
    private var speedingArmed = true
    private var solidLineCooldown = 0f
    private var lightsArmed = true
    private var lightsOffTimer = 0f
    private var tailgateTimer = 0f
    private var tailgateCooldown = 0f
    private var lastIndicatorTime = -10f
    private var lastIndicatorDir = 0
    private var lastLaneSide = 1
    private var leftLaneTimer = 0f
    private var keepRightCooldown = 0f
    private var offroadCooldown = 0f
    private var handbrakeWarned = false
    private var seatbeltWarned = false
    private var hornCooldown = 0f
    private var highBeamCooldown = 0f
    private var blinkClock = 0f
    private var emergency: AiVehicle? = null
    private var emergencyBlockTimer = 0f
    private var emergencyResolved = false
    private var nextVehicleId = 1
    private var highwayStopTimer = 0f
    private var parkTimer = 0f
    private var idleBehindLeadTimer = 0f

    val isNight get() = cond.time == TimeOfDay.NIGHT
    val lightsRequired get() = isNight || cond.weather != Weather.CLEAR
    private val gripFactor get() = if (cond.weather == Weather.RAIN) 0.72f else 1f

    init {
        if (mode == SimMode.HIGHWAY || (mode == SimMode.LEARNING && track.segments.first().scenery == SceneryType.HIGHWAY)) {
            x = track.segments.first().profile.rightEdge + 1.5f   // start on the acceleration lane
        }
        if (mode == SimMode.FREE_DRIVE) {
            // convenience: free drive starts ready to go
            input.engineOn = true; input.seatbelt = true
        }
        if (lightsRequired && mode == SimMode.FREE_DRIVE) input.headlights = 1
        populateTraffic()
        spawnPedestrians()
        coach(
            if (input.engineOn) "انطلق بحذر: حرّر فرامل اليد، ضع الناقل على D واضغط دواسة البنزين."
            else "قبل الانطلاق: اربط حزام الأمان، شغّل المحرك، حرّر فرامل اليد ثم ضع الناقل على الوضع D للسير."
        )
    }

    private fun populateTraffic() {
        val len = track.length
        val p0 = track.segments.first().profile
        val sc = track.segments.first().scenery
        // Oncoming traffic on two-way roads
        if (p0.twoWay) {
            var zz = 140f
            var k = 0
            while (zz < len - 40f) {
                val kind = if (k % 5 == 3) VehicleKind.TRUCK else if (k % 7 == 5) VehicleKind.TAXI else VehicleKind.CAR
                vehicles += AiVehicle(nextVehicleId++, zz, -LANE_W / 2f, 0f, -1, kind, k % 6, if (sc == SceneryType.URBAN) 11f else 18f)
                zz += if (sc == SceneryType.URBAN) 170f else 230f
                k++
            }
        }
        // Same-direction traffic
        when (mode) {
            SimMode.HIGHWAY, SimMode.FINAL_CHALLENGE, SimMode.FREE_DRIVE, SimMode.LEARNING -> {
                if (!p0.twoWay) {
                    var zz = 90f; var k = 0
                    while (zz < len - 60f) {
                        val lane = if (k % 3 == 1) LANE_W * 1.5f else LANE_W / 2f
                        val kind = if (lane < LANE_W) (if (k % 2 == 0) VehicleKind.TRUCK else VehicleKind.BUS) else VehicleKind.CAR
                        vehicles += AiVehicle(nextVehicleId++, zz, lane, 0f, 1, kind, k % 6, if (kind == VehicleKind.CAR) 31f else 23f)
                        zz += 160f; k++
                    }
                }
            }
            else -> Unit
        }
        // a slow truck to overtake inside overtaking zones
        for (f in track.features.filter { it.type == FeatureType.OVERTAKE_ZONE }) {
            vehicles += AiVehicle(nextVehicleId++, f.z + 25f, LANE_W / 2f, 0f, 1, VehicleKind.TRUCK, 2, 12.5f)
        }
        // first-stretch lead car in urban modes to practise safe distance
        if (mode == SimMode.RULES_CHALLENGE || mode == SimMode.FINAL_CHALLENGE) {
            vehicles += AiVehicle(nextVehicleId++, 80f, LANE_W / 2f, 0f, 1, VehicleKind.CAR, 4, 12f)
        }
    }

    // =====================================================================================
    // MAIN UPDATE
    // =====================================================================================
    fun update(rawDt: Float) {
        if (finished || pendingQuestion != null) return
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        time += dt
        latestEventAge += dt
        coachTimer = max(0f, coachTimer - dt)
        blinkClock += dt
        blinkOn = (blinkClock % 0.8f) < 0.42f
        track.lights.forEach { it.update(dt) }
        if (input.wipers || cond.weather == Weather.RAIN) wiperPhase += dt * 1.6f

        updateVehicleDynamics(dt)
        updateTraffic(dt)
        updatePedestrians(dt)
        checkRules(dt)
        checkFeatures(dt)
        checkCollisions()

        if (!track.looped && z >= track.length - 25f && !finished) finish()
        if (track.looped && z >= track.length) wrapLap()
    }

    /** Looped (free drive) tracks: shift the whole world back by one lap so features repeat. */
    private fun wrapLap() {
        val len = track.length
        z -= len
        vehicles.removeAll { it.dir == 0 || it.kind == VehicleKind.AMBULANCE }
        for (v in vehicles) v.z -= len
        doneFeatures.clear(); coachedFeatures.clear(); spawnedCross.clear(); minSpeedNearLine.clear()
        indicatorSeen.clear(); warnedFeatures.clear(); coachedFeatures2.clear()
        emergency = null; emergencyResolved = false
        pedestrians.clear()
        spawnPedestrians()
    }

    private fun spawnPedestrians() {
        for (f in track.features) {
            if (f.type == FeatureType.CROSSWALK || (f.type == FeatureType.TRAFFIC_LIGHT && f.id % 2 == 0)) {
                val p = track.segmentAt(f.z).profile
                pedestrians += Pedestrian(f.id, f.z + 1.5f, p.rightEdge + 1.6f, p.rightEdge + 1.6f, p.leftEdge - 1.6f, f.id % 4)
            }
        }
    }

    private fun updateVehicleDynamics(dt: Float) {
        val inp = input
        // smooth pedal ramps (press-and-hold feel)
        throttleLevel = approach(throttleLevel, if (inp.throttle) 1f else 0f, dt * 2.4f)
        brakeLevel = approach(brakeLevel, if (inp.brake) 1f else 0f, dt * 4.5f)

        if (crashed) {
            crashTimer -= dt
            speed = approach(speed, 0f, dt * 20f)
            if (crashTimer <= 0f) crashed = false
            rpm = if (inp.engineOn) 800f else 0f
            return
        }

        val engineDrive = inp.engineOn && fuel > 0f
        var accel = 0f
        val seg = segment
        val maxV = 50f
        if (engineDrive && throttleLevel > 0.01f) {
            when (inp.gear) {
                Gear.D -> accel += throttleLevel * 3.4f * (1f - (speed / maxV).coerceIn(0f, 1f)) * gripFactor.coerceAtLeast(0.85f)
                Gear.R -> accel -= throttleLevel * 1.8f * (1f - (abs(speed) / 5f).coerceIn(0f, 1f))
                else -> Unit
            }
            fuel = max(0f, fuel - throttleLevel * dt * 0.0009f)
        }
        // braking
        val brakeDecel = (if (cond.weather == Weather.RAIN) 5.6f else 8.2f) * brakeLevel
        // rolling resistance + aero drag + engine braking
        var resist = 0.18f + 0.00045f * speed * speed
        if (engineDrive && inp.gear == Gear.D && throttleLevel < 0.05f) resist += 0.55f
        if (seg.gravelShoulder && isOffRoad()) resist += 2.5f
        if (isOffRoad()) resist += 3.5f
        // handbrake
        val hb = if (inp.handbrake) 6.5f else 0f
        val totalStop = brakeDecel + resist + hb + (if (inp.gear == Gear.P) 30f else 0f)
        // slope (gravity component)
        val slope = (track.heightAt(z + 2f) - track.heightAt(z - 2f)) / 4f
        accel -= 9.81f * slope * 0.6f

        speed += accel * dt
        // apply all resisting forces towards zero
        val dec = totalStop * dt
        speed = if (speed > 0f) max(0f, speed - dec) else if (speed < 0f) min(0f, speed + dec) else 0f
        if (inp.gear == Gear.D && speed < 0f) speed = 0f
        if (inp.gear == Gear.R && speed > 0f && throttleLevel > 0.05f) speed = max(0f, speed - dt * 6f)
        // idle creep in D (automatic gearbox)
        if (engineDrive && inp.gear == Gear.D && !inp.handbrake && brakeLevel < 0.1f && throttleLevel < 0.05f && speed < 1.6f) {
            speed = approach(speed, 1.6f, dt * 0.8f)
        }

        maxSpeedSeen = max(maxSpeedSeen, speedKmh)
        z += speed * dt
        if (z < 0f) { z = 0f; speed = 0f }

        // ---- lateral dynamics: steering vs. centrifugal push on curves
        val v = abs(speed)
        val steerRate = inp.steer * v * 0.13f * gripFactor.coerceAtLeast(0.8f) * (if (speed < 0) -1f else 1f)
        val centrifugal = seg.curve * v * v * 0.0019f / gripFactor
        val targetLat = steerRate - centrifugal
        lateralVel = approach(lateralVel, targetLat, dt * 7f)
        x += lateralVel * dt
        bgOffset += seg.curve * v * dt * 0.0026f

        // hard limits: barriers / kerbs
        val p = seg.profile
        val leftLimit = p.leftEdge - (if (seg.scenery == SceneryType.HIGHWAY) 0.2f else 3.2f)
        val rightLimit = p.rightEdge + (if (seg.scenery == SceneryType.HIGHWAY) 3.0f else 3.4f)
        if (x < leftLimit || x > rightLimit) {
            x = x.coerceIn(leftLimit, rightLimit)
            if (v > 7f) registerCrash("اصطدام بالحاجز أو حافة الطريق",
                "فقدت السيطرة على المركبة وخرجت عن قارعة الطريق. خفّض السرعة قبل المنعرجات وأمسك المقود بثبات.")
            else speed *= 0.5f
        }

        // ---- engine / gearbox telemetry
        val kmh = abs(speedKmh)
        autoGear = when {
            inp.gear != Gear.D -> 0
            kmh < 18 -> 1
            kmh < 34 -> 2
            kmh < 54 -> 3
            kmh < 78 -> 4
            kmh < 105 -> 5
            else -> 6
        }
        val bands = floatArrayOf(0f, 0f, 18f, 34f, 54f, 78f, 105f)
        val spans = floatArrayOf(1f, 22f, 20f, 24f, 28f, 32f, 60f)
        val targetRpm = when {
            !inp.engineOn -> 0f
            inp.gear == Gear.D && autoGear > 0 -> 900f + ((kmh - bands[autoGear]) / spans[autoGear]).coerceIn(0f, 1.2f) * 3600f * (0.6f + throttleLevel * 0.4f) + throttleLevel * 500f
            inp.gear == Gear.R -> 900f + kmh * 160f + throttleLevel * 800f
            else -> 850f + throttleLevel * 3200f
        }
        rpm = approach(rpm, targetRpm, dt * 5000f)
        if (inp.engineOn) engineTemp = approach(engineTemp, 0.52f, dt * 0.02f) else engineTemp = approach(engineTemp, 0.15f, dt * 0.005f)
    }

    fun isOffRoad(): Boolean {
        val p = segment.profile
        val extra = if (segment.parkingBay) 2.6f else 0.35f
        return x < p.leftEdge - 0.35f || x > p.rightEdge + extra
    }

    // =====================================================================================
    // TRAFFIC
    // =====================================================================================
    private fun updateTraffic(dt: Float) {
        // spawn crossing vehicles at junction features when the player approaches
        for (f in track.features) {
            if (f.crossTraffic == 0 || f.id in spawnedCross) continue
            val d = f.z - z
            if (d in 20f..75f) {
                spawnedCross += f.id
                val fromRight = f.crossTraffic > 0
                val p = track.segmentAt(f.z).profile
                // estimate player arrival so that the conflict is real but avoidable
                val arrival = (d / max(speed, 6f)).coerceIn(2f, 9f)
                val crossSpeed = 8.5f
                val startDist = crossSpeed * arrival + 6f
                val startX = if (fromRight) p.rightEdge + startDist else p.leftEdge - startDist
                val laneZ = f.z + (if (fromRight) 9f else 4.5f)
                val type = f.type
                val v = AiVehicle(nextVehicleId++, laneZ, startX, crossSpeed, 0,
                    if (f.id % 3 == 0) VehicleKind.VAN else VehicleKind.CAR, (f.id * 3) % 6, crossSpeed, featureId = f.id)
                // on a priority road the side vehicle must give way to the player
                v.hasYielded = type == FeatureType.PRIORITY_ROAD_JUNCTION
                vehicles += v
            }
        }
        // emergency vehicle
        for (f in track.features) {
            if (f.type == FeatureType.EMERGENCY_VEHICLE && emergency == null && z > f.z) {
                val amb = AiVehicle(nextVehicleId++, z - 70f, segment.profile.rightLaneCenter, max(speed + 6f, 14f), 1, VehicleKind.AMBULANCE, 0, max(speed + 7f, 16f), featureId = f.id)
                emergency = amb
                vehicles += amb
                coach(f.coachAr)
            }
        }

        val it = vehicles.iterator()
        while (it.hasNext()) {
            val v = it.next()
            when (v.dir) {
                0 -> updateCrossing(v, dt)
                -1 -> {
                    v.speed = approach(v.speed, v.cruise, dt * 2f)
                    v.z -= v.speed * dt
                    val segP = track.segmentAt(v.z).profile
                    v.x = if (segP.twoWay) -LANE_W / 2f else v.x
                    if (v.z < z - 60f) {
                        if (track.looped) v.z = z + 350f + (v.id % 5) * 60f else it.remove()
                    }
                }
                else -> updateSameDirection(v, dt)
            }
        }
    }


    private fun updateCrossing(v: AiVehicle, dt: Float) {
        val f = track.features.firstOrNull { it.id == v.featureId }
        val p = track.segmentAt(v.z).profile
        if (v.targetX == v.x) v.targetX = if (v.x > 0) p.leftEdge - 40f else p.rightEdge + 40f
        val dirX = sign(v.targetX - v.x)
        // priority-road side vehicle stops at the edge until the player has passed
        if (v.hasYielded && f != null) {
            val edgeX = if (dirX < 0) p.rightEdge + 3.5f else p.leftEdge - 3.5f
            val beforeEdge = if (dirX < 0) v.x > edgeX else v.x < edgeX
            if (beforeEdge && z < f.z + 12f) {
                val distToEdge = abs(v.x - edgeX)
                v.speed = approach(v.speed, if (distToEdge < 6f) 0f else 6f, dt * 6f)
                v.braking = distToEdge < 8f
            } else {
                v.speed = approach(v.speed, v.cruise, dt * 3f)
                v.braking = false
            }
        } else {
            // vehicle with priority: slows only to avoid an actual crash with the player
            val playerInBox = abs(z - v.z) < 6f && (if (dirX < 0) x < v.x else x > v.x) && abs(x - v.x) < 9f
            v.speed = approach(v.speed, if (playerInBox) 0f else v.cruise, dt * (if (playerInBox) 9f else 3f))
            v.braking = playerInBox
        }
        v.x += dirX * v.speed * dt
        if (abs(v.x - v.targetX) < 1f) v.active = false
    }

    private fun updateSameDirection(v: AiVehicle, dt: Float) {
        val seg = track.segmentAt(v.z)
        var target = if (v.kind == VehicleKind.AMBULANCE) v.cruise else min(v.cruise, seg.speedLimit / 3.6f * 1.02f)
        // stop for red lights, stop signs and pedestrians ahead
        for (f in track.features) {
            val d = f.z - v.z
            if (d < 0f || d > 45f) continue
            val mustStop = when (f.type) {
                FeatureType.TRAFFIC_LIGHT -> track.light(f.lightId)?.state() != TrafficLightController.State.GREEN
                FeatureType.STOP_SIGN -> v.waitTimer < 2f
                FeatureType.CROSSWALK -> pedestrians.any { it.featureId == f.id && it.walking && !it.done }
                else -> false
            }
            if (mustStop && v.kind != VehicleKind.AMBULANCE) {
                target = min(target, max(0f, (d - 4f) * 0.55f))
                if (d < 6f && v.speed < 0.5f) v.waitTimer += dt
            }
        }
        // keep distance from the vehicle ahead (including the player)
        var gapAhead = Float.MAX_VALUE
        var aheadSpeed = target
        for (o in vehicles) {
            if (o === v || o.dir != 1) continue
            if (abs(o.x - v.x) < 2f && o.z > v.z) { val g = o.z - v.z; if (g < gapAhead) { gapAhead = g; aheadSpeed = o.speed } }
        }
        if (abs(x - v.x) < 2f && z > v.z) { val g = z - v.z; if (g < gapAhead) { gapAhead = g; aheadSpeed = max(0f, speed) } }
        if (gapAhead < 40f) target = min(target, if (gapAhead < 9f) 0f else aheadSpeed + (gapAhead - 12f) * 0.25f)

        // ambulance: overtake on the left when the player has made room
        if (v.kind == VehicleKind.AMBULANCE) {
            val p = seg.profile
            val behindPlayer = v.z < z && z - v.z < 25f
            v.targetX = if (behindPlayer && x > p.rightLaneCenter + 0.5f) p.rightLaneCenter - 0.4f
            else if (behindPlayer && p.twoWay) -LANE_W / 2f
            else p.rightLaneCenter
            if (v.z > z + 60f) v.active = false
        }
        v.x = approach(v.x, v.targetX, dt * 1.6f)
        v.braking = target < v.speed - 0.3f
        v.speed = approach(v.speed, max(0f, target), dt * (if (v.braking) 6f else 1.8f))
        v.z += v.speed * dt
    }

    private fun updatePedestrians(dt: Float) {
        for (p in pedestrians) {
            if (p.done) continue
            val d = p.z - z
            if (!p.walking && d < 42f && d > 3f) p.walking = true
            if (p.walking) {
                // pedestrians pause if the car is about to run over them (but rules still apply)
                val danger = abs(d) < 4f && abs(x - p.x) < 2.2f && speed > 1f
                if (!danger) p.x -= 1.35f * dt
                p.phase += dt * 6f
                if (p.x <= p.toX) { p.done = true; p.walking = false }
            }
        }
        pedestrians.removeAll { it.done && it.z < z - 30f }
    }

    // =====================================================================================
    // RULES
    // =====================================================================================
    private fun checkRules(dt: Float) {
        val inp = input
        val kmh = speedKmh
        val seg = segment
        val p = seg.profile
        val moving = abs(kmh) > 3f

        // speed limit from signs on the current segment
        if (seg.speedLimit != currentLimit) {
            currentLimit = seg.speedLimit
            speedingArmed = true
        }
        val effectiveLimit = if (cond.weather != Weather.CLEAR && currentLimit >= 80) currentLimit - 20 else currentLimit
        if (kmh > effectiveLimit + 5f) {
            overSpeedTimer += dt
            if (overSpeedTimer > 1.5f && speedingArmed) {
                speedingArmed = false
                violation("SPEEDING", "تجاوز السرعة القصوى ($effectiveLimit كم/سا)",
                    "السرعة المرخصة هنا $effectiveLimit كم/سا${if (effectiveLimit != currentLimit) " (تُخفَّض في المطر والضباب)" else ""}. الإفراط في السرعة يضاعف مسافة التوقف وهو من أكثر أسباب الحوادث في الجزائر.",
                    if (kmh > effectiveLimit + 30) Severity.CRITICAL else Severity.MAJOR)
            }
        } else {
            overSpeedTimer = 0f
            if (kmh < effectiveLimit - 3f) speedingArmed = true
        }

        // seat belt & handbrake
        if (moving && !inp.seatbelt && !seatbeltWarned) {
            seatbeltWarned = true
            violation("SEATBELT", "السياقة دون حزام الأمان", "حزام الأمان إجباري للسائق والركاب في المقاعد الأمامية والخلفية، ويجب ربطه قبل الانطلاق.", Severity.MAJOR)
        }
        if (kmh > 8f && inp.handbrake && !handbrakeWarned) {
            handbrakeWarned = true
            violation("HANDBRAKE", "السير بفرامل اليد مشدودة", "حرّر فرامل اليد قبل الانطلاق؛ السير بها يتلف المكابح ويقلل فعالية الفرملة.", Severity.MINOR)
        }

        // headlights in darkness / bad visibility
        if (lightsRequired && moving) {
            if (inp.headlights == 0) {
                lightsOffTimer += dt
                if (lightsOffTimer > 4f && lightsArmed) {
                    lightsArmed = false
                    violation("LIGHTS", "عدم إشعال الأضواء",
                        when {
                            isNight -> "ليلاً يجب إشعال أضواء التلاقي (أو الطريق خارج المدن دون إبهار الآخرين) لترى وتُرى."
                            cond.weather == Weather.FOG -> "في الضباب تُشعل أضواء التلاقي وأضواء الضباب، ولا تُستعمل أضواء الطريق العالية."
                            else -> "أثناء المطر تُشعل أضواء التلاقي لتحسين الرؤية وليراك مستعملو الطريق."
                        }, Severity.MAJOR)
                }
            } else { lightsOffTimer = 0f; if (!lightsArmed && inp.headlights > 0) lightsArmed = true.also { reward("LIGHTS_OK", "الأضواء مشتعلة وفق القانون") } }
        }
        highBeamCooldown = max(0f, highBeamCooldown - dt)
        if (inp.headlights == 2 && highBeamCooldown <= 0f) {
            val dazzling = vehicles.any { it.dir == -1 && it.z > z && it.z - z < 150f } || cond.weather == Weather.FOG
            if (dazzling) {
                highBeamCooldown = 15f
                violation("HIGH_BEAM", "إبهار مستعملي الطريق بأضواء الطريق",
                    "يجب التحويل إلى أضواء التلاقي عند تلاقي مركبة أو السير خلفها، وفي الضباب لأن الضوء العالي ينعكس كجدار أبيض.", Severity.MINOR)
            }
        }

        // horn misuse in built-up areas
        hornCooldown = max(0f, hornCooldown - dt)
        if (inp.horn && hornCooldown <= 0f) {
            hornCooldown = 8f
            if (seg.scenery == SceneryType.URBAN) violation("HORN", "استعمال المنبه داخل التجمع العمراني",
                "يُمنع استعمال المنبه الصوتي داخل المدن إلا في حالة الخطر الوشيك.", Severity.MINOR)
        }

        // indicators: remember last use
        if (inp.indicator != 0) { lastIndicatorTime = time; lastIndicatorDir = inp.indicator }

        // lane discipline & line crossing
        solidLineCooldown = max(0f, solidLineCooldown - dt)
        keepRightCooldown = max(0f, keepRightCooldown - dt)
        if (p.twoWay) {
            val side = if (x < 0f) -1 else 1
            if (side != lastLaneSide && moving && !seg.junction && seg.centerLine != CenterLine.NONE) {
                val signalled = time - lastIndicatorTime < 3.5f && lastIndicatorDir == side
                if (!signalled) violation("NO_INDICATOR", "تغيير المسلك دون غمّاز",
                    "كل تغيير للاتجاه أو المسلك يجب أن يُعلن مسبقاً بإشارة الغمّاز بعد مراقبة المرايا والزاوية الميتة.", Severity.MINOR)
                lastLaneSide = side
            } else if (side != lastLaneSide) lastLaneSide = side
            val solidMine = seg.centerLine == CenterLine.SOLID || seg.centerLine == CenterLine.MIXED_SOLID_MY_SIDE
            if (x < -0.3f && solidMine && solidLineCooldown <= 0f && moving) {
                solidLineCooldown = 6f
                violation("SOLID_LINE", "تخطي الخط المتواصل",
                    "يُمنع قطع الخط الأبيض المتواصل أو السير عليه؛ فهو يمنع التجاوز وتغيير المسلك.", Severity.MAJOR)
            }
            // keep right
            val overtaking = vehicles.any { it.dir == 1 && abs(it.z - z) < 30f && it.x > 0f }
            if (x < -0.6f && !overtaking && moving && !seg.junction) leftLaneTimer += dt else leftLaneTimer = 0f
            if (leftLaneTimer > 4f && keepRightCooldown <= 0f) {
                keepRightCooldown = 12f
                violation("KEEP_RIGHT", "السير في المسلك المعاكس",
                    "في الجزائر يُلزم السائق بالتزام أقصى اليمين، ولا يُسمح بالمسلك الأيسر إلا للتجاوز.", Severity.MAJOR)
            }
        } else {
            // highway lane changes
            val lane = (x / LANE_W).toInt().coerceIn(0, p.lanesPerDirection)
            if (lane != lastLaneSide && moving && x in p.leftEdge..p.rightEdge) {
                val dir = if (lane < lastLaneSide) -1 else 1
                val signalled = time - lastIndicatorTime < 3.5f && lastIndicatorDir == dir
                if (!signalled && lastLaneSide in 0..1) violation("NO_INDICATOR", "تغيير المسلك دون غمّاز",
                    "في الطريق السيار يجب استعمال الغمّاز قبل كل تغيير للمسلك وبعد مراقبة المرآة والزاوية الميتة.", Severity.MINOR)
                lastLaneSide = lane
            }
            if (x in p.leftEdge..p.rightEdge) {
                // overtaking on the right
                for (o in vehicles) {
                    if (o.dir == 1 && o.x < x - 2f && abs(o.z - z) < 1.5f && speed > o.speed + 2f && o.kind != VehicleKind.AMBULANCE) {
                        if (o.id !in rightPassed) {
                            rightPassed += o.id
                            violation("OVERTAKE_RIGHT", "التجاوز من اليمين",
                                "يكون التجاوز من اليسار حصراً؛ التجاوز من اليمين ممنوع إلا لمركبة أعلنت انعطافها يساراً.", Severity.MAJOR)
                        }
                    }
                }
                // stopping on the motorway
                if (abs(kmh) < 10f && time > 15f && !crashed) highwayStopTimer += dt else highwayStopTimer = 0f
                if (highwayStopTimer > 5f) {
                    highwayStopTimer = -30f
                    violation("HIGHWAY_STOP", "التوقف على الطريق السيار", "يُمنع التوقف والوقوف على قارعة الطريق السيار إلا في حالة الضرورة القصوى وعلى شريط الطوارئ.", Severity.MAJOR)
                }
            }
        }

        // off-road
        offroadCooldown = max(0f, offroadCooldown - dt)
        if (isOffRoad() && moving && offroadCooldown <= 0f) {
            offroadCooldown = 6f
            violation("OFF_ROAD", "الخروج عن قارعة الطريق", "حافظ على مسار سيارتك داخل مسلكك؛ كيّف السرعة مع المنعرجات وأمسك المقود بكلتا اليدين.", Severity.MAJOR)
        }

        // safe following distance (2-second rule => violation below ~1s)
        tailgateCooldown = max(0f, tailgateCooldown - dt)
        val lead = vehicles.filter { it.dir == 1 && it.z > z && abs(it.x - x) < 2f }.minByOrNull { it.z - z }
        if (lead != null && kmh > 30f) {
            val gap = lead.z - z - 4.5f
            if (gap < speed * 1.0f) tailgateTimer += dt else tailgateTimer = 0f
            if (tailgateTimer > 2f && tailgateCooldown <= 0f) {
                tailgateCooldown = 12f
                violation("TAILGATING", "عدم احترام مسافة الأمان",
                    "اترك مسافة لا تقل عن ثانيتين مع المركبة الأمامية (تتضاعف في المطر) لتتمكن من التوقف في الوقت المناسب.", Severity.MAJOR)
            }
        } else tailgateTimer = 0f

        // emergency vehicle behaviour
        emergency?.let { amb ->
            if (!emergencyResolved && amb.z < z && z - amb.z < 35f) {
                val madeRoom = x > p.rightLaneCenter + 0.5f || abs(kmh) < 15f
                if (madeRoom) {
                    emergencyResolved = true
                    reward("EMERGENCY_OK", "أفسحت الطريق لسيارة الإسعاف")
                } else {
                    emergencyBlockTimer += dt
                    if (emergencyBlockTimer > 6f) {
                        emergencyResolved = true
                        violation("EMERGENCY_BLOCK", "عرقلة مركبة تدخل استعجالي",
                            "مركبات الإسعاف والحماية المدنية والشرطة المشغلة لمنبهاتها لها أولوية مطلقة: انحز يميناً وخفّض السرعة فوراً.", Severity.MAJOR)
                    }
                }
            }
        }
    }


    private fun checkFeatures(dt: Float) {
        for (f in track.features) {
            if (f.id in doneFeatures) continue
            val d = f.z - z

            // coaching hints (learning mode always, others once on approach)
            if (d in 0f..70f && f.id !in coachedFeatures && f.coachAr.isNotBlank() &&
                (mode == SimMode.LEARNING || mode == SimMode.FREE_DRIVE || mode == SimMode.PARKING || mode == SimMode.ROUNDABOUTS || mode == SimMode.INTERSECTIONS || mode == SimMode.HIGHWAY)) {
                coachedFeatures += f.id
                coach(f.coachAr)
            }
            // track indicator usage on approach
            if (f.requiredIndicator != 0 && d in 0f..60f && input.indicator == f.requiredIndicator) indicatorSeen[f.id] = true
            // minimum speed on approach to stop lines
            if (d in -1f..15f) minSpeedNearLine[f.id] = min(minSpeedNearLine[f.id] ?: 999f, abs(speedKmh))

            when (f.type) {
                FeatureType.CHECKPOINT_QUESTION -> if (d <= 0f) {
                    doneFeatures += f.id
                    // the simulation freezes (see update) while the learner answers
                    if (mode == SimMode.LEARNING) pendingQuestion = f
                }
                FeatureType.STOP_SIGN -> if (d <= 0f) {
                    doneFeatures += f.id
                    val minS = minSpeedNearLine[f.id] ?: 999f
                    if (minS > 1.5f) violation("STOP_RUN", "عدم احترام إشارة قف",
                        "إشارة «قف» تُلزم بالتوقف التام (0 كم/سا) عند الخط الأبيض حتى لو بدا الطريق خالياً، ثم المرور بعد إعطاء الأولوية للجميع.", Severity.CRITICAL)
                    else reward("STOP_OK", "توقف تام صحيح عند إشارة قف")
                    checkPriorityConflict(f, mustYield = true)
                    checkTurnIndicator(f)
                }
                FeatureType.YIELD_SIGN, FeatureType.ROUNDABOUT_ENTRY, FeatureType.RIGHT_PRIORITY_JUNCTION -> if (d <= 0f) {
                    doneFeatures += f.id
                    val mustYield = f.type != FeatureType.RIGHT_PRIORITY_JUNCTION || f.crossTraffic > 0
                    val ok = checkPriorityConflict(f, mustYield)
                    if (ok && f.crossTraffic != 0) reward("YIELD_OK", when (f.type) {
                        FeatureType.ROUNDABOUT_ENTRY -> "أعطيت الأولوية للمركبة داخل الدوار"
                        FeatureType.RIGHT_PRIORITY_JUNCTION -> "احترمت الأولوية لليمين"
                        else -> "احترمت إشارة أترك المرور"
                    })
                    checkTurnIndicator(f)
                }
                FeatureType.PRIORITY_ROAD_JUNCTION -> if (d <= 0f) {
                    doneFeatures += f.id
                    reward("PRIORITY_OK", "عبرت التقاطع ذا الأولوية بحذر")
                }
                FeatureType.TRAFFIC_LIGHT -> {
                    val st = track.light(f.lightId)?.state()
                    if (d <= 0f) {
                        doneFeatures += f.id
                        if (st == TrafficLightController.State.RED) violation("RED_LIGHT", "تجاوز الضوء الأحمر",
                            "الضوء الأحمر الثابت أمر مطلق بالتوقف قبل خط التوقف. تجاوزه مخالفة من الدرجة الرابعة تعرّض لسحب الرخصة.", Severity.CRITICAL)
                        else if ((minSpeedNearLine[f.id] ?: 99f) < 2f || st == TrafficLightController.State.GREEN) reward("LIGHT_OK", "احترمت الإشارة الضوئية")
                        checkTurnIndicator(f)
                        checkPedestrianAt(f)
                    }
                }
                FeatureType.CROSSWALK -> if (d <= 0f) {
                    doneFeatures += f.id
                    checkPedestrianAt(f)
                }
                FeatureType.ROUNDABOUT_EXIT -> if (d <= 0f) {
                    doneFeatures += f.id
                    checkTurnIndicator(f)
                }
                FeatureType.ROADWORKS -> if (d <= 0f && -d < f.length) {
                    if (speedKmh > 45f && f.id !in warnedFeatures) {
                        warnedFeatures += f.id
                        violation("ROADWORKS_SPEED", "سرعة مفرطة في منطقة الأشغال", "التشوير المؤقت الأصفر يعلو التشوير الدائم: لا تتجاوز 40 كم/سا لحماية العمال.", Severity.MAJOR)
                    }
                } else if (-d >= f.length) {
                    doneFeatures += f.id
                    if (f.id !in warnedFeatures) reward("ROADWORKS_OK", "اجتزت منطقة الأشغال بسرعة مناسبة")
                }
                FeatureType.HIGHWAY_MERGE -> if (-d >= f.length) {
                    doneFeatures += f.id
                    val p = segment.profile
                    if (x > p.rightEdge + 0.3f) violation("MERGE_FAIL", "عدم الاندماج في الطريق السيار", "يجب مغادرة مسلك التسارع قبل نهايته بعد بلوغ سرعة مناسبة وإعطاء الأولوية.", Severity.MAJOR)
                    else if (indicatorSeen[f.id] == true || time - lastIndicatorTime < 20f) reward("MERGE_OK", "اندماج صحيح في الطريق السيار")
                    else violation("NO_INDICATOR", "الاندماج دون غمّاز", "شغّل الغمّاز الأيسر قبل الاندماج من مسلك التسارع.", Severity.MINOR)
                }
                FeatureType.POLICE_STOP -> if (d <= 0f) {
                    doneFeatures += f.id
                    if (speedKmh > 45f) violation("POLICE_SPEED", "عدم الامتثال لحاجز المراقبة", "يجب تخفيض السرعة عند حواجز المراقبة والامتثال لأوامر أعوان المرور فهي تعلو كل الإشارات.", Severity.MAJOR)
                    else reward("POLICE_OK", "مرور آمن بحاجز المراقبة")
                }
                FeatureType.PARKING_BAY -> checkParking(f, dt)
                FeatureType.FINISH -> if (d <= 0f) {
                    doneFeatures += f.id
                    if (track.features.none { it.type == FeatureType.PARKING_BAY }) finish()
                }
                else -> if (d <= 0f) doneFeatures += f.id
            }
        }
    }

    private fun checkTurnIndicator(f: Feature) {
        if (f.requiredIndicator == 0) return
        if (indicatorSeen[f.id] == true) reward("INDICATOR_OK", "استعملت الغمّاز في الوقت المناسب")
        else violation("NO_INDICATOR", if (f.requiredIndicator > 0) "عدم تشغيل الغمّاز الأيمن" else "عدم تشغيل الغمّاز الأيسر",
            "يجب الإعلان عن تغيير الاتجاه بإشارة الغمّاز قبل المناورة بمسافة كافية (حوالي 30 متراً).", Severity.MINOR)
    }

    /** Returns true if no priority rule was broken. */
    private fun checkPriorityConflict(f: Feature, mustYield: Boolean): Boolean {
        if (!mustYield) return true
        val cross = vehicles.firstOrNull { it.featureId == f.id && it.dir == 0 } ?: return true
        val p = track.segmentAt(f.z).profile
        val dirX = sign(cross.targetX - cross.x)
        // the crossing vehicle still has to pass in front of the player
        val notYetPassed = if (dirX < 0) cross.x > x - 2f else cross.x < x + 2f
        val close = abs(cross.x - x) < 22f
        return if (notYetPassed && close && cross.active) {
            violation("PRIORITY", "عدم إعطاء الأولوية",
                when (f.type) {
                    FeatureType.ROUNDABOUT_ENTRY -> "عند مدخل الدوار المزود بإشارة أترك المرور، الأولوية للمركبات التي تسير داخل الحلقة القادمة من اليسار."
                    FeatureType.RIGHT_PRIORITY_JUNCTION -> "في التقاطع بدون إشارات أو بإشارة الأولوية لليمين، تمر المركبة القادمة من اليمين أولاً."
                    FeatureType.STOP_SIGN -> "بعد التوقف عند إشارة قف يجب ترك الأولوية لكل المركبات السائرة في الطريق المتقاطع."
                    else -> "إشارة أترك المرور تُلزم بإفساح الطريق للمركبات القادمة في الطريق المتقاطع."
                }, Severity.CRITICAL)
            false
        } else true
    }

    private fun checkPedestrianAt(f: Feature) {
        val ped = pedestrians.firstOrNull { it.featureId == f.id } ?: return
        val p = track.segmentAt(f.z).profile
        val onRoad = ped.walking && ped.x < p.rightEdge + 0.5f && ped.x > p.leftEdge - 0.5f
        if (onRoad) violation("PEDESTRIAN", "عدم إعطاء الأولوية للراجل",
            "الراجل الذي شرع في عبور ممر الراجلين له الأولوية المطلقة؛ توقف قبل الممر حتى يكمل عبوره.", Severity.CRITICAL)
        else if (ped.done || ped.walking) reward("PEDESTRIAN_OK", "تركت الراجل يعبر بأمان")
    }

    private fun checkParking(f: Feature, dt: Float) {
        val bayStart = f.z
        val bayEnd = f.z + f.length
        val p = track.segmentAt(f.z).profile
        val inZ = z > bayStart + 1.5f && z < bayEnd - 1.5f
        val inX = x > p.rightEdge + 0.5f && x < p.rightEdge + 2.3f
        if (f.requiredIndicator != 0 && z in (bayStart - 50f)..bayEnd && input.indicator == 1) indicatorSeen[f.id] = true
        if (inZ && inX && abs(speed) < 0.2f) {
            if (input.handbrake && (input.gear == Gear.P || input.gear == Gear.N)) {
                parkTimer += dt
                if (parkTimer > 0.6f && f.id !in doneFeatures) {
                    doneFeatures += f.id
                    parkedOk = true
                    val centre = (bayStart + bayEnd) / 2f
                    val precision = 1f - (abs(z - centre) / (f.length / 2f)).coerceIn(0f, 1f)
                    reward("PARK_OK", "ركن ناجح داخل المكان المخصص (دقة ${(precision * 100).toInt()}%)")
                    if (indicatorSeen[f.id] != true) violation("NO_INDICATOR", "الركن دون غمّاز", "قبل التوقف والاصطفاف يجب تشغيل الغمّاز الأيمن لإعلام من خلفك.", Severity.MINOR)
                    finish()
                }
            } else if (f.id !in coachedFeatures2) {
                coachedFeatures2 += f.id
                coach("أحسنت التموضع! الآن شدّ فرامل اليد وضع ناقل السرعة على P لتأمين المركبة.")
            }
        } else parkTimer = 0f
        if (z > bayEnd + 25f && f.id !in doneFeatures) {
            doneFeatures += f.id
            violation("PARK_MISSED", "فشل مناورة الركن", "تجاوزت المكان المخصص. خفّض السرعة مبكراً، شغّل الغمّاز الأيمن وادخل المكان بزاوية خفيفة.", Severity.MAJOR)
            if (mode == SimMode.PARKING || mode == SimMode.LEARNING || mode == SimMode.FINAL_CHALLENGE) finish()
        }
    }


    private fun checkCollisions() {
        if (crashed) return
        for (v in vehicles) {
            if (!v.active) continue
            val dz = abs(v.z - z)
            val dx = abs(v.x - x)
            val hit = if (v.dir == 0) dz < 3.2f && dx < 3.0f else dz < 4.3f && dx < 1.85f
            if (hit) {
                v.speed = 0f
                registerCrash("اصطدام بمركبة", if (v.dir == 0)
                    "دخلت التقاطع دون التأكد من خلوه واحترام الأولوية. توقف وانظر يميناً ويساراً قبل العبور."
                else "اصطدمت بمركبة أخرى. احترم مسافة الأمان وراقب المرايا والزاوية الميتة قبل تغيير المسلك.")
                return
            }
        }
        for (p in pedestrians) {
            if (p.walking && abs(p.z - z) < 2.6f && abs(p.x - x) < 1.4f && abs(speed) > 1f) {
                p.walking = false; p.done = true
                registerCrash("صدم راجل", "حادث خطير: يجب دائماً التمهل قرب ممرات الراجلين والتوقف التام عند شروع الراجل في العبور.")
                return
            }
        }
    }

    private fun registerCrash(title: String, explanation: String) {
        if (crashed) return
        crashed = true
        crashTimer = 2.2f
        speed = 0f
        lateralVel = 0f
        violation("COLLISION", title, explanation, Severity.CRITICAL)
        // move the player back into the lane after the crash
        x = segment.profile.rightLaneCenter
    }

    // =====================================================================================
    // EVENTS / API
    // =====================================================================================
    private fun violation(code: String, title: String, expl: String, sev: Severity) {
        val e = SimEvent(code, title, expl, sev, false, time)
        events += e
        score = max(0, score - sev.penalty)
        latestEvent = e
        latestEventAge = 0f
        if (mode.strict && sev == Severity.CRITICAL && mode == SimMode.FINAL_CHALLENGE) {
            failed = true
        }
    }

    private fun reward(code: String, title: String) {
        val e = SimEvent(code, title, "", Severity.INFO, true, time)
        events += e
        rulesPassed++
        latestEvent = e
        latestEventAge = 0f
    }

    fun coach(msg: String) {
        coachMessage = msg
        coachTimer = 7f
    }

    /** Called by the UI after the learning-mode question has been answered. */
    fun answerQuestion(correct: Boolean) {
        if (correct) { score += 10; rulesPassed++ } else score = max(0, score - 5)
        pendingQuestion = null
    }

    fun pressHorn() { input.horn = true }

    fun finish() {
        if (finished) return
        finished = true
        if (mode.strict && (criticalCount > 0 || score < 70)) failed = true
    }

    /** Distance to the next feature of interest and its short Arabic label for the HUD. */
    fun nextFeatureHint(): Pair<String, Float>? {
        val f = track.features.firstOrNull { it.id !in doneFeatures && it.z > z && it.type != FeatureType.CHECKPOINT_QUESTION && it.type != FeatureType.OVERTAKE_ZONE } ?: return null
        val label = when (f.type) {
            FeatureType.STOP_SIGN -> "قف"
            FeatureType.YIELD_SIGN -> "أترك المرور"
            FeatureType.TRAFFIC_LIGHT -> "إشارة ضوئية"
            FeatureType.CROSSWALK -> "ممر راجلين"
            FeatureType.RIGHT_PRIORITY_JUNCTION -> "أولوية لليمين"
            FeatureType.PRIORITY_ROAD_JUNCTION -> "تقاطع ذو أولوية"
            FeatureType.ROUNDABOUT_ENTRY -> "دوار"
            FeatureType.ROUNDABOUT_EXIT -> "مخرج الدوار"
            FeatureType.PARKING_BAY -> "مكان الركن"
            FeatureType.ROADWORKS -> "أشغال"
            FeatureType.HIGHWAY_MERGE -> "مسلك التسارع"
            FeatureType.POLICE_STOP -> "حاجز مراقبة"
            FeatureType.FINISH -> "خط الوصول"
            else -> return null
        }
        return label to (f.z - z)
    }

    val progress: Float get() = if (track.looped) 0f else (z / track.length).coerceIn(0f, 1f)

    companion object {
        fun approach(cur: Float, target: Float, step: Float): Float =
            if (cur < target) min(target, cur + step) else max(target, cur - step)
    }
}
