package com.kala.lunar.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class KalaBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long,
    val appVersion: String = "1.0.0",
    val profile: ContextProfile,
    val cycles: List<CycleRecord>,
    val dailyLogs: List<DailyLogRecord>
)

@Serializable
data class KalaBackupEnvelope(
    val schemaVersion: Int = 1,
    val sha256: String,
    val payload: KalaBackupPayload
)

data class BackupRestoreResult(
    val payload: KalaBackupPayload,
    val checksumVerified: Boolean
)
