package com.kala.lunar.domain.model

import androidx.compose.runtime.Immutable

enum class Paksha(val label: String) {
    SHUKLA("Shukla Paksha"),
    KRISHNA("Krishna Paksha")
}

@Immutable
data class LunarSnapshot(
    val epochDay: Long,
    val phaseFraction: Double,        // 0.0 (New) -> 0.5 (Full) -> 1.0 (New)
    val illuminationPercent: Int,     // 0..100
    val lunarAgeDays: Double,         // 0.0..29.53
    val paksha: Paksha,
    val tithiNumberInPaksha: Int,     // 1..15
    val tithiIndex30: Int,            // 1..30
    val tithiName: String,
    val phaseDisplayName: String,
    val solarLongitudeDeg: Double,
    val lunarLongitudeDeg: Double
)

@Immutable
data class ChandraKalaInsight(
    val tithiNumberInPaksha: Int,
    val paksha: Paksha,
    val focusZoneLabel: String,
    val normalizedBodyY: Float,       // 0f = crown, 1f = soles of feet
    val zoneHighlightSide: String,    // "Ascending" / "Descending"
    val poeticContext: String,
    val affectionateNote: String,
    val rituCharyaNourishment: String,
    val rituCharyaMovement: String
)

@Immutable
data class CityCoordinates(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneOffsetHours: Double
)
