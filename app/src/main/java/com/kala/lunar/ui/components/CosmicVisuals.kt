package com.kala.lunar.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.LunarSnapshot
import com.kala.lunar.ui.theme.KalaColors
import com.kala.lunar.ui.theme.accentColor
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val starGroupA = listOf(
    0.08f to 0.06f, 0.41f to 0.05f, 0.88f to 0.07f, 0.14f to 0.24f,
    0.76f to 0.25f, 0.05f to 0.42f, 0.85f to 0.44f, 0.12f to 0.63f,
    0.72f to 0.71f, 0.19f to 0.84f, 0.37f to 0.93f, 0.52f to 0.38f
)

private val starGroupB = listOf(
    0.22f to 0.12f, 0.67f to 0.09f, 0.93f to 0.19f, 0.34f to 0.29f,
    0.55f to 0.18f, 0.27f to 0.47f, 0.94f to 0.58f, 0.46f to 0.68f,
    0.89f to 0.79f, 0.61f to 0.89f, 0.81f to 0.95f, 0.06f to 0.91f
)

private val sparkleStars = listOf(
    0.16f to 0.14f, 0.84f to 0.16f, 0.91f to 0.36f, 0.09f to 0.52f, 0.78f to 0.62f
)

@Composable
fun CosmicBackdrop(modifier: Modifier = Modifier) {
    val isDark = KalaColors.isDark
    val bgTop = KalaColors.ObsidianBg
    val bgMid = KalaColors.BgMid
    val bgBot = KalaColors.BgBot
    val skyAnim = rememberInfiniteTransition(label = "celestial_sky")
    val twinkleA by skyAnim.animateFloat(
        initialValue = 0.34f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twinkle_a"
    )
    val twinkleB by skyAnim.animateFloat(
        initialValue = 0.88f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twinkle_b"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Luminous atmospheric sky wash (single GPU-cached pass, zero offscreen layers)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val bgBrush = Brush.verticalGradient(colors = listOf(bgTop, bgMid, bgBot))
                    val upperNebula = Brush.radialGradient(
                        colors = listOf(
                            if (isDark) Color(0x485838A8) else Color(0x55FFFFFF),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.45f, size.height * 0.20f),
                        radius = size.width * 0.92f
                    )
                    val warmDust = Brush.radialGradient(
                        colors = listOf(
                            if (isDark) Color(0x2EF59EB6) else Color(0x44FFD6E6),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.14f),
                        radius = size.width * 0.68f
                    )
                    val lowerAurora = Brush.radialGradient(
                        colors = listOf(
                            if (isDark) Color(0x246ED6A5) else Color(0x36D7E8FF),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.78f),
                        radius = size.width * 0.78f
                    )
                    onDrawBehind {
                        drawRect(bgBrush)
                        drawRect(upperNebula)
                        drawRect(warmDust)
                        drawRect(lowerAurora)
                    }
                }
        )

        if (isDark) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val a1 = twinkleA * 0.55f
                val a2 = twinkleB * 0.50f
                starGroupA.forEachIndexed { idx, (nx, ny) ->
                    val r = if (idx % 3 == 0) 2.2f else 1.4f
                    drawCircle(
                        color = KalaColors.StarlightIvory.copy(alpha = a1),
                        radius = r,
                        center = Offset(size.width * nx, size.height * ny)
                    )
                }
                sparkleStars.forEach { (nx, ny) ->
                    val cx = size.width * nx
                    val cy = size.height * ny
                    val len = 5.dp.toPx()
                    val c = KalaColors.RoseGold.copy(alpha = a1)
                    drawLine(color = c, start = Offset(cx - len, cy), end = Offset(cx + len, cy), strokeWidth = 1.dp.toPx())
                    drawLine(color = c, start = Offset(cx, cy - len), end = Offset(cx, cy + len), strokeWidth = 1.dp.toPx())
                }
                starGroupB.forEachIndexed { idx, (nx, ny) ->
                    val r = if (idx % 4 == 0) 2.0f else 1.2f
                    drawCircle(
                        color = KalaColors.LavenderMuted.copy(alpha = a2),
                        radius = r,
                        center = Offset(size.width * nx, size.height * ny)
                    )
                }
            }
        }
    }
}

