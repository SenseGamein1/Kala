package com.kala.lunar.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.domain.model.CyclePhase
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.LunarSnapshot
import com.kala.lunar.ui.theme.KalaColors
import com.kala.lunar.ui.theme.accentColor
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos

private val starCoordinates = listOf(
    0.08f to 0.06f, 0.22f to 0.12f, 0.41f to 0.05f, 0.67f to 0.09f, 0.88f to 0.07f,
    0.93f to 0.19f, 0.14f to 0.24f, 0.34f to 0.29f, 0.76f to 0.25f, 0.55f to 0.18f,
    0.05f to 0.42f, 0.27f to 0.47f, 0.85f to 0.44f, 0.94f to 0.58f, 0.12f to 0.63f,
    0.46f to 0.68f, 0.72f to 0.71f, 0.89f to 0.79f, 0.19f to 0.84f, 0.61f to 0.89f,
    0.37f to 0.93f, 0.81f to 0.95f, 0.06f to 0.91f, 0.52f to 0.38f
)

@Composable
fun CosmicBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = KalaColors.ObsidianBg)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x332B1E54), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.18f),
                radius = size.width * 0.95f
            )
        )
        starCoordinates.forEachIndexed { idx, (nx, ny) ->
            val radius = if (idx % 4 == 0) 2.2f else 1.3f
            val alpha = if (idx % 3 == 0) 0.48f else 0.22f
            drawCircle(
                color = KalaColors.StarlightIvory.copy(alpha = alpha),
                radius = radius,
                center = Offset(size.width * nx, size.height * ny)
            )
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
        val outerR = (this.size.minDimension / 2f)
        val moonR = if (ringColor != null) outerR * 0.74f else outerR * 0.92f

        if (ringColor != null) {
            drawCircle(
                color = ringColor,
                radius = outerR * 0.94f,
                center = center,
                style = Stroke(
                    width = 1.6.dp.toPx(),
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
        val cosPhase = cos(phaseFraction * 2.0 * Math.PI).toFloat()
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
    val pulseTransition = rememberInfiniteTransition(label = "orb_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_alpha"
    )

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(236.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(phaseColor.copy(alpha = pulseAlpha), Color.Transparent),
                        center = c,
                        radius = r
                    ),
                    radius = r,
                    center = c
                )
                // Delicate dotted outer orbital track
                drawCircle(
                    color = KalaColors.LavenderMuted.copy(alpha = 0.28f),
                    radius = r * 0.88f,
                    center = c,
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 7.dp.toPx()))
                    )
                )
                // Solid inner phase ring
                drawCircle(
                    color = phaseColor.copy(alpha = 0.85f),
                    radius = r * 0.78f,
                    center = c,
                    style = Stroke(width = 2.4.dp.toPx())
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .size(180.dp)
                    .clip(CircleShape)
                    .background(KalaColors.VelvetSurface.copy(alpha = 0.92f))
                    .clickable(onClick = onTapBreathing)
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MoonPhaseDisk(
                        phaseFraction = lunar.phaseFraction,
                        size = 20.dp,
                        litColor = KalaColors.RoseGold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${lunar.illuminationPercent}% • ${lunar.tithiName.replace(" Paksha", "")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = KalaColors.LavenderMuted
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Day ${prediction.currentCycleDay}",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    color = KalaColors.StarlightIvory
                )

                Text(
                    text = prediction.activePhase.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = phaseColor,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                val countdownLabel = when {
                    prediction.daysUntilNextPeriod > 0 -> "Next tide in ~${prediction.daysUntilNextPeriod}d"
                    prediction.daysUntilNextPeriod == 0 -> "Tide window today"
                    else -> "Window +${-prediction.daysUntilNextPeriod}d"
                }
                Text(
                    text = countdownLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = KalaColors.LavenderMuted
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
            targetScale = 0.56f
            for (s in pattern.exhaleSec downTo 1) {
                secondsLeft = s
                delay(1000)
            }
        }
    }

    val animatedScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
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
            Spacer(modifier = Modifier.height(6.dp))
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

            Spacer(modifier = Modifier.height(22.dp))

            Box(
                modifier = Modifier.size(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = (size.minDimension / 2f) * animatedScale
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(KalaColors.PhaseOvulatory.copy(alpha = 0.42f), Color.Transparent)
                        ),
                        radius = r * 1.15f
                    )
                    drawCircle(
                        color = KalaColors.IndigoCard,
                        radius = r * 0.78f
                    )
                    drawCircle(
                        color = KalaColors.PhaseOvulatory,
                        radius = r * 0.78f,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$secondsLeft",
                        fontFamily = FontFamily.Serif,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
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
