package com.kala.lunar

import com.kala.lunar.domain.backup.E2eeSyncCodec
import com.kala.lunar.domain.cycle.AdaptiveCyclePredictor
import com.kala.lunar.domain.cycle.PersonalRhythmMiner
import com.kala.lunar.domain.cycle.RedFlagSentinel
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.FlowChangeRecord
import com.kala.lunar.domain.model.FlowIntensity
import com.kala.lunar.domain.model.HygieneProductType
import com.kala.lunar.domain.model.KalaBackupPayload
import com.kala.lunar.domain.model.ProductFullness
import com.kala.lunar.domain.model.RemedyLogRecord
import com.kala.lunar.domain.model.RemedyType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class E2eeSyncAndPatternsTest {

    private fun ep(s: String) = LocalDate.parse(s).toEpochDay()

    @Test
    fun e2eeRoundTripAndWrongKeyFails() {
        val keyA = E2eeSyncCodec.generateKeyBase64()
        val keyB = E2eeSyncCodec.generateKeyBase64()
        val payload = KalaBackupPayload(
            exportedAtEpochMs = 1000L,
            profile = ContextProfile(exactAge = 22),
            cycles = listOf(CycleRecord(id = 1, startEpochDay = ep("2026-06-01"), bleedEndEpochDay = ep("2026-06-05"))),
            dailyLogs = listOf(DailyLogRecord(epochDay = ep("2026-06-01"), flow = FlowIntensity.MEDIUM))
        )
        val enc = E2eeSyncCodec.encrypt(payload, keyA).getOrThrow()
        assertFalse(String(enc).contains("2026-06-01"))
        val dec = E2eeSyncCodec.decrypt(enc, keyA).getOrThrow()
        assertEquals(1, dec.cycles.size)
        assertTrue(E2eeSyncCodec.decrypt(enc, keyB).isFailure)
    }

    @Test
    fun rapidSoakRateTriggersAlertAtTwoShortHeavyIntervals() {
        val today = ep("2026-08-10")
        val base = 1_700_000_000_000L
        val changes = listOf(
            FlowChangeRecord(id = 1, epochDay = today, timestampMs = base, productType = HygieneProductType.PAD, fullness = ProductFullness.HEAVY),
            FlowChangeRecord(id = 2, epochDay = today, timestampMs = base + 80 * 60_000L, productType = HygieneProductType.PAD, fullness = ProductFullness.SOAKED),
            FlowChangeRecord(id = 3, epochDay = today, timestampMs = base + 170 * 60_000L, productType = HygieneProductType.PAD, fullness = ProductFullness.HEAVY)
        )
        val soak = RedFlagSentinel.evaluateSoakRate(changes, today)
        assertTrue(soak.isAlertActive)
        assertEquals(2, soak.rapidIntervalsCount)
    }

    @Test
    fun minesPersonalPatternsAndComparesLastTwoCycles() {
        val profile = ContextProfile(baselineCycleLength = 29, exactAge = 20)
        val cycles = listOf(
            CycleRecord(id = 1, startEpochDay = ep("2025-02-01"), bleedEndEpochDay = ep("2025-02-05"), stressAdjusted = false),
            CycleRecord(id = 2, startEpochDay = ep("2025-03-02"), bleedEndEpochDay = ep("2025-03-06"), stressAdjusted = true),
            CycleRecord(id = 3, startEpochDay = ep("2025-04-08"), bleedEndEpochDay = ep("2025-04-12"), stressAdjusted = true)
        )
        val logs = listOf(
            DailyLogRecord(epochDay = ep("2025-04-06"), flow = FlowIntensity.NONE, crampIntensity = 5, isPreBleedSpotting = true),
            DailyLogRecord(epochDay = ep("2025-04-09"), flow = FlowIntensity.HEAVY, clotCount = 2, stressLevel = 4, energyLevel = 2)
        )
        val remedies = listOf(
            RemedyLogRecord(id = 1, epochDay = ep("2025-04-09"), timestampMs = 5000L, remedyType = RemedyType.HEATING_PAD, effectiveness = 5)
        )
        val patterns = PersonalRhythmMiner.minePatterns(cycles, logs, remedies, profile)
        assertTrue(patterns.any { it.id == "prebleed_cramps" })
        assertTrue(patterns.any { it.id == "stress_extension" })
        assertTrue(patterns.any { it.id == "top_remedy" })

        val pred = AdaptiveCyclePredictor.predict(cycles, logs, profile, ep("2025-04-22"))
        val comp = PersonalRhythmMiner.compareLastTwoCycles(cycles, logs, remedies, pred, ep("2025-04-22"))
        assertNotNull(comp)
        assertEquals("37d", comp!!.previousLen)
    }
}
