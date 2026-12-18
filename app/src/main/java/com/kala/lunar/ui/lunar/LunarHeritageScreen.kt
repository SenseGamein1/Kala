package com.kala.lunar.ui.lunar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.kala.lunar.data.repository.KalaDashboardSnapshot
import com.kala.lunar.ui.components.MoonPhaseDisk
import com.kala.lunar.ui.theme.KalaColors

@Composable
fun LunarHeritageScreen(
    dashboard: KalaDashboardSnapshot,
    onToggleChandraKala: (Boolean) -> Unit
) {
    val lunar = dashboard.lunarToday
    val ck = dashboard.chandraKalaToday
    val showCk = dashboard.settings.showChandraKalaCard

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "lunar_header") {
            Column {
                Text("Lunar Heritage & Tithi", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Pure local Jean Meeus solar-lunar longitude math for ${dashboard.profile.cityName}.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // Astronomical Tithi & Phase Card
        item(key = "astronomy_card") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = KalaColors.IndigoCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(22.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MoonPhaseDisk(
                        phaseFraction = lunar.phaseFraction,
                        size = 76.dp,
                        litColor = KalaColors.RoseGold,
                        ringColor = KalaColors.LavenderMuted.copy(alpha = 0.4f),
                        dottedRing = true
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(lunar.tithiName, style = MaterialTheme.typography.headlineSmall, color = KalaColors.RoseGold)
                        Text(
                            "${lunar.phaseDisplayName} • ${lunar.illuminationPercent}% Illuminated",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Lunar age: ${String.format("%.1f", lunar.lunarAgeDays)} days • Tithi ${lunar.tithiNumberInPaksha}/15",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Ecliptic λ☾ ${String.format("%.1f", lunar.lunarLongitudeDeg)}°  |  λ☉ ${String.format("%.1f", lunar.solarLongitudeDeg)}°",
                            style = MaterialTheme.typography.bodySmall,
                            color = KalaColors.LavenderDim
                        )
                    }
                }
            }
        }

        // Classical Chandra Kalā Card (toggleable, zero deities)
        item(key = "chandra_kala_card") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = KalaColors.VelvetSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KalaColors.RoseGold.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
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

                    if (showCk) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChandraKalaSilhouetteCanvas(
                                focusY = ck.normalizedBodyY,
                                modifier = Modifier
                                    .width(108.dp)
                                    .height(210.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Today's Lunar Focus Point", style = MaterialTheme.typography.labelMedium, color = KalaColors.LavenderMuted)
                                Text(ck.focusZoneLabel, style = MaterialTheme.typography.headlineSmall, color = KalaColors.StarlightIvory)
                                Text(
                                    text = ck.poeticContext,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic,
                                    color = KalaColors.LavenderMuted
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(KalaColors.IndigoCard)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = ck.affectionateNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KalaColors.RoseGold
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Focus silhouette hidden for extra discretion. Toggle above anytime to view.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // Ayurvedic Ritu-Charya & Grounding Insights
        item(key = "ritu_charya") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = KalaColors.IndigoCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Ayurvedic Ritu-Charya • ${dashboard.prediction.activePhase.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = KalaColors.PhaseOvulatory
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(KalaColors.VelvetSurface)
                            .padding(12.dp)
                    ) {
                        Text("Warm Nourishment & Infusions", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(ck.rituCharyaNourishment, style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(KalaColors.VelvetSurface)
                            .padding(12.dp)
                    ) {
                        Text("Gentle Mobility & Circadian Alignment", style = MaterialTheme.typography.labelMedium, color = KalaColors.PhaseFollicular)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(ck.rituCharyaMovement, style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                    }
                }
            }
        }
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

        // Subtle vertical lunar meridian axis
        drawLine(
            color = KalaColors.IndigoBorder,
            start = Offset(cx, h * 0.04f),
            end = Offset(cx, h * 0.96f),
            strokeWidth = 1.dp.toPx()
        )

        val lineColor = KalaColors.LavenderMuted.copy(alpha = 0.72f)
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)

        // Head oval
        drawCircle(
            color = lineColor,
            radius = w * 0.13f,
            center = Offset(cx, h * 0.11f),
            style = stroke
        )

        // Graceful starlight silhouette contour (neck -> shoulders -> waist -> hips -> legs -> feet)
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

        // Luminous orbital focus point at normalized body Y
        val targetY = (h * focusY).coerceIn(h * 0.06f, h * 0.95f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(KalaColors.RoseGold.copy(alpha = 0.65f), Color.Transparent),
                center = Offset(cx, targetY),
                radius = 28.dp.toPx()
            ),
            radius = 28.dp.toPx(),
            center = Offset(cx, targetY)
        )
        drawCircle(
            color = KalaColors.RoseGold,
            radius = 6.dp.toPx(),
            center = Offset(cx, targetY)
        )
        drawCircle(
            color = KalaColors.StarlightIvory,
            radius = 2.5.dp.toPx(),
            center = Offset(cx, targetY)
        )
    }
}
