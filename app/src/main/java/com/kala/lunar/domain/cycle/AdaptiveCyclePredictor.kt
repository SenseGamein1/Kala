package com.kala.lunar.domain.cycle

import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CycleGapRow
import com.kala.lunar.domain.model.CyclePhase
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.CycleVariabilitySummary
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.FlowIntensity
import com.kala.lunar.domain.model.PhaseSymptomPattern
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.max
import kotlin.math.roundToInt

object AdaptiveCyclePredictor {

    private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM d")
    private val monthOnlyFormatter = DateTimeFormatter.ofPattern("MMM")
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMM yyyy")

    /**
     * FIGO / ACOG age-stratified typical menstrual cycle reference intervals.
     */
    fun clinicalNormalRangeForAge(exactAge: Int): IntRange = when {
        exactAge <= 17 -> 21..45
        exactAge in 18..25 -> 21..38
        else -> 21..35
    }

    /**
     * Weight-adjusted baseline fluid intake (33 mL/kg, rounded to 250 mL cups).
     */
    fun recommendedHydrationMl(weightKg: Float): Int = (weightKg.coerceIn(32f, 130f) * 33f).roundToInt().coerceIn(1400, 3600)

    fun recommendedHydrationCups(weightKg: Float): Int = (recommendedHydrationMl(weightKg) / 250f).roundToInt().coerceIn(5, 14)

    /**
     * Non-judgmental energy availability & metabolic comfort cue.
     */
    fun energyAvailabilityNote(profile: ContextProfile): String {
        val hMeters = (profile.heightCm.coerceIn(130, 200)) / 100f
        val bmi = profile.weightKg.coerceIn(32f, 130f) / (hMeters * hMeters)
        val cups = recommendedHydrationCups(profile.weightKg)
        val ml = recommendedHydrationMl(profile.weightKg)
        val litStr = String.format("%.1f L", ml / 1000f)
        return when {
            bmi < 18.5f -> "Hydration target: $cups cups (~$litStr/day). Because lower energy reserves can make HPO-axis signals more sensitive to stress, steady complex carbs, healthy fats & never skipping dinner help keep cycles steadier."
            else -> "Hydration target: $cups cups (~$litStr/day, ~33 mL/kg). Steady protein, iron-rich warm meals & consistent sleep protect ovulation regularity."
        }
    }

