package com.kala.lunar.domain.ai

import com.kala.lunar.domain.model.AppMode
import com.kala.lunar.domain.model.CompanionDistance
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePhase
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.FeelingForecast
import com.kala.lunar.domain.model.LunarSnapshot
import com.kala.lunar.domain.model.ThoughtfulAction

object CareKnowledgeEngine {

    fun buildFeelingForecast(
        prediction: CyclePrediction,
        todayLog: DailyLogRecord?,
        profile: ContextProfile
    ): FeelingForecast {
        val isCompanion = profile.mode == AppMode.COMPANION
        val subj = if (isCompanion) "She is" else "You may be"
        val poss = if (isCompanion) "Her" else "Your"

        val base = when (prediction.activePhase) {
            CyclePhase.MENSTRUAL -> FeelingForecast(
                headline = if (isCompanion) "Soft energy & physical tenderness today" else "Restorative inward tide today",
                physicalEnergy = "$subj likely feeling lower physical stamina, pelvic warmth or heaviness, and needing steady warmth.",
                emotionalBandwidth = "$poss emotional bandwidth prefers quiet reassurance over long problem-solving or high-energy chatter.",
                cognitiveFocus = "Short, gentle focus blocks work best; fatigue eases with hydration and warm nourishment."
            )
            CyclePhase.FOLLICULAR -> FeelingForecast(
                headline = if (isCompanion) "Rising clarity, lightness & curiosity" else "Fresh momentum & clear focus",
                physicalEnergy = "Physical energy is climbing smoothly—lighter morning fatigue and steadier stamina.",
                emotionalBandwidth = "More resilient, open, and hopeful; great window for lighthearted plans and encouragement.",
                cognitiveFocus = "Sharp memory and structured focus—great time for demanding study or deep work."
            )
            CyclePhase.OVULATORY -> FeelingForecast(
                headline = if (isCompanion) "Warm, expressive & high-vitality window" else "Peak social warmth & clarity",
                physicalEnergy = "Peak natural energy and warmth; active movement and longer days feel easier.",
                emotionalBandwidth = "High warmth and openness—meaningful conversation and shared laughter land deeply.",
                cognitiveFocus = "Strong verbal fluency and confidence; ideal for tough discussions or creative work."
            )
            CyclePhase.LUTEAL -> {
                val lateLuteal = prediction.daysUntilNextPeriod <= 5
                if (lateLuteal) {
                    FeelingForecast(
                        headline = if (isCompanion) "Sensitive pre-tide days — extra gentleness helps" else "Pre-tide sensitivity & grounding mode",
                        physicalEnergy = "Energy tapers gently; bloating, breast tenderness, or subtle pre-bleed fatigue can show up.",
                        emotionalBandwidth = "Smaller things can feel heavier—stress sensitivity peaks, so calm patience matters most.",
                        cognitiveFocus = "Focus may feel scattered under pressure; steady snacks and zero rushing keep calm."
                    )
                } else {
                    FeelingForecast(
                        headline = if (isCompanion) "Steady, grounded & inward-leaning" else "Calm, structured luteal steadiness",
                        physicalEnergy = "Moderate, steady energy—best supported by consistent meals and regular sleep.",
                        emotionalBandwidth = "Prefers predictability, calm tone, and cozy routine over sudden surprises.",
                        cognitiveFocus = "Detail-oriented focus is steady when paired with short breaks."
                    )
                }
            }
        }

        if (todayLog == null) return base

        val energyOverride = when {
            todayLog.crampIntensity >= 6 -> "Cramps logged at ${todayLog.crampIntensity}/10 today—prioritize heat, rest, and zero physical strain."
            todayLog.energyLevel <= 2 -> "Logged low energy (${todayLog.energyLevel}/5) today; light pacing and hydration are key."
            else -> base.physicalEnergy
        }
        val emotionOverride = if (todayLog.stressLevel >= 4) {
            "High stress (${todayLog.stressLevel}/5) logged today—protect calm boundaries and keep tone soft."
        } else base.emotionalBandwidth

        return base.copy(
            physicalEnergy = energyOverride,
            emotionalBandwidth = emotionOverride
        )
    }

