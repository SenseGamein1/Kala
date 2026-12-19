package com.kala.lunar.domain.cycle

import com.kala.lunar.domain.model.HormonePoint
import kotlin.math.exp
import kotlin.math.pow

/**
 * Normative menstrual-cycle hormone trajectories grounded in published endocrine curves
 * (Stricker et al., 2006; Mihm et al., 2011; FIGO/ACOG normative luteal phase ~12–14 days).
 * Follicular duration drives total cycle length variation while luteal duration stays relatively stable.
 */
object HormoneCurveEngine {

    const val SCIENCE_ATTRIBUTION = "Normative ovulatory model (Stricker et al. 2006 • FIGO/ACOG ~14d luteal anchor). Individual hormone peaks vary."

    fun generateCurve(cycleLength: Int, bleedLength: Int): List<HormonePoint> {
        val len = cycleLength.coerceIn(21, 45)
        // Luteal phase stays relatively fixed around 13–14 days; stress/baseline shifts follicular length
        val ovDay = (len - 14).coerceIn(bleedLength + 3, len - 7).toDouble()

        return (1..len).map { day ->
            val d = day.toDouble()
            // Estrogen (E2): low at menses, sharp primary peak ~24-36h prior to ovulation, broad secondary mid-luteal rise
            val estrogenPrimary = 0.88 * exp(-((d - (ovDay - 1.3)) / 2.5).pow(2))
            val estrogenSecondary = 0.43 * exp(-((d - (ovDay + 6.5)) / 4.2).pow(2))
            val estrogenBase = 0.11
            val estrogen = (estrogenBase + estrogenPrimary + estrogenSecondary).coerceIn(0.08, 0.98).toFloat()

            // Progesterone (P4): flat follicular baseline, dominant luteal dome peaking ~7d post-ovulation
            val progesterone = if (d < ovDay - 0.5) {
                0.08f
            } else {
                (0.08 + 0.85 * exp(-((d - (ovDay + 6.5)) / 4.3).pow(2))).coerceIn(0.08, 0.96).toFloat()
            }

            // LH Surge: sharp ~36h spike triggering ovulation
            val lh = (0.06 + 0.92 * exp(-((d - (ovDay - 0.4)) / 1.0).pow(2))).coerceIn(0.06, 0.98).toFloat()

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
