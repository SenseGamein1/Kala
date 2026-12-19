package com.kala.lunar.domain.backup

import com.kala.lunar.domain.model.KalaBackupPayload
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Serverless end-to-end encrypted (AES-256-GCM) sync envelope for two-device
 * pairing (e.g. Self Mode + Companion Mode) via Google Drive or direct file sharing.
 * Uses pure JVM Base64 so it works cleanly in unit tests and on Android API 26+.
 */
object E2eeSyncCodec {

    private const val MAGIC = "KALA_E2EE_V1:"
    private const val KEY_PREFIX = "KALA-KEY:"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun generateKeyBase64(): String {
        val raw = ByteArray(32).also { SecureRandom().nextBytes(it) }
        return Base64.getEncoder().encodeToString(raw)
    }

    fun formatPairingCode(keyBase64: String): String = "$KEY_PREFIX${keyBase64.trim()}"

    fun extractKeyFromPairingCode(raw: String): Result<String> = runCatching {
        val cleaned = raw.trim().removePrefix(KEY_PREFIX).trim()
        val decoded = Base64.getDecoder().decode(cleaned)
        require(decoded.size == 32) { "Sync key must be a valid 256-bit Kalā pairing key." }
        cleaned
    }

    fun encrypt(payload: KalaBackupPayload, keyBase64: String): Result<ByteArray> = runCatching {
        val keyBytes = Base64.getDecoder().decode(keyBase64.trim())
        require(keyBytes.size == 32) { "Invalid 256-bit E2EE key." }
        val plain = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
        val ct = cipher.doFinal(plain)
        val combined = ByteArray(iv.size + ct.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ct, 0, combined, iv.size, ct.size)
        (MAGIC + Base64.getEncoder().encodeToString(combined)).toByteArray(Charsets.UTF_8)
    }

    fun decrypt(envelopeBytes: ByteArray, keyBase64: String): Result<KalaBackupPayload> = runCatching {
        val text = String(envelopeBytes, Charsets.UTF_8).trim()
        require(text.startsWith(MAGIC)) { "Not a valid Kalā E2EE sync envelope." }
        val keyBytes = Base64.getDecoder().decode(keyBase64.trim())
        require(keyBytes.size == 32) { "Invalid 256-bit E2EE key." }
        val combined = Base64.getDecoder().decode(text.removePrefix(MAGIC))
        require(combined.size > 28) { "Sync envelope is truncated." }
        val iv = combined.copyOfRange(0, 12)
        val ct = combined.copyOfRange(12, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
        val plain = cipher.doFinal(ct)
        json.decodeFromString<KalaBackupPayload>(String(plain, Charsets.UTF_8))
    }

    /**
     * Timestamp-aware conflict-free union merge so both Self and Companion phones stay synced.
     */
    fun mergePayloads(local: KalaBackupPayload, remote: KalaBackupPayload): KalaBackupPayload {
        val mergedCycles = (local.cycles + remote.cycles)
            .groupBy { it.startEpochDay }
            .values
            .map { group -> group.maxBy { it.updatedAt } }
            .sortedBy { it.startEpochDay }
            .mapIndexed { idx, c -> c.copy(id = (idx + 1).toLong()) }

        val mergedLogs = (local.dailyLogs + remote.dailyLogs)
            .groupBy { it.epochDay }
            .values
            .map { group -> group.maxBy { it.updatedAt } }
            .sortedBy { it.epochDay }

        val mergedFlow = (local.flowChanges + remote.flowChanges)
            .distinctBy { "${it.timestampMs}-${it.productType.name}" }
            .sortedByDescending { it.timestampMs }
            .mapIndexed { idx, f -> f.copy(id = (idx + 1).toLong()) }

        val mergedRemedies = (local.remedyLogs + remote.remedyLogs)
            .distinctBy { "${it.timestampMs}-${it.remedyType.name}" }
            .sortedByDescending { it.timestampMs }
            .mapIndexed { idx, r -> r.copy(id = (idx + 1).toLong()) }

        val chosenProfile = if (remote.exportedAtEpochMs > local.exportedAtEpochMs) remote.profile else local.profile

        return KalaBackupPayload(
            schemaVersion = 3,
            exportedAtEpochMs = System.currentTimeMillis(),
            appVersion = local.appVersion,
            profile = chosenProfile,
            cycles = mergedCycles,
            dailyLogs = mergedLogs,
            flowChanges = mergedFlow,
            remedyLogs = mergedRemedies
        )
    }
}
