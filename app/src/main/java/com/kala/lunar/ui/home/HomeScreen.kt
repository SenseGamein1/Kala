package com.kala.lunar.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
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
import com.kala.lunar.domain.ai.CareKnowledgeEngine
import com.kala.lunar.domain.astronomy.MeeusLunarCalculator
import com.kala.lunar.domain.model.AiAssistantResponse
import com.kala.lunar.domain.model.AiProposedAction
import com.kala.lunar.domain.model.AppMode
import com.kala.lunar.domain.model.HormonePoint
import com.kala.lunar.domain.model.TimelineDayForecast
import com.kala.lunar.ui.components.AiCommandDock
import com.kala.lunar.ui.components.HeroLunarOrb
import com.kala.lunar.ui.theme.KalaColors
import com.kala.lunar.ui.theme.accentColor
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    dashboard: KalaDashboardSnapshot,
    aiQuery: String,
    isAiThinking: Boolean,
    isRefreshingWisdom: Boolean,
    aiResponse: AiAssistantResponse?,
    autoLodgedUndoLabel: String?,
    previewEpochDay: Long?,
    onSelectPreviewDate: (Long?) -> Unit,
    onUndoAutoLodge: () -> Unit,
    onDismissAutoLodge: () -> Unit,
    onAiQueryChange: (String) -> Unit,
    onAiSubmit: (String) -> Unit,
    onConfirmAiActions: (List<AiProposedAction>) -> Unit,
    onDismissAiResponse: () -> Unit,
    onOpenChatDrawer: () -> Unit,
    onOpenAiSetup: () -> Unit,
    onRefreshWisdom: () -> Unit,
    onIncrementHydration: () -> Unit,
    onOpenCheckInMessages: () -> Unit,
    onOpenQuickLog: (Long) -> Unit,
    onOpenBreathing: () -> Unit,
    onOpenShareStudio: () -> Unit,
    onOpenProfileSheet: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenDoctorBrief: () -> Unit
) {
    val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d") }
    val fullDateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d") }
    val todayDay = dashboard.todayEpochDay
    val effectiveDay = previewEpochDay ?: todayDay
    val isTimeTraveling = effectiveDay != todayDay

    val timeline = remember(effectiveDay, dashboard.cycles, dashboard.logsByDay, dashboard.prediction, dashboard.profile) {
        val lunar = MeeusLunarCalculator.calculateForDate(
            epochDay = effectiveDay,
            longitudeDeg = dashboard.profile.longitude,
            timeZoneOffsetHours = dashboard.profile.timeZoneOffsetHours
        )
        CareKnowledgeEngine.buildTimelineForecast(
            targetEpochDay = effectiveDay,
            todayEpochDay = todayDay,
            cycles = dashboard.cycles,
            logsByDay = dashboard.logsByDay,
            profile = dashboard.profile,
            prediction = dashboard.prediction,
            lunar = lunar
        )
    }

    val displayPrediction = dashboard.prediction.copy(
        currentCycleDay = timeline.cycleDay,
        activePhase = timeline.phase
    )
    val phaseColor = timeline.phase.accentColor()
    val todayLog = dashboard.logsByDay[todayDay]
    val cupsToday = todayLog?.hydrationCups ?: 0
    val goalCups = dashboard.hydrationGoalCups

    var showDatePicker by remember { mutableStateOf(false) }
    var showAvoidCheat by remember { mutableStateOf(false) }

    val cardBrush = Brush.verticalGradient(colors = listOf(KalaColors.CardTop, KalaColors.CardBottom))

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.ofEpochDay(effectiveDay).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        val picked = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        onSelectPreviewDate(if (picked == todayDay) null else picked)
                    }
                    showDatePicker = false
                }) { Text("Jump Timeline", color = KalaColors.RoseGold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = KalaColors.LavenderMuted)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Refined Celestial Header
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).clickable(onClick = onOpenProfileSheet)) {
                    Text(
                        text = dashboard.settings.activeIconStyle.title,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Normal,
                        fontSize = 27.sp,
                        letterSpacing = 0.5.sp,
                        color = KalaColors.StarlightIvory
                    )
                    val distShort = if (dashboard.profile.distance == com.kala.lunar.domain.model.CompanionDistance.LONG_DISTANCE) "Long-Dist" else "Nearby"
                    val modeSub = if (dashboard.profile.mode == AppMode.COMPANION) {
                        "Companion • Age ${dashboard.profile.exactAge} • $distShort"
                    } else {
                        "Self Mode • Age ${dashboard.profile.exactAge}"
                    }
                    Text(
                        text = modeSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = KalaColors.LavenderMuted,
                        maxLines = 1
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    HeaderIconButton(icon = Icons.AutoMirrored.Rounded.HelpOutline, desc = "Setup & Guide", tint = KalaColors.LavenderMuted, onClick = onOpenGuide)
                    HeaderIconButton(icon = Icons.Rounded.Tune, desc = "Profile", tint = KalaColors.LavenderMuted, onClick = onOpenProfileSheet)
                    HeaderIconButton(icon = Icons.Rounded.IosShare, desc = "Share Summary", tint = KalaColors.RoseGold, borderColor = KalaColors.RoseGold.copy(alpha = 0.4f), onClick = onOpenShareStudio)
                }
            }
        }

        // 2. Top AI Command & Auto-Lodge Dock
        item(key = "ai_dock") {
            AiCommandDock(
                query = aiQuery,
                isThinking = isAiThinking,
                cloudAiEnabled = dashboard.settings.cloudAiEnabled,
                response = aiResponse,
                autoLodgedUndoLabel = autoLodgedUndoLabel,
                onUndoAutoLodge = onUndoAutoLodge,
                onDismissAutoLodge = onDismissAutoLodge,
                onQueryChange = onAiQueryChange,
                onSubmit = onAiSubmit,
                onConfirmActions = onConfirmAiActions,
                onDismissResponse = onDismissAiResponse,
                onOpenChatDrawer = onOpenChatDrawer,
                onOpenAiSetup = onOpenAiSetup
            )
        }

        // 3. Living Lunar Astrolabe Orb (syncs live with Time-Travel date!)
        item(key = "hero_orb") {
            HeroLunarOrb(
                prediction = displayPrediction,
                lunar = timeline.lunar,
                onTapBreathing = onOpenBreathing
            )
        }

        // 4. Unified Interactive Hormone Graph + Past/Today/Future Time-Travel Slider
        item(key = "hormone_timeline_slider") {
            HormoneTimelineSliderCard(
                dashboard = dashboard,
                timeline = timeline,
                effectiveDay = effectiveDay,
                todayDay = todayDay,
                phaseColor = phaseColor,
                isTimeTraveling = isTimeTraveling,
                fullDateFmt = fullDateFmt,
                dateFmt = dateFmt,
                cardBrush = cardBrush,
                onSelectDay = onSelectPreviewDate,
                onOpenDatePicker = { showDatePicker = true },
                onAskAboutDay = { dateStr ->
                    onAiSubmit("On $dateStr (Cycle Day ${timeline.cycleDay}, ${timeline.phase.title}), how is she likely feeling and what special should I plan?")
                }
            )
        }

        // 5. Compact 4-Tile Quick Essentials Bar
        item(key = "quick_essentials") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickEssentialTile(
                    icon = Icons.Rounded.EditNote,
                    label = if (isTimeTraveling) "Log Day" else "Log",
                    tint = KalaColors.RoseGold,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenQuickLog(effectiveDay) }
                )
                QuickEssentialTile(
                    icon = Icons.Rounded.WaterDrop,
                    label = "$cupsToday/$goalCups Cups",
                    tint = Color(0xFF5BAFD6),
                    modifier = Modifier.weight(1f),
                    onClick = onIncrementHydration
                )
                QuickEssentialTile(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    label = "Check-In",
                    tint = KalaColors.PhaseFollicular,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenCheckInMessages
                )
                QuickEssentialTile(
                    icon = Icons.Rounded.Air,
                    label = "Breathe",
                    tint = KalaColors.PhaseOvulatory,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenBreathing
                )
            }
        }

        // 6. Editorial Feeling Forecast + Do/Avoid Cheat-Sheet (updates with timeline date!)
        item(key = "feeling_forecast") {
            val tag = when {
                timeline.isPast -> "Past • ${LocalDate.ofEpochDay(effectiveDay).format(dateFmt)}"
                timeline.isFuture -> "Future • ${LocalDate.ofEpochDay(effectiveDay).format(dateFmt)}"
                else -> "Today"
            }
            val title = if (dashboard.profile.mode == AppMode.COMPANION) {
                "How She's Likely Feeling ($tag)"
            } else {
                "How You May Feel ($tag)"
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(cardBrush)
                    .border(0.8.dp, phaseColor.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, style = MaterialTheme.typography.labelMedium, color = phaseColor, modifier = Modifier.weight(1f))
                    // Compact Do vs Avoid toggle chip
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(KalaColors.ChipSurface)
                            .border(0.6.dp, KalaColors.IndigoBorder, RoundedCornerShape(12.dp))
                            .clickable { showAvoidCheat = !showAvoidCheat }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (showAvoidCheat) Icons.Rounded.DoNotDisturbOn else Icons.Rounded.CheckCircleOutline,
                            contentDescription = null,
                            tint = if (showAvoidCheat) KalaColors.PhaseMenstrual else KalaColors.PhaseOvulatory,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showAvoidCheat) "Avoid" else "Do List",
                            fontSize = 11.sp,
                            color = if (showAvoidCheat) KalaColors.PhaseMenstrual else KalaColors.PhaseOvulatory
                        )
                    }
                }
                Text(
                    text = timeline.feeling.headline,
                    fontFamily = FontFamily.Serif,
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    color = KalaColors.StarlightIvory
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val items = if (showAvoidCheat) timeline.avoidItems else timeline.doItems
                    val tint = if (showAvoidCheat) KalaColors.PhaseMenstrual else KalaColors.PhaseOvulatory
                    items.forEach { item ->
                        Text(
                            text = (if (showAvoidCheat) "✕ " else "✓ ") + item,
                            fontSize = 11.sp,
                            color = tint,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(tint.copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                HorizontalDivider(color = KalaColors.IndigoBorder, thickness = 0.6.dp)
                EditorialForecastRow("Physical", timeline.feeling.physicalEnergy)
                HorizontalDivider(color = KalaColors.IndigoBorder.copy(alpha = 0.5f), thickness = 0.5.dp)
                EditorialForecastRow("Emotional", timeline.feeling.emotionalBandwidth)
                HorizontalDivider(color = KalaColors.IndigoBorder.copy(alpha = 0.5f), thickness = 0.5.dp)
                EditorialForecastRow("Focus", timeline.feeling.cognitiveFocus)
            }
        }

        // 7. Thoughtful Things to Do (updates dynamically with timeline!)
        item(key = "thoughtful_actions") {
            val dateLabel = if (isTimeTraveling) "for ${LocalDate.ofEpochDay(effectiveDay).format(dateFmt)}" else "Today"
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, tint = KalaColors.RoseGold, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (dashboard.profile.mode == AppMode.COMPANION) "Thoughtful Things to Do $dateLabel" else "Gentle Self-Care $dateLabel",
                        fontFamily = FontFamily.Serif,
                        fontSize = 19.sp,
                        color = KalaColors.StarlightIvory
                    )
                }

                timeline.actions.forEach { action ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(cardBrush)
                            .border(0.7.dp, KalaColors.IndigoBorder, RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .width(3.dp)
                                .height(36.dp)
                                .clip(CircleShape)
                                .background(phaseColor)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(action.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Text(action.category, style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(action.description, style = MaterialTheme.typography.bodySmall, color = KalaColors.LavenderMuted)
                        }
                    }
                }
            }
        }

        // 8. Daily AI Tips, Cycle Science & Life Rhythm
        item(key = "daily_wisdom") {
            DailyWisdomSection(
                dashboard = dashboard,
                isRefreshing = isRefreshingWisdom,
                cardBrush = cardBrush,
                onRefresh = onRefreshWisdom,
                onOpenAiSetup = onOpenAiSetup
            )
        }

        // 9. Quiet Wellness Check-In (only when clinical threshold triggered)
        if (dashboard.redFlags.isNotEmpty()) {
            item(key = "red_flag_sentinel") {
                val topFlag = dashboard.redFlags.first()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(KalaColors.PhaseMenstrual.copy(alpha = if (KalaColors.isDark) 0.14f else 0.10f))
                        .border(0.8.dp, KalaColors.PhaseMenstrual.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, tint = KalaColors.PhaseMenstrual, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Quiet Wellness Check-In", style = MaterialTheme.typography.labelMedium, color = KalaColors.PhaseMenstrual)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(topFlag.title, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(topFlag.nextStep, style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(onClick = onOpenDoctorBrief, shape = RoundedCornerShape(14.dp)) {
                        Text("View Doctor Visit Brief", color = KalaColors.RoseGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun HormoneTimelineSliderCard(
    dashboard: KalaDashboardSnapshot,
    timeline: TimelineDayForecast,
    effectiveDay: Long,
    todayDay: Long,
    phaseColor: Color,
    isTimeTraveling: Boolean,
    fullDateFmt: DateTimeFormatter,
    dateFmt: DateTimeFormatter,
    cardBrush: Brush,
    onSelectDay: (Long?) -> Unit,
    onOpenDatePicker: () -> Unit,
    onAskAboutDay: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val curve = dashboard.hormoneCurve
    val totalDays = curve.size.coerceAtLeast(2)
    val sliderOffset = (effectiveDay - todayDay).toFloat().coerceIn(-60f, 60f)
    val activeStart = dashboard.prediction.activeCycleStartEpochDay ?: (todayDay - dashboard.prediction.currentCycleDay + 1)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(cardBrush)
            .border(
                0.9.dp,
                if (isTimeTraveling) phaseColor.copy(alpha = 0.65f) else KalaColors.IndigoBorder,
                RoundedCornerShape(22.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Back to Today pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = phaseColor, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = when {
                            timeline.isPast -> "Past Log • ${LocalDate.ofEpochDay(effectiveDay).format(fullDateFmt)}"
                            timeline.isFuture -> "Future Forecast • ${LocalDate.ofEpochDay(effectiveDay).format(fullDateFmt)}"
                            else -> "Hormone Rhythm • Today"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = phaseColor
                    )
                    Text(
                        text = "E ${(timeline.hormonePoint.estrogenNormalized * 100).roundToInt()}% • P ${(timeline.hormonePoint.progesteroneNormalized * 100).roundToInt()}% • LH ${(timeline.hormonePoint.lhNormalized * 100).roundToInt()}%",
                        fontSize = 11.sp,
                        color = KalaColors.LavenderMuted
                    )
                }
            }
            AnimatedVisibility(visible = isTimeTraveling, enter = fadeIn(), exit = fadeOut()) {
                Text(
                    text = "Back to Today",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KalaColors.OnAccent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(KalaColors.RoseGold)
                        .clickable { onSelectDay(null) }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        // Cached Spline Chart with live scrub cursor
        if (curve.isNotEmpty()) {
            val activeCycleDay = timeline.cycleDay.coerceIn(1, totalDays)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .pointerInput(totalDays, activeStart) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width).coerceIn(0f, 1f)
                            val pickedCycleDay = (frac * (totalDays - 1)).roundToInt() + 1
                            val targetDay = activeStart + (pickedCycleDay - 1)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectDay(if (targetDay == todayDay) null else targetDay)
                        }
                    }
                    .pointerInput(totalDays, activeStart) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                            val pickedCycleDay = (frac * (totalDays - 1)).roundToInt() + 1
                            val targetDay = activeStart + (pickedCycleDay - 1)
                            if (targetDay != effectiveDay) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectDay(if (targetDay == todayDay) null else targetDay)
                            }
                        }
                    }
            ) {
                val estColor = KalaColors.PhaseOvulatory
                val progColor = KalaColors.PhaseLuteal
                val lhColor = KalaColors.PhaseFollicular
                val gridColor = KalaColors.IndigoBorder.copy(alpha = 0.4f)

                // GPU-cached static splines & area gradients
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val padTop = 8.dp.toPx()
                            val padBot = 10.dp.toPx()
                            val chartH = size.height - padTop - padBot
                            val baseLineY = padTop + chartH
                            val stepX = size.width / (totalDays - 1).toFloat()

                            fun buildSpline(sel: (HormonePoint) -> Float): Pair<Path, Path> {
                                val pts = curve.mapIndexed { idx, pt ->
                                    Offset(idx * stepX, padTop + chartH * (1f - sel(pt)))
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
                            val estBrush = Brush.verticalGradient(listOf(estColor.copy(alpha = 0.22f), Color.Transparent), padTop, baseLineY)
                            val progBrush = Brush.verticalGradient(listOf(progColor.copy(alpha = 0.20f), Color.Transparent), padTop, baseLineY)

                            onDrawBehind {
                                listOf(0.33f, 0.66f).forEach { frac ->
                                    val y = padTop + chartH * frac
                                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 0.7.dp.toPx())
                                }
                                drawPath(estFill, estBrush)
                                drawPath(progFill, progBrush)
                                drawPath(estLine, estColor, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
                                drawPath(progLine, progColor, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
                                drawPath(lhLine, lhColor, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
                            }
                        }
                )

                // Ultra-light live cursor overlay
                val cursorColor = phaseColor
                val dotCore = KalaColors.StarlightIvory
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val padTop = 8.dp.toPx()
                    val padBot = 10.dp.toPx()
                    val chartH = size.height - padTop - padBot
                    val stepX = size.width / (totalDays - 1).toFloat()
                    val cursorX = (activeCycleDay - 1) * stepX
                    drawLine(
                        color = cursorColor.copy(alpha = 0.85f),
                        start = Offset(cursorX, 0f),
                        end = Offset(cursorX, size.height),
                        strokeWidth = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                    )
                    curve.getOrNull(activeCycleDay - 1)?.let { pt ->
                        val estY = padTop + chartH * (1f - pt.estrogenNormalized)
                        drawCircle(cursorColor.copy(alpha = 0.34f), radius = 8.dp.toPx(), center = Offset(cursorX, estY))
                        drawCircle(dotCore, radius = 3.6.dp.toPx(), center = Offset(cursorX, estY))
                    }
                }
            }

            // Cycle date tick labels beneath spline
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(0, totalDays / 3, (totalDays * 2) / 3, totalDays - 1).forEach { idx ->
                    val labelDate = LocalDate.ofEpochDay(activeStart + idx).format(dateFmt)
                    Text(labelDate, fontSize = 10.sp, color = KalaColors.LavenderDim)
                }
            }
        }

        // Unified sleek ±60-day Past ↔ Today ↔ Future Date Slider (no blocky M3 bar!)
        val sliderFrac = ((sliderOffset + 60f) / 120f).coerceIn(0f, 1f)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("-60d Past", fontSize = 10.sp, color = KalaColors.LavenderDim)
                Text("Slide to Time-Travel", fontSize = 10.sp, color = KalaColors.LavenderDim)
                Text("+60d Future", fontSize = 10.sp, color = KalaColors.LavenderDim)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .pointerInput(todayDay) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width).coerceIn(0f, 1f)
                            val dayDelta = (frac * 120f - 60f).roundToInt().toLong()
                            val target = todayDay + dayDelta
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectDay(if (target == todayDay) null else target)
                        }
                    }
                    .pointerInput(todayDay) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                            val dayDelta = (frac * 120f - 60f).roundToInt().toLong()
                            val target = todayDay + dayDelta
                            if (target != effectiveDay) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectDay(if (target == todayDay) null else target)
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                val trackBg = KalaColors.IndigoBorder
                val coreDot = KalaColors.StarlightIvory
                Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
                    val cy = size.height / 2f
                    val pad = 8.dp.toPx()
                    val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
                    val centerX = pad + usableW * 0.5f
                    val thumbX = pad + usableW * sliderFrac
                    // Delicate hairline track
                    drawLine(trackBg, Offset(pad, cy), Offset(pad + usableW, cy), 3.dp.toPx(), cap = StrokeCap.Round)
                    // Today center anchor tick
                    drawLine(KalaColors.LavenderMuted.copy(alpha = 0.55f), Offset(centerX, cy - 6.dp.toPx()), Offset(centerX, cy + 6.dp.toPx()), 1.4.dp.toPx())
                    // Active segment from Today -> selected date
                    drawLine(phaseColor, Offset(centerX, cy), Offset(thumbX, cy), 3.2.dp.toPx(), cap = StrokeCap.Round)
                    // Luminous pearl thumb
                    drawCircle(phaseColor.copy(alpha = 0.30f), radius = 10.dp.toPx(), center = Offset(thumbX, cy))
                    drawCircle(phaseColor, radius = 6.2.dp.toPx(), center = Offset(thumbX, cy))
                    drawCircle(coreDot, radius = 2.6.dp.toPx(), center = Offset(thumbX, cy))
                }
            }
        }

        // Quick Timeline Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            val quickDates = listOf(
                "-7d" to (todayDay - 7),
                "Yesterday" to (todayDay - 1),
                "Today" to todayDay,
                "+3d" to (todayDay + 3),
                "+7d" to (todayDay + 7),
                "Next Tide" to dashboard.prediction.predictedNextStartEpochDay
            )
            quickDates.forEach { (lbl, dayVal) ->
                val active = effectiveDay == dayVal
                Text(
                    text = lbl,
                    fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (active) KalaColors.OnAccent else KalaColors.LavenderMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) KalaColors.RoseGold else KalaColors.ChipSurface)
                        .clickable { onSelectDay(if (dayVal == todayDay) null else dayVal) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Text(
                text = "Pick Date…",
                fontSize = 11.sp,
                color = KalaColors.PhaseOvulatory,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(KalaColors.PhaseOvulatory.copy(alpha = 0.12f))
                    .border(0.6.dp, KalaColors.PhaseOvulatory.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenDatePicker)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        Text(
            text = timeline.contextCue,
            style = MaterialTheme.typography.bodySmall,
            color = KalaColors.LavenderMuted
        )

        if (isTimeTraveling) {
            val dateStr = LocalDate.ofEpochDay(effectiveDay).format(fullDateFmt)
            Text(
                text = "Ask AI how to plan for $dateStr →",
                style = MaterialTheme.typography.bodySmall,
                color = KalaColors.PhaseOvulatory,
                modifier = Modifier.clickable { onAskAboutDay(dateStr) }
            )
        }
    }
}