    fun predict(
        cycles: List<CycleRecord>,
        logs: List<DailyLogRecord>,
        profile: ContextProfile,
        todayEpochDay: Long
    ): CyclePrediction {
        val sorted = cycles.sortedBy { it.startEpochDay }
        val validIntervals = mutableListOf<Int>()
        var ignoredOutliers = 0

        for (i in 0 until sorted.lastIndex) {
            val current = sorted[i]
            val next = sorted[i + 1]
            val diff = (next.startEpochDay - current.startEpochDay).toInt()
            when {
                diff in 18..50 -> validIntervals += diff
                diff > 50 && current.isIntentionalSkipped && diff <= 95 -> validIntervals += diff
                diff > 50 -> ignoredOutliers++
            }
        }

        val expectedCycleLength = if (validIntervals.isEmpty()) {
            profile.baselineCycleLength.coerceIn(21, 45)
        } else {
            var ema = profile.baselineCycleLength.toDouble()
            val alpha = 0.42
            for (len in validIntervals) {
                ema = alpha * len + (1.0 - alpha) * ema
            }
            ema.roundToInt().coerceIn(21, 45)
        }

        val iqr = computeIqr(validIntervals, profile.lengthensUnderStress, profile.exactAge)

        val completedBleedLengths = sorted.mapNotNull { c ->
            c.bleedEndEpochDay?.let { end -> (end - c.startEpochDay).toInt() + 1 }?.takeIf { it in 2..10 }
        }
        val expectedBleedLength = if (completedBleedLengths.isNotEmpty()) {
            completedBleedLengths.average().roundToInt().coerceIn(2, 9)
        } else {
            profile.baselineBleedLength.coerceIn(2, 9)
        }

        val activeCycle = sorted.lastOrNull { it.startEpochDay <= todayEpochDay } ?: sorted.lastOrNull()
        val activeStart = activeCycle?.startEpochDay ?: (todayEpochDay - 10)
        val currentCycleDay = ((todayEpochDay - activeStart).toInt() + 1).coerceAtLeast(1)

        // Check active cycle high-stress correlation + persistent Context Profile stressors (e.g. NEET/exams/late nights)
        val recentActiveLogs = logs.filter { it.epochDay in activeStart..todayEpochDay }
        val avgStress = if (recentActiveLogs.isNotEmpty()) {
            recentActiveLogs.map { it.stressLevel }.average()
        } else 2.0
        val contextText = "${profile.lifestyleNotes} ${profile.rawContextStory}".lowercase()
        val hasChronicContextStressor = listOf(
            "neet", "jee", "upsc", "exam", "prep", "competitive", "hostel",
            "night shift", "deadline", "late", "irregular", "pcos", "sleep"
        ).any { contextText.contains(it) }
        val activeStressAdjusted = activeCycle?.stressAdjusted == true

        val highStressShift = when {
            profile.lengthensUnderStress && (avgStress >= 3.6 || activeStressAdjusted) -> 3
            profile.lengthensUnderStress && hasChronicContextStressor -> 2
            else -> 0
        }

        val predictedShift = if (highStressShift >= 3 || (highStressShift > 0 && currentCycleDay > expectedCycleLength - 10)) 1 else 0
        val predictedNextStart = activeStart + expectedCycleLength + predictedShift
        val halfSpread = max(1, (iqr / 2.0).roundToInt())
        val earlierBaseline = activeStart + max(21, expectedCycleLength - halfSpread)
        val stressExtended = predictedNextStart + max(2, iqr + highStressShift + if (profile.lengthensUnderStress) 1 else 0)

        val daysUntilNext = (predictedNextStart - todayEpochDay).toInt()
        val ovulationOffset = (expectedCycleLength - 14).coerceIn(expectedBleedLength + 3, expectedCycleLength - 7)
        val ovulationEpochDay = activeStart + ovulationOffset
        val fertileStart = ovulationEpochDay - 4
        val fertileEnd = ovulationEpochDay + 1

        val activePhase = phaseForEpochDay(
            epochDay = todayEpochDay,
            activeStart = activeStart,
            bleedLength = expectedBleedLength,
            fertileStart = fertileStart,
            fertileEnd = fertileEnd,
            actualBleedEnd = activeCycle?.bleedEndEpochDay,
            logsByDay = logs.associateBy { it.epochDay }
        )

        val confidenceLabel = when {
            validIntervals.size >= 4 && iqr <= 3 && highStressShift == 0 -> "High Precision (±${halfSpread}d)"
            validIntervals.size >= 2 && iqr <= 6 -> "Adaptive Window (±${halfSpread + 1}d)"
            else -> "Stress-Aware Window"
        }

        val confidenceExplanation = buildString {
            append("Weighted baseline of ${expectedCycleLength}d (age ${profile.exactAge})")
            if (iqr > 0) append(" with ${iqr}d IQR variance")
            if (ignoredOutliers > 0) append(" ($ignoredOutliers unlogged >50d gap ignored)")
            when {
                activeStressAdjusted || avgStress >= 3.6 ->
                    append(". Elevated cycle stress widens the upper prediction window (+${highStressShift}d).")
                hasChronicContextStressor && profile.lengthensUnderStress ->
                    append(". Context stressor profile widens the upper window (+${highStressShift}d).")
                else -> append(".")
            }
        }

        return CyclePrediction(
            currentCycleDay = currentCycleDay,
            activePhase = activePhase,
            activeCycleStartEpochDay = activeCycle?.startEpochDay,
            predictedNextStartEpochDay = predictedNextStart,
            earlierBaselineEpochDay = earlierBaseline,
            stressExtendedEpochDay = stressExtended,
            daysUntilNextPeriod = daysUntilNext,
            fertileStartEpochDay = fertileStart,
            fertileEndEpochDay = fertileEnd,
            ovulationEpochDay = ovulationEpochDay,
            expectedCycleLength = expectedCycleLength,
            expectedBleedLength = expectedBleedLength,
            iqrDays = iqr,
            confidenceLabel = confidenceLabel,
            confidenceExplanation = confidenceExplanation,
            ignoredGapOutliersCount = ignoredOutliers
        )
    }

