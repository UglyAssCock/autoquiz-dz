package com.autoquizdz.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.autoquizdz.app.R
import kotlin.math.cos
import kotlin.math.sin

/**
 * Authentic ISO / Vienna-Convention / Algerian Highway Code Traffic Sign Renderer.
 * Zero emojis or Unicode symbols: uses real uniformed Algerian Traffic Police Officer images
 * for police signals (PO_*) and precision geometric vector silhouettes for all road signs.
 */
@Composable
fun TrafficSignIllustration(
    visualCode: String,
    modifier: Modifier = Modifier.size(92.dp),
) {
    // 1. Real Uniformed Algerian Traffic Police Officer (Cop) Drawables
    if (visualCode.startsWith("PO_")) {
        val copRes = when (visualCode) {
            "PO_ARM_UP" -> R.drawable.img_cop_arm_up
            "PO_FRONT_BACK" -> R.drawable.img_cop_front_stop
            "PO_PROFILE" -> R.drawable.img_cop_profile_go
            "PO_SLOW_DOWN" -> R.drawable.img_cop_slow_down
            "PO_PULL_OVER" -> R.drawable.img_cop_pull_over
            else -> R.drawable.img_cop_night_baton
        }
        val frameColor = when (visualCode) {
            "PO_PROFILE" -> Color(0xFF16A34A)
            "PO_FRONT_BACK", "PO_ARM_UP", "PO_RED_BATON" -> Color(0xFFDC2626)
            else -> Color(0xFF0284C7)
        }
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .border(2.5.dp, frameColor, RoundedCornerShape(16.dp))
        ) {
            Image(
                painter = painterResource(id = copRes),
                contentDescription = visualCode,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    // 2. Authentic Geometric Road Signs (Zero Emojis / Zero Unicode Pictographs)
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
        val signGrey = Color(0xFF6B7280)

        when {
            // --- 1 & 8: DANGER (White triangle) & ROADWORKS (Yellow triangle) ---
            visualCode.startsWith("D_") || visualCode.startsWith("RW_") -> {
                val isWork = visualCode.startsWith("RW_")
                if (visualCode == "RW_END") {
                    drawRectPanel(cx, cy, s, Color(0xFFFDE047), signDark)
                    drawSignInscription("نهاية", cx, cy - s * 0.05f, s * 0.16f, android.graphics.Color.BLACK)
                    drawSignInscription("الأشغال", cx, cy + s * 0.15f, s * 0.15f, android.graphics.Color.BLACK)
                    drawRedSlash(cx, cy, s * 0.34f, signRed, s * 0.07f)
                } else {
                    drawWarningTriangle(cx, cy, s, if (isWork) signYellow else Color.White, signRed)
                    drawDangerPictogram(visualCode, cx, cy + s * 0.09f, s, signDark, signRed)
                }
            }

            // --- 2: PROHIBITION (Red-bordered white circle) ---
            visualCode.startsWith("P_") -> {
                val r = s * 0.43f
                if (visualCode == "P_NO_ENTRY") {
                    drawCircle(Color.White, radius = r * 1.04f, center = Offset(cx, cy))
                    drawCircle(signRed, radius = r, center = Offset(cx, cy))
                    drawRoundRect(
                        Color.White,
                        topLeft = Offset(cx - r * 0.72f, cy - r * 0.20f),
                        size = Size(r * 1.44f, r * 0.40f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                } else {
                    drawCircle(signDark, radius = r * 1.02f, center = Offset(cx, cy), style = Stroke(s * 0.015f))
                    drawCircle(Color.White, radius = r, center = Offset(cx, cy))
                    drawCircle(signRed, radius = r * 0.87f, center = Offset(cx, cy), style = Stroke(width = s * 0.11f))
                    drawProhibitionPictogram(visualCode, cx, cy, s, signDark, signRed)
                }
            }

            // --- 3: MANDATORY (Blue circle with white symbols) ---
            visualCode.startsWith("M_") -> {
                val r = s * 0.43f
                drawCircle(Color.White, radius = r * 1.03f, center = Offset(cx, cy))
                drawCircle(signBlue, radius = r, center = Offset(cx, cy))
                drawCircle(Color.White, radius = r * 0.93f, center = Offset(cx, cy), style = Stroke(width = s * 0.03f))
                drawMandatoryPictogram(visualCode, cx, cy, s)
            }

            // --- 4: END OF PROHIBITION / OBLIGATION ---
            visualCode.startsWith("E_") -> {
                val r = s * 0.43f
                if (visualCode == "E_MIN_SPEED_30" || visualCode == "E_LIGHTS_OFF") {
                    drawCircle(signBlue, radius = r, center = Offset(cx, cy))
                    drawCircle(Color.White, radius = r * 0.93f, center = Offset(cx, cy), style = Stroke(width = s * 0.03f))
                    if (visualCode == "E_MIN_SPEED_30") {
                        drawSignInscription("30", cx, cy + s * 0.10f, s * 0.30f, android.graphics.Color.WHITE)
                    } else {
                        drawHeadlightLampSymbol(cx, cy, s * 0.24f, Color.White)
                    }
                    drawRedSlash(cx, cy, r * 0.78f, signRed, s * 0.085f)
                } else {
                    drawCircle(Color.White, radius = r, center = Offset(cx, cy))
                    drawCircle(signDark, radius = r * 0.95f, center = Offset(cx, cy), style = Stroke(width = s * 0.035f))
                    when (visualCode) {
                        "E_SPEED_50" -> drawSignInscription("50", cx, cy + s * 0.10f, s * 0.29f, android.graphics.Color.GRAY)
                        "E_SPEED_80" -> drawSignInscription("80", cx, cy + s * 0.10f, s * 0.29f, android.graphics.Color.GRAY)
                        "E_NO_OVERTAKE" -> {
                            drawSedanFront(cx - s * 0.13f, cy + s * 0.02f, s * 0.20f, signGrey)
                            drawSedanFront(cx + s * 0.13f, cy + s * 0.02f, s * 0.20f, signGrey)
                        }
                        "E_NO_OVERTAKE_TRUCK" -> {
                            drawTruckFront(cx - s * 0.13f, cy + s * 0.02f, s * 0.22f, signGrey)
                            drawSedanFront(cx + s * 0.14f, cy + s * 0.04f, s * 0.19f, signGrey)
                        }
                        "E_NO_HORN" -> drawBugleHornSymbol(cx, cy, s * 0.28f, signGrey)
                    }
                    // Official 5 parallel black diagonal end-band lines
                    for (offset in listOf(-0.08f, -0.04f, 0f, 0.04f, 0.08f)) {
                        drawLine(
                            signDark,
                            Offset(cx - r * 0.64f + s * offset, cy + r * 0.66f + s * offset),
                            Offset(cx + r * 0.64f + s * offset, cy - r * 0.66f + s * offset),
                            strokeWidth = s * 0.020f
                        )
                    }
                }
            }

            // --- 5: GUIDANCE (Blue squares / Algerian city plates) ---
            visualCode.startsWith("G_") -> {
                if (visualCode == "G_CITY_START" || visualCode == "G_CITY_END") {
                    drawRoundRect(
                        Color.White,
                        topLeft = Offset(cx - s * 0.45f, cy - s * 0.27f),
                        size = Size(s * 0.90f, s * 0.54f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        if (visualCode == "G_CITY_START") signRed else signDark,
                        topLeft = Offset(cx - s * 0.45f, cy - s * 0.27f),
                        size = Size(s * 0.90f, s * 0.54f),
                        cornerRadius = CornerRadius(10f, 10f),
                        style = Stroke(width = s * 0.045f)
                    )
                    drawSignInscription("الجزائر", cx, cy - s * 0.02f, s * 0.17f, android.graphics.Color.BLACK)
                    drawSignInscription("ALGER", cx, cy + s * 0.17f, s * 0.13f, android.graphics.Color.DKGRAY)
                    if (visualCode == "G_CITY_END") {
                        drawLine(signRed, Offset(cx - s * 0.42f, cy + s * 0.24f), Offset(cx + s * 0.42f, cy - s * 0.24f), strokeWidth = s * 0.07f)
                    }
                } else {
                    drawRectPanel(cx, cy, s, signBlue, Color.White)
                    drawGuidancePictogram(visualCode, cx, cy, s, signRed, signDark)
                }
            }

            // --- 6: PRIORITY ---
            visualCode.startsWith("PR_") -> {
                drawPriorityPictogram(visualCode, cx, cy, s, signRed, signBlue, signYellow, signDark)
            }

            // --- 7: PARKING & STOPPING ---
            visualCode.startsWith("PK_") -> {
                drawParkingPictogram(visualCode, cx, cy, s, signBlue, signRed, signGrey)
            }

            // --- 9: TEMPORARY ---
            visualCode.startsWith("TMP_") -> {
                drawTemporaryPictogram(visualCode, cx, cy, s, signYellow, signRed, signDark)
            }

            // --- 11: ROAD MARKINGS ---
            visualCode.startsWith("MK_") -> {
                drawRoadMarkingPictogram(visualCode, cx, cy, s)
            }

            // --- 12: TRAFFIC LIGHTS ---
            visualCode.startsWith("LT_") -> {
                drawTrafficLightPictogram(visualCode, cx, cy, s)
            }
        }
    }
}

private fun DrawScope.drawRectPanel(cx: Float, cy: Float, s: Float, fill: Color, border: Color) {
    val half = s * 0.41f
    drawRoundRect(
        border,
        topLeft = Offset(cx - half * 1.04f, cy - half * 1.04f),
        size = Size(half * 2.08f, half * 2.08f),
        cornerRadius = CornerRadius(15f, 15f)
    )
    drawRoundRect(
        fill,
        topLeft = Offset(cx - half, cy - half),
        size = Size(half * 2f, half * 2f),
        cornerRadius = CornerRadius(13f, 13f)
    )
    drawRoundRect(
        border,
        topLeft = Offset(cx - half * 0.92f, cy - half * 0.92f),
        size = Size(half * 1.84f, half * 1.84f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = s * 0.035f)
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
    drawPath(path, Color.White, style = Stroke(width = s * 0.12f, join = StrokeJoin.Round))
    drawPath(path, bg)
    drawPath(path, border, style = Stroke(width = s * 0.09f, join = StrokeJoin.Round))
}

private fun DrawScope.drawRedSlash(cx: Float, cy: Float, reach: Float, color: Color, width: Float) {
    drawLine(color, Offset(cx - reach, cy - reach), Offset(cx + reach, cy + reach), strokeWidth = width, cap = StrokeCap.Butt)
}

private fun DrawScope.drawDangerPictogram(code: String, cx: Float, cy: Float, s: Float, dark: Color, red: Color) {
    when (code) {
        "D_CURVE_R" -> {
            val p = Path().apply {
                moveTo(cx - s * 0.07f, cy + s * 0.18f)
                lineTo(cx - s * 0.07f, cy + s * 0.02f)
                quadraticTo(cx - s * 0.07f, cy - s * 0.09f, cx + s * 0.13f, cy - s * 0.09f)
            }
            drawPath(p, dark, style = Stroke(width = s * 0.065f, cap = StrokeCap.Butt))
            drawTriangleHead(Offset(cx + s * 0.17f, cy - s * 0.09f), 0f, s * 0.08f, dark)
        }
        "D_CURVE_L" -> {
            val p = Path().apply {
                moveTo(cx + s * 0.07f, cy + s * 0.18f)
                lineTo(cx + s * 0.07f, cy + s * 0.02f)
                quadraticTo(cx + s * 0.07f, cy - s * 0.09f, cx - s * 0.13f, cy - s * 0.09f)
            }
            drawPath(p, dark, style = Stroke(width = s * 0.065f, cap = StrokeCap.Butt))
            drawTriangleHead(Offset(cx - s * 0.17f, cy - s * 0.09f), 180f, s * 0.08f, dark)
        }
        "D_DOUBLE_CURVE_R", "D_DOUBLE_CURVE_L" -> {
            val dir = if (code == "D_DOUBLE_CURVE_R") 1f else -1f
            val p = Path().apply {
                moveTo(cx - dir * s * 0.05f, cy + s * 0.19f)
                cubicTo(
                    cx + dir * s * 0.16f, cy + s * 0.07f,
                    cx - dir * s * 0.16f, cy - s * 0.03f,
                    cx, cy - s * 0.15f
                )
            }
            drawPath(p, dark, style = Stroke(width = s * 0.058f, cap = StrokeCap.Round))
            drawTriangleHead(Offset(cx, cy - s * 0.18f), -90f, s * 0.075f, dark)
        }
        "D_STEEP_DOWN", "D_STEEP_UP" -> {
            val slope = Path().apply {
                if (code == "D_STEEP_DOWN") {
                    moveTo(cx - s * 0.22f, cy + s * 0.20f)
                    lineTo(cx - s * 0.22f, cy - s * 0.02f)
                    lineTo(cx + s * 0.22f, cy + s * 0.20f)
                } else {
                    moveTo(cx - s * 0.22f, cy + s * 0.20f)
                    lineTo(cx + s * 0.22f, cy - s * 0.02f)
                    lineTo(cx + s * 0.22f, cy + s * 0.20f)
                }
                close()
            }
            drawPath(slope, dark)
            drawSignInscription("10%", cx, cy - s * 0.04f, s * 0.14f, android.graphics.Color.BLACK)
        }
        "D_NARROW_BOTH", "RW_NARROW", "RW_LANE_CLOSED" -> {
            val leftP = Path().apply {
                moveTo(cx - s * 0.13f, cy + s * 0.19f)
                lineTo(cx - s * 0.13f, cy + s * 0.06f)
                lineTo(cx - s * 0.06f, cy - s * 0.04f)
                lineTo(cx - s * 0.06f, cy - s * 0.16f)
            }
            val rightP = Path().apply {
                moveTo(cx + s * 0.13f, cy + s * 0.19f)
                lineTo(cx + s * 0.13f, cy + s * 0.06f)
                lineTo(cx + s * 0.06f, cy - s * 0.04f)
                lineTo(cx + s * 0.06f, cy - s * 0.16f)
            }
            drawPath(leftP, dark, style = Stroke(s * 0.045f))
            drawPath(rightP, dark, style = Stroke(s * 0.045f))
        }
        "D_NARROW_R" -> {
            drawLine(dark, Offset(cx - s * 0.10f, cy + s * 0.19f), Offset(cx - s * 0.10f, cy - s * 0.16f), strokeWidth = s * 0.045f)
            val rightP = Path().apply {
                moveTo(cx + s * 0.13f, cy + s * 0.19f)
                lineTo(cx + s * 0.13f, cy + s * 0.06f)
                lineTo(cx + s * 0.04f, cy - s * 0.04f)
                lineTo(cx + s * 0.04f, cy - s * 0.16f)
            }
            drawPath(rightP, dark, style = Stroke(s * 0.045f))
        }
        "D_SLIPPERY", "RW_SLIPPERY" -> {
            drawSedanFront(cx, cy - s * 0.05f, s * 0.22f, dark)
            val skid1 = Path().apply {
                moveTo(cx - s * 0.08f, cy + s * 0.04f)
                quadraticTo(cx + s * 0.04f, cy + s * 0.11f, cx - s * 0.14f, cy + s * 0.20f)
            }
            val skid2 = Path().apply {
                moveTo(cx + s * 0.08f, cy + s * 0.04f)
                quadraticTo(cx + s * 0.16f, cy + s * 0.11f, cx + s * 0.02f, cy + s * 0.20f)
            }
            drawPath(skid1, dark, style = Stroke(s * 0.032f, cap = StrokeCap.Round))
            drawPath(skid2, dark, style = Stroke(s * 0.032f, cap = StrokeCap.Round))
        }
        "D_BUMP", "RW_BUMP" -> {
            val bump = Path().apply {
                moveTo(cx - s * 0.22f, cy + s * 0.16f)
                lineTo(cx - s * 0.14f, cy + s * 0.16f)
                quadraticTo(cx - s * 0.06f, cy - s * 0.03f, cx, cy + s * 0.10f)
                quadraticTo(cx + s * 0.06f, cy - s * 0.03f, cx + s * 0.14f, cy + s * 0.16f)
                lineTo(cx + s * 0.22f, cy + s * 0.16f)
                lineTo(cx + s * 0.22f, cy + s * 0.20f)
                lineTo(cx - s * 0.22f, cy + s * 0.20f)
                close()
            }
            drawPath(bump, dark)
        }
        "D_PEDESTRIAN" -> {
            drawWalkingPerson(cx, cy + s * 0.02f, s * 0.28f, dark, showCrosswalk = true)
        }
        "D_CHILDREN" -> {
            drawWalkingPerson(cx - s * 0.08f, cy + s * 0.03f, s * 0.25f, dark, showCrosswalk = false)
            drawWalkingPerson(cx + s * 0.09f, cy + s * 0.07f, s * 0.19f, dark, showCrosswalk = false)
        }
        "D_TWO_WAY" -> {
            drawVerticalArrow(cx - s * 0.09f, cy + s * 0.02f, s * 0.16f, up = false, color = dark)
            drawVerticalArrow(cx + s * 0.09f, cy + s * 0.02f, s * 0.16f, up = true, color = dark)
        }
        "D_TRAFFIC_LIGHT_AHEAD" -> {
            drawRoundRect(dark, Offset(cx - s * 0.075f, cy - s * 0.18f), Size(s * 0.15f, s * 0.36f), CornerRadius(6f, 6f))
            drawCircle(red, s * 0.048f, Offset(cx, cy - s * 0.11f))
            drawCircle(Color(0xFFF59E0B), s * 0.048f, Offset(cx, cy))
            drawCircle(Color(0xFF16A34A), s * 0.048f, Offset(cx, cy + s * 0.11f))
        }
        "D_RAIL_GUARDED" -> {
            // Classic 3-post railway gate fence
            for (px in listOf(-0.14f, 0f, 0.14f)) {
                drawLine(dark, Offset(cx + s * px, cy - s * 0.06f), Offset(cx + s * px, cy + s * 0.19f), strokeWidth = s * 0.045f)
            }
            drawLine(dark, Offset(cx - s * 0.20f, cy + s * 0.01f), Offset(cx + s * 0.20f, cy + s * 0.01f), strokeWidth = s * 0.04f)
            drawLine(dark, Offset(cx - s * 0.20f, cy + s * 0.12f), Offset(cx + s * 0.20f, cy + s * 0.12f), strokeWidth = s * 0.04f)
        }
        "D_RAIL_UNGUARDED" -> {
            // Classic locomotive silhouette
            drawRect(dark, Offset(cx - s * 0.18f, cy + s * 0.02f), Size(s * 0.26f, s * 0.11f))
            drawRect(dark, Offset(cx + s * 0.04f, cy - s * 0.06f), Size(s * 0.12f, s * 0.19f))
            drawRect(dark, Offset(cx - s * 0.14f, cy - s * 0.07f), Size(s * 0.05f, s * 0.09f))
            for (wx in listOf(-0.12f, -0.01f, 0.10f)) {
                drawCircle(dark, s * 0.042f, Offset(cx + s * wx, cy + s * 0.16f))
            }
        }
        "RW_MEN_AT_WORK" -> {
            // Digging worker + shovel + earth mound
            drawCircle(dark, s * 0.045f, Offset(cx - s * 0.05f, cy - s * 0.11f))
            drawLine(dark, Offset(cx - s * 0.05f, cy - s * 0.06f), Offset(cx - s * 0.09f, cy + s * 0.07f), strokeWidth = s * 0.045f)
            drawLine(dark, Offset(cx - s * 0.09f, cy + s * 0.07f), Offset(cx - s * 0.14f, cy + s * 0.19f), strokeWidth = s * 0.04f)
            drawLine(dark, Offset(cx - s * 0.09f, cy + s * 0.07f), Offset(cx - s * 0.03f, cy + s * 0.19f), strokeWidth = s * 0.04f)
            drawLine(dark, Offset(cx - s * 0.08f, cy - s * 0.01f), Offset(cx + s * 0.10f, cy + s * 0.15f), strokeWidth = s * 0.028f)
            val mound = Path().apply {
                moveTo(cx + s * 0.03f, cy + s * 0.19f)
                lineTo(cx + s * 0.13f, cy + s * 0.07f)
                lineTo(cx + s * 0.22f, cy + s * 0.19f)
                close()
            }
            drawPath(mound, dark)
        }
        "RW_GRAVEL" -> {
            drawSedanFront(cx - s * 0.08f, cy + s * 0.06f, s * 0.18f, dark)
            for (pt in listOf(Offset(0.08f, 0.04f), Offset(0.14f, -0.02f), Offset(0.17f, 0.08f), Offset(0.12f, 0.13f))) {
                drawCircle(dark, s * 0.022f, Offset(cx + s * pt.x, cy + s * pt.y))
            }
        }
        "RW_TRUCKS" -> {
            drawTruckSide(cx, cy + s * 0.04f, s * 0.34f, dark)
        }
        else -> {
            // Exclamation mark bar + dot
            drawRoundRect(dark, Offset(cx - s * 0.035f, cy - s * 0.15f), Size(s * 0.07f, s * 0.22f), CornerRadius(6f, 6f))
            drawCircle(dark, s * 0.04f, Offset(cx, cy + s * 0.14f))
        }
    }
}

private fun DrawScope.drawProhibitionPictogram(code: String, cx: Float, cy: Float, s: Float, dark: Color, red: Color) {
    val r = s * 0.36f
    when (code) {
        "P_CLOSED_BOTH" -> {
            // Pure white circle with thick red border (already drawn)
        }
        "P_SPEED_30" -> drawSignInscription("30", cx, cy + s * 0.11f, s * 0.31f, android.graphics.Color.BLACK)
        "P_SPEED_50" -> drawSignInscription("50", cx, cy + s * 0.11f, s * 0.31f, android.graphics.Color.BLACK)
        "P_SPEED_80" -> drawSignInscription("80", cx, cy + s * 0.11f, s * 0.31f, android.graphics.Color.BLACK)
        "P_SPEED_100" -> drawSignInscription("100", cx, cy + s * 0.10f, s * 0.24f, android.graphics.Color.BLACK)
        "P_MIN_DIST_70" -> {
            drawSedanFront(cx - s * 0.17f, cy + s * 0.03f, s * 0.16f, dark)
            drawSedanFront(cx + s * 0.17f, cy + s * 0.03f, s * 0.16f, dark)
            drawSignInscription("70m", cx, cy - s * 0.09f, s * 0.15f, android.graphics.Color.BLACK)
        }
        "P_NO_LEFT" -> {
            drawBentTurnArrow(cx, cy, s * 0.22f, turnRight = false, color = dark)
            drawRedSlash(cx, cy, r * 0.72f, red, s * 0.08f)
        }
        "P_NO_RIGHT" -> {
            drawBentTurnArrow(cx, cy, s * 0.22f, turnRight = true, color = dark)
            drawRedSlash(cx, cy, r * 0.72f, red, s * 0.08f)
        }
        "P_NO_UTURN" -> {
            drawUTurnArrow(cx, cy, s * 0.20f, dark)
            drawRedSlash(cx, cy, r * 0.72f, red, s * 0.08f)
        }
        "P_NO_OVERTAKE" -> {
            drawSedanFront(cx - s * 0.13f, cy + s * 0.03f, s * 0.20f, red)
            drawSedanFront(cx + s * 0.13f, cy + s * 0.03f, s * 0.20f, dark)
        }
        "P_NO_OVERTAKE_TRUCK" -> {
            drawTruckFront(cx - s * 0.13f, cy + s * 0.02f, s * 0.22f, red)
            drawSedanFront(cx + s * 0.14f, cy + s * 0.04f, s * 0.19f, dark)
        }
        "P_NO_HORN" -> {
            drawBugleHornSymbol(cx, cy, s * 0.28f, dark)
            drawRedSlash(cx, cy, r * 0.72f, red, s * 0.08f)
        }
        "P_NO_TRUCKS" -> {
            drawTruckSide(cx, cy + s * 0.02f, s * 0.36f, dark)
            drawRedSlash(cx, cy, r * 0.72f, red, s * 0.075f)
        }
    }
}

private fun DrawScope.drawMandatoryPictogram(code: String, cx: Float, cy: Float, s: Float) {
    when (code) {
        "M_STRAIGHT" -> drawVerticalArrow(cx, cy, s * 0.25f, up = true, color = Color.White)
        "M_TURN_R" -> drawBentTurnArrow(cx, cy, s * 0.23f, turnRight = true, color = Color.White)
        "M_TURN_L" -> drawBentTurnArrow(cx, cy, s * 0.23f, turnRight = false, color = Color.White)
        "M_KEEP_R" -> {
            rotate(135f, Offset(cx, cy)) {
                drawVerticalArrow(cx, cy, s * 0.24f, up = true, color = Color.White)
            }
        }
        "M_ROUNDABOUT" -> {
            // 3 chasing circular white arrows
            val r = s * 0.22f
            for (angle in listOf(0f, 120f, 240f)) {
                rotate(angle, Offset(cx, cy)) {
                    drawArc(
                        Color.White,
                        startAngle = -40f,
                        sweepAngle = 78f,
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = s * 0.055f, cap = StrokeCap.Round)
                    )
                    drawTriangleHead(Offset(cx + r * 0.76f, cy - r * 0.65f), -135f, s * 0.075f, Color.White)
                }
            }
        }
        "M_MIN_SPEED_30" -> drawSignInscription("30", cx, cy + s * 0.11f, s * 0.31f, android.graphics.Color.WHITE)
        "M_CYCLE_LANE" -> drawBicycleSymbol(cx, cy + s * 0.02f, s * 0.34f, Color.White)
        "M_PEDESTRIAN_PATH" -> drawWalkingPerson(cx, cy + s * 0.02f, s * 0.32f, Color.White, showCrosswalk = false)
        "M_SNOW_CHAINS" -> drawSnowTireSymbol(cx, cy, s * 0.28f, Color.White)
        else -> drawHeadlightLampSymbol(cx, cy, s * 0.26f, Color.White)
    }
}

private fun DrawScope.drawGuidancePictogram(code: String, cx: Float, cy: Float, s: Float, red: Color, dark: Color) {
    when (code) {
        "G_PARKING" -> drawSignInscription("P", cx, cy + s * 0.14f, s * 0.42f, android.graphics.Color.WHITE)
        "G_HOSPITAL" -> drawSignInscription("H", cx, cy + s * 0.14f, s * 0.42f, android.graphics.Color.WHITE)
        "G_SOS_PHONE" -> drawSignInscription("SOS", cx, cy + s * 0.09f, s * 0.24f, android.graphics.Color.WHITE)
        "G_DEAD_END" -> {
            drawLine(Color.White, Offset(cx, cy + s * 0.26f), Offset(cx, cy - s * 0.12f), strokeWidth = s * 0.11f)
            drawRect(Color.White, Offset(cx - s * 0.24f, cy - s * 0.22f), Size(s * 0.48f, s * 0.13f))
            drawRect(red, Offset(cx - s * 0.22f, cy - s * 0.20f), Size(s * 0.44f, s * 0.09f))
        }
        "G_ONE_WAY" -> drawVerticalArrow(cx, cy, s * 0.26f, up = true, color = Color.White)
        "G_FUEL" -> {
            // White inner square + black fuel dispenser silhouette
            drawRoundRect(Color.White, Offset(cx - s * 0.24f, cy - s * 0.24f), Size(s * 0.48f, s * 0.48f), CornerRadius(8f, 8f))
            drawRoundRect(dark, Offset(cx - s * 0.11f, cy - s * 0.15f), Size(s * 0.20f, s * 0.31f), CornerRadius(3f, 3f))
            drawRect(Color.White, Offset(cx - s * 0.08f, cy - s * 0.12f), Size(s * 0.14f, s * 0.09f))
            val hose = Path().apply {
                moveTo(cx + s * 0.09f, cy - s * 0.05f)
                quadraticTo(cx + s * 0.17f, cy + s * 0.08f, cx + s * 0.11f, cy + s * 0.13f)
            }
            drawPath(hose, dark, style = Stroke(s * 0.03f))
        }
        "G_HIGHWAY_START", "G_HIGHWAY_END" -> {
            // Official dual-carriageway motorway perspective + overpass bridge
            val leftLane = Path().apply {
                moveTo(cx - s * 0.05f, cy - s * 0.26f)
                lineTo(cx - s * 0.02f, cy - s * 0.26f)
                lineTo(cx - s * 0.06f, cy + s * 0.28f)
                lineTo(cx - s * 0.22f, cy + s * 0.28f)
                close()
            }
            val rightLane = Path().apply {
                moveTo(cx + s * 0.02f, cy - s * 0.26f)
                lineTo(cx + s * 0.05f, cy - s * 0.26f)
                lineTo(cx + s * 0.22f, cy + s * 0.28f)
                lineTo(cx + s * 0.06f, cy + s * 0.28f)
                close()
            }
            drawPath(leftLane, Color.White)
            drawPath(rightLane, Color.White)
            // Overpass bridge bar
            drawRect(Color.White, Offset(cx - s * 0.28f, cy - s * 0.08f), Size(s * 0.56f, s * 0.065f))
            if (code == "G_HIGHWAY_END") {
                drawLine(red, Offset(cx - s * 0.34f, cy + s * 0.34f), Offset(cx + s * 0.34f, cy - s * 0.34f), strokeWidth = s * 0.08f)
            }
        }
        "G_PED_CROSSING" -> {
            val tri = Path().apply {
                moveTo(cx, cy - s * 0.27f)
                lineTo(cx + s * 0.30f, cy + s * 0.24f)
                lineTo(cx - s * 0.30f, cy + s * 0.24f)
                close()
            }
            drawPath(tri, Color.White)
            drawWalkingPerson(cx, cy + s * 0.05f, s * 0.25f, dark, showCrosswalk = true)
        }
        "G_BUS_STOP" -> {
            drawRoundRect(Color.White, Offset(cx - s * 0.27f, cy - s * 0.22f), Size(s * 0.54f, s * 0.44f), CornerRadius(8f, 8f))
            // Bus side silhouette
            drawRoundRect(dark, Offset(cx - s * 0.21f, cy - s * 0.10f), Size(s * 0.42f, s * 0.18f), CornerRadius(4f, 4f))
            for (wx in listOf(-0.16f, -0.05f, 0.06f)) {
                drawRect(Color.White, Offset(cx + s * wx, cy - s * 0.07f), Size(s * 0.08f, s * 0.07f))
            }
            drawCircle(dark, s * 0.042f, Offset(cx - s * 0.12f, cy + s * 0.10f))
            drawCircle(dark, s * 0.042f, Offset(cx + s * 0.12f, cy + s * 0.10f))
        }
    }
}

private fun DrawScope.drawPriorityPictogram(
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
            val r = s * 0.44f
            val path = Path()
            for (i in 0 until 8) {
                val angle = Math.toRadians(22.5 + i * 45.0)
                val px = cx + (r * cos(angle)).toFloat()
                val py = cy + (r * sin(angle)).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(path, Color.White, style = Stroke(width = s * 0.06f))
            drawPath(path, red)
            drawPath(path, Color.White, style = Stroke(width = s * 0.03f))
            drawSignInscription("STOP", cx, cy + s * 0.09f, s * 0.23f, android.graphics.Color.WHITE)
        }
        "PR_YIELD", "PR_STOP_150M" -> {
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
                drawSignInscription("150m", cx, cy - s * 0.05f, s * 0.15f, android.graphics.Color.BLACK)
            }
        }
        "PR_PRIORITY_ROAD", "PR_END_PRIORITY" -> {
            rotate(45f, Offset(cx, cy)) {
                val box = s * 0.56f
                drawRoundRect(Color.White, Offset(cx - box / 2f, cy - box / 2f), Size(box, box), CornerRadius(8f, 8f))
                drawRoundRect(dark, Offset(cx - box / 2f, cy - box / 2f), Size(box, box), CornerRadius(8f, 8f), style = Stroke(width = s * 0.025f))
                val inner = box * 0.66f
                drawRect(yellow, topLeft = Offset(cx - inner / 2f, cy - inner / 2f), size = Size(inner, inner))
            }
            if (code == "PR_END_PRIORITY") {
                drawLine(dark, Offset(cx - s * 0.30f, cy + s * 0.30f), Offset(cx + s * 0.30f, cy - s * 0.30f), strokeWidth = s * 0.08f)
            }
        }
        "PR_RIGHT_RULE" -> {
            drawWarningTriangle(cx, cy, s, Color.White, red)
            val yc = cy + s * 0.09f
            drawLine(dark, Offset(cx - s * 0.12f, yc - s * 0.12f), Offset(cx + s * 0.12f, yc + s * 0.12f), strokeWidth = s * 0.06f)
            drawLine(dark, Offset(cx + s * 0.12f, yc - s * 0.12f), Offset(cx - s * 0.12f, yc + s * 0.12f), strokeWidth = s * 0.06f)
        }
        "PR_NEXT_ONLY" -> {
            drawWarningTriangle(cx, cy, s, Color.White, red)
            drawVerticalArrow(cx, cy + s * 0.09f, s * 0.19f, up = true, color = dark)
            drawLine(dark, Offset(cx - s * 0.15f, cy + s * 0.10f), Offset(cx + s * 0.15f, cy + s * 0.10f), strokeWidth = s * 0.048f)
        }
        "PR_YIELD_ONCOMING" -> {
            val r = s * 0.42f
            drawCircle(Color.White, r, Offset(cx, cy))
            drawCircle(red, r * 0.87f, Offset(cx, cy), style = Stroke(width = s * 0.10f))
            drawVerticalArrow(cx - s * 0.10f, cy, s * 0.19f, up = false, color = dark)
            drawVerticalArrow(cx + s * 0.10f, cy, s * 0.19f, up = true, color = red)
        }
        "PR_HAVE_ONCOMING" -> {
            drawRectPanel(cx, cy, s, blue, Color.White)
            drawVerticalArrow(cx - s * 0.11f, cy, s * 0.17f, up = false, color = red)
            drawVerticalArrow(cx + s * 0.11f, cy, s * 0.22f, up = true, color = Color.White)
        }
        else -> {
            // Tramway priority sign: warning triangle + sleek tramcar silhouette with roof pantograph
            drawWarningTriangle(cx, cy, s, Color.White, red)
            val yTram = cy + s * 0.11f
            drawRoundRect(dark, Offset(cx - s * 0.20f, yTram - s * 0.06f), Size(s * 0.40f, s * 0.13f), CornerRadius(4f, 4f))
            for (wx in listOf(-0.14f, -0.03f, 0.08f)) {
                drawRect(Color.White, Offset(cx + s * wx, yTram - s * 0.035f), Size(s * 0.07f, s * 0.05f))
            }
            // Pantograph diamond on roof
            val panto = Path().apply {
                moveTo(cx, yTram - s * 0.06f)
                lineTo(cx - s * 0.05f, yTram - s * 0.11f)
                lineTo(cx, yTram - s * 0.15f)
                lineTo(cx + s * 0.05f, yTram - s * 0.11f)
                close()
            }
            drawPath(panto, dark, style = Stroke(s * 0.018f))
        }
    }
}

private fun DrawScope.drawParkingPictogram(
    code: String,
    cx: Float,
    cy: Float,
    s: Float,
    blue: Color,
    red: Color,
    grey: Color,
) {
    val r = s * 0.42f
    when (code) {
        "PK_DISABLED" -> {
            drawRectPanel(cx, cy, s, blue, Color.White)
            // Official geometric wheelchair symbol + P
            drawCircle(Color.White, s * 0.045f, Offset(cx - s * 0.04f, cy - s * 0.18f))
            drawLine(Color.White, Offset(cx - s * 0.04f, cy - s * 0.12f), Offset(cx - s * 0.04f, cy + s * 0.03f), strokeWidth = s * 0.04f)
            drawLine(Color.White, Offset(cx - s * 0.04f, cy + s * 0.03f), Offset(cx + s * 0.10f, cy + s * 0.03f), strokeWidth = s * 0.04f)
            drawLine(Color.White, Offset(cx + s * 0.10f, cy + s * 0.03f), Offset(cx + s * 0.14f, cy + s * 0.16f), strokeWidth = s * 0.04f)
            drawArc(
                Color.White,
                startAngle = 40f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(cx - s * 0.16f, cy - s * 0.03f),
                size = Size(s * 0.22f, s * 0.22f),
                style = Stroke(s * 0.038f)
            )
        }
        "PK_PAID" -> {
            drawRectPanel(cx, cy, s, blue, Color.White)
            drawSignInscription("P", cx - s * 0.11f, cy + s * 0.12f, s * 0.34f, android.graphics.Color.WHITE)
            // Parking meter / ticket disc icon
            drawRoundRect(Color.White, Offset(cx + s * 0.06f, cy - s * 0.14f), Size(s * 0.18f, s * 0.28f), CornerRadius(4f, 4f), style = Stroke(s * 0.03f))
            drawCircle(Color.White, s * 0.045f, Offset(cx + s * 0.15f, cy - s * 0.03f))
        }
        "PK_EMERGENCY_BAY" -> {
            drawRectPanel(cx, cy, s, blue, Color.White)
            drawSignInscription("SOS", cx, cy + s * 0.09f, s * 0.24f, android.graphics.Color.WHITE)
        }
        else -> {
            val bg = if (code == "PK_END_ZONE") Color(0xFFE5E7EB) else blue
            val border = if (code == "PK_END_ZONE") grey else red
            drawCircle(Color.White, radius = r * 1.03f, center = Offset(cx, cy))
            drawCircle(bg, radius = r, center = Offset(cx, cy))
            drawCircle(border, radius = r * 0.88f, center = Offset(cx, cy), style = Stroke(width = s * 0.10f))
            drawLine(border, Offset(cx - r * 0.62f, cy - r * 0.62f), Offset(cx + r * 0.62f, cy + r * 0.62f), strokeWidth = s * 0.09f)
            if (code == "PK_NO_STOP_PARK") {
                drawLine(border, Offset(cx + r * 0.62f, cy - r * 0.62f), Offset(cx - r * 0.62f, cy + r * 0.62f), strokeWidth = s * 0.09f)
            }
            when (code) {
                "PK_ALT_1_15" -> drawSignInscription("1-15", cx, cy + s * 0.09f, s * 0.19f, android.graphics.Color.WHITE)
                "PK_ALT_16_31" -> drawSignInscription("16-31", cx, cy + s * 0.09f, s * 0.18f, android.graphics.Color.WHITE)
                "PK_ZONE_NO_PARK" -> drawSignInscription("ZONE", cx, cy + s * 0.09f, s * 0.17f, android.graphics.Color.WHITE)
                "PK_BEFORE_AFTER" -> {
                    drawVerticalArrow(cx - s * 0.11f, cy, s * 0.16f, up = true, color = Color.White)
                    drawVerticalArrow(cx + s * 0.11f, cy, s * 0.16f, up = false, color = Color.White)
                }
            }
        }
    }
}

private fun DrawScope.drawTemporaryPictogram(
    code: String,
    cx: Float,
    cy: Float,
    s: Float,
    yellow: Color,
    red: Color,
    dark: Color,
) {
    when (code) {
        "TMP_SPEED_40" -> {
            val r = s * 0.42f
            drawCircle(yellow, r, Offset(cx, cy))
            drawCircle(red, r * 0.87f, Offset(cx, cy), style = Stroke(s * 0.11f))
            drawSignInscription("40", cx, cy + s * 0.11f, s * 0.30f, android.graphics.Color.BLACK)
        }
        "TMP_LIGHTS" -> {
            drawWarningTriangle(cx, cy, s, yellow, red)
            val yc = cy + s * 0.08f
            drawRoundRect(dark, Offset(cx - s * 0.075f, yc - s * 0.17f), Size(s * 0.15f, s * 0.34f), CornerRadius(6f, 6f))
            drawCircle(red, s * 0.045f, Offset(cx, yc - s * 0.10f))
            drawCircle(Color(0xFFF59E0B), s * 0.045f, Offset(cx, yc))
            drawCircle(Color(0xFF16A34A), s * 0.045f, Offset(cx, yc + s * 0.10f))
        }
        "TMP_CONE" -> {
            drawRectPanel(cx, cy, s, Color(0xFF1E293B), yellow)
            val cone = Path().apply {
                moveTo(cx - s * 0.05f, cy - s * 0.25f)
                lineTo(cx + s * 0.05f, cy - s * 0.25f)
                lineTo(cx + s * 0.18f, cy + s * 0.22f)
                lineTo(cx - s * 0.18f, cy + s * 0.22f)
                close()
            }
            drawPath(cone, Color(0xFFEA580C))
            drawRect(Color.White, Offset(cx - s * 0.10f, cy - s * 0.10f), Size(s * 0.20f, s * 0.06f))
            drawRect(Color.White, Offset(cx - s * 0.14f, cy + s * 0.04f), Size(s * 0.28f, s * 0.06f))
            drawRoundRect(Color(0xFFEA580C), Offset(cx - s * 0.24f, cy + s * 0.21f), Size(s * 0.48f, s * 0.06f), CornerRadius(4f, 4f))
        }
        "TMP_BARRIER" -> {
            drawRectPanel(cx, cy, s, Color(0xFF1E293B), Color.White)
            // K2 Red & White striped roadworks barrier
            drawRect(Color.White, Offset(cx - s * 0.32f, cy - s * 0.12f), Size(s * 0.64f, s * 0.20f))
            for (bx in listOf(-0.28f, -0.08f, 0.12f)) {
                drawRect(red, Offset(cx + s * bx, cy - s * 0.12f), Size(s * 0.11f, s * 0.20f))
            }
            drawLine(Color.LightGray, Offset(cx - s * 0.24f, cy + s * 0.08f), Offset(cx - s * 0.24f, cy + s * 0.28f), strokeWidth = s * 0.045f)
            drawLine(Color.LightGray, Offset(cx + s * 0.24f, cy + s * 0.08f), Offset(cx + s * 0.24f, cy + s * 0.28f), strokeWidth = s * 0.045f)
        }
        "TMP_MANUAL_ALT" -> {
            drawRectPanel(cx, cy, s, Color(0xFF1E293B), yellow)
            drawCircle(Color(0xFF16A34A), s * 0.15f, Offset(cx - s * 0.14f, cy - s * 0.04f))
            drawCircle(Color.White, s * 0.15f, Offset(cx - s * 0.14f, cy - s * 0.04f), style = Stroke(s * 0.025f))
            drawCircle(red, s * 0.15f, Offset(cx + s * 0.14f, cy - s * 0.04f))
            drawCircle(Color.White, s * 0.15f, Offset(cx + s * 0.14f, cy - s * 0.04f), style = Stroke(s * 0.025f))
            drawLine(Color.LightGray, Offset(cx - s * 0.14f, cy + s * 0.11f), Offset(cx - s * 0.14f, cy + s * 0.28f), strokeWidth = s * 0.04f)
            drawLine(Color.LightGray, Offset(cx + s * 0.14f, cy + s * 0.11f), Offset(cx + s * 0.14f, cy + s * 0.28f), strokeWidth = s * 0.04f)
        }
        "TMP_CHEVRON" -> {
            drawRectPanel(cx, cy, s, Color.White, red)
            for (cxOff in listOf(-0.18f, 0f, 0.18f)) {
                val chev = Path().apply {
                    moveTo(cx + s * (cxOff - 0.07f), cy - s * 0.22f)
                    lineTo(cx + s * (cxOff + 0.06f), cy)
                    lineTo(cx + s * (cxOff - 0.07f), cy + s * 0.22f)
                }
                drawPath(chev, red, style = Stroke(s * 0.07f, cap = StrokeCap.Butt, join = StrokeJoin.Miter))
            }
        }
        "TMP_DEVIATION" -> {
            val plate = Path().apply {
                moveTo(cx - s * 0.42f, cy)
                lineTo(cx - s * 0.26f, cy - s * 0.22f)
                lineTo(cx + s * 0.40f, cy - s * 0.22f)
                lineTo(cx + s * 0.40f, cy + s * 0.22f)
                lineTo(cx - s * 0.26f, cy + s * 0.22f)
                close()
            }
            drawPath(plate, yellow)
            drawPath(plate, dark, style = Stroke(s * 0.035f))
            drawSignInscription("انحراف", cx + s * 0.06f, cy + s * 0.07f, s * 0.18f, android.graphics.Color.BLACK)
        }
        else -> {
            drawWarningTriangle(cx, cy, s, yellow, red)
            drawSignInscription("حادث", cx, cy + s * 0.18f, s * 0.17f, android.graphics.Color.BLACK)
        }
    }
}

private fun DrawScope.drawRoadMarkingPictogram(code: String, cx: Float, cy: Float, s: Float) {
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
            for (y in listOf(-0.65f, -0.15f, 0.35f)) {
                drawLine(Color.White, Offset(cx, cy + half * y), Offset(cx, cy + half * (y + 0.30f)), strokeWidth = s * 0.07f)
            }
        }
        "MK_MIXED_ALLOW" -> {
            drawLine(Color.White, Offset(cx - s * 0.05f, cy - half * 0.85f), Offset(cx - s * 0.05f, cy + half * 0.85f), strokeWidth = s * 0.05f)
            for (y in listOf(-0.65f, -0.15f, 0.35f)) {
                drawLine(Color.White, Offset(cx + s * 0.05f, cy + half * y), Offset(cx + s * 0.05f, cy + half * (y + 0.30f)), strokeWidth = s * 0.05f)
            }
        }
        "MK_MIXED_FORBID" -> {
            drawLine(Color.White, Offset(cx + s * 0.05f, cy - half * 0.85f), Offset(cx + s * 0.05f, cy + half * 0.85f), strokeWidth = s * 0.05f)
            for (y in listOf(-0.65f, -0.15f, 0.35f)) {
                drawLine(Color.White, Offset(cx - s * 0.05f, cy + half * y), Offset(cx - s * 0.05f, cy + half * (y + 0.30f)), strokeWidth = s * 0.05f)
            }
        }
        "MK_STOP_LINE" -> {
            drawLine(Color.White, Offset(cx - half * 0.82f, cy), Offset(cx + half * 0.82f, cy), strokeWidth = s * 0.13f)
        }
        "MK_YIELD_LINE" -> {
            for (x in listOf(-0.68f, -0.20f, 0.28f)) {
                drawLine(Color.White, Offset(cx + half * x, cy), Offset(cx + half * (x + 0.30f), cy), strokeWidth = s * 0.11f)
            }
        }
        "MK_YELLOW_CURB" -> {
            drawRect(Color(0xFF94A3B8), Offset(cx + half * 0.55f, cy - half * 0.88f), Size(half * 0.35f, half * 1.76f))
            drawLine(Color(0xFFFACC15), Offset(cx + half * 0.55f, cy - half * 0.88f), Offset(cx + half * 0.55f, cy + half * 0.88f), strokeWidth = s * 0.10f)
        }
        else -> {
            // Curved return arrow (Flèche de rabattement)
            val curve = Path().apply {
                moveTo(cx - s * 0.08f, cy + s * 0.24f)
                quadraticTo(cx - s * 0.08f, cy - s * 0.08f, cx + s * 0.14f, cy - s * 0.16f)
            }
            drawPath(curve, Color.White, style = Stroke(s * 0.065f, cap = StrokeCap.Round))
            drawTriangleHead(Offset(cx + s * 0.18f, cy - s * 0.17f), -15f, s * 0.09f, Color.White)
        }
    }
}

