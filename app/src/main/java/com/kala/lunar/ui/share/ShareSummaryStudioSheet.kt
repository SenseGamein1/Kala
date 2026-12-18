package com.kala.lunar.ui.share

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kala.lunar.data.export.SummaryExportOptions
import com.kala.lunar.data.export.SummaryTheme
import com.kala.lunar.data.repository.KalaDashboardSnapshot
import com.kala.lunar.ui.theme.KalaColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareSummaryStudioSheet(
    dashboard: KalaDashboardSnapshot,
    options: SummaryExportOptions,
    onUpdateOptions: ((SummaryExportOptions) -> SummaryExportOptions) -> Unit,
    onSharePng: () -> Unit,
    onSavePng: () -> Unit,
    onSharePdf: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = options.theme == SummaryTheme.COSMIC_NIGHT
    val previewBg = if (isDark) KalaColors.ObsidianBg else Color(0xFFFDF6F4)
    val previewCard = if (isDark) KalaColors.IndigoCard else Color.White
    val previewText = if (isDark) KalaColors.StarlightIvory else Color(0xFF2A1F33)
    val previewSub = if (isDark) KalaColors.LavenderMuted else Color(0xFF6E5D7C)
    val previewAccent = if (isDark) KalaColors.RoseGold else Color(0xFFD45B73)

    val dateFmt = DateTimeFormatter.ofPattern("dd MMM")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KalaColors.VelvetSurface,
        contentColor = KalaColors.StarlightIvory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("Shareable Summary Studio", style = MaterialTheme.typography.headlineSmall)
                Text("Choose exact blocks & theme before exporting 9:16 PNG or A4 PDF.", style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(10.dp))

                // Theme Picker
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryTheme.entries.forEach { t ->
                        FilterChip(
                            selected = options.theme == t,
                            onClick = { onUpdateOptions { it.copy(theme = t) } },
                            label = { Text(t.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KalaColors.IndigoElevated,
                                selectedLabelColor = KalaColors.RoseGold
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Live Compact Card Preview
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(previewBg)
                        .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (options.discreetHeaderMode) "Kalā • Lunar Rhythm Notes" else "Kalā • Cycle & Wellness Brief",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = previewText
                    )
                    Text(
                        text = "${LocalDate.ofEpochDay(dashboard.todayEpochDay).format(dateFmt)} • ${dashboard.profile.cityName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = previewSub
                    )

                    if (options.includeCurrentDayAndWindow) {
                        PreviewMiniCard(previewCard, previewAccent, previewText, "CURRENT WINDOW",
                            "Day ${dashboard.prediction.currentCycleDay} • ${dashboard.prediction.activePhase.title}\nNext shift ~${LocalDate.ofEpochDay(dashboard.prediction.predictedNextStartEpochDay).format(dateFmt)}")
                    }
                    if (options.includeCycleHistory) {
                        val hist = dashboard.variability.completedCycleLengths.takeLast(4).joinToString(" | ") { "${it.first}: ${it.second}d" }
                            .ifBlank { "Baseline ${dashboard.variability.baselineLength}d" }
                        PreviewMiniCard(previewCard, previewAccent, previewText, "CYCLE HISTORY", hist)
                    }
                    if (options.includeReassuranceContext) {
                        PreviewMiniCard(previewCard, previewAccent, previewText, "IS IT NORMAL?", dashboard.variability.clinicalRangeNote)
                    }
                    if (options.includeComfortTips) {
                        val tip = dashboard.thoughtfulActions.firstOrNull()?.let { "${it.title}: ${it.description}" } ?: "Warm tea & calm rest."
                        PreviewMiniCard(previewCard, previewAccent, previewText, "COMFORT & CARE", tip)
                    }
                    if (options.includeSymptomClotLog) {
                        val logCount = dashboard.logs.size
                        PreviewMiniCard(previewCard, previewAccent, previewText, "SYMPTOM & CLOT LOG", "$logCount recorded daily entries included in export")
                    }
                    if (options.includeMoonAndChandraKala) {
                        PreviewMiniCard(previewCard, previewAccent, previewText, "LUNAR TITHI & CHANDRA KALĀ",
                            "${dashboard.lunarToday.tithiName} • Focus: ${dashboard.chandraKalaToday.focusZoneLabel}")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Included Sections", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)

                ToggleRow("Cycle-by-Cycle History & Lengths", options.includeCycleHistory) {
                    onUpdateOptions { o -> o.copy(includeCycleHistory = it) }
                }
                ToggleRow("Current Cycle Day & Predicted Window", options.includeCurrentDayAndWindow) {
                    onUpdateOptions { o -> o.copy(includeCurrentDayAndWindow = it) }
                }
                ToggleRow("\"Is It Normal?\" Clinical Range Context", options.includeReassuranceContext) {
                    onUpdateOptions { o -> o.copy(includeReassuranceContext = it) }
                }
                ToggleRow("Daily Comfort & Wellness Tips", options.includeComfortTips) {
                    onUpdateOptions { o -> o.copy(includeComfortTips = it) }
                }
                ToggleRow("Detailed Symptom & Clot Log (Doctor View)", options.includeSymptomClotLog) {
                    onUpdateOptions { o -> o.copy(includeSymptomClotLog = it) }
                }
                ToggleRow("Moon Phase & Chandra Kalā Insights", options.includeMoonAndChandraKala) {
                    onUpdateOptions { o -> o.copy(includeMoonAndChandraKala = it) }
                }
                ToggleRow("Discreet Header Mode (Poetic title)", options.discreetHeaderMode) {
                    onUpdateOptions { o -> o.copy(discreetHeaderMode = it) }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Pinned Export Action Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KalaColors.VelvetSurface)
                    .padding(top = 8.dp, bottom = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSharePng,
                        colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Share 9:16 PNG", color = KalaColors.ObsidianBg)
                    }
                    OutlinedButton(
                        onClick = onSavePng,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save PNG", color = KalaColors.StarlightIvory)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onSharePdf,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Export & Share A4 PDF", color = KalaColors.RoseGold)
                }
            }
        }
    }
}

@Composable
private fun PreviewMiniCard(
    cardBg: Color,
    titleColor: Color,
    bodyColor: Color,
    title: String,
    body: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(cardBg)
            .padding(10.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = titleColor)
        Spacer(modifier = Modifier.height(2.dp))
        Text(body, style = MaterialTheme.typography.bodySmall, color = bodyColor)
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
    }
}