    fun phaseForEpochDay(
        epochDay: Long,
        activeStart: Long,
        bleedLength: Int,
        fertileStart: Long,
        fertileEnd: Long,
        actualBleedEnd: Long? = null,
        logsByDay: Map<Long, DailyLogRecord> = emptyMap()
    ): CyclePhase {
        val log = logsByDay[epochDay]
        if (log != null && !log.isPreBleedSpotting &&
            (log.flow == FlowIntensity.LIGHT || log.flow == FlowIntensity.MEDIUM || log.flow == FlowIntensity.HEAVY)
        ) {
            return CyclePhase.MENSTRUAL
        }
        if (actualBleedEnd != null && epochDay in activeStart..actualBleedEnd) {
            return CyclePhase.MENSTRUAL
        }
        val dayInCycle = (epochDay - activeStart).toInt() + 1
        return when {
            dayInCycle in 1..bleedLength && actualBleedEnd == null -> CyclePhase.MENSTRUAL
            epochDay in fertileStart..fertileEnd -> CyclePhase.OVULATORY
            epochDay < fertileStart -> CyclePhase.FOLLICULAR
            else -> CyclePhase.LUTEAL
        }
    }

    fun summarizeVariability(
        cycles: List<CycleRecord>,
        logs: List<DailyLogRecord>,
        profile: ContextProfile
    ): CycleVariabilitySummary {
        val sorted = cycles.sortedBy { it.startEpochDay }
        val bars = mutableListOf<Pair<String, Int>>()
        val bleedLengths = mutableListOf<Int>()
        var highStressDaysInCycles = 0

        for (i in 0 until sorted.lastIndex) {
            val c = sorted[i]
            val next = sorted[i + 1]
            val diff = (next.startEpochDay - c.startEpochDay).toInt()
            if (diff in 18..50 || (c.isIntentionalSkipped && diff in 18..95)) {
                val label = LocalDate.ofEpochDay(c.startEpochDay).format(shortMonthFormatter)
                bars += label to diff
            }
            c.bleedEndEpochDay?.let { end ->
                val bLen = (end - c.startEpochDay).toInt() + 1
                if (bLen in 2..10) bleedLengths += bLen
            }
        }
        sorted.lastOrNull()?.bleedEndEpochDay?.let { end ->
            val bLen = (end - sorted.last().startEpochDay).toInt() + 1
            if (bLen in 2..10) bleedLengths += bLen
        }

        val logsByDay = logs.associateBy { it.epochDay }
        val stressedLengths = mutableListOf<Int>()
        val calmLengths = mutableListOf<Int>()
        for (i in 0 until sorted.lastIndex) {
            val c = sorted[i]
            val next = sorted[i + 1]
            val diff = (next.startEpochDay - c.startEpochDay).toInt()
            if (diff !in 18..55) continue
            val cycleLogs = (c.startEpochDay until next.startEpochDay).mapNotNull { logsByDay[it] }
            val avgStress = if (cycleLogs.isNotEmpty()) cycleLogs.map { it.stressLevel }.average() else 2.0
            if (avgStress >= 3.5) {
                stressedLengths += diff
                highStressDaysInCycles++
            } else {
                calmLengths += diff
            }
        }

        val stressShift = if (stressedLengths.isNotEmpty() && calmLengths.isNotEmpty()) {
            (stressedLengths.average() - calmLengths.average()).roundToInt()
        } else if (profile.lengthensUnderStress && highStressDaysInCycles > 0) 4 else 0

        val avgLen = if (bars.isNotEmpty()) bars.map { it.second }.average().roundToInt() else profile.baselineCycleLength
        val avgBleed = if (bleedLengths.isNotEmpty()) bleedLengths.average().roundToInt() else profile.baselineBleedLength

        val symptomCounts = mutableMapOf<String, Int>()
        logs.forEach { log ->
            if (log.crampIntensity >= 3) symptomCounts["Cramps"] = (symptomCounts["Cramps"] ?: 0) + 1
            if (log.clotCount > 0) symptomCounts["Clots"] = (symptomCounts["Clots"] ?: 0) + 1
            if (log.energyLevel <= 2) symptomCounts["Low Energy"] = (symptomCounts["Low Energy"] ?: 0) + 1
            if (log.stressLevel >= 4) symptomCounts["High Stress"] = (symptomCounts["High Stress"] ?: 0) + 1
            log.moodTags.forEach { tag ->
                val clean = tag.trim()
                if (clean.isNotEmpty()) symptomCounts[clean] = (symptomCounts[clean] ?: 0) + 1
            }
        }
        val topSymptoms = symptomCounts.entries
            .sortedByDescending { it.value }
            .take(6)
            .map { it.key to it.value }

        val clinicalRange = clinicalNormalRangeForAge(profile.exactAge)
        val rangeNote = when {
            avgLen in clinicalRange ->
                "Average cycle length (${avgLen}d) sits comfortably within the normal ${clinicalRange.first}–${clinicalRange.last} day range for age ${profile.exactAge}."
            avgLen in (clinicalRange.last + 1)..42 ->
                "Average cycle length (${avgLen}d) sits slightly above ${clinicalRange.last}d; exam stress, sleep shifts, or low energy availability commonly lengthen the follicular phase."
            else ->
                "Cycles outside ${clinicalRange.first}–${max(clinicalRange.last, 40)} days are worth sharing gently with a clinician using the Doctor Visit Brief."
        }

        return CycleVariabilitySummary(
            completedCycleLengths = bars.takeLast(8),
            baselineLength = profile.baselineCycleLength,
            averageLength = avgLen,
            averageBleedDays = avgBleed,
            stressShiftDays = stressShift,
            topSymptoms = topSymptoms,
            clinicalRangeNote = rangeNote,
            clinicalMinDays = clinicalRange.first,
            clinicalMaxDays = clinicalRange.last
        )
    }

