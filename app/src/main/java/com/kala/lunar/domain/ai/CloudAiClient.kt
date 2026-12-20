package com.kala.lunar.domain.ai

import com.kala.lunar.domain.cycle.AdaptiveCyclePredictor
import com.kala.lunar.domain.model.AiAssistantResponse
import com.kala.lunar.domain.model.AiChatTurn
import com.kala.lunar.domain.model.AiConnectionTestResult
import com.kala.lunar.domain.model.AiProposedAction
import com.kala.lunar.domain.model.AiProvider
import com.kala.lunar.domain.model.ClotSize
import com.kala.lunar.domain.model.CompanionDistance
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.CycleVariabilitySummary
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.DailyWisdomBundle
import com.kala.lunar.domain.model.FlowIntensity
import com.kala.lunar.domain.model.LunarSnapshot
import com.kala.lunar.domain.model.ProposedActionType
import com.kala.lunar.domain.model.ShareSummaryAnalysis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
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
    val profileWeightKg: Float? = null,
    val profileHeightCm: Int? = null,
    val profileDistance: String? = null,
    val profileLengthensUnderStress: Boolean? = null,
    val profileLifestyleNotes: String? = null,
    val profileComfortFoods: String? = null,
    val profileCalmingHabits: String? = null,
    val profileThingsToAvoid: String? = null,
    val profileAffectionStyle: String? = null,
    val profileAiSummary: String? = null,
    val autoLodge: Boolean = false,
    val summaryLabel: String = ""
)

