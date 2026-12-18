package com.kala.lunar.domain.cycle

import com.kala.lunar.domain.model.ClotSize
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.FlowIntensity
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RedFlagSentinelTest {

    @Test
    fun `heavy flow with clots and low energy triggers clinical check-in alert`() {
        val today = LocalDate.of(2026, 12, 18).toEpochDay()
        val cycles = listOf(CycleRecord(id = 1, startEpochDay = today - 1))
        val logs = listOf(
            DailyLogRecord(
                epochDay = today,
                flow = FlowIntensity.HEAVY,
                clotSize = ClotSize.MEDIUM,
                clotCount = 3,
                energyLevel = 1,
                crampIntensity = 8
            ),
            DailyLogRecord(
                epochDay = today - 1,
                flow = FlowIntensity.HEAVY,
                crampIntensity = 8
            )
        )
        val profile = ContextProfile()
        val pred = AdaptiveCyclePredictor.predict(cycles, logs, profile, today)
        val alerts = RedFlagSentinel.evaluate(cycles, logs, pred, today)

        assertTrue(alerts.any { it.id == "clots_fatigue" })
        assertTrue(alerts.any { it.id == "severe_cramps" })

        val brief = RedFlagSentinel.compileDoctorVisitBrief(cycles, logs, profile, pred, alerts, today)
        assertTrue(brief.contains("CLINICAL CYCLE & SYMPTOM BRIEF"))
        assertTrue(brief.contains("OBSERVED FLAGS"))
    }
}
