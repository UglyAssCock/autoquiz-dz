package com.autoquizdz.app.simulator

/**
 * Pure-Kotlin world model for the first-person driving simulator.
 *
 * The road is a sequence of fixed-length segments (pseudo-3D "segment road" technique):
 * every segment carries a curvature, an elevation, the road profile and the roadside
 * scenery. Rules-relevant "features" (stop lines, traffic lights, crosswalks, intersections,
 * roundabouts, parking bays...) are stored separately with their longitudinal position.
 *
 * Coordinates (metres):
 *  - z : distance along the road.
 *  - x : lateral offset from the road centre line. Algeria drives on the RIGHT, so the
 *        player's normal lane is at x = +LANE_W/2 on a two-way road.
 */

const val SEGMENT_LENGTH = 5f
const val LANE_W = 3.5f

enum class SceneryType { URBAN, RURAL, HIGHWAY, MOUNTAIN }
enum class TimeOfDay { DAY, NIGHT }
enum class Weather { CLEAR, RAIN, FOG }

enum class CenterLine { DASHED, SOLID, MIXED_DASHED_MY_SIDE, MIXED_SOLID_MY_SIDE, NONE }

/** Road cross-section. Two-way roads: [-laneCount*LANE_W, +laneCount*LANE_W]. Highways: one carriageway [0, lanes*LANE_W]. */
data class RoadProfile(
    val twoWay: Boolean = true,
    val lanesPerDirection: Int = 1,
) {
    val leftEdge: Float get() = if (twoWay) -lanesPerDirection * LANE_W else 0f
    val rightEdge: Float get() = lanesPerDirection * LANE_W
    /** Centre of the rightmost lane of the player's direction. */
    val rightLaneCenter: Float get() = rightEdge - LANE_W / 2f
}

enum class SpriteKind {
    TREE, PALM, OLIVE, PINE, BUSH,
    BUILDING, MOSQUE, SHOP,
    LAMP, SIGN, TRAFFIC_LIGHT, CONE, BARRIER, GUARDRAIL, ROCK, FENCE, BILLBOARD,
    PARKED_CAR, ROUNDABOUT_ISLAND, BUS_SHELTER, POLICE_OFFICER, WORKER
}

/** A static roadside object. `x` is lateral position in metres. `code` = sign visual code, or variant id. */
data class Sprite(
    val kind: SpriteKind,
    val x: Float,
    val code: String = "",
    val variant: Int = 0,
    val lightId: Int = -1,
)

class Segment(
    val index: Int,
    val curve: Float,
    var y: Float,
    val profile: RoadProfile,
    val scenery: SceneryType,
    val centerLine: CenterLine,
    val speedLimit: Int,
) {
    val z: Float get() = index * SEGMENT_LENGTH
    val sprites = ArrayList<Sprite>(4)
    /** Painted transverse markings on this segment. */
    var crosswalk = false
    var stopLine = false
    var yieldLine = false
    var junction = false        // side road opening (no kerb, cross road drawn)
    var parkingBay = false
    var gravelShoulder = false
}

enum class FeatureType {
    STOP_SIGN, YIELD_SIGN, TRAFFIC_LIGHT, CROSSWALK, RIGHT_PRIORITY_JUNCTION, PRIORITY_ROAD_JUNCTION,
    ROUNDABOUT_ENTRY, ROUNDABOUT_EXIT, PARKING_BAY, ROADWORKS, EMERGENCY_VEHICLE, HIGHWAY_MERGE,
    OVERTAKE_ZONE, CHECKPOINT_QUESTION, POLICE_STOP, FINISH
}

/**
 * Rule-relevant point along the route.
 * @param z position of the stop / yield / reference line.
 * @param crossTraffic whether a vehicle approaches on the crossing road and from which side (+1 right, -1 left, 0 none).
 */
data class Feature(
    val id: Int,
    val type: FeatureType,
    val z: Float,
    val length: Float = 0f,
    val crossTraffic: Int = 0,
    val lightId: Int = -1,
    val questionIndex: Int = -1,
    val coachAr: String = "",
    /** Indicator the driver must switch on before this point (-1 left, +1 right, 0 none). */
    val requiredIndicator: Int = 0,
)

/** Signal-controlled light, cycling green -> yellow -> red. */
class TrafficLightController(
    val id: Int,
    private val greenS: Float = 7f,
    private val yellowS: Float = 3f,
    private val redS: Float = 8f,
    startOffset: Float = 0f,
) {
    var t: Float = startOffset
    val cycle get() = greenS + yellowS + redS
    enum class State { GREEN, YELLOW, RED }

    fun state(): State {
        val p = ((t % cycle) + cycle) % cycle
        return when {
            p < greenS -> State.GREEN
            p < greenS + yellowS -> State.YELLOW
            else -> State.RED
        }
    }

    /** Force the light to turn red exactly when the player is expected to arrive (teaching moments). */
    fun setPhaseRedIn(seconds: Float) {
        // red starts at greenS + yellowS
        t = greenS + yellowS - seconds
    }

    fun update(dt: Float) { t += dt }
}

class Track(
    val segments: List<Segment>,
    val features: List<Feature>,
    val lights: List<TrafficLightController>,
    val looped: Boolean,
    val titleAr: String,
) {
    val length: Float get() = segments.size * SEGMENT_LENGTH

    fun segmentAt(z: Float): Segment {
        val n = segments.size
        var i = (z / SEGMENT_LENGTH).toInt()
        i = if (looped) ((i % n) + n) % n else i.coerceIn(0, n - 1)
        return segments[i]
    }

    fun light(id: Int): TrafficLightController? = lights.firstOrNull { it.id == id }

    /** Interpolated road elevation at z. */
    fun heightAt(z: Float): Float {
        val n = segments.size
        val fi = z / SEGMENT_LENGTH
        var i = fi.toInt()
        val f = fi - i
        i = if (looped) ((i % n) + n) % n else i.coerceIn(0, n - 1)
        val a = segments[i].y
        val b = segments[if (looped) (i + 1) % n else (i + 1).coerceAtMost(n - 1)].y
        return a + (b - a) * f
    }
}
