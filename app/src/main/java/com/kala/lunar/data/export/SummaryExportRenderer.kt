package com.kala.lunar.data.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.kala.lunar.domain.model.ChandraKalaInsight
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.CycleVariabilitySummary
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.LunarSnapshot
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.cos
import kotlin.math.sin

enum class SummaryTheme(val label: String) {
    COSMIC_NIGHT("Cosmic Night"),
    WARM_PASTEL("Warm Pastel")
}

data class SummaryExportOptions(
    val includeCycleHistory: Boolean = true,
    val includeCurrentDayAndWindow: Boolean = true,
    val includeReassuranceContext: Boolean = true,
    val includeComfortTips: Boolean = true,
    val includeSymptomClotLog: Boolean = false,
    val includeMoonAndChandraKala: Boolean = false,
    val discreetHeaderMode: Boolean = true,
    val theme: SummaryTheme = SummaryTheme.COSMIC_NIGHT
)

data class SummaryBundleData(
    val prediction: CyclePrediction,
    val variability: CycleVariabilitySummary,
    val lunar: LunarSnapshot,
    val chandraKala: ChandraKalaInsight,
    val profile: ContextProfile,
    val recentLogs: List<DailyLogRecord>,
    val comfortTips: List<String>,
    val todayEpochDay: Long
)

