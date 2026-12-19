package com.kala.lunar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.kala.lunar.domain.ai.CareKnowledgeEngine
import com.kala.lunar.domain.astronomy.MeeusLunarCalculator
import com.kala.lunar.domain.model.ClotSize
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.FlowIntensity
import com.kala.lunar.ui.theme.KalaColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DayInspectorSheet(
    epochDay: Long,
    profile: ContextProfile,
    prediction: CyclePrediction,
    cycles: List<CycleRecord>,
    existingLog: DailyLogRecord?,
    onMarkDayOne: (Long) -> Unit,
    onMarkBleedEnd: (Long) -> Unit,
    onMarkPreBleedOnly: (Long) -> Unit,
    onQuickSaveLog: (DailyLogRecord) -> Unit,
    onOpenFullLogger: (Long) -> Unit,
    onJumpHomeHere: (Long) -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val date = LocalDate.ofEpochDay(epochDay)
    val dateTitle = date.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy"))
    val lunar = remember(epochDay, profile.longitude, profile.timeZoneOffsetHours) {
        MeeusLunarCalculator.calculateForDate(epochDay, profile.longitude, profile.timeZoneOffsetHours)
    }
    val dateForecast = remember(epochDay, prediction, profile, lunar) {
        CareKnowledgeEngine.forecastForDate(epochDay, prediction, profile, lunar)
    }

    val matchingCycle = cycles.lastOrNull { it.startEpochDay <= epochDay }
    val cycleDay = matchingCycle?.let { (epochDay - it.startEpochDay).toInt() + 1 }
    val isMarkedDayOne = cycles.any { it.startEpochDay == epochDay }
    val isMarkedBleedEnd = cycles.any { it.bleedEndEpochDay == epochDay }
    val isPreBleedOnly = existingLog?.isPreBleedSpotting == true

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KalaColors.VelvetSurface,
        contentColor = KalaColors.StarlightIvory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(dateTitle, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = buildString {
                            if (cycleDay != null && cycleDay in 1..60) append("Cycle Day $cycleDay • ")
                            append(lunar.tithiName)
                            append(" (${lunar.illuminationPercent}% lit)")
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                MoonPhaseDisk(
                    phaseFraction = lunar.phaseFraction,
                    size = 40.dp,
                    litColor = KalaColors.RoseGold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Date-specific forecast & care cue (works for past, today, and future dates!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(KalaColors.IndigoElevated.copy(alpha = 0.7f))
                    .border(0.7.dp, KalaColors.RoseGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Text("Date Rhythm & Care Forecast", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(dateForecast, style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 1-Tap Day 1, Bleed End & Pre-Bleed Classification
            Text("Bleeding Classification", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onMarkDayOne(epochDay) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isMarkedDayOne) KalaColors.PhaseMenstrual else KalaColors.IndigoCard
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (isMarkedDayOne) "✓ Day 1" else "Mark Day 1",
                        color = KalaColors.StarlightIvory
                    )
                }
                OutlinedButton(
                    onClick = { onMarkBleedEnd(epochDay) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (isMarkedBleedEnd) "✓ Bleed End" else "Bleed End",
                        color = if (isMarkedBleedEnd) KalaColors.PhaseOvulatory else KalaColors.LavenderMuted
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = { onMarkPreBleedOnly(epochDay) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isPreBleedOnly) "✓ Pre-Bleed Cramps / Spotting Only" else "Mark Pre-Bleed Cramps / Spotting Only",
                    color = if (isPreBleedOnly) KalaColors.PhaseFollicular else KalaColors.LavenderMuted
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick 1-Tap Symptom & Mood Pills
            Text("Quick 1-Tap Log", style = MaterialTheme.typography.labelMedium, color = KalaColors.LavenderMuted)
            Spacer(modifier = Modifier.height(6.dp))
            val curLog = existingLog ?: DailyLogRecord(epochDay = epochDay)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val quickTags = listOf("Cramps 5/10", "Tender", "Calm", "Tired", "High Stress")
                quickTags.forEach { qTag ->
                    val active = when (qTag) {
                        "Cramps 5/10" -> curLog.crampIntensity >= 5
                        "High Stress" -> curLog.stressLevel >= 4
                        else -> qTag in curLog.moodTags
                    }
                    FilterChip(
                        selected = active,
                        onClick = {
                            val updated = when (qTag) {
                                "Cramps 5/10" -> curLog.copy(crampIntensity = if (active) 0 else 5)
                                "High Stress" -> curLog.copy(stressLevel = if (active) 2 else 4)
                                else -> {
                                    val newMoods = if (active) curLog.moodTags - qTag else (curLog.moodTags + qTag).distinct()
                                    curLog.copy(moodTags = newMoods)
                                }
                            }
                            onQuickSaveLog(updated)
                        },
                        label = { Text(qTag) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Summary of logged details
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(KalaColors.IndigoCard)
                    .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Text("Day Summary", style = MaterialTheme.typography.labelMedium, color = KalaColors.LavenderMuted)
                Spacer(modifier = Modifier.height(6.dp))
                if (existingLog == null) {
                    Text(
                        "No symptoms logged for this date yet. Tap quick pills above or open the full logger.",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Text(
                        "Flow: ${existingLog.flow.label} • Cramps: ${existingLog.crampIntensity}/10 • Energy: ${existingLog.energyLevel}/5",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (existingLog.clotCount > 0) {
                        Text(
                            "Clots: ${existingLog.clotCount} (${existingLog.clotSize.label} ${existingLog.clotSize.coinRef})",
                            style = MaterialTheme.typography.bodySmall,
                            color = KalaColors.PhaseMenstrual
                        )
                    }
                    if (existingLog.moodTags.isNotEmpty()) {
                        Text(
                            "Moods: ${existingLog.moodTags.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (existingLog.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(existingLog.notes, style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onJumpHomeHere(epochDay) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Time-Travel Home", color = KalaColors.PhaseOvulatory, maxLines = 1)
                }
                Button(
                    onClick = { onOpenFullLogger(epochDay) },
                    colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Full Logger", color = KalaColors.OnAccent, maxLines = 1)
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RichLoggerSheet(
    epochDay: Long,
    existingLog: DailyLogRecord?,
    onSave: (DailyLogRecord) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initial = existingLog ?: DailyLogRecord(epochDay = epochDay)

    var flow by remember { mutableStateOf(initial.flow) }
    var clotSize by remember { mutableStateOf(initial.clotSize) }
    var clotCount by remember { mutableIntStateOf(initial.clotCount) }
    var cramps by remember { mutableIntStateOf(initial.crampIntensity) }
    var crampLocation by remember { mutableStateOf(initial.crampLocation.ifBlank { "Lower abdomen" }) }
    var moodTags by remember { mutableStateOf(initial.moodTags.toSet()) }
    var energy by remember { mutableIntStateOf(initial.energyLevel) }
    var stress by remember { mutableIntStateOf(initial.stressLevel) }
    var sleepHours by remember { mutableFloatStateOf(initial.sleepHours) }
    var hydrationCups by remember { mutableIntStateOf(initial.hydrationCups) }
    var gentleMove by remember { mutableStateOf(initial.didGentleMovement) }
    var isPreBleed by remember { mutableStateOf(initial.isPreBleedSpotting) }
    var notes by remember { mutableStateOf(initial.notes) }

    val availableMoods = listOf("Calm", "Tender", "Warm", "Tired", "Sensitive", "Anxious", "Upbeat", "Overwhelmed")
    val crampLocations = listOf("Lower abdomen", "Lower back", "Pelvic thighs", "Full body ache")
    var customCrampLoc by remember { mutableStateOf(crampLocation.isNotBlank() && crampLocation !in crampLocations) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KalaColors.VelvetSurface,
        contentColor = KalaColors.StarlightIvory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val dateStr = LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("EEE, dd MMM"))
            KalaSheetHeader(
                title = "Log Details • $dateStr",
                subtitle = "Record flow, clots, discomfort, energy & notes.",
                onDismiss = onDismiss
            )

            KalaDropdownField(
                label = "Flow Intensity",
                selectedLabel = flow.label,
                options = FlowIntensity.entries.map { it to it.label },
                isSelected = { it == flow },
                onSelect = { flow = it }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pre-bleed spotting / cramps only (not Day 1)", style = MaterialTheme.typography.bodySmall)
                Switch(checked = isPreBleed, onCheckedChange = { isPreBleed = it })
            }

            KalaDropdownField(
                label = "Clot Size (Coin Reference)",
                selectedLabel = if (clotSize.coinRef.isNotBlank()) "${clotSize.label} (${clotSize.coinRef})" else clotSize.label,
                options = ClotSize.entries.map { s ->
                    s to if (s.coinRef.isNotBlank()) "${s.label} (${s.coinRef})" else s.label
                },
                isSelected = { it == clotSize },
                onSelect = { size ->
                    clotSize = size
                    if (size != ClotSize.NONE && clotCount == 0) clotCount = 1
                    if (size == ClotSize.NONE) clotCount = 0
                }
            )
            if (clotSize != ClotSize.NONE) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Clot count today: $clotCount", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.width(12.dp))
                    OutlinedButton(onClick = { if (clotCount > 0) clotCount-- }) { Text("-") }
                    Spacer(modifier = Modifier.width(6.dp))
                    OutlinedButton(onClick = { clotCount++ }) { Text("+") }
                }
            }

            // Cramp intensity & location dropdown + Custom
            Text("Cramp Intensity: $cramps / 10", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
            Slider(
                value = cramps.toFloat(),
                onValueChange = { cramps = it.roundToInt() },
                valueRange = 0f..10f,
                steps = 9,
                colors = SliderDefaults.colors(thumbColor = KalaColors.PhaseMenstrual, activeTrackColor = KalaColors.PhaseMenstrual)
            )
            if (cramps > 0) {
                KalaDropdownField(
                    label = "Cramp Location",
                    selectedLabel = crampLocation.ifBlank { "Select location" },
                    options = crampLocations.map { it to it },
                    isSelected = { !customCrampLoc && it == crampLocation },
                    onSelect = {
                        customCrampLoc = false
                        crampLocation = it
                    },
                    customOptionLabel = "Custom location...",
                    isCustomSelected = customCrampLoc,
                    onSelectCustom = { customCrampLoc = true }
                )
                if (customCrampLoc) {
                    KalaTextField(
                        value = crampLocation,
                        onValueChange = { crampLocation = it },
                        label = "Custom discomfort location"
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Mood & Emotional Bandwidth", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                availableMoods.forEach { tag ->
                    val selected = tag in moodTags
                    FilterChip(
                        selected = selected,
                        onClick = {
                            moodTags = if (selected) moodTags - tag else moodTags + tag
                        },
                        label = { Text(tag) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Energy Level: $energy / 5", style = MaterialTheme.typography.labelMedium, color = KalaColors.PhaseOvulatory)
            Slider(
                value = energy.toFloat(),
                onValueChange = { energy = it.roundToInt() },
                valueRange = 1f..5f,
                steps = 3
            )

            Text("Stress Level: $stress / 5", style = MaterialTheme.typography.labelMedium, color = KalaColors.PhaseFollicular)
            Slider(
                value = stress.toFloat(),
                onValueChange = { stress = it.roundToInt() },
                valueRange = 1f..5f,
                steps = 3
            )

            Text(
                "Sleep: ${String.format("%.1f", sleepHours)} hrs  •  Hydration: $hydrationCups cups",
                style = MaterialTheme.typography.bodySmall
            )
            Slider(
                value = sleepHours,
                onValueChange = { sleepHours = (it * 2f).roundToInt() / 2f },
                valueRange = 3f..11f
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Water cups: $hydrationCups", style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.width(10.dp))
                OutlinedButton(onClick = { if (hydrationCups > 0) hydrationCups-- }) { Text("-") }
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedButton(onClick = { hydrationCups++ }) { Text("+") }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Gentle movement / stretching done", style = MaterialTheme.typography.bodySmall)
                Switch(checked = gentleMove, onCheckedChange = { gentleMove = it })
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Personal notes") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    onSave(
                        DailyLogRecord(
                            epochDay = epochDay,
                            flow = flow,
                            clotSize = clotSize,
                            clotCount = clotCount,
                            crampIntensity = cramps,
                            crampLocation = if (cramps > 0) crampLocation else "",
                            moodTags = moodTags.toList(),
                            energyLevel = energy,
                            stressLevel = stress,
                            sleepHours = sleepHours,
                            hydrationCups = hydrationCups,
                            didGentleMovement = gentleMove,
                            isPreBleedSpotting = isPreBleed,
                            notes = notes.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Entry", color = KalaColors.ObsidianBg)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
