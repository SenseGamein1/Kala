package com.kala.lunar.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.data.repository.KalaDashboardSnapshot
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.HormonePoint
import com.kala.lunar.ui.theme.KalaColors
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
    dashboard: KalaDashboardSnapshot,
    onOpenDoctorBrief: () -> Unit
) {
    val curve = dashboard.hormoneCurve
    val currentDay = dashboard.prediction.currentCycleDay.coerceIn(1, curve.size.coerceAtLeast(1))
    var selectedDay by remember(currentDay) { mutableIntStateOf(currentDay) }
    val haptic = LocalHapticFeedback.current

    val activeStart = dashboard.prediction.activeCycleStartEpochDay ?: (dashboard.todayEpochDay - currentDay + 1)
    val activeLogsByCycleDay = remember(dashboard.logs, activeStart, curve.size) {
        dashboard.logs.mapNotNull { log ->
            val d = (log.epochDay - activeStart).toInt() + 1
            if (d in 1..curve.size) d to log else null
        }.toMap()
    }

    val selectedPoint = curve.getOrNull(selectedDay - 1) ?: curve.firstOrNull()
    val variability = dashboard.variability

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "title") {
            Column {
                Text("Hormone & Cycle Insights", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Drag across the curve to scrub day-by-day rhythms.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // Interactive Scrubbable Hormone Spline Graph
        item(key = "hormone_chart") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = KalaColors.VelvetSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LegendPill("Estrogen", KalaColors.PhaseOvulatory)
                        LegendPill("Progesterone", KalaColors.PhaseLuteal)
                        LegendPill("LH Surge", KalaColors.PhaseFollicular)
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    if (curve.isNotEmpty()) {
                        HormoneSplineCanvas(
                            curve = curve,
                            selectedDay = selectedDay,
                            logsByCycleDay = activeLogsByCycleDay,
                            onScrubDay = { newDay ->
                                if (newDay != selectedDay) {
                                    selectedDay = newDay
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    selectedPoint?.let { pt ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(KalaColors.IndigoCard)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Cycle Day ${pt.cycleDay}" + if (pt.cycleDay == currentDay) " (Today)" else "",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KalaColors.RoseGold
                                )
                                Text(
                                    text = "E ${(pt.estrogenNormalized * 100).roundToInt()}% • P ${(pt.progesteroneNormalized * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${pt.predictedMoodSummary} • Energy: ${pt.predictedEnergySummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = KalaColors.StarlightIvory
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = pt.dayTip,
                                style = MaterialTheme.typography.bodySmall,
                                color = KalaColors.LavenderMuted
                            )
                        }
                    }
                }
            }
        }

        // Cycle Variability & Stress Correlation Bar Chart
        item(key = "variability") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = KalaColors.IndigoCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Cycle Length Variability", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Avg ${variability.averageLength}d • Bleed ${variability.averageBleedDays}d",
                            style = MaterialTheme.typography.labelMedium,
                            color = KalaColors.RoseGold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    if (variability.completedCycleLengths.isEmpty()) {
                        Text(
                            "Log 2+ cycles to visualize length variability & stress correlations.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        CycleLengthBarChart(
                            bars = variability.completedCycleLengths,
                            baseline = variability.baselineLength
                        )
                    }

                    if (variability.stressShiftDays != 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Stress correlation: Higher-stress weeks align with ${if (variability.stressShiftDays > 0) "+${variability.stressShiftDays}" else "${variability.stressShiftDays}"} day cycle shifts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = KalaColors.PhaseFollicular
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(variability.clinicalRangeNote, style = MaterialTheme.typography.bodySmall)

                    if (variability.topSymptoms.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Frequent Logged Signals", style = MaterialTheme.typography.labelMedium, color = KalaColors.LavenderMuted)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            variability.topSymptoms.forEach { (name, count) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(KalaColors.VelvetSurface)
                                        .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text("$name ($count)", style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Red-Flag Sentinel & 1-Tap Doctor Visit Brief
        item(key = "doctor_brief") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = KalaColors.VelvetSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.MedicalServices,
                            contentDescription = null,
                            tint = KalaColors.PhaseOvulatory,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clinical Sentinel & Doctor Visit Brief", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (dashboard.redFlags.isEmpty()) {
                        Text(
                            "No clinical red-flag thresholds crossed in the recent cycle window. You can still compile an objective 6-cycle summary anytime.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        dashboard.redFlags.forEach { flag ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(KalaColors.PhaseMenstrual.copy(alpha = 0.12f))
                                    .padding(10.dp)
                            ) {
                                Text(flag.title, style = MaterialTheme.typography.labelMedium, color = KalaColors.PhaseMenstrual)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(flag.nextStep, style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onOpenDoctorBrief,
                        colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Compile 1-Tap Doctor Visit Brief", color = KalaColors.ObsidianBg)
                    }
                }
            }
        }
    }
}

@Composable
private fun HormoneSplineCanvas(
    curve: List<HormonePoint>,
    selectedDay: Int,
    logsByCycleDay: Map<Int, DailyLogRecord>,
    onScrubDay: (Int) -> Unit
) {
    val totalDays = curve.size.coerceAtLeast(2)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .pointerInput(totalDays) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width).coerceIn(0f, 1f)
                    val day = (frac * (totalDays - 1)).roundToInt() + 1
                    onScrubDay(day.coerceIn(1, totalDays))
                }
            }
            .pointerInput(totalDays) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                    val day = (frac * (totalDays - 1)).roundToInt() + 1
                    onScrubDay(day.coerceIn(1, totalDays))
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val padTop = 12.dp.toPx()
            val padBot = 16.dp.toPx()
            val chartH = size.height - padTop - padBot
            val stepX = size.width / (totalDays - 1).toFloat()

            // Subtle horizontal guide lines
            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                val y = padTop + chartH * frac
                drawLine(
                    color = KalaColors.IndigoBorder.copy(alpha = 0.45f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            fun drawCurve(color: Color, selector: (HormonePoint) -> Float) {
                val points = curve.mapIndexed { idx, pt ->
                    Offset(idx * stepX, padTop + chartH * (1f - selector(pt)))
                }
                if (points.size < 2) return
                val path = Path().apply { moveTo(points.first().x, points.first().y) }
                for (i in 0 until points.lastIndex) {
                    val p0 = points[maxOf(0, i - 1)]
                    val p1 = points[i]
                    val p2 = points[i + 1]
                    val p3 = points[minOf(points.lastIndex, i + 2)]
                    val cp1x = p1.x + (p2.x - p0.x) / 6f
                    val cp1y = p1.y + (p2.y - p0.y) / 6f
                    val cp2x = p2.x - (p3.x - p1.x) / 6f
                    val cp2y = p2.y - (p3.y - p1.y) / 6f
                    path.cubicTo(cp1x, cp1y, cp2x, cp2y, p2.x, p2.y)
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            drawCurve(KalaColors.PhaseOvulatory) { it.estrogenNormalized }
            drawCurve(KalaColors.PhaseLuteal) { it.progesteroneNormalized }
            drawCurve(KalaColors.PhaseFollicular) { it.lhNormalized }

            // Logged Energy & Cramp dots
            logsByCycleDay.forEach { (day, log) ->
                val x = (day - 1) * stepX
                val energyY = padTop + chartH * (1f - (log.energyLevel / 5f).coerceIn(0.1f, 0.95f))
                drawCircle(color = KalaColors.StarlightIvory, radius = 3.5.dp.toPx(), center = Offset(x, energyY))
                if (log.crampIntensity >= 3) {
                    val painY = padTop + chartH * (1f - (log.crampIntensity / 10f).coerceIn(0.1f, 0.95f))
                    drawCircle(color = KalaColors.PhaseMenstrual, radius = 3.5.dp.toPx(), center = Offset(x, painY))
                }
            }

            // Scrubbable vertical cursor line
            val cursorX = (selectedDay - 1) * stepX
            drawLine(
                color = KalaColors.RoseGold,
                start = Offset(cursorX, 0f),
                end = Offset(cursorX, size.height),
                strokeWidth = 1.6.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
            )
            val selPt = curve.getOrNull(selectedDay - 1)
            if (selPt != null) {
                val estY = padTop + chartH * (1f - selPt.estrogenNormalized)
                drawCircle(color = KalaColors.RoseGold, radius = 5.dp.toPx(), center = Offset(cursorX, estY))
            }
        }
    }
}

@Composable
private fun CycleLengthBarChart(
    bars: List<Pair<String, Int>>,
    baseline: Int
) {
    val maxVal = maxOf(baseline + 4, bars.maxOfOrNull { it.second } ?: 35).toFloat()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            bars.forEach { (label, len) ->
                val frac = (len / maxVal).coerceIn(0.22f, 1f)
                val barColor = when {
                    len > baseline + 3 -> KalaColors.PhaseFollicular
                    len < baseline - 2 -> KalaColors.PhaseMenstrual
                    else -> KalaColors.PhaseOvulatory
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("${len}d", fontSize = 11.sp, color = KalaColors.StarlightIvory, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier.height(78.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Canvas(
                            modifier = Modifier
                                .width(18.dp)
                                .height((74f * frac).dp)
                        ) {
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset.Zero,
                                size = Size(size.width, size.height),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(label, fontSize = 10.sp, color = KalaColors.LavenderMuted, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun LegendPill(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}
