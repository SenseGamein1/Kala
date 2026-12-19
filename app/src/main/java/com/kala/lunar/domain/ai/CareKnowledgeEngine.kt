package com.kala.lunar.domain.ai

import com.kala.lunar.domain.cycle.AdaptiveCyclePredictor
import com.kala.lunar.domain.cycle.HormoneCurveEngine
import com.kala.lunar.domain.model.AppMode
import com.kala.lunar.domain.model.CompanionDistance
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePhase
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.CycleVariabilitySummary
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.DailyWisdomBundle
import com.kala.lunar.domain.model.FeelingForecast
import com.kala.lunar.domain.model.LunarSnapshot
import com.kala.lunar.domain.model.ShareSummaryAnalysis
import com.kala.lunar.domain.model.ThoughtfulAction
import com.kala.lunar.domain.model.TimelineDayForecast
import kotlin.math.abs

object CareKnowledgeEngine {

    fun buildFeelingForecast(
        prediction: CyclePrediction,
        todayLog: DailyLogRecord?,
        profile: ContextProfile
    ): FeelingForecast {
        val isCompanion = profile.mode == AppMode.COMPANION
        val subj = if (isCompanion) "She is" else "You may be"
        val poss = if (isCompanion) "Her" else "Your"
        val lowerLifestyle = "${profile.lifestyleNotes} ${profile.rawContextStory}".lowercase()
        val hasStudyOrExam = listOf("neet", "jee", "upsc", "exam", "study", "college", "prep").any { lowerLifestyle.contains(it) }

        val base = when (prediction.activePhase) {
            CyclePhase.MENSTRUAL -> FeelingForecast(
                headline = if (isCompanion) "Soft energy & physical tenderness today" else "Restorative inward tide today",
                physicalEnergy = "$subj likely feeling lower physical stamina, pelvic warmth or heaviness, and needing steady warmth.",
                emotionalBandwidth = "$poss emotional bandwidth prefers quiet reassurance over long problem-solving or high-energy chatter.",
                cognitiveFocus = if (hasStudyOrExam) {
                    "Long study blocks feel draining today—short 25-minute gentle revision rounds with warm breaks work much better."
                } else {
                    "Short, gentle focus blocks work best; fatigue eases with hydration and warm nourishment."
                }
            )
            CyclePhase.FOLLICULAR -> FeelingForecast(
                headline = if (isCompanion) "Rising clarity, lightness & curiosity" else "Fresh momentum & clear focus",
                physicalEnergy = "Physical energy is climbing smoothly—lighter morning fatigue and steadier stamina.",
                emotionalBandwidth = "More resilient, open, and hopeful; great window for lighthearted plans and encouragement.",
                cognitiveFocus = if (hasStudyOrExam) {
                    "Peak memory & analytical retention—ideal window for tough practice tests or heavy study chapters."
                } else {
                    "Sharp memory and structured focus—great time for demanding study or deep work."
                }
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
                        emotionalBandwidth = if (hasStudyOrExam) {
                            "Study/exam anxiety amplifies quickly right now—reassurance without quizzing or pressure makes a huge difference."
                        } else {
                            "Smaller things can feel heavier—stress sensitivity peaks, so calm patience matters most."
                        },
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
        val habitItem = profile.calmingHabits.split(",").firstOrNull()?.trim().orEmpty()
            .ifEmpty { "quiet presence" }
        val avoidItem = profile.thingsToAvoid.split(",").firstOrNull()?.trim().orEmpty()
            .ifEmpty { "extra pressure" }
        val lowerLifestyle = "${profile.lifestyleNotes} ${profile.rawContextStory}".lowercase()
        val hasStudyOrExam = listOf("neet", "jee", "upsc", "exam", "study", "prep").any { lowerLifestyle.contains(it) }

        val actions = mutableListOf<ThoughtfulAction>()

        when (prediction.activePhase) {
            CyclePhase.MENSTRUAL -> {
                if (inPerson) {
                    actions += ThoughtfulAction(
                        title = "Warmth & Comfort Ritual",
                        description = if (isCompanion) "Bring $comfortItem and set up $habitItem without waiting to be asked." else "Brew $comfortItem and lean into $habitItem.",
                        category = "Physical Care"
                    )
                    actions += ThoughtfulAction(
                        title = "Quiet Presence Window",
                        description = if (hasStudyOrExam) {
                            "Keep her study desk warm and remind her taking an evening off during Day ${prediction.currentCycleDay} won't hurt her prep."
                        } else {
                            "Share 20 minutes of calm company—soft music or resting side-by-side with zero demands."
                        },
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
                        title = if (hasStudyOrExam) "Back Her Study Momentum" else "Cheer Her Momentum",
                        description = if (hasStudyOrExam) {
                            "Bring healthy brain-fuel snacks during her peak follicular focus window without interrupting deep study blocks."
                        } else {
                            "Ask playfully about what she's excited to tackle this week and celebrate small wins."
                        },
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
                        description = "Express specific appreciation openly (${profile.preferredAffectionStyle.ifBlank { "warm affection" }}).",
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
                        description = "Enforce a gentle evening zone—no heavy debates, just $comfortItem and $habitItem.",
                        category = "De-Stress"
                    )
                    actions += ThoughtfulAction(
                        title = if (hasStudyOrExam) "Buffer Exam Pressure" else "Take One Chore Off Her Plate",
                        description = if (hasStudyOrExam) {
                            "Celebrate effort over mock-test scores right now; luteal hormones amplify self-doubt so keep reassurance steady."
                        } else {
                            "Handle an errand or study prep annoyance quietly before she feels overwhelmed by it."
                        },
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
                    description = "Steer clear of $avoidItem; steady warm snacks and calm reassurance keep luteal waves smooth.",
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

    fun buildDailyWisdomFallback(
        prediction: CyclePrediction,
        profile: ContextProfile,
        lunar: LunarSnapshot,
        todayEpochDay: Long
    ): DailyWisdomBundle {
        val comfort = profile.comfortFoodsAndDrinks.split(",").firstOrNull()?.trim().orEmpty().ifEmpty { "warm ginger tea" }
        val lowerLifestyle = "${profile.lifestyleNotes} ${profile.rawContextStory}".lowercase()
        val hasStudyOrExam = listOf("neet", "jee", "upsc", "exam", "study", "prep").any { lowerLifestyle.contains(it) }
        val isCompanion = profile.mode == AppMode.COMPANION

        val cycleFacts = listOf(
            "Prostaglandins released during Day 1–3 trigger uterine muscle contractions—local warmth relaxes smooth muscle fibers nearly as effectively as mild analgesics.",
            "During the follicular phase, rising estradiol increases BDNF (brain-derived neurotrophic factor), supporting sharper memory recall and faster concept synthesis.",
            "Cortisol from intense exam or sleep stress can delay the pre-ovulatory LH surge, shifting ovulation and lengthening the entire cycle by 2–7 days without meaning anything is wrong.",
            "In the late luteal phase, falling progesterone temporarily lowers serotonin sensitivity—steady complex carbs and magnesium-rich snacks help stabilize mood naturally.",
            "Iron lost across a 5-day bleed averages 30–40 mL; pairing plant-based iron with vitamin C (like lemon on warm dal or khichdi) boosts absorption up to 3x.",
            "Core body temperature rises by roughly 0.3–0.5°C after ovulation due to progesterone, which is why deeper sleep and cooler bedrooms help in the luteal week."
        )
        val lifeInsights = listOf(
            "At age ${profile.exactAge}, nervous-system recovery (consistent sleep timing and low-pressure evenings) is one of the strongest anchors for steady cycle rhythms.",
            if (hasStudyOrExam) "Competitive prep cycles drain glycogen and magnesium faster—protecting a 20-minute guilt-free wind-down each night keeps follicular focus sharp." else "Matching demanding creative or analytical tasks to the follicular-ovulatory weeks and lighter maintenance to late luteal reduces burnout significantly.",
            "Emotional safety—knowing someone listens without rushing to fix or judge—measurably lowers perceived pain intensity during symptomatic days.",
            "Tracking pre-bleed cramps separately from true Day 1 flow prevents false early predictions and builds an accurate personal rhythm map over 3–4 cycles."
        )

        val dayIdx = abs((todayEpochDay + prediction.currentCycleDay).toInt())
        val fact = cycleFacts[dayIdx % cycleFacts.size]
        val lifeInsight = lifeInsights[dayIdx % lifeInsights.size]

        val todayTip = when (prediction.activePhase) {
            CyclePhase.MENSTRUAL ->
                "Keep warm fluids ($comfort) within arm's reach today, avoid ice-cold drinks, and favor unhurried check-ins over heavy problem-solving."
            CyclePhase.FOLLICULAR ->
                "Energy and mental clarity are rising cleanly—great day for tackling complex tasks earlier and enjoying light evening sunlight together."
            CyclePhase.OVULATORY ->
                "Social warmth and verbal ease peak right now—share sincere appreciation, stay hydrated, and make space for joyful connection."
            CyclePhase.LUTEAL ->
                "Pre-tide sensitivity rewards predictability: steady warm snacks, calm tone, and shielding against ${profile.thingsToAvoid.ifBlank { "sudden stress" }}."
        }

        val (msg1, msg2, msg3) = if (isCompanion) {
            when (prediction.activePhase) {
                CyclePhase.MENSTRUAL -> Triple(
                    "Hey, no rush to reply—just wanted to send warmth today. Have some $comfort if you can, I'm right here whenever you want quiet company.",
                    "Reminder to unclench your shoulders and drink warm water. How are cramps feeling right now, 1 to 10?",
                    if (hasStudyOrExam) "Proud of how hard you're working—please let yourself take a warm break tonight, your focus will thank you tomorrow." else "Thinking of you softly today. Want me to bring $comfort or just sit quietly on call tonight?"
                )
                CyclePhase.FOLLICULAR -> Triple(
                    "Morning! Hope today feels light and steady. Cheering for everything on your plate today.",
                    "Quick hydration check—and if you finish a tough block today, let's celebrate with a tiny treat later!",
                    "You've been glowing with focus lately. Let me know when you're free for a relaxed walk or catch-up."
                )
                CyclePhase.OVULATORY -> Triple(
                    "Just wanted to say I genuinely admire your energy and warmth lately. Free for something fun tonight?",
                    "Hope your day feels bright—remember to hydrate well! Can't wait to hear about your day.",
                    "Sending a big hug—let's plan a proper date or shared meal tonight!"
                )
                CyclePhase.LUTEAL -> Triple(
                    "Zero pressure to talk fast today—just reminding you I'm in your corner and you don't have to carry everything alone.",
                    "Grab a warm snack or $comfort when you take your next break. No heavy topics tonight, promise.",
                    if (hasStudyOrExam) "Mock tests and heavy chapters don't define you—take a 15-minute breather tonight, I'm proud of your consistency." else "Sending calm vibes your way today. Tell me one tiny thing I can take off your plate tonight."
                )
            }
        } else {
            Triple(
                "Take a slow breath, sip $comfort, and let today's pace match your ${prediction.activePhase.shortLabel} rhythm.",
                "Drink a glass of water and drop your shoulders away from your ears.",
                "Celebrate one small steady win today under ${lunar.tithiName}."
            )
        }

        return DailyWisdomBundle(
            todayTip = todayTip,
            cycleFact = fact,
            lifeRhythmInsight = lifeInsight,
            checkInTone1 = "Zero-Pressure Warmth",
            checkInMsg1 = msg1,
            checkInTone2 = "Gentle Care Nudge",
            checkInMsg2 = msg2,
            checkInTone3 = if (hasStudyOrExam) "Study & Calm Note" else "Affectionate Note",
            checkInMsg3 = msg3,
            sourceLabel = "Local Intelligence",
            generatedEpochDay = todayEpochDay
        )
    }

    data class FutureDayPreview(
        val targetEpochDay: Long,
        val estimatedCycleDay: Int,
        val estimatedPhase: CyclePhase,
        val lunar: LunarSnapshot,
        val feeling: FeelingForecast,
        val actions: List<ThoughtfulAction>
    )

    fun buildFuturePreview(
        targetEpochDay: Long,
        prediction: CyclePrediction,
        profile: ContextProfile,
        lunar: LunarSnapshot
    ): FutureDayPreview {
        val activeStart = prediction.activeCycleStartEpochDay ?: targetEpochDay
        val expectedLen = prediction.expectedCycleLength.coerceAtLeast(21)
        val rawOffset = (targetEpochDay - activeStart).toInt()
        val cycleDay = ((rawOffset % expectedLen) + expectedLen) % expectedLen + 1
        val bleedLen = prediction.expectedBleedLength
        val ovDay = (expectedLen - 14).coerceIn(bleedLen + 3, expectedLen - 7)

        val phase = when {
            cycleDay <= bleedLen -> CyclePhase.MENSTRUAL
            cycleDay < ovDay - 4 -> CyclePhase.FOLLICULAR
            cycleDay <= ovDay + 1 -> CyclePhase.OVULATORY
            else -> CyclePhase.LUTEAL
        }
        val syntheticPrediction = prediction.copy(
            currentCycleDay = cycleDay,
            activePhase = phase,
            daysUntilNextPeriod = (expectedLen - cycleDay).coerceAtLeast(0)
        )
        return FutureDayPreview(
            targetEpochDay = targetEpochDay,
            estimatedCycleDay = cycleDay,
            estimatedPhase = phase,
            lunar = lunar,
            feeling = buildFeelingForecast(syntheticPrediction, null, profile),
            actions = buildThoughtfulActions(syntheticPrediction, null, profile, lunar)
        )
    }

    fun forecastForDate(
        targetEpochDay: Long,
        prediction: CyclePrediction,
        profile: ContextProfile,
        lunar: LunarSnapshot
    ): String {
        val activeStart = prediction.activeCycleStartEpochDay ?: targetEpochDay
        val expectedLen = prediction.expectedCycleLength.coerceAtLeast(21)
        val rawOffset = (targetEpochDay - activeStart).toInt()
        val cycleDay = ((rawOffset % expectedLen) + expectedLen) % expectedLen + 1
        val bleedLen = prediction.expectedBleedLength
        val ovDay = (expectedLen - 14).coerceIn(bleedLen + 3, expectedLen - 7)

        val phase = when {
            cycleDay <= bleedLen -> CyclePhase.MENSTRUAL
            cycleDay < ovDay - 4 -> CyclePhase.FOLLICULAR
            cycleDay <= ovDay + 1 -> CyclePhase.OVULATORY
            else -> CyclePhase.LUTEAL
        }
        val comfort = profile.comfortFoodsAndDrinks.split(",").firstOrNull()?.trim().orEmpty().ifEmpty { "warm tea" }
        val cue = when (phase) {
            CyclePhase.MENSTRUAL -> "Restorative tide — prioritize heat, $comfort, and light expectations."
            CyclePhase.FOLLICULAR -> "Rising clarity — great day for deep study/work or an easy outdoor walk."
            CyclePhase.OVULATORY -> "Peak warmth & vitality — ideal window for quality time or lively plans."
            CyclePhase.LUTEAL -> "Grounding inward phase — buffer stress and keep evening routine calm."
        }
        return "Est. Cycle Day $cycleDay (${phase.title}) • ${lunar.tithiName}. $cue"
    }

    fun buildDoAvoidLists(
        phase: CyclePhase,
        profile: ContextProfile,
        dayLog: DailyLogRecord?
    ): Pair<List<String>, List<String>> {
        val comfort = profile.comfortFoodsAndDrinks.split(",").firstOrNull()?.trim().orEmpty().ifEmpty { "warm ginger tea" }
        val habit = profile.calmingHabits.split(",").firstOrNull()?.trim().orEmpty().ifEmpty { "warm compress" }
        val avoidCustom = profile.thingsToAvoid.split(",").firstOrNull()?.trim().orEmpty().ifEmpty { "rushed debates" }

        val dos = when (phase) {
            CyclePhase.MENSTRUAL -> listOf("Bring $comfort", "Offer $habit", "Short warm check-ins")
            CyclePhase.FOLLICULAR -> listOf("Celebrate focus wins", "20-min evening walk", "Light protein-rich snacks")
            CyclePhase.OVULATORY -> listOf("Voice sincere praise", "Active date or shared meal", "Cooling hydration")
            CyclePhase.LUTEAL -> listOf("Steady warm snacks", "Zero-pressure listening", "Protect early sleep")
        }.toMutableList()
        if (dayLog != null && dayLog.crampIntensity >= 5) {
            dos[0] = "Priority heat & rest (${dayLog.crampIntensity}/10 cramps)"
        }

        val avoids = when (phase) {
            CyclePhase.MENSTRUAL -> listOf("Cold iced drinks", "High-stakes debates", avoidCustom)
            CyclePhase.FOLLICULAR -> listOf("Interrupting deep study", "Skipping meals", "Late caffeine")
            CyclePhase.OVULATORY -> listOf("Ignoring hydration", "Overbooking nights", avoidCustom)
            CyclePhase.LUTEAL -> listOf("Quizzing or pressure", "Skipping warm dinner", avoidCustom)
        }
        return dos to avoids
    }

    /**
     * Unified timeline builder powering Home's Past (-60d) / Today / Future (+60d) hormone slider.
     */
    fun buildTimelineForecast(
        targetEpochDay: Long,
        todayEpochDay: Long,
        cycles: List<CycleRecord>,
        logsByDay: Map<Long, DailyLogRecord>,
        profile: ContextProfile,
        prediction: CyclePrediction,
        lunar: LunarSnapshot
    ): TimelineDayForecast {
        val (cycleDay, phase) = AdaptiveCyclePredictor.resolveDayCyclePosition(
            targetEpochDay = targetEpochDay,
            cycles = cycles,
            logsByDay = logsByDay,
            prediction = prediction
        )
        val curve = HormoneCurveEngine.generateCurve(
            cycleLength = prediction.expectedCycleLength,
            bleedLength = prediction.expectedBleedLength
        )
        val point = curve.getOrElse((cycleDay - 1).coerceIn(0, curve.lastIndex)) { curve.first() }
        val dayLog = logsByDay[targetEpochDay]
        val isPast = targetEpochDay < todayEpochDay
        val isToday = targetEpochDay == todayEpochDay
        val isFuture = targetEpochDay > todayEpochDay

        val synthPrediction = prediction.copy(
            currentCycleDay = cycleDay,
            activePhase = phase,
            daysUntilNextPeriod = (prediction.expectedCycleLength - cycleDay).coerceAtLeast(0)
        )
        val feeling = buildFeelingForecast(synthPrediction, dayLog, profile)
        val actions = buildThoughtfulActions(synthPrediction, dayLog, profile, lunar)
        val (dos, avoids) = buildDoAvoidLists(phase, profile, dayLog)

        val cue = when {
            isPast && dayLog != null ->
                "Recorded actuals from this day (Energy ${dayLog.energyLevel}/5 • Cramps ${dayLog.crampIntensity}/10 • Sleep ${String.format("%.1f", dayLog.sleepHours)}h)."
            isPast ->
                "Past cycle rhythm reconstruction for Day $cycleDay (${phase.shortLabel})."
            isFuture ->
                "Projected estimate using ${prediction.expectedCycleLength}d adaptive baseline (${prediction.confidenceLabel})."
            else ->
                AdaptiveCyclePredictor.energyAvailabilityNote(profile)
        }

        return TimelineDayForecast(
            epochDay = targetEpochDay,
            cycleDay = cycleDay,
            phase = phase,
            isPast = isPast,
            isToday = isToday,
            isFuture = isFuture,
            actualLog = dayLog,
            hormonePoint = point,
            lunar = lunar,
            feeling = feeling,
            actions = actions,
            doItems = dos,
            avoidItems = avoids,
            contextCue = cue
        )
    }

    /**
     * Builds the editorial Share Summary card content locally (matches the Soft Pastel Dawn editorial aesthetic).
     * When Cloud AI is enabled, users can upgrade/polish this with live Gemini/OpenAI reasoning.
     */
    fun buildLocalShareAnalysis(
        cycles: List<CycleRecord>,
        variability: CycleVariabilitySummary,
        prediction: CyclePrediction,
        profile: ContextProfile,
        todayEpochDay: Long
    ): ShareSummaryAnalysis {
        val rows = AdaptiveCyclePredictor.buildCycleSummaryRows(cycles, prediction, todayEpochDay)
        val subtitle = AdaptiveCyclePredictor.formatDateRangeSubtitle(cycles, todayEpochDay)
        val range = AdaptiveCyclePredictor.clinicalNormalRangeForAge(profile.exactAge)
        val lowerCtx = "${profile.lifestyleNotes} ${profile.rawContextStory}".lowercase()
        val hasStudyOrExam = listOf("neet", "jee", "upsc", "exam", "prep", "study", "class 11", "class 12").any { lowerCtx.contains(it) }
        val hydrationCups = AdaptiveCyclePredictor.recommendedHydrationCups(profile.weightKg)
        val hydrationMl = AdaptiveCyclePredictor.recommendedHydrationMl(profile.weightKg)
        val litStr = String.format("%.1f L", hydrationMl / 1000f)

        val minLen = variability.completedCycleLengths.minOfOrNull { it.second } ?: profile.baselineCycleLength
        val maxLen = variability.completedCycleLengths.maxOfOrNull { it.second } ?: profile.baselineCycleLength
        val whyBullets = mutableListOf<String>()
        if (maxLen > minLen) {
            whyBullets += "Shifted from ${profile.baselineCycleLength} days to ~$minLen–${maxLen} days across recent logs"
        } else {
            whyBullets += "Consistent rhythm around ${variability.averageLength} days with ~${variability.averageBleedDays}-day flow"
        }
        whyBullets += if (variability.averageLength in range) {
            "Within the normal ${range.first}–${range.last} day range for age ${profile.exactAge}"
        } else {
            "Reference range for age ${profile.exactAge} is ${range.first}–${range.last} days (worth gentle review)"
        }
        if (hasStudyOrExam || profile.lengthensUnderStress) {
            whyBullets += if (hasStudyOrExam) {
                "Exam stress raises cortisol & delays ovulation slightly (follicular stretch)"
            } else {
                "High stress or late sleep temporarily delays ovulation by 2–7 days"
            }
        }

        val helpBullets = listOf(
            "20–30 min walk or light yoga + 10 min gentle stretch",
            "15 min morning sunlight & ~${hydrationCups} cups ($litStr) water",
            "Consistent 7–8 hours of sleep nightly to steady hormones",
            "Log Day 1 cleanly; check in only if cycles stay past ${range.last}–40d"
        )

        return ShareSummaryAnalysis(
            title = "Cycle Summary",
            dateRangeSubtitle = subtitle,
            cycleRows = rows,
            whyNormalTitle = "Why It Is Normal",
            whyNormalBullets = whyBullets,
            homeHelpTitle = "What Helps at Home",
            homeHelpBullets = helpBullets,
            sourceLabel = "Local Clinical Analyzer",
            isAiGenerated = false
        )
    }
}
