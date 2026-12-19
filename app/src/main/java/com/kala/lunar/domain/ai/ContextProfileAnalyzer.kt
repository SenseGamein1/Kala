package com.kala.lunar.domain.ai

import com.kala.lunar.domain.model.AppMode
import com.kala.lunar.domain.model.CompanionDistance
import com.kala.lunar.domain.model.ContextProfile

object ContextProfileAnalyzer {

    data class ContextExample(
        val title: String,
        val prompt: String
    )

    val examples: List<ContextExample> = listOf(
        ContextExample(
            title = "NEET / Exam Prep (Long-Distance)",
            prompt = "She is 20 years old, preparing for NEET UG, long indoor study hours, cycles lengthen under exam stress (around 31 days), long-distance right now. Loves ginger tea and dark chocolate, comforted by quiet co-study calls, dislikes rushed advice or loud debates during cramps."
        ),
        ContextExample(
            title = "College & Hostel Rhythm",
            prompt = "21 yo college student, nearby in Bengaluru, 29 day cycle with 5 day bleed. Late sleep schedule, cramps on Day 1–2, loves warm soup and heating pad, prefers gentle hugs and quiet presence, avoid skipping dinner."
        ),
        ContextExample(
            title = "Self-Care & Work Routine",
            prompt = "I am 25 years old, tracking for myself, software engineer with late deadlines, 30 day cycle that stretches under stress. Loves chamomile tea and warm stretches, avoid late caffeine."
        )
    )

    fun analyzeLocally(rawText: String, base: ContextProfile = ContextProfile()): ContextProfile {
        val text = rawText.trim()
        if (text.isBlank()) return base
        val lower = text.lowercase()

        // Mode detection
        val mode = when {
            lower.contains("for myself") || lower.contains("tracking myself") || lower.startsWith("i am ") || lower.startsWith("i'm ") ->
                AppMode.SELF
            lower.contains("she ") || lower.contains("her ") || lower.contains("partner") ->
                AppMode.COMPANION
            else -> base.mode
        }

        // Distance detection
        val distance = when {
            listOf("long-distance", "long distance", "ldr", "different city", "another city", "far away").any { lower.contains(it) } ->
                CompanionDistance.LONG_DISTANCE
            listOf("nearby", "in-person", "in person", "same city", "live together", "meet often").any { lower.contains(it) } ->
                CompanionDistance.IN_PERSON
            else -> base.distance
        }

        // Exact age extraction
        val ageMatch = Regex("""\b(?:age\s*[:=]?\s*|is\s+|am\s+)?(1[3-9]|[2-5][0-9])\s*(?:years?\s*old|yrs?\s*old|yrs?|yo|y\.o\.)?\b""").find(lower)
        val extractedAge = ageMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(13, 60) ?: base.exactAge

        // Weight (kg) & Height (cm) extraction
        val weightMatch = Regex("""\b([3-9]\d|1[0-3]\d)(?:\.\d+)?\s*(?:kg|kgs|kilograms?)\b""").find(lower)
        val extractedWeight = weightMatch?.groupValues?.getOrNull(1)?.toFloatOrNull()?.coerceIn(32f, 130f) ?: base.weightKg
        val heightMatch = Regex("""\b(1[3-9]\d|200)\s*(?:cm|cms)\b""").find(lower)
        val extractedHeight = heightMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(130, 200) ?: base.heightCm

        // Cycle & bleed length extraction
        val cycleLenMatch = Regex("""(\d{2})\s*[-\s]?day\s*cycle""").find(lower)
        val bleedLenMatch = Regex("""(\d)\s*[-\s]?day\s*(?:bleed|period|flow)""").find(lower)
        val baselineCycle = cycleLenMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(21, 45) ?: base.baselineCycleLength
        val baselineBleed = bleedLenMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(2, 9) ?: base.baselineBleedLength

        // Stress sensitivity
        val stressTriggers = listOf("neet", "jee", "upsc", "exam", "stress", "stretch", "delay", "irregular", "deadline", "late", "hostel", "shift")
        val lengthensUnderStress = stressTriggers.any { lower.contains(it) } || base.lengthensUnderStress

        // Lifestyle extraction
        val lifestyleTags = mutableListOf<String>()
        if (lower.contains("neet")) lifestyleTags += "Preparing for NEET"
        else if (lower.contains("jee")) lifestyleTags += "Preparing for JEE"
        else if (lower.contains("upsc")) lifestyleTags += "Preparing for UPSC"
        else if (lower.contains("exam") || lower.contains("prep")) lifestyleTags += "Intense exam preparation"
        if (lower.contains("college") || lower.contains("hostel")) lifestyleTags += "College / hostel routine"
        if (lower.contains("software") || lower.contains("work") || lower.contains("shift")) lifestyleTags += "Demanding work schedule"
        if (lower.contains("indoor") || lower.contains("study")) lifestyleTags += "Long indoor study hours"
        if (lower.contains("late") || lower.contains("sleep") || lower.contains("night")) lifestyleTags += "Late sleep schedule"
        val lifestyleNotes = if (lifestyleTags.isNotEmpty()) lifestyleTags.joinToString(", ") else text.take(120)

        // Comfort foods/drinks
        val comfortClause = Regex("""(?:loves?|likes?|enjoys?|favorite)\s+([^.;!\n]+)""").find(lower)?.groupValues?.getOrNull(1)?.trim()
        val comfortFoods = if (!comfortClause.isNullOrBlank()) {
            comfortClause.replaceFirstChar { it.uppercase() }
        } else base.comfortFoodsAndDrinks

        // Avoidances
        val avoidClause = Regex("""(?:hates?|dislikes?|avoid|doesn't like|does not like)\s+([^.;!\n]+)""").find(lower)?.groupValues?.getOrNull(1)?.trim()
        val avoidances = if (!avoidClause.isNullOrBlank()) {
            avoidClause.replaceFirstChar { it.uppercase() }
        } else base.thingsToAvoid

        // Calming habits
        val calmClause = Regex("""(?:comforted by|calmed by|prefers?)\s+([^.;!\n]+)""").find(lower)?.groupValues?.getOrNull(1)?.trim()
        val calmingHabits = if (!calmClause.isNullOrBlank()) {
            calmClause.replaceFirstChar { it.uppercase() }
        } else base.calmingHabits

        val summaryParts = mutableListOf<String>()
        summaryParts += "Age $extractedAge calibrated"
        if (lengthensUnderStress) summaryParts += "stress-adaptive upper window (+2–3d) enabled"
        if (lifestyleTags.any { it.contains("NEET") || it.contains("exam") || it.contains("study") }) {
            summaryParts += "study-friendly low-pressure care active"
        }
        if (distance == CompanionDistance.LONG_DISTANCE) summaryParts += "long-distance playbooks selected"

        return base.copy(
            mode = mode,
            distance = distance,
            exactAge = extractedAge,
            weightKg = extractedWeight,
            heightCm = extractedHeight,
            ageRange = extractedAge.toString(),
            baselineCycleLength = baselineCycle,
            baselineBleedLength = baselineBleed,
            lengthensUnderStress = lengthensUnderStress,
            lifestyleNotes = lifestyleNotes,
            comfortFoodsAndDrinks = comfortFoods,
            calmingHabits = calmingHabits,
            thingsToAvoid = avoidances,
            rawContextStory = text,
            aiContextSummary = summaryParts.joinToString(" • ").replaceFirstChar { it.uppercase() }
        )
    }
}
