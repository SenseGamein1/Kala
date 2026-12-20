package com.kala.lunar.ui.insights

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material3.OutlinedButton
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.data.repository.KalaDashboardSnapshot
import com.kala.lunar.domain.cycle.HormoneCurveEngine
import com.kala.lunar.domain.model.CycleSideBySideComparison
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.HormonePoint
import com.kala.lunar.domain.model.PersonalPatternInsight
import com.kala.lunar.ui.theme.KalaColors
import com.kala.lunar.ui.theme.KalaDisplayFont
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
    dashboard: KalaDashboardSnapshot,
    onToggleCycleSkipped: (Long) -> Unit,
    onDeleteCycle: (Long) -> Unit,
    onOpenDoctorBrief: () -> Unit
) {
    val curve = dashboard.hormoneCurve
    val currentDay = dashboard.prediction.currentCycleDay.coerceIn(1, curve.size.coerceAtLeast(1))
    val activeStart = dashboard.prediction.activeCycleStartEpochDay ?: (dashboard.todayEpochDay - currentDay + 1)
    val activeLogsByCycleDay = remember(dashboard.logs, activeStart, curve.size) {
        dashboard.logs.mapNotNull { log ->
            val d = (log.epochDay - activeStart).toInt() + 1
            if (d in 1..curve.size) d to log else null
        }.toMap()
    }

    val variability = dashboard.variability
    val cardBrush = Brush.verticalGradient(listOf(KalaColors.CardTop, KalaColors.CardBottom))

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "title") {
            Column {
                Text(
                    text = "Hormone & Cycle Insights",
                    fontFamily = com.kala.lunar.ui.theme.KalaDisplayFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 25.sp,
                    color = KalaColors.StarlightIvory
                )
                Text(
                    "Drag across the luminous curve to scrub day-by-day rhythms.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // Isolated scrubbable Hormone Card (dragging never recomposes sibling items!)
        item(key = "hormone_chart") {
            HormoneChartCard(
                curve = curve,
                currentDay = currentDay,
                activeStartEpochDay = activeStart,
                activeLogsByCycleDay = activeLogsByCycleDay,
                cardBrush = cardBrush
            )
        }

        // Personal Rhythm Insights ("Your Unique Patterns")
        item(key = "unique_patterns") {
            UniquePatternsCard(patterns = dashboard.personalPatterns, cardBrush = cardBrush)
        }

        // Side-by-Side "This Cycle vs. Last Cycle" Comparison
        dashboard.cycleComparison?.let { comp ->
            item(key = "cycle_comparison") {
                CycleComparisonCard(comp = comp, cardBrush = cardBrush)
            }
        }

        // Cycle Variability & Stress Correlation Bar Chart
        item(key = "variability") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(cardBrush)
                    .border(0.8.dp, KalaColors.IndigoBorder.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cycle Variability",
                        fontFamily = FontFamily.Serif,
                        fontSize = 18.sp,
                        color = KalaColors.StarlightIvory,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Avg ${variability.averageLength}d • Bleed ${variability.averageBleedDays}d",
                        style = MaterialTheme.typography.labelMedium,
                        color = KalaColors.RoseGold,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))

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
                    val maxCnt = variability.topSymptoms.maxOf { it.second }.coerceAtLeast(1)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Frequent Logged Signals", style = MaterialTheme.typography.labelMedium, color = KalaColors.LavenderMuted)
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        variability.topSymptoms.take(6).forEach { (name, count) ->
                            val frac = (count.toFloat() / maxCnt).coerceIn(0.14f, 1f)
                            val barCol = when {
                                name.contains("Cramp", true) || name.contains("Clot", true) -> KalaColors.PhaseMenstrual
                                name.contains("Stress", true) -> KalaColors.PhaseFollicular
                                name.contains("Calm", true) || name.contains("Steady", true) -> KalaColors.PhaseOvulatory
                                else -> KalaColors.PhaseLuteal
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(name, fontSize = 11.5.sp, color = KalaColors.StarlightIvory, modifier = Modifier.width(96.dp), maxLines = 1)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(KalaColors.ChipSurface)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .height(8.dp)
                                            .clip(CircleShape)
                                            .background(barCol.copy(alpha = 0.85f))
                                    )
                                }
                                Text("$count×", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = barCol, modifier = Modifier.width(28.dp))
                            }
                        }
                    }
                }
            }
        }

        // Phase Symptom Pattern Summary & Hydration vs Weight Goal
        item(key = "phase_patterns") {
            val todayCups = dashboard.logsByDay[dashboard.todayEpochDay]?.hydrationCups ?: 0
            val goalCups = dashboard.hydrationGoalCups
            val litGoal = String.format("%.1f L", dashboard.hydrationGoalMl / 1000f)
            val waterFrac = (todayCups.toFloat() / goalCups.coerceAtLeast(1)).coerceIn(0f, 1f)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(cardBrush)
                    .border(0.8.dp, KalaColors.IndigoBorder, RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Hydration & Phase Patterns",
                    fontFamily = FontFamily.Serif,
                    fontSize = 18.sp,
                    color = KalaColors.StarlightIvory
                )
                Text(
                    text = "Today's fluid intake: $todayCups / $goalCups cups (~$litGoal goal for ${dashboard.profile.weightKg.toInt()} kg)",
                    style = MaterialTheme.typography.bodySmall,
                    color = KalaColors.StarlightIvory
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(KalaColors.ChipSurface)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(waterFrac)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF5BAFD6))
                    )
                }

                if (dashboard.phasePatterns.isNotEmpty()) {
                    dashboard.phasePatterns.forEach { pat ->
                        val daysLbl = if (pat.loggedDays == 1) "1 day" else "${pat.loggedDays} days"
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(KalaColors.ChipSurface)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(pat.phase.title, style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
                                Text("$daysLbl • ${pat.topMood}", fontSize = 11.sp, color = KalaColors.LavenderMuted)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Energy", fontSize = 10.sp, color = KalaColors.LavenderDim, modifier = Modifier.width(42.dp))
                                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(KalaColors.IndigoBorder.copy(alpha = 0.45f))) {
                                    Box(Modifier.fillMaxWidth((pat.avgEnergy / 5f).coerceIn(0.08f, 1f)).height(6.dp).clip(CircleShape).background(KalaColors.PhaseOvulatory))
                                }
                                Text(String.format("%.1f", pat.avgEnergy), fontSize = 10.sp, color = KalaColors.PhaseOvulatory, modifier = Modifier.width(22.dp))
                                Text("Stress", fontSize = 10.sp, color = KalaColors.LavenderDim, modifier = Modifier.width(38.dp))
                                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(KalaColors.IndigoBorder.copy(alpha = 0.45f))) {
                                    Box(Modifier.fillMaxWidth((pat.avgStress / 5f).coerceIn(0.08f, 1f)).height(6.dp).clip(CircleShape).background(KalaColors.PhaseFollicular))
                                }
                                Text(String.format("%.1f", pat.avgStress), fontSize = 10.sp, color = KalaColors.PhaseFollicular, modifier = Modifier.width(22.dp))
                            }
                        }
                    }
                }
            }
        }

        // Cycle History Manager (review, mark skipped >50d gaps, or remove entries)
        if (dashboard.cycles.isNotEmpty()) {
            item(key = "cycle_history_manager") {
                val fmt = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }
                val sortedDesc = remember(dashboard.cycles) { dashboard.cycles.sortedByDescending { it.startEpochDay } }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(cardBrush)
                        .border(0.8.dp, KalaColors.IndigoBorder, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Recorded Cycle History",
                        fontFamily = FontFamily.Serif,
                        fontSize = 18.sp,
                        color = KalaColors.StarlightIvory
                    )
                    Text(
                        text = "Mark any >50-day gap as intentionally skipped or remove a mistaken entry.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    sortedDesc.take(8).forEachIndexed { idx, c ->
                        val startStr = LocalDate.ofEpochDay(c.startEpochDay).format(fmt)
                        val nextCycle = if (idx > 0) sortedDesc[idx - 1] else null
                        val gapDays = nextCycle?.let { (it.startEpochDay - c.startEpochDay).toInt() }
                        val lenLabel = gapDays?.let { "${it}d" } ?: "Current"
                        val isLongGap = (gapDays ?: 0) > 50 || c.isIntentionalSkipped
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(KalaColors.ChipSurface)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("$startStr • $lenLabel", style = MaterialTheme.typography.bodyMedium, color = KalaColors.StarlightIvory)
                                val bleedStr = c.bleedEndEpochDay?.let { "Bleed ${(it - c.startEpochDay) + 1}d" } ?: "Ongoing"
                                Text(
                                    text = bleedStr + if (c.isIntentionalSkipped) " • Marked Skipped" else if (isLongGap) " • Unlogged gap?" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isLongGap) KalaColors.PhaseFollicular else KalaColors.LavenderDim
                                )
                            }
                            if (isLongGap) {
                                OutlinedButton(
                                    onClick = { onToggleCycleSkipped(c.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (c.isIntentionalSkipped) "Undo Skip" else "Skip Gap",
                                        fontSize = 11.sp,
                                        color = KalaColors.PhaseFollicular
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete Cycle",
                                tint = KalaColors.LavenderDim,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { onDeleteCycle(c.id) }
                            )
                        }
                    }
                }
            }
        }

        // Red-Flag Sentinel & 1-Tap Doctor Visit Brief
        item(key = "doctor_brief") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(cardBrush)
                    .border(0.8.dp, KalaColors.IndigoBorder.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.MedicalServices,
                        contentDescription = null,
                        tint = KalaColors.PhaseOvulatory,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Clinical Sentinel & Doctor Brief",
                        fontFamily = FontFamily.Serif,
                        fontSize = 18.sp,
                        color = KalaColors.StarlightIvory
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (dashboard.redFlags.isEmpty()) {
                    Text(
                        "No clinical red-flag thresholds crossed in the recent cycle window. Compile an objective 6-cycle summary anytime.",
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
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Compile 1-Tap Doctor Visit Brief", color = KalaColors.ObsidianBg)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HormoneChartCard(
    curve: List<HormonePoint>,
    currentDay: Int,
    activeStartEpochDay: Long,
    activeLogsByCycleDay: Map<Int, DailyLogRecord>,
    cardBrush: Brush
) {
    var selectedDay by remember(currentDay) { mutableIntStateOf(currentDay) }
    val haptic = LocalHapticFeedback.current
    val selectedPoint = curve.getOrNull(selectedDay - 1) ?: curve.firstOrNull()
    val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d") }
    val selectedDateStr = LocalDate.ofEpochDay(activeStartEpochDay + selectedDay - 1).format(dateFmt)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(cardBrush)
            .border(0.8.dp, KalaColors.IndigoBorder.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LegendPill("Estrogen • Energy", KalaColors.PhaseOvulatory)
            LegendPill("Progesterone • Calm", KalaColors.PhaseLuteal)
            LegendPill("LH • Ovulation Peak", KalaColors.PhaseFollicular)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(KalaColors.StarlightIvory))
                Text("Logged energy", fontSize = 10.sp, color = KalaColors.LavenderDim)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(KalaColors.PhaseMenstrual))
                Text("Cramp spike", fontSize = 10.sp, color = KalaColors.LavenderDim)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (curve.isNotEmpty()) {
            // Floating Callout Pin anchored smoothly beside the scrubbed curve date
            val frac = if (curve.size > 1) (selectedDay - 1).toFloat() / (curve.size - 1).toFloat() else 0.5f
            val pinCue = selectedPoint?.let { pt ->
                when {
                    pt.lhNormalized >= 0.55f -> "LH surge • Peak"
                    pt.progesteroneNormalized > pt.estrogenNormalized + 0.14f -> "Progesterone • Calm"
                    pt.estrogenNormalized >= 0.55f -> "Estrogen • Focus"
                    else -> "Low tide • Cozy"
                }
            } ?: "Cycle rhythm"
            val pinCol = selectedPoint?.let { pt ->
                when {
                    pt.lhNormalized >= 0.55f -> KalaColors.PhaseFollicular
                    pt.progesteroneNormalized > pt.estrogenNormalized + 0.14f -> KalaColors.PhaseLuteal
                    pt.estrogenNormalized >= 0.55f -> KalaColors.PhaseOvulatory
                    else -> KalaColors.PhaseMenstrual
                }
            } ?: KalaColors.RoseGold
            BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                val pillW = 148.dp
                val rawX = (maxWidth * frac) - (pillW / 2f)
                val clampedX = rawX.coerceIn(0.dp, (maxWidth - pillW).coerceAtLeast(0.dp))
                Text(
                    text = "$selectedDateStr • $pinCue",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KalaColors.StarlightIvory,
                    maxLines = 1,
                    modifier = Modifier
                        .offset(x = clampedX)
                        .clip(RoundedCornerShape(10.dp))
                        .background(pinCol.copy(alpha = if (KalaColors.isDark) 0.28f else 0.22f))
                        .border(0.7.dp, pinCol.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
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
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(1, curve.size / 3, (curve.size * 2) / 3, curve.size).forEach { d ->
                    val dLabel = LocalDate.ofEpochDay(activeStartEpochDay + d - 1).format(dateFmt)
                    Text("D$d • $dLabel", fontSize = 9.5.sp, color = KalaColors.LavenderDim)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        selectedPoint?.let { pt ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x99120E24))
                    .border(0.6.dp, KalaColors.IndigoBorder.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Day ${pt.cycleDay} • $selectedDateStr" + if (pt.cycleDay == currentDay) " (Today)" else "",
                        style = MaterialTheme.typography.titleMedium,
                        color = KalaColors.RoseGold
                    )
                    Text(
                        text = "E ${(pt.estrogenNormalized * 100).roundToInt()}% • P ${(pt.progesteroneNormalized * 100).roundToInt()}% • LH ${(pt.lhNormalized * 100).roundToInt()}%",
                        fontSize = 11.sp,
                        color = KalaColors.LavenderMuted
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

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = HormoneCurveEngine.SCIENCE_ATTRIBUTION,
            fontSize = 9.5.sp,
            color = KalaColors.LavenderDim
        )
    }
}

@Composable
private fun UniquePatternsCard(
    patterns: List<PersonalPatternInsight>,
    cardBrush: Brush
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(cardBrush)
            .border(0.8.dp, KalaColors.IndigoBorder.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Your Unique Patterns",
            fontFamily = KalaDisplayFont,
            fontSize = 19.sp,
            color = KalaColors.StarlightIvory
        )
        patterns.forEach { pat ->
            val accent = when (pat.tone) {
                "watch" -> KalaColors.PhaseMenstrual
                "warm" -> KalaColors.PhaseFollicular
                else -> KalaColors.PhaseOvulatory
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = if (KalaColors.isDark) 0.13f else 0.10f))
                    .border(0.7.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(pat.title, style = MaterialTheme.typography.labelMedium, color = KalaColors.StarlightIvory, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(6.dp))
                    // 6-cycle visual sparkline dots showing pattern consistency at a glance
                    val filledCount = Regex("""(\d+)""").find(pat.badge)?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 6) ?: when (pat.tone) {
                        "watch" -> 4
                        "warm" -> 5
                        else -> 3
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                        repeat(6) { dotIdx ->
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (dotIdx < filledCount) accent else accent.copy(alpha = 0.22f))
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        pat.badge,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(accent.copy(alpha = 0.18f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Text(pat.detail, style = MaterialTheme.typography.bodySmall, color = KalaColors.LavenderMuted)
            }
        }
    }
}

@Composable
private fun CycleComparisonCard(
    comp: CycleSideBySideComparison,
    cardBrush: Brush
) {
    // Parse day counts safely for visual Stacked Cycle Ribbons anchored at Day 1
    fun extractInt(s: String, fallback: Int): Int =
        Regex("""\d+""").find(s)?.value?.toIntOrNull()?.coerceIn(1, 55) ?: fallback
    val currDays = extractInt(comp.currentDayOrLen, 28)
    val prevDays = extractInt(comp.previousLen, 28)
    val maxSpan = maxOf(currDays, prevDays, 28).toFloat()
    val currBleed = extractInt(comp.currentBleedDays, 5).coerceAtMost(currDays)
    val prevBleed = extractInt(comp.previousBleedDays, 5).coerceAtMost(prevDays)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(cardBrush)
            .border(0.8.dp, KalaColors.IndigoBorder.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "This Cycle vs. Last Cycle",
            fontFamily = KalaDisplayFont,
            fontSize = 19.sp,
            color = KalaColors.StarlightIvory
        )

        // Stacked Cycle Ribbons (anchored at Day 1 for instant visual comparison)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(KalaColors.ChipSurface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StackedCycleRibbonRow(
                label = comp.currentLabel,
                days = currDays,
                bleedDays = currBleed,
                maxSpan = maxSpan,
                accentLabelColor = KalaColors.RoseGold
            )
            StackedCycleRibbonRow(
                label = comp.previousLabel,
                days = prevDays,
                bleedDays = prevBleed,
                maxSpan = maxSpan,
                accentLabelColor = KalaColors.LavenderMuted
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendPill("Bleed", KalaColors.PhaseMenstrual)
                LegendPill("Follicular", KalaColors.PhaseFollicular)
                LegendPill("Fertile", KalaColors.PhaseOvulatory)
                LegendPill("Luteal", KalaColors.PhaseLuteal)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Metric", fontSize = 10.5.sp, color = KalaColors.LavenderDim, modifier = Modifier.weight(1.1f))
            Text(comp.currentLabel, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = KalaColors.RoseGold, modifier = Modifier.weight(1f))
            Text(comp.previousLabel, fontSize = 10.5.sp, color = KalaColors.LavenderMuted, modifier = Modifier.weight(1f))
        }
        listOf(
            Triple("Day / Length", comp.currentDayOrLen, comp.previousLen),
            Triple("Bleed Days", comp.currentBleedDays, comp.previousBleedDays),
            Triple("Avg Stress", comp.currentAvgStress, comp.previousAvgStress),
            Triple("Avg Energy", comp.currentAvgEnergy, comp.previousAvgEnergy),
            Triple("Max Cramps", comp.currentMaxCramp, comp.previousMaxCramp),
            Triple("Clots", comp.currentClots, comp.previousClots),
            Triple("Top Relief", comp.currentTopRelief, comp.previousTopRelief)
        ).forEach { (label, curr, prev) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(KalaColors.ChipSurface)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, fontSize = 11.5.sp, color = KalaColors.LavenderMuted, modifier = Modifier.weight(1.1f))
                Text(curr, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = KalaColors.StarlightIvory, modifier = Modifier.weight(1f))
                Text(prev, fontSize = 11.5.sp, color = KalaColors.LavenderDim, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StackedCycleRibbonRow(
    label: String,
    days: Int,
    bleedDays: Int,
    maxSpan: Float,
    accentLabelColor: Color
) {
    val totalFrac = (days / maxSpan).coerceIn(0.18f, 1f)
    val ovEst = (days - 14).coerceIn(bleedDays + 2, (days - 4).coerceAtLeast(bleedDays + 2))
    val fertStart = (ovEst - 4).coerceAtLeast(bleedDays)
    val fertEnd = (ovEst + 1).coerceAtMost(days)
    val folW = (fertStart - bleedDays).coerceAtLeast(1).toFloat()
    val fertW = (fertEnd - fertStart).coerceAtLeast(1).toFloat()
    val lutW = (days - fertEnd).coerceAtLeast(0).toFloat()

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = accentLabelColor)
            Text("Day 1 → ${days}d", fontSize = 10.sp, color = KalaColors.LavenderDim)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(KalaColors.ObsidianBg.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(totalFrac)
                    .height(10.dp)
                    .clip(CircleShape),
                horizontalArrangement = Arrangement.spacedBy(1.5.dp)
            ) {
                Box(Modifier.weight(bleedDays.toFloat().coerceAtLeast(1f)).height(10.dp).background(KalaColors.PhaseMenstrual))
                Box(Modifier.weight(folW).height(10.dp).background(KalaColors.PhaseFollicular.copy(alpha = 0.85f)))
                Box(Modifier.weight(fertW).height(10.dp).background(KalaColors.PhaseOvulatory))
                if (lutW > 0f) {
                    Box(Modifier.weight(lutW).height(10.dp).background(KalaColors.PhaseLuteal.copy(alpha = 0.85f)))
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
            .height(186.dp)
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
        // Static splines + gradient fills cached once via drawWithCache
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val padTop = 12.dp.toPx()
                    val padBot = 16.dp.toPx()
                    val chartH = size.height - padTop - padBot
                    val baseLineY = padTop + chartH
                    val stepX = size.width / (totalDays - 1).toFloat()

                    fun buildSpline(selector: (HormonePoint) -> Float): Pair<Path, Path> {
                        val pts = curve.mapIndexed { idx, pt ->
                            Offset(idx * stepX, padTop + chartH * (1f - selector(pt)))
                        }
                        val line = Path().apply { moveTo(pts.first().x, pts.first().y) }
                        for (i in 0 until pts.lastIndex) {
                            val p0 = pts[maxOf(0, i - 1)]
                            val p1 = pts[i]
                            val p2 = pts[i + 1]
                            val p3 = pts[minOf(pts.lastIndex, i + 2)]
                            line.cubicTo(
                                p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f,
                                p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f,
                                p2.x, p2.y
                            )
                        }
                        val fill = Path().apply {
                            addPath(line)
                            lineTo(pts.last().x, baseLineY)
                            lineTo(pts.first().x, baseLineY)
                            close()
                        }
                        return line to fill
                    }

                    val (estLine, estFill) = buildSpline { it.estrogenNormalized }
                    val (progLine, progFill) = buildSpline { it.progesteroneNormalized }
                    val (lhLine, _) = buildSpline { it.lhNormalized }

                    val estFillBrush = Brush.verticalGradient(
                        listOf(KalaColors.PhaseOvulatory.copy(alpha = 0.22f), Color.Transparent),
                        startY = padTop,
                        endY = baseLineY
                    )
                    val progFillBrush = Brush.verticalGradient(
                        listOf(KalaColors.PhaseLuteal.copy(alpha = 0.22f), Color.Transparent),
                        startY = padTop,
                        endY = baseLineY
                    )

                    onDrawBehind {
                        listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                            val y = padTop + chartH * frac
                            drawLine(
                                color = KalaColors.IndigoBorder.copy(alpha = 0.35f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 0.8.dp.toPx()
                            )
                        }
                        drawPath(estFill, brush = estFillBrush)
                        drawPath(progFill, brush = progFillBrush)
                        drawPath(estLine, color = KalaColors.PhaseOvulatory, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(progLine, color = KalaColors.PhaseLuteal, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(lhLine, color = KalaColors.PhaseFollicular, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))

                        logsByCycleDay.forEach { (day, log) ->
                            val x = (day - 1) * stepX
                            val energyY = padTop + chartH * (1f - (log.energyLevel / 5f).coerceIn(0.1f, 0.95f))
                            drawCircle(color = KalaColors.StarlightIvory, radius = 3.dp.toPx(), center = Offset(x, energyY))
                            if (log.crampIntensity >= 3) {
                                val painY = padTop + chartH * (1f - (log.crampIntensity / 10f).coerceIn(0.1f, 0.95f))
                                drawCircle(color = KalaColors.PhaseMenstrual, radius = 3.dp.toPx(), center = Offset(x, painY))
                            }
                        }
                    }
                }
        )

        // Smooth spring-interpolated scrub cursor overlay (draws ONLY 1 line + 3 circles)
        val smoothDayIdx by animateFloatAsState(
            targetValue = (selectedDay - 1).toFloat(),
            animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium),
            label = "insights_cursor"
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val padTop = 12.dp.toPx()
            val padBot = 16.dp.toPx()
            val chartH = size.height - padTop - padBot
            val stepX = size.width / (totalDays - 1).toFloat()
            val cursorX = smoothDayIdx * stepX
            drawLine(
                color = KalaColors.RoseGold.copy(alpha = 0.85f),
                start = Offset(cursorX, 0f),
                end = Offset(cursorX, size.height),
                strokeWidth = 1.4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
            )
            curve.getOrNull(selectedDay - 1)?.let { pt ->
                val estY = padTop + chartH * (1f - pt.estrogenNormalized)
                val progY = padTop + chartH * (1f - pt.progesteroneNormalized)
                drawCircle(color = KalaColors.RoseGold.copy(alpha = 0.34f), radius = 9.dp.toPx(), center = Offset(cursorX, estY))
                drawCircle(color = KalaColors.StarlightIvory, radius = 4.0.dp.toPx(), center = Offset(cursorX, estY))
                drawCircle(color = KalaColors.PhaseLuteal, radius = 3.2.dp.toPx(), center = Offset(cursorX, progY))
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
                                .width(16.dp)
                                .height((74f * frac).dp)
                        ) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    listOf(barColor, barColor.copy(alpha = 0.45f))
                                ),
                                topLeft = Offset.Zero,
                                size = Size(size.width, size.height),
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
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
