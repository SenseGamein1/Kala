package com.kala.lunar

import com.kala.lunar.domain.backup.ExternalHistoryImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalHistoryImporterTest {

    @Test
    fun importsCycleTableCsv() {
        val csv = """
            start_date,end_date,notes
            2026-01-05,2026-01-09,Normal
            2026-02-04,2026-02-08,Slightly delayed
        """.trimIndent()
        val parsed = ExternalHistoryImporter.parse(csv, "history.csv").getOrThrow()
        assertEquals(2, parsed.cycles.size)
        assertTrue(parsed.detectedFormat.contains("CSV"))
    }

    @Test
    fun groupsDailyFlowCsvIntoCycles() {
        val csv = """
            date,bleeding,cramps,notes
            2026-03-01,light,3,Started
            2026-03-02,medium,4,Steady
            2026-03-03,light,1,Tapering
            2026-04-02,medium,5,Next cycle
            2026-04-03,heavy,6,Heavy day
        """.trimIndent()
        val parsed = ExternalHistoryImporter.parse(csv, "daily.csv").getOrThrow()
        assertEquals(2, parsed.cycles.size)
        assertEquals(5, parsed.logs.size)
    }

    @Test
    fun importsJsonHistoryArray() {
        val json = """
            {"cycles":[
                {"startDate":"2026-01-10","endDate":"2026-01-14","notes":"Calm"},
                {"startDate":"2026-02-11","endDate":"2026-02-15","notes":"Exam week"}
            ]}
        """.trimIndent()
        val parsed = ExternalHistoryImporter.parse(json, "export.json").getOrThrow()
        assertEquals(2, parsed.cycles.size)
    }
}