private fun DrawScope.drawTrafficLightPictogram(code: String, cx: Float, cy: Float, s: Float) {
    if (code == "LT_LANE_GREEN" || code == "LT_LANE_RED_X") {
        drawRectPanel(cx, cy, s, Color(0xFF0F172A), Color(0xFF475569))
        if (code == "LT_LANE_GREEN") {
            drawVerticalArrow(cx, cy, s * 0.24f, up = false, color = Color(0xFF22C55E))
        } else {
            val reach = s * 0.21f
            drawLine(Color(0xFFEF4444), Offset(cx - reach, cy - reach), Offset(cx + reach, cy + reach), strokeWidth = s * 0.08f, cap = StrokeCap.Round)
            drawLine(Color(0xFFEF4444), Offset(cx + reach, cy - reach), Offset(cx - reach, cy + reach), strokeWidth = s * 0.08f, cap = StrokeCap.Round)
        }
        return
    }
    if (code == "LT_PED_RED" || code == "LT_PED_GREEN") {
        drawRoundRect(Color(0xFF111827), Offset(cx - s * 0.24f, cy - s * 0.40f), Size(s * 0.48f, s * 0.80f), CornerRadius(16f, 16f))
        drawRoundRect(Color(0xFF6B7280), Offset(cx - s * 0.24f, cy - s * 0.40f), Size(s * 0.48f, s * 0.80f), CornerRadius(16f, 16f), style = Stroke(s * 0.03f))
        val isRed = code == "LT_PED_RED"
        drawCircle(if (isRed) Color(0xFFEF4444) else Color(0xFF291414), s * 0.15f, Offset(cx, cy - s * 0.18f))
        drawWalkingPerson(cx, cy - s * 0.17f, s * 0.18f, if (isRed) Color(0xFF111827) else Color(0xFF522929), false)
        drawCircle(if (!isRed) Color(0xFF22C55E) else Color(0xFF122C1C), s * 0.15f, Offset(cx, cy + s * 0.18f))
        drawWalkingPerson(cx, cy + s * 0.19f, s * 0.18f, if (!isRed) Color(0xFF052E16) else Color(0xFF1E3A28), false)
        return
    }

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
    val rOn = code in setOf("LT_RED", "LT_RED_BLINK", "LT_GREEN_ARROW_R")
    val yOn = code in setOf("LT_YELLOW_FIXED", "LT_YELLOW_BLINK")
    val gOn = code == "LT_GREEN"

    drawCircle(if (rOn) Color(0xFFEF4444) else Color(0xFF3F1D1D), s * 0.105f, Offset(cx, cy - s * 0.24f))
    drawCircle(if (yOn) Color(0xFFFACC15) else Color(0xFF3F3416), s * 0.105f, Offset(cx, cy))
    drawCircle(if (gOn) Color(0xFF22C55E) else Color(0xFF143822), s * 0.105f, Offset(cx, cy + s * 0.24f))

    if (code in setOf("LT_YELLOW_BLINK", "LT_RED_BLINK")) {
        val rayY = if (code == "LT_RED_BLINK") cy - s * 0.24f else cy
        val rayColor = if (code == "LT_RED_BLINK") Color(0xFFEF4444) else Color(0xFFFACC15)
        for (deg in listOf(-35.0, 0.0, 35.0, 145.0, 180.0, 215.0)) {
            val rad = Math.toRadians(deg)
            drawLine(
                rayColor,
                Offset(cx + (s * 0.15f * cos(rad)).toFloat(), rayY + (s * 0.15f * sin(rad)).toFloat()),
                Offset(cx + (s * 0.25f * cos(rad)).toFloat(), rayY + (s * 0.25f * sin(rad)).toFloat()),
                strokeWidth = s * 0.025f
            )
        }
    }

    if (code == "LT_GREEN_ARROW_R") {
        val ax = cx + s * 0.30f
        val ay = cy + s * 0.24f
        drawCircle(Color(0xFF111827), s * 0.13f, Offset(ax, ay))
        drawLine(Color(0xFF22C55E), Offset(ax - s * 0.07f, ay), Offset(ax + s * 0.05f, ay), strokeWidth = s * 0.04f)
        drawTriangleHead(Offset(ax + s * 0.09f, ay), 0f, s * 0.06f, Color(0xFF22C55E))
    }
}

