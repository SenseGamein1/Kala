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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.data.repository.CalendarMonthData
import com.kala.lunar.data.repository.KalaDashboardSnapshot
import com.kala.lunar.ui.theme.KalaColors
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

enum class CalendarFilter(val label: String) {
    ALL("All"),
    BLEED("Bleed"),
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
        val style = TextStyle(color = KalaColors.StarlightIvory.copy(alpha = 0.88f), fontSize = 11.sp)
        Array(32) { day -> textMeasurer.measure(day.toString(), style) }
    }
    val todayDayLayouts = remember(textMeasurer, isDark) {
        val style = TextStyle(color = KalaColors.RoseGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Array(32) { day -> textMeasurer.measure(day.toString(), style) }
    }
    val cycleDayLayouts = remember(textMeasurer, isDark) {
        val style = TextStyle(color = KalaColors.LavenderDim, fontSize = 8.5.sp)
        Array(46) { d -> textMeasurer.measure("D$d", style) }
    }

    val activeCycleStart = dashboard.prediction.activeCycleStartEpochDay
    val expectedLen = dashboard.prediction.expectedCycleLength.coerceAtLeast(21)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KalaColors.ObsidianBg)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cosmic Lunar Calendar",
                        fontFamily = FontFamily.Serif,
                        fontSize = 23.sp,
                        color = KalaColors.StarlightIvory
                    )
                    Text(
                        text = if (showCycleDayTag) "D1.. ON" else "Cycle Day",
                        fontSize = 11.sp,
                        color = if (showCycleDayTag) KalaColors.RoseGold else KalaColors.LavenderMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(KalaColors.ChipSurface)
                            .border(0.7.dp, if (showCycleDayTag) KalaColors.RoseGold else KalaColors.IndigoBorder, RoundedCornerShape(12.dp))
                            .clickable { showCycleDayTag = !showCycleDayTag }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Filter Chips + Quick Month Jump Strip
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
                                .padding(horizontal = 10.dp, vertical = 5.dp)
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
                                .border(0.6.dp, if (isCurrentVisible) KalaColors.PhaseOvulatory.copy(alpha = 0.5f) else KalaColors.IndigoBorder, RoundedCornerShape(12.dp))
                                .clickable { scope.launch { listState.animateScrollToItem(index) } }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    LegendDot(KalaColors.PhaseMenstrual, "Menstrual / Predicted")
                    LegendDot(KalaColors.PhaseOvulatory, "Fertile Halo")
                    LegendDot(KalaColors.PhaseFollicular, "Logged Note")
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
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 108.dp),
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
                .padding(end = 18.dp, bottom = 96.dp)
        ) {
            SmallFloatingActionButton(
                onClick = { scope.launch { listState.animateScrollToItem(currentMonthIdx) } },
                containerColor = KalaColors.IndigoElevated,
                contentColor = KalaColors.RoseGold,
                elevation = FloatingActionButtonDefaults.elevation(4.dp),
                modifier = Modifier.border(1.dp, KalaColors.RoseGold.copy(alpha = 0.4f), CircleShape)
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
    val rowHeightDp = 64.dp
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 8f)) }
    val menstrualFill = remember { KalaColors.PhaseMenstrual.copy(alpha = 0.22f) }
    val moonDark = KalaColors.IndigoCard

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = month.title,
            fontFamily = FontFamily.Serif,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            color = KalaColors.RoseGold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
        )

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
                    val fertileRingR = 14.dp.toPx()
                    val cornerR = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                    val dayCount = month.epochDays.size

                    val ribbonPath = Path().apply {
                        for (i in 0 until dayCount) {
                            if (!month.menstrualFlags[i]) continue
                            val cellIndex = i + month.firstDayOffset
                            val r = cellIndex / 7
                            val c = cellIndex % 7
                            val left = c * cellW
                            val top = r * cellH
                            val prevSameRow = i > 0 && month.menstrualFlags[i - 1] && c > 0
                            val nextSameRow = i < dayCount - 1 && month.menstrualFlags[i + 1] && c < 6
                            val padV = 2.dp.toPx()
                            val leftRad = if (prevSameRow) CornerRadius.Zero else cornerR
                            val rightRad = if (nextSameRow) CornerRadius.Zero else cornerR
                            addRoundRect(
                                RoundRect(
                                    rect = Rect(left, top + padV, left + cellW, top + cellH - padV),
                                    topLeft = leftRad,
                                    bottomLeft = leftRad,
                                    topRight = rightRad,
                                    bottomRight = rightRad
                                )
                            )
                        }
                    }

                    onDrawBehind {
                        if (activeFilter == CalendarFilter.ALL || activeFilter == CalendarFilter.BLEED) {
                            drawPath(ribbonPath, color = menstrualFill)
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
                            val isMenstrual = month.menstrualFlags[i]
                            val isFertile = month.fertileFlags[i]
                            val noteFlag = month.noteFlags[i]

                            val dimmed = when (activeFilter) {
                                CalendarFilter.ALL -> false
                                CalendarFilter.BLEED -> !isMenstrual
                                CalendarFilter.FERTILE -> !isFertile
                                CalendarFilter.LOGGED -> noteFlag.toInt() == 0
                            }
                            val cellAlpha = if (dimmed) 0.25f else 1f

                            if (isToday || isSelected) {
                                val pad = 2.dp.toPx()
                                val borderColor = if (isSelected) KalaColors.PhaseOvulatory else KalaColors.RoseGold
                                drawRoundRect(
                                    color = borderColor.copy(alpha = 0.12f),
                                    topLeft = Offset(left + pad, top + pad),
                                    size = Size(cellW - pad * 2f, cellH - pad * 2f),
                                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                                )
                                drawRoundRect(
                                    color = borderColor,
                                    topLeft = Offset(left + pad, top + pad),
                                    size = Size(cellW - pad * 2f, cellH - pad * 2f),
                                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                                    style = Stroke(width = 1.3.dp.toPx())
                                )
                            }

                            val dNum = month.dayNumbers[i].coerceIn(1, 31)
                            val layout = if (isToday) todayDayLayouts[dNum] else normalDayLayouts[dNum]
                            drawText(
                                textLayoutResult = layout,
                                topLeft = Offset(cx - layout.size.width / 2f, top + 4.dp.toPx()),
                                alpha = cellAlpha
                            )

                            val moonCy = top + 33.dp.toPx()
                            if (isFertile && (activeFilter == CalendarFilter.ALL || activeFilter == CalendarFilter.FERTILE)) {
                                drawCircle(
                                    color = KalaColors.PhaseOvulatory.copy(alpha = cellAlpha),
                                    radius = fertileRingR,
                                    center = Offset(cx, moonCy),
                                    style = Stroke(width = 1.3.dp.toPx(), pathEffect = dashEffect)
                                )
                            }

                            val litColor = (if (isMenstrual) KalaColors.RoseGold else KalaColors.StarlightIvory).copy(alpha = cellAlpha)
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

                            if (showCycleDayTag && activeCycleStart != null) {
                                val rawDiff = (eDay - activeCycleStart).toInt()
                                val cDay = (((rawDiff % expectedLen) + expectedLen) % expectedLen) + 1
                                val cLayout = cycleDayLayouts[cDay.coerceIn(1, 45)]
                                drawText(
                                    textLayoutResult = cLayout,
                                    topLeft = Offset(cx - cLayout.size.width / 2f, top + cellH - 13.dp.toPx()),
                                    alpha = cellAlpha
                                )
                            } else if (noteFlag > 0) {
                                drawCircle(
                                    color = (if (noteFlag.toInt() == 2) KalaColors.PhaseMenstrual else KalaColors.PhaseFollicular).copy(alpha = cellAlpha),
                                    radius = 2.1.dp.toPx(),
                                    center = Offset(cx, top + cellH - 6.dp.toPx())
                                )
                            }
                        }
                    }
                }
        )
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
