package com.kala.lunar.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom lightweight Compose Canvas botanical/celestial glyphs that replace generic
 * platform emojis so Kalā feels cohesive, artistic, and consistent at locked 60fps.
 */
@Composable
fun KalaGlanceGlyph(
    id: String,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val stroke = Stroke(width = w * 0.082f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val thin = Stroke(width = w * 0.062f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Subtle luminous aura disc behind every glyph for cohesive depth
        drawCircle(color = tint.copy(alpha = 0.16f), radius = w * 0.44f, center = Offset(cx, cy))

        when (id) {
            "energy" -> {
                // Rising radiant sunbeam star
                drawCircle(color = tint, radius = w * 0.17f, center = Offset(cx, cy), style = stroke)
                for (i in 0 until 8) {
                    val a = i * (PI / 4.0)
                    val r0 = w * 0.25f
                    val r1 = if (i % 2 == 0) w * 0.40f else w * 0.34f
                    drawLine(
                        color = tint,
                        start = Offset(cx + r0 * cos(a).toFloat(), cy + r0 * sin(a).toFloat()),
                        end = Offset(cx + r1 * cos(a).toFloat(), cy + r1 * sin(a).toFloat()),
                        strokeWidth = w * 0.07f,
                        cap = StrokeCap.Round
                    )
                }
            }
            "mood" -> {
                // Delicate crescent embracing a warm heart-pearl
                val moon = Path().apply {
                    moveTo(cx + w * 0.06f, cy - w * 0.30f)
                    cubicTo(cx - w * 0.34f, cy - w * 0.22f, cx - w * 0.32f, cy + w * 0.28f, cx + w * 0.10f, cy + w * 0.29f)
                    cubicTo(cx - w * 0.10f, cy + w * 0.19f, cx - w * 0.12f, cy - w * 0.18f, cx + w * 0.06f, cy - w * 0.30f)
                    close()
                }
                drawPath(moon, color = tint.copy(alpha = 0.85f))
                drawCircle(color = tint, radius = w * 0.09f, center = Offset(cx + w * 0.16f, cy - w * 0.04f))
                drawCircle(color = tint.copy(alpha = 0.45f), radius = w * 0.15f, center = Offset(cx + w * 0.16f, cy - w * 0.04f), style = thin)
            }
            "focus" -> {
                // Four-point compass astrolabe star
                val star = Path().apply {
                    moveTo(cx, cy - w * 0.36f)
                    quadraticTo(cx + w * 0.06f, cy - w * 0.06f, cx + w * 0.36f, cy)
                    quadraticTo(cx + w * 0.06f, cy + w * 0.06f, cx, cy + w * 0.36f)
                    quadraticTo(cx - w * 0.06f, cy + w * 0.06f, cx - w * 0.36f, cy)
                    quadraticTo(cx - w * 0.06f, cy - w * 0.06f, cx, cy - w * 0.36f)
                    close()
                }
                drawPath(star, color = tint.copy(alpha = 0.25f))
                drawPath(star, color = tint, style = thin)
                drawCircle(color = tint, radius = w * 0.07f, center = Offset(cx, cy))
            }
            "body" -> {
                // Symmetric lotus blossom (3 petals)
                val centerPetal = Path().apply {
                    moveTo(cx, cy + w * 0.26f)
                    cubicTo(cx - w * 0.18f, cy + w * 0.04f, cx - w * 0.14f, cy - w * 0.22f, cx, cy - w * 0.31f)
                    cubicTo(cx + w * 0.14f, cy - w * 0.22f, cx + w * 0.18f, cy + w * 0.04f, cx, cy + w * 0.26f)
                }
                val leftPetal = Path().apply {
                    moveTo(cx - w * 0.03f, cy + w * 0.24f)
                    cubicTo(cx - w * 0.30f, cy + w * 0.20f, cx - w * 0.36f, cy - w * 0.02f, cx - w * 0.26f, cy - w * 0.16f)
                    cubicTo(cx - w * 0.16f, cy - w * 0.08f, cx - w * 0.10f, cy + w * 0.06f, cx - w * 0.03f, cy + w * 0.24f)
                }
                val rightPetal = Path().apply {
                    moveTo(cx + w * 0.03f, cy + w * 0.24f)
                    cubicTo(cx + w * 0.30f, cy + w * 0.20f, cx + w * 0.36f, cy - w * 0.02f, cx + w * 0.26f, cy - w * 0.16f)
                    cubicTo(cx + w * 0.16f, cy - w * 0.08f, cx + w * 0.10f, cy + w * 0.06f, cx + w * 0.03f, cy + w * 0.24f)
                }
                drawPath(leftPetal, tint, style = thin)
                drawPath(rightPetal, tint, style = thin)
                drawPath(centerPetal, tint.copy(alpha = 0.25f))
                drawPath(centerPetal, tint, style = stroke)
            }
            "warmth" -> {
                // Warm teacup + curling steam wisps
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(cx - w * 0.24f, cy - w * 0.02f),
                    size = Size(w * 0.44f, w * 0.30f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                    style = stroke
                )
                drawLine(tint, Offset(cx - w * 0.28f, cy + w * 0.32f), Offset(cx + w * 0.28f, cy + w * 0.32f), w * 0.06f, StrokeCap.Round)
                drawArc(
                    color = tint,
                    startAngle = -70f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx + w * 0.14f, cy + w * 0.04f),
                    size = Size(w * 0.18f, w * 0.18f),
                    style = thin
                )
                listOf(-0.10f, 0.05f).forEach { ox ->
                    val steam = Path().apply {
                        moveTo(cx + w * ox, cy - w * 0.09f)
                        cubicTo(cx + w * (ox - 0.07f), cy - w * 0.20f, cx + w * (ox + 0.07f), cy - w * 0.26f, cx + w * ox, cy - w * 0.35f)
                    }
                    drawPath(steam, tint, style = thin)
                }
            }
            "call" -> {
                // Interlocking calm orbital waves (presence)
                drawCircle(tint, radius = w * 0.21f, center = Offset(cx - w * 0.10f, cy), style = stroke)
                drawCircle(tint.copy(alpha = 0.72f), radius = w * 0.21f, center = Offset(cx + w * 0.10f, cy), style = stroke)
                drawCircle(tint, radius = w * 0.05f, center = Offset(cx, cy))
            }
            "protect" -> {
                // Lunar shield outline with inner sparkle
                val shield = Path().apply {
                    moveTo(cx, cy - w * 0.34f)
                    lineTo(cx + w * 0.28f, cy - w * 0.22f)
                    cubicTo(cx + w * 0.28f, cy + w * 0.08f, cx + w * 0.15f, cy + w * 0.25f, cx, cy + w * 0.35f)
                    cubicTo(cx - w * 0.15f, cy + w * 0.25f, cx - w * 0.28f, cy + w * 0.08f, cx - w * 0.28f, cy - w * 0.22f)
                    close()
                }
                drawPath(shield, tint.copy(alpha = 0.22f))
                drawPath(shield, tint, style = stroke)
                drawLine(tint, Offset(cx, cy - w * 0.11f), Offset(cx, cy + w * 0.11f), w * 0.06f, StrokeCap.Round)
                drawLine(tint, Offset(cx - w * 0.11f, cy), Offset(cx + w * 0.11f, cy), w * 0.06f, StrokeCap.Round)
            }
            else -> {
                // "avoid" — serene boundary ring with diagonal slash
                drawCircle(tint, radius = w * 0.28f, center = Offset(cx, cy), style = stroke)
                drawLine(tint, Offset(cx - w * 0.19f, cy - w * 0.19f), Offset(cx + w * 0.19f, cy + w * 0.19f), w * 0.075f, StrokeCap.Round)
            }
        }
    }
}
