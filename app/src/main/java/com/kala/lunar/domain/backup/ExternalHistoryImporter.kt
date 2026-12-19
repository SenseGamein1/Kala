package com.kala.lunar.domain.backup

import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.FlowIntensity
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

data class ExternalImportResult(
    val detectedFormat: String,
    val cycles: List<CycleRecord>,
    val logs: List<DailyLogRecord>
)

/**
 * 1-tap universal importer for multi-year CSV or JSON cycle exports
 * (compatible with Flo, Clue, spreadsheets, and common period-log exports).
 * Also transparently hands native Kalā Markdown journals to [MarkdownJournalCodec].
 */
object ExternalHistoryImporter {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val dateFormats = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("yyyy/MM/dd"),
        DateTimeFormatter.ofPattern("dd-MM-yyyy"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("MM/dd/yyyy"),
        DateTimeFormatter.ofPattern("MMM d, yyyy"),
        DateTimeFormatter.ofPattern("d MMM yyyy")
    )

    fun parse(rawContent: String, fileName: String = ""): Result<ExternalImportResult> = runCatching {
        val trimmed = rawContent.trim().removePrefix("\uFEFF")
        require(trimmed.isNotEmpty()) { "Selected file is empty." }

        if (trimmed.contains("<!-- KALA_DATA_START -->")) {
            val native = MarkdownJournalCodec.decode(trimmed).getOrThrow().payload
            return@runCatching ExternalImportResult(
                detectedFormat = "Kalā Journal (.md)",
                cycles = native.cycles,
                logs = native.dailyLogs
            )
        }

        val lowerName = fileName.lowercase()
        when {
            trimmed.startsWith("{") || trimmed.startsWith("[") || lowerName.endsWith(".json") -> parseJson(trimmed)
            else -> parseCsv(trimmed)
        }
    }

    private fun parseJson(text: String): ExternalImportResult {
        val root = json.parseToJsonElement(text)
        val logs = mutableListOf<DailyLogRecord>()
        val explicitCycles = mutableListOf<CycleRecord>()
        val bleedDays = mutableSetOf<Pair<Long, FlowIntensity>>()

        fun inspectObject(obj: JsonObject) {
            val startRaw = findString(obj, "start_date", "startDate", "period_start", "periodStart", "bleeding_start")
            val endRaw = findString(obj, "end_date", "endDate", "bleed_end", "bleedEnd", "period_end")
            if (startRaw != null) {
                val startDay = parseDate(startRaw)
                if (startDay != null) {
                    val bleedEnd = endRaw?.let(::parseDate)?.takeIf { it in startDay..(startDay + 12) }
                    val note = findString(obj, "note", "notes", "comment").orEmpty()
                    explicitCycles += CycleRecord(
                        startEpochDay = startDay,
                        bleedEndEpochDay = bleedEnd,
                        notes = note
                    )
                    return
                }
            }

            val dayRaw = findString(obj, "date", "day", "log_date", "timestamp") ?: return
            val epochDay = parseDate(dayRaw) ?: return
            val flowStr = findString(obj, "flow", "bleeding", "period", "type", "value", "event").orEmpty().lowercase()
            val note = findString(obj, "note", "notes", "symptoms", "comment").orEmpty()
            val cramp = obj["cramps"]?.jsonPrimitive?.intOrNull ?: obj["pain"]?.jsonPrimitive?.intOrNull ?: 0
            val flow = mapFlow(flowStr)
            if (flow != FlowIntensity.NONE && flow != FlowIntensity.SPOTTING) {
                bleedDays += epochDay to flow
            }
            if (flow != FlowIntensity.NONE || note.isNotBlank() || cramp > 0) {
                logs += DailyLogRecord(
                    epochDay = epochDay,
                    flow = flow,
                    crampIntensity = cramp.coerceIn(0, 10),
                    isPreBleedSpotting = flow == FlowIntensity.SPOTTING,
                    notes = note
                )
            }
        }

        when (root) {
            is JsonArray -> root.forEach { if (it is JsonObject) inspectObject(it) }
            is JsonObject -> {
                listOf("cycles", "periods", "logs", "entries", "data", "events", "history").forEach { key ->
                    val arr = root[key] as? JsonArray ?: return@forEach
                    arr.forEach { if (it is JsonObject) inspectObject(it) }
                }
                if (explicitCycles.isEmpty() && logs.isEmpty()) inspectObject(root)
            }
            else -> {}
        }

        val finalCycles = if (explicitCycles.isNotEmpty()) {
            normalizeCycles(explicitCycles)
        } else {
            groupBleedDaysIntoCycles(bleedDays)
        }
        require(finalCycles.isNotEmpty() || logs.isNotEmpty()) {
            "No recognizable cycle dates or flow entries found in JSON."
        }
        return ExternalImportResult(
            detectedFormat = "JSON Cycle History",
            cycles = finalCycles,
            logs = logs.distinctBy { it.epochDay }.sortedBy { it.epochDay }
        )
    }

