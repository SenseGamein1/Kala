package com.kala.lunar.domain.astronomy

import com.kala.lunar.domain.model.ChandraKalaInsight
import com.kala.lunar.domain.model.CyclePhase
import com.kala.lunar.domain.model.LunarSnapshot
import com.kala.lunar.domain.model.Paksha

/**
 * Classical Chandra Kalā daily focus & Ayurvedic Ritu-Charya engine.
 * Strictly astronomical & poetic wellness framing without any deity references.
 */
object ChandraKalaEngine {

    private data class ZoneSpec(
        val label: String,
        val bodyY: Float,
        val poeticNote: String,
        val affectionCue: String
    )

    // 15 ascending stations from feet (1) to crown (15) for Shukla Paksha;
    // Krishna Paksha descends from crown (1) back to feet (15).
    private val ascendingZones = listOf(
        ZoneSpec(
            label = "Soles & Feet",
            bodyY = 0.94f,
            poeticNote = "A quiet grounding tide awakens at the foundation of the body.",
            affectionCue = "Warm foot soak, soft socks, or a gentle foot rub helps release the day."
        ),
        ZoneSpec(
            label = "Ankles & Heels",
            bodyY = 0.88f,
            poeticNote = "Subtle lunar momentum rises gently from stillness into stride.",
            affectionCue = "Encourage unhurried evening walks and light ankle stretches."
        ),
        ZoneSpec(
            label = "Calves & Shins",
            bodyY = 0.80f,
            poeticNote = "Steady circulation builds resilience and warm endurance.",
            affectionCue = "Warm oil calf massage or elevating tired legs after long sitting hours."
        ),
        ZoneSpec(
            label = "Knees & Joints",
            bodyY = 0.72f,
            poeticNote = "Flexibility and poise guide how tension melts away today.",
            affectionCue = "Offer supportive rest, warm ginger tea, and low-impact mobility."
        ),
        ZoneSpec(
            label = "Thighs & Strength",
            bodyY = 0.64f,
            poeticNote = "Vital energy gathers toward poised confidence and warmth.",
            affectionCue = "Affirm steady progress and ease physical load where possible."
        ),
        ZoneSpec(
            label = "Hips & Lower Core",
            bodyY = 0.56f,
            poeticNote = "Deep pelvic warmth calls for softness and zero rushed pressure.",
            affectionCue = "A warm compress or calm side-by-side rest brings deep comfort."
        ),
        ZoneSpec(
            label = "Waist & Sides",
            bodyY = 0.49f,
            poeticNote = "Emotional receptivity deepens with gentle closeness.",
            affectionCue = "Unhurried hugs or a thoughtful reassuring voice note before sleep."
        ),
        ZoneSpec(
            label = "Navel & Inner Warmth",
            bodyY = 0.44f,
            poeticNote = "Digestive fire and emotional center seek nourishing warmth.",
            affectionCue = "Light warm meals, fennel-cumin tea, and calm evening pacing."
        ),
        ZoneSpec(
            label = "Heart & Chest",
            bodyY = 0.34f,
            poeticNote = "An open, tender clarity favors heartfelt reassurance and listening.",
            affectionCue = "Listen without fixing; send a sincere, unhurried message of appreciation."
        ),
        ZoneSpec(
            label = "Shoulders & Collarbones",
            bodyY = 0.27f,
            poeticNote = "Carried mental load rests along the upper frame today.",
            affectionCue = "Gentle shoulder release or reminding her to drop her shoulders and breathe."
        ),
        ZoneSpec(
            label = "Throat & Voice",
            bodyY = 0.22f,
            poeticNote = "Soft spoken words carry extra warmth and resonance.",
            affectionCue = "Keep tone gentle, warm honey-ginger infusion, and calm conversation."
        ),
        ZoneSpec(
            label = "Hands, Wrists & Palms",
            bodyY = 0.52f,
            poeticNote = "Tactile sensitivity gathers in the fingertips and palms.",
            affectionCue = "Hold hands unhurriedly, warm palm press, or a small handwritten note."
        ),
        ZoneSpec(
            label = "Lips & Expression",
            bodyY = 0.16f,
            poeticNote = "Playful tenderness and quiet smiles feel effortless today.",
            affectionCue = "Warm compliments, light humor, and affectionate closeness."
        ),
        ZoneSpec(
            label = "Forehead & Brow",
            bodyY = 0.10f,
            poeticNote = "Mental clarity peaks just before fullness—protect against overthinking.",
            affectionCue = "Temple calm, dim evening screens, and quiet shared silence."
        ),
        ZoneSpec(
            label = "Crown & Whole-Body Radiance",
            bodyY = 0.05f,
            poeticNote = "Full illumination or deep stillness marks the peak of the lunar arc.",
            affectionCue = "Gentle forehead kiss, deep calm breathing, and celebrating the moment."
        )
    )

    fun insightFor(snapshot: LunarSnapshot, cyclePhase: CyclePhase): ChandraKalaInsight {
        val idx = (snapshot.tithiNumberInPaksha - 1).coerceIn(0, 14)
        val spec = if (snapshot.paksha == Paksha.SHUKLA) {
            ascendingZones[idx]
        } else {
            // Descending from crown (idx 0 -> 14) back down to feet (idx 14 -> 0)
            ascendingZones[14 - idx]
        }

        val directionLabel = if (snapshot.paksha == Paksha.SHUKLA) {
            "Ascending (${snapshot.tithiNumberInPaksha}/15 Shukla)"
        } else {
            "Descending (${snapshot.tithiNumberInPaksha}/15 Krishna)"
        }

        val (nourishment, movement) = rituCharyaForPhase(cyclePhase, snapshot.paksha)

        return ChandraKalaInsight(
            tithiNumberInPaksha = snapshot.tithiNumberInPaksha,
            paksha = snapshot.paksha,
            focusZoneLabel = spec.label,
            normalizedBodyY = spec.bodyY,
            zoneHighlightSide = directionLabel,
            poeticContext = spec.poeticNote,
            affectionateNote = spec.affectionCue,
            rituCharyaNourishment = nourishment,
            rituCharyaMovement = movement
        )
    }

    private fun rituCharyaForPhase(phase: CyclePhase, paksha: Paksha): Pair<String, String> {
        val lunarTea = if (paksha == Paksha.SHUKLA) "rose-fennel or cardamom infusion" else "ginger-tulsi or warm cinnamon tea"
        return when (phase) {
            CyclePhase.MENSTRUAL -> Pair(
                "Warm, iron-rich, easy-to-digest comfort foods (moong khichdi, dates, soaked raisins, $lunarTea). Minimize iced drinks.",
                "Deep rest, restorative child's pose or supine butterfly, and warm heating pad over lower abdomen."
            )
            CyclePhase.FOLLICULAR -> Pair(
                "Fresh steamed greens, sprouted lentils, sesame seeds, berries, and $lunarTea to nourish rising vitality.",
                "Brisk morning sunlight walk, light strength flow, and creative deep-focus blocks."
            )
            CyclePhase.OVULATORY -> Pair(
                "Cooling hydrating foods (cucumber, coconut water, pomegranate, pumpkin seeds) paired with $lunarTea.",
                "Social walks, rhythmic cardio, or upbeat shared evening activity."
            )
            CyclePhase.LUTEAL -> Pair(
                "Magnesium & B6-rich grounding foods (roasted makhana, dark chocolate, bananas, warm oats, $lunarTea).",
                "Slow evening stretching, 4-7-8 breathwork, and early wind-down away from blue light."
            )
        }
    }
}
