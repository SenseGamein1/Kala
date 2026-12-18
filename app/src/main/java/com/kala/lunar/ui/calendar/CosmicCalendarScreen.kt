package com.kala.lunar.ui.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.data.repository.KalaDashboardSnapshot
import com.kala.lunar.domain.astronomy.MeeusLunarCalculator
import com.kala.lunar.domain.model.FlowIntensity
import com.kala.lunar.ui.components.MoonPhaseDisk
import com.kala.lunar.ui.theme.KalaColors
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Immutable
private data class MonthModel(
    val yearMonthKey: Int,
    val title: String,
    val firstDayOffset: Int,
    val days: List<Long>
)

@Composable
fun CosmicCalendarScreen(
    dashboard: KalaDashboardSnapshot,
    onSelectDate: (Long) -> Unit
) {
    val todayDate = remember(dashboard.todayEpochDay) { LocalDate.ofEpochDay(dashboard.todayEpochDay) }
    val currentYm = remember(todayDate) { YearMonth.from(todayDate) }

    val months = remember(currentYm) {
        val fmt = DateTimeFormatter.ofPattern("MMMM yyyy")
        (-9..5).map { offset ->
            val ym = currentYm.plusMonths(offset.toLong())
            val firstDay = ym.atDay(1)
            // Monday = 0 .. Sunday = 6
            val leadingBlanks = (firstDay.dayOfWeek.value - 1)
            val epochDays = (1..ym.lengthOfMonth()).map { ym.atDay(it).toEpochDay() }
            MonthModel(
                yearMonthKey = ym.year * 12 + ym.monthValue,
                title = ym.format(fmt),
                firstDayOffset = leadingBlanks,
                days = epochDays
            )
        }
    }

    val currentMonthIdx = 9 // index of offset 0
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = currentMonthIdx)
    val scope = rememberCoroutineScope()

    val showBackToToday by remember {
        derivedStateOf { listState.firstVisibleItemIndex != currentMonthIdx }
    }

    // Precompute menstrual & fertile day sets efficiently for 60fps scrolling
    val menstrualDays = remember(dashboard.cycles, dashboard.logs, dashboard.prediction) {
        val set = HashSet<Long>()
        val bleedLen = dashboard.prediction.expectedBleedLength
        dashboard.cycles.forEach { cycle ->
            val end = cycle.bleedEndEpochDay ?: (cycle.startEpochDay + bleedLen - 1)
            for (d in cycle.startEpochDay..end) set.add(d)
        }
        dashboard.logs.forEach { log ->
            if (!log.isPreBleedSpotting &&
                (log.flow == FlowIntensity.LIGHT || log.flow == FlowIntensity.MEDIUM || log.flow == FlowIntensity.HEAVY)
            ) {
                set.add(log.epochDay)
            }
        }
        // Also highlight predicted upcoming window
        val predStart = dashboard.prediction.predictedNextStartEpochDay
        for (d in predStart until (predStart + bleedLen)) set.add(d)
        set
    }

    val fertileDays = remember(dashboard.prediction) {
        (dashboard.prediction.fertileStartEpochDay..dashboard.prediction.fertileEndEpochDay).toHashSet()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header + Legend
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KalaColors.ObsidianBg.copy(alpha = 0.92f))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Cosmic Lunar Calendar", style = MaterialTheme.typography.headlineSmall)
                    Text(dashboard.profile.cityName, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    LegendDot(KalaColors.PhaseMenstrual, "Menstrual / Predicted")
                    LegendDot(KalaColors.PhaseOvulatory, "Fertile Halo")
                    LegendDot(KalaColors.PhaseFollicular, "Logged Note")
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelMedium,
                            color = KalaColors.LavenderMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                items(
                    items = months,
                    key = { it.yearMonthKey }
                ) { month ->
                    MonthSection(
                        month = month,
                        todayEpochDay = dashboard.todayEpochDay,
                        menstrualDays = menstrualDays,
                        fertileDays = fertileDays,
                        logsByDay = dashboard.logsByDay,
                        lon = dashboard.profile.longitude,
                        tz = dashboard.profile.timeZoneOffsetHours,
                        onSelectDate = onSelectDate
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showBackToToday,
            enter = fadeIn() + scaleIn(spring(stiffness = Spring.StiffnessMediumLow)),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 92.dp)
        ) {
            SmallFloatingActionButton(
                onClick = {
                    scope.launch { listState.animateScrollToItem(currentMonthIdx) }
                },
                containerColor = KalaColors.IndigoElevated,
                contentColor = KalaColors.RoseGold,
                elevation = FloatingActionButtonDefaults.elevation(4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Today, contentDescription = "Back to Today", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Today", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun MonthSection(
    month: MonthModel,
    todayEpochDay: Long,
    menstrualDays: Set<Long>,
    fertileDays: Set<Long>,
    logsByDay: Map<Long, com.kala.lunar.domain.model.DailyLogRecord>,
    lon: Double,
    tz: Double,
    onSelectDate: (Long) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = month.title,
            style = MaterialTheme.typography.titleMedium,
            color = KalaColors.RoseGold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
        )

        val totalCells = month.firstDayOffset + month.days.size
        val rows = (totalCells + 6) / 7

        for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val idx = r * 7 + c - month.firstDayOffset
                    if (idx < 0 || idx >= month.days.size) {
                        Spacer(modifier = Modifier.weight(1f).height(62.dp))
                    } else {
                        val epochDay = month.days[idx]
                        val lunar = remember(epochDay, lon, tz) {
                            MeeusLunarCalculator.calculateForDate(epochDay, lon, tz)
                        }
                        val isToday = epochDay == todayEpochDay
                        val isMenstrual = epochDay in menstrualDays
                        val isMenstrualPrev = (epochDay - 1) in menstrualDays && c > 0
                        val isMenstrualNext = (epochDay + 1) in menstrualDays && c < 6
                        val isFertile = epochDay in fertileDays
                        val log = logsByDay[epochDay]
                        val hasNoteOrSymptom = log != null && (
                            log.crampIntensity > 0 || log.clotCount > 0 ||
                                log.moodTags.isNotEmpty() || log.notes.isNotBlank() || log.isPreBleedSpotting
                            )

                        val dayNum = LocalDate.ofEpochDay(epochDay).dayOfMonth

                        val pillShape = when {
                            isMenstrual && isMenstrualPrev && isMenstrualNext -> RoundedCornerShape(0.dp)
                            isMenstrual && isMenstrualPrev -> RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
                            isMenstrual && isMenstrualNext -> RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
                            else -> RoundedCornerShape(16.dp)
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(62.dp)
                                .padding(vertical = 2.dp)
                                .clip(pillShape)
                                .background(
                                    if (isMenstrual) KalaColors.PhaseMenstrual.copy(alpha = 0.22f) else Color.Transparent
                                )
                                .then(
                                    if (isToday) {
                                        Modifier.border(1.3.dp, KalaColors.RoseGold, RoundedCornerShape(14.dp))
                                    } else Modifier
                                )
                                .clickable { onSelectDate(epochDay) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$dayNum",
                                    fontSize = 11.sp,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isToday) KalaColors.RoseGold else KalaColors.StarlightIvory
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                MoonPhaseDisk(
                                    phaseFraction = lunar.phaseFraction,
                                    size = 24.dp,
                                    litColor = if (isMenstrual) KalaColors.RoseGold else KalaColors.StarlightIvory,
                                    ringColor = if (isFertile) KalaColors.PhaseOvulatory else null,
                                    dottedRing = isFertile
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                log != null && log.clotCount > 0 -> KalaColors.PhaseMenstrual
                                                hasNoteOrSymptom -> KalaColors.PhaseFollicular
                                                else -> Color.Transparent
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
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
