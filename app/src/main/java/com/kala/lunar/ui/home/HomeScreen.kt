package com.kala.lunar.ui.home

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.data.repository.KalaDashboardSnapshot
import com.kala.lunar.domain.model.AiAssistantResponse
import com.kala.lunar.domain.model.AiProposedAction
import com.kala.lunar.domain.model.AppMode
import com.kala.lunar.ui.components.AiCommandDock
import com.kala.lunar.ui.components.HeroLunarOrb
import com.kala.lunar.ui.theme.KalaColors
import com.kala.lunar.ui.theme.accentColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    dashboard: KalaDashboardSnapshot,
    aiQuery: String,
    isAiThinking: Boolean,
    isRefreshingWisdom: Boolean,
    aiResponse: AiAssistantResponse?,
    onAiQueryChange: (String) -> Unit,
    onAiSubmit: (String) -> Unit,
    onConfirmAiAction: (AiProposedAction) -> Unit,
    onDismissAiResponse: () -> Unit,
    onOpenChatDrawer: () -> Unit,
    onOpenAiSetup: () -> Unit,
    onRefreshWisdom: () -> Unit,
    onIncrementHydration: () -> Unit,
    onOpenCheckInMessages: () -> Unit,
    onOpenQuickLog: () -> Unit,
    onOpenBreathing: () -> Unit,
    onOpenShareStudio: () -> Unit,
    onOpenProfileSheet: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenDoctorBrief: () -> Unit
) {
    val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d") }
    val prediction = dashboard.prediction
    val phaseColor = prediction.activePhase.accentColor()
    val todayLog = dashboard.logsByDay[dashboard.todayEpochDay]
    val cupsToday = todayLog?.hydrationCups ?: 0

    // Opaque vertical gradient fills prevent GPU alpha overdraw on budget Mali/Adreno GPUs
    val cardBrush = remember {
        Brush.verticalGradient(colors = listOf(Color(0xFF151029), Color(0xFF0E0A1C)))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Refined Celestial Header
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
                        fontSize = 28.sp,
                        letterSpacing = 0.6.sp,
                        color = KalaColors.StarlightIvory
                    )
                    val modeSub = if (dashboard.profile.mode == AppMode.COMPANION) {
                        "${dashboard.profile.mode.label} • Age ${dashboard.profile.exactAge} • ${dashboard.profile.distance.label}"
                    } else {
                        "${dashboard.profile.mode.label} • Age ${dashboard.profile.exactAge}"
                    }
                    Text(
                        text = modeSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = KalaColors.LavenderMuted,
                        maxLines = 1
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    HeaderIconButton(icon = Icons.AutoMirrored.Rounded.HelpOutline, desc = "App Guide & Context", tint = KalaColors.LavenderMuted, onClick = onOpenGuide)
                    HeaderIconButton(icon = Icons.Rounded.Tune, desc = "Rhythm & World Profile", tint = KalaColors.LavenderMuted, onClick = onOpenProfileSheet)
                    HeaderIconButton(icon = Icons.Rounded.IosShare, desc = "Share Summary", tint = KalaColors.RoseGold, borderColor = KalaColors.RoseGold.copy(alpha = 0.35f), onClick = onOpenShareStudio)
                }
            }
        }

        // Top AI Command & Conversation Dock
        item(key = "ai_dock") {
            AiCommandDock(
                query = aiQuery,
                isThinking = isAiThinking,
                cloudAiEnabled = dashboard.settings.cloudAiEnabled,
                response = aiResponse,
                onQueryChange = onAiQueryChange,
                onSubmit = onAiSubmit,
                onConfirmAction = onConfirmAiAction,
                onDismissResponse = onDismissAiResponse,
                onOpenChatDrawer = onOpenChatDrawer,
                onOpenAiSetup = onOpenAiSetup
            )
        }

        // Living Stardust Astrolabe Wheel
        item(key = "hero_orb") {
            HeroLunarOrb(
                prediction = prediction,
                lunar = dashboard.lunarToday,
                onTapBreathing = onOpenBreathing
            )
        }

        // Quick Actions + Hydration & Check-In Messages Strip
        item(key = "quick_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF23152A))
                            .border(0.8.dp, KalaColors.RoseGold.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenQuickLog)
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.EditNote, contentDescription = null, tint = KalaColors.RoseGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Log Today", style = MaterialTheme.typography.labelMedium, color = KalaColors.StarlightIvory)
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF102022))
                            .border(0.8.dp, KalaColors.PhaseOvulatory.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenBreathing)
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Air, contentDescription = null, tint = KalaColors.PhaseOvulatory, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Calm Breath", style = MaterialTheme.typography.labelMedium, color = KalaColors.StarlightIvory)
                    }
                }

                // Compact Quick Hydration + Gentle Check-In Texts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF130E24))
                            .border(0.7.dp, KalaColors.IndigoBorder, RoundedCornerShape(16.dp))
                            .clickable(onClick = onIncrementHydration)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = Color(0xFF7EC8E3), modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Water: $cupsToday cups (+1)", style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF130E24))
                            .border(0.7.dp, KalaColors.IndigoBorder, RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenCheckInMessages)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, tint = KalaColors.RoseGold, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Check-In Texts", style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                    }
                }
            }
        }

        // Organic Lunar Timeline Ribbon for Next Window Forecast
        item(key = "confidence_window") {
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
                    Text(
                        text = "Next Tide Window",
                        fontFamily = FontFamily.Serif,
                        fontSize = 18.sp,
                        color = KalaColors.StarlightIvory
                    )
                    Text(
                        text = prediction.confidenceLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = phaseColor
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                ) {
                    val y = size.height / 2f
                    val startX = size.width * 0.14f
                    val midX = size.width * 0.50f
                    val endX = size.width * 0.86f
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                KalaColors.LavenderDim.copy(alpha = 0.3f),
                                phaseColor,
                                KalaColors.LavenderDim.copy(alpha = 0.3f)
                            )
                        ),
                        start = Offset(startX, y),
                        end = Offset(endX, y),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = KalaColors.LavenderMuted, radius = 3.5.dp.toPx(), center = Offset(startX, y))
                    drawCircle(color = phaseColor.copy(alpha = 0.32f), radius = 8.dp.toPx(), center = Offset(midX, y))
                    drawCircle(color = KalaColors.StarlightIvory, radius = 4.2.dp.toPx(), center = Offset(midX, y))
                    drawCircle(color = KalaColors.LavenderMuted, radius = 3.5.dp.toPx(), center = Offset(endX, y))
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    WindowMilestone("Earlier", LocalDate.ofEpochDay(prediction.earlierBaselineEpochDay).format(dateFmt), false, Modifier.weight(1f))
                    WindowMilestone("Most Likely", LocalDate.ofEpochDay(prediction.predictedNextStartEpochDay).format(dateFmt), true, Modifier.weight(1f))
                    WindowMilestone("Stress-Extended", LocalDate.ofEpochDay(prediction.stressExtendedEpochDay).format(dateFmt), false, Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = prediction.confidenceExplanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = KalaColors.LavenderMuted
                )
                if (dashboard.profile.aiContextSummary.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Context: ${dashboard.profile.aiContextSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = KalaColors.RoseGold
                    )
                }
            }
        }

        // Editorial Feeling Forecast
        item(key = "feeling_forecast") {
            val feeling = dashboard.feelingForecast
            val title = if (dashboard.profile.mode == AppMode.COMPANION) {
                "How She's Likely Feeling Today"
            } else {
                "How You May Feel Today"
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
                Text(title, style = MaterialTheme.typography.labelMedium, color = phaseColor)
                Text(
                    text = feeling.headline,
                    fontFamily = FontFamily.Serif,
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    color = KalaColors.StarlightIvory
                )
                HorizontalDivider(color = KalaColors.IndigoBorder, thickness = 0.6.dp)
                EditorialForecastRow("Physical", feeling.physicalEnergy)
                HorizontalDivider(color = KalaColors.IndigoBorder.copy(alpha = 0.5f), thickness = 0.5.dp)
                EditorialForecastRow("Emotional", feeling.emotionalBandwidth)
                HorizontalDivider(color = KalaColors.IndigoBorder.copy(alpha = 0.5f), thickness = 0.5.dp)
                EditorialForecastRow("Focus", feeling.cognitiveFocus)
            }
        }

        // Thoughtful Things to Do Today
        item(key = "thoughtful_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, tint = KalaColors.RoseGold, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (dashboard.profile.mode == AppMode.COMPANION) "Thoughtful Things to Do Today" else "Gentle Self-Care Today",
                        fontFamily = FontFamily.Serif,
                        fontSize = 19.sp,
                        color = KalaColors.StarlightIvory
                    )
                }

                dashboard.thoughtfulActions.forEach { action ->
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
                                Text(action.title, style = MaterialTheme.typography.titleMedium)
                                Text(action.category, style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(action.description, style = MaterialTheme.typography.bodySmall, color = KalaColors.LavenderMuted)
                        }
                    }
                }
            }
        }

        // Daily AI Tips, Cycle Science & Life-Cycle Facts Section
        item(key = "daily_wisdom") {
            DailyWisdomSection(
                dashboard = dashboard,
                isRefreshing = isRefreshingWisdom,
                cardBrush = cardBrush,
                onRefresh = onRefreshWisdom,
                onOpenAiSetup = onOpenAiSetup
            )
        }

        // Quiet Medical Red-Flag Sentinel
        if (dashboard.redFlags.isNotEmpty()) {
            item(key = "red_flag_sentinel") {
                val topFlag = dashboard.redFlags.first()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF23111E))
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
                        text = "Daily AI Tips & Life Facts",
                        fontFamily = FontFamily.Serif,
                        fontSize = 18.sp,
                        color = KalaColors.StarlightIvory
                    )
                    Text(
                        text = wisdom.sourceLabel,
                        fontSize = 11.sp,
                        color = KalaColors.LavenderDim
                    )
                }
            }

            if (isRefreshing) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = KalaColors.RoseGold)
            } else {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1D1636))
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
                    color = if (active) KalaColors.ObsidianBg else KalaColors.LavenderMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) KalaColors.RoseGold else Color(0xFF1B1536))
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
        Text(
            text = activeBody,
            style = MaterialTheme.typography.bodyMedium,
            color = KalaColors.StarlightIvory
        )

        if (!dashboard.settings.cloudAiEnabled) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Tap here to link a free Gemini key for live AI-generated daily facts & tips →",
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
            .background(Color(0xFF151029))
            .border(0.8.dp, borderColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = desc, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun WindowMilestone(
    label: String,
    dateStr: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = if (highlight) KalaColors.RoseGold else KalaColors.LavenderDim
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = dateStr,
            fontFamily = FontFamily.Serif,
            fontSize = if (highlight) 18.sp else 15.sp,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
            color = if (highlight) KalaColors.StarlightIvory else KalaColors.LavenderMuted
        )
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
