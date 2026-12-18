package com.kala.lunar.ui.home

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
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
    aiResponse: AiAssistantResponse?,
    onAiQueryChange: (String) -> Unit,
    onAiSubmit: (String) -> Unit,
    onConfirmAiAction: (AiProposedAction) -> Unit,
    onDismissAiResponse: () -> Unit,
    onOpenQuickLog: () -> Unit,
    onOpenBreathing: () -> Unit,
    onOpenShareStudio: () -> Unit,
    onOpenProfileSheet: () -> Unit,
    onOpenDoctorBrief: () -> Unit
) {
    val dateFmt = DateTimeFormatter.ofPattern("MMM d")
    val prediction = dashboard.prediction
    val phaseColor = prediction.activePhase.accentColor()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top header bar + Mode/Share pills
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = dashboard.settings.activeAlias.title,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    val modeSub = if (dashboard.profile.mode == AppMode.COMPANION) {
                        "${dashboard.profile.mode.label} • ${dashboard.profile.distance.label}"
                    } else {
                        dashboard.profile.mode.label
                    }
                    Text(
                        text = modeSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = KalaColors.LavenderMuted,
                        modifier = Modifier.clickable(onClick = onOpenProfileSheet)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenProfileSheet) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Rhythm & World Profile",
                            tint = KalaColors.LavenderMuted
                        )
                    }
                    IconButton(onClick = onOpenShareStudio) {
                        Icon(
                            imageVector = Icons.Rounded.IosShare,
                            contentDescription = "Share Summary",
                            tint = KalaColors.RoseGold
                        )
                    }
                }
            }
        }

        // Pinned Top AI Command Dock
        item(key = "ai_dock") {
            AiCommandDock(
                query = aiQuery,
                isThinking = isAiThinking,
                response = aiResponse,
                onQueryChange = onAiQueryChange,
                onSubmit = onAiSubmit,
                onConfirmAction = onConfirmAiAction,
                onDismissResponse = onDismissAiResponse
            )
        }

        // Hero Glowing Lunar Orb
        item(key = "hero_orb") {
            HeroLunarOrb(
                prediction = prediction,
                lunar = dashboard.lunarToday,
                onTapBreathing = onOpenBreathing
            )
        }

        // Quick Action Pill Row (Log Today + Calm Breathing Orb)
        item(key = "quick_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenQuickLog,
                    colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.EditNote, contentDescription = null, tint = KalaColors.ObsidianBg, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Log Today", color = KalaColors.ObsidianBg)
                }
                OutlinedButton(
                    onClick = onOpenBreathing,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Air, contentDescription = null, tint = KalaColors.PhaseOvulatory, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Calm Breath", color = KalaColors.StarlightIvory)
                }
            }
        }

        // Adaptive Prediction Confidence Window
        item(key = "confidence_window") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = KalaColors.IndigoCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Next Window Forecast", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = prediction.confidenceLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = phaseColor
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WindowTile(
                            label = "Earlier",
                            dateStr = LocalDate.ofEpochDay(prediction.earlierBaselineEpochDay).format(dateFmt),
                            highlight = false,
                            modifier = Modifier.weight(1f)
                        )
                        WindowTile(
                            label = "Most Likely",
                            dateStr = LocalDate.ofEpochDay(prediction.predictedNextStartEpochDay).format(dateFmt),
                            highlight = true,
                            modifier = Modifier.weight(1f)
                        )
                        WindowTile(
                            label = "Stress-Extended",
                            dateStr = LocalDate.ofEpochDay(prediction.stressExtendedEpochDay).format(dateFmt),
                            highlight = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = prediction.confidenceExplanation,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // "How She's Likely Feeling Today" Card
        item(key = "feeling_forecast") {
            val feeling = dashboard.feelingForecast
            val title = if (dashboard.profile.mode == AppMode.COMPANION) {
                "How She's Likely Feeling Today"
            } else {
                "How You May Feel Today"
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = KalaColors.VelvetSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, phaseColor.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.labelMedium, color = phaseColor)
                    Text(feeling.headline, style = MaterialTheme.typography.titleMedium)
                    ForecastLine("Physical", feeling.physicalEnergy)
                    ForecastLine("Emotional", feeling.emotionalBandwidth)
                    ForecastLine("Focus", feeling.cognitiveFocus)
                }
            }
        }

        // "Thoughtful Things to Do Today" Card
        item(key = "thoughtful_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = KalaColors.RoseGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (dashboard.profile.mode == AppMode.COMPANION) {
                            "Thoughtful Things to Do Today"
                        } else {
                            "Gentle Self-Care Today"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                dashboard.thoughtfulActions.forEach { action ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = KalaColors.IndigoCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(action.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = action.category,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KalaColors.RoseGold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(action.description, style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                        }
                    }
                }
            }
        }

        // Quiet Medical Red-Flag Sentinel (shown only when clinical threshold crossed)
        if (dashboard.redFlags.isNotEmpty()) {
            item(key = "red_flag_sentinel") {
                val topFlag = dashboard.redFlags.first()
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = KalaColors.PhaseMenstrual.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, KalaColors.PhaseMenstrual.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.HealthAndSafety,
                                contentDescription = null,
                                tint = KalaColors.PhaseMenstrual,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Quiet Wellness Check-In", style = MaterialTheme.typography.labelMedium, color = KalaColors.PhaseMenstrual)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(topFlag.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(topFlag.nextStep, style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onOpenDoctorBrief,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("View Doctor Visit Brief", color = KalaColors.RoseGold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WindowTile(
    label: String,
    dateStr: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (highlight) KalaColors.IndigoElevated else KalaColors.VelvetSurface)
            .border(
                width = 1.dp,
                color = if (highlight) KalaColors.RoseGold.copy(alpha = 0.6f) else KalaColors.IndigoBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = dateStr,
            style = MaterialTheme.typography.titleMedium,
            color = if (highlight) KalaColors.RoseGold else KalaColors.StarlightIvory
        )
    }
}

@Composable
private fun ForecastLine(label: String, text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KalaColors.IndigoCard.copy(alpha = 0.65f))
            .padding(10.dp)
    ) {
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = KalaColors.LavenderMuted)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text, style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
        }
    }
}