// --- Vector Pictogram Primitives (Zero Emojis) ---

private fun DrawScope.drawSedanFront(cx: Float, cy: Float, width: Float, color: Color) {
    val bodyH = width * 0.42f
    val roofW = width * 0.68f
    val roofH = width * 0.34f
    val cab = Path().apply {
        moveTo(cx - roofW * 0.42f, cy - bodyH * 0.5f - roofH)
        lineTo(cx + roofW * 0.42f, cy - bodyH * 0.5f - roofH)
        lineTo(cx + roofW * 0.55f, cy - bodyH * 0.5f)
        lineTo(cx - roofW * 0.55f, cy - bodyH * 0.5f)
        close()
    }
    drawPath(cab, color)
    // Windshield cutout
    val glass = Path().apply {
        moveTo(cx - roofW * 0.32f, cy - bodyH * 0.5f - roofH * 0.78f)
        lineTo(cx + roofW * 0.32f, cy - bodyH * 0.5f - roofH * 0.78f)
        lineTo(cx + roofW * 0.42f, cy - bodyH * 0.5f - roofH * 0.14f)
        lineTo(cx - roofW * 0.42f, cy - bodyH * 0.5f - roofH * 0.14f)
        close()
    }
    drawPath(glass, Color.White)
    drawRoundRect(color, Offset(cx - width / 2f, cy - bodyH * 0.5f), Size(width, bodyH), CornerRadius(4f, 4f))
    drawRect(color, Offset(cx - width * 0.44f, cy + bodyH * 0.45f), Size(width * 0.18f, bodyH * 0.40f))
    drawRect(color, Offset(cx + width * 0.26f, cy + bodyH * 0.45f), Size(width * 0.18f, bodyH * 0.40f))
}