    fun buildThoughtfulActions(
        prediction: CyclePrediction,
        todayLog: DailyLogRecord?,
        profile: ContextProfile,
        lunar: LunarSnapshot
    ): List<ThoughtfulAction> {
        val inPerson = profile.distance == CompanionDistance.IN_PERSON
        val isCompanion = profile.mode == AppMode.COMPANION
        val comfortItem = profile.comfortFoodsAndDrinks.split(",").firstOrNull()?.trim().orEmpty()
            .ifEmpty { "warm ginger tea" }
        val avoidItem = profile.thingsToAvoid.split(",").firstOrNull()?.trim().orEmpty()
            .ifEmpty { "extra pressure" }

        val actions = mutableListOf<ThoughtfulAction>()

        when (prediction.activePhase) {
            CyclePhase.MENSTRUAL -> {
                if (inPerson) {
                    actions += ThoughtfulAction(
                        title = "Warmth & Comfort Ritual",
                        description = if (isCompanion) "Bring $comfortItem and set up a warm heating pad without waiting to be asked." else "Brew $comfortItem and keep a warm heating pad over your lower abdomen.",
                        category = "Physical Care"
                    )
                    actions += ThoughtfulAction(
                        title = "Quiet Presence Window",
                        description = "Share 20 minutes of calm company—soft music or resting side-by-side with zero demands.",
                        category = "Emotional Ease"
                    )
                } else {
                    actions += ThoughtfulAction(
                        title = "Silent Co-Rest or Study Call",
                        description = if (isCompanion) "Offer a quiet video call where she doesn't have to carry conversation—just warm presence." else "Put on gentle ambient audio and take guilt-free screen breaks.",
                        category = "Long-Distance"
                    )
                    actions += ThoughtfulAction(
                        title = "Warmth Nudge + Care Delivery",
                        description = "Gentle reminder for warm water + heating pad, or surprise-order $comfortItem to her door.",
                        category = "Thoughtful Gesture"
                    )
                }
                actions += ThoughtfulAction(
                    title = "Protect Against Overload",
                    description = "Keep evening plans light and shield against $avoidItem while energy restores.",
                    category = "Boundary"
                )
            }

            CyclePhase.FOLLICULAR -> {
                if (inPerson) {
                    actions += ThoughtfulAction(
                        title = "Sunlight Walk & Light Treat",
                        description = "Invite a relaxed 20-minute evening stroll and grab something fresh or light afterward.",
                        category = "Shared Energy"
                    )
                    actions += ThoughtfulAction(
                        title = "Cheer Her Momentum",
                        description = "Ask playfully about what she's excited to tackle this week and celebrate small wins.",
                        category = "Connection"
                    )
                } else {
                    actions += ThoughtfulAction(
                        title = "Focused Co-Study Sprint",
                        description = "Do a 45-minute study/work sprint together on call, followed by a 10-minute upbeat catch-up.",
                        category = "Long-Distance"
                    )
                    actions += ThoughtfulAction(
                        title = "Plan Something Ahead",
                        description = "Share a voice note pitching a fun future hangout or shared movie night this week.",
                        category = "Connection"
                    )
                }
                actions += ThoughtfulAction(
                    title = "Lunar Rhythm Cue",
                    description = "Under ${lunar.tithiName}, fresh creative momentum pairs well with steady morning hydration.",
                    category = "Rhythm"
                )
            }

            CyclePhase.OVULATORY -> {
                if (inPerson) {
                    actions += ThoughtfulAction(
                        title = "Vibrant Evening Outing",
                        description = "Peak energy window—take her out for a favorite meal, long walk, or spontaneous dessert run.",
                        category = "High-Energy Date"
                    )
                    actions += ThoughtfulAction(
                        title = "Warm Appreciation",
                        description = "Express specific appreciation openly; warmth and closeness resonate strongly right now.",
                        category = "Affection"
                    )
                } else {
                    actions += ThoughtfulAction(
                        title = "High-Energy Virtual Date",
                        description = "Cook or order the same comfort snack on video call, play a quick co-op game, or watch something lively.",
                        category = "Virtual Date"
                    )
                    actions += ThoughtfulAction(
                        title = "Heartfelt Voice Note",
                        description = "Send an unhurried voice message naming three things you genuinely admire about her lately.",
                        category = "Long-Distance"
                    )
                }
                actions += ThoughtfulAction(
                    title = "Cooling Hydration",
                    description = "Keep cooling fluids handy (coconut water, fresh fruit) during peak ${lunar.phaseDisplayName} vitality.",
                    category = "Wellness"
                )
            }

            CyclePhase.LUTEAL -> {
                if (inPerson) {
                    actions += ThoughtfulAction(
                        title = "15-Min No-Stress Buffer",
                        description = "Enforce a gentle evening zone—no heavy debates, just $comfortItem and unhurried listening.",
                        category = "De-Stress"
                    )
                    actions += ThoughtfulAction(
                        title = "Take One Chore Off Her Plate",
                        description = "Handle an errand or study prep annoyance quietly before she feels overwhelmed by it.",
                        category = "Practical Care"
                    )
                } else {
                    actions += ThoughtfulAction(
                        title = "Zero-Pressure Check-In",
                        description = "Send a reassuring message: 'No need to reply fast—just sending warmth and thinking of you today.'",
                        category = "Long-Distance"
                    )
                    actions += ThoughtfulAction(
                        title = "Screen-Off Wind-Down Pact",
                        description = "Suggest wrapping heavy tasks 30 minutes early together with warm tea and calm breathing.",
                        category = "Evening Rhythm"
                    )
                }
                actions += ThoughtfulAction(
                    title = "Gentle Guardrail",
                    description = "Remember to steer clear of $avoidItem; steady snacks and reassurance keep luteal waves smooth.",
                    category = "Care Note"
                )
            }
        }

        if (todayLog != null && (todayLog.crampIntensity >= 5 || todayLog.clotCount > 0)) {
            actions[0] = ThoughtfulAction(
                title = "Priority Comfort & Heat",
                description = "With cramps (${todayLog.crampIntensity}/10) noted today, prioritize warm compress, $comfortItem, and restful pacing.",
                category = "Symptom Care"
            )
        }

        return actions
    }
}
