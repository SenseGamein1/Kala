package com.kala.lunar.domain.ai

import com.kala.lunar.domain.model.AiAssistantResponse
import com.kala.lunar.domain.model.AiChatTurn
import com.kala.lunar.domain.model.AiProposedAction
import com.kala.lunar.domain.model.AiProvider
import com.kala.lunar.domain.model.ClotSize
import com.kala.lunar.domain.model.CompanionDistance
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.DailyWisdomBundle
import com.kala.lunar.domain.model.FlowIntensity
import com.kala.lunar.domain.model.LunarSnapshot
import com.kala.lunar.domain.model.ProposedActionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class CloudActionItem(
    val actionType: String = "ADVICE_ONLY",
    val dayOffsetFromToday: Int = 0,
    val markDayOne: Boolean = false,
    val markBleedEnd: Boolean = false,
    val preBleedSpottingOnly: Boolean = false,
    val flow: String? = null,
    val clotSize: String? = null,
    val clotCount: Int? = null,
    val crampIntensity: Int? = null,
    val energyLevel: Int? = null,
    val stressLevel: Int? = null,
    val sleepHours: Float? = null,
    val hydrationCups: Int? = null,
    val moodTags: List<String> = emptyList(),
    val predictionShiftDays: Int? = null,
    val newBaselineLength: Int? = null,
    val markCycleSkipped: Boolean = false,
    val targetScreen: String? = null,
    val profileExactAge: Int? = null,
    val profileDistance: String? = null,
    val profileLengthensUnderStress: Boolean? = null,
    val profileLifestyleNotes: String? = null,
    val profileComfortFoods: String? = null,
    val profileCalmingHabits: String? = null,
    val profileThingsToAvoid: String? = null,
    val profileAffectionStyle: String? = null,
    val profileAiSummary: String? = null,
    val summaryLabel: String = ""
)

@Serializable
private data class CloudStructuredEnvelope(
    val replyText: String,
    val actions: List<CloudActionItem> = emptyList(),
    // Backward-compatible top-level fallback fields
    val hasAction: Boolean = false,
    val actionType: String = "ADVICE_ONLY",
    val dayOffsetFromToday: Int = 0,
    val markDayOne: Boolean = false,
    val markBleedEnd: Boolean = false,
    val preBleedSpottingOnly: Boolean = false,
    val flow: String? = null,
    val clotSize: String? = null,
    val clotCount: Int? = null,
    val crampIntensity: Int? = null,
    val energyLevel: Int? = null,
    val stressLevel: Int? = null,
    val sleepHours: Float? = null,
    val hydrationCups: Int? = null,
    val moodTags: List<String> = emptyList(),
    val predictionShiftDays: Int? = null,
    val newBaselineLength: Int? = null,
    val markCycleSkipped: Boolean = false,
    val targetScreen: String? = null,
    val profileExactAge: Int? = null,
    val profileDistance: String? = null,
    val profileLengthensUnderStress: Boolean? = null,
    val profileLifestyleNotes: String? = null,
    val profileComfortFoods: String? = null,
    val profileCalmingHabits: String? = null,
    val profileThingsToAvoid: String? = null,
    val profileAffectionStyle: String? = null,
    val profileAiSummary: String? = null,
    val summaryLabel: String = ""
)

@Serializable
private data class CloudWisdomResponse(
    val todayTip: String,
    val cycleFact: String,
    val lifeRhythmInsight: String,
    val checkInTone1: String = "Zero-Pressure Warmth",
    val checkInMsg1: String = "",
    val checkInTone2: String = "Gentle Care Nudge",
    val checkInMsg2: String = "",
    val checkInTone3: String = "Warm Note",
    val checkInMsg3: String = ""
)

