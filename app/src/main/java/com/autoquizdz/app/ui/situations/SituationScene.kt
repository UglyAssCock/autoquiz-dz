package com.autoquizdz.app.ui.situations

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.autoquizdz.app.ui.graphics.TopVehicleKind
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/*
 * Data model of an interactive top-down traffic situation.
 *
 * All coordinates are logical units in a 100 × 72 board (x to the right, y downwards). Traffic
 * drives on the right: on a vertical two-way road centred on x = 50 the north-bound lane is at
 * x = 53.5 and the south-bound lane at x = 46.5; on a horizontal road centred on y = 36 the
 * east-bound lane is at y = 39.5 and the west-bound lane at y = 32.5.
 */

const val BOARD_W = 100f
const val BOARD_H = 72f

/** Board geometry families. */
enum class SceneLayout {
    CROSS,          // 4-arm junction, urban
    TEE,            // main road horizontal, minor road from the bottom
    TEE_SIDE,       // through road vertical, branch to the east
    ROUNDABOUT,     // 4-arm roundabout
    STRAIGHT,       // vertical two-way road
    STRAIGHT_RURAL, // vertical two-way rural road
    ONE_WAY,        // vertical one-way road (2 lanes northbound) meeting a cross street at the top
    BRIDGE,         // single-lane bridge over a river
    MOUNTAIN,       // narrow mountain road, rock wall and cliff
    HIGHWAY_MERGE,  // motorway with an acceleration lane
    HIGHWAY_EXIT,   // motorway with a deceleration lane
    PRIVATE_EXIT,   // horizontal road with a private driveway
}

enum class CentreLine { DASHED, SOLID, MIXED_DASHED_RIGHT, NONE }
enum class LightState { RED, YELLOW, GREEN, YELLOW_BLINK }
enum class ApproachMark { NONE, STOP_LINE, YIELD_LINE, CROSSWALK, STOP_AND_CROSSWALK, LIGHT_LINE }

/** Polyline path with arc-length parameterisation. */
class ScenePath(val points: List<Offset>) {
    private val cum = FloatArray(points.size)
    val length: Float

    init {
        var acc = 0f
        for (i in 1 until points.size) { acc += (points[i] - points[i - 1]).getDistance(); cum[i] = acc }
        length = acc
    }

    /** Position and heading (degrees, 0 = up/north, clockwise) at fraction [f] of the length. */
    fun at(f: Float): Pair<Offset, Float> {
        if (points.size < 2) return points.first() to 0f
        val d = (f.coerceIn(0f, 1f)) * length
        var i = 1
        while (i < points.size - 1 && cum[i] < d) i++
        val a = points[i - 1]; val b = points[i]
        val seg = (cum[i] - cum[i - 1]).coerceAtLeast(1e-4f)
        val t = ((d - cum[i - 1]) / seg).coerceIn(0f, 1f)
        val p = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
        val heading = Math.toDegrees(atan2((b.x - a.x).toDouble(), (-(b.y - a.y)).toDouble())).toFloat()
        return p to heading
    }

    /** Fraction of the path closest to [p] (used to place vehicles at a waiting point). */
    fun fractionNear(p: Offset): Float {
        var best = 0f; var bestD = Float.MAX_VALUE
        for (k in 0..200) {
            val f = k / 200f
            val d = (at(f).first - p).getDistance()
            if (d < bestD) { bestD = d; best = f }
        }
        return best
    }
}

/** Small builder for vehicle paths. */
class PathBuilder(x: Float, y: Float) {
    private val pts = mutableListOf(Offset(x, y))
    private val last get() = pts.last()
    fun line(x: Float, y: Float) = apply { pts += Offset(x, y) }
    fun quad(cx: Float, cy: Float, x: Float, y: Float) = apply {
        val p0 = last
        for (k in 1..14) {
            val t = k / 14f
            val u = 1 - t
            pts += Offset(u * u * p0.x + 2 * u * t * cx + t * t * x, u * u * p0.y + 2 * u * t * cy + t * t * y)
        }
    }
    /** Arc around [c] of radius [r] from angle [from] to [to] (degrees, screen space: 0 = east, 90 = south). */
    fun arc(c: Offset, r: Float, from: Float, to: Float) = apply {
        val steps = (kotlin.math.abs(to - from) / 6f).toInt().coerceAtLeast(4)
        for (k in 0..steps) {
            val a = Math.toRadians((from + (to - from) * k / steps).toDouble())
            pts += Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
        }
    }
    fun build() = ScenePath(pts.toList())
}

