package com.kala.lunar.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
data class FeelingForecast(
    val headline: String,
    val physicalEnergy: String,
    val emotionalBandwidth: String,
    val cognitiveFocus: String
)

@Immutable
data class ThoughtfulAction(
    val title: String,
    val description: String,
    val category: String
)

@Immutable
data class RedFlagAlert(
    val id: String,
    val severity: AlertSeverity,
    val title: String,
    val summary: String,
    val nextStep: String
)

enum class AlertSeverity {
    GENTLE_NOTE,
    CHECK_IN
}

@Immutable
data class AiProposedAction(
    val actionType: ProposedActionType,
    val targetEpochDay: Long,
    val markDayOne: Boolean = false,
    val markBleedEnd: Boolean = false,
    val preBleedSpottingOnly: Boolean = false,
    val flow: FlowIntensity? = null,
    val clotSize: ClotSize? = null,
    val clotCount: Int? = null,
    val crampIntensity: Int? = null,
    val moodTags: List<String> = emptyList(),
    val energyLevel: Int? = null,
    val stressLevel: Int? = null,
    val sleepHours: Float? = null,
    val hydrationCups: Int? = null,
    val notesToAppend: String = "",
    val predictionShiftDays: Int? = null,
    val newBaselineLength: Int? = null,
    val markCycleSkipped: Boolean = false,
    val updatedProfile: ContextProfile? = null,
    val targetScreen: String? = null,
    val jumpToEpochDay: Long? = null,
    val autoLodgeEligible: Boolean = false,
    val summaryLabel: String
)

enum class ProposedActionType {
    LOG_DAY_ONE_AND_SYMPTOMS,
    LOG_BLEED_END,
    LOG_PRE_BLEED_CRAMPS,
    LOG_SYMPTOMS_ONLY,
    ADJUST_PREDICTION,
    UPDATE_CONTEXT_PROFILE,
    OPEN_SCREEN,
    SET_HOME_DATE,
    ADVICE_ONLY
}

@Immutable
data class AiConnectionTestResult(
    val message: String,
    val resolvedModelId: String,
    val autoSwitchedFrom: String? = null
)

@Immutable
data class TimelineDayForecast(
    val epochDay: Long,
    val cycleDay: Int,
    val phase: CyclePhase,
    val isPast: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean,
    val actualLog: DailyLogRecord?,
    val hormonePoint: HormonePoint,
    val lunar: LunarSnapshot,
    val feeling: FeelingForecast,
    val actions: List<ThoughtfulAction>,
    val doItems: List<String>,
    val avoidItems: List<String>,
    val contextCue: String
)

@Immutable
data class AiAssistantResponse(
    val replyText: String,
    val proposedActions: List<AiProposedAction> = emptyList(),
    val sourceLabel: String = "Local Intelligence"
) {
    val proposedAction: AiProposedAction? get() = proposedActions.firstOrNull()
}

@Immutable
data class AiChatTurn(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val sourceLabel: String = "",
    val proposedActions: List<AiProposedAction> = emptyList()
)

@Immutable
data class CheckInMessage(
    val toneLabel: String,
    val messageText: String
)

@Immutable
@Serializable
data class DailyWisdomBundle(
    val todayTip: String,
    val cycleFact: String,
    val lifeRhythmInsight: String,
    val checkInTone1: String = "Gentle Check-In",
    val checkInMsg1: String = "",
    val checkInTone2: String = "Care Reminder",
    val checkInMsg2: String = "",
    val checkInTone3: String = "Warm Note",
    val checkInMsg3: String = "",
    val sourceLabel: String = "Local Intelligence",
    val generatedEpochDay: Long = 0L
)

@Serializable
enum class AiProvider(val displayName: String, val defaultModel: String, val presetModels: List<String>) {
    GEMINI(
        displayName = "Google AI Studio (Gemini)",
        defaultModel = "gemini-3.5-flash-lite",
        presetModels = listOf(
            "gemini-3.5-flash-lite",
            "gemini-3.5-flash",
            "gemini-3.5-pro",
            "gemini-3-flash-preview"
        )
    ),
    OPENAI(
        displayName = "OpenAI (ChatGPT)",
        defaultModel = "gpt-6-luna",
        presetModels = listOf(
            "gpt-6-luna",
            "gpt-6.1-terra",
            "gpt-4o-mini"
        )
    ),
    OPENROUTER(
        displayName = "OpenRouter",
        defaultModel = "google/gemini-3.5-flash-lite",
        presetModels = listOf(
            "google/gemini-3.5-flash-lite",
            "openai/gpt-6-luna",
            "anthropic/claude-sonnet-4.5"
        )
    )
}
