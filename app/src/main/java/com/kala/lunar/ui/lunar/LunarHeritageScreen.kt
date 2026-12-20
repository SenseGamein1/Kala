package com.kala.lunar.ui.lunar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.data.repository.KalaDashboardSnapshot
import com.kala.lunar.domain.astronomy.MeeusLunarCalculator
import com.kala.lunar.ui.components.KalaGlanceGlyph
import com.kala.lunar.ui.components.MoonPhaseDisk
import com.kala.lunar.ui.theme.KalaColors
import com.kala.lunar.ui.theme.KalaDisplayFont
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LunarHeritageScreen(
    dashboard: KalaDashboardSnapshot,
    onToggleChandraKala: (Boolean) -> Unit
) {
    val lunar = dashboard.lunarToday
    val ck = dashboard.chandraKalaToday
    val showCk = dashboard.settings.showChandraKalaCard
    var selectedRitual by remember { mutableStateOf<Int?>(null) }

    // Find next Full Moon (Purnima) & New Moon (Amavasya) locally in pure Kotlin
    val upcomingMilestones = remember(dashboard.todayEpochDay, dashboard.profile.longitude, dashboard.profile.timeZoneOffsetHours) {
        val list = mutableListOf<Triple<String, LocalDate, Double>>()
        val fmtDay = dashboard.todayEpochDay
        val offsets = listOf(3L, 7L, 14L, 21L)
        offsets.forEach { delta ->
            val d = fmtDay + delta
            val snap = MeeusLunarCalculator.calculateForDate(d, dashboard.profile.longitude, dashboard.profile.timeZoneOffsetHours)
            val label = when {
                snap.phaseFraction in 0.45..0.55 -> "Purnima"
                snap.phaseFraction <= 0.06 || snap.phaseFraction >= 0.94 -> "Amavasya"
                snap.phaseFraction < 0.5 -> "Waxing"
                else -> "Waning"
            }
            list += Triple(label, LocalDate.ofEpochDay(d), snap.phaseFraction)
        }
        list
    }
    val daysToFull = remember(lunar.phaseFraction) {
        val delta = ((0.5 - lunar.phaseFraction + 1.0) % 1.0) * 29.53
        delta.toInt().coerceAtLeast(0)
    }
    val daysToNew = remember(lunar.phaseFraction) {
        val delta = ((1.0 - lunar.phaseFraction) % 1.0) * 29.53
        delta.toInt().coerceAtLeast(0)
    }
    val dateShort = remember { DateTimeFormatter.ofPattern("MMM d") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "lunar_header") {
            Column {
                Text(
                    text = "Lunar Map & Tithi",
                    fontFamily = KalaDisplayFont,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KalaColors.StarlightIvory
                )
                Text(
                    text = "${dashboard.profile.cityName} • ${lunar.tithiName}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // 1. Visual 30-Day Lunar Dial Canvas
        item(key = "visual_lunar_dial") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.verticalGradient(listOf(KalaColors.CardTop, KalaColors.CardBottom)))
                    .border(0.9.dp, KalaColors.IndigoBorder, RoundedCornerShape(24.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val waxingCol = KalaColors.PhaseFollicular
                    val waningCol = KalaColors.PhaseLuteal
                    val trackCol = KalaColors.IndigoBorder
                    val markerGlow = KalaColors.RoseGold
                    val coreDot = KalaColors.StarlightIvory
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension * 0.44f
                        val rect = Rect(c.x - r, c.y - r, c.x + r, c.y + r)
                        drawCircle(trackCol.copy(alpha = 0.55f), radius = r, center = c, style = Stroke(8.dp.toPx()))
                        // Shukla (Waxing) half arc (bottom -> left -> top)
                        drawArc(waxingCol.copy(alpha = 0.72f), startAngle = 90f, sweepAngle = 176f, useCenter = false, topLeft = rect.topLeft, size = rect.size, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
                        // Krishna (Waning) half arc (top -> right -> bottom)
                        drawArc(waningCol.copy(alpha = 0.72f), startAngle = -86f, sweepAngle = 172f, useCenter = false, topLeft = rect.topLeft, size = rect.size, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))

                        // Current live lunar angle (0 = bottom New Moon, 0.5 = top Full Moon)
                        val angRad = (90.0 + lunar.phaseFraction * 360.0) * PI / 180.0
                        val mx = c.x + r * cos(angRad).toFloat()
                        val my = c.y + r * sin(angRad).toFloat()
                        drawCircle(markerGlow.copy(alpha = 0.35f), radius = 14.dp.toPx(), center = Offset(mx, my))
                        drawCircle(markerGlow, radius = 8.dp.toPx(), center = Offset(mx, my))
                        drawCircle(coreDot, radius = 3.5.dp.toPx(), center = Offset(mx, my))
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        MoonPhaseDisk(
                            phaseFraction = lunar.phaseFraction,
                            size = 66.dp,
                            litColor = KalaColors.RoseGold,
                            ringColor = KalaColors.LavenderMuted.copy(alpha = 0.35f),
                            dottedRing = true
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${lunar.illuminationPercent}%",
                            fontFamily = KalaDisplayFont,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KalaColors.StarlightIvory
                        )
                        Text(
                            text = lunar.phaseDisplayName,
                            fontSize = 11.sp,
                            color = KalaColors.RoseGold
                        )
                    }
                }

                // Visual 3-pill strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LunarStatPill("Tithi", "${lunar.tithiNumberInPaksha}/15", KalaColors.RoseGold, Modifier.weight(1f))
                    LunarStatPill("Full Moon", "${daysToFull}d", KalaColors.PhaseFollicular, Modifier.weight(1f))
                    LunarStatPill("New Moon", "${daysToNew}d", KalaColors.PhaseLuteal, Modifier.weight(1f))
                }

                // Upcoming mini-moons row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    upcomingMilestones.forEach { (lbl, date, pf) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            MoonPhaseDisk(phaseFraction = pf, size = 28.dp, litColor = KalaColors.StarlightIvory)
                            Text(date.format(dateShort), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = KalaColors.StarlightIvory)
                            Text(lbl, fontSize = 9.5.sp, color = KalaColors.LavenderDim)
                        }
                    }
                }
            }
        }

        // 2. Interactive Visual Chandra Kalā Body Map (zero deities!)
        item(key = "chandra_kala_card") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = KalaColors.VelvetSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.9.dp, KalaColors.RoseGold.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Chandra Kalā Focus Map", style = MaterialTheme.typography.titleMedium)
                            Text(ck.zoneHighlightSide, style = MaterialTheme.typography.bodySmall, color = KalaColors.RoseGold)
                        }
                        Switch(checked = showCk, onCheckedChange = onToggleChandraKala)
                    }

                    AnimatedVisibility(
                        visible = showCk,
                        enter = expandVertically(tween(260, easing = FastOutSlowInEasing)) + fadeIn(tween(220)),
                        exit = shrinkVertically(tween(220, easing = FastOutSlowInEasing)) + fadeOut(tween(150))
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ChandraKalaSilhouetteCanvas(
                                    focusY = ck.normalizedBodyY,
                                    modifier = Modifier
                                        .width(120.dp)
                                        .height(220.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = ck.focusZoneLabel,
                                        fontFamily = KalaDisplayFont,
                                        fontSize = 22.sp,
                                        color = KalaColors.StarlightIvory
                                    )
                                    Text(
                                        text = ck.poeticContext,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontStyle = FontStyle.Italic,
                                        color = KalaColors.LavenderMuted
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(KalaColors.RoseGold.copy(alpha = 0.14f))
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        KalaGlanceGlyph(
                                            id = "spark",
                                            tint = KalaColors.RoseGold,
                                            size = 15.dp,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                        Text(
                                            text = ck.affectionateNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = KalaColors.StarlightIvory
                                        )
                                    }
                                }
                            }
                        }
                    }
                    AnimatedVisibility(visible = !showCk) {
                        Column {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Focus map hidden for privacy. Toggle anytime to view.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // 3. Visual Ayurvedic Ritu-Charya 2x2 Emoji Icon Grid (tap to expand!)
        item(key = "ritu_charya_visual") {
            val tiles = listOf(
                Triple("🍲", "Warm Nourish", ck.rituCharyaNourishment),
                Triple("🍵", "Infusions", "Ginger, fennel, rose or tulsi infusions soothe digestive & uterine tension."),
                Triple("🧘", "Gentle Move", ck.rituCharyaMovement),
                Triple("🌙", "Sleep Cue", "Dim bright screens 30 min early; consistent bedtime anchors lunar & cycle rhythm.")
            )
            var lastRitualIdx by remember { mutableStateOf<Int?>(null) }
            val ritualGlyphIds = listOf("nourish", "infusion", "move", "sleep")
            val ritualTints = listOf(KalaColors.PhaseFollicular, KalaColors.PhaseOvulatory, KalaColors.RoseGold, KalaColors.PhaseLuteal)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Ritu-Charya • ${dashboard.prediction.activePhase.shortLabel}",
                    fontFamily = KalaDisplayFont,
                    fontSize = 19.sp,
                    color = KalaColors.PhaseOvulatory
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (i in 0..1) {
                        RitualTileCard(
                            glyphId = ritualGlyphIds[i],
                            tint = ritualTints[i],
                            title = tiles[i].second,
                            selected = selectedRitual == i,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (selectedRitual == i) selectedRitual = null
                                else { lastRitualIdx = i; selectedRitual = i }
                            }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (i in 2..3) {
                        RitualTileCard(
                            glyphId = ritualGlyphIds[i],
                            tint = ritualTints[i],
                            title = tiles[i].second,
                            selected = selectedRitual == i,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (selectedRitual == i) selectedRitual = null
                                else { lastRitualIdx = i; selectedRitual = i }
                            }
                        )
                    }
                }
                if (selectedRitual != null) lastRitualIdx = selectedRitual
                AnimatedVisibility(
                    visible = selectedRitual != null,
                    enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(220)),
                    exit = shrinkVertically(spring(dampingRatio = 0.90f, stiffness = Spring.StiffnessMediumLow)) + fadeOut(tween(180))
                ) {
                    lastRitualIdx?.let { idx ->
                        val (_, t, body) = tiles[idx]
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(KalaColors.IndigoCard)
                                .border(0.8.dp, ritualTints[idx].copy(alpha = 0.50f), RoundedCornerShape(16.dp))
                                .padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KalaGlanceGlyph(id = ritualGlyphIds[idx], tint = ritualTints[idx], size = 24.dp)
                                Text(t, style = MaterialTheme.typography.titleMedium, color = ritualTints[idx])
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(body, style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LunarStatPill(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(KalaColors.ChipSurface)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color)
        Text(label, fontSize = 10.sp, color = KalaColors.LavenderDim)
    }
}

@Composable
private fun RitualTileCard(
    glyphId: String,
    tint: Color,
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) tint.copy(alpha = 0.16f) else KalaColors.ChipSurface)
            .border(
                if (selected) 1.dp else 0.7.dp,
                if (selected) tint else KalaColors.IndigoBorder,
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        KalaGlanceGlyph(id = glyphId, tint = tint, size = 24.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = KalaColors.StarlightIvory, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ChandraKalaSilhouetteCanvas(
    focusY: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val h = size.height
        val w = size.width

        drawLine(
            color = KalaColors.IndigoBorder,
            start = Offset(cx, h * 0.04f),
            end = Offset(cx, h * 0.96f),
            strokeWidth = 1.dp.toPx()
        )
        // Subtle meridian node dots showing ascending/descending lunar path
        listOf(0.11f, 0.22f, 0.34f, 0.46f, 0.62f, 0.78f, 0.92f).forEach { ny ->
            drawCircle(
                color = KalaColors.LavenderDim.copy(alpha = 0.38f),
                radius = 2.2.dp.toPx(),
                center = Offset(cx, h * ny)
            )
        }

        val lineColor = KalaColors.LavenderMuted.copy(alpha = 0.78f)
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)

        drawCircle(
            color = lineColor,
            radius = w * 0.13f,
            center = Offset(cx, h * 0.11f),
            style = stroke
        )
        val torso = Path().apply {
            moveTo(cx - w * 0.05f, h * 0.17f)
            lineTo(cx - w * 0.24f, h * 0.25f)
            lineTo(cx - w * 0.30f, h * 0.50f)
            moveTo(cx - w * 0.20f, h * 0.26f)
            cubicTo(cx - w * 0.18f, h * 0.37f, cx - w * 0.13f, h * 0.44f, cx - w * 0.18f, h * 0.54f)
            lineTo(cx - w * 0.14f, h * 0.92f)
            lineTo(cx - w * 0.19f, h * 0.95f)

            moveTo(cx + w * 0.05f, h * 0.17f)
            lineTo(cx + w * 0.24f, h * 0.25f)
            lineTo(cx + w * 0.30f, h * 0.50f)
            moveTo(cx + w * 0.20f, h * 0.26f)
            cubicTo(cx + w * 0.18f, h * 0.37f, cx + w * 0.13f, h * 0.44f, cx + w * 0.18f, h * 0.54f)
            lineTo(cx + w * 0.14f, h * 0.92f)
            lineTo(cx + w * 0.19f, h * 0.95f)
        }
        drawPath(torso, color = lineColor, style = stroke)

        val targetY = (h * focusY).coerceIn(h * 0.06f, h * 0.95f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(KalaColors.RoseGold.copy(alpha = 0.72f), Color.Transparent),
                center = Offset(cx, targetY),
                radius = 30.dp.toPx()
            ),
            radius = 30.dp.toPx(),
            center = Offset(cx, targetY)
        )
        drawCircle(color = KalaColors.RoseGold, radius = 6.5.dp.toPx(), center = Offset(cx, targetY))
        drawCircle(color = KalaColors.StarlightIvory, radius = 2.6.dp.toPx(), center = Offset(cx, targetY))
    }
}