    /**
     * Builds human-readable cycle-by-cycle rows including automatic unlogged-gap splitting
     * (e.g., Jul 9 – Sep 15 -> "~33–35 days each (Aug unlogged)").
     */
    fun buildCycleSummaryRows(
        cycles: List<CycleRecord>,
        prediction: CyclePrediction,
        todayEpochDay: Long
    ): List<CycleGapRow> {
        val sorted = cycles.sortedBy { it.startEpochDay }.takeLast(6)
        if (sorted.isEmpty()) return emptyList()
        val rows = mutableListOf<CycleGapRow>()
        val baselineLen = (if (sorted.size >= 2) {
            val firstDiff = (sorted[1].startEpochDay - sorted[0].startEpochDay).toInt()
            if (firstDiff in 18..50) firstDiff else prediction.expectedCycleLength
        } else prediction.expectedCycleLength).coerceIn(21, 45)

        for (i in sorted.indices) {
            val cur = sorted[i]
            val startDate = LocalDate.ofEpochDay(cur.startEpochDay)
            val startLabel = startDate.format(shortMonthFormatter)
            val next = sorted.getOrNull(i + 1)

            if (next != null) {
                val endDate = LocalDate.ofEpochDay(next.startEpochDay)
                val endLabel = endDate.format(shortMonthFormatter)
                val diff = (next.startEpochDay - cur.startEpochDay).toInt()
                when {
                    diff in 52..84 && !cur.isIntentionalSkipped -> {
                        val lowEst = (diff / 2) - 1
                        val highEst = (diff + 1) / 2 + 1
                        val midDate = startDate.plusDays((diff / 2).toLong())
                        val unloggedMonth = midDate.format(monthOnlyFormatter)
                        rows += CycleGapRow(
                            rangeLabel = "$startLabel – $endLabel",
                            durationLabel = "~$lowEst–$highEst days each",
                            badgeText = "$unloggedMonth unlogged",
                            isGapEstimate = true
                        )
                    }
                    diff > 84 && !cur.isIntentionalSkipped -> {
                        val estCycles = max(2, (diff.toDouble() / baselineLen).roundToInt())
                        val avgEst = (diff.toDouble() / estCycles).roundToInt()
                        rows += CycleGapRow(
                            rangeLabel = "$startLabel – $endLabel",
                            durationLabel = "~${avgEst} days each",
                            badgeText = "$estCycles unlogged",
                            isGapEstimate = true
                        )
                    }
                    else -> {
                        val delta = diff - baselineLen
                        val badge = when {
                            i == 0 -> "Baseline"
                            cur.isIntentionalSkipped -> "Skipped"
                            delta > 0 -> "+$delta days"
                            delta < 0 -> "$delta days"
                            else -> "Steady"
                        }
                        rows += CycleGapRow(
                            rangeLabel = "$startLabel – $endLabel",
                            durationLabel = "$diff days",
                            badgeText = badge,
                            isBaseline = i == 0
                        )
                    }
                }
            } else {
                val estEnd = LocalDate.ofEpochDay(prediction.predictedNextStartEpochDay).format(shortMonthFormatter)
                val dayNow = ((todayEpochDay - cur.startEpochDay).toInt() + 1).coerceAtLeast(1)
                rows += CycleGapRow(
                    rangeLabel = "$startLabel – $estEnd",
                    durationLabel = "Day $dayNow",
                    badgeText = "Current",
                    isCurrent = true
                )
            }
        }
        return rows
    }