    private fun parseCsv(text: String): ExternalImportResult {
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        require(lines.size >= 2) { "CSV needs a header row and at least one data row." }
        val delim = if (lines.first().count { it == ';' } > lines.first().count { it == ',' }) ';' else ','
        val headers = splitCsvLine(lines.first(), delim).map { it.lowercase().trim() }

        val startIdx = headers.indexOfFirst { it in setOf("start_date", "start", "period_start", "cycle_start", "bleed_start") }
        val endIdx = headers.indexOfFirst { it in setOf("end_date", "end", "period_end", "bleed_end") }
        val dateIdx = headers.indexOfFirst { it in setOf("date", "day", "log_date", "timestamp", "event_date") }
        val flowIdx = headers.indexOfFirst { it.contains("flow") || it.contains("bleed") || it.contains("period") || it.contains("event") || it.contains("type") }
        val crampIdx = headers.indexOfFirst { it.contains("cramp") || it.contains("pain") }
        val noteIdx = headers.indexOfFirst { it.contains("note") || it.contains("symptom") || it.contains("comment") || it.contains("mood") }

        val explicitCycles = mutableListOf<CycleRecord>()
        val logs = mutableListOf<DailyLogRecord>()
        val bleedDays = mutableSetOf<Pair<Long, FlowIntensity>>()

        for (rawLine in lines.drop(1)) {
            val cols = splitCsvLine(rawLine, delim)
            if (cols.isEmpty()) continue
            val note = noteIdx.takeIf { it in cols.indices }?.let { cols[it].trim() }.orEmpty()
            val cramp = crampIdx.takeIf { it in cols.indices }?.let { cols[it].trim().toIntOrNull() } ?: 0

            if (startIdx in cols.indices) {
                val startDay = parseDate(cols[startIdx])
                if (startDay != null) {
                    val bleedEnd = endIdx.takeIf { it in cols.indices }?.let { parseDate(cols[it]) }
                        ?.takeIf { it in startDay..(startDay + 12) }
                    explicitCycles += CycleRecord(startEpochDay = startDay, bleedEndEpochDay = bleedEnd, notes = note)
                    continue
                }
            }

            if (dateIdx in cols.indices) {
                val d = parseDate(cols[dateIdx]) ?: continue
                val flowText = flowIdx.takeIf { it in cols.indices }?.let { cols[it].lowercase().trim() }.orEmpty()
                val flow = if (flowText.isNotEmpty()) mapFlow(flowText) else if (note.contains("period", true)) FlowIntensity.MEDIUM else FlowIntensity.NONE
                if (flow != FlowIntensity.NONE && flow != FlowIntensity.SPOTTING) {
                    bleedDays += d to flow
                }
                if (flow != FlowIntensity.NONE || note.isNotBlank() || cramp > 0) {
                    logs += DailyLogRecord(
                        epochDay = d,
                        flow = flow,
                        crampIntensity = cramp.coerceIn(0, 10),
                        isPreBleedSpotting = flow == FlowIntensity.SPOTTING,
                        notes = note
                    )
                }
            }
        }

        val formatLabel = when {
            headers.any { it.contains("bleeding") } -> "CSV Export (Clue / Daily Log)"
            headers.any { it.contains("period_start") || it.contains("start_date") } -> "CSV Export (Flo / Cycle Table)"
            else -> "Universal Cycle CSV"
        }
        val finalCycles = if (explicitCycles.isNotEmpty()) normalizeCycles(explicitCycles) else groupBleedDaysIntoCycles(bleedDays)
        require(finalCycles.isNotEmpty() || logs.isNotEmpty()) {
            "Could not detect date or flow columns in CSV."
        }
        return ExternalImportResult(
            detectedFormat = formatLabel,
            cycles = finalCycles,
            logs = logs.distinctBy { it.epochDay }.sortedBy { it.epochDay }
        )
    }

    private fun groupBleedDaysIntoCycles(bleedDays: Set<Pair<Long, FlowIntensity>>): List<CycleRecord> {
        val sortedDays = bleedDays.map { it.first }.distinct().sorted()
        if (sortedDays.isEmpty()) return emptyList()
        val cycles = mutableListOf<CycleRecord>()
        var runStart = sortedDays.first()
        var runEnd = sortedDays.first()
        for (d in sortedDays.drop(1)) {
            if (d - runEnd <= 3) {
                runEnd = d
            } else {
                cycles += CycleRecord(startEpochDay = runStart, bleedEndEpochDay = runEnd)
                runStart = d
                runEnd = d
            }
        }
        cycles += CycleRecord(startEpochDay = runStart, bleedEndEpochDay = runEnd)
        return normalizeCycles(cycles)
    }

    private fun normalizeCycles(raw: List<CycleRecord>): List<CycleRecord> {
        val sorted = raw.distinctBy { it.startEpochDay }.sortedBy { it.startEpochDay }
        return sorted.mapIndexed { idx, c ->
            val next = sorted.getOrNull(idx + 1)
            c.copy(
                id = (idx + 1).toLong(),
                endEpochDay = next?.let { it.startEpochDay - 1 }
            )
        }
    }

    private fun mapFlow(text: String): FlowIntensity = when {
        text.contains("heavy") || text.contains("4") || text.contains("super") -> FlowIntensity.HEAVY
        text.contains("medium") || text.contains("moderate") || text.contains("3") || text == "period" || text == "true" || text == "yes" -> FlowIntensity.MEDIUM
        text.contains("light") || text.contains("2") || text.contains("low") -> FlowIntensity.LIGHT
        text.contains("spot") || text.contains("1") -> FlowIntensity.SPOTTING
        else -> FlowIntensity.NONE
    }

    private fun parseDate(raw: String): Long? {
        val clean = raw.trim().substringBefore("T").substringBefore(" ")
        if (clean.isEmpty()) return null
        for (fmt in dateFormats) {
            try {
                return LocalDate.parse(clean, fmt).toEpochDay()
            } catch (_: DateTimeParseException) {
            }
        }
        return null
    }

    private fun findString(obj: JsonObject, vararg keys: String): String? {
        for (k in keys) {
            val v = obj[k]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            if (v != null) return v
        }
        return null
    }

    private fun splitCsvLine(line: String, delim: Char): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == delim && !inQuotes -> {
                    out += sb.toString()
                    sb.clear()
                }
                else -> sb.append(ch)
            }
        }
        out += sb.toString()
        return out
    }
}
