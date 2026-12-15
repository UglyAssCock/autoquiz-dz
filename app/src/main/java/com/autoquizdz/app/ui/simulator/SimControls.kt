package com.autoquizdz.app.ui.simulator

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autoquizdz.app.simulator.Gear
import kotlin.math.atan2

/** Shared colours for the simulator controls. */
internal object CtlColors {
    val Panel = Color(0xE0101826)
    val PanelBorder = Color(0x33FFFFFF)
    val Accent = Color(0xFF3B82F6)
    val Amber = Color(0xFFFFB020)
    val Green = Color(0xFF22C55E)
    val Red = Color(0xFFEF4444)
    val Text = Color(0xFFE6EDF7)
    val Muted = Color(0xFF8A97AB)
}

/** Maximum rotation of the steering wheel in degrees (lock to lock = 2 × this). */
const val WHEEL_LOCK_DEG = 270f

/**
 * A steering wheel the driver rotates with one finger. Rotation is tracked by the change in
 * angle of the finger around the wheel centre, so the wheel turns exactly with the gesture.
 * [angle] is supplied by the caller (it also self-centres in the frame loop when released).
 */
@Composable
fun SteeringWheelControl(
    angle: Float,
    onAngleChange: (Float) -> Unit,
    onHeldChange: (Boolean) -> Unit,
    onHorn: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var held by remember { mutableStateOf(false) }
    var honking by remember { mutableStateOf(false) }
    Canvas(
        modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val c = Offset(size.width / 2f, size.height / 2f)
                    if ((down.position - c).getDistance() < size.width * 0.17f) {
                        // pressing the airbag hub sounds the horn, as in a real car
                        honking = true; onHorn(true)
                        do { val ev = awaitPointerEvent(); ev.changes.forEach { it.consume() } } while (ev.changes.any { it.pressed })
                        honking = false; onHorn(false)
                        return@awaitEachGesture
                    }
                    held = true; onHeldChange(true)
                    var prev = Math.toDegrees(atan2((down.position.y - c.y).toDouble(), (down.position.x - c.x).toDouble())).toFloat()
                    var acc = angle
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        val a = Math.toDegrees(atan2((ch.position.y - c.y).toDouble(), (ch.position.x - c.x).toDouble())).toFloat()
                        var d = a - prev
                        if (d > 180f) d -= 360f
                        if (d < -180f) d += 360f
                        // near the hub the angle is unstable: fall back to horizontal drag
                        val r = (ch.position - c).getDistance()
                        if (r < size.width * 0.15f) d = ch.positionChange().x * 0.6f
                        prev = a
                        acc = (acc + d).coerceIn(-WHEEL_LOCK_DEG, WHEEL_LOCK_DEG)
                        onAngleChange(acc)
                        ch.consume()
                    }
                    held = false; onHeldChange(false)
                }
            }
    ) {
        drawSteeringWheel(angle, held, honking)
    }
}

/**
 * A press-and-hold pedal. The pedal visibly depresses while pressed. Multi-touch friendly: each
 * pedal tracks its own pointer so the driver can steer and accelerate at the same time.
 */
