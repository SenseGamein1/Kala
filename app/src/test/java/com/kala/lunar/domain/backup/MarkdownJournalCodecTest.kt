package com.kala.lunar.domain.backup

import com.kala.lunar.domain.model.AppMode
import com.kala.lunar.domain.model.ClotSize
import com.kala.lunar.domain.model.CompanionDistance
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.FlowIntensity
import com.kala.lunar.domain.model.KalaBackupPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MarkdownJournalCodecTest {

    @Test
    fun `encode creates human-readable markdown and lossless checksummed restore block`() {
        val day = LocalDate.of(2026, 12, 16).toEpochDay()
        val payload = KalaBackupPayload(
            schemaVersion = 1,
            exportedAtEpochMs = 1797600000000L,
            profile = ContextProfile(
                mode = AppMode.COMPANION,
                distance = CompanionDistance.LONG_DISTANCE,
                baselineCycleLength = 30,
                comfortFoodsAndDrinks = "Ginger tea & dark chocolate",
                cityName = "Mumbai"
            ),
            cycles = listOf(
                CycleRecord(id = 1, startEpochDay = day - 30, bleedEndEpochDay = day - 26, notes = "Baseline"),
                CycleRecord(id = 2, startEpochDay = day, bleedEndEpochDay = day + 2, notes = "Current")
            ),
            dailyLogs = listOf(
                DailyLogRecord(
                    epochDay = day,
                    flow = FlowIntensity.MEDIUM,
                    clotSize = ClotSize.SMALL,
                    clotCount = 2,
                    crampIntensity = 5,
                    moodTags = listOf("Tender", "Calm"),
                    notes = "Warm heating pad helped"
                )
            )
        )

        val markdown = MarkdownJournalCodec.encode(payload)

        // Human-readable assertions
        assertTrue(markdown.contains("# Kalā — Cycle & Wellness Journal"))
        assertTrue(markdown.contains("## 2. Cycle History"))
        assertTrue(markdown.contains("## 3. Recent Symptom, Flow & Clot Logs"))
        assertTrue(markdown.contains("Ginger tea & dark chocolate"))
        assertTrue(markdown.contains("2 (Small)"))
        assertTrue(markdown.contains("<!-- KALA_DATA_START -->"))

        // Lossless round-trip decode assertion
        val decoded = MarkdownJournalCodec.decode(markdown).getOrThrow()
        assertTrue(decoded.checksumVerified)
        assertEquals(payload, decoded.payload)
    }

    @Test
    fun `tampered backup JSON fails SHA-256 checksum verification`() {
        val payload = KalaBackupPayload(
            exportedAtEpochMs = 1797600000000L,
            profile = ContextProfile(),
            cycles = listOf(CycleRecord(id = 1, startEpochDay = 20000L)),
            dailyLogs = emptyList()
        )
        val markdown = MarkdownJournalCodec.encode(payload)
        val tampered = markdown.replace("\"baselineCycleLength\": 29", "\"baselineCycleLength\": 35")
        val result = MarkdownJournalCodec.decode(tampered)
        assertTrue(result.isFailure)
    }
}