    fun formatDateRangeSubtitle(cycles: List<CycleRecord>, todayEpochDay: Long): String {
        val sorted = cycles.sortedBy { it.startEpochDay }.takeLast(6)
        val firstDate = sorted.firstOrNull()?.startEpochDay?.let { LocalDate.ofEpochDay(it) }
            ?: LocalDate.ofEpochDay(todayEpochDay).minusMonths(3)
        val lastDate = LocalDate.ofEpochDay(todayEpochDay)
        return if (firstDate.year == lastDate.year) {
            "${firstDate.format(monthOnlyFormatter)} – ${lastDate.format(monthYearFormatter)}"
        } else {
            "${firstDate.format(monthYearFormatter)} – ${lastDate.format(monthYearFormatter)}"
        }
    }

    /**
     * Groups daily logs by cycle phase to surface personal rhythm patterns on Insights.
     */
    fun summarizePhasePatterns(
        cycles: List<CycleRecord>,
        logs: List<DailyLogRecord>,
        prediction: CyclePrediction
    ): List<PhaseSymptomPattern> {
        if (logs.isEmpty()) return emptyList()
        val sorted = cycles.sortedBy { it.startEpochDay }
        val grouped = mutableMapOf<CyclePhase, MutableList<DailyLogRecord>>()

        logs.forEach { log ->
            val ownerCycle = sorted.lastOrNull { it.startEpochDay <= log.epochDay }
            val start = ownerCycle?.startEpochDay ?: (log.epochDay - 10)
            val expectedLen = prediction.expectedCycleLength.coerceIn(21, 45)
            val bleedLen = prediction.expectedBleedLength.coerceIn(2, 9)
            val ovDay = start + (expectedLen - 14).coerceIn(bleedLen + 3, expectedLen - 7)
            val phase = phaseForEpochDay(
                epochDay = log.epochDay,
                activeStart = start,
                bleedLength = bleedLen,
                fertileStart = ovDay - 4,
                fertileEnd = ovDay + 1,
                actualBleedEnd = ownerCycle?.bleedEndEpochDay,
                logsByDay = mapOf(log.epochDay to log)
            )
            grouped.getOrPut(phase) { mutableListOf() }.add(log)
        }

        return CyclePhase.entries.mapNotNull { phase ->
            val entries = grouped[phase] ?: return@mapNotNull null
            val topMood = entries.flatMap { it.moodTags }
                .groupingBy { it }.eachCount()
                .maxByOrNull { it.value }?.key ?: "Steady"
            PhaseSymptomPattern(
                phase = phase,
                loggedDays = entries.size,
                avgEnergy = entries.map { it.energyLevel }.average().toFloat(),
                avgStress = entries.map { it.stressLevel }.average().toFloat(),
                avgCramp = entries.map { it.crampIntensity }.average().toFloat(),
                topMood = topMood
            )
        }
    }

