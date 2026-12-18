package com.kala.lunar.domain.cycle

import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePhase
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.CycleVariabilitySummary
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.FlowIntensity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.max
import kotlin.math.roundToInt

object AdaptiveCyclePredictor {

    private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM d")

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

        val rangeNote = when {
            avgLen in 21..35 -> "Average cycle length (${avgLen}d) sits comfortably within the typical 21–35 day clinical range."
            avgLen in 36..40 -> "Average cycle length (${avgLen}d) runs slightly long; stress, sleep, or study shifts commonly stretch the follicular phase."
            else -> "Cycles outside 21–40 days are worth sharing gently with a clinician using the Doctor Visit Brief."
        }

        return CycleVariabilitySummary(
            completedCycleLengths = bars.takeLast(8),
            baselineLength = profile.baselineCycleLength,
            averageLength = avgLen,
            averageBleedDays = avgBleed,
            stressShiftDays = stressShift,
            topSymptoms = topSymptoms,
            clinicalRangeNote = rangeNote
        )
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
