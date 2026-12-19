package com.kala.lunar.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.kala.lunar.domain.model.FlowChangeRecord
import com.kala.lunar.domain.model.FlowIntensity
import com.kala.lunar.domain.model.HygieneProductType
import com.kala.lunar.domain.model.ProductFullness
import com.kala.lunar.domain.model.RemedyEffectivenessStat
import com.kala.lunar.domain.model.RemedyLogRecord
import com.kala.lunar.domain.model.RemedyType
import com.kala.lunar.domain.model.SoakRateSummary
import com.kala.lunar.ui.theme.KalaColors
import com.kala.lunar.ui.theme.KalaDisplayFont
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SoakRateTimerSheet(
    soakSummary: SoakRateSummary,
    recentChanges: List<FlowChangeRecord>,
    onLogChange: (HygieneProductType, ProductFullness, String) -> Unit,
    onDeleteChange: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var product by remember { mutableStateOf(HygieneProductType.PAD) }
    var fullness by remember { mutableStateOf(ProductFullness.MODERATE) }
    var note by remember { mutableStateOf("") }
    val fmt = remember { DateTimeFormatter.ofPattern("dd MMM, HH:mm") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KalaColors.VelvetSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KalaSheetHeader(
                title = "Pad / Cup Soak-Rate Timer",
                subtitle = "1-tap log calculates exact intervals between changes for objective flow tracking.",
                onDismiss = onDismiss
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (soakSummary.isAlertActive) KalaColors.PhaseMenstrual.copy(alpha = 0.16f)
                        else KalaColors.ChipSurface
                    )
                    .border(
                        0.8.dp,
                        if (soakSummary.isAlertActive) KalaColors.PhaseMenstrual else KalaColors.IndigoBorder,
                        RoundedCornerShape(16.dp)
                    )
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.HealthAndSafety,
                        contentDescription = null,
                        tint = if (soakSummary.isAlertActive) KalaColors.PhaseMenstrual else KalaColors.PhaseOvulatory,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(soakSummary.summaryText, style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                }
            }

            Text("Product", style = MaterialTheme.typography.labelMedium, color = KalaColors.LavenderMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HygieneProductType.entries.forEach { p ->
                    val active = product == p
                    Text(
                        text = p.label,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) KalaColors.OnAccent else KalaColors.StarlightIvory,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) KalaColors.RoseGold else KalaColors.ChipSurface)
                            .clickable { product = p }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            Text("Fullness", style = MaterialTheme.typography.labelMedium, color = KalaColors.LavenderMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ProductFullness.entries.forEach { f ->
                    val active = fullness == f
                    val bg = if (active) (if (f.heavyFlag) KalaColors.PhaseMenstrual else KalaColors.RoseGold) else KalaColors.ChipSurface
                    Text(
                        text = f.label,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) Color.White else KalaColors.StarlightIvory,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg)
                            .clickable { fullness = f }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            KalaTextField(
                value = note,
                onValueChange = { note = it },
                label = "Optional note",
                placeholder = "Clots, leaks, dizziness, etc."
            )

            Button(
                onClick = {
                    onLogChange(product, fullness, note)
                    note = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Changed ${product.label} Now", color = KalaColors.OnAccent)
            }

            if (recentChanges.isNotEmpty()) {
                Text("Recent Changes", fontFamily = KalaDisplayFont, fontSize = 16.sp, color = KalaColors.StarlightIvory)
                recentChanges.take(8).forEachIndexed { idx, fc ->
                    val ts = Instant.ofEpochMilli(fc.timestampMs).atZone(ZoneId.systemDefault()).format(fmt)
                    val prev = recentChanges.getOrNull(idx + 1)
                    val gapStr = prev?.let {
                        val m = ((fc.timestampMs - it.timestampMs) / 60_000L).coerceAtLeast(1L)
                        if (m <= 720L) " • ${m / 60}h ${m % 60}m" else ""
                    }.orEmpty()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(KalaColors.ChipSurface)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${fc.productType.label} • ${fc.fullness.label}$gapStr", style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                            Text(ts + if (fc.notes.isNotBlank()) " • ${fc.notes}" else "", fontSize = 11.sp, color = KalaColors.LavenderDim)
                        }
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete",
                            tint = KalaColors.LavenderDim,
                            modifier = Modifier.size(18.dp).clickable { onDeleteChange(fc.id) }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReliefRemedyTrackerSheet(
    todayFlow: FlowIntensity?,
    remedyStats: List<RemedyEffectivenessStat>,
    recentRemedies: List<RemedyLogRecord>,
    onLogRemedy: (RemedyType, Int, String) -> Unit,
    onDeleteRemedy: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selected by remember { mutableStateOf(RemedyType.HEATING_PAD) }
    var rating by remember { mutableIntStateOf(4) }
    var note by remember { mutableStateOf("") }
    val heavyNow = todayFlow == FlowIntensity.HEAVY || todayFlow == FlowIntensity.MEDIUM
    val fmt = remember { DateTimeFormatter.ofPattern("dd MMM, HH:mm") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KalaColors.VelvetSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KalaSheetHeader(
                title = "What Actually Helped",
                subtitle = "Track remedies and rate relief so Kalā surfaces what works best on future Day 1s.",
                onDismiss = onDismiss
            )

            if (remedyStats.isNotEmpty()) {
                val top = remedyStats.first()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(KalaColors.PhaseOvulatory.copy(alpha = 0.14f))
                        .border(0.7.dp, KalaColors.PhaseOvulatory.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        "Best so far: ${top.remedyType.label} • avg ${String.format("%.1f", top.avgRating)}/5 (${top.uses} use${if (top.uses > 1) "s" else ""})",
                        style = MaterialTheme.typography.bodySmall,
                        color = KalaColors.StarlightIvory
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RemedyType.entries.forEach { r ->
                    val active = selected == r
                    Text(
                        text = r.label,
                        fontSize = 11.5.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) KalaColors.OnAccent else KalaColors.StarlightIvory,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) KalaColors.RoseGold else KalaColors.ChipSurface)
                            .clickable { selected = r }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (selected.hasAspirinCaution) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(KalaColors.PhaseFollicular.copy(alpha = if (heavyNow) 0.20f else 0.12f))
                        .border(0.7.dp, KalaColors.PhaseFollicular.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Safety note: Avoid aspirin during heavy bleeding because it thins blood and can worsen flow. Check with a clinician/pharmacist before taking NSAIDs (like ibuprofen or mefenamic acid).",
                        fontSize = 11.5.sp,
                        color = KalaColors.StarlightIvory
                    )
                }
            }

            Text("Did it help? ($rating / 5)", style = MaterialTheme.typography.labelMedium, color = KalaColors.LavenderMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                (1..5).forEach { s ->
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "$s stars",
                        tint = if (s <= rating) KalaColors.PhaseFollicular else KalaColors.IndigoBorder,
                        modifier = Modifier.size(30.dp).clickable { rating = s }
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    when (rating) {
                        1 -> "Didn't help"
                        2 -> "Tiny bit"
                        3 -> "Somewhat"
                        4 -> "Really helped"
                        else -> "Big relief"
                    },
                    fontSize = 12.sp,
                    color = KalaColors.RoseGold
                )
            }

            KalaTextField(
                value = note,
                onValueChange = { note = it },
                label = "Optional note",
                placeholder = "How long it took, dose, or pairing..."
            )

            Button(
                onClick = {
                    onLogRemedy(selected, rating, note)
                    note = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Relief Log", color = KalaColors.OnAccent)
            }

            if (recentRemedies.isNotEmpty()) {
                Text("Recent Remedies", fontFamily = KalaDisplayFont, fontSize = 16.sp, color = KalaColors.StarlightIvory)
                recentRemedies.take(8).forEach { rm ->
                    val ts = Instant.ofEpochMilli(rm.timestampMs).atZone(ZoneId.systemDefault()).format(fmt)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(KalaColors.ChipSurface)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${rm.remedyType.label} • ${rm.effectiveness}/5", style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                            Text(ts + if (rm.notes.isNotBlank()) " • ${rm.notes}" else "", fontSize = 11.sp, color = KalaColors.LavenderDim)
                        }
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete",
                            tint = KalaColors.LavenderDim,
                            modifier = Modifier.size(18.dp).clickable { onDeleteRemedy(rm.id) }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun QrCodeCanvas(
    content: String,
    size: Dp = 180.dp,
    modifier: Modifier = Modifier
) {
    val matrix = remember(content) {
        runCatching {
            QRCodeWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                256,
                256,
                mapOf(EncodeHintType.MARGIN to 1)
            )
        }.getOrNull()
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .padding(8.dp)
    ) {
        if (matrix != null) {
            Canvas(modifier = Modifier.size(size - 16.dp)) {
                val n = matrix.width
                val cellW = this.size.width / n
                val cellH = this.size.height / n
                for (y in 0 until n) {
                    for (x in 0 until n) {
                        if (matrix.get(x, y)) {
                            drawRect(
                                color = Color(0xFF120C29),
                                topLeft = Offset(x * cellW, y * cellH),
                                size = Size(cellW + 0.4f, cellH + 0.4f)
                            )
                        }
                    }
                }
            }
        }
    }
}
