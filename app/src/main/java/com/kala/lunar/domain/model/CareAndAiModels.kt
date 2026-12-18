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
    ADVICE_ONLY
}

@Immutable
data class AiAssistantResponse(
    val replyText: String,
    val proposedAction: AiProposedAction? = null,
    val sourceLabel: String = "Local Intelligence"
)

@Immutable
data class AiChatTurn(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val sourceLabel: String = "",
    val proposedAction: AiProposedAction? = null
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
enum class AiProvider(val displayName: String, val defaultModel: String) {
    GEMINI("Google AI Studio (Gemini)", "gemini-2.5-flash"),
    OPENROUTER("OpenRouter", "google/gemini-2.0-flash-exp:free")
}