private fun DrawScope.drawTruckFront(cx: Float, cy: Float, width: Float, color: Color) {
    val boxH = width * 0.92f
    drawRoundRect(color, Offset(cx - width / 2f, cy - boxH * 0.55f), Size(width, boxH), CornerRadius(3f, 3f))
    drawRect(Color.White, Offset(cx - width * 0.34f, cy - boxH * 0.22f), Size(width * 0.68f, boxH * 0.25f))
    drawRect(color, Offset(cx - width * 0.44f, cy + boxH * 0.34f), Size(width * 0.20f, boxH * 0.22f))
    drawRect(color, Offset(cx + width * 0.24f, cy + boxH * 0.34f), Size(width * 0.20f, boxH * 0.22f))
}

private fun DrawScope.drawTruckSide(cx: Float, cy: Float, width: Float, color: Color) {
    val h = width * 0.52f
    // Cargo container
    drawRect(color, Offset(cx - width * 0.12f, cy - h * 0.55f), Size(width * 0.62f, h * 0.72f))
    // Driver cab on left
    val cab = Path().apply {
        moveTo(cx - width * 0.48f, cy + h * 0.17f)
        lineTo(cx - width * 0.48f, cy - h * 0.08f)
        lineTo(cx - width * 0.34f, cy - h * 0.36f)
        lineTo(cx - width * 0.16f, cy - h * 0.36f)
        lineTo(cx - width * 0.16f, cy + h * 0.17f)
        close()
    }
    drawPath(cab, color)
    drawRect(Color.White, Offset(cx - width * 0.35f, cy - h * 0.28f), Size(width * 0.14f, h * 0.18f))
    drawCircle(color, width * 0.085f, Offset(cx - width * 0.30f, cy + h * 0.23f))
    drawCircle(color, width * 0.085f, Offset(cx + width * 0.28f, cy + h * 0.23f))
}