@Composable
fun PedalControl(
    label: String,
    accelerator: Boolean,
    onPressedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pressed by remember { mutableStateOf(false) }
    val depth by animateFloatAsState(if (pressed) 1f else 0f, tween(90), label = "pedal")
    val haptic = LocalHapticFeedback.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        pressed = true; onPressedChange(true)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        do {
                            val ev = awaitPointerEvent()
                            ev.changes.forEach { it.consume() }
                        } while (ev.changes.any { it.pressed })
                        pressed = false; onPressedChange(false)
                    }
                }
        ) { drawPedal(accelerator, depth) }
        Text(label, color = if (pressed) Color.White else CtlColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

private fun DrawScope.drawPedal(accelerator: Boolean, depth: Float) {
    val w = size.width
    val h = size.height
    val inset = depth * 0.06f
    val pw = w * (0.86f - inset)
    val ph = h * (0.94f - inset * 1.5f)
    val l = (w - pw) / 2f
    val t = (h - ph) / 2f + depth * h * 0.03f
    // shadow
    drawRoundRect(Color.Black.copy(alpha = 0.45f - depth * 0.25f), Offset(l + 3f, t + 8f - depth * 5f), Size(pw, ph), CornerRadius(w * 0.18f))
    val top = if (accelerator) Color(0xFF3C4450) else Color(0xFF474F5B)
    val bottom = if (accelerator) Color(0xFF1C2128) else Color(0xFF22272E)
    drawRoundRect(Brush.verticalGradient(listOf(lerpColor(top, Color(0xFF2A3038), depth), bottom), t, t + ph), Offset(l, t), Size(pw, ph), CornerRadius(w * 0.18f))
    // rubber ribs
    val ribs = if (accelerator) 9 else 6
    for (k in 1 until ribs) {
        val y = t + ph * k / ribs
        drawLine(Color.Black.copy(alpha = 0.55f), Offset(l + pw * 0.16f, y), Offset(l + pw * 0.84f, y), strokeWidth = ph * 0.03f, cap = StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.06f), Offset(l + pw * 0.16f, y + ph * 0.02f), Offset(l + pw * 0.84f, y + ph * 0.02f), strokeWidth = 1f)
    }
    drawRoundRect(if (depth > 0.5f) (if (accelerator) CtlColors.Green else CtlColors.Red) else Color.White.copy(alpha = 0.12f),
        Offset(l, t), Size(pw, ph), CornerRadius(w * 0.18f), style = Stroke(2.5f))
}

private fun lerpColor(a: Color, b: Color, t: Float) = Color(
    a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, a.alpha + (b.alpha - a.alpha) * t,
)