@Singleton
class CloudAiClient @Inject constructor() {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(28, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val mediaJson = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        customBaseUrl: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalArgumentException("API key is empty"))
        val cleanModel = modelId.ifBlank { provider.defaultModel }
        runCatching {
            val raw = dispatchProvider(
                provider = provider,
                apiKey = apiKey.trim(),
                modelId = cleanModel,
                customBaseUrl = customBaseUrl,
                systemPrompt = "Reply with JSON {\"replyText\":\"Connected\"}",
                userPrompt = "Ping"
            )
            if (raw.isBlank()) error("Empty response")
            "Connected to ${provider.displayName} ($cleanModel)"
        }
    }

    suspend fun ask(
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        customBaseUrl: String,
        query: String,
        history: List<AiChatTurn>,
        todayEpochDay: Long,
        prediction: CyclePrediction,
        cycles: List<CycleRecord>,
        todayLog: DailyLogRecord?,
        profile: ContextProfile,
        lunar: LunarSnapshot
    ): Result<AiAssistantResponse> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalStateException("No API key configured"))
        val cleanModel = modelId.ifBlank { provider.defaultModel }

        val recentCycleSummary = cycles.sortedByDescending { it.startEpochDay }.take(6).joinToString("; ") { c ->
            "Start=${LocalDate.ofEpochDay(c.startEpochDay)}" +
                (c.bleedEndEpochDay?.let { ",BleedDays=${(it - c.startEpochDay) + 1}" } ?: "") +
                (if (c.stressAdjusted) ",StressAdj" else "") +
                (if (c.isIntentionalSkipped) ",Skipped" else "")
        }

        val historyText = history.takeLast(8).joinToString("\n") { turn ->
            "${if (turn.isUser) "User" else "Kalā"}: ${turn.text}"
        }

        val systemPrompt = """
            You are Kalā, an industry-grade, deeply empathetic, medically grounded lunar cycle, wellness, and companion AI assistant inside an Android app.
            You can answer ANY question (cycle science, emotional care, nutrition, exam/NEET stress balance, thoughtful date ideas, future date forecasts, life tips) AND execute 1 or MORE structured in-app actions in a single response!
            Return ONLY valid JSON matching this schema:
            {
              "replyText": "warm, insightful, Gemini/ChatGPT-quality conversational response (clear, helpful, structured)",
              "actions": [
                {
                  "actionType": "LOG_DAY_ONE_AND_SYMPTOMS" | "LOG_BLEED_END" | "LOG_PRE_BLEED_CRAMPS" | "LOG_SYMPTOMS_ONLY" | "ADJUST_PREDICTION" | "UPDATE_CONTEXT_PROFILE" | "OPEN_SCREEN" | "ADVICE_ONLY",
                  "dayOffsetFromToday": 0 or negative integer (e.g. -1 for yesterday),
                  "markDayOne": true/false,
                  "markBleedEnd": true/false,
                  "preBleedSpottingOnly": true/false,
                  "flow": "NONE" | "SPOTTING" | "LIGHT" | "MEDIUM" | "HEAVY" | null,
                  "clotSize": "NONE" | "SMALL" | "MEDIUM" | "LARGE" | null,
                  "clotCount": integer or null,
                  "crampIntensity": 0..10 or null,
                  "energyLevel": 1..5 or null,
                  "stressLevel": 1..5 or null,
                  "sleepHours": float or null,
                  "hydrationCups": integer or null,
                  "moodTags": ["..."],
                  "predictionShiftDays": integer or null,
                  "newBaselineLength": integer or null,
                  "markCycleSkipped": true/false,
                  "targetScreen": "CALENDAR" | "INSIGHTS" | "LUNAR" | "BREATHING" | "SHARE" | "DOCTOR_BRIEF" | "LOGGER" | "PROFILE" | null,
                  "profileExactAge": integer or null,
                  "profileDistance": "IN_PERSON" | "LONG_DISTANCE" | null,
                  "profileLengthensUnderStress": true/false or null,
                  "profileLifestyleNotes": string or null,
                  "profileComfortFoods": string or null,
                  "profileCalmingHabits": string or null,
                  "profileThingsToAvoid": string or null,
                  "profileAffectionStyle": string or null,
                  "profileAiSummary": string or null,
                  "summaryLabel": "concise 1-line summary of this action"
                }
              ]
            }
            Live Context:
            - Mode: ${profile.mode.label} | Distance: ${profile.distance.label} | Exact Age: ${profile.exactAge}
            - Today: ${LocalDate.ofEpochDay(todayEpochDay)} | Cycle Day ${prediction.currentCycleDay} (${prediction.activePhase.title})
            - Next Window: ${LocalDate.ofEpochDay(prediction.predictedNextStartEpochDay)} (${prediction.daysUntilNextPeriod}d), Earlier=${LocalDate.ofEpochDay(prediction.earlierBaselineEpochDay)}, StressExt=${LocalDate.ofEpochDay(prediction.stressExtendedEpochDay)}
            - Baseline: ${prediction.expectedCycleLength}d (Bleed ${prediction.expectedBleedLength}d, IQR ±${prediction.iqrDays}d) | Stress lengthens: ${profile.lengthensUnderStress}
            - Lifestyle & Stressors: ${profile.lifestyleNotes} | Raw Story: ${profile.rawContextStory}
            - Comfort: ${profile.comfortFoodsAndDrinks} | Calming: ${profile.calmingHabits} | Avoid: ${profile.thingsToAvoid} | Affection: ${profile.preferredAffectionStyle}
            - Today's log: ${todayLog?.let { "Flow=${it.flow.label}, Cramps=${it.crampIntensity}/10, Energy=${it.energyLevel}/5, Stress=${it.stressLevel}/5, Clots=${it.clotCount}" } ?: "None yet"}
            - Moon: ${lunar.tithiName} (${lunar.phaseDisplayName}, ${lunar.illuminationPercent}% lit)
            - Recent 6 cycles: $recentCycleSummary
            ${if (historyText.isNotBlank()) "Conversation History:\n$historyText" else ""}
            Rules:
            1. If the user describes compound events (e.g. "cramps yesterday, bleeding started tonight, also she's stressed about NEET"), emit MULTIPLE items inside "actions" (yesterday's pre-bleed cramps + today's Day 1 + context update).
            2. If purely asking a question or seeking advice/future forecast, set "actions": [] and give a rich, thoughtful answer in "replyText".
            3. Never diagnose; suggest calm clinical check-in only if red flags exist.
        """.trimIndent()

        runCatching {
            val rawText = dispatchProvider(provider, apiKey.trim(), cleanModel, customBaseUrl, systemPrompt, query)
            val cleaned = extractJsonObject(rawText)
            val parsed = json.decodeFromString<CloudStructuredEnvelope>(cleaned)

            val rawItems = if (parsed.actions.isNotEmpty()) {
                parsed.actions
            } else if (parsed.hasAction && parsed.actionType != "ADVICE_ONLY") {
                listOf(
                    CloudActionItem(
                        actionType = parsed.actionType,
                        dayOffsetFromToday = parsed.dayOffsetFromToday,
                        markDayOne = parsed.markDayOne,
                        markBleedEnd = parsed.markBleedEnd,
                        preBleedSpottingOnly = parsed.preBleedSpottingOnly,
                        flow = parsed.flow,
                        clotSize = parsed.clotSize,
                        clotCount = parsed.clotCount,
                        crampIntensity = parsed.crampIntensity,
                        energyLevel = parsed.energyLevel,
                        stressLevel = parsed.stressLevel,
                        sleepHours = parsed.sleepHours,
                        hydrationCups = parsed.hydrationCups,
                        moodTags = parsed.moodTags,
                        predictionShiftDays = parsed.predictionShiftDays,
                        newBaselineLength = parsed.newBaselineLength,
                        markCycleSkipped = parsed.markCycleSkipped,
                        targetScreen = parsed.targetScreen,
                        profileExactAge = parsed.profileExactAge,
                        profileDistance = parsed.profileDistance,
                        profileLengthensUnderStress = parsed.profileLengthensUnderStress,
                        profileLifestyleNotes = parsed.profileLifestyleNotes,
                        profileComfortFoods = parsed.profileComfortFoods,
                        profileCalmingHabits = parsed.profileCalmingHabits,
                        profileThingsToAvoid = parsed.profileThingsToAvoid,
                        profileAffectionStyle = parsed.profileAffectionStyle,
                        profileAiSummary = parsed.profileAiSummary,
                        summaryLabel = parsed.summaryLabel
                    )
                )
            } else emptyList()

            val mappedActions = rawItems.mapNotNull { item ->
                if (item.actionType == "ADVICE_ONLY") return@mapNotNull null
                val type = runCatching { ProposedActionType.valueOf(item.actionType) }
                    .getOrDefault(ProposedActionType.LOG_SYMPTOMS_ONLY)
                val updatedProf = if (type == ProposedActionType.UPDATE_CONTEXT_PROFILE) {
                    profile.copy(
                        exactAge = item.profileExactAge?.coerceIn(13, 60) ?: profile.exactAge,
                        ageRange = (item.profileExactAge ?: profile.exactAge).toString(),
                        distance = item.profileDistance?.let { runCatching { CompanionDistance.valueOf(it) }.getOrNull() } ?: profile.distance,
                        lengthensUnderStress = item.profileLengthensUnderStress ?: profile.lengthensUnderStress,
                        lifestyleNotes = item.profileLifestyleNotes?.takeIf { it.isNotBlank() } ?: profile.lifestyleNotes,
                        comfortFoodsAndDrinks = item.profileComfortFoods?.takeIf { it.isNotBlank() } ?: profile.comfortFoodsAndDrinks,
                        calmingHabits = item.profileCalmingHabits?.takeIf { it.isNotBlank() } ?: profile.calmingHabits,
                        thingsToAvoid = item.profileThingsToAvoid?.takeIf { it.isNotBlank() } ?: profile.thingsToAvoid,
                        preferredAffectionStyle = item.profileAffectionStyle?.takeIf { it.isNotBlank() } ?: profile.preferredAffectionStyle,
                        aiContextSummary = item.profileAiSummary?.takeIf { it.isNotBlank() } ?: profile.aiContextSummary
                    )
                } else null

                AiProposedAction(
                    actionType = type,
                    targetEpochDay = todayEpochDay + item.dayOffsetFromToday.coerceIn(-30, 0),
                    markDayOne = item.markDayOne,
                    markBleedEnd = item.markBleedEnd,
                    preBleedSpottingOnly = item.preBleedSpottingOnly,
                    flow = item.flow?.let { runCatching { FlowIntensity.valueOf(it) }.getOrNull() },
                    clotSize = item.clotSize?.let { runCatching { ClotSize.valueOf(it) }.getOrNull() },
                    clotCount = item.clotCount,
                    crampIntensity = item.crampIntensity?.coerceIn(0, 10),
                    moodTags = item.moodTags,
                    energyLevel = item.energyLevel?.coerceIn(1, 5),
                    stressLevel = item.stressLevel?.coerceIn(1, 5),
                    sleepHours = item.sleepHours?.coerceIn(2f, 14f),
                    hydrationCups = item.hydrationCups?.coerceIn(0, 20),
                    notesToAppend = query.trim(),
                    predictionShiftDays = item.predictionShiftDays,
                    newBaselineLength = item.newBaselineLength?.coerceIn(21, 45),
                    markCycleSkipped = item.markCycleSkipped,
                    updatedProfile = updatedProf,
                    targetScreen = item.targetScreen,
                    summaryLabel = item.summaryLabel.ifBlank { "Apply AI update" }
                )
            }

            AiAssistantResponse(
                replyText = parsed.replyText,
                proposedActions = mappedActions,
                sourceLabel = "${provider.displayName} • $cleanModel"
            )
        }
    }

    suspend fun analyzeContextProfile(
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        customBaseUrl: String,
        rawText: String,
        baseProfile: ContextProfile
    ): ContextProfile = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext ContextProfileAnalyzer.analyzeLocally(rawText, baseProfile)
        }
        val cleanModel = modelId.ifBlank { provider.defaultModel }
        val systemPrompt = """
            Extract a structured wellness & lifestyle context profile from the user's description.
            Return ONLY JSON:
            {
              "replyText": "",
              "profileExactAge": integer (exact age if given, else ${baseProfile.exactAge}),
              "profileDistance": "IN_PERSON" or "LONG_DISTANCE",
              "profileLengthensUnderStress": true/false,
              "profileLifestyleNotes": "concise summary of study/exam/work/sleep context",
              "profileComfortFoods": "comma-separated favorite drinks/foods",
              "profileCalmingHabits": "comma-separated calming habits",
              "profileThingsToAvoid": "comma-separated triggers/things to avoid",
              "profileAffectionStyle": "preferred affection/support style",
              "newBaselineLength": integer or null,
              "profileAiSummary": "1 concise sentence explaining how Kalā tuned predictions & care for this context"
            }
        """.trimIndent()

        runCatching {
            val raw = dispatchProvider(provider, apiKey.trim(), cleanModel, customBaseUrl, systemPrompt, rawText)
            val parsed = json.decodeFromString<CloudStructuredEnvelope>(extractJsonObject(raw))
            val age = parsed.profileExactAge?.coerceIn(13, 60) ?: baseProfile.exactAge
            baseProfile.copy(
                exactAge = age,
                ageRange = age.toString(),
                distance = parsed.profileDistance?.let { runCatching { CompanionDistance.valueOf(it) }.getOrNull() } ?: baseProfile.distance,
                baselineCycleLength = parsed.newBaselineLength?.coerceIn(21, 45) ?: baseProfile.baselineCycleLength,
                lengthensUnderStress = parsed.profileLengthensUnderStress ?: baseProfile.lengthensUnderStress,
                lifestyleNotes = parsed.profileLifestyleNotes?.takeIf { it.isNotBlank() } ?: baseProfile.lifestyleNotes,
                comfortFoodsAndDrinks = parsed.profileComfortFoods?.takeIf { it.isNotBlank() } ?: baseProfile.comfortFoodsAndDrinks,
                calmingHabits = parsed.profileCalmingHabits?.takeIf { it.isNotBlank() } ?: baseProfile.calmingHabits,
                thingsToAvoid = parsed.profileThingsToAvoid?.takeIf { it.isNotBlank() } ?: baseProfile.thingsToAvoid,
                preferredAffectionStyle = parsed.profileAffectionStyle?.takeIf { it.isNotBlank() } ?: baseProfile.preferredAffectionStyle,
                rawContextStory = rawText.trim(),
                aiContextSummary = parsed.profileAiSummary?.takeIf { it.isNotBlank() }
                    ?: "AI profile calibrated for age $age & ${parsed.profileLifestyleNotes ?: "daily rhythm"}."
            )
        }.getOrElse {
            ContextProfileAnalyzer.analyzeLocally(rawText, baseProfile)
        }
    }

    suspend fun generateDailyWisdom(
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        customBaseUrl: String,
        todayEpochDay: Long,
        prediction: CyclePrediction,
        profile: ContextProfile,
        lunar: LunarSnapshot
    ): DailyWisdomBundle = withContext(Dispatchers.IO) {
        val fallback = CareKnowledgeEngine.buildDailyWisdomFallback(prediction, profile, lunar, todayEpochDay)
        if (apiKey.isBlank()) return@withContext fallback

        val cleanModel = modelId.ifBlank { provider.defaultModel }
        val systemPrompt = """
            Generate daily cycle-aware wisdom, a science-backed cycle fact, a general life-rhythm insight, and 3 warm short check-in messages for today.
            Return ONLY JSON:
            {
              "todayTip": "2-sentence practical wellness/care tip for today",
              "cycleFact": "2-sentence fascinating science-backed hormone or cycle physiology fact relevant to today's phase",
              "lifeRhythmInsight": "2-sentence life-cycle & emotional rhythm insight tailored to age ${profile.exactAge} & lifestyle (${profile.lifestyleNotes})",
              "checkInTone1": "short label",
              "checkInMsg1": "short natural message",
              "checkInTone2": "short label",
              "checkInMsg2": "short natural message",
              "checkInTone3": "short label",
              "checkInMsg3": "short natural message"
            }
            Context: Mode=${profile.mode.label}, Distance=${profile.distance.label}, Age=${profile.exactAge}, CycleDay=${prediction.currentCycleDay} (${prediction.activePhase.title}), Moon=${lunar.tithiName}, Comfort=${profile.comfortFoodsAndDrinks}, Lifestyle=${profile.lifestyleNotes}.
        """.trimIndent()

        runCatching {
            val raw = dispatchProvider(provider, apiKey.trim(), cleanModel, customBaseUrl, systemPrompt, "Generate today's wisdom bundle.")
            val parsed = json.decodeFromString<CloudWisdomResponse>(extractJsonObject(raw))
            DailyWisdomBundle(
                todayTip = parsed.todayTip,
                cycleFact = parsed.cycleFact,
                lifeRhythmInsight = parsed.lifeRhythmInsight,
                checkInTone1 = parsed.checkInTone1,
                checkInMsg1 = parsed.checkInMsg1.ifBlank { fallback.checkInMsg1 },
                checkInTone2 = parsed.checkInTone2,
                checkInMsg2 = parsed.checkInMsg2.ifBlank { fallback.checkInMsg2 },
                checkInTone3 = parsed.checkInTone3,
                checkInMsg3 = parsed.checkInMsg3.ifBlank { fallback.checkInMsg3 },
                sourceLabel = "${provider.displayName} • $cleanModel",
                generatedEpochDay = todayEpochDay
            )
        }.getOrElse { fallback }
    }

    private fun dispatchProvider(
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        customBaseUrl: String,
        systemPrompt: String,
        userPrompt: String
    ): String = when (provider) {
        AiProvider.GEMINI -> callGemini(apiKey, modelId, systemPrompt, userPrompt)
        AiProvider.OPENAI -> callOpenAiCompatible(
            endpoint = customBaseUrl.ifBlank { "https://api.openai.com/v1/chat/completions" },
            apiKey = apiKey,
            modelId = modelId,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            extraHeaders = emptyMap()
        )
        AiProvider.OPENROUTER -> callOpenAiCompatible(
            endpoint = customBaseUrl.ifBlank { "https://openrouter.ai/api/v1/chat/completions" },
            apiKey = apiKey,
            modelId = modelId,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            extraHeaders = mapOf(
                "HTTP-Referer" to "https://github.com/SenseGamein1/Kala",
                "X-Title" to "Kala Lunar Companion"
            )
        )
    }

    private fun callGemini(
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        userPrompt: String
    ): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$apiKey"
        val bodyObj = buildJsonObject {
            putJsonObject("systemInstruction") {
                putJsonArray("parts") {
                    add(buildJsonObject { put("text", systemPrompt) })
                }
            }
            putJsonArray("contents") {
                add(buildJsonObject {
                    put("role", "user")
                    putJsonArray("parts") {
                        add(buildJsonObject { put("text", userPrompt) })
                    }
                })
            }
            putJsonObject("generationConfig") {
                put("responseMimeType", "application/json")
                put("temperature", 0.5)
            }
        }
        val req = Request.Builder()
            .url(url)
            .post(bodyObj.toString().toRequestBody(mediaJson))
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("Gemini HTTP ${resp.code}: $raw")
            val root = json.parseToJsonElement(raw).jsonObject
            return root["candidates"]?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("content")?.jsonObject?.get("parts")?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("text")?.jsonPrimitive?.content
                ?: error("Missing text in Gemini response")
        }
    }

    private fun callOpenAiCompatible(
        endpoint: String,
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        userPrompt: String,
        extraHeaders: Map<String, String>
    ): String {
        val bodyObj = buildJsonObject {
            put("model", modelId)
            putJsonObject("response_format") { put("type", "json_object") }
            putJsonArray("messages") {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                add(buildJsonObject {
                    put("role", "user")
                    put("content", userPrompt)
                })
            }
        }
        val builder = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $apiKey")
            .post(bodyObj.toString().toRequestBody(mediaJson))
        extraHeaders.forEach { (k, v) -> builder.header(k, v) }
        client.newCall(builder.build()).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("API HTTP ${resp.code}: $raw")
            val root = json.parseToJsonElement(raw).jsonObject
            return root["choices"]?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.content
                ?: error("Missing content in AI response")
        }
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    }
}