private fun DrawScope.drawWalkingPerson(cx: Float, cy: Float, height: Float, color: Color, showCrosswalk: Boolean) {
    val headR = height * 0.13f
    drawCircle(color, headR, Offset(cx, cy - height * 0.42f))
    // Torso
    drawLine(color, Offset(cx, cy - height * 0.27f), Offset(cx - height * 0.03f, cy + height * 0.04f), strokeWidth = height * 0.13f, cap = StrokeCap.Round)
    // Arms
    drawLine(color, Offset(cx, cy - height * 0.22f), Offset(cx - height * 0.19f, cy - height * 0.02f), strokeWidth = height * 0.08f, cap = StrokeCap.Round)
    drawLine(color, Offset(cx, cy - height * 0.22f), Offset(cx + height * 0.18f, cy - height * 0.04f), strokeWidth = height * 0.08f, cap = StrokeCap.Round)
    // Striding legs
    drawLine(color, Offset(cx - height * 0.02f, cy + height * 0.03f), Offset(cx - height * 0.18f, cy + height * 0.36f), strokeWidth = height * 0.095f, cap = StrokeCap.Round)
    drawLine(color, Offset(cx - height * 0.02f, cy + height * 0.03f), Offset(cx + height * 0.17f, cy + height * 0.36f), strokeWidth = height * 0.095f, cap = StrokeCap.Round)
    if (showCrosswalk) {
        for (bx in listOf(-0.34f, -0.17f, 0f, 0.17f, 0.34f)) {
            drawRect(color, Offset(cx + height * bx - height * 0.05f, cy + height * 0.40f), Size(height * 0.10f, height * 0.13f))
        }
    }
}

