package com.kala.lunar.domain.ai

import com.kala.lunar.domain.model.AiAssistantResponse
import com.kala.lunar.domain.model.AiChatTurn
import com.kala.lunar.domain.model.AiProvider
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.CycleVariabilitySummary
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.DailyWisdomBundle
import com.kala.lunar.domain.model.LunarSnapshot
import com.kala.lunar.domain.model.ShareSummaryAnalysis
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HybridCompanionEngine @Inject constructor(
    private val cloudAiClient: CloudAiClient
) {
    suspend fun processInput(
        query: String,
        history: List<AiChatTurn>,
        todayEpochDay: Long,
        prediction: CyclePrediction,
        cycles: List<CycleRecord>,
        todayLog: DailyLogRecord?,
        profile: ContextProfile,
        lunar: LunarSnapshot,
        cloudEnabled: Boolean,
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        customBaseUrl: String
    ): AiAssistantResponse {
        val cloudConfigured = cloudEnabled && apiKey.isNotBlank()
        var cloudFailureNote: String? = null
        if (cloudConfigured) {
            val cloudResult = cloudAiClient.ask(
                provider = provider,
                apiKey = apiKey,
                modelId = modelId,
                customBaseUrl = customBaseUrl,
                query = query,
                history = history,
                todayEpochDay = todayEpochDay,
                prediction = prediction,
                cycles = cycles,
                todayLog = todayLog,
                profile = profile,
                lunar = lunar
            )
            if (cloudResult.isSuccess) {
                return cloudResult.getOrThrow()
            } else {
                cloudFailureNote = cloudResult.exceptionOrNull()?.message?.take(140)
            }
        }
        val local = LocalNlpParser.parseAndRespond(
            query = query,
            todayEpochDay = todayEpochDay,
            prediction = prediction,
            todayLog = todayLog,
            profile = profile,
            lunar = lunar,
            cloudConnected = cloudConfigured
        )
        return if (cloudFailureNote != null) {
            local.copy(
                replyText = "${local.replyText}\n\n_Note: Cloud AI couldn't respond just now ($cloudFailureNote), so Kalā answered locally._",
                sourceLabel = "Local Backup • Cloud Issue"
            )
        } else {
            local
        }
    }

    suspend fun analyzeContext(
        rawText: String,
        baseProfile: ContextProfile,
        cloudEnabled: Boolean,
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        customBaseUrl: String
    ): ContextProfile {
        return if (cloudEnabled && apiKey.isNotBlank()) {
            cloudAiClient.analyzeContextProfile(provider, apiKey, modelId, customBaseUrl, rawText, baseProfile)
        } else {
            ContextProfileAnalyzer.analyzeLocally(rawText, baseProfile)
        }
    }

    suspend fun generateDailyWisdom(
        todayEpochDay: Long,
        prediction: CyclePrediction,
        profile: ContextProfile,
        lunar: LunarSnapshot,
        cloudEnabled: Boolean,
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        customBaseUrl: String
    ): DailyWisdomBundle {
        return if (cloudEnabled && apiKey.isNotBlank()) {
            cloudAiClient.generateDailyWisdom(provider, apiKey, modelId, customBaseUrl, todayEpochDay, prediction, profile, lunar)
        } else {
            CareKnowledgeEngine.buildDailyWisdomFallback(prediction, profile, lunar, todayEpochDay)
        }
    }

    suspend fun generateShareAnalysis(
        cycles: List<CycleRecord>,
        variability: CycleVariabilitySummary,
        prediction: CyclePrediction,
        profile: ContextProfile,
        todayEpochDay: Long,
        cloudEnabled: Boolean,
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        customBaseUrl: String
    ): ShareSummaryAnalysis {
        return if (cloudEnabled && apiKey.isNotBlank()) {
            cloudAiClient.generateShareSummaryAnalysis(
                provider, apiKey, modelId, customBaseUrl, cycles, variability, prediction, profile, todayEpochDay
            )
        } else {
            CareKnowledgeEngine.buildLocalShareAnalysis(cycles, variability, prediction, profile, todayEpochDay)
        }
    }
}
