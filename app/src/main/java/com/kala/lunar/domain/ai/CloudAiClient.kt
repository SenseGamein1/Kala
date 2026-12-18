package com.kala.lunar.domain.ai

import com.kala.lunar.domain.model.AiAssistantResponse
import com.kala.lunar.domain.model.AiProposedAction
import com.kala.lunar.domain.model.AiProvider
import com.kala.lunar.domain.model.ClotSize
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.FlowIntensity
import com.kala.lunar.domain.model.LunarSnapshot
import com.kala.lunar.domain.model.ProposedActionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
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
private data class CloudStructuredEnvelope(
    val replyText: String,
    val hasAction: Boolean = false,
    val actionType: String = "ADVICE_ONLY",
    val dayOffsetFromToday: Int = 0,
    val markDayOne: Boolean = false,
    val preBleedSpottingOnly: Boolean = false,
    val flow: String? = null,
    val clotSize: String? = null,
    val clotCount: Int? = null,
    val crampIntensity: Int? = null,
    val energyLevel: Int? = null,
    val stressLevel: Int? = null,
    val moodTags: List<String> = emptyList(),
    val summaryLabel: String = ""
)

@Singleton
class CloudAiClient @Inject constructor() {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val mediaJson = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(
        provider: AiProvider,
        apiKey: String,
        modelId: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalArgumentException("API key is empty"))
        val cleanModel = modelId.ifBlank { provider.defaultModel }
        runCatching {
            val raw = when (provider) {
                AiProvider.GEMINI -> callGemini(
                    apiKey = apiKey.trim(),
                    modelId = cleanModel,
                    systemPrompt = "Reply with JSON {\"replyText\":\"Connected\"}",
                    userPrompt = "Ping"
                )
                AiProvider.OPENROUTER -> callOpenRouter(
                    apiKey = apiKey.trim(),
                    modelId = cleanModel,
                    systemPrompt = "Reply with JSON {\"replyText\":\"Connected\"}",
                    userPrompt = "Ping"
                )
            }
            if (raw.isBlank()) error("Empty response")
            "Connected to $cleanModel"
        }
    }

    suspend fun ask(
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        query: String,
        todayEpochDay: Long,
        prediction: CyclePrediction,
        cycles: List<CycleRecord>,
        profile: ContextProfile,
        lunar: LunarSnapshot
    ): Result<AiAssistantResponse> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalStateException("No API key configured"))
        val cleanModel = modelId.ifBlank { provider.defaultModel }

        val recentCycleSummary = cycles.sortedByDescending { it.startEpochDay }.take(6).joinToString("; ") { c ->
            "Start=${LocalDate.ofEpochDay(c.startEpochDay)}" +
                (c.bleedEndEpochDay?.let { ",BleedDays=${(it - c.startEpochDay) + 1}" } ?: "") +
                (if (c.isIntentionalSkipped) ",Skipped" else "")
        }

        val systemPrompt = """
            You are Kalā, a serene, warm, medically grounded lunar wellness and care-companion assistant.
            Return ONLY valid JSON matching this schema:
            {
              "replyText": "warm concise helpful answer",
              "hasAction": true/false,
              "actionType": "LOG_DAY_ONE_AND_SYMPTOMS" | "LOG_PRE_BLEED_CRAMPS" | "LOG_SYMPTOMS_ONLY" | "ADVICE_ONLY",
              "dayOffsetFromToday": 0 or -1,
              "markDayOne": true/false,
              "preBleedSpottingOnly": true/false,
              "flow": "NONE" | "SPOTTING" | "LIGHT" | "MEDIUM" | "HEAVY" | null,
              "clotSize": "NONE" | "SMALL" | "MEDIUM" | "LARGE" | null,
              "clotCount": integer or null,
              "crampIntensity": 0..10 or null,
              "energyLevel": 1..5 or null,
              "stressLevel": 1..5 or null,
              "moodTags": ["..."],
              "summaryLabel": "short 1-line action label"
            }
            Context:
            - Mode: ${profile.mode.label}, Distance: ${profile.distance.label}
            - Today: ${LocalDate.ofEpochDay(todayEpochDay)} | Cycle Day ${prediction.currentCycleDay} (${prediction.activePhase.title}), Next Window in ${prediction.daysUntilNextPeriod}d
            - Moon: ${lunar.tithiName} (${lunar.phaseDisplayName}, ${lunar.illuminationPercent}% lit)
            - Lifestyle: ${profile.lifestyleNotes} | Comfort: ${profile.comfortFoodsAndDrinks} | Avoid: ${profile.thingsToAvoid}
            - Recent 6 cycles: $recentCycleSummary
            Important: Distinguish pre-bleed cramps/spotting from true Day 1 bleeding. Never diagnose; suggest calm doctor check-ins only if red flags appear.
        """.trimIndent()

        runCatching {
            val rawText = when (provider) {
                AiProvider.GEMINI -> callGemini(apiKey.trim(), cleanModel, systemPrompt, query)
                AiProvider.OPENROUTER -> callOpenRouter(apiKey.trim(), cleanModel, systemPrompt, query)
            }
            val cleaned = extractJsonObject(rawText)
            val parsed = json.decodeFromString<CloudStructuredEnvelope>(cleaned)

            val proposed = if (parsed.hasAction && parsed.actionType != "ADVICE_ONLY") {
                val type = runCatching { ProposedActionType.valueOf(parsed.actionType) }
                    .getOrDefault(ProposedActionType.LOG_SYMPTOMS_ONLY)
                AiProposedAction(
                    actionType = type,
                    targetEpochDay = todayEpochDay + parsed.dayOffsetFromToday.coerceIn(-7, 0),
                    markDayOne = parsed.markDayOne,
                    preBleedSpottingOnly = parsed.preBleedSpottingOnly,
                    flow = parsed.flow?.let { runCatching { FlowIntensity.valueOf(it) }.getOrNull() },
                    clotSize = parsed.clotSize?.let { runCatching { ClotSize.valueOf(it) }.getOrNull() },
                    clotCount = parsed.clotCount,
                    crampIntensity = parsed.crampIntensity?.coerceIn(0, 10),
                    moodTags = parsed.moodTags,
                    energyLevel = parsed.energyLevel?.coerceIn(1, 5),
                    stressLevel = parsed.stressLevel?.coerceIn(1, 5),
                    notesToAppend = query.trim(),
                    summaryLabel = parsed.summaryLabel.ifBlank { "Apply parsed update" }
                )
            } else null

            AiAssistantResponse(
                replyText = parsed.replyText,
                proposedAction = proposed,
                sourceLabel = "${provider.displayName} ($cleanModel)"
            )
        }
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
                put("temperature", 0.4)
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

    private fun callOpenRouter(
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        userPrompt: String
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
        val req = Request.Builder()
            .url("https://openrouter.ai/api/v1/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .header("HTTP-Referer", "https://github.com/kala-lunar")
            .header("X-Title", "Kala Lunar Companion")
            .post(bodyObj.toString().toRequestBody(mediaJson))
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("OpenRouter HTTP ${resp.code}: $raw")
            val root = json.parseToJsonElement(raw).jsonObject
            return root["choices"]?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.content
                ?: error("Missing content in OpenRouter response")
        }
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    }
}
