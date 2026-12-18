package com.kala.lunar.domain.astronomy

import com.kala.lunar.domain.model.CyclePhase
import com.kala.lunar.domain.model.Paksha
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class MeeusLunarCalculatorTest {

    @Test
    fun `known Full Moon May 12 2025 computes near 100 percent illumination and Purnima`() {
        // Astronomical Full Moon: 2025-05-12 16:56 UTC
        val fullMoonInstant = Instant.parse("2025-05-12T16:30:00Z")
        val snap = MeeusLunarCalculator.calculateForInstant(fullMoonInstant)
        assertTrue("Expected illumination >= 98%, got ${snap.illuminationPercent}", snap.illuminationPercent >= 98)
        assertEquals(Paksha.SHUKLA, snap.paksha)
        assertTrue("Expected Tithi 15 (Purnima), got ${snap.tithiName}", snap.tithiNumberInPaksha == 15)
        assertTrue(snap.tithiName.contains("Purnima"))
    }

    @Test
    fun `known New Moon May 27 2025 computes near 0 percent illumination and Amavasya`() {
        // Astronomical New Moon: 2025-05-27 03:02 UTC
        val newMoonInstant = Instant.parse("2025-05-27T02:45:00Z")
        val snap = MeeusLunarCalculator.calculateForInstant(newMoonInstant)
        assertTrue("Expected illumination <= 2%, got ${snap.illuminationPercent}", snap.illuminationPercent <= 2)
        assertEquals(Paksha.KRISHNA, snap.paksha)
        assertTrue("Expected Tithi 15 (Amavasya), got ${snap.tithiName}", snap.tithiNumberInPaksha == 15)
        assertTrue(snap.tithiName.contains("Amavasya"))
    }

    @Test
    fun `chandra kala ascends in Shukla Paksha and descends in Krishna Paksha without deities`() {
        val shuklaPratipada = MeeusLunarCalculator.calculateForInstant(Instant.parse("2025-05-28T06:00:00Z"))
        val ckStart = ChandraKalaEngine.insightFor(shuklaPratipada, CyclePhase.FOLLICULAR)
        assertEquals(Paksha.SHUKLA, ckStart.paksha)
        assertTrue(ckStart.normalizedBodyY > 0.8f) // Starts near feet

        val krishnaPratipada = MeeusLunarCalculator.calculateForInstant(Instant.parse("2025-05-13T18:00:00Z"))
        val ckDesc = ChandraKalaEngine.insightFor(krishnaPratipada, CyclePhase.LUTEAL)
        assertEquals(Paksha.KRISHNA, ckDesc.paksha)
        assertTrue(ckDesc.normalizedBodyY < 0.2f) // Descends from crown
    }
}
