package com.kala.lunar.data.repository

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.glance.appwidget.updateAll
import com.kala.lunar.data.backup.BackupSyncWorker
import com.kala.lunar.data.backup.DriveAuthState
import com.kala.lunar.data.backup.GoogleDriveBackupClient
import com.kala.lunar.data.local.DemoSeeder
import com.kala.lunar.data.local.dao.BackupRestoreDao
import com.kala.lunar.data.local.dao.ContextProfileDao
import com.kala.lunar.data.local.dao.CycleDao
import com.kala.lunar.data.local.dao.DailyLogDao
import com.kala.lunar.data.local.entity.ContextProfileEntity
import com.kala.lunar.data.local.entity.CycleEntity
import com.kala.lunar.data.local.entity.DailyLogEntity
import com.kala.lunar.data.notification.DiscretionManager
import com.kala.lunar.data.notification.StealthNotificationWorker
import com.kala.lunar.data.preferences.DecoyAlias
import com.kala.lunar.data.preferences.KalaPreferences
import com.kala.lunar.data.preferences.KalaSettings
import com.kala.lunar.domain.ai.CareKnowledgeEngine
import com.kala.lunar.domain.ai.CloudAiClient
import com.kala.lunar.domain.ai.HybridCompanionEngine
import com.kala.lunar.domain.astronomy.ChandraKalaEngine
import com.kala.lunar.domain.astronomy.MeeusLunarCalculator
import com.kala.lunar.domain.backup.MarkdownJournalCodec
import com.kala.lunar.domain.cycle.AdaptiveCyclePredictor
import com.kala.lunar.domain.cycle.HormoneCurveEngine
import com.kala.lunar.domain.cycle.RedFlagSentinel
import com.kala.lunar.domain.model.AiAssistantResponse
import com.kala.lunar.domain.model.AiProposedAction
import com.kala.lunar.domain.model.AiProvider
import com.kala.lunar.domain.model.ChandraKalaInsight
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.CycleVariabilitySummary
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.FeelingForecast
import com.kala.lunar.domain.model.FlowIntensity
import com.kala.lunar.domain.model.HormonePoint
import com.kala.lunar.domain.model.KalaBackupPayload
import com.kala.lunar.domain.model.LunarSnapshot
import com.kala.lunar.domain.model.RedFlagAlert
import com.kala.lunar.domain.model.ThoughtfulAction
import com.kala.lunar.widget.LunarGlanceWidget
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
data class KalaDashboardSnapshot(
    val todayEpochDay: Long,
    val profile: ContextProfile,
    val cycles: List<CycleRecord>,
    val logs: List<DailyLogRecord>,
    val logsByDay: Map<Long, DailyLogRecord>,
    val prediction: CyclePrediction,
    val lunarToday: LunarSnapshot,
    val chandraKalaToday: ChandraKalaInsight,
    val feelingForecast: FeelingForecast,
    val thoughtfulActions: List<ThoughtfulAction>,
    val redFlags: List<RedFlagAlert>,
    val variability: CycleVariabilitySummary,
    val hormoneCurve: List<HormonePoint>,
    val settings: KalaSettings
)

