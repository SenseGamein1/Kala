package com.kala.lunar.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
enum class FlowIntensity(val label: String, val score: Int) {
    NONE("None", 0),
    SPOTTING("Spotting", 1),
    LIGHT("Light", 2),
    MEDIUM("Medium", 3),
    HEAVY("Heavy", 4)
}

@Serializable
enum class ClotSize(val label: String, val coinRef: String) {
    NONE("None", ""),
    SMALL("Small", "< ₹5 coin"),
    MEDIUM("Medium", "₹5 – ₹10 coin"),
    LARGE("Large", "> ₹10 coin")
}

@Serializable
enum class CyclePhase(val title: String, val shortLabel: String) {
    MENSTRUAL("Menstrual Phase", "Menstrual"),
    FOLLICULAR("Follicular Phase", "Follicular"),
    OVULATORY("Ovulatory Window", "Ovulatory"),
    LUTEAL("Luteal Phase", "Luteal")
}

@Serializable
enum class AppMode(val label: String) {
    COMPANION("Companion Mode"),
    SELF("Self Mode")
}

@Serializable
enum class CompanionDistance(val label: String) {
    IN_PERSON("Nearby / In-Person"),
    LONG_DISTANCE("Long-Distance")
}

@Immutable
@Serializable
data class CycleRecord(
    val id: Long = 0L,
    val startEpochDay: Long,
    val endEpochDay: Long? = null,
    val bleedEndEpochDay: Long? = null,
    val isIntentionalSkipped: Boolean = false,
    val stressAdjusted: Boolean = false,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
@Serializable
data class DailyLogRecord(
    val epochDay: Long,
    val flow: FlowIntensity = FlowIntensity.NONE,
    val clotSize: ClotSize = ClotSize.NONE,
    val clotCount: Int = 0,
    val crampIntensity: Int = 0,
    val crampLocation: String = "",
    val moodTags: List<String> = emptyList(),
    val energyLevel: Int = 3,
    val stressLevel: Int = 2,
    val sleepHours: Float = 7.5f,
    val hydrationCups: Int = 6,
    val didGentleMovement: Boolean = false,
    val isPreBleedSpotting: Boolean = false,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
@Serializable
data class ContextProfile(
    val mode: AppMode = AppMode.COMPANION,
    val distance: CompanionDistance = CompanionDistance.IN_PERSON,
    val baselineCycleLength: Int = 29,
    val baselineBleedLength: Int = 5,
    val exactAge: Int = 21,
    val ageRange: String = "21",
    val lengthensUnderStress: Boolean = true,
    val lifestyleNotes: String = "Focused study/work schedule, long indoor hours",
    val comfortFoodsAndDrinks: String = "Ginger tulsi tea, warm dark chocolate, khichdi",
    val calmingHabits: String = "Quiet presence, warm heating pad, soft music",
    val thingsToAvoid: String = "Sudden pressure, loud debates, skipping warm meals",
    val preferredAffectionStyle: String = "Gentle check-ins, unhurried listening, calm hugs",
    val rawContextStory: String = "",
    val aiContextSummary: String = "",
    val cityName: String = "Bengaluru",
    val latitude: Double = 12.9716,
    val longitude: Double = 77.5946,
    val timeZoneOffsetHours: Double = 5.5
)

@Immutable
data class CyclePrediction(
    val currentCycleDay: Int,
    val activePhase: CyclePhase,
    val activeCycleStartEpochDay: Long?,
    val predictedNextStartEpochDay: Long,
    val earlierBaselineEpochDay: Long,
    val stressExtendedEpochDay: Long,
    val daysUntilNextPeriod: Int,
    val fertileStartEpochDay: Long,
    val fertileEndEpochDay: Long,
    val ovulationEpochDay: Long,
    val expectedCycleLength: Int,
    val expectedBleedLength: Int,
    val iqrDays: Int,
    val confidenceLabel: String,
    val confidenceExplanation: String,
    val ignoredGapOutliersCount: Int
)

@Immutable
data class HormonePoint(
    val cycleDay: Int,
    val estrogenNormalized: Float,
    val progesteroneNormalized: Float,
    val lhNormalized: Float,
    val predictedMoodSummary: String,
    val predictedEnergySummary: String,
    val dayTip: String
)

@Immutable
data class CycleVariabilitySummary(
    val completedCycleLengths: List<Pair<String, Int>>,
    val baselineLength: Int,
    val averageLength: Int,
    val averageBleedDays: Int,
    val stressShiftDays: Int,
    val topSymptoms: List<Pair<String, Int>>,
    val clinicalRangeNote: String
)