@Composable
fun MoonPhaseDisk(
    phaseFraction: Double,
    size: Dp,
    modifier: Modifier = Modifier,
    litColor: Color = KalaColors.StarlightIvory,
    darkColor: Color = KalaColors.IndigoCard,
    ringColor: Color? = null,
    dottedRing: Boolean = false
) {
    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val outerR = this.size.minDimension / 2f
        val moonR = if (ringColor != null) outerR * 0.74f else outerR * 0.92f

        if (ringColor != null) {
            drawCircle(
                color = ringColor,
                radius = outerR * 0.94f,
                center = center,
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = if (dottedRing) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())) else null
                )
            )
        }

        drawCircle(color = darkColor, radius = moonR, center = center)

        val rect = Rect(
            left = center.x - moonR,
            top = center.y - moonR,
            right = center.x + moonR,
            bottom = center.y + moonR
        )
        val cosPhase = cos(phaseFraction * 2.0 * PI).toFloat()
        val waxing = phaseFraction <= 0.5
        val rx = moonR * abs(cosPhase)
        val ovalTopLeft = Offset(center.x - rx, center.y - moonR)
        val ovalSize = Size(rx * 2f, moonR * 2f)

        if (waxing) {
            drawArc(
                color = litColor,
                startAngle = -90f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = rect.topLeft,
                size = rect.size
            )
            drawOval(
                color = if (cosPhase >= 0f) darkColor else litColor,
                topLeft = ovalTopLeft,
                size = ovalSize
            )
        } else {
            drawArc(
                color = litColor,
                startAngle = 90f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = rect.topLeft,
                size = rect.size
            )
            drawOval(
                color = if (cosPhase >= 0f) darkColor else litColor,
                topLeft = ovalTopLeft,
                size = ovalSize
            )
        }
    }
}

