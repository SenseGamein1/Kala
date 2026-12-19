package com.kala.lunar.domain.cycle

import com.kala.lunar.domain.model.AlertSeverity
import com.kala.lunar.domain.model.ClotSize
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.FlowChangeRecord
import com.kala.lunar.domain.model.FlowIntensity
import com.kala.lunar.domain.model.RedFlagAlert
import com.kala.lunar.domain.model.SoakRateSummary
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object RedFlagSentinel {

    private val dateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy")

    fun evaluateSoakRate(
        flowChanges: List<FlowChangeRecord>,
        todayEpochDay: Long
    ): SoakRateSummary {
        val recent = flowChanges
            .filter { it.epochDay >= todayEpochDay - 2 }
            .sortedBy { it.timestampMs }
        if (recent.isEmpty()) return SoakRateSummary()
        val last = recent.last()
        if (recent.size == 1) {
            return SoakRateSummary(
                lastChangeMs = last.timestampMs,
                summaryText = "Last logged: ${last.productType.label} (${last.fullness.label}). Log the next change to compute exact soak interval."
            )
        }
        val intervals = mutableListOf<Triple<Long, Boolean, Boolean>>() // minutes, prevHeavy, currHeavy
        for (i in 1 until recent.size) {
            val prev = recent[i - 1]
            val curr = recent[i]
            val mins = ((curr.timestampMs - prev.timestampMs) / 60_000L).coerceAtLeast(1L)
            if (mins <= 720L) {
                intervals += Triple(mins, prev.fullness.heavyFlag, curr.fullness.heavyFlag)
            }
        }
        val latestMin = intervals.lastOrNull()?.first
        var consecutiveRapid = 0
        var maxConsecutiveRapid = 0
        for ((mins, _, currHeavy) in intervals) {
            if (mins < 120L && currHeavy) {
                consecutiveRapid++
                maxConsecutiveRapid = maxOf(maxConsecutiveRapid, consecutiveRapid)
            } else {
                consecutiveRapid = 0
            }
        }
        val alertActive = maxConsecutiveRapid >= 2
        val latestLabel = latestMin?.let {
            val h = it / 60
            val m = it % 60
            if (h > 0) "${h}h ${m}m" else "${m}m"
        } ?: "—"
        val text = when {
            alertActive -> "Rapid soak alert: $maxConsecutiveRapid consecutive changes under 2 hrs ($latestLabel latest)."
            latestMin != null -> "Latest soak interval: $latestLabel (${last.productType.label}, ${last.fullness.label})."
            else -> "Last logged: ${last.productType.label} (${last.fullness.label})."
        }
        return SoakRateSummary(
            lastChangeMs = last.timestampMs,
            latestIntervalMinutes = latestMin,
            rapidIntervalsCount = maxConsecutiveRapid,
            isAlertActive = alertActive,
            summaryText = text
        )
    }

    fun evaluate(
        cycles: List<CycleRecord>,
        logs: List<DailyLogRecord>,
        prediction: CyclePrediction,
        todayEpochDay: Long,
        flowChanges: List<FlowChangeRecord> = emptyList()
    ): List<RedFlagAlert> {
        val alerts = mutableListOf<RedFlagAlert>()
        val recentLogs = logs.filter { it.epochDay >= todayEpochDay - 14 }.sortedByDescending { it.epochDay }

        // 0. Objective Pad/Cup soak-rate alert (ACOG rapid-soaking threshold)
        val soak = evaluateSoakRate(flowChanges, todayEpochDay)
        if (soak.isAlertActive) {
            alerts += RedFlagAlert(
                id = "rapid_soak_rate",
                severity = AlertSeverity.CHECK_IN,
                title = "Rapid pad/cup soaking detected (<2 hrs × ${soak.rapidIntervalsCount})",
                summary = soak.summaryText,
                nextStep = "Hydrate with ORS/electrolytes and rest. Per ACOG guidance, soaking ≥1 pad/tampon per hour for 2+ hours or rapid repeated soaking with dizziness warrants prompt medical advice."
            )
        }

        // 1. Large or repeated clots paired with weakness/low energy
        val largeClotOrHeavyWeakness = recentLogs.any { log ->
            (log.clotSize == ClotSize.LARGE && log.clotCount >= 1) ||
                (log.clotCount >= 3 && log.energyLevel <= 2) ||
                (log.flow == FlowIntensity.HEAVY && log.clotSize >= ClotSize.MEDIUM && log.energyLevel <= 2)
        }
        if (largeClotOrHeavyWeakness) {
            alerts += RedFlagAlert(
                id = "clots_fatigue",
                severity = AlertSeverity.CHECK_IN,
                title = "Heavy flow with clots & low energy noted",
                summary = "Recent logs include medium/large clots or repeated clotting alongside low energy.",
                nextStep = "Prioritize hydration, iron-rich warm meals, and rest. If soaking a pad every 1–2 hours or feeling dizzy, a doctor check-in is wise."
            )
        }

        // 2. Severe cramps not easing over multiple days
        val severeCrampDays = recentLogs.count { it.crampIntensity >= 8 }
        if (severeCrampDays >= 2) {
            alerts += RedFlagAlert(
                id = "severe_cramps",
                severity = AlertSeverity.CHECK_IN,
                title = "Repeated high-intensity cramps",
                summary = "$severeCrampDays recent days logged cramp intensity 8/10 or higher.",
                nextStep = "Track whether heat and rest bring relief. Persistent pain disrupting sleep or daily study/work merits a gynecologist review."
            )
        }

        // 3. Prolonged bleeding (>7 consecutive heavy/medium/light days in active window)
        val activeBleedDays = recentLogs.count {
            !it.isPreBleedSpotting && (it.flow == FlowIntensity.LIGHT || it.flow == FlowIntensity.MEDIUM || it.flow == FlowIntensity.HEAVY)
        }
        if (activeBleedDays >= 8) {
            alerts += RedFlagAlert(
                id = "prolonged_bleeding",
                severity = AlertSeverity.CHECK_IN,
                title = "Extended bleeding duration ($activeBleedDays days)",
                summary = "Active bleeding has lasted 8+ days in the recent 14-day window.",
                nextStep = "Consider checking iron/ferritin levels and sharing the Doctor Visit Brief at a routine check-up."
            )
        }

        // 4. Current cycle stretching > 42 days without intentional skip
        val latestCycle = cycles.maxByOrNull { it.startEpochDay }
        if (latestCycle != null && !latestCycle.isIntentionalSkipped && prediction.currentCycleDay > 42) {
            alerts += RedFlagAlert(
                id = "delayed_cycle",
                severity = AlertSeverity.GENTLE_NOTE,
                title = "Cycle at Day ${prediction.currentCycleDay} (beyond 42 days)",
                summary = "Significant stress, sleep disruption, or travel can delay ovulation—or this may reflect a skipped cycle.",
                nextStep = "If a gap wasn't logged, you can mark Day 1 when ready, or mark this as an intentional skipped cycle. If >45–50 days persists, check in with a clinician."
            )
        }

        // 5. Consistently long cycles (>38 days across recent 2+ intervals)
        val sorted = cycles.sortedBy { it.startEpochDay }
        val longIntervals = (0 until sorted.lastIndex).count { i ->
            val diff = (sorted[i + 1].startEpochDay - sorted[i].startEpochDay).toInt()
            diff in 39..50
        }
        if (longIntervals >= 2) {
            alerts += RedFlagAlert(
                id = "consistent_long_cycles",
                severity = AlertSeverity.GENTLE_NOTE,
                title = "Pattern of 39+ day cycles",
                summary = "$longIntervals recent cycles ran longer than 38 days.",
                nextStep = "Consistent 38+ day cycles are helpful to mention at a routine wellness visit alongside stress and sleep context."
            )
        }

        return alerts
    }

    fun compileDoctorVisitBrief(
        cycles: List<CycleRecord>,
        logs: List<DailyLogRecord>,
        profile: ContextProfile,
        prediction: CyclePrediction,
        alerts: List<RedFlagAlert>,
        todayEpochDay: Long
    ): String {
        val sorted = cycles.sortedByDescending { it.startEpochDay }.take(6).reversed()
        val logsByDay = logs.associateBy { it.epochDay }

        return buildString {
            appendLine("CLINICAL CYCLE & SYMPTOM BRIEF")
            appendLine("Generated: ${LocalDate.ofEpochDay(todayEpochDay).format(dateFmt)}")
            val ageRange = AdaptiveCyclePredictor.clinicalNormalRangeForAge(profile.exactAge)
            val waterMl = AdaptiveCyclePredictor.recommendedHydrationMl(profile.weightKg)
            appendLine("Age: ${profile.exactAge} yrs | Weight: ${profile.weightKg.toInt()} kg | Height: ${profile.heightCm} cm | Hydration Target: ~${String.format("%.1f L", waterMl / 1000f)}/day")
            appendLine("FIGO/ACOG Reference Range (Age ${profile.exactAge}): ${ageRange.first}–${ageRange.last} days | Stress-Sensitive: ${if (profile.lengthensUnderStress) "Yes" else "No"}")
            appendLine("Context: ${profile.lifestyleNotes.ifBlank { "General" }}")
            appendLine("Current Adaptive Baseline: ${prediction.expectedCycleLength} days (IQR ±${prediction.iqrDays}d), Avg Bleed: ${prediction.expectedBleedLength} days")
            appendLine()
            appendLine("LAST ${sorted.size} RECORDED CYCLES:")
            for (i in sorted.indices) {
                val c = sorted[i]
                val startStr = LocalDate.ofEpochDay(c.startEpochDay).format(dateFmt)
                val nextStart = sorted.getOrNull(i + 1)?.startEpochDay
                val cycleLen = nextStart?.let { "${(it - c.startEpochDay).toInt()}d" } ?: "Ongoing (Day ${prediction.currentCycleDay})"
                val bleedDays = c.bleedEndEpochDay?.let { "${(it - c.startEpochDay).toInt() + 1}d" } ?: "~${profile.baselineBleedLength}d"
                val windowEnd = nextStart ?: (todayEpochDay + 1)
                val cycleLogs = (c.startEpochDay until windowEnd).mapNotNull { logsByDay[it] }
                val totalClots = cycleLogs.sumOf { it.clotCount }
                val maxClot = cycleLogs.map { it.clotSize }.maxByOrNull { it.ordinal } ?: ClotSize.NONE
                val maxCramp = cycleLogs.maxOfOrNull { it.crampIntensity } ?: 0
                val skipNote = if (c.isIntentionalSkipped) " [Marked Skipped]" else ""
                appendLine("- Start $startStr | Length: $cycleLen | Bleed: $bleedDays | Max Cramp: $maxCramp/10 | Clots: $totalClots (Max: ${maxClot.label})$skipNote")
            }
            appendLine()
            val recentHeavyLogs = logs.filter { it.epochDay >= todayEpochDay - 30 }
                .filter { it.clotCount > 0 || it.crampIntensity >= 6 || it.flow == FlowIntensity.HEAVY }
                .sortedByDescending { it.epochDay }
                .take(8)
            if (recentHeavyLogs.isNotEmpty()) {
                appendLine("NOTABLE SYMPTOM LOGS (LAST 30 DAYS):")
                recentHeavyLogs.forEach { l ->
                    val dStr = LocalDate.ofEpochDay(l.epochDay).format(dateFmt)
                    appendLine("- $dStr: Flow=${l.flow.label}, Cramps=${l.crampIntensity}/10, Clots=${l.clotCount} (${l.clotSize.label}), Energy=${l.energyLevel}/5, Stress=${l.stressLevel}/5")
                }
                appendLine()
            }
            if (alerts.isNotEmpty()) {
                appendLine("OBSERVED FLAGS:")
                alerts.forEach { a -> appendLine("- ${a.title}: ${a.summary}") }
            } else {
                appendLine("OBSERVED FLAGS: None crossing clinical thresholds in the recent window.")
            }
        }.trim()
    }
}
