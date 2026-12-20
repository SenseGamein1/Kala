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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.data.repository.CalendarMonthData
import com.kala.lunar.data.repository.KalaDashboardSnapshot
import com.kala.lunar.ui.theme.KalaColors
import com.kala.lunar.ui.theme.KalaDisplayFont
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

enum class CalendarFilter(val label: String) {
    ALL("All"),
    BLEED("Periods"),
    FERTILE("Fertile"),
    LOGGED("Logged")
}

@Composable
fun CosmicCalendarScreen(
    dashboard: KalaDashboardSnapshot,
    selectedEpochDay: Long?,
    onSelectDate: (Long) -> Unit
) {
    val months = dashboard.calendarMonths
    val currentMonthIdx = 9.coerceAtMost((months.size - 1).coerceAtLeast(0))
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = currentMonthIdx)
    val scope = rememberCoroutineScope()

    var activeFilter by remember { mutableStateOf(CalendarFilter.ALL) }
    var showCycleDayTag by remember { mutableStateOf(false) }

    val showBackToToday by remember {
        derivedStateOf { listState.firstVisibleItemIndex != currentMonthIdx }
    }

    val isDark = KalaColors.isDark
    val textMeasurer = rememberTextMeasurer()
    val normalDayLayouts = remember(textMeasurer, isDark) {
        val style = TextStyle(color = KalaColors.StarlightIvory.copy(alpha = 0.90f), fontSize = 11.sp)
        Array(32) { day -> textMeasurer.measure(day.toString(), style) }
    }
    val todayDayLayouts = remember(textMeasurer, isDark) {
        val style = TextStyle(color = KalaColors.RoseGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Array(32) { day -> textMeasurer.measure(day.toString(), style) }
    }
    val cycleDayLayouts = remember(textMeasurer, isDark) {
        val style = TextStyle(color = KalaColors.LavenderMuted, fontSize = 8.5.sp, fontWeight = FontWeight.Medium)
        Array(46) { d -> textMeasurer.measure("D$d", style) }
    }

    val activeCycleStart = dashboard.prediction.activeCycleStartEpochDay
    val expectedLen = dashboard.prediction.expectedCycleLength.coerceAtLeast(21)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KalaColors.ObsidianBg.copy(alpha = 0.92f))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Lunar Calendar",
                        fontFamily = KalaDisplayFont,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KalaColors.StarlightIvory
                    )
                    Text(
                        text = if (showCycleDayTag) "Cycle Day ON" else "Cycle Day",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (showCycleDayTag) KalaColors.OnAccent else KalaColors.LavenderMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (showCycleDayTag) KalaColors.RoseGold else KalaColors.ChipSurface)
                            .border(0.7.dp, if (showCycleDayTag) KalaColors.RoseGold else KalaColors.IndigoBorder, RoundedCornerShape(12.dp))
                            .clickable { showCycleDayTag = !showCycleDayTag }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CalendarFilter.entries.forEach { f ->
                        val sel = activeFilter == f
                        Text(
                            text = f.label,
                            fontSize = 11.sp,
                            fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (sel) KalaColors.OnAccent else KalaColors.LavenderMuted,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) KalaColors.RoseGold else KalaColors.ChipSurface)
                                .clickable { activeFilter = f }
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    months.forEachIndexed { index, m ->
                        val shortTitle = m.title.take(3) + " '" + m.title.takeLast(2)
                        val isCurrentVisible = listState.firstVisibleItemIndex == index
                        Text(
                            text = shortTitle,
                            fontSize = 11.sp,
                            color = if (isCurrentVisible) KalaColors.PhaseOvulatory else KalaColors.LavenderDim,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(KalaColors.VelvetSurface)
                                .border(0.6.dp, if (isCurrentVisible) KalaColors.PhaseOvulatory.copy(alpha = 0.55f) else KalaColors.IndigoBorder, RoundedCornerShape(12.dp))
                                .clickable { scope.launch { listState.animateScrollToItem(index) } }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LegendDot(KalaColors.PhaseMenstrual, "Actual Period", filled = true)
                    LegendDot(KalaColors.PhaseMenstrual.copy(alpha = 0.42f), "Est. Period", filled = false)
                    LegendDot(KalaColors.PhaseOvulatory, "Fertile", filled = true)
                    LegendDot(KalaColors.PhaseFollicular, "Pre-Bleed / Note", filled = true)
                    LegendDot(Color(0xFFE13C5E), "Clots", filled = true)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelMedium,
                            color = KalaColors.LavenderDim,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(
                    items = months,
                    key = { it.yearMonthKey }
                ) { month ->
                    SingleCanvasMonthSection(
                        month = month,
                        todayEpochDay = dashboard.todayEpochDay,
                        selectedEpochDay = selectedEpochDay,
                        activeFilter = activeFilter,
                        showCycleDayTag = showCycleDayTag,
                        activeCycleStart = activeCycleStart,
                        expectedLen = expectedLen,
                        normalDayLayouts = normalDayLayouts,
                        todayDayLayouts = todayDayLayouts,
                        cycleDayLayouts = cycleDayLayouts,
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
                .padding(end = 18.dp, bottom = 100.dp)
        ) {
            SmallFloatingActionButton(
                onClick = { scope.launch { listState.animateScrollToItem(currentMonthIdx) } },
                containerColor = KalaColors.IndigoElevated,
                contentColor = KalaColors.RoseGold,
                elevation = FloatingActionButtonDefaults.elevation(4.dp),
                modifier = Modifier.border(1.dp, KalaColors.RoseGold.copy(alpha = 0.45f), CircleShape)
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
private fun SingleCanvasMonthSection(
    month: CalendarMonthData,
    todayEpochDay: Long,
    selectedEpochDay: Long?,
    activeFilter: CalendarFilter,
    showCycleDayTag: Boolean,
    activeCycleStart: Long?,
    expectedLen: Int,
    normalDayLayouts: Array<TextLayoutResult>,
    todayDayLayouts: Array<TextLayoutResult>,
    cycleDayLayouts: Array<TextLayoutResult>,
    onSelectDate: (Long) -> Unit
) {
    val totalCells = month.firstDayOffset + month.epochDays.size
    val rows = (totalCells + 6) / 7
    val rowHeightDp = 70.dp
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) }
    val actualFill = KalaColors.PhaseMenstrual.copy(alpha = if (KalaColors.isDark) 0.28f else 0.22f)
    val predictedStrokeCol = KalaColors.PhaseMenstrual.copy(alpha = 0.58f)
    val predictedFill = KalaColors.PhaseMenstrual.copy(alpha = if (KalaColors.isDark) 0.11f else 0.08f)
    val moonDark = KalaColors.IndigoCard

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = month.title,
                fontFamily = KalaDisplayFont,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = KalaColors.RoseGold
            )
            if (month.monthSummary.isNotBlank()) {
                Text(
                    text = month.monthSummary,
                    fontSize = 10.5.sp,
                    color = KalaColors.LavenderMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(KalaColors.ChipSurface)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(rowHeightDp * rows)
                .pointerInput(month.yearMonthKey) {
                    detectTapGestures { offset ->
                        val cellW = size.width / 7f
                        val cellH = size.height / rows.toFloat()
                        val col = (offset.x / cellW).toInt().coerceIn(0, 6)
                        val row = (offset.y / cellH).toInt().coerceIn(0, rows - 1)
                        val dayIdx = row * 7 + col - month.firstDayOffset
                        if (dayIdx in month.epochDays.indices) {
                            onSelectDate(month.epochDays[dayIdx])
                        }
                    }
                }
                .drawWithCache {
                    val cellW = size.width / 7f
                    val cellH = size.height / rows.toFloat()
                    val moonR = 11.dp.toPx()
                    val fertileRingR = 14.5.dp.toPx()
                    val cornerR = CornerRadius(15.dp.toPx(), 15.dp.toPx())
                    val dayCount = month.epochDays.size
                    val padV = 4.dp.toPx()

                    fun buildRibbonPath(flags: BooleanArray): Path = Path().apply {
                        for (i in 0 until dayCount) {
                            if (!flags[i]) continue
                            val cellIndex = i + month.firstDayOffset
                            val r = cellIndex / 7
                            val c = cellIndex % 7
                            val left = c * cellW + 1.dp.toPx()
                            val right = (c + 1) * cellW - 1.dp.toPx()
                            val top = r * cellH + padV
                            val bot = (r + 1) * cellH - padV
                            val prevSameRow = i > 0 && flags[i - 1] && c > 0
                            val nextSameRow = i < dayCount - 1 && flags[i + 1] && c < 6
                            val leftRad = if (prevSameRow) CornerRadius.Zero else cornerR
                            val rightRad = if (nextSameRow) CornerRadius.Zero else cornerR
                            addRoundRect(
                                RoundRect(
                                    rect = Rect(if (prevSameRow) c * cellW else left, top, if (nextSameRow) (c + 1) * cellW else right, bot),
                                    topLeft = leftRad,
                                    bottomLeft = leftRad,
                                    topRight = rightRad,
                                    bottomRight = rightRad
                                )
                            )
                        }
                    }

                    val actualRibbon = buildRibbonPath(month.menstrualActualFlags)
                    val predictedRibbon = buildRibbonPath(month.menstrualPredictedFlags)

                    onDrawBehind {
                        if (activeFilter == CalendarFilter.ALL || activeFilter == CalendarFilter.BLEED) {
                            // Soft "Confidence Mist" horizontal gradient glowing brightest on midpoint of each predicted run
                            var idx = 0
                            while (idx < dayCount) {
                                if (!month.menstrualPredictedFlags[idx]) {
                                    idx++
                                    continue
                                }
                                val rowIdx = (idx + month.firstDayOffset) / 7
                                val runStart = idx
                                while (idx + 1 < dayCount &&
                                    month.menstrualPredictedFlags[idx + 1] &&
                                    ((idx + 1 + month.firstDayOffset) / 7) == rowIdx
                                ) {
                                    idx++
                                }
                                val runEnd = idx
                                val cStart = (runStart + month.firstDayOffset) % 7
                                val cEnd = (runEnd + month.firstDayOffset) % 7
                                val left = cStart * cellW + 1.dp.toPx()
                                val right = (cEnd + 1) * cellW - 1.dp.toPx()
                                val top = rowIdx * cellH + padV
                                val bot = (rowIdx + 1) * cellH - padV
                                val mistBrush = Brush.horizontalGradient(
                                    colors = listOf(
                                        KalaColors.PhaseMenstrual.copy(alpha = if (KalaColors.isDark) 0.05f else 0.04f),
                                        KalaColors.PhaseMenstrual.copy(alpha = if (KalaColors.isDark) 0.28f else 0.21f),
                                        KalaColors.PhaseMenstrual.copy(alpha = if (KalaColors.isDark) 0.05f else 0.04f)
                                    ),
                                    startX = left,
                                    endX = right
                                )
                                drawRoundRect(
                                    brush = mistBrush,
                                    topLeft = Offset(left, top),
                                    size = Size(right - left, bot - top),
                                    cornerRadius = cornerR
                                )
                                idx++
                            }
                            drawPath(predictedRibbon, color = predictedStrokeCol.copy(alpha = 0.34f), style = Stroke(width = 0.85.dp.toPx(), pathEffect = dashEffect))
                            drawPath(actualRibbon, color = actualFill)
                        }

                        for (i in 0 until dayCount) {
                            val cellIndex = i + month.firstDayOffset
                            val r = cellIndex / 7
                            val c = cellIndex % 7
                            val left = c * cellW
                            val top = r * cellH
                            val cx = left + cellW / 2f

                            val eDay = month.epochDays[i]
                            val isToday = eDay == todayEpochDay
                            val isSelected = selectedEpochDay != null && eDay == selectedEpochDay
                            val isActual = month.menstrualActualFlags[i]
                            val isPred = month.menstrualPredictedFlags[i]
                            val isFertile = month.fertileFlags[i]
                            val noteFlag = month.noteFlags[i].toInt()

                            val dimmed = when (activeFilter) {
                                CalendarFilter.ALL -> false
                                CalendarFilter.BLEED -> !isActual && !isPred
                                CalendarFilter.FERTILE -> !isFertile
                                CalendarFilter.LOGGED -> noteFlag == 0
                            }
                            val cellAlpha = if (dimmed) 0.24f else 1f

                            if (isToday || isSelected) {
                                val pad = 2.dp.toPx()
                                val borderColor = if (isSelected) KalaColors.PhaseOvulatory else KalaColors.RoseGold
                                drawRoundRect(
                                    color = borderColor.copy(alpha = 0.14f),
                                    topLeft = Offset(left + pad, top + pad + 1.dp.toPx()),
                                    size = Size(cellW - pad * 2f, cellH - pad * 2f - 2.dp.toPx()),
                                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                                )
                                drawRoundRect(
                                    color = borderColor,
                                    topLeft = Offset(left + pad, top + pad + 1.dp.toPx()),
                                    size = Size(cellW - pad * 2f, cellH - pad * 2f - 2.dp.toPx()),
                                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                                    style = Stroke(width = 1.4.dp.toPx())
                                )
                            }

                            val dNum = month.dayNumbers[i].coerceIn(1, 31)
                            val layout = if (isToday) todayDayLayouts[dNum] else normalDayLayouts[dNum]
                            drawText(
                                textLayoutResult = layout,
                                topLeft = Offset(cx - layout.size.width / 2f, top + 6.dp.toPx()),
                                alpha = cellAlpha
                            )

                            val moonCy = top + 36.dp.toPx()
                            if (isFertile && (activeFilter == CalendarFilter.ALL || activeFilter == CalendarFilter.FERTILE)) {
                                drawCircle(
                                    color = KalaColors.PhaseOvulatory.copy(alpha = cellAlpha),
                                    radius = fertileRingR,
                                    center = Offset(cx, moonCy),
                                    style = Stroke(width = 1.4.dp.toPx(), pathEffect = dashEffect)
                                )
                            }

                            val litColor = (if (isActual) KalaColors.RoseGold else KalaColors.StarlightIvory).copy(alpha = cellAlpha)
                            val darkCol = moonDark.copy(alpha = cellAlpha)
                            drawCircle(color = darkCol, radius = moonR, center = Offset(cx, moonCy))

                            val pf = month.phaseFractions[i].toDouble()
                            val cosPhase = cos(pf * 2.0 * PI).toFloat()
                            val waxing = pf <= 0.5
                            val rx = moonR * abs(cosPhase)
                            val moonRect = Rect(cx - moonR, moonCy - moonR, cx + moonR, moonCy + moonR)
                            val ovalTopLeft = Offset(cx - rx, moonCy - moonR)
                            val ovalSize = Size(rx * 2f, moonR * 2f)

                            if (waxing) {
                                drawArc(litColor, -90f, 180f, true, moonRect.topLeft, moonRect.size)
                                drawOval(if (cosPhase >= 0f) darkCol else litColor, ovalTopLeft, ovalSize)
                            } else {
                                drawArc(litColor, 90f, 180f, true, moonRect.topLeft, moonRect.size)
                                drawOval(if (cosPhase >= 0f) darkCol else litColor, ovalTopLeft, ovalSize)
                            }

                            // Clean bottom marker zone (never collides with ribbon borders!)
                            val markerY = top + cellH - 12.dp.toPx()
                            if (showCycleDayTag && activeCycleStart != null) {
                                val rawDiff = (eDay - activeCycleStart).toInt()
                                val cDay = (((rawDiff % expectedLen) + expectedLen) % expectedLen) + 1
                                val cLayout = cycleDayLayouts[cDay.coerceIn(1, 45)]
                                drawText(
                                    textLayoutResult = cLayout,
                                    topLeft = Offset(cx - cLayout.size.width / 2f, top + cellH - 18.dp.toPx()),
                                    alpha = cellAlpha
                                )
                            } else if (noteFlag > 0) {
                                val dotColor = when (noteFlag) {
                                    2 -> Color(0xFFE13C5E) // Clots logged
                                    3 -> KalaColors.PhaseFollicular // Pre-bleed spotting/cramps
                                    else -> KalaColors.PhaseFollicular
                                }
                                drawCircle(
                                    color = dotColor.copy(alpha = cellAlpha),
                                    radius = if (noteFlag == 2) 3.0.dp.toPx() else 2.3.dp.toPx(),
                                    center = Offset(cx, markerY)
                                )
                                if (noteFlag == 2) {
                                    drawCircle(
                                        color = KalaColors.StarlightIvory.copy(alpha = cellAlpha),
                                        radius = 1.1.dp.toPx(),
                                        center = Offset(cx, markerY)
                                    )
                                }
                            }
                        }
                    }
                }
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String, filled: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (filled) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .border(1.3.dp, color, CircleShape)
            )
        }
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, fontSize = 11.sp, color = KalaColors.LavenderMuted, maxLines = 1)
    }
}