@Singleton
class SummaryExportRenderer @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy")

    suspend fun renderPngBitmap(
        data: SummaryBundleData,
        options: SummaryExportOptions
    ): Bitmap = withContext(Dispatchers.Default) {
        val w = 1080
        val h = 1920
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawSummaryContent(canvas, w.toFloat(), h.toFloat(), data, options, scale = 1f)
        bmp
    }

    suspend fun exportPngToShareUri(
        data: SummaryBundleData,
        options: SummaryExportOptions
    ): Uri = withContext(Dispatchers.IO) {
        val bmp = renderPngBitmap(data, options)
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "kala_summary_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun savePngToGallery(
        data: SummaryBundleData,
        options: SummaryExportOptions
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = renderPngBitmap(data, options)
            val filename = "Kala_Summary_${LocalDate.ofEpochDay(data.todayEpochDay)}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Kala")
                }
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not open MediaStore")
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
            } ?: error("Could not write PNG stream")
            "Saved to Pictures/Kala/$filename"
        }
    }

    suspend fun exportPdfToShareUri(
        data: SummaryBundleData,
        options: SummaryExportOptions
    ): Uri = withContext(Dispatchers.IO) {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        // Map 1080x1920 logical coordinate space cleanly inside A4 595x842
        val scale = 595f / 1080f
        page.canvas.save()
        page.canvas.scale(scale, 842f / 1920f)
        drawSummaryContent(page.canvas, 1080f, 1920f, data, options, scale = 1f)
        page.canvas.restore()
        pdf.finishPage(page)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "kala_summary_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun drawSummaryContent(
        canvas: Canvas,
        w: Float,
        h: Float,
        data: SummaryBundleData,
        options: SummaryExportOptions,
        @Suppress("UNUSED_PARAMETER") scale: Float
    ) {
        val isDark = options.theme == SummaryTheme.COSMIC_NIGHT
        val bgTop = if (isDark) Color.parseColor("#090714") else Color.parseColor("#FDF6F4")
        val bgBot = if (isDark) Color.parseColor("#181230") else Color.parseColor("#F5EBF6")
        val cardBg = if (isDark) Color.parseColor("#1B1536") else Color.parseColor("#FFFFFF")
        val cardStroke = if (isDark) Color.parseColor("#352B5C") else Color.parseColor("#EADCE8")
        val textPrimary = if (isDark) Color.parseColor("#F5F2FA") else Color.parseColor("#2A1F33")
        val textSecondary = if (isDark) Color.parseColor("#A99EC4") else Color.parseColor("#6E5D7C")
        val accentRose = if (isDark) Color.parseColor("#E85D75") else Color.parseColor("#D45B73")
        val accentAmber = if (isDark) Color.parseColor("#F4A261") else Color.parseColor("#C97B42")
        val accentMint = if (isDark) Color.parseColor("#6ED6A5") else Color.parseColor("#3B9B74")

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h, bgTop, bgBot, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // Subtle star dots in cosmic mode
        if (isDark) {
            val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 245, 242, 250) }
            val coords = listOf(120f to 140f, 940f to 190f, 830f to 310f, 210f to 270f, 960f to 820f, 110f to 1450f)
            coords.forEach { (sx, sy) -> canvas.drawCircle(sx, sy, 3.5f, starPaint) }
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 52f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 28f
        }
        val cardTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentAmber
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 27f
        }
        val mutedBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 24f
        }

        var y = 110f
        val left = 72f
        val right = w - 72f

        // Header
        val headerTitle = if (options.discreetHeaderMode) "Kalā • Lunar Rhythm Notes" else "Kalā • Cycle & Wellness Brief"
        canvas.drawText(headerTitle, left, y, titlePaint)
        y += 44f
        val dateStr = LocalDate.ofEpochDay(data.todayEpochDay).format(dateFmt)
        canvas.drawText("$dateStr • ${data.profile.cityName}", left, y, subtitlePaint)

        // Small decorative crescent on top right
        drawMiniMoon(canvas, right - 44f, 112f, 34f, data.lunar.phaseFraction, accentRose, cardBg)
        y += 56f

        fun drawCard(title: String, lines: List<String>, accent: Int = accentAmber) {
            if (lines.isEmpty() || y > h - 180f) return
            val wrapped = lines.flatMap { wrapText(it, bodyPaint, right - left - 64f) }
            val cardHeight = 86f + wrapped.size * 38f
            val rect = RectF(left, y, right, y + cardHeight)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cardStroke
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            canvas.drawRoundRect(rect, 32f, 32f, fillPaint)
            canvas.drawRoundRect(rect, 32f, 32f, strokePaint)

            cardTitlePaint.color = accent
            canvas.drawText(title, left + 32f, y + 48f, cardTitlePaint)
            var ly = y + 92f
            wrapped.forEach { line ->
                canvas.drawText(line, left + 32f, ly, bodyPaint)
                ly += 38f
            }
            y += cardHeight + 28f
        }

        if (options.includeCurrentDayAndWindow) {
            val nextStr = LocalDate.ofEpochDay(data.prediction.predictedNextStartEpochDay).format(dateFmt)
            val earlyStr = LocalDate.ofEpochDay(data.prediction.earlierBaselineEpochDay).format(dateFmt)
            val extStr = LocalDate.ofEpochDay(data.prediction.stressExtendedEpochDay).format(dateFmt)
            drawCard(
                title = "CURRENT WINDOW",
                lines = listOf(
                    "Rhythm Day ${data.prediction.currentCycleDay} • ${data.prediction.activePhase.title}",
                    "Most likely next shift: $nextStr (${data.prediction.daysUntilNextPeriod} days)",
                    "Adaptive range: $earlyStr – $extStr (${data.prediction.confidenceLabel})"
                ),
                accent = accentRose
            )
        }

        if (options.includeCycleHistory) {
            val recentBars = data.variability.completedCycleLengths.takeLast(5)
            val historyLine = if (recentBars.isNotEmpty()) {
                recentBars.joinToString("  |  ") { "${it.first}: ${it.second}d" }
            } else {
                "Baseline cycle: ${data.variability.baselineLength} days"
            }
            drawCard(
                title = "CYCLE-BY-CYCLE HISTORY",
                lines = listOf(
                    historyLine,
                    "Average length: ${data.variability.averageLength}d • Average bleed: ${data.variability.averageBleedDays}d"
                ),
                accent = accentAmber
            )
        }

        if (options.includeReassuranceContext) {
            drawCard(
                title = "IS IT NORMAL? — CONTEXT",
                lines = listOf(data.variability.clinicalRangeNote),
                accent = accentMint
            )
        }

        if (options.includeComfortTips && data.comfortTips.isNotEmpty()) {
            drawCard(
                title = "DAILY COMFORT & WELLNESS",
                lines = data.comfortTips.take(3).map { "• $it" },
                accent = accentAmber
            )
        }

        if (options.includeSymptomClotLog) {
            val notable = data.recentLogs.take(4).map { log ->
                val d = LocalDate.ofEpochDay(log.epochDay).format(DateTimeFormatter.ofPattern("dd MMM"))
                val clotPart = if (log.clotCount > 0) ", Clots: ${log.clotCount} (${log.clotSize.label})" else ""
                "$d — Flow: ${log.flow.label}, Cramps: ${log.crampIntensity}/10$clotPart"
            }
            drawCard(
                title = "RECENT SYMPTOM & CLOT LOG",
                lines = notable.ifEmpty { listOf("No symptom entries recorded in the recent window.") },
                accent = accentRose
            )
        }

        if (options.includeMoonAndChandraKala) {
            drawCard(
                title = "LUNAR TITHI & CHANDRA KALĀ",
                lines = listOf(
                    "${data.lunar.tithiName} • ${data.lunar.phaseDisplayName} (${data.lunar.illuminationPercent}% lit)",
                    "Focus point: ${data.chandraKala.focusZoneLabel} — ${data.chandraKala.affectionateNote}"
                ),
                accent = accentMint
            )
        }

        // Footer
        canvas.drawText(
            "Generated privately on-device with Kalā",
            left,
            h - 64f,
            mutedBodyPaint
        )
    }

    private fun drawMiniMoon(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        r: Float,
        phaseFraction: Double,
        glowColor: Int,
        cutColor: Int
    ) {
        val litPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = glowColor }
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cutColor }
        canvas.drawCircle(cx, cy, r, litPaint)
        val offset = (cos(phaseFraction * 2.0 * Math.PI) * r * 0.85).toFloat()
        val shiftX = if (phaseFraction < 0.5) -offset else offset
        canvas.drawCircle(cx + shiftX * 0.55f + r * 0.35f * sin(phaseFraction * Math.PI).toFloat(), cy - r * 0.1f, r * 0.86f, shadowPaint)
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val test = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(test) <= maxWidth) {
                current = StringBuilder(test)
            } else {
                if (current.isNotEmpty()) lines += current.toString()
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines += current.toString()
        return lines
    }
}
