package com.kala.lunar.data.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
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
import com.kala.lunar.domain.model.ShareSummaryAnalysis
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
    SOFT_PASTEL_DAWN("Botanical Paper"),
    COSMIC_NIGHT("Cosmic Almanac"),
    CLINICAL_BRIEF("Clinical Brief")
}

data class SummaryExportOptions(
    val includeCycleHistory: Boolean = true,
    val includeCurrentDayAndWindow: Boolean = true,
    val includeHormoneGraph: Boolean = true,
    val includeReassuranceContext: Boolean = true,
    val includeComfortTips: Boolean = true,
    val includeSymptomClotLog: Boolean = false,
    val includeMoonAndChandraKala: Boolean = false,
    val discreetHeaderMode: Boolean = true,
    val customSubtitle: String = "",
    val theme: SummaryTheme = SummaryTheme.SOFT_PASTEL_DAWN
)

data class SummaryBundleData(
    val prediction: CyclePrediction,
    val variability: CycleVariabilitySummary,
    val analysis: ShareSummaryAnalysis,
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
    private val dateFmt = DateTimeFormatter.ofPattern("dd MMM")

    suspend fun renderPngBitmap(
        data: SummaryBundleData,
        options: SummaryExportOptions
    ): Bitmap = withContext(Dispatchers.Default) {
        val w = 1080
        val h = 1920
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawEditorialSummary(canvas, w.toFloat(), h.toFloat(), data, options)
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
        val scaleX = 595f / 1080f
        val scaleY = 842f / 1920f
        page.canvas.save()
        page.canvas.scale(scaleX, scaleY)
        drawEditorialSummary(page.canvas, 1080f, 1920f, data, options)
        page.canvas.restore()
        pdf.finishPage(page)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "kala_summary_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun drawEditorialSummary(
        canvas: Canvas,
        w: Float,
        h: Float,
        data: SummaryBundleData,
        options: SummaryExportOptions
    ) {
        val isDark = options.theme == SummaryTheme.COSMIC_NIGHT
        val isClinical = options.theme == SummaryTheme.CLINICAL_BRIEF

        // 1. Background editorial canvas: Botanical Paper / Cosmic Almanac / Clinical Brief
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        when (options.theme) {
            SummaryTheme.COSMIC_NIGHT -> {
                bgPaint.shader = LinearGradient(
                    0f, 0f, w, h,
                    intArrayOf(Color.parseColor("#0A0716"), Color.parseColor("#161030"), Color.parseColor("#0B0819")),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(w * 0.5f, h * 0.16f, w * 0.7f, Color.argb(65, 233, 178, 168), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                }
                canvas.drawRect(0f, 0f, w, h, glow)
                // Hairline rose-gold Almanac border + delicate corner constellation dots
                val frameP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(85, 233, 178, 168)
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                }
                canvas.drawRoundRect(RectF(28f, 28f, w - 28f, h - 28f), 28f, 28f, frameP)
                val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(90, 245, 242, 250) }
                listOf(100f to 130f, 940f to 170f, 845f to 285f, 195f to 240f, 965f to 870f, 92f to 1460f, 955f to 1640f).forEach { (sx, sy) ->
                    canvas.drawCircle(sx, sy, 3.2f, starPaint)
                }
            }
            SummaryTheme.CLINICAL_BRIEF -> {
                bgPaint.color = Color.parseColor("#FFFFFF")
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                val ruleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#CBD5E1")
                    style = Paint.Style.STROKE
                    strokeWidth = 2.5f
                }
                canvas.drawRect(28f, 28f, w - 28f, h - 28f, ruleP)
                canvas.drawRect(0f, 0f, w, 18f, Paint().apply { color = Color.parseColor("#0F172A") })
            }
            SummaryTheme.SOFT_PASTEL_DAWN -> {
                bgPaint.shader = LinearGradient(
                    0f, 0f, w * 0.85f, h,
                    intArrayOf(
                        Color.parseColor("#FFF6E9"),
                        Color.parseColor("#FBE8F0"),
                        Color.parseColor("#EBE2F8")
                    ),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                val peachGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(w * 0.18f, h * 0.12f, w * 0.65f, Color.argb(95, 255, 232, 200), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                }
                canvas.drawRect(0f, 0f, w, h, peachGlow)
            }
        }

        val textPrimary = when {
            isDark -> Color.parseColor("#F6F2FB")
            isClinical -> Color.parseColor("#0F172A")
            else -> Color.parseColor("#3B1F37")
        }
        val textSecondary = when {
            isDark -> Color.parseColor("#B4A9CD")
            isClinical -> Color.parseColor("#475569")
            else -> Color.parseColor("#6D5E6F")
        }
        val textRow = when {
            isDark -> Color.parseColor("#EAE3F5")
            isClinical -> Color.parseColor("#1E293B")
            else -> Color.parseColor("#2A222D")
        }
        val cardFill = when {
            isDark -> Color.parseColor("#1B1536")
            isClinical -> Color.parseColor("#F8FAFC")
            else -> Color.parseColor("#FFFFFF")
        }
        val cardShadow = when {
            isDark -> Color.argb(65, 0, 0, 0)
            isClinical -> Color.argb(12, 15, 23, 42)
            else -> Color.argb(24, 92, 62, 102)
        }
        val dividerColor = when {
            isDark -> Color.parseColor("#2E2554")
            isClinical -> Color.parseColor("#CBD5E1")
            else -> Color.parseColor("#EAE4EC")
        }
        val sageFill = when {
            isDark -> Color.parseColor("#182724")
            isClinical -> Color.parseColor("#F1F5F9")
            else -> Color.parseColor("#DFE6DF")
        }
        val moonHeroColor = when {
            isDark -> Color.parseColor("#E9B2A8")
            isClinical -> Color.parseColor("#334155")
            else -> Color.parseColor("#DEC0D2")
        }
        val moonBadgeColor = when {
            isDark -> Color.parseColor("#A795D6")
            isClinical -> Color.parseColor("#64748B")
            else -> Color.parseColor("#CEC3E2")
        }
        val pillNeutralFill = when {
            isDark -> Color.parseColor("#282049")
            isClinical -> Color.parseColor("#E2E8F0")
            else -> Color.parseColor("#F3ECEA")
        }
        val pillCurrentFill = when {
            isDark -> Color.parseColor("#3A254B")
            isClinical -> Color.parseColor("#E2E8F0")
            else -> Color.parseColor("#F0E6F2")
        }
        val pillGapFill = when {
            isDark -> Color.parseColor("#2F2748")
            isClinical -> Color.parseColor("#F1F5F9")
            else -> Color.parseColor("#F2EDF5")
        }
        val bulletDotColor = when {
            isDark -> Color.parseColor("#E9B2A8")
            isClinical -> Color.parseColor("#334155")
            else -> Color.parseColor("#C7BAC6")
        }
        val heartColor = when {
            isDark -> Color.parseColor("#6ED6A5")
            isClinical -> Color.parseColor("#475569")
            else -> Color.parseColor("#B8A5B4")
        }

        val marginX = 64f
        val contentW = w - marginX * 2f

        // 2. Centered Header Crescent + Title + Date Range Subtitle
        drawCrescent(canvas, w / 2f, 92f, 34f, moonHeroColor, isDarkBg = isDark)

        val titleText = if (options.discreetHeaderMode) data.analysis.title.ifBlank { "Cycle Summary" } else "Cycle & Wellness Brief"
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 74f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            letterSpacing = 0.01f
        }
        canvas.drawText(titleText, w / 2f, 198f, titlePaint)

        // Delicate celestial hairline accent divider under title
        val accentLineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = moonHeroColor
            strokeWidth = 2.5f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(w / 2f - 110f, 214f, w / 2f - 18f, 214f, accentLineP)
        canvas.drawLine(w / 2f + 18f, 214f, w / 2f + 110f, 214f, accentLineP)
        canvas.drawCircle(w / 2f, 214f, 4.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = moonHeroColor })

        val subText = options.customSubtitle.ifBlank { data.analysis.dateRangeSubtitle }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 33f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText(subText, w / 2f, 256f, subPaint)

        var y = 278f

        // 2b. Quick 1-Glance 3-Pill Stat Strip (Day • Avg • Next Phase / Bleed Date)
        val nextStartStr = LocalDate.ofEpochDay(data.prediction.predictedNextStartEpochDay).format(dateFmt)
        val stripH = 82f
        val pillGap = 18f
        val pillW = (contentW - pillGap * 2f) / 3f
        val stats = listOf(
            "TODAY" to "Day ${data.prediction.currentCycleDay}",
            "AVG RHYTHM" to "${data.variability.averageLength}d • ${data.variability.averageBleedDays}d",
            "NEXT PHASE" to "~$nextStartStr"
        )
        stats.forEachIndexed { idx, (lbl, valStr) ->
            val px = marginX + idx * (pillW + pillGap)
            val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cardFill
                setShadowLayer(14f, 0f, 5f, cardShadow)
            }
            canvas.drawRoundRect(RectF(px, y, px + pillW, y + stripH), 26f, 26f, fillP)
            val lblP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textSecondary
                textSize = 18f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val valP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (idx == 2) (if (isDark) Color.parseColor("#FF7A98") else Color.parseColor("#C74B6B")) else textPrimary
                textSize = 27f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(lbl, px + pillW / 2f, y + 31f, lblP)
            canvas.drawText(valStr, px + pillW / 2f, y + 63f, valP)
        }
        y += stripH + 28f

        fun drawShadowCard(left: Float, top: Float, right: Float, bottom: Float, radius: Float, fillCol: Int) {
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fillCol
                setShadowLayer(24f, 0f, 10f, cardShadow)
            }
            canvas.drawRoundRect(RectF(left, top, right, bottom), radius, radius, shadowPaint)
        }

        // 3. Cycle-by-Cycle Card (matches Screenshot 2's ultra-clean pill-badge layout!)
        if (options.includeCycleHistory) {
            val rows = data.analysis.cycleRows.ifEmpty {
                listOf(
                    com.kala.lunar.domain.model.CycleGapRow(
                        rangeLabel = "Baseline Rhythm",
                        durationLabel = "${data.variability.baselineLength} days",
                        badgeText = "Current",
                        isCurrent = true
                    )
                )
            }
            val compact = options.includeHormoneGraph || options.includeCurrentDayAndWindow
            val rowH = if (compact) 60f else 80f
            val cardTopPad = if (compact) 86f else 108f
            val cardH = cardTopPad + rows.size * rowH + 20f
            drawShadowCard(marginX, y, w - marginX, y + cardH, 40f, cardFill)

            val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textPrimary
                textSize = if (compact) 36f else 42f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("Cycle-by-Cycle", marginX + 44f, y + if (compact) 56f else 72f, hPaint)
            drawCrescent(canvas, w - marginX - 66f, y + if (compact) 46f else 58f, if (compact) 24f else 28f, moonBadgeColor, isDarkBg = isDark)

            val rangePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textRow
                textSize = if (compact) 27f else 31f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val durPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textRow
                textSize = if (compact) 27f else 31f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textRow
                textSize = if (compact) 23f else 27f
            }
            val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = dividerColor
                strokeWidth = 2f
            }

            rows.forEachIndexed { idx, row ->
                val ry = y + cardTopPad + idx * rowH
                if (idx > 0) {
                    canvas.drawLine(marginX + 44f, ry, w - marginX - 44f, ry, divPaint)
                }
                val baselineY = ry + if (compact) 38f else 54f
                canvas.drawText(row.rangeLabel, marginX + 44f, baselineY, rangePaint)

                val rightEdge = w - marginX - 44f
                val pTop = ry + if (compact) 10f else 18f
                val pBot = ry + if (compact) 50f else 70f
                if (row.badgeText.isNotBlank()) {
                    val bText = "(${row.badgeText})"
                    val bWidth = badgePaint.measureText(bText)
                    val durText = row.durationLabel
                    val durWidth = durPaint.measureText(durText)
                    val pillCol = when {
                        row.isCurrent -> pillCurrentFill
                        row.isGapEstimate -> pillGapFill
                        else -> pillNeutralFill
                    }
                    if (row.isBaseline) {
                        val combinedW = durWidth + 12f + bWidth + 28f
                        val pLeft = rightEdge - combinedW
                        canvas.drawRoundRect(
                            RectF(pLeft, pTop, rightEdge, pBot),
                            22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pillCol }
                        )
                        canvas.drawText(durText, pLeft + 14f, baselineY, durPaint)
                        badgePaint.color = textSecondary
                        canvas.drawText(bText, pLeft + 14f + durWidth + 10f, baselineY, badgePaint)
                    } else if (row.isCurrent) {
                        val pillW = bWidth + 26f
                        val pLeft = rightEdge - pillW
                        canvas.drawRoundRect(
                            RectF(pLeft, pTop, rightEdge, pBot),
                            22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pillCol }
                        )
                        badgePaint.color = textPrimary
                        canvas.drawText(bText, pLeft + 13f, baselineY, badgePaint)
                        canvas.drawText(durText, pLeft - 12f - durWidth, baselineY, durPaint)
                    } else {
                        badgePaint.color = textSecondary
                        canvas.drawText(bText, rightEdge - bWidth, baselineY, badgePaint)
                        canvas.drawText(durText, rightEdge - bWidth - 10f - durWidth, baselineY, durPaint)
                    }
                } else {
                    val dw = durPaint.measureText(row.durationLabel)
                    canvas.drawText(row.durationLabel, rightEdge - dw, baselineY, durPaint)
                }
            }
            y += cardH + 22f
        }

        // 3b. Optional Today's Cycle & Hormone Curve Graph Card (with mini legend & dates!)
        if (options.includeHormoneGraph && y < h - 420f) {
            val gH = 266f
            drawShadowCard(marginX, y, w - marginX, y + gH, 38f, cardFill)
            val gTitleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textPrimary
                textSize = 36f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            canvas.drawText("Today's Cycle Graph", marginX + 44f, y + 56f, gTitleP)
            val tagP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textSecondary
                textSize = 24f
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("Day ${data.prediction.currentCycleDay} • ${data.prediction.activePhase.shortLabel}", w - marginX - 44f, y + 54f, tagP)

            val curve = com.kala.lunar.domain.cycle.HormoneCurveEngine.generateCurve(
                data.prediction.expectedCycleLength,
                data.prediction.expectedBleedLength
            )
            val estCol = if (isDark) Color.parseColor("#7BE3B8") else Color.parseColor("#369E76")
            val progCol = if (isDark) Color.parseColor("#B49CF7") else Color.parseColor("#8164C4")
            val lhCol = if (isDark) Color.parseColor("#FFB469") else Color.parseColor("#E0883F")
            if (curve.size >= 2) {
                val gx0 = marginX + 48f
                val gx1 = w - marginX - 48f
                val gyTop = y + 84f
                val gyBot = y + gH - 72f
                val gW = gx1 - gx0
                val gSpanH = gyBot - gyTop
                val stepX = gW / (curve.size - 1).toFloat()

                fun drawCurvePath(color: Int, sel: (com.kala.lunar.domain.model.HormonePoint) -> Float) {
                    val path = Path()
                    curve.forEachIndexed { idx, pt ->
                        val cx = gx0 + idx * stepX
                        val cy = gyBot - gSpanH * sel(pt)
                        if (idx == 0) path.moveTo(cx, cy) else path.lineTo(cx, cy)
                    }
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        this.color = color
                        style = Paint.Style.STROKE
                        strokeWidth = 6f
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
                    canvas.drawPath(path, p)
                }

                canvas.drawLine(gx0, gyBot, gx1, gyBot, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dividerColor; strokeWidth = 2f })
                drawCurvePath(estCol) { it.estrogenNormalized }
                drawCurvePath(progCol) { it.progesteroneNormalized }
                drawCurvePath(lhCol) { it.lhNormalized }

                val cDayIdx = (data.prediction.currentCycleDay - 1).coerceIn(0, curve.lastIndex)
                val beaconX = gx0 + cDayIdx * stepX
                val beaconY = gyBot - gSpanH * curve[cDayIdx].estrogenNormalized
                val dashP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isDark) Color.parseColor("#FF7A98") else Color.parseColor("#C74B6B")
                    strokeWidth = 3.5f
                    pathEffect = android.graphics.DashPathEffect(floatArrayOf(10f, 8f), 0f)
                }
                canvas.drawLine(beaconX, gyTop - 4f, beaconX, gyBot + 6f, dashP)
                canvas.drawCircle(beaconX, beaconY, 11f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dashP.color })
                canvas.drawCircle(beaconX, beaconY, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

                // Mini visual legend + start/today/next date ticks
                val legY = gyBot + 36f
                val legP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textSecondary; textSize = 20f }
                listOf(Triple(estCol, "Estrogen", gx0), Triple(progCol, "Progesterone", gx0 + 185f), Triple(lhCol, "LH Peak", gx0 + 425f)).forEach { (col, lbl, lx) ->
                    canvas.drawRoundRect(RectF(lx, legY - 11f, lx + 26f, legY - 4f), 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
                    canvas.drawText(lbl, lx + 34f, legY, legP)
                }
                val startEp = data.prediction.activeCycleStartEpochDay ?: (data.todayEpochDay - data.prediction.currentCycleDay + 1)
                val dTickP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textSecondary; textSize = 18f; textAlign = Paint.Align.RIGHT }
                val startStr = LocalDate.ofEpochDay(startEp).format(dateFmt)
                canvas.drawText("D1 $startStr  →  ~$nextStartStr", gx1, legY, dTickP)
            }
            y += gH + 26f
        }

        // Optional Current Window mini-card if enabled (poetic "Next phase" + explicit bleeding start date!)
        if (options.includeCurrentDayAndWindow && y < h - 300f) {
            val earlyStr = LocalDate.ofEpochDay(data.prediction.earlierBaselineEpochDay).format(dateFmt)
            val nextStr = LocalDate.ofEpochDay(data.prediction.predictedNextStartEpochDay).format(dateFmt)
            val extStr = LocalDate.ofEpochDay(data.prediction.stressExtendedEpochDay).format(dateFmt)
            val lines = listOf(
                "Next phase window: $earlyStr – $extStr",
                "Expected bleeding start: ~$nextStr (${data.prediction.daysUntilNextPeriod} days away)"
            )
            y = drawBulletCard(
                canvas = canvas,
                left = marginX,
                top = y,
                right = w - marginX,
                title = "Next Phase & Bleed Date",
                bullets = lines,
                cardFill = cardFill,
                titleColor = textPrimary,
                textColor = textRow,
                bulletColor = moonHeroColor,
                shadowColor = cardShadow,
                trailingIcon = { cx, cy -> drawCrescent(canvas, cx, cy, 22f, moonHeroColor, isDarkBg = isDark) }
            ) + 24f
        }

        // 4. Sage-Mist "Why It Is Normal" Card with Heart-Check Icon
        if (options.includeReassuranceContext && data.analysis.whyNormalBullets.isNotEmpty()) {
            y = drawBulletCard(
                canvas = canvas,
                left = marginX,
                top = y,
                right = w - marginX,
                title = data.analysis.whyNormalTitle,
                bullets = data.analysis.whyNormalBullets,
                cardFill = sageFill,
                titleColor = textPrimary,
                textColor = textRow,
                bulletColor = bulletDotColor,
                shadowColor = cardShadow,
                trailingIcon = null,
                inlineTitleIcon = { ix, iy -> drawHeartCheck(canvas, ix, iy, 20f, heartColor, sageFill) }
            ) + 22f
        }

        // 5. White "What Helps at Home" Card with Sun, Walking Figure & Sleep Moon-zZ Icons
        if (options.includeComfortTips && data.analysis.homeHelpBullets.isNotEmpty()) {
            y = drawBulletCard(
                canvas = canvas,
                left = marginX,
                top = y,
                right = w - marginX,
                title = data.analysis.homeHelpTitle,
                bullets = data.analysis.homeHelpBullets,
                cardFill = cardFill,
                titleColor = textPrimary,
                textColor = textRow,
                bulletColor = bulletDotColor,
                shadowColor = cardShadow,
                trailingIcon = { rx, ry ->
                    drawSunIcon(canvas, rx - 118f, ry, 20f, Color.parseColor("#E6BA56"))
                    drawWalkIcon(canvas, rx - 58f, ry, 20f)
                    drawSleepMoonIcon(canvas, rx - 4f, ry, 20f, moonBadgeColor, Color.parseColor("#6BA892"))
                }
            ) + 20f
        }

        // Optional Doctor View Symptom & Clot Log Card
        if (options.includeSymptomClotLog && y < h - 220f) {
            val lines = data.recentLogs.take(4).map { log ->
                val d = LocalDate.ofEpochDay(log.epochDay).format(dateFmt)
                val clotPart = if (log.clotCount > 0) ", ${log.clotCount} ${log.clotSize.label.lowercase()} clot(s)" else ""
                "$d — ${log.flow.label}, cramps ${log.crampIntensity}/10$clotPart"
            }.ifEmpty { listOf("No symptom logs recorded yet.") }
            y = drawBulletCard(
                canvas = canvas,
                left = marginX,
                top = y,
                right = w - marginX,
                title = "Symptom & Clot Log",
                bullets = lines,
                cardFill = cardFill,
                titleColor = textPrimary,
                textColor = textRow,
                bulletColor = Color.parseColor("#E85D75"),
                shadowColor = cardShadow,
                trailingIcon = null
            ) + 30f
        }

        // Optional Moon & Chandra Kalā Card
        if (options.includeMoonAndChandraKala && y < h - 180f) {
            y = drawBulletCard(
                canvas = canvas,
                left = marginX,
                top = y,
                right = w - marginX,
                title = "Lunar Tithi & Focus",
                bullets = listOf(
                    "${data.lunar.tithiName} • ${data.lunar.phaseDisplayName} (${data.lunar.illuminationPercent}% lit)",
                    "Focus: ${data.chandraKala.focusZoneLabel} — ${data.chandraKala.affectionateNote}"
                ),
                cardFill = cardFill,
                titleColor = textPrimary,
                textColor = textRow,
                bulletColor = moonBadgeColor,
                shadowColor = cardShadow,
                trailingIcon = null
            ) + 28f
        }

        // 6. Subtle Privacy Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 24f
            textAlign = Paint.Align.CENTER
            alpha = 185
        }
        canvas.drawText(
            "Kalā • ${data.analysis.sourceLabel} • Private on-device",
            w / 2f,
            h - 54f,
            footerPaint
        )
    }

    private fun drawBulletCard(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        title: String,
        bullets: List<String>,
        cardFill: Int,
        titleColor: Int,
        textColor: Int,
        bulletColor: Int,
        shadowColor: Int,
        trailingIcon: ((Float, Float) -> Unit)?,
        inlineTitleIcon: ((Float, Float) -> Unit)? = null
    ): Float {
        val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = titleColor
            textSize = 35f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 26.5f
        }
        val maxTextW = right - left - 120f
        val wrappedItems = bullets.map { wrapText(it, bPaint, maxTextW) }
        val lineCount = wrappedItems.sumOf { it.size }
        val cardH = 88f + lineCount * 35f + (bullets.size - 1).coerceAtLeast(0) * 10f + 22f

        val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cardFill
            setShadowLayer(20f, 0f, 7f, shadowColor)
        }
        canvas.drawRoundRect(RectF(left, top, right, top + cardH), 38f, 38f, fillP)

        val titleY = top + 56f
        canvas.drawText(title, left + 42f, titleY, hPaint)
        inlineTitleIcon?.invoke(left + 42f + hPaint.measureText(title) + 34f, titleY - 11f)
        trailingIcon?.invoke(right - 46f, titleY - 11f)

        var ly = top + 98f
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bulletColor }
        wrappedItems.forEach { lines ->
            canvas.drawCircle(left + 48f, ly - 9f, 6f, dotPaint)
            lines.forEach { line ->
                canvas.drawText(line, left + 70f, ly, bPaint)
                ly += 35f
            }
            ly += 10f
        }
        return top + cardH
    }

    private fun drawCrescent(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int, isDarkBg: Boolean) {
        val layerRect = RectF(cx - r * 1.4f, cy - r * 1.4f, cx + r * 1.4f, cy + r * 1.4f)
        val save = canvas.saveLayer(layerRect, null)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        canvas.drawCircle(cx, cy, r, p)
        val cut = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
        }
        canvas.drawCircle(cx + r * 0.48f, cy - r * 0.24f, r * 0.85f, cut)
        canvas.restoreToCount(save)
        if (isDarkBg) {
            // Subtle halo dot for cosmic card
            canvas.drawCircle(cx + r * 0.56f, cy - r * 0.46f, 3.5f, p)
        }
    }

    private fun drawHeartCheck(canvas: Canvas, cx: Float, cy: Float, s: Float, color: Int, checkColor: Int) {
        val path = Path().apply {
            moveTo(cx, cy + s * 0.9f)
            cubicTo(cx - s * 1.25f, cy + s * 0.1f, cx - s * 1.1f, cy - s * 0.9f, cx, cy - s * 0.35f)
            cubicTo(cx + s * 1.1f, cy - s * 0.9f, cx + s * 1.25f, cy + s * 0.1f, cx, cy + s * 0.9f)
            close()
        }
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        val check = Path().apply {
            moveTo(cx - s * 0.38f, cy + s * 0.02f)
            lineTo(cx - s * 0.08f, cy + s * 0.34f)
            lineTo(cx + s * 0.42f, cy - s * 0.22f)
        }
        canvas.drawPath(
            check,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = checkColor
                style = Paint.Style.STROKE
                strokeWidth = 5f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
        )
    }

    private fun drawSunIcon(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawCircle(cx, cy, r * 0.56f, p)
        for (i in 0 until 8) {
            val ang = i * Math.PI / 4.0
            canvas.drawLine(
                cx + (r * 0.78f * cos(ang)).toFloat(),
                cy + (r * 0.78f * sin(ang)).toFloat(),
                cx + (r * 1.12f * cos(ang)).toFloat(),
                cy + (r * 1.12f * sin(ang)).toFloat(),
                p
            )
        }
    }

    private fun drawWalkIcon(canvas: Canvas, cx: Float, cy: Float, s: Float) {
        val headP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E3B06B") }
        val bodyP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D45F5F")
            strokeWidth = 8f
            strokeCap = Paint.Cap.ROUND
        }
        val legP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475C8D")
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawCircle(cx, cy - s * 0.78f, s * 0.26f, headP)
        canvas.drawLine(cx, cy - s * 0.45f, cx - s * 0.05f, cy + s * 0.2f, bodyP)
        canvas.drawLine(cx - s * 0.02f, cy - s * 0.30f, cx - s * 0.32f, cy + s * 0.02f, bodyP.apply { strokeWidth = 5.5f })
        canvas.drawLine(cx - s * 0.02f, cy - s * 0.30f, cx + s * 0.32f, cy - s * 0.02f, bodyP)
        canvas.drawLine(cx - s * 0.05f, cy + s * 0.2f, cx - s * 0.42f, cy + s * 0.92f, legP)
        canvas.drawLine(cx - s * 0.05f, cy + s * 0.2f, cx + s * 0.36f, cy + s * 0.90f, legP)
    }

    private fun drawSleepMoonIcon(canvas: Canvas, cx: Float, cy: Float, r: Float, moonCol: Int, zCol: Int) {
        drawCrescent(canvas, cx - r * 0.1f, cy, r, moonCol, isDarkBg = false)
        val zPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = zCol
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Z", cx + r * 0.18f, cy - r * 0.18f, zPaint)
        zPaint.textSize = 15f
        canvas.drawText("z", cx + r * 0.56f, cy - r * 0.56f, zPaint)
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
