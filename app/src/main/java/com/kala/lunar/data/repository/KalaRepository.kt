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
import com.kala.lunar.data.preferences.AppIconStyle
import com.kala.lunar.data.preferences.AppThemeMode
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
import com.kala.lunar.domain.model.AiChatTurn
import com.kala.lunar.domain.model.AiConnectionTestResult
import com.kala.lunar.domain.model.AiProposedAction
import com.kala.lunar.domain.model.AiProvider
import com.kala.lunar.domain.model.ChandraKalaInsight
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.CycleVariabilitySummary
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.DailyWisdomBundle
import com.kala.lunar.domain.model.FeelingForecast
import com.kala.lunar.domain.model.FlowIntensity
import com.kala.lunar.domain.model.HormonePoint
import com.kala.lunar.domain.model.KalaBackupPayload
import com.kala.lunar.domain.model.LunarSnapshot
import com.kala.lunar.domain.model.PhaseSymptomPattern
import com.kala.lunar.domain.model.ProposedActionType
import com.kala.lunar.domain.model.RedFlagAlert
import com.kala.lunar.domain.model.ShareSummaryAnalysis
import com.kala.lunar.domain.model.ThoughtfulAction
import com.kala.lunar.widget.LunarGlanceWidget
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
data class CalendarMonthData(
    val yearMonthKey: Int,
    val title: String,
    val monthSummary: String,
    val firstDayOffset: Int,
    val epochDays: LongArray,
    val dayNumbers: IntArray,
    val phaseFractions: FloatArray,
    val menstrualActualFlags: BooleanArray,
    val menstrualPredictedFlags: BooleanArray,
    val fertileFlags: BooleanArray,
    val noteFlags: ByteArray // 0 = none, 1 = note/symptom, 2 = clot, 3 = pre-bleed spotting/cramps
)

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
    val phasePatterns: List<PhaseSymptomPattern>,
    val hydrationGoalCups: Int,
    val hydrationGoalMl: Int,
    val hormoneCurve: List<HormonePoint>,
    val calendarMonths: List<CalendarMonthData>,
    val dailyWisdom: DailyWisdomBundle,
    val shareAnalysis: ShareSummaryAnalysis,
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
        val phasePatterns = AdaptiveCyclePredictor.summarizePhasePatterns(cycles, logs, prediction)
        val hydrationGoalMl = AdaptiveCyclePredictor.recommendedHydrationMl(profile.weightKg)
        val hydrationGoalCups = AdaptiveCyclePredictor.recommendedHydrationCups(profile.weightKg)
        val hormoneCurve = HormoneCurveEngine.generateCurve(
            cycleLength = prediction.expectedCycleLength,
            bleedLength = prediction.expectedBleedLength
        )

        val calendarMonths = precomputeCalendarMonths(
            todayEpochDay = today,
            profile = profile,
            cycles = cycles,
            logsByDay = logsByDay,
            prediction = prediction
        )

        val dailyWisdom = settings.cachedWisdom?.takeIf { it.generatedEpochDay == today }
            ?: CareKnowledgeEngine.buildDailyWisdomFallback(prediction, profile, lunar, today)

        val localShare = CareKnowledgeEngine.buildLocalShareAnalysis(cycles, variability, prediction, profile, today)
        val shareAnalysis = settings.cachedShareAnalysis?.takeIf { it.isAiGenerated && it.cycleRows.size == localShare.cycleRows.size }
            ?.copy(cycleRows = localShare.cycleRows, dateRangeSubtitle = localShare.dateRangeSubtitle)
            ?: localShare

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
            phasePatterns = phasePatterns,
            hydrationGoalCups = hydrationGoalCups,
            hydrationGoalMl = hydrationGoalMl,
            hormoneCurve = hormoneCurve,
            calendarMonths = calendarMonths,
            dailyWisdom = dailyWisdom,
            shareAnalysis = shareAnalysis,
            settings = settings
        )
    }.flowOn(Dispatchers.Default)

    private fun precomputeCalendarMonths(
        todayEpochDay: Long,
        profile: ContextProfile,
        cycles: List<CycleRecord>,
        logsByDay: Map<Long, DailyLogRecord>,
        prediction: CyclePrediction
    ): List<CalendarMonthData> {
        val actualMenstrualDays = HashSet<Long>()
        val predictedMenstrualDays = HashSet<Long>()
        val fertileDays = HashSet<Long>()
        val bleedLen = prediction.expectedBleedLength.coerceIn(2, 9)
        val expectedLen = prediction.expectedCycleLength.coerceIn(21, 45)
        val sortedCycles = cycles.sortedBy { it.startEpochDay }

        // 1. Mark ALL recorded past/current cycles (solid crimson ribbon + fertile halo inside each cycle!)
        for (i in sortedCycles.indices) {
            val cycle = sortedCycles[i]
            val end = cycle.bleedEndEpochDay ?: (cycle.startEpochDay + bleedLen - 1)
            for (d in cycle.startEpochDay..end) actualMenstrualDays.add(d)

            val nextStart = sortedCycles.getOrNull(i + 1)?.startEpochDay
            val span = if (nextStart != null && (nextStart - cycle.startEpochDay) in 20..50) {
                (nextStart - cycle.startEpochDay).toInt()
            } else expectedLen
            val ovDay = cycle.startEpochDay + (span - 14).coerceIn(bleedLen + 3, span - 7)
            for (d in (ovDay - 4)..(ovDay + 1)) fertileDays.add(d)
        }

        // 2. Keep EVERY actual logged non-spotting bleed day remembered across all months
        logsByDay.values.forEach { log ->
            if (!log.isPreBleedSpotting &&
                (log.flow == FlowIntensity.LIGHT || log.flow == FlowIntensity.MEDIUM || log.flow == FlowIntensity.HEAVY)
            ) {
                actualMenstrualDays.add(log.epochDay)
            }
        }

        // 3. Project future predicted period ribbons & fertile windows across the next 6 cycles!
        var nextPredStart = prediction.predictedNextStartEpochDay
        for (step in 0 until 6) {
            for (d in nextPredStart until (nextPredStart + bleedLen)) {
                if (d !in actualMenstrualDays) predictedMenstrualDays.add(d)
            }
            val ovDay = nextPredStart + (expectedLen - 14).coerceIn(bleedLen + 3, expectedLen - 7)
            for (d in (ovDay - 4)..(ovDay + 1)) fertileDays.add(d)
            nextPredStart += expectedLen
        }

        val currentYm = YearMonth.from(LocalDate.ofEpochDay(todayEpochDay))
        val fmt = DateTimeFormatter.ofPattern("MMMM yyyy")
        val shortFmt = DateTimeFormatter.ofPattern("MMM d")

        return (-9..5).map { offset ->
            val ym = currentYm.plusMonths(offset.toLong())
            val len = ym.lengthOfMonth()
            val epochDays = LongArray(len)
            val dayNumbers = IntArray(len)
            val phaseFractions = FloatArray(len)
            val menstrualActualFlags = BooleanArray(len)
            val menstrualPredictedFlags = BooleanArray(len)
            val fertileFlags = BooleanArray(len)
            val noteFlags = ByteArray(len)

            var actualCount = 0
            var predStartInMonth: Long? = null
            var predEndInMonth: Long? = null
            var loggedCount = 0

            for (i in 0 until len) {
                val dayNum = i + 1
                val eDay = ym.atDay(dayNum).toEpochDay()
                epochDays[i] = eDay
                dayNumbers[i] = dayNum
                phaseFractions[i] = MeeusLunarCalculator.calculateForDate(
                    epochDay = eDay,
                    longitudeDeg = profile.longitude,
                    timeZoneOffsetHours = profile.timeZoneOffsetHours
                ).phaseFraction.toFloat()
                val isActual = eDay in actualMenstrualDays
                val isPred = !isActual && eDay in predictedMenstrualDays
                menstrualActualFlags[i] = isActual
                menstrualPredictedFlags[i] = isPred
                fertileFlags[i] = eDay in fertileDays
                if (isActual) actualCount++
                if (isPred) {
                    if (predStartInMonth == null) predStartInMonth = eDay
                    predEndInMonth = eDay
                }
                val log = logsByDay[eDay]
                if (log != null) loggedCount++
                noteFlags[i] = when {
                    log != null && log.clotCount > 0 -> 2
                    log != null && log.isPreBleedSpotting -> 3
                    log != null && (log.crampIntensity > 0 || log.moodTags.isNotEmpty() || log.notes.isNotBlank()) -> 1
                    else -> 0
                }
            }

            val summary = buildString {
                if (actualCount > 0) append("$actualCount bleed day(s)")
                else if (predStartInMonth != null && predEndInMonth != null) {
                    append("Est. ${LocalDate.ofEpochDay(predStartInMonth).format(shortFmt)}–${LocalDate.ofEpochDay(predEndInMonth).dayOfMonth}")
                }
                if (loggedCount > 0) {
                    if (isNotEmpty()) append(" • ")
                    append("$loggedCount log(s)")
                }
            }

            CalendarMonthData(
                yearMonthKey = ym.year * 12 + ym.monthValue,
                title = ym.format(fmt),
                monthSummary = summary,
                firstDayOffset = ym.atDay(1).dayOfWeek.value - 1,
                epochDays = epochDays,
                dayNumbers = dayNumbers,
                phaseFractions = phaseFractions,
                menstrualActualFlags = menstrualActualFlags,
                menstrualPredictedFlags = menstrualPredictedFlags,
                fertileFlags = fertileFlags,
                noteFlags = noteFlags
            )
        }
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

    suspend fun getDailyLogOnce(epochDay: Long): DailyLogRecord? =
        dailyLogDao.getByDay(epochDay)?.toDomain()

    suspend fun restoreDailyLogSnapshot(epochDay: Long, previous: DailyLogRecord?) {
        if (previous == null) {
            dailyLogDao.deleteByDay(epochDay)
        } else {
            dailyLogDao.upsert(DailyLogEntity.fromDomain(previous))
        }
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

    suspend fun markBleedEnd(epochDay: Long) {
        val cycles = cycleDao.getAllOnce().map { it.toDomain() }.sortedBy { it.startEpochDay }
        val active = cycles.lastOrNull { it.startEpochDay <= epochDay } ?: return
        if ((epochDay - active.startEpochDay) in 0..12) {
            cycleDao.upsert(
                CycleEntity.fromDomain(
                    active.copy(
                        bleedEndEpochDay = epochDay,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            )
            onDataMutated()
        }
    }

    suspend fun deleteCycle(cycleId: Long) {
        cycleDao.deleteById(cycleId)
        onDataMutated()
    }

    suspend fun incrementTodayHydration() {
        val today = LocalDate.now().toEpochDay()
        val existing = dailyLogDao.getByDay(today)?.toDomain() ?: DailyLogRecord(epochDay = today)
        saveDailyLog(existing.copy(hydrationCups = (existing.hydrationCups + 1).coerceAtMost(20)))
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

    suspend fun askAssistant(
        query: String,
        history: List<AiChatTurn>,
        snapshot: KalaDashboardSnapshot
    ): AiAssistantResponse {
        val s = snapshot.settings
        val apiKey = when (s.aiProvider) {
            AiProvider.GEMINI -> s.geminiApiKey
            AiProvider.OPENAI -> s.openAiApiKey
            AiProvider.OPENROUTER -> s.openRouterApiKey
        }
        return hybridAi.processInput(
            query = query,
            history = history,
            todayEpochDay = snapshot.todayEpochDay,
            prediction = snapshot.prediction,
            cycles = snapshot.cycles,
            todayLog = snapshot.logsByDay[snapshot.todayEpochDay],
            profile = snapshot.profile,
            lunar = snapshot.lunarToday,
            cloudEnabled = s.cloudAiEnabled,
            provider = s.aiProvider,
            apiKey = apiKey,
            modelId = s.aiModelId,
            customBaseUrl = s.customAiBaseUrl
        )
    }

    suspend fun analyzeContextWithAi(rawText: String, baseProfile: ContextProfile): ContextProfile {
        val s = preferences.settingsFlow.first()
        val apiKey = when (s.aiProvider) {
            AiProvider.GEMINI -> s.geminiApiKey
            AiProvider.OPENAI -> s.openAiApiKey
            AiProvider.OPENROUTER -> s.openRouterApiKey
        }
        return hybridAi.analyzeContext(
            rawText = rawText,
            baseProfile = baseProfile,
            cloudEnabled = s.cloudAiEnabled,
            provider = s.aiProvider,
            apiKey = apiKey,
            modelId = s.aiModelId,
            customBaseUrl = s.customAiBaseUrl
        )
    }

    suspend fun refreshDailyWisdom(snapshot: KalaDashboardSnapshot): DailyWisdomBundle {
        val s = snapshot.settings
        val apiKey = when (s.aiProvider) {
            AiProvider.GEMINI -> s.geminiApiKey
            AiProvider.OPENAI -> s.openAiApiKey
            AiProvider.OPENROUTER -> s.openRouterApiKey
        }
        val bundle = hybridAi.generateDailyWisdom(
            todayEpochDay = snapshot.todayEpochDay,
            prediction = snapshot.prediction,
            profile = snapshot.profile,
            lunar = snapshot.lunarToday,
            cloudEnabled = s.cloudAiEnabled,
            provider = s.aiProvider,
            apiKey = apiKey,
            modelId = s.aiModelId,
            customBaseUrl = s.customAiBaseUrl
        )
        preferences.saveCachedWisdom(bundle)
        return bundle
    }

    suspend fun applyAiProposedActions(actions: List<AiProposedAction>) {
        actions.forEach { applyAiProposedAction(it) }
    }

    suspend fun applyAiProposedAction(action: AiProposedAction) {
        when (action.actionType) {
            ProposedActionType.UPDATE_CONTEXT_PROFILE -> {
                action.updatedProfile?.let { saveProfile(it) }
                return
            }
            ProposedActionType.ADJUST_PREDICTION -> {
                val profile = profileDao.getProfileOnce()?.toDomain() ?: ContextProfile()
                if (action.newBaselineLength != null) {
                    saveProfile(profile.copy(baselineCycleLength = action.newBaselineLength.coerceIn(21, 45)))
                }
                val cycles = cycleDao.getAllOnce().map { it.toDomain() }.sortedBy { it.startEpochDay }
                val active = cycles.lastOrNull()
                if (active != null) {
                    cycleDao.upsert(
                        CycleEntity.fromDomain(
                            active.copy(
                                stressAdjusted = active.stressAdjusted || (action.predictionShiftDays ?: 0) > 0,
                                isIntentionalSkipped = active.isIntentionalSkipped || action.markCycleSkipped,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    )
                    onDataMutated()
                }
                return
            }
            ProposedActionType.OPEN_SCREEN, ProposedActionType.SET_HOME_DATE, ProposedActionType.ADVICE_ONLY -> return
            else -> Unit
        }

        if (action.markDayOne) {
            markDayOne(action.targetEpochDay)
        } else if (action.markBleedEnd) {
            markBleedEnd(action.targetEpochDay)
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
            sleepHours = action.sleepHours ?: existing.sleepHours,
            hydrationCups = action.hydrationCups ?: existing.hydrationCups,
            isPreBleedSpotting = action.preBleedSpottingOnly || existing.isPreBleedSpotting,
            notes = mergedNotes,
            updatedAt = System.currentTimeMillis()
        )
        saveDailyLog(updated)
    }

    suspend fun fetchAvailableModels(
        provider: AiProvider,
        key: String,
        customBaseUrl: String = ""
    ): Result<List<String>> = cloudAiClient.fetchAvailableModels(provider, key, customBaseUrl)

    fun pickBestModel(provider: AiProvider, available: List<String>): String =
        cloudAiClient.selectBestModel(provider, available)

    suspend fun enhanceQuickGlanceWithAi(
        snapshot: KalaDashboardSnapshot,
        targetPrediction: CyclePrediction
    ): Result<Map<String, Pair<String, String>>> {
        val s = snapshot.settings
        val apiKey = when (s.aiProvider) {
            AiProvider.GEMINI -> s.geminiApiKey
            AiProvider.OPENAI -> s.openAiApiKey
            AiProvider.OPENROUTER -> s.openRouterApiKey
        }
        if (!s.cloudAiEnabled || apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Cloud AI not configured"))
        }
        return cloudAiClient.generateQuickGlanceInsights(
            provider = s.aiProvider,
            apiKey = apiKey,
            modelId = s.aiModelId,
            customBaseUrl = s.customAiBaseUrl,
            prediction = targetPrediction,
            profile = snapshot.profile,
            todayLog = snapshot.logsByDay[snapshot.todayEpochDay],
            lunar = snapshot.lunarToday
        )
    }

    suspend fun testCloudAiConnection(
        provider: AiProvider,
        key: String,
        modelId: String,
        customBaseUrl: String = ""
    ): Result<AiConnectionTestResult> {
        return cloudAiClient.testConnection(provider, key, modelId, customBaseUrl)
    }

    suspend fun generateAndCacheShareAnalysis(snapshot: KalaDashboardSnapshot): ShareSummaryAnalysis {
        val s = snapshot.settings
        val apiKey = when (s.aiProvider) {
            AiProvider.GEMINI -> s.geminiApiKey
            AiProvider.OPENAI -> s.openAiApiKey
            AiProvider.OPENROUTER -> s.openRouterApiKey
        }
        val analysis = hybridAi.generateShareAnalysis(
            cycles = snapshot.cycles,
            variability = snapshot.variability,
            prediction = snapshot.prediction,
            profile = snapshot.profile,
            todayEpochDay = snapshot.todayEpochDay,
            cloudEnabled = s.cloudAiEnabled,
            provider = s.aiProvider,
            apiKey = apiKey,
            modelId = s.aiModelId,
            customBaseUrl = s.customAiBaseUrl
        )
        preferences.saveCachedShareAnalysis(analysis)
        return analysis
    }

    suspend fun updateAiSettings(
        enabled: Boolean,
        provider: AiProvider,
        geminiKey: String,
        openAiKey: String,
        openRouterKey: String,
        modelId: String,
        customBaseUrl: String = ""
    ) {
        preferences.updateAiConfig(enabled, provider, geminiKey, openAiKey, openRouterKey, modelId, customBaseUrl)
    }

    suspend fun switchAppIconStyle(style: AppIconStyle) {
        preferences.setActiveIconStyle(style)
        discretionManager.switchLauncherIcon(style)
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        preferences.setThemeMode(mode)
    }

    suspend fun setAutoLodgeAiLogs(enabled: Boolean) {
        preferences.setAutoLodgeAiLogs(enabled)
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
