package com.kala.lunar.domain.ai

import com.kala.lunar.domain.model.AiAssistantResponse
import com.kala.lunar.domain.model.AiProposedAction
import com.kala.lunar.domain.model.ClotSize
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.FlowIntensity
import com.kala.lunar.domain.model.LunarSnapshot
import com.kala.lunar.domain.model.ProposedActionType

object LocalNlpParser {

    fun parseAndRespond(
        query: String,
        todayEpochDay: Long,
        prediction: CyclePrediction,
        todayLog: DailyLogRecord?,
        profile: ContextProfile,
        lunar: LunarSnapshot
    ): AiAssistantResponse {
        val text = query.trim()
        val lower = text.lowercase()

        // 1. Check if this is an advice / "what should I do" question
        val isAdviceQuestion = listOf(
            "what should i do", "special thing", "how is she", "how she feeling",
            "idea", "tonight", "comfort her", "what can i do", "suggest", "help her"
        ).any { lower.contains(it) } && !lower.contains("started") && !lower.contains("clot") && !lower.contains("had ")

        if (isAdviceQuestion) {
            val forecast = CareKnowledgeEngine.buildFeelingForecast(prediction, todayLog, profile)
            val actions = CareKnowledgeEngine.buildThoughtfulActions(prediction, todayLog, profile, lunar)
            val reply = buildString {
                append("Right now it's Day ${prediction.currentCycleDay} (${prediction.activePhase.title}) under ${lunar.tithiName}. ")
                append("${forecast.headline}. ")
                val topTwo = actions.take(2)
                if (topTwo.isNotEmpty()) {
                    append("\n\nBest things tonight:\n")
                    topTwo.forEach { a -> append("• ${a.title}: ${a.description}\n") }
                }
                append("\nPreferred comfort: ${profile.comfortFoodsAndDrinks}.")
            }.trim()

            return AiAssistantResponse(
                replyText = reply,
                proposedAction = null,
                sourceLabel = "Local Intelligence"
            )
        }

        // 2. Determine target day
        val mentionsYesterday = lower.contains("yesterday")
        val mentionsTodayOrTonight = lower.contains("today") || lower.contains("tonight") || lower.contains("now") || lower.contains("this evening")

        // Detect Day 1 vs pre-bleed distinction
        val bleedingStarted = listOf(
            "bleeding actually started", "bleeding started", "period started",
            "flow started", "got her period", "got my period", "day 1", "day one", "full flow"
        ).any { lower.contains(it) }

        val preBleedOnly = !bleedingStarted && (
            lower.contains("pre-bleed") ||
                lower.contains("spotting only") ||
                lower.contains("just spotting") ||
                lower.contains("not full flow") ||
                (lower.contains("cramps") && !lower.contains("bleed") && !lower.contains("flow") && !lower.contains("period started"))
            )

        // Target epoch day: if "cramps yesterday, bleeding started tonight" -> Day 1 is TODAY!
        val targetDay = when {
            bleedingStarted && mentionsTodayOrTonight -> todayEpochDay
            mentionsYesterday && !bleedingStarted -> todayEpochDay - 1
            else -> todayEpochDay
        }

        // Parse flow
        val parsedFlow: FlowIntensity? = when {
            lower.contains("heavy") -> FlowIntensity.HEAVY
            lower.contains("medium") || bleedingStarted -> FlowIntensity.MEDIUM
            lower.contains("light") -> FlowIntensity.LIGHT
            lower.contains("spotting") || preBleedOnly -> FlowIntensity.SPOTTING
            else -> null
        }

        // Parse clots (e.g. "2 small clots", "3 medium clots", "large clot")
        val clotMatch = Regex("""(\d+)\s*(small|medium|large)?\s*clots?""").find(lower)
        val clotCount = clotMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: if (lower.contains("clot")) 1 else null
        val clotSize: ClotSize? = when {
            lower.contains("large clot") || clotMatch?.groupValues?.getOrNull(2) == "large" -> ClotSize.LARGE
            lower.contains("medium clot") || clotMatch?.groupValues?.getOrNull(2) == "medium" -> ClotSize.MEDIUM
            lower.contains("small clot") || clotMatch?.groupValues?.getOrNull(2) == "small" -> ClotSize.SMALL
            clotCount != null -> ClotSize.SMALL
            else -> null
        }

        // Parse cramps
        val crampIntensity: Int? = when {
            lower.contains("severe cramp") || lower.contains("bad cramp") || lower.contains("terrible cramp") -> 8
            lower.contains("moderate cramp") -> 5
            lower.contains("mild cramp") || lower.contains("slight cramp") -> 3
            lower.contains("cramp") -> 5
            else -> null
        }

        // Parse energy & stress
        val energyLevel: Int? = when {
            lower.contains("exhausted") || lower.contains("no energy") || lower.contains("very tired") -> 1
            lower.contains("low energy") || lower.contains("tired") || lower.contains("fatigue") || lower.contains("weak") -> 2
            lower.contains("high energy") || lower.contains("energetic") -> 5
            lower.contains("good energy") -> 4
            else -> null
        }
        val stressLevel: Int? = when {
            lower.contains("very stressed") || lower.contains("overwhelmed") || lower.contains("exam stress") -> 5
            lower.contains("stressed") || lower.contains("anxious") || lower.contains("pressure") -> 4
            lower.contains("calm") || lower.contains("relaxed") -> 1
            else -> null
        }

        // Mood tags
        val moods = mutableListOf<String>()
        if (lower.contains("irritable") || lower.contains("moody")) moods += "Sensitive"
        if (lower.contains("anxious") || lower.contains("worried")) moods += "Anxious"
        if (lower.contains("sad") || lower.contains("tearful") || lower.contains("low")) moods += "Tender"
        if (lower.contains("calm") || lower.contains("peaceful")) moods += "Calm"
        if (lower.contains("happy") || lower.contains("upbeat")) moods += "Warm"

        val hasAnySignal = bleedingStarted || preBleedOnly || parsedFlow != null ||
            clotCount != null || crampIntensity != null || energyLevel != null ||
            stressLevel != null || moods.isNotEmpty()

        if (!hasAnySignal) {
            return AiAssistantResponse(
                replyText = "I heard: \"$text\". You can mention symptoms like cramps, spotting, 'bleeding started tonight', clots, energy, or ask 'What special thing should I do tonight?' for tailored ideas.",
                proposedAction = null,
                sourceLabel = "Local Intelligence"
            )
        }

        val actionType = when {
            bleedingStarted -> ProposedActionType.LOG_DAY_ONE_AND_SYMPTOMS
            preBleedOnly -> ProposedActionType.LOG_PRE_BLEED_CRAMPS
            else -> ProposedActionType.LOG_SYMPTOMS_ONLY
        }

        val dayLabel = if (targetDay == todayEpochDay) "today" else "yesterday"
        val summaryParts = mutableListOf<String>()
        if (bleedingStarted) summaryParts += "Mark Day 1 ($dayLabel)"
        if (preBleedOnly) summaryParts += "Log pre-bleed cramps/spotting (keep Day 1 unchanged)"
        parsedFlow?.takeIf { !bleedingStarted }?.let { summaryParts += "Flow: ${it.label}" }
        crampIntensity?.let { summaryParts += "Cramps: $it/10" }
        if (clotCount != null && clotSize != null) summaryParts += "$clotCount ${clotSize.label.lowercase()} clot(s)"
        energyLevel?.let { summaryParts += "Energy: $it/5" }
        stressLevel?.let { summaryParts += "Stress: $it/5" }
        if (moods.isNotEmpty()) summaryParts += "Mood: ${moods.joinToString()}"

        val summaryLabel = summaryParts.joinToString(" • ")

        val replyText = when (actionType) {
            ProposedActionType.LOG_DAY_ONE_AND_SYMPTOMS -> buildString {
                if (mentionsYesterday && lower.contains("cramp")) {
                    append("Got it — separating yesterday's pre-bleed cramps from true Day 1 today so predictions stay accurate. ")
                } else {
                    append("Got it — marking today as Day 1 and logging the symptoms. ")
                }
                append("Tap Confirm below to update the cycle and refresh forecasts.")
            }
            ProposedActionType.LOG_PRE_BLEED_CRAMPS ->
                "Logged as pre-bleed symptoms without shifting Day 1 yet. Tap Confirm to save for $dayLabel."
            else ->
                "Ready to log those updates for $dayLabel and check wellness guidance. Tap Confirm below to save."
        }

        return AiAssistantResponse(
            replyText = replyText,
            proposedAction = AiProposedAction(
                actionType = actionType,
                targetEpochDay = targetDay,
                markDayOne = bleedingStarted,
                preBleedSpottingOnly = preBleedOnly,
                flow = parsedFlow,
                clotSize = clotSize,
                clotCount = clotCount,
                crampIntensity = crampIntensity,
                moodTags = moods,
                energyLevel = energyLevel,
                stressLevel = stressLevel,
                notesToAppend = text,
                summaryLabel = summaryLabel
            ),
            sourceLabel = "Local Intelligence"
        )
    }
}
