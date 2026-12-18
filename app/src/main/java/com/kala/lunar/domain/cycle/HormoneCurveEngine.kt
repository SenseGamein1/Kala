package com.kala.lunar.domain.cycle

import com.kala.lunar.domain.model.HormonePoint
import kotlin.math.exp
import kotlin.math.pow

object HormoneCurveEngine {

    fun generateCurve(cycleLength: Int, bleedLength: Int): List<HormonePoint> {
        val len = cycleLength.coerceIn(21, 45)
        val ovDay = (len - 14).coerceIn(bleedLength + 3, len - 7).toDouble()

        return (1..len).map { day ->
            val d = day.toDouble()
            // Estrogen: low during menses, sharp primary peak right before ovulation (ovDay - 1.5), secondary luteal plateau around ovDay + 6
            val estrogenPrimary = 0.88 * exp(-((d - (ovDay - 1.2)) / 2.6).pow(2))
            val estrogenSecondary = 0.44 * exp(-((d - (ovDay + 6.5)) / 4.2).pow(2))
            val estrogenBase = 0.12
            val estrogen = (estrogenBase + estrogenPrimary + estrogenSecondary).coerceIn(0.08, 0.98).toFloat()

            // Progesterone: minimal before ovulation, dominant broad dome peaking mid-luteal (ovDay + 6.5)
            val progesterone = if (d < ovDay - 1.0) {
                0.08f
            } else {
                (0.08 + 0.84 * exp(-((d - (ovDay + 6.5)) / 4.4).pow(2))).coerceIn(0.08, 0.95).toFloat()
            }

            // LH Surge: tight spike peaking around ovDay - 0.5
            val lh = (0.07 + 0.90 * exp(-((d - (ovDay - 0.4)) / 1.05).pow(2))).coerceIn(0.06, 0.98).toFloat()

            val (mood, energy, tip) = when {
                day <= bleedLength -> Triple(
                    "Inward & tender",
                    "Restorative / Low",
                    "Keep warmth close, reduce decision fatigue, and hydrate with warm infusions."
                )
                day < ovDay - 4 -> Triple(
                    "Clear & optimistic",
                    "Steadily rising",
                    "Estrogen climbs cleanly—ideal for focused learning, planning, and light movement."
                )
                day <= ovDay + 1 -> Triple(
                    "Warm, open & expressive",
                    "Peak vitality",
                    "Estrogen and LH crest together; great window for deeper talks or active dates."
                )
                day < len - 4 -> Triple(
                    "Steady & grounded",
                    "Calm / Moderate",
                    "Progesterone brings a soothing inward rhythm; prioritize steady meals and early sleep."
                )
                else -> Triple(
                    "Sensitive & needing softness",
                    "Tapering / Delicate",
                    "Hormones dip toward renewal—buffer stress, avoid sharp debates, and offer quiet comfort."
                )
            }

            HormonePoint(
                cycleDay = day,
                estrogenNormalized = estrogen,
                progesteroneNormalized = progesterone,
                lhNormalized = lh,
                predictedMoodSummary = mood,
                predictedEnergySummary = energy,
                dayTip = tip
            )
        }
    }
}