fun path(x: Float, y: Float, block: PathBuilder.() -> Unit) = PathBuilder(x, y).apply(block).build()

/**
 * A vehicle in the scene.
 * [order] is the animation step in which it moves (0 = first); -1 means it never moves.
 * Vehicles with the same order move together. [wait] is where it sits before moving.
 */
data class SceneVehicle(
    val id: String,
    val label: String,
    val color: Color,
    val path: ScenePath,
    val wait: Float,
    val order: Int,
    val intentAr: String,
    val kind: TopVehicleKind = TopVehicleKind.CAR,
    val isPlayer: Boolean = false,
    val indicator: Int = 0,
    val end: Float = 1f,
    val siren: Boolean = false,
    val wheelsToKerb: Boolean = false,
)

data class ScenePedestrian(val path: ScenePath, val wait: Float, val order: Int)
data class SceneSign(val code: String, val pos: Offset, val size: Float = 8f)
data class SceneLight(val pos: Offset, val state: LightState)
data class SceneOfficer(val pos: Offset, val armUp: Boolean)

data class SituationScene(
    val layout: SceneLayout,
    val typeAr: String,
    val vehicles: List<SceneVehicle>,
    val signs: List<SceneSign> = emptyList(),
    val lights: List<SceneLight> = emptyList(),
    val pedestrians: List<ScenePedestrian> = emptyList(),
    val officer: SceneOfficer? = null,
    val centreLine: CentreLine = CentreLine.DASHED,
    /** Marks on each approach of a junction: south, east, north, west. */
    val marks: Map<Char, ApproachMark> = emptyMap(),
    val fog: Boolean = false,
    val roadworks: Boolean = false,
    val parkedQueueNorth: Boolean = false,
    val slopeDown: Boolean = false,
    /** Correct passing order as groups of vehicle ids (empty = no priority exercise). */
    val priorityOrder: List<Set<String>> = emptyList(),
    /** One sentence per animation step explaining what happens and why. */
    val stepsAr: List<String> = emptyList(),
) {
    val stepCount: Int get() = (vehicles.maxOfOrNull { it.order } ?: -1).coerceAtLeast(pedestrians.maxOfOrNull { it.order } ?: -1) + 1
    val priorityCandidates: List<SceneVehicle> get() = vehicles.filter { v -> priorityOrder.any { v.id in it } }
}

// ----------------------------------------------------------------------------------- standard paths
internal object Lanes {
    const val N_UP = 53.5f    // north-bound lane x on a vertical road centred at 50
    const val S_DOWN = 46.5f  // south-bound lane x
    const val E_RIGHT = 39.5f // east-bound lane y on a horizontal road centred at 36
    const val W_LEFT = 32.5f  // west-bound lane y

    // straight through a 4-arm junction centred at (50, 36)
    fun southStraight() = path(N_UP, 82f) { line(N_UP, -10f) }
    fun northStraight() = path(S_DOWN, -10f) { line(S_DOWN, 82f) }
    fun eastStraight() = path(110f, W_LEFT) { line(-10f, W_LEFT) }   // coming FROM the east
    fun westStraight() = path(-10f, E_RIGHT) { line(110f, E_RIGHT) } // coming FROM the west
    fun southLeft() = path(N_UP, 82f) { line(N_UP, 46f); quad(N_UP, W_LEFT, 40f, W_LEFT); line(-10f, W_LEFT) }
    fun southRight() = path(N_UP, 82f) { line(N_UP, 46f); quad(N_UP, E_RIGHT, 62f, E_RIGHT); line(110f, E_RIGHT) }
    fun eastLeftToSouth() = path(110f, W_LEFT) { line(60f, W_LEFT); quad(S_DOWN, W_LEFT, S_DOWN, 46f); line(S_DOWN, 82f) }

    val RB_C = Offset(50f, 36f)
    const val RB_LANE = 14.5f
}

internal fun dist(a: Offset, b: Offset) = hypot(a.x - b.x, a.y - b.y)