/** Vertical automatic-gearbox selector (P R N D). Tap a position or drag the knob along the gate. */
@Composable
fun GearSelectorControl(gear: Gear, onGear: (Gear) -> Unit, modifier: Modifier = Modifier) {
    val gears = Gear.entries
    val haptic = LocalHapticFeedback.current
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CtlColors.Panel)
            .border(1.dp, CtlColors.PanelBorder, RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    fun pick(y: Float) {
                        val idx = ((y / size.height) * gears.size).toInt().coerceIn(0, gears.lastIndex)
                        if (gears[idx] != gear) { onGear(gears[idx]); haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                    }
                    pick(down.position.y)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull() ?: break
                        if (!ch.pressed) break
                        pick(ch.position.y); ch.consume()
                    }
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val slot = size.height / gears.size
            // gate
            drawRoundRect(Color.Black.copy(alpha = 0.6f), Offset(size.width * 0.62f, slot * 0.4f), Size(size.width * 0.09f, size.height - slot * 0.8f), CornerRadius(8f))
            val idx = gears.indexOf(gear)
            val ky = slot * (idx + 0.5f)
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF59616D), Color(0xFF262B33)), ky - slot * 0.36f, ky + slot * 0.36f),
                Offset(size.width * 0.5f, ky - slot * 0.36f), Size(size.width * 0.33f, slot * 0.72f), CornerRadius(10f))
            drawRoundRect(CtlColors.Accent, Offset(size.width * 0.5f, ky - slot * 0.36f), Size(size.width * 0.33f, slot * 0.72f), CornerRadius(10f), style = Stroke(2f))
        }
        Column(Modifier.fillMaxSize().padding(start = 6.dp), verticalArrangement = Arrangement.SpaceEvenly) {
            gears.forEach { g ->
                Text(
                    g.label,
                    color = if (g == gear) (if (g == Gear.D) CtlColors.Green else if (g == Gear.R) CtlColors.Amber else Color.White) else CtlColors.Muted,
                    fontWeight = if (g == gear) FontWeight.Black else FontWeight.Medium,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

/** Handbrake lever: tap to pull up / release. The lever angle animates. */
@Composable
fun HandbrakeControl(engaged: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val angle by animateFloatAsState(if (engaged) 1f else 0f, tween(220), label = "hb")
    val haptic = LocalHapticFeedback.current
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CtlColors.Panel)
            .border(1.dp, if (engaged) CtlColors.Red.copy(alpha = 0.7f) else CtlColors.PanelBorder, RoundedCornerShape(14.dp))
            .pointerInput(engaged) {
                awaitEachGesture {
                    awaitFirstDown(); haptic.performHapticFeedback(HapticFeedbackType.LongPress); onToggle()
                }
            }
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val pivot = Offset(size.width * 0.5f, size.height * 0.92f)
            val len = size.height * 0.8f
            val a = Math.toRadians((-90.0 + 35.0 * (1 - angle)))
            val tip = Offset(pivot.x + (len * kotlin.math.cos(a)).toFloat() * 0.55f, pivot.y + (len * kotlin.math.sin(a)).toFloat())
            drawLine(Color(0xFF2A3038), pivot, tip, strokeWidth = size.width * 0.2f, cap = StrokeCap.Round)
            drawLine(Color(0xFF5A626E), pivot, tip, strokeWidth = size.width * 0.07f, cap = StrokeCap.Round)
            drawCircle(if (engaged) CtlColors.Red else Color(0xFF6B7380), size.width * 0.12f, tip)
            drawCircle(Color(0xFF15181C), size.width * 0.16f, pivot)
        }
        Text(if (engaged) "مشدودة" else "محرّرة", color = if (engaged) CtlColors.Red else CtlColors.Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

/** A compact toggle used for the dashboard switches (lights, hazard, wipers, engine, belt...). */
@Composable
fun DashToggle(
    label: String,
    icon: ImageVector?,
    active: Boolean,
    activeColor: Color = CtlColors.Accent,
    modifier: Modifier = Modifier,
    width: Dp = 46.dp,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Column(
        modifier
            .width(width)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) activeColor.copy(alpha = 0.22f) else CtlColors.Panel)
            .border(1.dp, if (active) activeColor else CtlColors.PanelBorder, RoundedCornerShape(12.dp))
            .pointerInput(onClick) {
                awaitEachGesture { awaitFirstDown(); haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() }
            }
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (icon != null) Icon(icon, contentDescription = label, tint = if (active) activeColor else CtlColors.Muted, modifier = Modifier.size(16.dp))
        Text(label, color = if (active) Color.White else CtlColors.Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, lineHeight = 9.sp)
    }
}

/** Momentary button (horn): active only while held. */
@Composable
fun HoldButton(label: String, icon: ImageVector, onPressedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    var pressed by remember { mutableStateOf(false) }
    Column(
        modifier
            .clip(CircleShape)
            .background(if (pressed) CtlColors.Amber.copy(alpha = 0.3f) else CtlColors.Panel)
            .border(1.dp, if (pressed) CtlColors.Amber else CtlColors.PanelBorder, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(); pressed = true; onPressedChange(true)
                    do { val ev = awaitPointerEvent(); ev.changes.forEach { it.consume() } } while (ev.changes.any { it.pressed })
                    pressed = false; onPressedChange(false)
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = if (pressed) CtlColors.Amber else CtlColors.Text, modifier = Modifier.size(20.dp))
        Text(label, color = CtlColors.Muted, fontSize = 8.sp)
    }
}

/** Indicator stalk: left / right arrows that blink in sync with the engine's flasher. */
@Composable
fun IndicatorStalk(indicator: Int, hazard: Boolean, blinkOn: Boolean, onIndicator: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(-1, 1).forEach { dir ->
            val on = (indicator == dir || hazard)
            val lit = on && blinkOn
            Box(
                Modifier
                    .size(width = 52.dp, height = 40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) CtlColors.Green.copy(alpha = if (lit) 0.35f else 0.15f) else CtlColors.Panel)
                    .border(1.dp, if (on) CtlColors.Green else CtlColors.PanelBorder, RoundedCornerShape(12.dp))
                    .pointerInput(indicator) {
                        awaitEachGesture { awaitFirstDown(); onIndicator(if (indicator == dir) 0 else dir) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (dir < 0) Icons.AutoMirrored.Filled.ArrowBack else Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = if (dir < 0) "غمّاز اليسار" else "غمّاز اليمين",
                    tint = if (lit) CtlColors.Green else if (on) CtlColors.Green.copy(alpha = 0.55f) else CtlColors.Muted,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/** Small progress bar used in the HUD. */
@Composable
fun HudProgress(progress: Float, modifier: Modifier = Modifier) {
    val p by animateFloatAsState(progress, tween(300), label = "progress")
    Box(modifier.height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.15f))) {
        Box(Modifier.fillMaxWidth(p.coerceIn(0f, 1f)).height(5.dp).background(Brush.horizontalGradient(listOf(CtlColors.Accent, CtlColors.Green))))
    }
}
