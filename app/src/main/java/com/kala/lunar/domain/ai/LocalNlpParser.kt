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
        lunar: LunarSnapshot,
        cloudConnected: Boolean = false
    ): AiAssistantResponse {
        val text = query.trim()
        val lower = text.lowercase()

        // 1. Navigation / Open Feature intents
        val targetScreen = when {
            lower.contains("open calendar") || lower.contains("show calendar") -> "CALENDAR"
            lower.contains("open insight") || lower.contains("hormone graph") || lower.contains("hormone chart") -> "INSIGHTS"
            lower.contains("open lunar") || lower.contains("chandra kala") || lower.contains("tithi") -> "LUNAR"
            lower.contains("breath") || lower.contains("calm orb") -> "BREATHING"
            lower.contains("share") || lower.contains("export summary") || lower.contains("pdf") -> "SHARE"
            lower.contains("doctor brief") || lower.contains("doctor visit") -> "DOCTOR_BRIEF"
            lower.contains("open logger") || lower.contains("full log") -> "LOGGER"
            lower.contains("profile") || lower.contains("context") && lower.contains("edit") -> "PROFILE"
            lower.contains("ai setup") || lower.contains("api key") -> "AI_SETUP"
            else -> null
        }
        if (targetScreen != null && (lower.startsWith("open ") || lower.startsWith("show ") || lower.startsWith("go to "))) {
            return AiAssistantResponse(
                replyText = "Opening $targetScreen for you—tap Confirm below.",
                proposedActions = listOf(
                    AiProposedAction(
                        actionType = ProposedActionType.OPEN_SCREEN,
                        targetEpochDay = todayEpochDay,
                        targetScreen = targetScreen,
                        summaryLabel = "Open ${targetScreen.lowercase().replace('_', ' ')}"
                    )
                ),
                sourceLabel = "Local Intelligence"
            )
        }

        // 1b. Future/Past Date Time-Travel intent ("what about +7 days?", "jump to 5 days ago", "show tomorrow")
        val futureDaysMatch = Regex("""(?:in\s*\+?|\+)(\d{1,2})\s*days?""").find(lower)
        val pastDaysMatch = Regex("""(\d{1,2})\s*days?\s*ago""").find(lower)
        val jumpOffset: Long? = when {
            lower.contains("tomorrow") && !lower.contains("cramp") && !lower.contains("started") -> 1L
            futureDaysMatch != null -> futureDaysMatch.groupValues[1].toLongOrNull()?.coerceIn(1, 60)
            pastDaysMatch != null -> -(pastDaysMatch.groupValues[1].toLongOrNull()?.coerceIn(1, 60) ?: 0L)
            else -> null
        }
        if (jumpOffset != null && listOf("feel", "will", "like", "what", "jump", "show", "preview", "how", "plan").any { lower.contains(it) }) {
            val targetDay = todayEpochDay + jumpOffset
            val preview = CareKnowledgeEngine.buildFuturePreview(targetDay, prediction, profile, lunar)
            val dateLabel = java.time.LocalDate.ofEpochDay(targetDay).format(java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d"))
            return AiAssistantResponse(
                replyText = "Estimated for $dateLabel (Day ${preview.estimatedCycleDay}, ${preview.estimatedPhase.title}): ${preview.feeling.headline}. ${preview.feeling.emotionalBandwidth}",
                proposedActions = listOf(
                    AiProposedAction(
                        actionType = ProposedActionType.SET_HOME_DATE,
                        targetEpochDay = targetDay,
                        jumpToEpochDay = targetDay,
                        summaryLabel = "Jump Home timeline to $dateLabel"
                    )
                ),
                sourceLabel = "Local Intelligence"
            )
        }

        // 2. Context Profile Update intents (e.g., "update profile: she is 20 preparing for NEET", "switch to long distance")
        val isProfileUpdate = listOf(
            "update profile", "her profile", "studying for", "preparing for",
            "switch to long", "switch to in person", "switch to nearby",
            "she is ", "she's ", "she loves ", "she hates ", "her age is"
        ).any { lower.contains(it) } && !lower.contains("cramp") && !lower.contains("bleed") && !lower.contains("clot")

        if (isProfileUpdate) {
            val updated = ContextProfileAnalyzer.analyzeLocally(text, profile)
            return AiAssistantResponse(
                replyText = "I analyzed that context (${updated.aiContextSummary}). Tap Confirm to update her Rhythm & World profile and recalibrate forecasts.",
                proposedActions = listOf(
                    AiProposedAction(
                        actionType = ProposedActionType.UPDATE_CONTEXT_PROFILE,
                        targetEpochDay = todayEpochDay,
                        updatedProfile = updated,
                        summaryLabel = "Update profile: Age ${updated.exactAge}, ${updated.lifestyleNotes.take(40)}"
                    )
                ),
                sourceLabel = "Local Intelligence"
            )
        }

        // 3. Prediction / Cycle Adjustment intents
        val shiftMatch = Regex("""(?:push|delay|shift|extend)\s+(?:prediction|cycle|period)?\s*(?:by\s*)?(\d+)\s*days?""").find(lower)
        val baselineMatch = Regex("""baseline\s*(?:cycle)?\s*(?:to|is|=)?\s*(\d{2})\s*days?""").find(lower)
        val markSkipped = lower.contains("mark") && lower.contains("skip")
        if (shiftMatch != null || baselineMatch != null || markSkipped) {
            val shiftDays = shiftMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 14)
            val newBase = baselineMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(21, 45)
            val descParts = mutableListOf<String>()
            if (shiftDays != null) descParts += "Apply stress adjustment (+${shiftDays}d upper window)"
            if (newBase != null) descParts += "Set baseline cycle to ${newBase}d"
            if (markSkipped) descParts += "Mark current cycle as intentional skipped"
            return AiAssistantResponse(
                replyText = "Got it—ready to update the cycle model (${descParts.joinToString(", ")}). Tap Confirm below.",
                proposedActions = listOf(
                    AiProposedAction(
                        actionType = ProposedActionType.ADJUST_PREDICTION,
                        targetEpochDay = todayEpochDay,
                        predictionShiftDays = shiftDays,
                        newBaselineLength = newBase,
                        markCycleSkipped = markSkipped,
                        summaryLabel = descParts.joinToString(" • ")
                    )
                ),
                sourceLabel = "Local Intelligence"
            )
        }

        // 4. Tips, Facts & Advice Q&A
        val isAdviceOrFact = listOf(
            "what should i do", "special thing", "how is she", "how she feeling",
            "idea", "tonight", "comfort her", "what can i do", "suggest", "help her",
            "tip", "fact", "why", "explain", "normal", "food", "eat", "drink"
        ).any { lower.contains(it) } && !lower.contains("started") && !lower.contains("ended") && !lower.contains("clot") && !lower.contains("had ")

        if (isAdviceOrFact) {
            val forecast = CareKnowledgeEngine.buildFeelingForecast(prediction, todayLog, profile)
            val actions = CareKnowledgeEngine.buildThoughtfulActions(prediction, todayLog, profile, lunar)
            val wisdom = CareKnowledgeEngine.buildDailyWisdomFallback(prediction, profile, lunar, todayEpochDay)
            val reply = buildString {
                append("**Day ${prediction.currentCycleDay}** (${prediction.activePhase.title}) • ${lunar.tithiName}\n\n")
                append("• **Right now:** ${forecast.headline}. ${forecast.emotionalBandwidth}\n")
                actions.take(2).forEach { a -> append("• **${a.title}:** ${a.description}\n") }
                append("• **Science note:** ${wisdom.cycleFact}")
                if (!cloudConnected) {
                    append("\n\n_Connect a Gemini or OpenAI API key in Vault → AI Engine for full open-ended answers._")
                }
            }.trim()

            return AiAssistantResponse(
                replyText = reply,
                proposedActions = emptyList(),
                sourceLabel = "Local Intelligence"
            )
        }

        // 5. Target day & Bleeding / Bleed-End / Symptom parsing
        val mentionsYesterday = lower.contains("yesterday")
        val mentionsTodayOrTonight = lower.contains("today") || lower.contains("tonight") || lower.contains("now") || lower.contains("this evening")

        val bleedEnded = listOf(
            "bleeding ended", "period ended", "period stopped", "bleeding stopped", "flow ended", "period finished"
        ).any { lower.contains(it) }

        val bleedingStarted = !bleedEnded && listOf(
            "bleeding actually started", "bleeding started", "period started",
            "flow started", "got her period", "got my period", "day 1", "day one", "full flow"
        ).any { lower.contains(it) }

        val preBleedOnly = !bleedingStarted && !bleedEnded && (
            lower.contains("pre-bleed") ||
                lower.contains("spotting only") ||
                lower.contains("just spotting") ||
                lower.contains("not full flow") ||
                (lower.contains("cramps") && !lower.contains("bleed") && !lower.contains("flow") && !lower.contains("period started"))
            )

        val targetDay = when {
            bleedingStarted && mentionsTodayOrTonight -> todayEpochDay
            mentionsYesterday && !bleedingStarted -> todayEpochDay - 1
            else -> todayEpochDay
        }

        val parsedFlow: FlowIntensity? = when {
            bleedEnded -> FlowIntensity.NONE
            lower.contains("heavy") -> FlowIntensity.HEAVY
            lower.contains("medium") || bleedingStarted -> FlowIntensity.MEDIUM
            lower.contains("light") -> FlowIntensity.LIGHT
            lower.contains("spotting") || preBleedOnly -> FlowIntensity.SPOTTING
            else -> null
        }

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

        val crampIntensity: Int? = when {
            lower.contains("severe cramp") || lower.contains("bad cramp") || lower.contains("terrible cramp") -> 8
            lower.contains("moderate cramp") -> 5
            lower.contains("mild cramp") || lower.contains("slight cramp") -> 3
            lower.contains("cramp") -> 5
            else -> null
        }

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

        val sleepMatch = Regex("""(\d+(?:\.\d+)?)\s*(?:hrs?|hours?)\s*(?:of\s*)?sleep|slept\s*(\d+(?:\.\d+)?)""").find(lower)
        val sleepHours = (sleepMatch?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
            ?: sleepMatch?.groupValues?.getOrNull(2)?.takeIf { it.isNotBlank() })
            ?.toFloatOrNull()?.coerceIn(2f, 14f)

        val waterMatch = Regex("""(\d{1,2})\s*(?:cups?|glasses?)\s*(?:of\s*)?water|drank\s*(\d{1,2})\s*(?:cups?|glasses?)""").find(lower)
        val hydrationCups = (waterMatch?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
            ?: waterMatch?.groupValues?.getOrNull(2)?.takeIf { it.isNotBlank() })
            ?.toIntOrNull()?.coerceIn(0, 20)

        val moods = mutableListOf<String>()
        if (lower.contains("irritable") || lower.contains("moody")) moods += "Sensitive"
        if (lower.contains("anxious") || lower.contains("worried")) moods += "Anxious"
        if (lower.contains("sad") || lower.contains("tearful") || lower.contains("low")) moods += "Tender"
        if (lower.contains("calm") || lower.contains("peaceful")) moods += "Calm"
        if (lower.contains("happy") || lower.contains("upbeat")) moods += "Warm"

        val hasAnySignal = bleedEnded || bleedingStarted || preBleedOnly || parsedFlow != null ||
            clotCount != null || crampIntensity != null || energyLevel != null ||
            stressLevel != null || sleepHours != null || hydrationCups != null || moods.isNotEmpty()

        if (!hasAnySignal) {
            val hint = if (cloudConnected) {
                "I can help log symptoms, mark **Day 1** or **bleed end**, shift predictions, jump Home to any date, or update her Rhythm Profile. Try phrasing your question or symptom update again!"
            } else {
                "I can log symptoms (**\"cramps yesterday, bleeding started tonight\"**), shift predictions, jump Home to any date, or answer cycle questions offline. Connect a Gemini or OpenAI API key in **Vault → AI Engine** for full open-ended conversations."
            }
            return AiAssistantResponse(
                replyText = hint,
                proposedActions = emptyList(),
                sourceLabel = "Local Intelligence"
            )
        }

        val actionType = when {
            bleedEnded -> ProposedActionType.LOG_BLEED_END
            bleedingStarted -> ProposedActionType.LOG_DAY_ONE_AND_SYMPTOMS
            preBleedOnly -> ProposedActionType.LOG_PRE_BLEED_CRAMPS
            else -> ProposedActionType.LOG_SYMPTOMS_ONLY
        }

        val dayLabel = if (targetDay == todayEpochDay) "today" else "yesterday"
        val summaryParts = mutableListOf<String>()
        if (bleedEnded) summaryParts += "Mark bleed ended ($dayLabel)"
        if (bleedingStarted) summaryParts += "Mark Day 1 ($dayLabel)"
        if (preBleedOnly) summaryParts += "Log pre-bleed cramps/spotting (keep Day 1 unchanged)"
        parsedFlow?.takeIf { !bleedingStarted && !bleedEnded }?.let { summaryParts += "Flow: ${it.label}" }
        crampIntensity?.let { summaryParts += "Cramps: $it/10" }
        if (clotCount != null && clotSize != null) summaryParts += "$clotCount ${clotSize.label.lowercase()} clot(s)"
        energyLevel?.let { summaryParts += "Energy: $it/5" }
        stressLevel?.let { summaryParts += "Stress: $it/5" }
        sleepHours?.let { summaryParts += "Sleep: ${String.format("%.1f", it)}h" }
        hydrationCups?.let { summaryParts += "Water: $it cups" }
        if (moods.isNotEmpty()) summaryParts += "Mood: ${moods.joinToString()}"

        val replyText = when (actionType) {
            ProposedActionType.LOG_BLEED_END ->
                "Got it — recording that bleeding ended $dayLabel so average bleed duration updates accurately."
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

        val actions = mutableListOf<AiProposedAction>()
        if (bleedingStarted && mentionsYesterday && crampIntensity != null) {
            actions += AiProposedAction(
                actionType = ProposedActionType.LOG_PRE_BLEED_CRAMPS,
                targetEpochDay = todayEpochDay - 1,
                preBleedSpottingOnly = true,
                crampIntensity = crampIntensity,
                notesToAppend = "Pre-bleed cramps before Day 1",
                summaryLabel = "Log pre-bleed cramps yesterday (Day 1 stays today)"
            )
        }
        actions += AiProposedAction(
            actionType = actionType,
            targetEpochDay = targetDay,
            markDayOne = bleedingStarted,
            markBleedEnd = bleedEnded,
            preBleedSpottingOnly = preBleedOnly,
            flow = parsedFlow,
            clotSize = clotSize,
            clotCount = clotCount,
            crampIntensity = if (bleedingStarted && mentionsYesterday) null else crampIntensity,
            moodTags = moods,
            energyLevel = energyLevel,
            stressLevel = stressLevel,
            sleepHours = sleepHours,
            hydrationCups = hydrationCups,
            notesToAppend = text,
            autoLodgeEligible = actionType == ProposedActionType.LOG_SYMPTOMS_ONLY,
            summaryLabel = summaryParts.joinToString(" • ")
        )

        return AiAssistantResponse(
            replyText = replyText,
            proposedActions = actions,
            sourceLabel = "Local Intelligence"
        )
    }
}
