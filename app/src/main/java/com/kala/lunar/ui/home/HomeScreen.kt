package com.kala.lunar.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.data.repository.KalaDashboardSnapshot
import com.kala.lunar.domain.ai.CareKnowledgeEngine
import com.kala.lunar.domain.astronomy.MeeusLunarCalculator
import com.kala.lunar.domain.model.AppMode
import com.kala.lunar.domain.model.CompanionDistance
import com.kala.lunar.domain.model.CyclePhase
import com.kala.lunar.domain.model.HormonePoint
import com.kala.lunar.domain.model.TimelineDayForecast
import com.kala.lunar.ui.components.AiCommandDock
import com.kala.lunar.ui.components.HeroLunarOrb
import com.kala.lunar.ui.components.KalaGlanceGlyph
import com.kala.lunar.ui.theme.KalaColors
import com.kala.lunar.ui.theme.KalaDisplayFont
import com.kala.lunar.ui.theme.accentColor
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private data class GlanceTileData(
    val id: String,
    val emoji: String,
    val label: String,
    val badge: String,
    val detail: String,
    val accent: Color,
    val isAiEnhanced: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    dashboard: KalaDashboardSnapshot,
    aiQuery: String,
    isAiThinking: Boolean,
    isRefreshingWisdom: Boolean,
    cloudAiConfigured: Boolean,
    chatTurnCount: Int,
    quickGlanceAiOverrides: Map<String, Pair<String, String>>,
    autoLodgedUndoLabel: String?,
    previewEpochDay: Long?,
    listState: LazyListState = rememberLazyListState(),
    onSelectPreviewDate: (Long?) -> Unit,
    onUndoAutoLodge: () -> Unit,
    onDismissAutoLodge: () -> Unit,
    onAiQueryChange: (String) -> Unit,
    onAiSubmit: (String) -> Unit,
    onOpenChatDrawer: () -> Unit,
    onOpenAiSetup: () -> Unit,
    onRefreshWisdom: () -> Unit,
    onRefreshQuickGlance: () -> Unit,
    onOpenCheckInMessages: () -> Unit,
    onOpenQuickLog: (Long) -> Unit,
    onOpenBreathing: () -> Unit,
    onOpenShareStudio: () -> Unit,
    onOpenSoakTimer: () -> Unit,
    onOpenReliefTracker: () -> Unit,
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
    val cardBrush = Brush.verticalGradient(colors = listOf(KalaColors.CardTop, KalaColors.CardBottom))

    var showDatePicker by remember { mutableStateOf(false) }
    var selectedFeelingId by remember { mutableStateOf<String?>(null) }
    var lastFeelingTile by remember { mutableStateOf<GlanceTileData?>(null) }
    var selectedCareId by remember { mutableStateOf<String?>(null) }
    var lastCareTile by remember { mutableStateOf<GlanceTileData?>(null) }
    var expandWisdom by remember { mutableStateOf(false) }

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
                }) { Text("Jump Date", color = KalaColors.RoseGold) }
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

    // Build visual Quick-Glance Feeling tiles (live AI override when available on Today!)
    val feelingTiles = remember(timeline, quickGlanceAiOverrides, isTimeTraveling, phaseColor) {
        val ai = if (!isTimeTraveling) quickGlanceAiOverrides else emptyMap()
        val energyEmoji = when (timeline.phase) {
            CyclePhase.MENSTRUAL -> "🫠"
            CyclePhase.FOLLICULAR -> "✨"
            CyclePhase.OVULATORY -> "🔥"
            CyclePhase.LUTEAL -> if (dashboard.prediction.daysUntilNextPeriod <= 5) "🌙" else "🌿"
        }
        val energyBadgeDefault = when (timeline.phase) {
            CyclePhase.MENSTRUAL -> "Soft"
            CyclePhase.FOLLICULAR -> "Rising"
            CyclePhase.OVULATORY -> "Peak"
            CyclePhase.LUTEAL -> if (dashboard.prediction.daysUntilNextPeriod <= 5) "Tender" else "Steady"
        }
        val moodEmoji = when (timeline.phase) {
            CyclePhase.MENSTRUAL -> "💗"
            CyclePhase.FOLLICULAR -> "😊"
            CyclePhase.OVULATORY -> "🥰"
            CyclePhase.LUTEAL -> "🫧"
        }
        val moodBadgeDefault = when (timeline.phase) {
            CyclePhase.MENSTRUAL -> "Cozy"
            CyclePhase.FOLLICULAR -> "Bright"
            CyclePhase.OVULATORY -> "Warm"
            CyclePhase.LUTEAL -> if (dashboard.prediction.daysUntilNextPeriod <= 5) "Sensitive" else "Calm"
        }
        val bodyEmoji = if ((timeline.actualLog?.crampIntensity ?: 0) >= 5 || timeline.phase == CyclePhase.MENSTRUAL) "🫶" else "🌸"
        val bodyBadgeDefault = when {
            (timeline.actualLog?.crampIntensity ?: 0) >= 5 -> "Cramps"
            timeline.phase == CyclePhase.MENSTRUAL -> "Rest"
            timeline.phase == CyclePhase.OVULATORY -> "Glow"
            else -> "Light"
        }
        listOf(
            GlanceTileData(
                id = "energy",
                emoji = energyEmoji,
                label = "Energy",
                badge = ai["energy"]?.first ?: energyBadgeDefault,
                detail = ai["energy"]?.second ?: timeline.feeling.physicalEnergy,
                accent = phaseColor,
                isAiEnhanced = ai.containsKey("energy")
            ),
            GlanceTileData(
                id = "mood",
                emoji = moodEmoji,
                label = "Mood",
                badge = ai["mood"]?.first ?: moodBadgeDefault,
                detail = ai["mood"]?.second ?: timeline.feeling.emotionalBandwidth,
                accent = KalaColors.PhaseMenstrual,
                isAiEnhanced = ai.containsKey("mood")
            ),
            GlanceTileData(
                id = "focus",
                emoji = "🧠",
                label = "Focus",
                badge = ai["focus"]?.first ?: if (timeline.phase == CyclePhase.FOLLICULAR || timeline.phase == CyclePhase.OVULATORY) "Sharp" else "Gentle",
                detail = ai["focus"]?.second ?: timeline.feeling.cognitiveFocus,
                accent = KalaColors.PhaseFollicular,
                isAiEnhanced = ai.containsKey("focus")
            ),
            GlanceTileData(
                id = "body",
                emoji = bodyEmoji,
                label = "Body",
                badge = ai["body"]?.first ?: bodyBadgeDefault,
                detail = ai["body"]?.second ?: timeline.contextCue,
                accent = KalaColors.PhaseOvulatory,
                isAiEnhanced = ai.containsKey("body")
            )
        )
    }

    val careTiles = remember(timeline, quickGlanceAiOverrides, isTimeTraveling) {
        val ai = if (!isTimeTraveling) quickGlanceAiOverrides else emptyMap()
        val firstAction = timeline.actions.getOrNull(0)
        val secondAction = timeline.actions.getOrNull(1)
        val thirdAction = timeline.actions.getOrNull(2)
        listOf(
            GlanceTileData(
                id = "warmth",
                emoji = "☕",
                label = "Warmth",
                badge = ai["warmth"]?.first ?: "Comfort",
                detail = ai["warmth"]?.second ?: (firstAction?.description ?: "Warm tea, gentle hydration & cozy rest."),
                accent = KalaColors.PhaseFollicular,
                isAiEnhanced = ai.containsKey("warmth")
            ),
            GlanceTileData(
                id = "call",
                emoji = if (dashboard.profile.distance == CompanionDistance.LONG_DISTANCE) "🎧" else "🤍",
                label = if (dashboard.profile.distance == CompanionDistance.LONG_DISTANCE) "Call Vibe" else "Presence",
                badge = ai["call"]?.first ?: if (timeline.phase == CyclePhase.MENSTRUAL || timeline.phase == CyclePhase.LUTEAL) "Quiet" else "Playful",
                detail = ai["call"]?.second ?: (secondAction?.description ?: "Low-pressure shared presence without rushing."),
                accent = KalaColors.PhaseLuteal,
                isAiEnhanced = ai.containsKey("call")
            ),
            GlanceTileData(
                id = "protect",
                emoji = "🛡️",
                label = "Protect",
                badge = ai["protect"]?.first ?: "Buffer",
                detail = ai["protect"]?.second ?: (thirdAction?.description ?: timeline.doItems.joinToString(" • ")),
                accent = KalaColors.PhaseOvulatory,
                isAiEnhanced = ai.containsKey("protect")
            ),
            GlanceTileData(
                id = "avoid",
                emoji = "🚫",
                label = "Avoid",
                badge = ai["avoid"]?.first ?: "Skip",
                detail = ai["avoid"]?.second ?: ("Try skipping: " + timeline.avoidItems.joinToString(" • ")),
                accent = KalaColors.PhaseMenstrual,
                isAiEnhanced = ai.containsKey("avoid")
            )
        )
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Minimal Signature Header
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).clickable(onClick = onOpenProfileSheet)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = dashboard.settings.activeIconStyle.title,
                            fontFamily = KalaDisplayFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 28.sp,
                            letterSpacing = 0.2.sp,
                            color = KalaColors.StarlightIvory
                        )
                        // Liquid-drop mini progress ring emerging smoothly as user scrolls past the Hero Orb
                        HeaderScrollProgressPill(
                            cycleDay = displayPrediction.currentCycleDay,
                            totalDays = displayPrediction.expectedCycleLength.coerceIn(21, 45),
                            phaseColor = phaseColor,
                            revealFraction = {
                                val idx = listState.firstVisibleItemIndex
                                if (idx >= 3) 1f else ((idx * 340f + listState.firstVisibleItemScrollOffset - 220f) / 360f).coerceIn(0f, 1f)
                            }
                        )
                    }
                    val distShort = if (dashboard.profile.distance == CompanionDistance.LONG_DISTANCE) "Long-Dist" else "Nearby"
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
                    HeaderIconButton(icon = Icons.Rounded.IosShare, desc = "Share Card", tint = KalaColors.RoseGold, borderColor = KalaColors.RoseGold.copy(alpha = 0.45f), onClick = onOpenShareStudio)
                }
            }
        }

        // 2. Seamless Unified AI Omni-Bar (submitting glides cleanly into full Chat drawer!)
        item(key = "ai_dock") {
            AiCommandDock(
                query = aiQuery,
                isThinking = isAiThinking,
                cloudAiConfigured = cloudAiConfigured,
                chatTurnCount = chatTurnCount,
                autoLodgedUndoLabel = autoLodgedUndoLabel,
                onUndoAutoLodge = onUndoAutoLodge,
                onDismissAutoLodge = onDismissAutoLodge,
                onQueryChange = onAiQueryChange,
                onSubmit = onAiSubmit,
                onOpenChatDrawer = onOpenChatDrawer,
                onOpenAiSetup = onOpenAiSetup
            )
        }

        // 3. Living Celestial Cycle Orb (tapping flips Day ↔ Moon/Tithi; gently responds to scroll!)
        item(key = "hero_orb") {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                HeroLunarOrb(
                    prediction = displayPrediction,
                    lunar = timeline.lunar,
                    scrollFraction = {
                        val idx = listState.firstVisibleItemIndex
                        if (idx > 2) 1f else ((idx * 340f + listState.firstVisibleItemScrollOffset) / 680f).coerceIn(0f, 1f)
                    },
                    onTapBreathing = onOpenBreathing
                )
                // 1-Line Poetic "Emotional Weather" (tuned dynamically to phase, symptoms & live AI!)
                val emotionalWeather = remember(timeline, quickGlanceAiOverrides, isTimeTraveling) {
                    val aiMoodLine = if (!isTimeTraveling) quickGlanceAiOverrides["mood"]?.second?.substringBefore(".")?.trim()?.takeIf { it.length in 16..76 } else null
                    when {
                        aiMoodLine != null -> aiMoodLine
                        (timeline.actualLog?.crampIntensity ?: 0) >= 5 -> "Low tide and tender — keep warmth close and pressure zero."
                        timeline.phase == CyclePhase.MENSTRUAL -> "Soft, inward tide — favor slow warmth, hydration & gentle quiet."
                        timeline.phase == CyclePhase.FOLLICULAR -> "Rising light and clarity — a bright window for fresh ideas & laughs."
                        timeline.phase == CyclePhase.OVULATORY -> "Full warmth and poise — great evening for a long, unhurried catch-up."
                        dashboard.prediction.daysUntilNextPeriod <= 5 -> "Twilight calm before the shift — keep plans cozy and unhurried."
                        else -> "Steady twilight rhythm — predictable care and quiet consistency shine."
                    }
                }
                AnimatedContent(
                    targetState = emotionalWeather,
                    transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
                    label = "emotional_weather"
                ) { line ->
                    Text(
                        text = line,
                        fontFamily = KalaDisplayFont,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        color = KalaColors.LavenderMuted.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onAiSubmit("Write one short poetic line describing today's emotional weather for Cycle Day ${timeline.cycleDay} (${timeline.phase.title}) based on our recent history and context.")
                            }
                            .padding(vertical = 2.dp)
                    )
                }
            }
        }

        // 4. Visual Quick-Glance: How She Might Feel (tap any emoji tile to expand!)
        item(key = "glance_feelings") {
            val tag = when {
                timeline.isPast -> LocalDate.ofEpochDay(effectiveDay).format(dateFmt)
                timeline.isFuture -> LocalDate.ofEpochDay(effectiveDay).format(dateFmt)
                else -> "Today"
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (dashboard.profile.mode == AppMode.COMPANION) "At a Glance • $tag" else "Your Rhythm • $tag",
                            fontFamily = KalaDisplayFont,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = KalaColors.StarlightIvory
                        )
                        Text(
                            text = "Tap any tile to expand details",
                            fontSize = 10.sp,
                            color = KalaColors.LavenderDim
                        )
                    }
                    if (cloudAiConfigured && !isTimeTraveling) {
                        val haptics = LocalHapticFeedback.current
                        val burstScope = rememberCoroutineScope()
                        val sparkProgress = remember { Animatable(1f) }
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(
                                modifier = Modifier
                                    .size(72.dp, 32.dp)
                                    .graphicsLayer { alpha = if (sparkProgress.value < 1f) 1f - sparkProgress.value else 0f }
                            ) {
                                val p = sparkProgress.value
                                if (p < 1f) {
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    for (i in 0 until 10) {
                                        val ang = (i * 36.0) * PI / 180.0
                                        val dist = 12.dp.toPx() + p * 32.dp.toPx()
                                        val sx = cx + dist * cos(ang).toFloat()
                                        val sy = cy + dist * 0.65f * sin(ang).toFloat()
                                        val col = if (i % 2 == 0) KalaColors.RoseGold else KalaColors.PhaseLuteal
                                        drawCircle(col, radius = (2.6f * (1f - p * 0.55f)).dp.toPx(), center = Offset(sx, sy))
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(KalaColors.ChipSurface)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        burstScope.launch {
                                            sparkProgress.snapTo(0f)
                                            sparkProgress.animateTo(1f, tween(620))
                                        }
                                        onRefreshQuickGlance()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KalaColors.RoseGold, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("AI Sync", fontSize = 10.5.sp, color = KalaColors.RoseGold)
                            }
                        }
                    }
                }

                val hapticsFeeling = LocalHapticFeedback.current
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    feelingTiles.forEach { tile ->
                        QuickGlanceSymbolTile(
                            tile = tile,
                            selected = selectedFeelingId == tile.id,
                            dimmed = selectedFeelingId != null && selectedFeelingId != tile.id,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                hapticsFeeling.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (selectedFeelingId == tile.id) {
                                    selectedFeelingId = null
                                } else {
                                    lastFeelingTile = tile
                                    selectedFeelingId = tile.id
                                }
                            }
                        )
                    }
                }

                // Keep cached tile populated during exit with matched spring curves so close is as silky as open!
                val currentFeelingTile = feelingTiles.firstOrNull { it.id == selectedFeelingId }
                if (currentFeelingTile != null) lastFeelingTile = currentFeelingTile
                val glanceSpring = remember {
                    spring<androidx.compose.ui.unit.IntSize>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                }
                AnimatedVisibility(
                    visible = selectedFeelingId != null,
                    enter = expandVertically(
                        animationSpec = glanceSpring,
                        expandFrom = Alignment.Top
                    ) + fadeIn(animationSpec = tween(220)),
                    exit = shrinkVertically(
                        animationSpec = glanceSpring,
                        shrinkTowards = Alignment.Top
                    ) + fadeOut(animationSpec = tween(200))
                ) {
                    lastFeelingTile?.let { tile ->
                        ExpandedGlanceCard(
                            tile = tile,
                            onAskAi = {
                                onAiSubmit("Tell me more about her ${tile.label.lowercase()} (${tile.badge}) on Cycle Day ${timeline.cycleDay} (${timeline.phase.title}) and how to support her gently.")
                            },
                            onClose = { selectedFeelingId = null }
                        )
                    }
                }

                // Second visual row: Care Moves & Guardrails
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    careTiles.forEach { tile ->
                        QuickGlanceSymbolTile(
                            tile = tile,
                            selected = selectedCareId == tile.id,
                            dimmed = selectedCareId != null && selectedCareId != tile.id,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                hapticsFeeling.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (selectedCareId == tile.id) {
                                    selectedCareId = null
                                } else {
                                    lastCareTile = tile
                                    selectedCareId = tile.id
                                }
                            }
                        )
                    }
                }

                val currentCareTile = careTiles.firstOrNull { it.id == selectedCareId }
                if (currentCareTile != null) lastCareTile = currentCareTile
                AnimatedVisibility(
                    visible = selectedCareId != null,
                    enter = expandVertically(
                        animationSpec = glanceSpring,
                        expandFrom = Alignment.Top
                    ) + fadeIn(animationSpec = tween(220)),
                    exit = shrinkVertically(
                        animationSpec = glanceSpring,
                        shrinkTowards = Alignment.Top
                    ) + fadeOut(animationSpec = tween(200))
                ) {
                    lastCareTile?.let { tile ->
                        ExpandedGlanceCard(
                            tile = tile,
                            onAskAi = {
                                onAiSubmit("Give me 2–3 fresh personalized ideas for '${tile.label}' on Cycle Day ${timeline.cycleDay} (${timeline.phase.title}).")
                            },
                            onClose = { selectedCareId = null }
                        )
                    }
                }
            }
        }

        // 5. Compact Unified Time-Travel Hormone Graph + Sleek Hairline Date Slider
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
                    onAiSubmit("On $dateStr (Cycle Day ${timeline.cycleDay}, ${timeline.phase.title}), how is she likely feeling and what thoughtful plan fits best?")
                }
            )
        }

        // 6. Useful Daily Shortcuts Bar (Soak Timer + Relief Tracker + Check-In + Quick Log)
        item(key = "useful_shortcuts") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShortcutTile(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    label = "Check-In",
                    tint = KalaColors.PhaseFollicular,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenCheckInMessages
                )
                ShortcutTile(
                    icon = Icons.Rounded.WaterDrop,
                    label = "Soak Timer",
                    tint = if (dashboard.soakRate.isAlertActive) KalaColors.PhaseMenstrual else KalaColors.PhaseLuteal,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSoakTimer
                )
                ShortcutTile(
                    icon = Icons.Rounded.Spa,
                    label = "Relief Log",
                    tint = KalaColors.RoseGold,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenReliefTracker
                )
                ShortcutTile(
                    icon = Icons.Rounded.EditNote,
                    label = "Quick Log",
                    tint = KalaColors.PhaseOvulatory,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenQuickLog(effectiveDay) }
                )
            }
        }

        // 6b. "What Helped Most Last Time" Mini-Card (during flow or late-luteal prep window)
        val topRelief = dashboard.remedyStats.firstOrNull()
        if (topRelief != null && (timeline.phase == CyclePhase.MENSTRUAL || dashboard.prediction.daysUntilNextPeriod <= 7)) {
            item(key = "what_helped_last_time") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(KalaColors.PhaseOvulatory.copy(alpha = if (KalaColors.isDark) 0.14f else 0.10f))
                        .border(0.8.dp, KalaColors.PhaseOvulatory.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenReliefTracker)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KalaGlanceGlyph(id = "warmth", tint = KalaColors.PhaseOvulatory, size = 28.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("What helped most last time", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = KalaColors.PhaseOvulatory)
                        Text(
                            "${topRelief.remedyType.label} • rated ${String.format("%.1f", topRelief.avgRating)}/5 (${topRelief.uses}×)",
                            style = MaterialTheme.typography.bodySmall,
                            color = KalaColors.StarlightIvory
                        )
                    }
                    Text("Log →", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = KalaColors.RoseGold)
                }
            }
        }

        // 7. Compact Expandable Daily Insight Strip
        item(key = "daily_wisdom") {
            ExpandableDailyInsightCard(
                dashboard = dashboard,
                isRefreshing = isRefreshingWisdom,
                expanded = expandWisdom,
                cardBrush = cardBrush,
                onToggleExpand = { expandWisdom = !expandWisdom },
                onRefresh = onRefreshWisdom
            )
        }

        // 8. Quiet Wellness Check-In (only when clinical threshold triggers)
        if (dashboard.redFlags.isNotEmpty()) {
            item(key = "red_flag_sentinel") {
                val topFlag = dashboard.redFlags.first()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(KalaColors.PhaseMenstrual.copy(alpha = if (KalaColors.isDark) 0.16f else 0.10f))
                        .border(0.8.dp, KalaColors.PhaseMenstrual.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, tint = KalaColors.PhaseMenstrual, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Quiet Wellness Watch", style = MaterialTheme.typography.labelMedium, color = KalaColors.PhaseMenstrual)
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
private fun HeaderScrollProgressPill(
    cycleDay: Int,
    totalDays: Int,
    phaseColor: Color,
    revealFraction: () -> Float
) {
    val sweep = (cycleDay.toFloat() / totalDays.coerceAtLeast(1)).coerceIn(0.05f, 1f) * 360f
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(30.dp)
            .graphicsLayer {
                val rf = revealFraction().coerceIn(0f, 1f)
                alpha = rf
                scaleX = 0.6f + rf * 0.4f
                scaleY = 0.6f + rf * 0.4f
            }
            .drawWithCache {
                val strokeW = 2.4.dp.toPx()
                val pad = strokeW
                val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                onDrawBehind {
                    drawCircle(color = KalaColors.ChipSurface, radius = size.minDimension / 2f)
                    drawArc(
                        color = phaseColor.copy(alpha = 0.25f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(strokeW, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = phaseColor,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(strokeW, cap = StrokeCap.Round)
                    )
                }
            }
    ) {
        Text(
            text = "$cycleDay",
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = KalaColors.StarlightIvory
        )
    }
}

/**
 * Lightweight 2-tone ink-and-gold Canvas vignette rendered inside expanded At-a-Glance cards.
 * Zero bitmap allocations — pure vector paths evoking ceramic warmth, bloom, lantern, or shield.
 */
@Composable
private fun InkGoldVignette(
    tileId: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val gold = KalaColors.RoseGold
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.14f))
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                onDrawBehind {
                    when (tileId) {
                        "warmth", "energy" -> {
                            // Ceramic teacup with soft steam curls
                            drawRoundRect(
                                color = accent,
                                topLeft = Offset(w * 0.26f, h * 0.44f),
                                size = Size(w * 0.44f, h * 0.30f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()),
                                style = stroke
                            )
                            drawArc(
                                color = accent,
                                startAngle = -80f,
                                sweepAngle = 160f,
                                useCenter = false,
                                topLeft = Offset(w * 0.64f, h * 0.48f),
                                size = Size(w * 0.18f, h * 0.20f),
                                style = stroke
                            )
                            drawLine(gold, Offset(w * 0.38f, h * 0.36f), Offset(w * 0.41f, h * 0.24f), strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
                            drawLine(gold, Offset(w * 0.54f, h * 0.36f), Offset(w * 0.57f, h * 0.24f), strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
                        }
                        "mood", "call" -> {
                            // Quiet glowing lantern under tiny crescent
                            drawArc(
                                color = gold,
                                startAngle = 35f,
                                sweepAngle = 210f,
                                useCenter = false,
                                topLeft = Offset(w * 0.34f, h * 0.16f),
                                size = Size(w * 0.32f, h * 0.24f),
                                style = stroke
                            )
                            drawRoundRect(
                                color = accent,
                                topLeft = Offset(w * 0.33f, h * 0.40f),
                                size = Size(w * 0.34f, h * 0.36f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
                                style = stroke
                            )
                            drawCircle(gold, radius = 2.4.dp.toPx(), center = Offset(w * 0.50f, h * 0.58f))
                        }
                        "body", "focus" -> {
                            // Unfolding minimalist botanical bloom
                            drawCircle(gold, radius = 2.5.dp.toPx(), center = Offset(w * 0.50f, h * 0.46f))
                            for (k in 0 until 5) {
                                val ang = (-90.0 + k * 72.0) * PI / 180.0
                                val px = w * 0.50f + w * 0.19f * cos(ang).toFloat()
                                val py = h * 0.46f + h * 0.19f * sin(ang).toFloat()
                                drawCircle(accent, radius = 4.2.dp.toPx(), center = Offset(px, py), style = Stroke(1.3.dp.toPx()))
                            }
                            drawLine(gold, Offset(w * 0.50f, h * 0.62f), Offset(w * 0.50f, h * 0.80f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                        }
                        else -> {
                            // Protective crescent horizon arc
                            drawArc(
                                color = accent,
                                startAngle = 195f,
                                sweepAngle = 150f,
                                useCenter = false,
                                topLeft = Offset(w * 0.22f, h * 0.28f),
                                size = Size(w * 0.56f, h * 0.50f),
                                style = stroke
                            )
                            drawCircle(gold, radius = 3.2.dp.toPx(), center = Offset(w * 0.50f, h * 0.50f))
                            drawLine(accent.copy(alpha = 0.65f), Offset(w * 0.28f, h * 0.72f), Offset(w * 0.72f, h * 0.72f), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
                        }
                    }
                }
            }
    )
}

@Composable
private fun QuickGlanceSymbolTile(
    tile: GlanceTileData,
    selected: Boolean,
    dimmed: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "glance_pop"
    )
    val tileAlpha by animateFloatAsState(
        targetValue = if (dimmed) 0.55f else 1f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "glance_dim"
    )
    val chevronRot by animateFloatAsState(
        targetValue = if (selected) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium),
        label = "glance_chev"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = tileAlpha
            }
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (selected) tile.accent.copy(alpha = if (KalaColors.isDark) 0.24f else 0.16f)
                else KalaColors.ChipSurface
            )
            .border(
                width = if (selected) 1.3.dp else 0.75.dp,
                color = if (selected) tile.accent else KalaColors.IndigoBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
    ) {
        if (tile.isAiEnhanced) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 7.dp, end = 7.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(KalaColors.RoseGold)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 6.dp, start = 4.dp, end = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            KalaGlanceGlyph(
                id = tile.id,
                tint = if (selected) tile.accent else tile.accent.copy(alpha = 0.90f),
                size = 28.dp
            )
            Text(
                text = tile.label,
                fontSize = 10.sp,
                color = KalaColors.LavenderDim,
                maxLines = 1
            )
            Text(
                text = tile.badge,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) tile.accent else KalaColors.StarlightIvory,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (selected) "Collapse" else "Expand",
                tint = if (selected) tile.accent else KalaColors.LavenderDim.copy(alpha = 0.65f),
                modifier = Modifier
                    .size(13.dp)
                    .graphicsLayer { rotationZ = chevronRot }
            )
        }
    }
}

@Composable
private fun ExpandedGlanceCard(
    tile: GlanceTileData,
    onAskAi: () -> Unit,
    onClose: () -> Unit
) {
    AnimatedContent(
        targetState = tile,
        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
        label = "glance_swap"
    ) { shown ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(KalaColors.IndigoCard)
                .border(0.9.dp, shown.accent.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InkGoldVignette(tileId = shown.id, accent = shown.accent)
                    Column {
                        Text(
                            text = "${shown.label} • ${shown.badge}",
                            fontFamily = KalaDisplayFont,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = shown.accent
                        )
                        if (shown.isAiEnhanced) {
                            Text("✦ Personalized by AI", fontSize = 9.5.sp, color = KalaColors.RoseGold)
                        }
                    }
                }
                Text(
                    text = "Hide",
                    fontSize = 11.sp,
                    color = KalaColors.LavenderDim,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(KalaColors.ChipSurface)
                        .clickable(onClick = onClose)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Text(
                text = shown.detail,
                style = MaterialTheme.typography.bodySmall,
                color = KalaColors.StarlightIvory
            )
            Text(
                text = "Ask AI for deeper ideas →",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = KalaColors.RoseGold,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(KalaColors.RoseGold.copy(alpha = 0.14f))
                    .clickable(onClick = onAskAi)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    val nextPhaseDateStr = LocalDate.ofEpochDay(dashboard.prediction.predictedNextStartEpochDay).format(dateFmt)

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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = phaseColor, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                AnimatedContent(
                    targetState = Triple(timeline.isPast, timeline.isFuture, effectiveDay),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "timeline_title"
                ) { (isPast, isFuture, day) ->
                    Column {
                        Text(
                            text = when {
                                isPast -> "Past • ${LocalDate.ofEpochDay(day).format(fullDateFmt)}"
                                isFuture -> "Forecast • ${LocalDate.ofEpochDay(day).format(fullDateFmt)}"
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
            }
            AnimatedVisibility(visible = isTimeTraveling, enter = fadeIn(), exit = fadeOut()) {
                Text(
                    text = "Today",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KalaColors.OnAccent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(KalaColors.RoseGold)
                        .clickable { onSelectDay(null) }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (curve.isNotEmpty()) {
            val activeCycleDay = timeline.cycleDay.coerceIn(1, totalDays)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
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
                            val estBrush = Brush.verticalGradient(listOf(estColor.copy(alpha = 0.25f), Color.Transparent), padTop, baseLineY)
                            val progBrush = Brush.verticalGradient(listOf(progColor.copy(alpha = 0.22f), Color.Transparent), padTop, baseLineY)

                            onDrawBehind {
                                listOf(0.33f, 0.66f).forEach { frac ->
                                    val y = padTop + chartH * frac
                                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 0.7.dp.toPx())
                                }
                                drawPath(estFill, estBrush)
                                drawPath(progFill, progBrush)
                                drawPath(estLine, estColor, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                                drawPath(progLine, progColor, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                                drawPath(lhLine, lhColor, style = Stroke(2.0.dp.toPx(), cap = StrokeCap.Round))
                            }
                        }
                )

                val cursorColor = phaseColor
                val dotCore = KalaColors.StarlightIvory
                val smoothDayIndex by animateFloatAsState(
                    targetValue = (activeCycleDay - 1).toFloat(),
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                    label = "home_curve_cursor"
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val padTop = 8.dp.toPx()
                    val padBot = 10.dp.toPx()
                    val chartH = size.height - padTop - padBot
                    val stepX = size.width / (totalDays - 1).toFloat()
                    val cursorX = smoothDayIndex * stepX
                    drawLine(
                        color = cursorColor.copy(alpha = 0.85f),
                        start = Offset(cursorX, 0f),
                        end = Offset(cursorX, size.height),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                    )
                    curve.getOrNull(activeCycleDay - 1)?.let { pt ->
                        val estY = padTop + chartH * (1f - pt.estrogenNormalized)
                        val progY = padTop + chartH * (1f - pt.progesteroneNormalized)
                        drawCircle(cursorColor.copy(alpha = 0.34f), radius = 8.dp.toPx(), center = Offset(cursorX, estY))
                        drawCircle(dotCore, radius = 3.6.dp.toPx(), center = Offset(cursorX, estY))
                        drawCircle(KalaColors.PhaseLuteal.copy(alpha = 0.85f), radius = 3.0.dp.toPx(), center = Offset(cursorX, progY))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(0, totalDays / 3, (totalDays * 2) / 3, totalDays - 1).forEach { idx ->
                    val labelDate = LocalDate.ofEpochDay(activeStart + idx).format(dateFmt)
                    Text(labelDate, fontSize = 9.5.sp, color = KalaColors.LavenderDim)
                }
            }

            // Visual Line Legend explaining what each graph curve means + active small date
            val activeDateChip = LocalDate.ofEpochDay(effectiveDay).format(dateFmt)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                GraphLegendPill(color = KalaColors.PhaseOvulatory, label = "Estrogen", role = "Energy")
                GraphLegendPill(color = KalaColors.PhaseLuteal, label = "Progesterone", role = "Calm")
                GraphLegendPill(color = KalaColors.PhaseFollicular, label = "LH Surge", role = "Peak")
                Text(
                    text = "Day ${timeline.cycleDay} • $activeDateChip",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = phaseColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(phaseColor.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            Text(
                text = "FIGO/ACOG normative ovulatory curve • drag or slide to preview dates",
                fontSize = 9.2.sp,
                color = KalaColors.LavenderDim.copy(alpha = 0.85f)
            )
        }

        val sliderFrac = ((sliderOffset + 60f) / 120f).coerceIn(0f, 1f)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("-60d Past", fontSize = 10.sp, color = KalaColors.LavenderDim)
                Text("Next phase ~$nextPhaseDateStr", fontSize = 10.sp, color = KalaColors.RoseGold)
                Text("+60d Future", fontSize = 10.sp, color = KalaColors.LavenderDim)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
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
                val tickCol = KalaColors.LavenderMuted.copy(alpha = 0.55f)
                val coreDot = KalaColors.StarlightIvory
                Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
                    val cy = size.height / 2f
                    val pad = 8.dp.toPx()
                    val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
                    val centerX = pad + usableW * 0.5f
                    val thumbX = pad + usableW * sliderFrac
                    drawLine(trackBg, Offset(pad, cy), Offset(pad + usableW, cy), 3.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(tickCol, Offset(centerX, cy - 6.dp.toPx()), Offset(centerX, cy + 6.dp.toPx()), 1.4.dp.toPx())
                    drawLine(phaseColor, Offset(centerX, cy), Offset(thumbX, cy), 3.2.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(phaseColor.copy(alpha = 0.34f), radius = 10.dp.toPx(), center = Offset(thumbX, cy))
                    drawCircle(phaseColor, radius = 6.2.dp.toPx(), center = Offset(thumbX, cy))
                    drawCircle(coreDot, radius = 2.6.dp.toPx(), center = Offset(thumbX, cy))
                }
            }
        }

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
                "Next Phase" to dashboard.prediction.predictedNextStartEpochDay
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
                    .background(KalaColors.PhaseOvulatory.copy(alpha = 0.14f))
                    .border(0.6.dp, KalaColors.PhaseOvulatory.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenDatePicker)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        if (isTimeTraveling) {
            val dateStr = LocalDate.ofEpochDay(effectiveDay).format(fullDateFmt)
            Text(
                text = "Ask AI to plan for $dateStr →",
                style = MaterialTheme.typography.bodySmall,
                color = KalaColors.PhaseOvulatory,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onAskAboutDay(dateStr) }
            )
        }
    }
}

@Composable
private fun GraphLegendPill(color: Color, label: String, role: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .width(12.dp)
                .height(3.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = "$label ($role)",
            fontSize = 9.5.sp,
            color = KalaColors.LavenderMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun ShortcutTile(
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
        Text(text = label, fontSize = 10.sp, color = KalaColors.StarlightIvory, maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ExpandableDailyInsightCard(
    dashboard: KalaDashboardSnapshot,
    isRefreshing: Boolean,
    expanded: Boolean,
    cardBrush: Brush,
    onToggleExpand: () -> Unit,
    onRefresh: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val wisdom = dashboard.dailyWisdom
    val tabs = listOf("Tip", "Science", "Rhythm")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cardBrush)
            .border(0.8.dp, KalaColors.IndigoBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onToggleExpand)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                KalaGlanceGlyph(id = "spark", tint = KalaColors.PhaseFollicular, size = 28.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Daily Insight & Science",
                            fontFamily = KalaDisplayFont,
                            fontSize = 16.sp,
                            color = KalaColors.StarlightIvory
                        )
                        Text(
                            text = dashboard.prediction.activePhase.shortLabel,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = dashboard.prediction.activePhase.accentColor(),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(dashboard.prediction.activePhase.accentColor().copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                    if (!expanded) {
                        Text(
                            text = wisdom.todayTip,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1
                        )
                    }
                }
            }
            if (isRefreshing) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = KalaColors.RoseGold)
            } else {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = KalaColors.RoseGold
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(200)),
            exit = shrinkVertically(spring(dampingRatio = 0.90f, stiffness = Spring.StiffnessMediumLow)) + fadeOut(tween(160))
        ) {
            val activeHormone = dashboard.hormoneCurve.getOrNull((dashboard.prediction.currentCycleDay - 1).coerceIn(0, (dashboard.hormoneCurve.size - 1).coerceAtLeast(0)))
            Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Visual mini signal strip (instant hormone/driver snapshot before reading!)
                if (activeHormone != null) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VisualMiniBar("Estrogen", activeHormone.estrogenNormalized, KalaColors.PhaseOvulatory, Modifier.weight(1f))
                        VisualMiniBar("Progesterone", activeHormone.progesteroneNormalized, KalaColors.PhaseLuteal, Modifier.weight(1f))
                        VisualMiniBar("LH Peak", activeHormone.lhNormalized, KalaColors.PhaseFollicular, Modifier.weight(1f))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        tabs.forEachIndexed { idx, label ->
                            val active = selectedTab == idx
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) KalaColors.OnAccent else KalaColors.LavenderMuted,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) KalaColors.RoseGold else KalaColors.ChipSurface)
                                    .clickable { selectedTab = idx }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(KalaColors.ChipSurface)
                            .clickable(onClick = onRefresh)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = KalaColors.RoseGold, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Refresh", fontSize = 10.5.sp, color = KalaColors.RoseGold)
                    }
                }
                val body = when (selectedTab) {
                    0 -> wisdom.todayTip
                    1 -> wisdom.cycleFact
                    else -> wisdom.lifeRhythmInsight
                }
                Text(text = body, style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                Text(text = wisdom.sourceLabel, fontSize = 10.sp, color = KalaColors.LavenderDim)
            }
        }
    }
}

@Composable
private fun VisualMiniBar(label: String, fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(KalaColors.ChipSurface)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, fontSize = 9.5.sp, color = KalaColors.LavenderDim, maxLines = 1)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(KalaColors.IndigoBorder.copy(alpha = 0.45f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.08f, 1f))
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(color)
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