@Composable
fun HeroLunarOrb(
    prediction: CyclePrediction,
    lunar: LunarSnapshot,
    onTapBreathing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val phaseColor = prediction.activePhase.accentColor()
    val orbitTransition = rememberInfiniteTransition(label = "celestial_wheel")
    val slowOrbitDeg by orbitTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 90_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_rot"
    )
    val breathScale by orbitTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_scale"
    )
    val breathAlpha by orbitTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_alpha"
    )

    val totalDays = prediction.expectedCycleLength.coerceIn(21, 45)
    val bleedDays = prediction.expectedBleedLength.coerceIn(2, 9)
    val activeDay = prediction.currentCycleDay.coerceIn(1, totalDays)
    val ovDay = (totalDays - 14).coerceIn(bleedDays + 3, totalDays - 7)
    val fertileRange = (ovDay - 4)..(ovDay + 1)

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(268.dp),
            contentAlignment = Alignment.Center
        ) {
            // 1. Living breathing aura halo (direct radial circle without offscreen alpha RenderNode)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val halo = Brush.radialGradient(
                            colors = listOf(
                                phaseColor.copy(alpha = 0.24f),
                                KalaColors.PhaseLuteal.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.minDimension / 2f
                        )
                        onDrawBehind {
                            drawCircle(brush = halo, radius = (size.minDimension / 2f) * breathScale, alpha = breathAlpha)
                        }
                    }
            )

            // 2. Slowly rotating celestial astrolabe ring (GPU-only rotation)
            Box(
                modifier = Modifier
                    .size(246.dp)
                    .graphicsLayer { rotationZ = slowOrbitDeg }
                    .drawWithCache {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f
                        val dash = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 6.dp.toPx()))
                        onDrawBehind {
                            drawCircle(
                                color = KalaColors.LavenderMuted.copy(alpha = 0.22f),
                                radius = r * 0.96f,
                                center = c,
                                style = Stroke(width = 1.dp.toPx(), pathEffect = dash)
                            )
                            for (k in 0 until 4) {
                                val ang = k * PI / 2.0
                                val sx = c.x + (r * 0.96f) * cos(ang).toFloat()
                                val sy = c.y + (r * 0.96f) * sin(ang).toFloat()
                                drawCircle(
                                    color = KalaColors.RoseGold.copy(alpha = 0.65f),
                                    radius = 2.2.dp.toPx(),
                                    center = Offset(sx, sy)
                                )
                            }
                        }
                    }
            )

            // 3. Cycle Bead Orbit + Progress Arc (cached)
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .drawWithCache {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f * 0.90f
                        val sweepRatio = activeDay.toFloat() / totalDays.toFloat()
                        val arcRect = Rect(c.x - r, c.y - r, c.x + r, c.y + r)
                        onDrawBehind {
                            drawCircle(
                                color = KalaColors.IndigoBorder.copy(alpha = 0.6f),
                                radius = r,
                                center = c,
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                            drawArc(
                                color = phaseColor.copy(alpha = 0.85f),
                                startAngle = -90f,
                                sweepAngle = 360f * sweepRatio,
                                useCenter = false,
                                topLeft = arcRect.topLeft,
                                size = arcRect.size,
                                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                            )

                            for (d in 1..totalDays) {
                                val angleRad = (-90.0 + (d.toDouble() / totalDays) * 360.0) * PI / 180.0
                                val bx = c.x + r * cos(angleRad).toFloat()
                                val by = c.y + r * sin(angleRad).toFloat()
                                val beadPos = Offset(bx, by)
                                when {
                                    d == activeDay -> {
                                        drawCircle(
                                            color = phaseColor.copy(alpha = 0.35f),
                                            radius = 9.dp.toPx(),
                                            center = beadPos
                                        )
                                        drawCircle(
                                            color = KalaColors.StarlightIvory,
                                            radius = 4.2.dp.toPx(),
                                            center = beadPos
                                        )
                                    }
                                    d <= bleedDays -> {
                                        drawCircle(
                                            color = KalaColors.PhaseMenstrual.copy(alpha = 0.85f),
                                            radius = 2.2.dp.toPx(),
                                            center = beadPos
                                        )
                                    }
                                    d in fertileRange -> {
                                        drawCircle(
                                            color = KalaColors.PhaseOvulatory.copy(alpha = 0.85f),
                                            radius = 2.2.dp.toPx(),
                                            center = beadPos
                                        )
                                    }
                                    else -> {
                                        drawCircle(
                                            color = KalaColors.LavenderDim.copy(alpha = 0.45f),
                                            radius = 1.3.dp.toPx(),
                                            center = beadPos
                                        )
                                    }
                                }
                            }
                        }
                    }
            )

            // 4. Inner Celestial Medallion
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .size(168.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(KalaColors.HeroGlassTop, KalaColors.HeroGlassBot)
                        )
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onTapBreathing
                    )
                    .padding(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    MoonPhaseDisk(
                        phaseFraction = lunar.phaseFraction,
                        size = 13.dp,
                        litColor = KalaColors.RoseGold
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "${lunar.illuminationPercent}% • ${lunar.tithiName.replace(" Paksha", "")}",
                        fontSize = 10.sp,
                        maxLines = 1,
                        color = KalaColors.LavenderMuted
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Day ${prediction.currentCycleDay}",
                    fontFamily = com.kala.lunar.ui.theme.KalaDisplayFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 38.sp,
                    letterSpacing = 0.2.sp,
                    color = KalaColors.StarlightIvory
                )

                Text(
                    text = prediction.activePhase.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = phaseColor,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                val countdownLabel = when {
                    prediction.daysUntilNextPeriod > 0 -> "Next phase in ~${prediction.daysUntilNextPeriod}d"
                    prediction.daysUntilNextPeriod == 0 -> "New phase begins today"
                    else -> "Phase window +${-prediction.daysUntilNextPeriod}d"
                }
                Text(
                    text = countdownLabel,
                    fontSize = 11.sp,
                    color = KalaColors.LavenderDim
                )
            }
        }
    }
}

