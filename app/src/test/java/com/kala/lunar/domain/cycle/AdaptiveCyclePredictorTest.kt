package com.kala.lunar.domain.cycle

import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePhase
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.FlowIntensity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AdaptiveCyclePredictorTest {

    private val profile = ContextProfile(baselineCycleLength = 29, baselineBleedLength = 5, lengthensUnderStress = true)

    @Test
    fun `regular 29-day cycles predict exact 29-day cadence`() {
        val today = LocalDate.of(2026, 12, 18).toEpochDay()
        val cycles = listOf(
            CycleRecord(id = 1, startEpochDay = today - 87),
            CycleRecord(id = 2, startEpochDay = today - 58),
            CycleRecord(id = 3, startEpochDay = today - 29),
            CycleRecord(id = 4, startEpochDay = today)
        )
        val pred = AdaptiveCyclePredictor.predict(cycles, emptyList(), profile, today)
        assertEquals(29, pred.expectedCycleLength)
        assertEquals(1, pred.currentCycleDay)
        assertEquals(CyclePhase.MENSTRUAL, pred.activePhase)
        assertEquals(today + 29, pred.predictedNextStartEpochDay)
        assertEquals(0, pred.ignoredGapOutliersCount)
    }

    @Test
    fun `irregular 32-to-40 day cycles widen confidence window with IQR`() {
        val today = LocalDate.of(2026, 12, 18).toEpochDay()
        val c1 = today - 150
        val c2 = c1 + 32
        val c3 = c2 + 38
        val c4 = c3 + 34
        val c5 = c4 + 40
        val cycles = listOf(
            CycleRecord(id = 1, startEpochDay = c1),
            CycleRecord(id = 2, startEpochDay = c2),
            CycleRecord(id = 3, startEpochDay = c3),
            CycleRecord(id = 4, startEpochDay = c4),
            CycleRecord(id = 5, startEpochDay = c5)
        )
        val pred = AdaptiveCyclePredictor.predict(cycles, emptyList(), profile, c5 + 5)
        assertTrue(pred.expectedCycleLength in 33..38)
        assertTrue(pred.iqrDays >= 3)
        assertTrue(pred.stressExtendedEpochDay > pred.predictedNextStartEpochDay)
        assertTrue(pred.earlierBaselineEpochDay < pred.predictedNextStartEpochDay)
    }

    @Test
    fun `unlogged gap over 50 days is ignored unless marked intentionally skipped`() {
        val today = LocalDate.of(2026, 12, 18).toEpochDay()
        // 60-day unlogged August gap between cycle 1 and 2, followed by normal 29-day cycles
        val c1 = today - 118
        val c2 = c1 + 60
        val c3 = c2 + 29
        val c4 = c3 + 29
        val cycles = listOf(
            CycleRecord(id = 1, startEpochDay = c1, isIntentionalSkipped = false),
            CycleRecord(id = 2, startEpochDay = c2),
            CycleRecord(id = 3, startEpochDay = c3),
            CycleRecord(id = 4, startEpochDay = c4)
        )
        val pred = AdaptiveCyclePredictor.predict(cycles, emptyList(), profile, c4 + 2)
        assertEquals(1, pred.ignoredGapOutliersCount)
        assertEquals(29, pred.expectedCycleLength)
    }

    @Test
    fun `pre-bleed spotting does not shift phase to menstrual before Day 1`() {
        val today = LocalDate.of(2026, 12, 18).toEpochDay()
        val cycleStart = today - 27
        val cycles = listOf(CycleRecord(id = 1, startEpochDay = cycleStart))
        val preBleedLog = DailyLogRecord(
            epochDay = today,
            flow = FlowIntensity.SPOTTING,
            crampIntensity = 5,
            isPreBleedSpotting = true
        )
        val pred = AdaptiveCyclePredictor.predict(cycles, listOf(preBleedLog), profile, today)
        assertEquals(28, pred.currentCycleDay)
        assertEquals(CyclePhase.LUTEAL, pred.activePhase)
    }
}
