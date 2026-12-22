package com.kala.lunar.ui.share

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kala.lunar.data.export.SummaryBundleData
import com.kala.lunar.data.export.SummaryExportOptions
import com.kala.lunar.data.export.SummaryExportRenderer
import com.kala.lunar.data.export.SummaryTheme
import com.kala.lunar.data.repository.KalaDashboardSnapshot
import com.kala.lunar.ui.components.KalaSheetHeader
import com.kala.lunar.ui.components.KalaTextField
import com.kala.lunar.ui.theme.KalaColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareSummaryStudioSheet(
    dashboard: KalaDashboardSnapshot,
    options: SummaryExportOptions,
    isPolishing: Boolean,
    onPolishWithAi: () -> Unit,
    onUpdateOptions: ((SummaryExportOptions) -> SummaryExportOptions) -> Unit,
    onSharePng: () -> Unit,
    onSavePng: () -> Unit,
    onSharePdf: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val previewRenderer = remember(context) { SummaryExportRenderer(context.applicationContext) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val bundle = remember(dashboard) {
        SummaryBundleData(
            prediction = dashboard.prediction,
            variability = dashboard.variability,
            analysis = dashboard.shareAnalysis,
            lunar = dashboard.lunarToday,
            chandraKala = dashboard.chandraKalaToday,
            profile = dashboard.profile,
            recentLogs = dashboard.logs.sortedByDescending { it.epochDay }.take(8),
            comfortTips = dashboard.thoughtfulActions.map { "${it.title}: ${it.description}" },
            todayEpochDay = dashboard.todayEpochDay
        )
    }

    LaunchedEffect(bundle, options) {
        previewBitmap = previewRenderer.renderPngBitmap(bundle, options)
    }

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
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KalaSheetHeader(
                    title = "AI Cycle Summary Studio",
                    subtitle = "WYSIWYG 9:16 editorial card rendered from live cycle analysis.",
                    onDismiss = onDismiss
                )

                // 3-Theme Editorial Postcard Picker (scrolls gracefully on narrow screens)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SummaryTheme.entries.forEach { t ->
                        FilterChip(
                            selected = options.theme == t,
                            onClick = { onUpdateOptions { it.copy(theme = t) } },
                            label = { Text(t.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KalaColors.IndigoElevated,
                                selectedLabelColor = KalaColors.RoseGold
                            )
                        )
                    }
                }

                OutlinedButton(
                    onClick = onPolishWithAi,
                    enabled = !isPolishing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isPolishing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = KalaColors.RoseGold)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KalaColors.RoseGold, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (dashboard.settings.cloudAiEnabled) "Analyze & Polish Card with AI" else "Refresh Local Analysis",
                        color = KalaColors.RoseGold
                    )
                }

                // True WYSIWYG Live Rendered Card Preview (exact exported pixels!)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .align(Alignment.CenterHorizontally)
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(22.dp))
                        .background(KalaColors.IndigoCard),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Cycle Summary Live Preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        CircularProgressIndicator(color = KalaColors.RoseGold, modifier = Modifier.size(28.dp))
                    }
                }

                Text(
                    text = "Source: ${dashboard.shareAnalysis.sourceLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = KalaColors.LavenderDim,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                KalaTextField(
                    value = options.customSubtitle,
                    onValueChange = { sub -> onUpdateOptions { it.copy(customSubtitle = sub) } },
                    label = "Subtitle / Date Range (optional)",
                    placeholder = dashboard.shareAnalysis.dateRangeSubtitle
                )

                Text("Included Sections", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)

                ToggleRow("Cycle-by-Cycle History & Unlogged Gaps", options.includeCycleHistory) {
                    onUpdateOptions { o -> o.copy(includeCycleHistory = it) }
                }
                ToggleRow("\"Why It Is Normal\" Clinical Card", options.includeReassuranceContext) {
                    onUpdateOptions { o -> o.copy(includeReassuranceContext = it) }
                }
                ToggleRow("\"What Helps at Home\" Guidance Card", options.includeComfortTips) {
                    onUpdateOptions { o -> o.copy(includeComfortTips = it) }
                }
                ToggleRow("Today's Cycle & Hormone Graph", options.includeHormoneGraph) {
                    onUpdateOptions { o -> o.copy(includeHormoneGraph = it) }
                }
                ToggleRow("Next Phase Window & Bleed Start Date", options.includeCurrentDayAndWindow) {
                    onUpdateOptions { o -> o.copy(includeCurrentDayAndWindow = it) }
                }
                ToggleRow("Detailed Symptom & Clot Log (Doctor View)", options.includeSymptomClotLog) {
                    onUpdateOptions { o -> o.copy(includeSymptomClotLog = it) }
                }
                ToggleRow("Moon Phase & Chandra Kalā Focus", options.includeMoonAndChandraKala) {
                    onUpdateOptions { o -> o.copy(includeMoonAndChandraKala = it) }
                }
                ToggleRow("Discreet Title (Cycle Summary)", options.discreetHeaderMode) {
                    onUpdateOptions { o -> o.copy(discreetHeaderMode = it) }
                }
                Spacer(modifier = Modifier.height(6.dp))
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
                        Text("Share 9:16 PNG", color = KalaColors.OnAccent, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onSavePng,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save PNG", color = KalaColors.StarlightIvory, maxLines = 1)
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