private fun DrawScope.drawBicycleSymbol(cx: Float, cy: Float, width: Float, color: Color) {
    val wheelR = width * 0.19f
    val leftW = Offset(cx - width * 0.28f, cy + width * 0.10f)
    val rightW = Offset(cx + width * 0.28f, cy + width * 0.10f)
    val crank = Offset(cx - width * 0.03f, cy + width * 0.10f)
    val seat = Offset(cx - width * 0.13f, cy - width * 0.14f)
    val stem = Offset(cx + width * 0.17f, cy - width * 0.16f)

    drawCircle(color, wheelR, leftW, style = Stroke(width * 0.055f))
    drawCircle(color, wheelR, rightW, style = Stroke(width * 0.055f))
    drawLine(color, leftW, crank, strokeWidth = width * 0.045f)
    drawLine(color, leftW, seat, strokeWidth = width * 0.045f)
    drawLine(color, crank, seat, strokeWidth = width * 0.045f)
    drawLine(color, crank, stem, strokeWidth = width * 0.045f)
    drawLine(color, seat, stem, strokeWidth = width * 0.045f)
    drawLine(color, rightW, Offset(stem.x, stem.y - width * 0.06f), strokeWidth = width * 0.045f)
    drawLine(color, Offset(seat.x - width * 0.06f, seat.y), Offset(seat.x + width * 0.06f, seat.y), strokeWidth = width * 0.055f)
}