enum class BreathingPattern(val label: String, val inhaleSec: Int, val holdSec: Int, val exhaleSec: Int) {
    FOUR_SEVEN_EIGHT("4-7-8 Calm", 4, 7, 8),
    BOX("Box 4-4-4", 4, 4, 4)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalmBreathingOrbModal(
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pattern by remember { mutableStateOf(BreathingPattern.FOUR_SEVEN_EIGHT) }
    var isRunning by remember { mutableStateOf(true) }
    var phaseText by remember { mutableStateOf("Inhale gently") }
    var secondsLeft by remember { mutableIntStateOf(pattern.inhaleSec) }
    var targetScale by remember { mutableStateOf(1f) }

    val petalRotTransition = rememberInfiniteTransition(label = "petal_rot")
    val petalSpin by petalRotTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "petal_spin"
    )

    LaunchedEffect(pattern, isRunning) {
        if (!isRunning) return@LaunchedEffect
        while (true) {
            phaseText = "Inhale gently"
            targetScale = 1.0f
            for (s in pattern.inhaleSec downTo 1) {
                secondsLeft = s
                delay(1000)
            }
            phaseText = "Hold softly"
            targetScale = 1.0f
            for (s in pattern.holdSec downTo 1) {
                secondsLeft = s
                delay(1000)
            }
            phaseText = "Exhale slowly"
            targetScale = 0.54f
            for (s in pattern.exhaleSec downTo 1) {
                secondsLeft = s
                delay(1000)
            }
        }
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
        label = "breath_scale"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KalaColors.VelvetSurface,
        contentColor = KalaColors.StarlightIvory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Calm Breathing Orb", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Ease cramps or evening tension with unhurried breath.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BreathingPattern.entries.forEach { p ->
                    FilterChip(
                        selected = pattern == p,
                        onClick = { pattern = p },
                        label = { Text(p.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KalaColors.IndigoElevated,
                            selectedLabelColor = KalaColors.RoseGold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = animatedScale
                            scaleY = animatedScale
                            rotationZ = petalSpin
                        }
                        .drawWithCache {
                            val c = Offset(size.width / 2f, size.height / 2f)
                            val r = size.minDimension / 2f * 0.85f
                            val halo = Brush.radialGradient(
                                colors = listOf(KalaColors.PhaseOvulatory.copy(alpha = 0.44f), Color.Transparent),
                                center = c,
                                radius = size.minDimension / 2f
                            )
                            val petalPath = Path().apply {
                                for (k in 0 until 6) {
                                    val ang = k * PI / 3.0
                                    val px = c.x + r * 0.25f * cos(ang).toFloat()
                                    val py = c.y + r * 0.25f * sin(ang).toFloat()
                                    addOval(Rect(px - r * 0.56f, py - r * 0.56f, px + r * 0.56f, py + r * 0.56f))
                                }
                            }
                            onDrawBehind {
                                drawCircle(halo)
                                drawPath(
                                    path = petalPath,
                                    color = KalaColors.PhaseOvulatory.copy(alpha = 0.28f),
                                    style = Stroke(width = 1.2.dp.toPx())
                                )
                                drawCircle(
                                    color = KalaColors.IndigoCard.copy(alpha = 0.9f),
                                    radius = r * 0.66f,
                                    center = c
                                )
                                drawCircle(
                                    color = KalaColors.PhaseOvulatory.copy(alpha = 0.85f),
                                    radius = r * 0.66f,
                                    center = c,
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$secondsLeft",
                        fontFamily = FontFamily.Serif,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Light,
                        color = KalaColors.StarlightIvory
                    )
                    Text(phaseText, style = MaterialTheme.typography.bodyMedium, color = KalaColors.PhaseOvulatory)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { isRunning = !isRunning },
                    colors = ButtonDefaults.buttonColors(containerColor = KalaColors.IndigoElevated),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(if (isRunning) "Pause" else "Resume", color = KalaColors.StarlightIvory)
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Done", color = KalaColors.ObsidianBg)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
