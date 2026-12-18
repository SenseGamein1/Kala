package com.kala.lunar.domain.ai

import com.kala.lunar.domain.model.AiAssistantResponse
import com.kala.lunar.domain.model.AiProvider
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.LunarSnapshot
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HybridCompanionEngine @Inject constructor(
    private val cloudAiClient: CloudAiClient
) {
    suspend fun processInput(
        query: String,
        todayEpochDay: Long,
        prediction: CyclePrediction,
        cycles: List<CycleRecord>,
        todayLog: DailyLogRecord?,
        profile: ContextProfile,
        lunar: LunarSnapshot,
        cloudEnabled: Boolean,
        provider: AiProvider,
        apiKey: String,
        modelId: String
    ): AiAssistantResponse {
        if (cloudEnabled && apiKey.isNotBlank()) {
            val cloudResult = cloudAiClient.ask(
                provider = provider,
                apiKey = apiKey,
                modelId = modelId,
                query = query,
                todayEpochDay = todayEpochDay,
                prediction = prediction,
                cycles = cycles,
                profile = profile,
                lunar = lunar
            )
            if (cloudResult.isSuccess) {
                return cloudResult.getOrThrow()
            }
        }
        // Seamless silent fallback to 100% offline deterministic engine
        return LocalNlpParser.parseAndRespond(
            query = query,
            todayEpochDay = todayEpochDay,
            prediction = prediction,
            todayLog = todayLog,
            profile = profile,
            lunar = lunar
        )
    }
}
