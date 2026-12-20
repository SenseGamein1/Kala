package com.kala.lunar.domain.cycle

import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.CycleSideBySideComparison
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.FlowIntensity
import com.kala.lunar.domain.model.PersonalPatternInsight
import com.kala.lunar.domain.model.RemedyEffectivenessStat
import com.kala.lunar.domain.model.RemedyLogRecord
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * Mines historical cycle, symptom, stress, clot, and remedy logs locally to surface
 * personalized rhythm truths and a side-by-side "This Cycle vs. Last Cycle" comparison.
 */
object PersonalRhythmMiner {

    private val shortFmt = DateTimeFormatter.ofPattern("MMM d")

    fun computeRemedyStats(remedies: List<RemedyLogRecord>): List<RemedyEffectivenessStat> {
        if (remedies.isEmpty()) return emptyList()
        return remedies.groupBy { it.remedyType }
            .map { (type, list) ->
                RemedyEffectivenessStat(
                    remedyType = type,
                    uses = list.size,
                    avgRating = list.map { it.effectiveness }.average().toFloat()
                )
            }
            .sortedWith(compareByDescending<RemedyEffectivenessStat> { it.avgRating }.thenByDescending { it.uses })
    }

    fun minePatterns(
        cycles: List<CycleRecord>,
        logs: List<DailyLogRecord>,
        remedies: List<RemedyLogRecord>,
        profile: ContextProfile
    ): List<PersonalPatternInsight> {
        val out = mutableListOf<PersonalPatternInsight>()
        val sortedCycles = cycles.sortedBy { it.startEpochDay }
        val logsByDay = logs.associateBy { it.epochDay }

        // 1. Pre-bleed cramp lead-time pattern
        val leadDays = mutableListOf<Int>()
        for (c in sortedCycles) {
            for (offset in 1..4) {
                val prev = logsByDay[c.startEpochDay - offset]
                if (prev != null && (prev.isPreBleedSpotting || (prev.flow == FlowIntensity.NONE && prev.crampIntensity >= 3))) {
                    leadDays += offset
                }
            }
        }
        if (leadDays.isNotEmpty()) {
            val minL = leadDays.minOrNull() ?: 1
            val maxL = leadDays.maxOrNull() ?: minL
            val window = if (minL == maxL) "$minL day" else "$minL–$maxL days"
            out += PersonalPatternInsight(
                id = "prebleed_cramps",
                title = "Cramps often arrive $window before Day 1",
                detail = "Pre-bleed cramping preceded recorded period starts cleanly without bleeding yet—useful for avoiding false Day 1 shifts.",
                badge = "Lead Signal",
                tone = "warm"
            )
        }

        // 2. Stress vs. cycle length correlation
        val normalLens = mutableListOf<Int>()
        val stressLens = mutableListOf<Int>()
        for (i in 0 until sortedCycles.lastIndex) {
            val c = sortedCycles[i]
            val next = sortedCycles[i + 1]
            val len = (next.startEpochDay - c.startEpochDay).toInt()
            if (len !in 18..50) continue
            val cycleLogs = (c.startEpochDay until next.startEpochDay).mapNotNull { logsByDay[it] }
            val avgStress = if (cycleLogs.isNotEmpty()) cycleLogs.map { it.stressLevel }.average() else 2.5
            if (c.stressAdjusted || avgStress >= 3.4) stressLens += len else normalLens += len
        }
        if (stressLens.isNotEmpty()) {
            val refBase = normalLens.takeIf { it.isNotEmpty() }?.average() ?: profile.baselineCycleLength.toDouble()
            val minShift = (stressLens.minOrNull()!! - refBase).roundToInt()
            val maxShift = (stressLens.maxOrNull()!! - refBase).roundToInt()
            if (maxShift >= 2) {
                val rangeStr = if (minShift >= maxShift || minShift <= 0) "+${maxShift}d" else "+${minShift} to +${maxShift}d"
                out += PersonalPatternInsight(
                    id = "stress_extension",
                    title = "High-stress cycles shift by $rangeStr",
                    detail = "Cortisol/stress signals suppress GnRH pulsatility slightly in the follicular phase, delaying ovulation while keeping the luteal phase steadier.",
                    badge = "Stress Link",
                    tone = "info"
                )
            }
        }

        // 3. Clot pattern on longer cycles
        val clotCycleLens = mutableListOf<Int>()
        for (i in sortedCycles.indices) {
            val c = sortedCycles[i]
            val nextStart = sortedCycles.getOrNull(i + 1)?.startEpochDay
            val endCheck = nextStart ?: (c.startEpochDay + 45)
            val hasClots = logs.any { it.epochDay in c.startEpochDay until endCheck && it.clotCount > 0 }
            if (hasClots) {
                val len = nextStart?.let { (it - c.startEpochDay).toInt() } ?: (profile.baselineCycleLength + 6)
                if (len in 18..50) clotCycleLens += len
            }
        }
        if (clotCycleLens.isNotEmpty()) {
            val avgClotLen = clotCycleLens.average().roundToInt()
            val threshold = avgClotLen.coerceAtMost(35)
            out += PersonalPatternInsight(
                id = "clot_longer",
                title = if (avgClotLen >= 34) "Clots appeared on longer cycles (>${threshold - 1}d)" else "Clots logged in ${clotCycleLens.size} cycle(s)",
                detail = "Longer follicular phases can build slightly thicker endometrial lining, leading to heavier shedding or occasional small clots.",
                badge = "Flow Watch",
                tone = "watch"
            )
        }

        // 4. Top-rated relief insight
        val stats = computeRemedyStats(remedies)
        stats.firstOrNull()?.let { top ->
            val usesLabel = if (top.uses == 1) "1 logged use" else "${top.uses} logged uses"
            out += PersonalPatternInsight(
                id = "top_remedy",
                title = "Top relief: ${top.remedyType.label} (${String.format("%.1f", top.avgRating)}/5)",
                detail = "Across $usesLabel, this gave the strongest comfort score—keep it ready before Day 1.",
                badge = "Best Relief",
                tone = "warm"
            )
        }

        if (out.isEmpty()) {
            out += PersonalPatternInsight(
                id = "warming_up",
                title = "Patterns unlock as you log",
                detail = "Log pre-bleed cramps, stress levels, and remedies over 2–3 cycles to surface personalized lead-time and shift insights.",
                badge = "Learning",
                tone = "info"
            )
        }
        return out
    }