@Composable
private fun QuickEssentialTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(KalaColors.ChipSurface)
            .border(0.7.dp, KalaColors.IndigoBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Text(text = label, fontSize = 10.5.sp, color = KalaColors.StarlightIvory, maxLines = 1)
    }
}

@Composable
private fun DailyWisdomSection(
    dashboard: KalaDashboardSnapshot,
    isRefreshing: Boolean,
    cardBrush: Brush,
    onRefresh: () -> Unit,
    onOpenAiSetup: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val wisdom = dashboard.dailyWisdom
    val tabs = listOf("Today's Tip", "Cycle Fact", "Life & Rhythm")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(cardBrush)
            .border(0.8.dp, KalaColors.IndigoBorder, RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KalaColors.PhaseFollicular, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Daily AI Tips & Science",
                        fontFamily = FontFamily.Serif,
                        fontSize = 18.sp,
                        color = KalaColors.StarlightIvory
                    )
                    Text(wisdom.sourceLabel, fontSize = 11.sp, color = KalaColors.LavenderDim)
                }
            }

            if (isRefreshing) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = KalaColors.RoseGold)
            } else {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(KalaColors.ChipSurface)
                        .border(0.6.dp, KalaColors.IndigoBorder, RoundedCornerShape(14.dp))
                        .clickable(onClick = onRefresh)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh AI Wisdom", tint = KalaColors.RoseGold, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Refresh", fontSize = 11.sp, color = KalaColors.RoseGold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tabs.forEachIndexed { idx, label ->
                val active = selectedTab == idx
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (active) KalaColors.OnAccent else KalaColors.LavenderMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) KalaColors.RoseGold else KalaColors.ChipSurface)
                        .clickable { selectedTab = idx }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        val activeBody = when (selectedTab) {
            0 -> wisdom.todayTip
            1 -> wisdom.cycleFact
            else -> wisdom.lifeRhythmInsight
        }
        Text(text = activeBody, style = MaterialTheme.typography.bodyMedium, color = KalaColors.StarlightIvory)

        if (!dashboard.settings.cloudAiEnabled) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Link a free Gemini or OpenAI key for live AI-generated daily facts & tips →",
                style = MaterialTheme.typography.bodySmall,
                color = KalaColors.RoseGold,
                modifier = Modifier.clickable(onClick = onOpenAiSetup)
            )
        }
    }
}

@Composable
private fun HeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    tint: Color,
    borderColor: Color = KalaColors.IndigoBorder,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(KalaColors.ChipSurface)
            .border(0.8.dp, borderColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = desc, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun EditorialForecastRow(label: String, text: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            text = label.uppercase(),
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
            fontWeight = FontWeight.SemiBold,
            color = KalaColors.LavenderDim,
            modifier = Modifier
                .width(74.dp)
                .padding(top = 3.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = KalaColors.StarlightIvory,
            modifier = Modifier.weight(1f)
        )
    }
}