private fun DrawScope.drawBugleHornSymbol(cx: Float, cy: Float, width: Float, color: Color) {
    // Tube + coiled loop + flared bell
    drawLine(color, Offset(cx - width * 0.46f, cy - width * 0.04f), Offset(cx + width * 0.20f, cy - width * 0.04f), strokeWidth = width * 0.10f, cap = StrokeCap.Round)
    drawCircle(color, width * 0.15f, Offset(cx - width * 0.05f, cy + width * 0.12f), style = Stroke(width * 0.08f))
    val bell = Path().apply {
        moveTo(cx + width * 0.15f, cy - width * 0.09f)
        lineTo(cx + width * 0.46f, cy - width * 0.26f)
        lineTo(cx + width * 0.46f, cy + width * 0.18f)
        lineTo(cx + width * 0.15f, cy + width * 0.01f)
        close()
    }
    drawPath(bell, color)
}

private fun DrawScope.drawSnowTireSymbol(cx: Float, cy: Float, r: Float, color: Color) {
    drawRoundRect(color, Offset(cx - r * 0.55f, cy - r * 0.85f), Size(r * 1.10f, r * 1.70f), CornerRadius(12f, 12f), style = Stroke(r * 0.14f))
    for (y in listOf(-0.55f, -0.18f, 0.18f, 0.55f)) {
        drawLine(color, Offset(cx - r * 0.52f, cy + r * y), Offset(cx + r * 0.52f, cy + r * (y + 0.16f)), strokeWidth = r * 0.09f)
        drawLine(color, Offset(cx + r * 0.52f, cy + r * y), Offset(cx - r * 0.52f, cy + r * (y + 0.16f)), strokeWidth = r * 0.09f)
    }
}

private fun DrawScope.drawHeadlightLampSymbol(cx: Float, cy: Float, r: Float, color: Color) {
    // Left-facing lamp dome + 5 slanted dipped rays on right
    val dome = Path().apply {
        moveTo(cx - r * 0.05f, cy - r * 0.55f)
        cubicTo(cx - r * 0.85f, cy - r * 0.55f, cx - r * 0.85f, cy + r * 0.55f, cx - r * 0.05f, cy + r * 0.55f)
        close()
    }
    drawPath(dome, color)
    for (i in -2..2) {
        val y1 = cy + i * r * 0.22f
        drawLine(color, Offset(cx + r * 0.12f, y1), Offset(cx + r * 0.78f, y1 + r * 0.18f), strokeWidth = r * 0.10f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawVerticalArrow(cx: Float, cy: Float, halfLen: Float, up: Boolean, color: Color) {
    if (up) {
        drawLine(color, Offset(cx, cy + halfLen), Offset(cx, cy - halfLen * 0.55f), strokeWidth = halfLen * 0.34f, cap = StrokeCap.Butt)
        drawTriangleHead(Offset(cx, cy - halfLen), -90f, halfLen * 0.58f, color)
    } else {
        drawLine(color, Offset(cx, cy - halfLen), Offset(cx, cy + halfLen * 0.55f), strokeWidth = halfLen * 0.34f, cap = StrokeCap.Butt)
        drawTriangleHead(Offset(cx, cy + halfLen), 90f, halfLen * 0.58f, color)
    }
}

private fun DrawScope.drawBentTurnArrow(cx: Float, cy: Float, reach: Float, turnRight: Boolean, color: Color) {
    val dir = if (turnRight) 1f else -1f
    val stemX = cx - dir * reach * 0.28f
    val path = Path().apply {
        moveTo(stemX, cy + reach * 0.90f)
        lineTo(stemX, cy - reach * 0.22f)
        lineTo(cx + dir * reach * 0.46f, cy - reach * 0.22f)
    }
    drawPath(path, color, style = Stroke(width = reach * 0.32f, cap = StrokeCap.Butt, join = StrokeJoin.Round))
    drawTriangleHead(Offset(cx + dir * reach * 0.92f, cy - reach * 0.22f), if (turnRight) 0f else 180f, reach * 0.52f, color)
}

private fun DrawScope.drawUTurnArrow(cx: Float, cy: Float, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(cx + r * 0.55f, cy + r * 0.85f)
        lineTo(cx + r * 0.55f, cy - r * 0.15f)
        cubicTo(cx + r * 0.55f, cy - r * 0.95f, cx - r * 0.55f, cy - r * 0.95f, cx - r * 0.55f, cy - r * 0.15f)
        lineTo(cx - r * 0.55f, cy + r * 0.45f)
    }
    drawPath(p, color, style = Stroke(r * 0.32f, cap = StrokeCap.Butt))
    drawTriangleHead(Offset(cx - r * 0.55f, cy + r * 0.88f), 90f, r * 0.52f, color)
}

private fun DrawScope.drawTriangleHead(tip: Offset, angleDeg: Float, headSize: Float, color: Color) {
    rotate(angleDeg, tip) {
        val h = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(tip.x - headSize, tip.y - headSize * 0.65f)
            lineTo(tip.x - headSize, tip.y + headSize * 0.65f)
            close()
        }
        drawPath(h, color)
    }
}

private fun DrawScope.drawSignInscription(text: String, x: Float, y: Float, textSizePx: Float, colorInt: Int) {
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

// =============================================================================
// PHOTOREALISTIC TOP-DOWN ROAD SITUATIONS & VISUAL TEST SCENES
// (Built directly from user's uploaded file_00000000308881f4978c550c90f2ae1a.png
// and matching photorealistic road textures + 3D glossy cars & real road signs)
// =============================================================================
@Composable
fun RoadSituationIllustration(
    diagramType: String,
    height: Dp = 186.dp,
    modifier: Modifier = Modifier,
) {
    // Exact user-supplied reference scenes for unmarked 2-car intersection & roundabout yield
    if (diagramType == "CROSS_RIGHT_PRIORITY_2") {
        Image(
            painter = painterResource(id = R.drawable.img_ref_scene_cross_2cars),
            contentDescription = diagramType,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(16.dp))
        )
        return
    }
    if (diagramType == "ROUNDABOUT_YIELD") {
        Image(
            painter = painterResource(id = R.drawable.img_ref_scene_roundabout_2cars),
            contentDescription = diagramType,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(16.dp))
        )
        return
    }

    val isStraightRoad = diagramType in setOf(
        "OVERTAKE_MIXED_LINE",
        "HIGHWAY_MERGE",
        "MOUNTAIN_MEETING",
        "OVERTAKE_RIGHT_EXCEPTION",
        "FOG_DRIVING_LIGHTS",
        "PARKING_DOWNHILL",
        "EMERGENCY_VEHICLE"
    )
    val bgRes = if (isStraightRoad) R.drawable.img_topdown_straight else R.drawable.img_topdown_cross

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(16.dp))
    ) {
        Image(
            painter = painterResource(id = bgRes),
            contentDescription = diagramType,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Overlay realistic 3D-shaded vehicles, road markings, and real road signs
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            when (diagramType) {
                "CROSS_3_CARS" -> {
                    drawRealisticTopDownCar(cx + 18f, h - 42f, Color(0xFF2563EB), 0f)     // Blue bottom
                    drawRealisticTopDownCar(w - 92f, cy - 18f, Color(0xFFEAB308), -90f)  // Yellow right
                    drawRealisticTopDownCar(92f, cy + 18f, Color(0xFF16A34A), 90f)       // Green left
                }
                "STOP_INTERSECTION" -> {
                    drawLine(Color.White, Offset(cx + 2f, cy + 52f), Offset(cx + 38f, cy + 52f), strokeWidth = 8f)
                    drawRealisticTopDownCar(cx + 19f, h - 38f, Color(0xFF2563EB), 0f)
                }
                "PEDESTRIAN_CROSSING" -> {
                    for (i in -3..3) {
                        drawRect(Color.White, Offset(cx + i * 11f - 3f, cy + 44f), Size(6f, 20f))
                    }
                    // Pedestrian top-down figure crossing
                    drawCircle(Color(0xFF1E293B), 8f, Offset(cx + 4f, cy + 54f))
                    drawCircle(Color(0xFFFDE68A), 5f, Offset(cx + 4f, cy + 54f))
                    drawRealisticTopDownCar(cx + 19f, h - 28f, Color(0xFF2563EB), 0f)
                }
                "LEFT_TURN_ONCOMING" -> {
                    drawRealisticTopDownCar(cx + 18f, h - 40f, Color(0xFF2563EB), 0f, blinkerLeft = true)
                    drawRealisticTopDownCar(cx - 18f, 42f, Color(0xFFF8FAFC), 180f)
                }
                "POLICE_VS_GREEN_LIGHT" -> {
                    drawRealisticTopDownCar(cx + 18f, h - 38f, Color(0xFF2563EB), 0f)
                    drawRealisticTopDownCar(w - 95f, cy - 18f, Color(0xFFDC2626), -90f)
                }
                "BLINKING_YELLOW_YIELD" -> {
                    for (x in listOf(cx + 4f, cx + 17f, cx + 30f)) {
                        drawLine(Color.White, Offset(x, cy + 52f), Offset(x + 8f, cy + 52f), strokeWidth = 7f)
                    }
                    drawRealisticTopDownCar(cx + 18f, h - 38f, Color(0xFF2563EB), 0f)
                    drawRealisticTopDownCar(95f, cy + 18f, Color(0xFFF8FAFC), 90f)
                }
                "TRAFFIC_LIGHT_YELLOW" -> {
                    drawLine(Color.White, Offset(cx + 2f, cy + 52f), Offset(cx + 38f, cy + 52f), strokeWidth = 7f)
                    drawRealisticTopDownCar(cx + 18f, h - 38f, Color(0xFF2563EB), 0f)
                }
                "OVERTAKE_MIXED_LINE" -> {
                    drawLine(Color.White, Offset(24f, cy - 5f), Offset(w - 24f, cy - 5f), strokeWidth = 5f)
                    drawRealisticTopDownCar(cx + 36f, cy + 24f, Color(0xFFD97706), 90f, isTruck = true)
                    drawRealisticTopDownCar(cx - 66f, cy + 20f, Color(0xFF2563EB), 90f, blinkerLeft = true)
                }
                "OVERTAKE_RIGHT_EXCEPTION" -> {
                    drawRealisticTopDownCar(cx - 10f, cy + 9f, Color(0xFFEAB308), 90f, blinkerLeft = true)
                    drawRealisticTopDownCar(cx - 88f, cy + 28f, Color(0xFF2563EB), 90f)
                }
                "MOUNTAIN_MEETING" -> {
                    drawRealisticTopDownCar(cx - 70f, cy + 22f, Color(0xFF2563EB), 90f)
                    drawRealisticTopDownCar(cx + 70f, cy - 22f, Color(0xFFDC2626), -90f)
                }
                "HIGHWAY_MERGE" -> {
                    drawLine(Color.White, Offset(0f, cy + 44f), Offset(w * 0.65f, cy + 44f), strokeWidth = 4f)
                    drawRealisticTopDownCar(cx - 50f, cy + 20f, Color(0xFFF8FAFC), 90f)
                    drawRealisticTopDownCar(cx - 95f, cy + 46f, Color(0xFF2563EB), 82f, blinkerLeft = true)
                }
                "EMERGENCY_VEHICLE" -> {
                    drawRealisticTopDownCar(cx + 45f, cy + 24f, Color(0xFF2563EB), 90f)
                    drawRealisticTopDownCar(cx - 55f, cy + 22f, Color.White, 90f, isAmbulance = true)
                }
                "FOG_DRIVING_LIGHTS" -> {
                    drawRealisticTopDownCar(cx - 55f, cy + 22f, Color(0xFF2563EB), 90f, headlightsBeam = true)
                    drawRealisticTopDownCar(cx + 65f, cy + 22f, Color(0xFF94A3B8), 90f)
                    drawRect(Color(0xFFE2E8F0).copy(alpha = 0.44f), Offset.Zero, size)
                }
                "PARKING_DOWNHILL" -> {
                    drawRealisticTopDownCar(cx + 20f, cy + 32f, Color(0xFF2563EB), 96f)
                }
                else -> {
                    drawRealisticTopDownCar(cx + 18f, h - 38f, Color(0xFF2563EB), 0f)
                    drawRealisticTopDownCar(w - 92f, cy - 18f, Color(0xFFDC2626), -90f)
                }
            }
        }

        // Corner sign / real cop badge overlay when applicable
        when (diagramType) {
            "POLICE_VS_GREEN_LIGHT" -> {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_cop_front_stop),
                        contentDescription = "عون المرور",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(2.dp, Color.White, RoundedCornerShape(10.dp))
                    )
                    TrafficSignIllustration("LT_GREEN", modifier = Modifier.size(46.dp))
                }
            }
            "STOP_INTERSECTION" -> {
                TrafficSignIllustration(
                    "PR_STOP",
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(44.dp)
                )
            }
            "TRAFFIC_LIGHT_YELLOW" -> {
                TrafficSignIllustration(
                    "LT_YELLOW_FIXED",
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(48.dp)
                )
            }
            "BLINKING_YELLOW_YIELD" -> {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TrafficSignIllustration("LT_YELLOW_BLINK", modifier = Modifier.size(44.dp))
                    TrafficSignIllustration("PR_YIELD", modifier = Modifier.size(44.dp))
                }
            }
        }
    }
}

