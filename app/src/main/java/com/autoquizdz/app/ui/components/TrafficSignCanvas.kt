package com.autoquizdz.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-precision vector Canvas renderer for all 120 Algerian traffic signs across 12 categories,
 * plus overhead multi-vehicle intersection & road situation diagrams.
 */
@Composable
fun TrafficSignIllustration(
    visualCode: String,
    modifier: Modifier = Modifier.size(92.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h)
        val cx = w / 2f
        val cy = h / 2f

        val signRed = Color(0xFFD91E18)
        val signBlue = Color(0xFF0055A4)
        val signYellow = Color(0xFFFACC15)
        val signDark = Color(0xFF111827)

        when {
            // --- 1 & 8: DANGER (White triangle) & ROADWORKS (Yellow triangle) ---
            visualCode.startsWith("D_") || visualCode.startsWith("RW_") -> {
                val isWork = visualCode.startsWith("RW_")
                if (visualCode == "RW_END") {
                    drawRectPanel(cx, cy, s, Color(0xFFFDE047), signDark)
                    drawCanvasText("نهاية", cx, cy - s * 0.05f, s * 0.17f, android.graphics.Color.BLACK)
                    drawCanvasText("الأشغال", cx, cy + s * 0.16f, s * 0.16f, android.graphics.Color.BLACK)
                    drawLine(signRed, Offset(cx - s * 0.34f, cy + s * 0.32f), Offset(cx + s * 0.34f, cy - s * 0.32f), strokeWidth = s * 0.07f)
                } else {
                    drawWarningTriangle(cx, cy, s, if (isWork) signYellow else Color.White, signRed)
                    drawDangerInnerSymbol(visualCode, cx, cy + s * 0.08f, s, signDark, signRed)
                }
            }

            // --- 2: PROHIBITION (Red-bordered white circle) ---
            visualCode.startsWith("P_") -> {
                val r = s * 0.43f
                if (visualCode == "P_NO_ENTRY") {
                    drawCircle(signRed, radius = r, center = Offset(cx, cy))
                    drawCircle(Color.White, radius = r, center = Offset(cx, cy), style = Stroke(width = s * 0.03f))
                    drawRoundRect(
                        Color.White,
                        topLeft = Offset(cx - r * 0.72f, cy - r * 0.20f),
                        size = Size(r * 1.44f, r * 0.40f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                } else {
                    drawCircle(Color.White, radius = r, center = Offset(cx, cy))
                    drawCircle(signRed, radius = r * 0.88f, center = Offset(cx, cy), style = Stroke(width = s * 0.11f))
                    drawProhibitionInner(visualCode, cx, cy, s, signDark, signRed)
                }
            }

            // --- 3: MANDATORY (Blue circle with white symbols) ---
            visualCode.startsWith("M_") -> {
                val r = s * 0.43f
                drawCircle(signBlue, radius = r, center = Offset(cx, cy))
                drawCircle(Color.White, radius = r * 0.94f, center = Offset(cx, cy), style = Stroke(width = s * 0.03f))
                drawMandatoryInner(visualCode, cx, cy, s)
            }

            // --- 4: END OF PROHIBITION / OBLIGATION ---
            visualCode.startsWith("E_") -> {
                val r = s * 0.43f
                if (visualCode == "E_MIN_SPEED_30" || visualCode == "E_LIGHTS_OFF") {
                    drawCircle(signBlue, radius = r, center = Offset(cx, cy))
                    val label = if (visualCode == "E_MIN_SPEED_30") "30" else "☀"
                    drawCanvasText(label, cx, cy + s * 0.10f, s * 0.30f, android.graphics.Color.WHITE)
                    drawLine(
                        signRed,
                        Offset(cx - r * 0.72f, cy + r * 0.72f),
                        Offset(cx + r * 0.72f, cy - r * 0.72f),
                        strokeWidth = s * 0.09f
                    )
                } else {
                    drawCircle(Color.White, radius = r, center = Offset(cx, cy))
                    drawCircle(Color(0xFF374151), radius = r * 0.94f, center = Offset(cx, cy), style = Stroke(width = s * 0.04f))
                    val txt = when (visualCode) {
                        "E_SPEED_50" -> "50"
                        "E_SPEED_80" -> "80"
                        "E_NO_OVERTAKE" -> "AA"
                        "E_NO_OVERTAKE_TRUCK" -> "🚚"
                        "E_NO_HORN" -> "📯"
                        else -> ""
                    }
                    if (txt.isNotEmpty()) {
                        drawCanvasText(txt, cx, cy + s * 0.10f, s * 0.28f, android.graphics.Color.GRAY)
                    }
                    for (offset in listOf(-0.07f, -0.02f, 0.03f, 0.08f)) {
                        drawLine(
                            signDark,
                            Offset(cx - r * 0.65f + s * offset, cy + r * 0.68f + s * offset),
                            Offset(cx + r * 0.65f + s * offset, cy - r * 0.68f + s * offset),
                            strokeWidth = s * 0.022f
                        )
                    }
                }
            }

            // --- 5: GUIDANCE (Blue squares / city plates) ---
            visualCode.startsWith("G_") -> {
                if (visualCode == "G_CITY_START" || visualCode == "G_CITY_END") {
                    drawRoundRect(
                        Color.White,
                        topLeft = Offset(cx - s * 0.44f, cy - s * 0.26f),
                        size = Size(s * 0.88f, s * 0.52f),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    drawRoundRect(
                        if (visualCode == "G_CITY_START") signRed else signDark,
                        topLeft = Offset(cx - s * 0.44f, cy - s * 0.26f),
                        size = Size(s * 0.88f, s * 0.52f),
                        cornerRadius = CornerRadius(12f, 12f),
                        style = Stroke(width = s * 0.045f)
                    )
                    drawCanvasText("الجزائر", cx, cy - s * 0.02f, s * 0.17f, android.graphics.Color.BLACK)
                    drawCanvasText("ALGER", cx, cy + s * 0.16f, s * 0.13f, android.graphics.Color.DKGRAY)
                    if (visualCode == "G_CITY_END") {
                        drawLine(
                            signRed,
                            Offset(cx - s * 0.41f, cy + s * 0.23f),
                            Offset(cx + s * 0.41f, cy - s * 0.23f),
                            strokeWidth = s * 0.07f
                        )
                    }
                } else {
                    drawRectPanel(cx, cy, s, signBlue, Color.White)
                    val sym = when (visualCode) {
                        "G_PARKING" -> "P"
                        "G_HOSPITAL" -> "H"
                        "G_FUEL" -> "⛽"
                        "G_HIGHWAY_START", "G_HIGHWAY_END" -> "🛣"
                        "G_PED_CROSSING" -> "🚶"
                        "G_BUS_STOP" -> "🚌"
                        "G_SOS_PHONE" -> "SOS"
                        else -> ""
                    }
                    when (visualCode) {
                        "G_DEAD_END" -> {
                            drawLine(Color.White, Offset(cx, cy + s * 0.26f), Offset(cx, cy - s * 0.12f), strokeWidth = s * 0.11f)
                            drawLine(signRed, Offset(cx - s * 0.22f, cy - s * 0.16f), Offset(cx + s * 0.22f, cy - s * 0.16f), strokeWidth = s * 0.11f)
                        }
                        "G_ONE_WAY" -> {
                            drawArrowUp(cx, cy, s * 0.28f, Color.White)
                        }
                        else -> {
                            drawCanvasText(sym, cx, cy + s * 0.11f, s * 0.30f, android.graphics.Color.WHITE)
                            if (visualCode == "G_HIGHWAY_END") {
                                drawLine(signRed, Offset(cx - s * 0.34f, cy + s * 0.34f), Offset(cx + s * 0.34f, cy - s * 0.34f), strokeWidth = s * 0.08f)
                            }
                        }
                    }
                }
            }

            // --- 6: PRIORITY ---
            visualCode.startsWith("PR_") -> {
                drawPrioritySign(visualCode, cx, cy, s, signRed, signBlue, signYellow, signDark)
            }

            // --- 7: PARKING & STOPPING ---
            visualCode.startsWith("PK_") -> {
                val r = s * 0.42f
                if (visualCode == "PK_DISABLED" || visualCode == "PK_PAID" || visualCode == "PK_EMERGENCY_BAY") {
                    drawRectPanel(cx, cy, s, signBlue, Color.White)
                    val lbl = when (visualCode) {
                        "PK_DISABLED" -> "♿ P"
                        "PK_PAID" -> "P 🎫"
                        else -> "SOS"
                    }
                    drawCanvasText(lbl, cx, cy + s * 0.10f, s * 0.24f, android.graphics.Color.WHITE)
                } else {
                    val bg = if (visualCode == "PK_END_ZONE") Color(0xFFE5E7EB) else signBlue
                    val border = if (visualCode == "PK_END_ZONE") Color.Gray else signRed
                    drawCircle(bg, radius = r, center = Offset(cx, cy))
                    drawCircle(border, radius = r * 0.88f, center = Offset(cx, cy), style = Stroke(width = s * 0.10f))
                    drawLine(border, Offset(cx - r * 0.62f, cy - r * 0.62f), Offset(cx + r * 0.62f, cy + r * 0.62f), strokeWidth = s * 0.09f)
                    if (visualCode == "PK_NO_STOP_PARK") {
                        drawLine(border, Offset(cx + r * 0.62f, cy - r * 0.62f), Offset(cx - r * 0.62f, cy + r * 0.62f), strokeWidth = s * 0.09f)
                    }
                    val sub = when (visualCode) {
                        "PK_ALT_1_15" -> "1-15"
                        "PK_ALT_16_31" -> "16-31"
                        "PK_ZONE_NO_PARK" -> "ZONE"
                        "PK_BEFORE_AFTER" -> "↕"
                        else -> ""
                    }
                    if (sub.isNotEmpty()) {
                        drawCanvasText(sub, cx, cy + s * 0.10f, s * 0.20f, android.graphics.Color.WHITE)
                    }
                }
            }

            // --- 9: TEMPORARY ---
            visualCode.startsWith("TMP_") -> {
                drawRectPanel(cx, cy, s, signYellow, signRed)
                val lbl = when (visualCode) {
                    "TMP_DEVIATION" -> "⬅ انحراف"
                    "TMP_LIGHTS" -> "🚦"
                    "TMP_CONE" -> "▲"
                    "TMP_BARRIER" -> "▤▤"
                    "TMP_MANUAL_ALT" -> "🟢/🔴"
                    "TMP_SPEED_40" -> "40"
                    "TMP_CHEVRON" -> "❯❯❯"
                    else -> "⚠ حادث"
                }
                drawCanvasText(lbl, cx, cy + s * 0.08f, s * 0.21f, android.graphics.Color.BLACK)
            }

            // --- 10: POLICE OFFICER ---
            visualCode.startsWith("PO_") -> {
                drawPoliceOfficerSign(visualCode, cx, cy, s)
            }

            // --- 11: ROAD MARKINGS ---
            visualCode.startsWith("MK_") -> {
                drawRoadMarkingSign(visualCode, cx, cy, s)
            }

            // --- 12: TRAFFIC LIGHTS ---
            visualCode.startsWith("LT_") -> {
                drawTrafficLightSign(visualCode, cx, cy, s)
            }
        }
    }
}

private fun DrawScope.drawRectPanel(cx: Float, cy: Float, s: Float, fill: Color, border: Color) {
    val half = s * 0.40f
    drawRoundRect(
        fill,
        topLeft = Offset(cx - half, cy - half),
        size = Size(half * 2f, half * 2f),
        cornerRadius = CornerRadius(16f, 16f)
    )
    drawRoundRect(
        border,
        topLeft = Offset(cx - half * 0.92f, cy - half * 0.92f),
        size = Size(half * 1.84f, half * 1.84f),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(width = s * 0.04f)
    )
}

private fun DrawScope.drawWarningTriangle(cx: Float, cy: Float, s: Float, bg: Color, border: Color) {
    val top = Offset(cx, cy - s * 0.42f)
    val bl = Offset(cx - s * 0.45f, cy + s * 0.36f)
    val br = Offset(cx + s * 0.45f, cy + s * 0.36f)
    val path = Path().apply {
        moveTo(top.x, top.y)
        lineTo(br.x, br.y)
        lineTo(bl.x, bl.y)
        close()
    }
    drawPath(path, bg)
    drawPath(
        path,
        border,
        style = Stroke(width = s * 0.09f, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawDangerInnerSymbol(code: String, cx: Float, cy: Float, s: Float, dark: Color, red: Color) {
    when (code) {
        "D_CURVE_R" -> {
            val p = Path().apply {
                moveTo(cx - s * 0.08f, cy + s * 0.16f)
                lineTo(cx - s * 0.08f, cy)
                lineTo(cx + s * 0.14f, cy - s * 0.10f)
            }
            drawPath(p, dark, style = Stroke(width = s * 0.06f, cap = StrokeCap.Round))
        }
        "D_CURVE_L" -> {
            val p = Path().apply {
                moveTo(cx + s * 0.08f, cy + s * 0.16f)
                lineTo(cx + s * 0.08f, cy)
                lineTo(cx - s * 0.14f, cy - s * 0.10f)
            }
            drawPath(p, dark, style = Stroke(width = s * 0.06f, cap = StrokeCap.Round))
        }
        "D_STEEP_DOWN", "D_STEEP_UP" -> {
            drawCanvasText("10%", cx, cy + s * 0.06f, s * 0.19f, android.graphics.Color.BLACK)
        }
        "D_TRAFFIC_LIGHT_AHEAD" -> {
            drawCircle(red, s * 0.055f, Offset(cx, cy - s * 0.14f))
            drawCircle(Color(0xFFF59E0B), s * 0.055f, Offset(cx, cy - s * 0.01f))
            drawCircle(Color(0xFF16A34A), s * 0.055f, Offset(cx, cy + s * 0.12f))
        }
        "D_TWO_WAY" -> {
            drawLine(dark, Offset(cx - s * 0.09f, cy + s * 0.14f), Offset(cx - s * 0.09f, cy - s * 0.12f), strokeWidth = s * 0.05f)
            drawLine(dark, Offset(cx + s * 0.09f, cy - s * 0.12f), Offset(cx + s * 0.09f, cy + s * 0.14f), strokeWidth = s * 0.05f)
        }
        else -> {
            val glyph = when (code) {
                "D_DOUBLE_CURVE_R", "D_DOUBLE_CURVE_L" -> "↯"
                "D_NARROW_BOTH", "D_NARROW_R", "RW_NARROW", "RW_LANE_CLOSED" -> "||"
                "D_SLIPPERY", "RW_SLIPPERY" -> "🚗"
                "D_BUMP", "RW_BUMP" -> "⌒"
                "D_PEDESTRIAN" -> "🚶"
                "D_CHILDREN" -> "🚸"
                "D_RAIL_GUARDED" -> "🚧"
                "D_RAIL_UNGUARDED" -> "🚂"
                "RW_MEN_AT_WORK" -> "⛏"
                "RW_GRAVEL" -> "∴"
                "RW_TRUCKS" -> "🚚"
                else -> "!"
            }
            drawCanvasText(glyph, cx, cy + s * 0.10f, s * 0.24f, android.graphics.Color.BLACK)
        }
    }
}

private fun DrawScope.drawProhibitionInner(code: String, cx: Float, cy: Float, s: Float, dark: Color, red: Color) {
    val label = when (code) {
        "P_SPEED_30" -> "30"
        "P_SPEED_50" -> "50"
        "P_SPEED_80" -> "80"
        "P_SPEED_100" -> "100"
        "P_MIN_DIST_70" -> "70m"
        "P_NO_LEFT" -> "↰"
        "P_NO_RIGHT" -> "↱"
        "P_NO_UTURN" -> "↶"
        "P_NO_OVERTAKE" -> "🚗🚗"
        "P_NO_OVERTAKE_TRUCK" -> "🚚🚗"
        "P_NO_HORN" -> "📯"
        "P_NO_TRUCKS" -> "🚚"
        else -> ""
    }
    if (label.isNotEmpty()) {
        val sz = if (label.length >= 3) s * 0.22f else s * 0.30f
        drawCanvasText(label, cx, cy + s * 0.10f, sz, android.graphics.Color.BLACK)
    }
    if (code in setOf("P_NO_LEFT", "P_NO_RIGHT", "P_NO_UTURN", "P_NO_HORN", "P_NO_TRUCKS")) {
        val r = s * 0.36f
        drawLine(red, Offset(cx - r * 0.7f, cy - r * 0.7f), Offset(cx + r * 0.7f, cy + r * 0.7f), strokeWidth = s * 0.08f)
    }
}

private fun DrawScope.drawMandatoryInner(code: String, cx: Float, cy: Float, s: Float) {
    when (code) {
        "M_STRAIGHT" -> drawArrowUp(cx, cy, s * 0.26f, Color.White)
        "M_TURN_R" -> drawCanvasText("↱", cx, cy + s * 0.12f, s * 0.38f, android.graphics.Color.WHITE)
        "M_TURN_L" -> drawCanvasText("↰", cx, cy + s * 0.12f, s * 0.38f, android.graphics.Color.WHITE)
        "M_KEEP_R" -> drawCanvasText("↘", cx, cy + s * 0.12f, s * 0.36f, android.graphics.Color.WHITE)
        "M_ROUNDABOUT" -> drawCanvasText("↻", cx, cy + s * 0.12f, s * 0.40f, android.graphics.Color.WHITE)
        "M_MIN_SPEED_30" -> drawCanvasText("30", cx, cy + s * 0.11f, s * 0.31f, android.graphics.Color.WHITE)
        "M_CYCLE_LANE" -> drawCanvasText("🚲", cx, cy + s * 0.11f, s * 0.30f, android.graphics.Color.WHITE)
        "M_PEDESTRIAN_PATH" -> drawCanvasText("🚶", cx, cy + s * 0.11f, s * 0.30f, android.graphics.Color.WHITE)
        "M_SNOW_CHAINS" -> drawCanvasText("❄", cx, cy + s * 0.12f, s * 0.34f, android.graphics.Color.WHITE)
        else -> drawCanvasText("💡", cx, cy + s * 0.11f, s * 0.30f, android.graphics.Color.WHITE)
    }
}

private fun DrawScope.drawPrioritySign(
    code: String,
    cx: Float,
    cy: Float,
    s: Float,
    red: Color,
    blue: Color,
    yellow: Color,
    dark: Color,
) {
    when (code) {
        "PR_STOP" -> {
            // Regular 8-sided STOP octagon
            val r = s * 0.44f
            val path = Path()
            for (i in 0 until 8) {
                val angle = Math.toRadians((22.5 + i * 45.0))
                val px = cx + (r * cos(angle)).toFloat()
                val py = cy + (r * sin(angle)).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(path, red)
            drawPath(path, Color.White, style = Stroke(width = s * 0.04f))
            drawCanvasText("STOP", cx, cy + s * 0.09f, s * 0.23f, android.graphics.Color.WHITE)
        }
        "PR_YIELD", "PR_STOP_150M" -> {
            // Inverted triangle (point down)
            val bl = Offset(cx - s * 0.44f, cy - s * 0.34f)
            val br = Offset(cx + s * 0.44f, cy - s * 0.34f)
            val bottom = Offset(cx, cy + s * 0.40f)
            val path = Path().apply {
                moveTo(bl.x, bl.y)
                lineTo(br.x, br.y)
                lineTo(bottom.x, bottom.y)
                close()
            }
            drawPath(path, Color.White)
            drawPath(path, red, style = Stroke(width = s * 0.09f, join = StrokeJoin.Round))
            if (code == "PR_STOP_150M") {
                drawCanvasText("150m", cx, cy - s * 0.04f, s * 0.16f, android.graphics.Color.BLACK)
            }
        }
        "PR_PRIORITY_ROAD", "PR_END_PRIORITY" -> {
            rotate(45f, Offset(cx, cy)) {
                val box = s * 0.56f
                drawRoundRect(
                    Color.White,
                    topLeft = Offset(cx - box / 2f, cy - box / 2f),
                    size = Size(box, box),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    dark,
                    topLeft = Offset(cx - box / 2f, cy - box / 2f),
                    size = Size(box, box),
                    cornerRadius = CornerRadius(8f, 8f),
                    style = Stroke(width = s * 0.025f)
                )
                val inner = box * 0.66f
                drawRect(yellow, topLeft = Offset(cx - inner / 2f, cy - inner / 2f), size = Size(inner, inner))
            }
            if (code == "PR_END_PRIORITY") {
                drawLine(dark, Offset(cx - s * 0.30f, cy + s * 0.30f), Offset(cx + s * 0.30f, cy - s * 0.30f), strokeWidth = s * 0.08f)
            }
        }
        "PR_RIGHT_RULE" -> {
            drawWarningTriangle(cx, cy, s, Color.White, red)
            drawCanvasText("✖", cx, cy + s * 0.18f, s * 0.25f, android.graphics.Color.BLACK)
        }
        "PR_NEXT_ONLY" -> {
            drawWarningTriangle(cx, cy, s, Color.White, red)
            drawArrowUp(cx, cy + s * 0.09f, s * 0.20f, dark)
            drawLine(dark, Offset(cx - s * 0.14f, cy + s * 0.09f), Offset(cx + s * 0.14f, cy + s * 0.09f), strokeWidth = s * 0.045f)
        }
        "PR_YIELD_ONCOMING" -> {
            val r = s * 0.42f
            drawCircle(Color.White, r, Offset(cx, cy))
            drawCircle(red, r * 0.88f, Offset(cx, cy), style = Stroke(width = s * 0.10f))
            drawCanvasText("⬇⬆", cx, cy + s * 0.10f, s * 0.28f, android.graphics.Color.RED)
        }
        "PR_HAVE_ONCOMING" -> {
            drawRectPanel(cx, cy, s, blue, Color.White)
            drawCanvasText("⬇⬆", cx, cy + s * 0.10f, s * 0.28f, android.graphics.Color.WHITE)
        }
        else -> {
            drawWarningTriangle(cx, cy, s, Color.White, red)
            drawCanvasText("🚊", cx, cy + s * 0.18f, s * 0.24f, android.graphics.Color.BLACK)
        }
    }
}

private fun DrawScope.drawPoliceOfficerSign(code: String, cx: Float, cy: Float, s: Float) {
    drawRectPanel(cx, cy, s, Color(0xFF1E293B), Color(0xFF38BDF8))
    // Head + Police cap
    drawCircle(Color(0xFFFDE68A), s * 0.10f, Offset(cx, cy - s * 0.18f))
    drawRect(Color(0xFF0284C7), topLeft = Offset(cx - s * 0.12f, cy - s * 0.30f), size = Size(s * 0.24f, s * 0.06f))
    // Torso (reflective vest)
    drawRoundRect(
        Color(0xFF22C55E),
        topLeft = Offset(cx - s * 0.12f, cy - s * 0.06f),
        size = Size(s * 0.24f, s * 0.28f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    // Arms according to gesture
    when (code) {
        "PO_ARM_UP" -> {
            drawLine(Color.White, Offset(cx + s * 0.10f, cy - s * 0.02f), Offset(cx + s * 0.14f, cy - s * 0.32f), strokeWidth = s * 0.06f, cap = StrokeCap.Round)
        }
        "PO_FRONT_BACK" -> {
            drawLine(Color.White, Offset(cx - s * 0.32f, cy - s * 0.01f), Offset(cx + s * 0.32f, cy - s * 0.01f), strokeWidth = s * 0.06f, cap = StrokeCap.Round)
            drawCircle(Color(0xFFEF4444), s * 0.06f, Offset(cx + s * 0.28f, cy - s * 0.26f))
        }
        "PO_PROFILE" -> {
            drawLine(Color.White, Offset(cx, cy - s * 0.01f), Offset(cx + s * 0.32f, cy - s * 0.01f), strokeWidth = s * 0.06f, cap = StrokeCap.Round)
            drawCircle(Color(0xFF22C55E), s * 0.06f, Offset(cx + s * 0.28f, cy - s * 0.26f))
        }
        "PO_RED_BATON" -> {
            drawLine(Color(0xFFEF4444), Offset(cx + s * 0.12f, cy), Offset(cx + s * 0.32f, cy - s * 0.24f), strokeWidth = s * 0.065f, cap = StrokeCap.Round)
        }
        else -> {
            drawLine(Color.White, Offset(cx + s * 0.12f, cy - s * 0.02f), Offset(cx + s * 0.32f, cy + s * 0.10f), strokeWidth = s * 0.06f, cap = StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawRoadMarkingSign(code: String, cx: Float, cy: Float, s: Float) {
    val half = s * 0.42f
    drawRoundRect(
        Color(0xFF334155),
        topLeft = Offset(cx - half, cy - half),
        size = Size(half * 2f, half * 2f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    when (code) {
        "MK_SOLID_LINE" -> {
            drawLine(Color.White, Offset(cx, cy - half * 0.85f), Offset(cx, cy + half * 0.85f), strokeWidth = s * 0.07f)
        }
        "MK_DASHED_LINE" -> {
            for (y in listOf(-0.6f, -0.15f, 0.3f)) {
                drawLine(Color.White, Offset(cx, cy + half * y), Offset(cx, cy + half * (y + 0.28f)), strokeWidth = s * 0.07f)
            }
        }
        "MK_MIXED_ALLOW" -> {
            drawLine(Color.White, Offset(cx - s * 0.05f, cy - half * 0.85f), Offset(cx - s * 0.05f, cy + half * 0.85f), strokeWidth = s * 0.05f)
            for (y in listOf(-0.6f, -0.15f, 0.3f)) {
                drawLine(Color.White, Offset(cx + s * 0.05f, cy + half * y), Offset(cx + s * 0.05f, cy + half * (y + 0.28f)), strokeWidth = s * 0.05f)
            }
        }
        "MK_MIXED_FORBID" -> {
            drawLine(Color.White, Offset(cx + s * 0.05f, cy - half * 0.85f), Offset(cx + s * 0.05f, cy + half * 0.85f), strokeWidth = s * 0.05f)
            for (y in listOf(-0.6f, -0.15f, 0.3f)) {
                drawLine(Color.White, Offset(cx - s * 0.05f, cy + half * y), Offset(cx - s * 0.05f, cy + half * (y + 0.28f)), strokeWidth = s * 0.05f)
            }
        }
        "MK_STOP_LINE" -> {
            drawLine(Color.White, Offset(cx - half * 0.8f, cy), Offset(cx + half * 0.8f, cy), strokeWidth = s * 0.13f)
        }
        "MK_YIELD_LINE" -> {
            for (x in listOf(-0.65f, -0.20f, 0.25f)) {
                drawLine(Color.White, Offset(cx + half * x, cy), Offset(cx + half * (x + 0.28f), cy), strokeWidth = s * 0.11f)
            }
        }
        "MK_YELLOW_CURB" -> {
            drawLine(Color(0xFFFACC15), Offset(cx + half * 0.65f, cy - half * 0.85f), Offset(cx + half * 0.65f, cy + half * 0.85f), strokeWidth = s * 0.11f)
        }
        else -> {
            drawCanvasText("⤵", cx, cy + s * 0.12f, s * 0.36f, android.graphics.Color.WHITE)
        }
    }
}

private fun DrawScope.drawTrafficLightSign(code: String, cx: Float, cy: Float, s: Float) {
    if (code == "LT_LANE_GREEN" || code == "LT_LANE_RED_X") {
        drawRectPanel(cx, cy, s, Color(0xFF0F172A), Color(0xFF475569))
        if (code == "LT_LANE_GREEN") {
            drawCanvasText("⬇", cx, cy + s * 0.12f, s * 0.38f, android.graphics.Color.GREEN)
        } else {
            drawCanvasText("✖", cx, cy + s * 0.12f, s * 0.36f, android.graphics.Color.RED)
        }
        return
    }
    // Signal housing
    drawRoundRect(
        Color(0xFF111827),
        topLeft = Offset(cx - s * 0.22f, cy - s * 0.42f),
        size = Size(s * 0.44f, s * 0.84f),
        cornerRadius = CornerRadius(18f, 18f)
    )
    drawRoundRect(
        Color(0xFF6B7280),
        topLeft = Offset(cx - s * 0.22f, cy - s * 0.42f),
        size = Size(s * 0.44f, s * 0.84f),
        cornerRadius = CornerRadius(18f, 18f),
        style = Stroke(width = s * 0.03f)
    )
    val rOn = code in setOf("LT_RED", "LT_RED_BLINK", "LT_GREEN_ARROW_R", "LT_PED_RED")
    val yOn = code in setOf("LT_YELLOW_FIXED", "LT_YELLOW_BLINK")
    val gOn = code in setOf("LT_GREEN", "LT_PED_GREEN")

    drawCircle(if (rOn) Color(0xFFEF4444) else Color(0xFF3F1D1D), s * 0.10f, Offset(cx, cy - s * 0.24f))
    drawCircle(if (yOn) Color(0xFFFACC15) else Color(0xFF3F3416), s * 0.10f, Offset(cx, cy))
    drawCircle(if (gOn) Color(0xFF22C55E) else Color(0xFF143822), s * 0.10f, Offset(cx, cy + s * 0.24f))

    if (code == "LT_GREEN_ARROW_R") {
        drawCircle(Color(0xFF111827), s * 0.13f, Offset(cx + s * 0.29f, cy + s * 0.24f))
        drawCanvasText("➡", cx + s * 0.29f, cy + s * 0.29f, s * 0.16f, android.graphics.Color.GREEN)
    }
}

private fun DrawScope.drawArrowUp(cx: Float, cy: Float, len: Float, color: Color) {
    drawLine(color, Offset(cx, cy + len), Offset(cx, cy - len * 0.8f), strokeWidth = len * 0.32f, cap = StrokeCap.Round)
    val head = Path().apply {
        moveTo(cx, cy - len)
        lineTo(cx - len * 0.58f, cy - len * 0.22f)
        lineTo(cx + len * 0.58f, cy - len * 0.22f)
        close()
    }
    drawPath(head, color)
}

private fun DrawScope.drawCanvasText(text: String, x: Float, y: Float, textSizePx: Float, colorInt: Int) {
    drawContext.canvas.nativeCanvas.apply {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt
            textSize = textSizePx
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        drawText(text, x, y, paint)
    }
}

/**
 * Overhead Illustrated Road Situation Canvas rendering multi-vehicle intersections, roundabouts,
 * pedestrian crossings, highway merges, and overtaking layouts.
 */
@Composable
fun RoadSituationIllustration(
    diagramType: String,
    height: Dp = 185.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(width = 340.dp, height = height)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val grass = Color(0xFF1E3A2F)
        val asphalt = Color(0xFF334155)
        val laneDash = Color(0xFFE2E8F0)

        drawRoundRect(grass, size = size, cornerRadius = CornerRadius(24f, 24f))

        if (diagramType == "ROUNDABOUT_YIELD") {
            val roadW = h * 0.34f
            drawRect(asphalt, Offset(0f, cy - roadW / 2f), Size(w, roadW))
            drawRect(asphalt, Offset(cx - roadW / 2f, 0f), Size(roadW, h))
            drawCircle(asphalt, radius = h * 0.39f, center = Offset(cx, cy))
            drawCircle(Color(0xFF16A34A), radius = h * 0.17f, center = Offset(cx, cy))
            drawCircle(Color.White, radius = h * 0.17f, center = Offset(cx, cy), style = Stroke(width = 4f))
            // Yield line at bottom entry
            drawLine(Color.White, Offset(cx + 6f, cy + h * 0.37f), Offset(cx + roadW * 0.45f, cy + h * 0.37f), strokeWidth = 6f)
            // White car inside ring from left + Blue user car at bottom entry
            drawTopDownCar(cx - h * 0.24f, cy + h * 0.05f, Color.White, 90f)
            drawTopDownCar(cx + roadW * 0.22f, h - 28f, Color(0xFF3B82F6), 0f)
        } else if (diagramType in setOf("OVERTAKE_MIXED_LINE", "HIGHWAY_MERGE", "MOUNTAIN_MEETING", "OVERTAKE_RIGHT_EXCEPTION", "FOG_DRIVING_LIGHTS", "PARKING_DOWNHILL")) {
            val roadW = h * 0.56f
            drawRect(asphalt, Offset(0f, cy - roadW / 2f), Size(w, roadW))
            if (diagramType == "OVERTAKE_MIXED_LINE") {
                drawLine(Color.White, Offset(20f, cy - 4f), Offset(w - 20f, cy - 4f), strokeWidth = 4f)
                for (x in 20 until (w.toInt() - 30) step 36) {
                    drawLine(Color.White, Offset(x.toFloat(), cy + 4f), Offset(x + 20f, cy + 4f), strokeWidth = 4f)
                }
                drawTopDownCar(cx + 35f, cy + roadW * 0.24f, Color(0xFFF59E0B), -90f)
                drawTopDownCar(cx - 55f, cy + roadW * 0.24f, Color(0xFF3B82F6), -90f)
            } else {
                for (x in 20 until (w.toInt() - 25) step 38) {
                    drawLine(laneDash, Offset(x.toFloat(), cy), Offset(x + 20f, cy), strokeWidth = 3f)
                }
                drawTopDownCar(cx - 55f, cy + roadW * 0.24f, Color(0xFF3B82F6), 90f)
                drawTopDownCar(cx + 45f, cy - roadW * 0.24f, Color(0xFFEF4444), -90f)
            }
        } else {
            // 4-way intersection
            val roadW = h * 0.36f
            drawRect(asphalt, Offset(0f, cy - roadW / 2f), Size(w, roadW))
            drawRect(asphalt, Offset(cx - roadW / 2f, 0f), Size(roadW, h))
            for (i in 12 until (cx - roadW / 2f).toInt() step 26) {
                drawLine(laneDash, Offset(i.toFloat(), cy), Offset(i + 14f, cy), strokeWidth = 3f)
                drawLine(laneDash, Offset(w - i, cy), Offset(w - i - 14f, cy), strokeWidth = 3f)
            }
            if (diagramType == "STOP_INTERSECTION") {
                drawLine(Color.White, Offset(cx + 2f, cy + roadW / 2f + 4f), Offset(cx + roadW / 2f - 4f, cy + roadW / 2f + 4f), strokeWidth = 7f)
            }
            if (diagramType == "PEDESTRIAN_CROSSING") {
                for (s in -3..3) {
                    drawRect(Color.White, Offset(cx + s * 11f - 3f, cy + roadW / 2f + 4f), Size(6f, 18f))
                }
            }
            // User car (Blue, bottom going North)
            drawTopDownCar(cx + roadW * 0.23f, h - 30f, Color(0xFF3B82F6), 0f)
            // Right car (Red, right going West)
            drawTopDownCar(w - 48f, cy - roadW * 0.23f, Color(0xFFEF4444), -90f)
            if (diagramType == "CROSS_3_CARS") {
                drawTopDownCar(48f, cy + roadW * 0.23f, Color(0xFF22C55E), 90f)
            }
            if (diagramType == "LEFT_TURN_ONCOMING") {
                drawTopDownCar(cx - roadW * 0.23f, 30f, Color(0xFFFACC15), 180f)
            }
        }
    }
}

private fun DrawScope.drawTopDownCar(x: Float, y: Float, color: Color, angleDeg: Float) {
    rotate(angleDeg, Offset(x, y)) {
        drawRoundRect(
            color,
            topLeft = Offset(x - 12f, y - 20f),
            size = Size(24f, 40f),
            cornerRadius = CornerRadius(7f, 7f)
        )
        // Windshield
        drawRoundRect(
            Color(0xFF0F172A),
            topLeft = Offset(x - 9f, y - 12f),
            size = Size(18f, 10f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        // Headlights
        drawCircle(Color(0xFFFEF08A), 2.5f, Offset(x - 8f, y - 19f))
        drawCircle(Color(0xFFFEF08A), 2.5f, Offset(x + 8f, y - 19f))
    }
}