@Serializable
private data class CloudStructuredEnvelope(
    val replyText: String = "",
    val actions: List<CloudActionItem> = emptyList(),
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
    val profileWeightKg: Float? = null,
    val profileHeightCm: Int? = null,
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

@Serializable
private data class CloudShareAnalysisResponse(
    val title: String = "Cycle Summary",
    val whyNormalTitle: String = "Why It Is Normal",
    val whyNormalBullets: List<String> = emptyList(),
    val homeHelpTitle: String = "What Helps at Home",
    val homeHelpBullets: List<String> = emptyList()
)

@Singleton
class CloudAiClient @Inject constructor() {

    @Volatile
    private var strictOfflineMode: Boolean = false

    @Volatile
    private var piiSanitizerEnabled: Boolean = true

    @Volatile
    private var piiCustomTerms: String = ""

    fun configurePrivacy(strictOffline: Boolean, sanitizePii: Boolean, customTerms: String) {
        strictOfflineMode = strictOffline
        piiSanitizerEnabled = sanitizePii
        piiCustomTerms = customTerms
    }

    fun inspectOutboundPayload(sampleQuery: String, profile: ContextProfile): SanitizedPayloadResult {
        val raw = "Profile summary: Age ${profile.exactAge}, baseline ${profile.baselineCycleLength}d, lifestyle: ${profile.lifestyleNotes}\nUser query: $sampleQuery"
        return if (piiSanitizerEnabled) {
            PiiSanitizer.sanitize(raw, profile, piiCustomTerms)
        } else {
            SanitizedPayloadResult(raw, emptyList())
        }
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            if (strictOfflineMode) {
                throw java.io.IOException("Outbound request blocked by Strict Offline / Air-Gap Mode.")
            }
            chain.proceed(chain.request())
        }
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val mediaJson = "application/json; charset=utf-8".toMediaType()

    /**
     * Parses a recommended replacement Gemini model ID from HTTP 404 deprecation responses.
     */
    internal fun extractRecommendedModel(errorBody: String, currentModel: String): String? {
        val matches = Regex("""models/([a-zA-Z0-9._-]+)""").findAll(errorBody)
            .map { it.groupValues[1].trimEnd('.', ',', '"', '\'') }
            .filter { !it.equals(currentModel.removePrefix("models/"), ignoreCase = true) }
            .toList()
        return matches.firstOrNull { it.contains("flash-lite", ignoreCase = true) }
            ?: matches.firstOrNull { it.contains("flash", ignoreCase = true) }
            ?: matches.firstOrNull()
    }

    /**
     * Condenses API error JSON payloads into crisp, readable 1–2 line messages.
     */
    internal fun formatCompactError(providerLabel: String, httpCode: Int, rawBody: String): String {
        val parsedMsg = runCatching {
            val root = json.parseToJsonElement(rawBody).jsonObject
            root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
                ?: root["message"]?.jsonPrimitive?.contentOrNull
        }.getOrNull()
        val msg = (parsedMsg ?: rawBody)
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(190)
        return "$providerLabel HTTP $httpCode: $msg"
    }

    /**
     * Picks the single highest-value fast model available on the user's account.
     */
    fun selectBestModel(provider: AiProvider, availableModels: List<String>): String {
        if (availableModels.isEmpty()) return provider.defaultModel
        val priorities = when (provider) {
            AiProvider.GEMINI -> listOf("gemini-3.5-flash-lite", "gemini-3.5-flash", "gemini-3-flash-preview", "flash-lite", "flash", "pro")
            AiProvider.OPENAI -> listOf("gpt-6-luna", "gpt-6.1-terra", "gpt-5-mini", "gpt-4o-mini", "luna", "mini")
            AiProvider.OPENROUTER -> listOf("google/gemini-3.5-flash-lite", "openai/gpt-6-luna", "flash-lite", "luna", "mini")
        }
        for (p in priorities) {
            availableModels.firstOrNull { it.contains(p, ignoreCase = true) }?.let { return it }
        }
        return availableModels.first()
    }

    suspend fun fetchAvailableModels(
        provider: AiProvider,
        apiKey: String,
        customBaseUrl: String = ""
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter your API key first."))
        val key = apiKey.filterNot(Char::isWhitespace)
        runCatching {
            val discovered = when (provider) {
                AiProvider.GEMINI -> fetchGeminiModels(key)
                AiProvider.OPENAI -> fetchOpenAiCompatibleModels(
                    endpoint = buildModelsEndpoint(customBaseUrl, "https://api.openai.com/v1/models"),
                    apiKey = key
                )
                AiProvider.OPENROUTER -> fetchOpenAiCompatibleModels(
                    endpoint = buildModelsEndpoint(customBaseUrl, "https://openrouter.ai/api/v1/models"),
                    apiKey = key
                )
            }
            if (discovered.isEmpty()) error("No chat-capable models returned for this key.")
            discovered
        }
    }

    private fun buildModelsEndpoint(customBaseUrl: String, defaultUrl: String): String {
        if (customBaseUrl.isBlank()) return defaultUrl
        val base = customBaseUrl.trim().trimEnd('/')
        return when {
            base.endsWith("/models") -> base
            base.endsWith("/chat/completions") -> base.removeSuffix("/chat/completions") + "/models"
            else -> "$base/models"
        }
    }

    private fun fetchGeminiModels(apiKey: String): List<String> {
        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models?pageSize=100")
            .header("x-goog-api-key", apiKey)
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error(formatCompactError("Gemini", resp.code, raw))
            val arr = json.parseToJsonElement(raw).jsonObject["models"]?.jsonArray ?: return emptyList()
            return arr.mapNotNull { el ->
                val obj = el.jsonObject
                val name = obj["name"]?.jsonPrimitive?.contentOrNull?.removePrefix("models/") ?: return@mapNotNull null
                val methods = obj["supportedGenerationMethods"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
                val usable = (methods.isEmpty() || "generateContent" in methods) &&
                    name.startsWith("gemini", ignoreCase = true) &&
                    !name.contains("embedding", ignoreCase = true) &&
                    !name.contains("imagen", ignoreCase = true) &&
                    !name.contains("veo", ignoreCase = true) &&
                    !name.contains("tts", ignoreCase = true) &&
                    !name.contains("audio", ignoreCase = true)
                if (usable) name else null
            }.distinct().sortedWith(
                compareByDescending<String> { it.contains("3.5-flash-lite", ignoreCase = true) }
                    .thenByDescending { it.contains("flash-lite", ignoreCase = true) }
                    .thenByDescending { it.contains("3.5", ignoreCase = true) }
                    .thenByDescending { it.contains("flash", ignoreCase = true) }
                    .thenBy { it }
            ).take(20)
        }
    }

    private fun fetchOpenAiCompatibleModels(endpoint: String, apiKey: String): List<String> {
        val req = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $apiKey")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error(formatCompactError("API", resp.code, raw))
            val arr = json.parseToJsonElement(raw).jsonObject["data"]?.jsonArray ?: return emptyList()
            return arr.mapNotNull { el ->
                val id = el.jsonObject["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val skip = listOf("whisper", "tts", "dall-e", "embedding", "moderation", "audio", "realtime", "sora").any { id.contains(it, ignoreCase = true) }
                if (!skip) id else null
            }.distinct().sortedWith(
                compareByDescending<String> { it.equals("gpt-6-luna", ignoreCase = true) }
                    .thenByDescending { it.contains("gpt-6", ignoreCase = true) }
                    .thenByDescending { it.contains("flash-lite", ignoreCase = true) }
                    .thenByDescending { it.contains("mini", ignoreCase = true) }
                    .thenBy { it }
            ).take(24)
        }
    }

    suspend fun testConnection(
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        customBaseUrl: String = ""
    ): Result<AiConnectionTestResult> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalArgumentException("API key is empty."))
        val cleanKey = apiKey.filterNot(Char::isWhitespace)
        val cleanModel = modelId.trim().removePrefix("models/").ifBlank { provider.defaultModel }
        runCatching {
            val (raw, usedModel) = dispatchProviderWithFallback(
                provider = provider,
                apiKey = cleanKey,
                modelId = cleanModel,
                customBaseUrl = customBaseUrl,
                systemPrompt = "Reply ONLY with JSON: {\"replyText\":\"Connected\"}",
                userPrompt = "Ping"
            )
            if (raw.isBlank()) error("Empty response from provider.")
            val autoSwitched = if (!usedModel.equals(cleanModel, ignoreCase = true)) cleanModel else null
            val msg = if (autoSwitched != null) {
                "Connected via $usedModel (auto-upgraded from retired $autoSwitched)"
            } else {
                "Connected to ${provider.displayName} • $usedModel"
            }
            AiConnectionTestResult(message = msg, resolvedModelId = usedModel, autoSwitchedFrom = autoSwitched)
        }.recoverCatching { err ->
            val friendly = when (err) {
                is java.net.UnknownHostException -> "No internet or DNS lookup failed (${err.message ?: "UnknownHostException"})"
                is java.net.SocketTimeoutException -> "Timed out after 35s waiting for ${provider.displayName} (${cleanModel}) — try a faster model or retry"
                is javax.net.ssl.SSLHandshakeException -> "Secure TLS connection failed (${err.message ?: "SSLHandshakeException"})"
                is java.net.ConnectException -> "Could not reach ${provider.displayName} server (${err.message ?: "ConnectException"})"
                else -> err.message?.takeIf { it.isNotBlank() } ?: err::class.simpleName.orEmpty()
            }
            throw IllegalStateException(friendly, err)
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
        val cleanModel = modelId.trim().removePrefix("models/").ifBlank { provider.defaultModel }
        val ageRange = AdaptiveCyclePredictor.clinicalNormalRangeForAge(profile.exactAge)
        val waterCups = AdaptiveCyclePredictor.recommendedHydrationCups(profile.weightKg)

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
            You are Kalā, a warm, empathetic, clinically grounded (ACOG/FIGO/endocrine physiology) menstrual health, lunar rhythm, and care-companion AI.
            Format `replyText` using clean Markdown (**bold** key takeaways, *italic* gentle emphasis, • bullet lists, short scannable sections, tasteful emojis).
            You can answer ANY question about periods, cycle length shifts, clots, PMS/PMDD, pain relief, hormones, sleep, nutrition, stress, mood, study/work pacing, future-date forecasts, or thoughtful partner ideas — AND extract/lodge 1 or MORE structured in-app actions whenever the user reports events or requests updates!
            Return ONLY valid JSON:
            {
              "replyText": "Gemini/ChatGPT-quality warm, personalized Markdown response",
              "actions": [
                {
                  "actionType": "LOG_DAY_ONE_AND_SYMPTOMS" | "LOG_BLEED_END" | "LOG_PRE_BLEED_CRAMPS" | "LOG_SYMPTOMS_ONLY" | "ADJUST_PREDICTION" | "UPDATE_CONTEXT_PROFILE" | "OPEN_SCREEN" | "SET_HOME_DATE" | "ADVICE_ONLY",
                  "dayOffsetFromToday": integer (-60..60; e.g. -1 yesterday, 0 today, +5 five days ahead for SET_HOME_DATE),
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
                  "targetScreen": "CALENDAR" | "INSIGHTS" | "LUNAR" | "BREATHING" | "SHARE" | "DOCTOR_BRIEF" | "LOGGER" | "PROFILE" | "AI_SETUP" | null,
                  "profileExactAge": integer or null,
                  "profileWeightKg": float or null,
                  "profileHeightCm": integer or null,
                  "profileDistance": "IN_PERSON" | "LONG_DISTANCE" | null,
                  "profileLengthensUnderStress": true/false or null,
                  "profileLifestyleNotes": string or null,
                  "profileComfortFoods": string or null,
                  "profileCalmingHabits": string or null,
                  "profileThingsToAvoid": string or null,
                  "profileAffectionStyle": string or null,
                  "profileAiSummary": string or null,
                  "autoLodge": true if unambiguous daily symptom/mood/sleep/hydration log, false for Day 1/profile/prediction changes,
                  "summaryLabel": "concise 1-line summary of this action"
                }
              ]
            }
            Live Context:
            - Mode: ${profile.mode.label} | Distance: ${profile.distance.label} | Age: ${profile.exactAge} (FIGO normal range: ${ageRange.first}–${ageRange.last}d)
            - Body & Hydration: ${profile.weightKg.toInt()} kg, ${profile.heightCm} cm | Daily goal: $waterCups cups (~${String.format("%.1f L", AdaptiveCyclePredictor.recommendedHydrationMl(profile.weightKg) / 1000f)})
            - Today: ${LocalDate.ofEpochDay(todayEpochDay)} | Cycle Day ${prediction.currentCycleDay} (${prediction.activePhase.title})
            - Next Phase Window: ${LocalDate.ofEpochDay(prediction.predictedNextStartEpochDay)} (${prediction.daysUntilNextPeriod}d), Earlier=${LocalDate.ofEpochDay(prediction.earlierBaselineEpochDay)}, StressExt=${LocalDate.ofEpochDay(prediction.stressExtendedEpochDay)}
            - Adaptive Baseline: ${prediction.expectedCycleLength}d (Bleed ${prediction.expectedBleedLength}d, IQR ±${prediction.iqrDays}d) | Stress lengthens: ${profile.lengthensUnderStress}
            - Lifestyle & Story: ${profile.lifestyleNotes} | ${profile.rawContextStory}
            - Comfort: ${profile.comfortFoodsAndDrinks} | Calming: ${profile.calmingHabits} | Affection: ${profile.preferredAffectionStyle}
            - STRICT COMMUNICATION GUARDRAILS (ALWAYS RESPECT): ${profile.thingsToAvoid}
            - Today's log: ${todayLog?.let { "Flow=${it.flow.label}, Cramps=${it.crampIntensity}/10, Energy=${it.energyLevel}/5, Stress=${it.stressLevel}/5, Water=${it.hydrationCups} cups, Sleep=${it.sleepHours}h, Clots=${it.clotCount}" } ?: "None yet"}
            - Moon: ${lunar.tithiName} (${lunar.phaseDisplayName}, ${lunar.illuminationPercent}% lit)
            - Recent 6 cycles: $recentCycleSummary
            ${if (historyText.isNotBlank()) "Conversation History:\n$historyText" else ""}
            Rules:
            1. Speak naturally like a thoughtful expert companion tailored specifically to the profile above; respect every guardrail under "thingsToAvoid".
            2. For compound updates ("cramps yesterday, bleeding started tonight"), emit MULTIPLE items inside "actions".
            3. If asking about a past/future date (e.g. "+5 days" or "Dec 28"), emit SET_HOME_DATE with dayOffsetFromToday AND explain that day richly in replyText.
            4. Set "autoLodge": true ONLY for simple daily symptom/mood/sleep/hydration logs; set false for Day 1 shifts, profile edits, or prediction changes.
            5. Never diagnose; calmly suggest checking with a clinician only when clinical red flags recur.
        """.trimIndent()

        runCatching {
            val (rawText, usedModel) = dispatchProviderWithFallback(
                provider, apiKey.trim(), cleanModel, customBaseUrl, systemPrompt, query
            )
            val cleaned = extractJsonObject(rawText)
            val parsed = runCatching {
                json.decodeFromString<CloudStructuredEnvelope>(cleaned)
            }.getOrElse {
                // Graceful fallback: if the model replied conversationally in Markdown instead of JSON, display it cleanly!
                return@runCatching AiAssistantResponse(
                    replyText = rawText.trim().ifBlank { "I heard you — feel free to share a bit more detail!" },
                    proposedActions = emptyList(),
                    sourceLabel = "${provider.displayName} • $usedModel"
                )
            }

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
                        profileWeightKg = parsed.profileWeightKg,
                        profileHeightCm = parsed.profileHeightCm,
                        profileDistance = parsed.profileDistance,
                        profileLengthensUnderStress = parsed.profileLengthensUnderStress,
                        profileLifestyleNotes = parsed.profileLifestyleNotes,
                        profileComfortFoods = parsed.profileComfortFoods,
                        profileCalmingHabits = parsed.profileCalmingHabits,
                        profileThingsToAvoid = parsed.profileThingsToAvoid,
                        profileAffectionStyle = parsed.profileAffectionStyle,
                        profileAiSummary = parsed.profileAiSummary,
                        autoLodge = parsed.actionType == "LOG_SYMPTOMS_ONLY",
                        summaryLabel = parsed.summaryLabel
                    )
                )
            } else emptyList()

            val mappedActions = rawItems.mapNotNull { item ->
                if (item.actionType == "ADVICE_ONLY") return@mapNotNull null
                val type = runCatching { ProposedActionType.valueOf(item.actionType) }
                    .getOrDefault(ProposedActionType.LOG_SYMPTOMS_ONLY)
                val updatedProf = if (type == ProposedActionType.UPDATE_CONTEXT_PROFILE) {
                    val age = item.profileExactAge?.coerceIn(13, 60) ?: profile.exactAge
                    profile.copy(
                        exactAge = age,
                        weightKg = item.profileWeightKg?.coerceIn(32f, 130f) ?: profile.weightKg,
                        heightCm = item.profileHeightCm?.coerceIn(130, 200) ?: profile.heightCm,
                        ageRange = age.toString(),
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

                val targetDay = todayEpochDay + item.dayOffsetFromToday.coerceIn(-60, 60)
                AiProposedAction(
                    actionType = type,
                    targetEpochDay = targetDay.coerceAtMost(todayEpochDay),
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
                    jumpToEpochDay = if (type == ProposedActionType.SET_HOME_DATE) targetDay else null,
                    autoLodgeEligible = item.autoLodge && type == ProposedActionType.LOG_SYMPTOMS_ONLY,
                    summaryLabel = item.summaryLabel.ifBlank { "Apply AI update" }
                )
            }

            AiAssistantResponse(
                replyText = parsed.replyText.ifBlank { "I reviewed that for you—see the actions below." },
                proposedActions = mappedActions,
                sourceLabel = "${provider.displayName} • $usedModel"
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
        val cleanModel = modelId.trim().removePrefix("models/").ifBlank { provider.defaultModel }
        val systemPrompt = """
            Extract a structured wellness & lifestyle context profile from the user's description.
            Return ONLY JSON:
            {
              "replyText": "",
              "profileExactAge": integer (else ${baseProfile.exactAge}),
              "profileWeightKg": float (else ${baseProfile.weightKg}),
              "profileHeightCm": integer (else ${baseProfile.heightCm}),
              "profileDistance": "IN_PERSON" or "LONG_DISTANCE",
              "profileLengthensUnderStress": true/false,
              "profileLifestyleNotes": "concise summary of study/exam/work/sleep context",
              "profileComfortFoods": "comma-separated favorite drinks/foods",
              "profileCalmingHabits": "comma-separated calming habits",
              "profileThingsToAvoid": "comma-separated triggers/things to avoid",
              "profileAffectionStyle": "preferred affection/support style",
              "newBaselineLength": integer or null,
              "profileAiSummary": "1 concise scientific sentence explaining how Kalā calibrated predictions, stress buffer & hydration for this profile"
            }
        """.trimIndent()

        runCatching {
            val (raw, _) = dispatchProviderWithFallback(provider, apiKey.trim(), cleanModel, customBaseUrl, systemPrompt, rawText)
            val parsed = json.decodeFromString<CloudStructuredEnvelope>(extractJsonObject(raw))
            val age = parsed.profileExactAge?.coerceIn(13, 60) ?: baseProfile.exactAge
            val wt = parsed.profileWeightKg?.coerceIn(32f, 130f) ?: baseProfile.weightKg
            val ht = parsed.profileHeightCm?.coerceIn(130, 200) ?: baseProfile.heightCm
            baseProfile.copy(
                exactAge = age,
                weightKg = wt,
                heightCm = ht,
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
                    ?: "Age $age, ${wt.toInt()} kg calibrated for ${parsed.profileLifestyleNotes ?: "daily rhythm"}."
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

        val cleanModel = modelId.trim().removePrefix("models/").ifBlank { provider.defaultModel }
        val systemPrompt = """
            Generate daily cycle-aware wisdom, a science-backed endocrine/cycle fact, a general life-rhythm insight, and 3 warm short check-in messages for today.
            Return ONLY JSON:
            {
              "todayTip": "2-sentence practical wellness/care tip for today",
              "cycleFact": "2-sentence science-backed hormone or physiology fact relevant to today's phase",
              "lifeRhythmInsight": "2-sentence life-rhythm insight tailored to age ${profile.exactAge}, weight ${profile.weightKg.toInt()} kg & lifestyle (${profile.lifestyleNotes})",
              "checkInTone1": "short label",
              "checkInMsg1": "short natural message",
              "checkInTone2": "short label",
              "checkInMsg2": "short natural message",
              "checkInTone3": "short label",
              "checkInMsg3": "short natural message"
            }
            Context: Mode=${profile.mode.label}, Distance=${profile.distance.label}, Age=${profile.exactAge}, Weight=${profile.weightKg.toInt()}kg, CycleDay=${prediction.currentCycleDay} (${prediction.activePhase.title}), Moon=${lunar.tithiName}, Comfort=${profile.comfortFoodsAndDrinks}, Lifestyle=${profile.lifestyleNotes}.
        """.trimIndent()

        runCatching {
            val (raw, usedModel) = dispatchProviderWithFallback(provider, apiKey.trim(), cleanModel, customBaseUrl, systemPrompt, "Generate today's wisdom bundle.")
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
                sourceLabel = "${provider.displayName} • $usedModel",
                generatedEpochDay = todayEpochDay
            )
        }.getOrElse { fallback }
    }

    /**
     * Generates deeply personalized, magazine-editorial bullets for the Share Summary card
     * using live cycle history, unlogged gaps, age, weight, and lifestyle stressors.
     */
    suspend fun generateShareSummaryAnalysis(
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        customBaseUrl: String,
        cycles: List<CycleRecord>,
        variability: CycleVariabilitySummary,
        prediction: CyclePrediction,
        profile: ContextProfile,
        todayEpochDay: Long
    ): ShareSummaryAnalysis = withContext(Dispatchers.IO) {
        val local = CareKnowledgeEngine.buildLocalShareAnalysis(cycles, variability, prediction, profile, todayEpochDay)
        if (apiKey.isBlank()) return@withContext local

        val cleanModel = modelId.trim().removePrefix("models/").ifBlank { provider.defaultModel }
        val rowsText = local.cycleRows.joinToString("; ") { "${it.rangeLabel}: ${it.durationLabel} (${it.badgeText})" }
        val ageRange = AdaptiveCyclePredictor.clinicalNormalRangeForAge(profile.exactAge)
        val waterMl = AdaptiveCyclePredictor.recommendedHydrationMl(profile.weightKg)
        val systemPrompt = """
            You are writing concise, calming, clinically grounded copy for a beautiful vertical "Cycle Summary" graphic card.
            Return ONLY JSON:
            {
              "title": "Cycle Summary",
              "whyNormalTitle": "Why It Is Normal",
              "whyNormalBullets": ["3 short crisp bullets max 11 words each referencing actual numbers, age ${profile.exactAge} range ${ageRange.first}–${ageRange.last}d, and lifestyle context"],
              "homeHelpTitle": "What Helps at Home",
              "homeHelpBullets": ["4 short actionable bullets max 12 words each referencing walk/yoga, morning sunlight, hydration (~${String.format("%.1fL", waterMl / 1000f)}), 7-8h sleep, and doctor threshold"]
            }
            Keep bullets ultra-clean, soothing, non-alarmist, and medically accurate.
        """.trimIndent()
        val userPrompt = "Age: ${profile.exactAge}, Weight: ${profile.weightKg.toInt()} kg, Height: ${profile.heightCm} cm, Lifestyle: ${profile.lifestyleNotes}, Story: ${profile.rawContextStory}, Cycles: $rowsText, Avg: ${variability.averageLength}d, Baseline: ${profile.baselineCycleLength}d, StressShift: ${variability.stressShiftDays}d"

        runCatching {
            val (raw, usedModel) = dispatchProviderWithFallback(provider, apiKey.trim(), cleanModel, customBaseUrl, systemPrompt, userPrompt)
            val parsed = json.decodeFromString<CloudShareAnalysisResponse>(extractJsonObject(raw))
            local.copy(
                title = parsed.title.ifBlank { local.title },
                whyNormalTitle = parsed.whyNormalTitle.ifBlank { local.whyNormalTitle },
                whyNormalBullets = parsed.whyNormalBullets.filter { it.isNotBlank() }.take(4).ifEmpty { local.whyNormalBullets },
                homeHelpTitle = parsed.homeHelpTitle.ifBlank { local.homeHelpTitle },
                homeHelpBullets = parsed.homeHelpBullets.filter { it.isNotBlank() }.take(4).ifEmpty { local.homeHelpBullets },
                sourceLabel = "${provider.displayName} • $usedModel",
                isAiGenerated = true
            )
        }.getOrElse { local }
    }

    private fun dispatchProviderWithFallback(
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        customBaseUrl: String,
        systemPrompt: String,
        userPrompt: String
    ): Pair<String, String> {
        if (strictOfflineMode) {
            throw java.io.IOException("Strict Offline Mode is ON — outbound AI request blocked locally.")
        }
        val safeSys = if (piiSanitizerEnabled) PiiSanitizer.sanitize(systemPrompt, customTermsCsv = piiCustomTerms).sanitizedText else systemPrompt
        val safeUsr = if (piiSanitizerEnabled) PiiSanitizer.sanitize(userPrompt, customTermsCsv = piiCustomTerms).sanitizedText else userPrompt
        return when (provider) {
            AiProvider.GEMINI -> callGeminiWithAutoFallback(apiKey, modelId, safeSys, safeUsr)
            AiProvider.OPENAI -> {
                val raw = callOpenAiCompatible(
                    providerLabel = "OpenAI",
                    endpoint = customBaseUrl.ifBlank { "https://api.openai.com/v1/chat/completions" },
                    apiKey = apiKey,
                    modelId = modelId,
                    systemPrompt = safeSys,
                    userPrompt = safeUsr,
                    extraHeaders = emptyMap()
                )
                raw to modelId
            }
            AiProvider.OPENROUTER -> {
                val raw = callOpenAiCompatible(
                    providerLabel = "OpenRouter",
                    endpoint = customBaseUrl.ifBlank { "https://openrouter.ai/api/v1/chat/completions" },
                    apiKey = apiKey,
                    modelId = modelId,
                    systemPrompt = safeSys,
                    userPrompt = safeUsr,
                    extraHeaders = mapOf(
                        "HTTP-Referer" to "https://github.com/SenseGamein1/Kala",
                        "X-Title" to "Kala Lunar Companion"
                    )
                )
                raw to modelId
            }
        }
    }

    /**
     * Calls Gemini preferring the late-2026 Interactions API (`store: false`, no custom temperature),
     * falls back cleanly to `generateContent`, and auto-retries once on HTTP 404 with a live discovered model.
     */
    private fun callGeminiWithAutoFallback(
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        userPrompt: String
    ): Pair<String, String> {
        val clean = modelId.removePrefix("models/")
        val firstAttempt = callGeminiSingleModel(apiKey, clean, systemPrompt, userPrompt)
        if (firstAttempt.isSuccess) return firstAttempt.getOrThrow() to clean

        val err = firstAttempt.exceptionOrNull()!!
        val errMsg = err.message.orEmpty()
        val isModelNotFound = errMsg.contains("404") ||
            errMsg.contains("no longer available", ignoreCase = true) ||
            errMsg.contains("NOT_FOUND", ignoreCase = true)

        if (!isModelNotFound) throw err

        val fallbackModel = extractRecommendedModel(errMsg, clean)
            ?: runCatching { fetchGeminiModels(apiKey).firstOrNull { !it.equals(clean, ignoreCase = true) } }.getOrNull()
            ?: AiProvider.GEMINI.defaultModel.takeIf { !it.equals(clean, ignoreCase = true) }
            ?: throw err

        val retryAttempt = callGeminiSingleModel(apiKey, fallbackModel, systemPrompt, userPrompt)
        return retryAttempt.getOrThrow() to fallbackModel
    }

    private fun callGeminiSingleModel(
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        userPrompt: String
    ): Result<String> {
        // 1. Try Gemini Interactions API first (recommended for gemini-3.5+ models; store=false keeps wellness data private)
        val useInteractionsFirst = modelId.startsWith("gemini-3", ignoreCase = true)
        if (useInteractionsFirst) {
            val interResult = callGeminiInteractions(apiKey, modelId, systemPrompt, userPrompt)
            if (interResult.isSuccess) return interResult
            val errMsg = interResult.exceptionOrNull()?.message.orEmpty()
            // If the model itself returned 404 (not endpoint missing), pass straight through so auto-upgrade runs
            if (errMsg.contains("no longer available", ignoreCase = true) || errMsg.contains("is not found", ignoreCase = true)) {
                return interResult
            }
        }
        // 2. Clean stateless generateContent fallback (omit temperature on 3.5 / flash-lite models)
        return callGeminiGenerateContent(apiKey, modelId, systemPrompt, userPrompt)
    }

    private fun callGeminiInteractions(
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        userPrompt: String
    ): Result<String> = runCatching {
        val url = "https://generativelanguage.googleapis.com/v1beta/interactions"
        val bodyObj = buildJsonObject {
            put("model", modelId)
            put("store", false)
            put("input", "$systemPrompt\n\nUser request:\n$userPrompt")
            putJsonObject("generation_config") {
                put("response_mime_type", "application/json")
            }
        }
        val req = Request.Builder()
            .url(url)
            .header("x-goog-api-key", apiKey)
            .post(bodyObj.toString().toRequestBody(mediaJson))
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error(formatCompactError("Gemini", resp.code, raw))
            val root = json.parseToJsonElement(raw).jsonObject
            root["output_text"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let { return@runCatching it }
            val fromOutputs = root["outputs"]?.jsonArray?.lastOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
            if (!fromOutputs.isNullOrBlank()) return@runCatching fromOutputs
            val fromSteps = root["steps"]?.jsonArray?.lastOrNull()?.jsonObject?.get("content")?.jsonArray
                ?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull }
                ?.joinToString("")
            if (!fromSteps.isNullOrBlank()) return@runCatching fromSteps
            error("Gemini returned an empty interaction response.")
        }
    }

    /**
     * Generates live AI-personalized quick-glance tile blurbs for Home's visual emoji cards.
     */
    suspend fun generateQuickGlanceInsights(
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        customBaseUrl: String,
        prediction: CyclePrediction,
        profile: ContextProfile,
        todayLog: DailyLogRecord?,
        lunar: LunarSnapshot
    ): Result<Map<String, Pair<String, String>>> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalStateException("No key"))
        val cleanModel = modelId.trim().removePrefix("models/").ifBlank { provider.defaultModel }
        val systemPrompt = """
            Generate concise, empathetic, personalized quick-glance card content for today's cycle dashboard.
            Return ONLY JSON with exactly these 8 keys, each having "badge" (1-2 words) and "detail" (1-2 warm actionable sentences respecting avoidances: ${profile.thingsToAvoid}):
            {"energy":{"badge":"","detail":""},"mood":{"badge":"","detail":""},"focus":{"badge":"","detail":""},"body":{"badge":"","detail":""},"warmth":{"badge":"","detail":""},"call":{"badge":"","detail":""},"protect":{"badge":"","detail":""},"avoid":{"badge":"","detail":""}}
        """.trimIndent()
        val userPrompt = "Mode=${profile.mode.label}, Distance=${profile.distance.label}, Age=${profile.exactAge}, CycleDay=${prediction.currentCycleDay} (${prediction.activePhase.title}), Moon=${lunar.tithiName}, Lifestyle=${profile.lifestyleNotes}, Comfort=${profile.comfortFoodsAndDrinks}, Habits=${profile.calmingHabits}, Avoid=${profile.thingsToAvoid}, Log=${todayLog?.let { "Flow=${it.flow.label},Cramps=${it.crampIntensity}/10,Energy=${it.energyLevel}/5,Stress=${it.stressLevel}/5" } ?: "None"}"
        runCatching {
            val (raw, _) = dispatchProviderWithFallback(provider, apiKey.trim(), cleanModel, customBaseUrl, systemPrompt, userPrompt)
            val obj = json.parseToJsonElement(extractJsonObject(raw)).jsonObject
            val out = mutableMapOf<String, Pair<String, String>>()
            listOf("energy", "mood", "focus", "body", "warmth", "call", "protect", "avoid").forEach { key ->
                val item = obj[key]?.jsonObject ?: return@forEach
                val badge = item["badge"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val detail = item["detail"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (badge.isNotBlank() && detail.isNotBlank()) out[key] = badge to detail
            }
            if (out.isEmpty()) error("No quick glance keys")
            out
        }
    }

    private fun callGeminiGenerateContent(
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        userPrompt: String
    ): Result<String> = runCatching {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent"
        val omitTemperature = modelId.contains("3.5", ignoreCase = true) || modelId.contains("flash-lite", ignoreCase = true)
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
                if (!omitTemperature) put("temperature", 0.5)
            }
        }
        var req = Request.Builder()
            .url(url)
            .header("x-goog-api-key", apiKey)
            .post(bodyObj.toString().toRequestBody(mediaJson))
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (resp.isSuccessful) {
                val root = json.parseToJsonElement(raw).jsonObject
                return@runCatching root["candidates"]?.jsonArray?.firstOrNull()
                    ?.jsonObject?.get("content")?.jsonObject?.get("parts")?.jsonArray?.firstOrNull()
                    ?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
                    ?: error("Missing text in Gemini response.")
            }
            if (resp.code == 401 || resp.code == 403) {
                // Retry once using query parameter for compatibility with older/express key formats
                req = Request.Builder()
                    .url("$url?key=$apiKey")
                    .post(bodyObj.toString().toRequestBody(mediaJson))
                    .build()
                client.newCall(req).execute().use { retryResp ->
                    val retryRaw = retryResp.body?.string().orEmpty()
                    if (!retryResp.isSuccessful) error(formatCompactError("Gemini", retryResp.code, retryRaw))
                    val root = json.parseToJsonElement(retryRaw).jsonObject
                    return@runCatching root["candidates"]?.jsonArray?.firstOrNull()
                        ?.jsonObject?.get("content")?.jsonObject?.get("parts")?.jsonArray?.firstOrNull()
                        ?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
                        ?: error("Missing text in Gemini response.")
                }
            }
            error(formatCompactError("Gemini", resp.code, raw))
        }
    }

    private fun callOpenAiCompatible(
        providerLabel: String,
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
            if (!resp.isSuccessful) error(formatCompactError(providerLabel, resp.code, raw))
            val root = json.parseToJsonElement(raw).jsonObject
            return root["choices"]?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
                ?: error("Missing content in $providerLabel response.")
        }
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    }
}