    /**
     * Resolves cycle day and phase for any past, today, or future date across ±60+ days.
     */
    fun resolveDayCyclePosition(
        targetEpochDay: Long,
        cycles: List<CycleRecord>,
        logsByDay: Map<Long, DailyLogRecord>,
        prediction: CyclePrediction
    ): Pair<Int, CyclePhase> {
        val sorted = cycles.sortedBy { it.startEpochDay }
        val expectedLen = prediction.expectedCycleLength.coerceAtLeast(21)
        val bleedLen = prediction.expectedBleedLength.coerceIn(2, 9)
        val pastCycle = sorted.lastOrNull { it.startEpochDay <= targetEpochDay }

        if (pastCycle != null) {
            val nextStart = sorted.firstOrNull { it.startEpochDay > pastCycle.startEpochDay }?.startEpochDay
            val spanLen = if (nextStart != null && targetEpochDay < nextStart) {
                (nextStart - pastCycle.startEpochDay).toInt().coerceIn(21, 55)
            } else expectedLen
            val rawDiff = (targetEpochDay - pastCycle.startEpochDay).toInt()
            if (nextStart != null || rawDiff < expectedLen) {
                val cDay = (rawDiff + 1).coerceAtLeast(1)
                val ovStart = pastCycle.startEpochDay + (spanLen - 14).coerceIn(bleedLen + 3, spanLen - 7)
                val phase = phaseForEpochDay(
                    epochDay = targetEpochDay,
                    activeStart = pastCycle.startEpochDay,
                    bleedLength = bleedLen,
                    fertileStart = ovStart - 4,
                    fertileEnd = ovStart + 1,
                    actualBleedEnd = pastCycle.bleedEndEpochDay,
                    logsByDay = logsByDay
                )
                return cDay to phase
            }
        }

        val activeStart = prediction.activeCycleStartEpochDay ?: targetEpochDay
        val rawOffset = (targetEpochDay - activeStart).toInt()
        val cycleDay = ((rawOffset % expectedLen) + expectedLen) % expectedLen + 1
        val ovDay = (expectedLen - 14).coerceIn(bleedLen + 3, expectedLen - 7)
        val phase = when {
            cycleDay <= bleedLen -> CyclePhase.MENSTRUAL
            cycleDay < ovDay - 4 -> CyclePhase.FOLLICULAR
            cycleDay <= ovDay + 1 -> CyclePhase.OVULATORY
            else -> CyclePhase.LUTEAL
        }
        return cycleDay to phase
    }

    private fun computeIqr(intervals: List<Int>, lengthensUnderStress: Boolean, exactAge: Int): Int {
        val ageFloor = if (exactAge < 20 || exactAge >= 38) 3 else 1
        if (intervals.size < 3) return if (lengthensUnderStress) max(4, ageFloor) else max(2, ageFloor)
        val sorted = intervals.sorted()
        val q1 = percentile(sorted, 25.0)
        val q3 = percentile(sorted, 75.0)
        return (q3 - q1).roundToInt().coerceIn(ageFloor, 10)
    }

    private fun percentile(sorted: List<Int>, p: Double): Double {
        if (sorted.isEmpty()) return 0.0
        val index = (p / 100.0) * (sorted.size - 1)
        val low = index.toInt()
        val high = minOf(low + 1, sorted.lastIndex)
        val frac = index - low
        return sorted[low] * (1.0 - frac) + sorted[high] * frac
    }
}