    fun compareLastTwoCycles(
        cycles: List<CycleRecord>,
        logs: List<DailyLogRecord>,
        remedies: List<RemedyLogRecord>,
        prediction: CyclePrediction,
        todayEpochDay: Long
    ): CycleSideBySideComparison? {
        val sorted = cycles.sortedBy { it.startEpochDay }
        if (sorted.size < 2) return null
        val curr = sorted.last()
        val prev = sorted[sorted.lastIndex - 1]
        val prevLenRaw = (curr.startEpochDay - prev.startEpochDay).toInt()

        val currLogs = logs.filter { it.epochDay in curr.startEpochDay..todayEpochDay }
        val prevLogs = logs.filter { it.epochDay in prev.startEpochDay until curr.startEpochDay }

        val currRem = remedies.filter { it.epochDay in curr.startEpochDay..todayEpochDay }
        val prevRem = remedies.filter { it.epochDay in prev.startEpochDay until curr.startEpochDay }

        fun avgStr(list: List<DailyLogRecord>, sel: (DailyLogRecord) -> Int): String =
            if (list.isEmpty()) "—" else "${String.format("%.1f", list.map(sel).average())}/5"

        fun topReliefStr(list: List<RemedyLogRecord>): String =
            when (computeRemedyStats(list).firstOrNull()?.remedyType) {
                com.kala.lunar.domain.model.RemedyType.HEATING_PAD -> "Heat Pad"
                com.kala.lunar.domain.model.RemedyType.ORS_ELECTROLYTES -> "ORS"
                com.kala.lunar.domain.model.RemedyType.GINGER_FENNEL_TEA -> "Tea"
                com.kala.lunar.domain.model.RemedyType.IRON_VIT_D -> "Iron/Vit D"
                com.kala.lunar.domain.model.RemedyType.LIGHT_STRETCHING -> "Stretch"
                com.kala.lunar.domain.model.RemedyType.WARM_BATH -> "Warm Bath"
                com.kala.lunar.domain.model.RemedyType.REST_SLEEP -> "Rest"
                com.kala.lunar.domain.model.RemedyType.PAINKILLER -> "Relief"
                null -> "—"
            }

        val currBleed = curr.bleedEndEpochDay?.let { "${(it - curr.startEpochDay) + 1}d" } ?: "—"
        val prevBleed = prev.bleedEndEpochDay?.let { "${(it - prev.startEpochDay) + 1}d" } ?: "—"

        return CycleSideBySideComparison(
            currentLabel = "This (${LocalDate.ofEpochDay(curr.startEpochDay).format(shortFmt)})",
            previousLabel = "Last (${LocalDate.ofEpochDay(prev.startEpochDay).format(shortFmt)})",
            currentDayOrLen = "Day ${prediction.currentCycleDay}",
            previousLen = if (prevLenRaw in 18..50) "${prevLenRaw}d" else "${prevLenRaw}d (gap)",
            currentBleedDays = currBleed,
            previousBleedDays = prevBleed,
            currentAvgStress = avgStr(currLogs) { it.stressLevel },
            previousAvgStress = avgStr(prevLogs) { it.stressLevel },
            currentAvgEnergy = avgStr(currLogs) { it.energyLevel },
            previousAvgEnergy = avgStr(prevLogs) { it.energyLevel },
            currentMaxCramp = "${currLogs.maxOfOrNull { it.crampIntensity } ?: 0}/10",
            previousMaxCramp = "${prevLogs.maxOfOrNull { it.crampIntensity } ?: 0}/10",
            currentClots = currLogs.sumOf { it.clotCount }.toString(),
            previousClots = prevLogs.sumOf { it.clotCount }.toString(),
            currentTopRelief = topReliefStr(currRem),
            previousTopRelief = topReliefStr(prevRem)
        )
    }
}