private fun DrawScope.drawRealisticTopDownCar(
    x: Float,
    y: Float,
    bodyColor: Color,
    angleDeg: Float,
    blinkerLeft: Boolean = false,
    isTruck: Boolean = false,
    isAmbulance: Boolean = false,
    headlightsBeam: Boolean = false,
) {
    rotate(angleDeg, Offset(x, y)) {
        val carW = if (isTruck) 28f else 25f
        val carL = if (isTruck) 58f else 46f

        if (headlightsBeam) {
            val cone = Path().apply {
                moveTo(x - 9f, y - carL / 2f)
                lineTo(x - 24f, y - carL / 2f - 48f)
                lineTo(x + 24f, y - carL / 2f - 48f)
                lineTo(x + 9f, y - carL / 2f)
                close()
            }
            drawPath(cone, Color(0xFFFEF08A).copy(alpha = 0.35f))
        }

        // Drop shadow
        drawRoundRect(
            Color.Black.copy(alpha = 0.38f),
            topLeft = Offset(x - carW / 2f + 3f, y - carL / 2f + 3f),
            size = Size(carW, carL),
            cornerRadius = CornerRadius(9f, 9f)
        )
        // Side mirrors
        drawRoundRect(bodyColor, Offset(x - carW / 2f - 3f, y - 8f), Size(4f, 5f), CornerRadius(2f, 2f))
        drawRoundRect(bodyColor, Offset(x + carW / 2f - 1f, y - 8f), Size(4f, 5f), CornerRadius(2f, 2f))

        // Glossy contoured car body
        drawRoundRect(
            bodyColor,
            topLeft = Offset(x - carW / 2f, y - carL / 2f),
            size = Size(carW, carL),
            cornerRadius = CornerRadius(9f, 9f)
        )
        // Dark glass cabin + roof panel
        drawRoundRect(
            Color(0xFF0F172A),
            topLeft = Offset(x - carW * 0.38f, y - carL * 0.26f),
            size = Size(carW * 0.76f, carL * 0.54f),
            cornerRadius = CornerRadius(5f, 5f)
        )
        drawRoundRect(
            bodyColor.copy(alpha = 0.92f),
            topLeft = Offset(x - carW * 0.32f, y - carL * 0.08f),
            size = Size(carW * 0.64f, carL * 0.24f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        // Headlights & red taillights
        drawCircle(Color(0xFFFEF9C3), 2.8f, Offset(x - carW * 0.32f, y - carL / 2f + 2f))
        drawCircle(Color(0xFFFEF9C3), 2.8f, Offset(x + carW * 0.32f, y - carL / 2f + 2f))
        drawRect(Color(0xFFDC2626), Offset(x - carW * 0.38f, y + carL / 2f - 3f), Size(5f, 2.5f))
        drawRect(Color(0xFFDC2626), Offset(x + carW * 0.38f - 5f, y + carL / 2f - 3f), Size(5f, 2.5f))

        if (blinkerLeft) {
            drawCircle(Color(0xFFF59E0B), 4.2f, Offset(x - carW * 0.42f, y - carL / 2f + 3f))
        }
        if (isAmbulance) {
            // Red & Blue emergency roof lightbar
            drawRect(Color(0xFFEF4444), Offset(x - 8f, y - 3f), Size(8f, 5f))
            drawRect(Color(0xFF3B82F6), Offset(x, y - 3f), Size(8f, 5f))
        }
    }
}

// =============================================================================
// GRAPHIC PROFILE AVATARS & CHECKERED FLAG (Replacing All Profile/Banner Emojis)
// =============================================================================
@Composable
fun ProfileAvatarBadge(
    avatarIndex: Int,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF0F172A))
            .border(2.dp, Color(0xFFFACC15), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        when (avatarIndex % 6) {
            0 -> Image(
                painter = painterResource(id = R.drawable.app_logo_badge),
                contentDescription = "شعار السائق",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            1 -> Image(
                painter = painterResource(id = R.drawable.img_pov_hero_preview),
                contentDescription = "قائد المقصورة",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            2 -> Image(
                painter = painterResource(id = R.drawable.img_cop_profile_go),
                contentDescription = "خبير التنظيم المروري",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            3 -> Image(
                painter = painterResource(id = R.drawable.img_tests_header_car),
                contentDescription = "السيارة الزرقاء",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            4 -> Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = "درع السلامة",
                tint = Color(0xFF34D399),
                modifier = Modifier.size(size * 0.56f)
            )
            else -> Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = "كأس التفوق",
                tint = Color(0xFFFACC15),
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

@Composable
fun CheckeredFlagGraphic(
    modifier: Modifier = Modifier.size(18.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Pole
        drawLine(Color(0xFF1E293B), Offset(w * 0.12f, h * 0.1f), Offset(w * 0.12f, h * 0.95f), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
        val cellW = (w * 0.76f) / 4f
        val cellH = (h * 0.58f) / 3f
        for (row in 0 until 3) {
            for (col in 0 until 4) {
                val isBlack = (row + col) % 2 == 0
                drawRect(
                    color = if (isBlack) Color(0xFF0F172A) else Color.White,
                    topLeft = Offset(w * 0.16f + col * cellW, h * 0.12f + row * cellH),
                    size = Size(cellW, cellH)
                )
            }
        }
    }
}
