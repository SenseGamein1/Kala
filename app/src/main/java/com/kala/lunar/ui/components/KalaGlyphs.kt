package com.kala.lunar.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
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
 * Custom lightweight Compose Canvas botanical/celestial glyphs cached via drawWithCache
 * so zero Path objects allocate per frame — silky 60fps on both budget and flagship phones.
 */
@Composable
fun KalaGlanceGlyph(
    id: String,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val cx = w / 2f
                val cy = this.size.height / 2f
                val stroke = Stroke(width = w * 0.082f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val thin = Stroke(width = w * 0.062f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val auraCol = tint.copy(alpha = 0.16f)

                when (id) {
                    "energy" -> {
                        val rays = (0 until 8).map { i ->
                            val a = i * (PI / 4.0)
                            val r0 = w * 0.25f
                            val r1 = if (i % 2 == 0) w * 0.40f else w * 0.34f
                            Offset(cx + r0 * cos(a).toFloat(), cy + r0 * sin(a).toFloat()) to
                                Offset(cx + r1 * cos(a).toFloat(), cy + r1 * sin(a).toFloat())
                        }
                        onDrawBehind {
                            drawCircle(auraCol, w * 0.44f, Offset(cx, cy))
                            drawCircle(tint, w * 0.17f, Offset(cx, cy), style = stroke)
                            rays.forEach { (s, e) -> drawLine(tint, s, e, w * 0.07f, StrokeCap.Round) }
                        }
                    }
                    "mood" -> {
                        val moon = Path().apply {
                            moveTo(cx + w * 0.06f, cy - w * 0.30f)
                            cubicTo(cx - w * 0.34f, cy - w * 0.22f, cx - w * 0.32f, cy + w * 0.28f, cx + w * 0.10f, cy + w * 0.29f)
                            cubicTo(cx - w * 0.10f, cy + w * 0.19f, cx - w * 0.12f, cy - w * 0.18f, cx + w * 0.06f, cy - w * 0.30f)
                            close()
                        }
                        onDrawBehind {
                            drawCircle(auraCol, w * 0.44f, Offset(cx, cy))
                            drawPath(moon, tint.copy(alpha = 0.85f))
                            drawCircle(tint, w * 0.09f, Offset(cx + w * 0.16f, cy - w * 0.04f))
                            drawCircle(tint.copy(alpha = 0.45f), w * 0.15f, Offset(cx + w * 0.16f, cy - w * 0.04f), style = thin)
                        }
                    }
                    "focus", "spark" -> {
                        val star = Path().apply {
                            moveTo(cx, cy - w * 0.36f)
                            quadraticTo(cx + w * 0.06f, cy - w * 0.06f, cx + w * 0.36f, cy)
                            quadraticTo(cx + w * 0.06f, cy + w * 0.06f, cx, cy + w * 0.36f)
                            quadraticTo(cx - w * 0.06f, cy + w * 0.06f, cx - w * 0.36f, cy)
                            quadraticTo(cx - w * 0.06f, cy - w * 0.06f, cx, cy - w * 0.36f)
                            close()
                        }
                        onDrawBehind {
                            drawCircle(auraCol, w * 0.44f, Offset(cx, cy))
                            drawPath(star, tint.copy(alpha = 0.26f))
                            drawPath(star, tint, style = thin)
                            drawCircle(tint, w * 0.07f, Offset(cx, cy))
                        }
                    }
                    "body", "move" -> {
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
                        onDrawBehind {
                            drawCircle(auraCol, w * 0.44f, Offset(cx, cy))
                            drawPath(leftPetal, tint, style = thin)
                            drawPath(rightPetal, tint, style = thin)
                            drawPath(centerPetal, tint.copy(alpha = 0.25f))
                            drawPath(centerPetal, tint, style = stroke)
                        }
                    }
                    "warmth", "infusion" -> {
                        val steamPaths = listOf(-0.10f, 0.05f).map { ox ->
                            Path().apply {
                                moveTo(cx + w * ox, cy - w * 0.09f)
                                cubicTo(cx + w * (ox - 0.07f), cy - w * 0.20f, cx + w * (ox + 0.07f), cy - w * 0.26f, cx + w * ox, cy - w * 0.35f)
                            }
                        }
                        onDrawBehind {
                            drawCircle(auraCol, w * 0.44f, Offset(cx, cy))
                            drawRoundRect(tint, Offset(cx - w * 0.24f, cy - w * 0.02f), Size(w * 0.44f, w * 0.30f), CornerRadius(w * 0.12f, w * 0.12f), style = stroke)
                            drawLine(tint, Offset(cx - w * 0.28f, cy + w * 0.32f), Offset(cx + w * 0.28f, cy + w * 0.32f), w * 0.06f, StrokeCap.Round)
                            drawArc(tint, -70f, 150f, false, Offset(cx + w * 0.14f, cy + w * 0.04f), Size(w * 0.18f, w * 0.18f), style = thin)
                            steamPaths.forEach { drawPath(it, tint, style = thin) }
                        }
                    }
                    "nourish" -> {
                        val bowl = Path().apply {
                            moveTo(cx - w * 0.30f, cy - w * 0.02f)
                            cubicTo(cx - w * 0.30f, cy + w * 0.30f, cx + w * 0.30f, cy + w * 0.30f, cx + w * 0.30f, cy - w * 0.02f)
                            close()
                        }
                        onDrawBehind {
                            drawCircle(auraCol, w * 0.44f, Offset(cx, cy))
                            drawPath(bowl, tint.copy(alpha = 0.22f))
                            drawPath(bowl, tint, style = stroke)
                            drawLine(tint, Offset(cx - w * 0.16f, cy + w * 0.30f), Offset(cx + w * 0.16f, cy + w * 0.30f), w * 0.065f, StrokeCap.Round)
                            drawCircle(tint, w * 0.06f, Offset(cx - w * 0.10f, cy - w * 0.14f))
                            drawCircle(tint.copy(alpha = 0.7f), w * 0.055f, Offset(cx + w * 0.08f, cy - w * 0.18f))
                        }
                    }
                    "sleep" -> {
                        val moon = Path().apply {
                            moveTo(cx + w * 0.08f, cy - w * 0.30f)
                            cubicTo(cx - w * 0.32f, cy - w * 0.22f, cx - w * 0.30f, cy + w * 0.30f, cx + w * 0.18f, cy + w * 0.26f)
                            cubicTo(cx - w * 0.08f, cy + w * 0.16f, cx - w * 0.08f, cy - w * 0.18f, cx + w * 0.08f, cy - w * 0.30f)
                            close()
                        }
                        onDrawBehind {
                            drawCircle(auraCol, w * 0.44f, Offset(cx, cy))
                            drawPath(moon, tint.copy(alpha = 0.24f))
                            drawPath(moon, tint, style = stroke)
                            drawCircle(tint, w * 0.05f, Offset(cx + w * 0.20f, cy - w * 0.14f))
                            drawCircle(tint.copy(alpha = 0.75f), w * 0.035f, Offset(cx + w * 0.26f, cy - w * 0.02f))
                        }
                    }
                    "call" -> {
                        onDrawBehind {
                            drawCircle(auraCol, w * 0.44f, Offset(cx, cy))
                            drawCircle(tint, w * 0.21f, Offset(cx - w * 0.10f, cy), style = stroke)
                            drawCircle(tint.copy(alpha = 0.72f), w * 0.21f, Offset(cx + w * 0.10f, cy), style = stroke)
                            drawCircle(tint, w * 0.05f, Offset(cx, cy))
                        }
                    }
                    "protect" -> {
                        val shield = Path().apply {
                            moveTo(cx, cy - w * 0.34f)
                            lineTo(cx + w * 0.28f, cy - w * 0.22f)
                            cubicTo(cx + w * 0.28f, cy + w * 0.08f, cx + w * 0.15f, cy + w * 0.25f, cx, cy + w * 0.35f)
                            cubicTo(cx - w * 0.15f, cy + w * 0.25f, cx - w * 0.28f, cy + w * 0.08f, cx - w * 0.28f, cy - w * 0.22f)
                            close()
                        }
                        onDrawBehind {
                            drawCircle(auraCol, w * 0.44f, Offset(cx, cy))
                            drawPath(shield, tint.copy(alpha = 0.22f))
                            drawPath(shield, tint, style = stroke)
                            drawLine(tint, Offset(cx, cy - w * 0.11f), Offset(cx, cy + w * 0.11f), w * 0.06f, StrokeCap.Round)
                            drawLine(tint, Offset(cx - w * 0.11f, cy), Offset(cx + w * 0.11f, cy), w * 0.06f, StrokeCap.Round)
                        }
                    }
                    else -> {
                        onDrawBehind {
                            drawCircle(auraCol, w * 0.44f, Offset(cx, cy))
                            drawCircle(tint, w * 0.28f, Offset(cx, cy), style = stroke)
                            drawLine(tint, Offset(cx - w * 0.19f, cy - w * 0.19f), Offset(cx + w * 0.19f, cy + w * 0.19f), w * 0.075f, StrokeCap.Round)
                        }
                    }
                }
            }
    )
}
