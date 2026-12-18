package com.kala.lunar.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.room.Room
import com.kala.lunar.MainActivity
import com.kala.lunar.data.local.KalaDatabase
import com.kala.lunar.domain.astronomy.MeeusLunarCalculator
import com.kala.lunar.domain.cycle.AdaptiveCyclePredictor
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePhase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.cos

class LunarGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (tithiShort, phaseDisplay, ringColor, phaseFrac) = withContext(Dispatchers.IO) {
            val db = Room.databaseBuilder(
                context,
                KalaDatabase::class.java,
                KalaDatabase.DATABASE_NAME
            ).build()
            val profile = db.contextProfileDao().getProfileOnce()?.toDomain() ?: ContextProfile()
            val cycles = db.cycleDao().getAllOnce().map { it.toDomain() }
            val logs = db.dailyLogDao().getAllOnce().map { it.toDomain() }
            db.close()

            val today = LocalDate.now().toEpochDay()
            val lunar = MeeusLunarCalculator.calculateForDate(
                epochDay = today,
                longitudeDeg = profile.longitude,
                timeZoneOffsetHours = profile.timeZoneOffsetHours
            )
            val pred = AdaptiveCyclePredictor.predict(cycles, logs, profile, today)
            val ringHex = when (pred.activePhase) {
                CyclePhase.MENSTRUAL -> Color.parseColor("#E85D75")
                CyclePhase.FOLLICULAR -> Color.parseColor("#F4A261")
                CyclePhase.OVULATORY -> Color.parseColor("#6ED6A5")
                CyclePhase.LUTEAL -> Color.parseColor("#8E7CC3")
            }
            val shortTithi = lunar.tithiName.replace(" Paksha", "")
            Quadruple(shortTithi, "${lunar.phaseDisplayName} • ${lunar.illuminationPercent}%", ringHex, lunar.phaseFraction)
        }

        val moonBitmap = renderMoonRingBitmap(phaseFrac, ringColor)

        provideContent {
            Row(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(androidx.compose.ui.graphics.Color(0xFF090714)))
                    .cornerRadius(22.dp)
                    .clickable(actionStartActivity<MainActivity>())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(moonBitmap),
                    contentDescription = "Lunar phase",
                    modifier = GlanceModifier.size(44.dp)
                )
                Spacer(modifier = GlanceModifier.width(12.dp))
                Column {
                    Text(
                        text = tithiShort,
                        style = TextStyle(
                            color = ColorProvider(androidx.compose.ui.graphics.Color(0xFFF5F2FA)),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Text(
                        text = phaseDisplay,
                        style = TextStyle(
                            color = ColorProvider(androidx.compose.ui.graphics.Color(0xFFA99EC4)),
                            fontSize = 11.sp
                        )
                    )
                }
            }
        }
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private fun renderMoonRingBitmap(phaseFraction: Double, ringColor: Int): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ringColor
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        canvas.drawCircle(cx, cy, 52f, ringPaint)

        val r = 34f
        val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1B1536") }
        val litPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F5F2FA") }
        canvas.drawCircle(cx, cy, r, darkPaint)

        // Draw illuminated portion accurately using half-circle + ellipse terminator
        val cosPhase = cos(phaseFraction * 2.0 * Math.PI).toFloat()
        val rect = RectF(cx - r, cy - r, cx + r, cy + r)
        val waxing = phaseFraction <= 0.5
        if (waxing) {
            canvas.drawArc(rect, -90f, 180f, true, litPaint)
            val rx = r * kotlin.math.abs(cosPhase)
            val oval = RectF(cx - rx, cy - r, cx + rx, cy + r)
            val overlayPaint = if (cosPhase >= 0f) darkPaint else litPaint
            canvas.drawOval(oval, overlayPaint)
        } else {
            canvas.drawArc(rect, 90f, 180f, true, litPaint)
            val rx = r * kotlin.math.abs(cosPhase)
            val oval = RectF(cx - rx, cy - r, cx + rx, cy + r)
            val overlayPaint = if (cosPhase >= 0f) darkPaint else litPaint
            canvas.drawOval(oval, overlayPaint)
        }
        return bmp
    }
}

class LunarGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LunarGlanceWidget()
}
