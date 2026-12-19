package com.kala.lunar.domain.backup

import com.kala.lunar.domain.model.BackupRestoreResult
import com.kala.lunar.domain.model.KalaBackupEnvelope
import com.kala.lunar.domain.model.KalaBackupPayload
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object MarkdownJournalCodec {

    private const val DATA_START = "<!-- KALA_DATA_START -->"
    private const val DATA_END = "<!-- KALA_DATA_END -->"

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val compactJson = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
        encodeDefaults = true
    }

    private val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun encode(payload: KalaBackupPayload): String {
        val canonicalPayloadStr = compactJson.encodeToString(payload)
        val sha256 = sha256Hex(canonicalPayloadStr)
        val envelope = KalaBackupEnvelope(
            schemaVersion = payload.schemaVersion,
            sha256 = sha256,
            payload = payload
        )
        val envelopeJson = json.encodeToString(envelope)
        val exportedStr = Instant.ofEpochMilli(payload.exportedAtEpochMs)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
            .toString()

        val sortedCycles = payload.cycles.sortedByDescending { it.startEpochDay }
        val sortedLogs = payload.dailyLogs.sortedByDescending { it.epochDay }

        return buildString {
            appendLine("# Kalā — Cycle & Wellness Journal")
            appendLine()
            appendLine("> Exported: `$exportedStr` | App Version: `${payload.appVersion}` | Schema: `v${payload.schemaVersion}`")
            appendLine()
            appendLine("## 1. Rhythm & Context Profile")
            appendLine("- **Mode:** ${payload.profile.mode.label} (${payload.profile.distance.label})")
            appendLine("- **Baseline Cycle:** ${payload.profile.baselineCycleLength} days | **Bleed:** ${payload.profile.baselineBleedLength} days | **Stress-Sensitive:** ${if (payload.profile.lengthensUnderStress) "Yes" else "No"}")
            appendLine("- **City / Coordinates:** ${payload.profile.cityName} (${payload.profile.latitude}, ${payload.profile.longitude})")
            appendLine("- **Lifestyle & Stressors:** ${payload.profile.lifestyleNotes}")
            appendLine("- **Comfort Foods & Drinks:** ${payload.profile.comfortFoodsAndDrinks}")
            appendLine("- **Calming Habits:** ${payload.profile.calmingHabits}")
            appendLine("- **Things to Avoid:** ${payload.profile.thingsToAvoid}")
            appendLine()
            appendLine("## 2. Cycle History")
            appendLine("| Start Date | Bleed End | Cycle Length | Status | Notes |")
            appendLine("| --- | --- | --- | --- | --- |")
            for (i in sortedCycles.indices) {
                val c = sortedCycles[i]
                val startStr = LocalDate.ofEpochDay(c.startEpochDay).format(dateFmt)
                val bleedEndStr = c.bleedEndEpochDay?.let { LocalDate.ofEpochDay(it).format(dateFmt) } ?: "—"
                val newerCycle = if (i > 0) sortedCycles[i - 1] else null
                val lenStr = newerCycle?.let { "${it.startEpochDay - c.startEpochDay} days" } ?: "Current"
                val statusStr = if (c.isIntentionalSkipped) "Intentional Skipped" else "Recorded"
                val notesClean = c.notes.replace("|", "/").replace("\n", " ").ifBlank { "—" }
                appendLine("| $startStr | $bleedEndStr | $lenStr | $statusStr | $notesClean |")
            }
            if (sortedCycles.isEmpty()) {
                appendLine("| — | — | — | No cycles logged yet | — |")
            }
            appendLine()
            appendLine("## 3. Recent Symptom, Flow & Clot Logs")
            if (sortedLogs.isEmpty()) {
                appendLine("_No daily symptom logs recorded yet._")
            } else {
                appendLine("| Date | Flow | Clots | Cramps | Energy | Stress | Moods | Notes |")
                appendLine("| --- | --- | --- | --- | --- | --- | --- | --- |")
                sortedLogs.take(60).forEach { log ->
                    val dStr = LocalDate.ofEpochDay(log.epochDay).format(dateFmt)
                    val clotStr = if (log.clotCount > 0) "${log.clotCount} (${log.clotSize.label})" else "None"
                    val moodStr = log.moodTags.joinToString(", ").ifBlank { "—" }
                    val noteClean = log.notes.replace("|", "/").replace("\n", " ").ifBlank { "—" }
                    appendLine("| $dStr | ${log.flow.label} | $clotStr | ${log.crampIntensity}/10 | ${log.energyLevel}/5 | ${log.stressLevel}/5 | $moodStr | $noteClean |")
                }
            }
            if (payload.flowChanges.isNotEmpty()) {
                appendLine()
                appendLine("## 4. Pad / Cup Soak-Rate Logs")
                appendLine("| Date | Product | Fullness | Notes |")
                appendLine("| --- | --- | --- | --- |")
                payload.flowChanges.sortedByDescending { it.timestampMs }.take(40).forEach { fc ->
                    val dStr = LocalDate.ofEpochDay(fc.epochDay).format(dateFmt)
                    appendLine("| $dStr | ${fc.productType.label} | ${fc.fullness.label} | ${fc.notes.replace("|", "/").ifBlank { "—" }} |")
                }
            }
            if (payload.remedyLogs.isNotEmpty()) {
                appendLine()
                appendLine("## 5. Relief & Remedy Tracker")
                appendLine("| Date | Remedy | Relief (1-5) | Notes |")
                appendLine("| --- | --- | --- | --- |")
                payload.remedyLogs.sortedByDescending { it.timestampMs }.take(40).forEach { rm ->
                    val dStr = LocalDate.ofEpochDay(rm.epochDay).format(dateFmt)
                    appendLine("| $dStr | ${rm.remedyType.label} | ${rm.effectiveness}/5 | ${rm.notes.replace("|", "/").ifBlank { "—" }} |")
                }
            }
            appendLine()
            appendLine("---")
            appendLine("<!-- Machine-readable lossless restore block below. Do not edit inside markers. -->")
            appendLine(DATA_START)
            appendLine("```json")
            appendLine(envelopeJson)
            appendLine("```")
            appendLine(DATA_END)
        }
    }

    fun decode(markdown: String): Result<BackupRestoreResult> = runCatching {
        val startIdx = markdown.indexOf(DATA_START)
        val endIdx = markdown.indexOf(DATA_END)
        require(startIdx >= 0 && endIdx > startIdx) {
            "Could not find Kalā restore block markers in backup file."
        }
        val block = markdown.substring(startIdx + DATA_START.length, endIdx).trim()
        val jsonStart = block.indexOf('{')
        val jsonEnd = block.lastIndexOf('}')
        require(jsonStart >= 0 && jsonEnd > jsonStart) {
            "Restore block contains no valid JSON payload."
        }
        val jsonStr = block.substring(jsonStart, jsonEnd + 1)
        val envelope = json.decodeFromString<KalaBackupEnvelope>(jsonStr)
        val recomputedSha = sha256Hex(compactJson.encodeToString(envelope.payload))
        val verified = recomputedSha.equals(envelope.sha256, ignoreCase = true)
        require(verified) {
            "Backup integrity checksum mismatch. File may have been modified or truncated."
        }
        BackupRestoreResult(payload = envelope.payload, checksumVerified = true)
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
