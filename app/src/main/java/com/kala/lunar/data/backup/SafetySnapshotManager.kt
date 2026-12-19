package com.kala.lunar.data.backup

import android.content.Context
import com.kala.lunar.data.security.KalaCryptoStore
import com.kala.lunar.domain.backup.MarkdownJournalCodec
import com.kala.lunar.domain.model.KalaBackupPayload
import com.kala.lunar.domain.model.SafetySnapshotMeta
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class EncryptedSnapshotEnvelope(
    val createdAtMs: Long,
    val reason: String,
    val cyclesCount: Int,
    val logsCount: Int,
    val markdownBackup: String
)

/**
 * Keeps the last 3 local AES-256-GCM encrypted safety snapshots before any bulk restore,
 * CSV/JSON import, or E2EE merge — plus provides encrypted bytes for optional Drive storage.
 */
@Singleton
class SafetySnapshotManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cryptoStore: KalaCryptoStore
) {
    private val json = Json { ignoreUnknownKeys = true }

    private fun dir(): File = File(context.filesDir, "snapshots").apply { mkdirs() }

    suspend fun captureSnapshot(
        payload: KalaBackupPayload,
        reason: String
    ): Result<SafetySnapshotMeta> = withContext(Dispatchers.IO) {
        runCatching {
            val md = MarkdownJournalCodec.encode(payload)
            val now = System.currentTimeMillis()
            val env = EncryptedSnapshotEnvelope(
                createdAtMs = now,
                reason = reason,
                cyclesCount = payload.cycles.size,
                logsCount = payload.dailyLogs.size,
                markdownBackup = md
            )
            val enc = cryptoStore.encryptBytes(json.encodeToString(env).toByteArray(Charsets.UTF_8))
            val file = File(dir(), "snap_${now}.enc")
            file.writeBytes(enc)
            pruneToLastThree()
            SafetySnapshotMeta(
                fileName = file.name,
                createdAtMs = now,
                reason = reason,
                cyclesCount = env.cyclesCount,
                logsCount = env.logsCount,
                sizeBytes = enc.size.toLong()
            )
        }
    }

    suspend fun listSnapshots(): List<SafetySnapshotMeta> = withContext(Dispatchers.IO) {
        val files = dir().listFiles { f -> f.isFile && f.name.startsWith("snap_") && f.name.endsWith(".enc") }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        files.mapNotNull { file ->
            runCatching {
                val raw = cryptoStore.decryptBytes(file.readBytes())
                val env = json.decodeFromString<EncryptedSnapshotEnvelope>(String(raw, Charsets.UTF_8))
                SafetySnapshotMeta(
                    fileName = file.name,
                    createdAtMs = env.createdAtMs,
                    reason = env.reason,
                    cyclesCount = env.cyclesCount,
                    logsCount = env.logsCount,
                    sizeBytes = file.length()
                )
            }.getOrNull()
        }
    }

    suspend fun readSnapshotMarkdown(fileName: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = File(fileName).name
            val file = File(dir(), safeName)
            require(file.exists()) { "Snapshot not found." }
            val raw = cryptoStore.decryptBytes(file.readBytes())
            val env = json.decodeFromString<EncryptedSnapshotEnvelope>(String(raw, Charsets.UTF_8))
            env.markdownBackup
        }
    }

    suspend fun readLatestEncryptedBytes(): ByteArray? = withContext(Dispatchers.IO) {
        dir().listFiles { f -> f.isFile && f.name.startsWith("snap_") && f.name.endsWith(".enc") }
            ?.maxByOrNull { it.lastModified() }
            ?.readBytes()
    }

    private fun pruneToLastThree() {
        val all = dir().listFiles { f -> f.isFile && f.name.startsWith("snap_") && f.name.endsWith(".enc") }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        all.drop(MAX_SNAPSHOTS).forEach { it.delete() }
    }

    companion object {
        const val MAX_SNAPSHOTS = 3
    }
}