@Singleton
class KalaRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cycleDao: CycleDao,
    private val dailyLogDao: DailyLogDao,
    private val profileDao: ContextProfileDao,
    private val backupRestoreDao: BackupRestoreDao,
    private val preferences: KalaPreferences,
    private val hybridAi: HybridCompanionEngine,
    private val cloudAiClient: CloudAiClient,
    private val driveClient: GoogleDriveBackupClient,
    private val discretionManager: DiscretionManager,
    private val demoSeeder: DemoSeeder
) {

    val settingsFlow: Flow<KalaSettings> = preferences.settingsFlow

    val dashboardFlow: Flow<KalaDashboardSnapshot> = combine(
        cycleDao.observeAll(),
        dailyLogDao.observeAll(),
        profileDao.observeProfile(),
        preferences.settingsFlow
    ) { cycleEntities, logEntities, profileEntity, settings ->
        val today = LocalDate.now().toEpochDay()
        val profile = profileEntity?.toDomain() ?: ContextProfile()
        val cycles = cycleEntities.map { it.toDomain() }
        val logs = logEntities.map { it.toDomain() }
        val logsByDay = logs.associateBy { it.epochDay }
        val prediction = AdaptiveCyclePredictor.predict(cycles, logs, profile, today)
        val lunar = MeeusLunarCalculator.calculateForDate(
            epochDay = today,
            longitudeDeg = profile.longitude,
            timeZoneOffsetHours = profile.timeZoneOffsetHours
        )
        val chandraKala = ChandraKalaEngine.insightFor(lunar, prediction.activePhase)
        val todayLog = logsByDay[today]
        val feeling = CareKnowledgeEngine.buildFeelingForecast(prediction, todayLog, profile)
        val actions = CareKnowledgeEngine.buildThoughtfulActions(prediction, todayLog, profile, lunar)
        val alerts = RedFlagSentinel.evaluate(cycles, logs, prediction, today)
        val variability = AdaptiveCyclePredictor.summarizeVariability(cycles, logs, profile)
        val hormoneCurve = HormoneCurveEngine.generateCurve(
            cycleLength = prediction.expectedCycleLength,
            bleedLength = prediction.expectedBleedLength
        )

        KalaDashboardSnapshot(
            todayEpochDay = today,
            profile = profile,
            cycles = cycles,
            logs = logs,
            logsByDay = logsByDay,
            prediction = prediction,
            lunarToday = lunar,
            chandraKalaToday = chandraKala,
            feelingForecast = feeling,
            thoughtfulActions = actions,
            redFlags = alerts,
            variability = variability,
            hormoneCurve = hormoneCurve,
            settings = settings
        )
    }

    suspend fun ensureDefaultsAndSchedules() {
        if (profileDao.getProfileOnce() == null) {
            profileDao.upsert(ContextProfileEntity.fromDomain(ContextProfile()))
        }
        val settings = preferences.settingsFlow.first()
        if (settings.notificationsEnabled) {
            StealthNotificationWorker.ensureScheduled(context)
        }
    }

    suspend fun seedDemoDataIfDebug() {
        demoSeeder.seedRealisticDemo()
        onDataMutated()
    }

    suspend fun saveProfile(profile: ContextProfile) {
        profileDao.upsert(ContextProfileEntity.fromDomain(profile))
        onDataMutated()
    }

    suspend fun saveDailyLog(log: DailyLogRecord) {
        dailyLogDao.upsert(DailyLogEntity.fromDomain(log.copy(updatedAt = System.currentTimeMillis())))
        // If flow is active and not marked pre-bleed, update current cycle's bleedEndEpochDay if appropriate
        if (!log.isPreBleedSpotting &&
            (log.flow == FlowIntensity.LIGHT || log.flow == FlowIntensity.MEDIUM || log.flow == FlowIntensity.HEAVY)
        ) {
            val cycles = cycleDao.getAllOnce().map { it.toDomain() }.sortedBy { it.startEpochDay }
            val active = cycles.lastOrNull { it.startEpochDay <= log.epochDay }
            if (active != null && (log.epochDay - active.startEpochDay) in 0..9) {
                val newBleedEnd = maxOf(active.bleedEndEpochDay ?: active.startEpochDay, log.epochDay)
                cycleDao.upsert(CycleEntity.fromDomain(active.copy(bleedEndEpochDay = newBleedEnd, updatedAt = System.currentTimeMillis())))
            }
        }
        onDataMutated()
    }

    suspend fun markDayOne(epochDay: Long) {
        val existing = cycleDao.getAllOnce().map { it.toDomain() }.sortedBy { it.startEpochDay }
        val sameOrNearby = existing.firstOrNull { kotlin.math.abs(it.startEpochDay - epochDay) <= 2 }
        if (sameOrNearby != null) {
            cycleDao.upsert(
                CycleEntity.fromDomain(
                    sameOrNearby.copy(
                        startEpochDay = epochDay,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            )
        } else {
            // Close prior open cycle if any
            val prior = existing.lastOrNull { it.startEpochDay < epochDay }
            if (prior != null && prior.endEpochDay == null) {
                cycleDao.upsert(CycleEntity.fromDomain(prior.copy(endEpochDay = epochDay - 1)))
            }
            cycleDao.upsert(
                CycleEntity(
                    startEpochDay = epochDay,
                    bleedEndEpochDay = epochDay,
                    notes = "Marked Day 1"
                )
            )
        }

        // Ensure day's log is NOT marked preBleedSpottingOnly
        val dayLog = dailyLogDao.getByDay(epochDay)?.toDomain() ?: DailyLogRecord(epochDay = epochDay)
        val updatedFlow = if (dayLog.flow == FlowIntensity.NONE || dayLog.flow == FlowIntensity.SPOTTING) {
            FlowIntensity.MEDIUM
        } else dayLog.flow
        dailyLogDao.upsert(
            DailyLogEntity.fromDomain(
                dayLog.copy(
                    flow = updatedFlow,
                    isPreBleedSpotting = false,
                    updatedAt = System.currentTimeMillis()
                )
            )
        )
        onDataMutated()
    }

    suspend fun markPreBleedSpottingOnly(epochDay: Long) {
        // If there was a cycle mistakenly started on this exact epochDay, remove it so Day 1 shifts cleanly
        val cycles = cycleDao.getAllOnce().map { it.toDomain() }
        val mistakenCycle = cycles.firstOrNull { it.startEpochDay == epochDay }
        if (mistakenCycle != null) {
            cycleDao.deleteById(mistakenCycle.id)
        }

        val existingLog = dailyLogDao.getByDay(epochDay)?.toDomain() ?: DailyLogRecord(epochDay = epochDay)
        dailyLogDao.upsert(
            DailyLogEntity.fromDomain(
                existingLog.copy(
                    flow = if (existingLog.flow == FlowIntensity.NONE) FlowIntensity.SPOTTING else existingLog.flow,
                    isPreBleedSpotting = true,
                    updatedAt = System.currentTimeMillis()
                )
            )
        )
        onDataMutated()
    }

    suspend fun toggleIntentionalSkippedCycle(cycleId: Long) {
        val cycles = cycleDao.getAllOnce().map { it.toDomain() }
        val target = cycles.firstOrNull { it.id == cycleId } ?: return
        cycleDao.upsert(
            CycleEntity.fromDomain(
                target.copy(
                    isIntentionalSkipped = !target.isIntentionalSkipped,
                    updatedAt = System.currentTimeMillis()
                )
            )
        )
        onDataMutated()
    }

    suspend fun askAssistant(query: String, snapshot: KalaDashboardSnapshot): AiAssistantResponse {
        val s = snapshot.settings
        val apiKey = if (s.aiProvider == AiProvider.GEMINI) s.geminiApiKey else s.openRouterApiKey
        return hybridAi.processInput(
            query = query,
            todayEpochDay = snapshot.todayEpochDay,
            prediction = snapshot.prediction,
            cycles = snapshot.cycles,
            todayLog = snapshot.logsByDay[snapshot.todayEpochDay],
            profile = snapshot.profile,
            lunar = snapshot.lunarToday,
            cloudEnabled = s.cloudAiEnabled,
            provider = s.aiProvider,
            apiKey = apiKey,
            modelId = s.aiModelId
        )
    }

    suspend fun applyAiProposedAction(action: AiProposedAction) {
        if (action.markDayOne) {
            markDayOne(action.targetEpochDay)
        } else if (action.preBleedSpottingOnly) {
            markPreBleedSpottingOnly(action.targetEpochDay)
        }

        val existing = dailyLogDao.getByDay(action.targetEpochDay)?.toDomain()
            ?: DailyLogRecord(epochDay = action.targetEpochDay)

        val mergedMoods = (existing.moodTags + action.moodTags).distinct()
        val mergedNotes = listOf(existing.notes, action.notesToAppend)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" | ")

        val updated = existing.copy(
            flow = action.flow ?: existing.flow,
            clotSize = action.clotSize ?: existing.clotSize,
            clotCount = action.clotCount ?: existing.clotCount,
            crampIntensity = action.crampIntensity ?: existing.crampIntensity,
            moodTags = mergedMoods,
            energyLevel = action.energyLevel ?: existing.energyLevel,
            stressLevel = action.stressLevel ?: existing.stressLevel,
            isPreBleedSpotting = action.preBleedSpottingOnly || existing.isPreBleedSpotting,
            notes = mergedNotes,
            updatedAt = System.currentTimeMillis()
        )
        saveDailyLog(updated)
    }

    suspend fun testCloudAiConnection(provider: AiProvider, key: String, modelId: String): Result<String> {
        return cloudAiClient.testConnection(provider, key, modelId)
    }

    suspend fun updateAiSettings(
        enabled: Boolean,
        provider: AiProvider,
        geminiKey: String,
        openRouterKey: String,
        modelId: String
    ) {
        preferences.updateAiConfig(enabled, provider, geminiKey, openRouterKey, modelId)
    }

    suspend fun switchDecoyIcon(alias: DecoyAlias) {
        preferences.setActiveAlias(alias)
        discretionManager.switchLauncherIcon(alias)
    }

    suspend fun updateNotificationSettings(enabled: Boolean, ultraDiscreet: Boolean, customText: String) {
        preferences.updateNotifications(enabled, ultraDiscreet, customText)
        if (enabled) {
            StealthNotificationWorker.ensureScheduled(context)
        }
    }

    suspend fun setBiometricLock(enabled: Boolean) = preferences.setBiometricLock(enabled)
    suspend fun setPin(pin: String) = preferences.setPin(pin)
    fun verifyPin(rawPin: String, storedHash: String) = preferences.verifyPin(rawPin, storedHash)
    suspend fun setFlagSecure(enabled: Boolean) = preferences.setFlagSecure(enabled)
    suspend fun setShowChandraKala(show: Boolean) = preferences.setShowChandraKalaCard(show)
    suspend fun setOnboardingCompleted(done: Boolean) = preferences.setOnboardingCompleted(done)

    suspend fun compileCurrentBackupMarkdown(): String {
        val payload = KalaBackupPayload(
            exportedAtEpochMs = System.currentTimeMillis(),
            profile = profileDao.getProfileOnce()?.toDomain() ?: ContextProfile(),
            cycles = cycleDao.getAllOnce().map { it.toDomain() },
            dailyLogs = dailyLogDao.getAllOnce().map { it.toDomain() }
        )
        return MarkdownJournalCodec.encode(payload)
    }

    suspend fun exportToSafUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val md = compileCurrentBackupMarkdown()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(md.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open destination file")
            preferences.recordBackupResult(System.currentTimeMillis(), "Exported local journal")
            "Exported lossless Markdown journal"
        }
    }

    suspend fun importFromSafUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val md = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Unable to read selected file")
            restoreFromMarkdown(md).getOrThrow()
        }
    }

    suspend fun restoreFromMarkdown(markdown: String): Result<String> {
        val decoded = MarkdownJournalCodec.decode(markdown)
        return decoded.map { result ->
            val p = result.payload
            backupRestoreDao.replaceAll(
                cycleDao = cycleDao,
                dailyLogDao = dailyLogDao,
                profileDao = profileDao,
                cycles = p.cycles.map { CycleEntity.fromDomain(it) },
                logs = p.dailyLogs.map { DailyLogEntity.fromDomain(it) },
                profile = ContextProfileEntity.fromDomain(p.profile)
            )
            preferences.recordBackupResult(System.currentTimeMillis(), "Restored (${p.cycles.size} cycles)")
            "Restored ${p.cycles.size} cycles & ${p.dailyLogs.size} logs (checksum verified)"
        }
    }

    suspend fun requestDriveAuth(): DriveAuthState = driveClient.requestDriveToken()

    suspend fun backupNowToDrive(accessToken: String): Result<String> {
        val md = compileCurrentBackupMarkdown()
        return driveClient.uploadMarkdownJournal(accessToken, md).onSuccess {
            preferences.updateDriveConfig(true, "Linked Google Account", preferences.settingsFlow.first().driveWifiOnly)
            preferences.recordBackupResult(System.currentTimeMillis(), "Synced to Drive")
        }.onFailure { err ->
            preferences.recordBackupResult(0L, "Drive error: ${err.message}")
        }
    }

    suspend fun restoreFromDrive(accessToken: String): Result<String> {
        val dl = driveClient.downloadMarkdownJournal(accessToken)
        return dl.fold(
            onSuccess = { md -> restoreFromMarkdown(md) },
            onFailure = { err -> Result.failure(err) }
        )
    }

    suspend fun updateDrivePreferences(enabled: Boolean, email: String, wifiOnly: Boolean) {
        preferences.updateDriveConfig(enabled, email, wifiOnly)
    }

    fun compileDoctorBrief(snapshot: KalaDashboardSnapshot): String {
        return RedFlagSentinel.compileDoctorVisitBrief(
            cycles = snapshot.cycles,
            logs = snapshot.logs,
            profile = snapshot.profile,
            prediction = snapshot.prediction,
            alerts = snapshot.redFlags,
            todayEpochDay = snapshot.todayEpochDay
        )
    }

    private suspend fun onDataMutated() {
        val settings = preferences.settingsFlow.first()
        if (settings.driveBackupEnabled) {
            BackupSyncWorker.scheduleDebounced(context, settings.driveWifiOnly, immediate = false)
        }
        runCatching { LunarGlanceWidget().updateAll(context) }
    }
}
