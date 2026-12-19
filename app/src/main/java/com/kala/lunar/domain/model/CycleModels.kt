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
    val weightKg: Float = 55f,
    val heightCm: Int = 160,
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
    val clinicalRangeNote: String,
    val clinicalMinDays: Int = 21,
    val clinicalMaxDays: Int = 35
)

@Immutable
data class PhaseSymptomPattern(
    val phase: CyclePhase,
    val loggedDays: Int,
    val avgEnergy: Float,
    val avgStress: Float,
    val avgCramp: Float,
    val topMood: String
)

@Immutable
@Serializable
data class CycleGapRow(
    val rangeLabel: String,
    val durationLabel: String,
    val badgeText: String = "",
    val isGapEstimate: Boolean = false,
    val isCurrent: Boolean = false,
    val isBaseline: Boolean = false
)

@Immutable
@Serializable
data class ShareSummaryAnalysis(
    val title: String = "Cycle Summary",
    val dateRangeSubtitle: String = "",
    val cycleRows: List<CycleGapRow> = emptyList(),
    val whyNormalTitle: String = "Why It Is Normal",
    val whyNormalBullets: List<String> = emptyList(),
    val homeHelpTitle: String = "What Helps at Home",
    val homeHelpBullets: List<String> = emptyList(),
    val sourceLabel: String = "Local Clinical Analyzer",
    val isAiGenerated: Boolean = false
)

@Serializable
enum class HygieneProductType(val label: String) {
    PAD("Pad"),
    CUP("Menstrual Cup"),
    TAMPON("Tampon"),
    PERIOD_WEAR("Period Wear")
}

@Serializable
enum class ProductFullness(val label: String, val heavyFlag: Boolean) {
    LIGHT("Light", false),
    MODERATE("Moderate", false),
    HEAVY("Heavy", true),
    SOAKED("Soaked", true)
}

@Immutable
@Serializable
data class FlowChangeRecord(
    val id: Long = 0L,
    val epochDay: Long,
    val timestampMs: Long,
    val productType: HygieneProductType = HygieneProductType.PAD,
    val fullness: ProductFullness = ProductFullness.MODERATE,
    val notes: String = ""
)

@Serializable
enum class RemedyType(val label: String, val category: String, val hasAspirinCaution: Boolean = false) {
    HEATING_PAD("Heating Pad", "Warmth"),
    ORS_ELECTROLYTES("ORS / Electrolytes", "Hydration"),
    GINGER_FENNEL_TEA("Ginger / Fennel Tea", "Warmth"),
    IRON_VIT_D("Iron / Vitamin D", "Supplement"),
    LIGHT_STRETCHING("Light Stretching", "Movement"),
    WARM_BATH("Warm Bath / Shower", "Warmth"),
    REST_SLEEP("Rest & Nap", "Recovery"),
    PAINKILLER("Painkiller (NSAID / Relief)", "Medication", hasAspirinCaution = true)
}

@Immutable
@Serializable
data class RemedyLogRecord(
    val id: Long = 0L,
    val epochDay: Long,
    val timestampMs: Long,
    val remedyType: RemedyType = RemedyType.HEATING_PAD,
    val effectiveness: Int = 4, // 1..5
    val notes: String = ""
)

@Immutable
data class SoakRateSummary(
    val lastChangeMs: Long? = null,
    val latestIntervalMinutes: Long? = null,
    val rapidIntervalsCount: Int = 0, // consecutive <120m heavy/soaked intervals
    val isAlertActive: Boolean = false,
    val summaryText: String = "Tap Changed Pad / Cup during flow days to track exact soak intervals."
)

@Immutable
data class PersonalPatternInsight(
    val id: String,
    val title: String,
    val detail: String,
    val badge: String,
    val tone: String // "info", "warm", "watch"
)

@Immutable
data class CycleSideBySideComparison(
    val currentLabel: String,
    val previousLabel: String,
    val currentDayOrLen: String,
    val previousLen: String,
    val currentBleedDays: String,
    val previousBleedDays: String,
    val currentAvgStress: String,
    val previousAvgStress: String,
    val currentAvgEnergy: String,
    val previousAvgEnergy: String,
    val currentMaxCramp: String,
    val previousMaxCramp: String,
    val currentClots: String,
    val previousClots: String,
    val currentTopRelief: String,
    val previousTopRelief: String
)

@Immutable
data class RemedyEffectivenessStat(
    val remedyType: RemedyType,
    val uses: Int,
    val avgRating: Float
)

@Immutable
data class SafetySnapshotMeta(
    val fileName: String,
    val createdAtMs: Long,
    val reason: String,
    val cyclesCount: Int,
    val logsCount: Int,
    val sizeBytes: Long
)

@Immutable
data class AppUpdateInfo(
    val latestVersion: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val htmlUrl: String
)
