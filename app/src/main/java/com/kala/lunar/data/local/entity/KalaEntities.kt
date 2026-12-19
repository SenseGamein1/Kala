package com.kala.lunar.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.kala.lunar.domain.model.AppMode
import com.kala.lunar.domain.model.ClotSize
import com.kala.lunar.domain.model.CompanionDistance
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.FlowIntensity

@Entity(tableName = "cycles")
data class CycleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val startEpochDay: Long,
    val endEpochDay: Long? = null,
    val bleedEndEpochDay: Long? = null,
    val isIntentionalSkipped: Boolean = false,
    val stressAdjusted: Boolean = false,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDomain() = CycleRecord(
        id = id,
        startEpochDay = startEpochDay,
        endEpochDay = endEpochDay,
        bleedEndEpochDay = bleedEndEpochDay,
        isIntentionalSkipped = isIntentionalSkipped,
        stressAdjusted = stressAdjusted,
        notes = notes,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(r: CycleRecord) = CycleEntity(
            id = r.id,
            startEpochDay = r.startEpochDay,
            endEpochDay = r.endEpochDay,
            bleedEndEpochDay = r.bleedEndEpochDay,
            isIntentionalSkipped = r.isIntentionalSkipped,
            stressAdjusted = r.stressAdjusted,
            notes = r.notes,
            updatedAt = r.updatedAt
        )
    }
}

@Entity(tableName = "daily_logs")
data class DailyLogEntity(
    @PrimaryKey
    val epochDay: Long,
    val flow: String = FlowIntensity.NONE.name,
    val clotSize: String = ClotSize.NONE.name,
    val clotCount: Int = 0,
    val crampIntensity: Int = 0,
    val crampLocation: String = "",
    val moodTagsCsv: String = "",
    val energyLevel: Int = 3,
    val stressLevel: Int = 2,
    val sleepHours: Float = 7.5f,
    val hydrationCups: Int = 6,
    val didGentleMovement: Boolean = false,
    val isPreBleedSpotting: Boolean = false,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDomain() = DailyLogRecord(
        epochDay = epochDay,
        flow = runCatching { FlowIntensity.valueOf(flow) }.getOrDefault(FlowIntensity.NONE),
        clotSize = runCatching { ClotSize.valueOf(clotSize) }.getOrDefault(ClotSize.NONE),
        clotCount = clotCount,
        crampIntensity = crampIntensity,
        crampLocation = crampLocation,
        moodTags = moodTagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        energyLevel = energyLevel,
        stressLevel = stressLevel,
        sleepHours = sleepHours,
        hydrationCups = hydrationCups,
        didGentleMovement = didGentleMovement,
        isPreBleedSpotting = isPreBleedSpotting,
        notes = notes,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(r: DailyLogRecord) = DailyLogEntity(
            epochDay = r.epochDay,
            flow = r.flow.name,
            clotSize = r.clotSize.name,
            clotCount = r.clotCount,
            crampIntensity = r.crampIntensity,
            crampLocation = r.crampLocation,
            moodTagsCsv = r.moodTags.joinToString(","),
            energyLevel = r.energyLevel,
            stressLevel = r.stressLevel,
            sleepHours = r.sleepHours,
            hydrationCups = r.hydrationCups,
            didGentleMovement = r.didGentleMovement,
            isPreBleedSpotting = r.isPreBleedSpotting,
            notes = r.notes,
            updatedAt = r.updatedAt
        )
    }
}

@Entity(tableName = "context_profile")
data class ContextProfileEntity(
    @PrimaryKey
    val id: Int = 1,
    val mode: String = AppMode.COMPANION.name,
    val distance: String = CompanionDistance.IN_PERSON.name,
    val baselineCycleLength: Int = 29,
    val baselineBleedLength: Int = 5,
    val exactAge: Int = 21,
    val weightKg: Float = 55f,
    val heightCm: Int = 160,
    val ageRange: String = "21",
    val lengthensUnderStress: Boolean = true,
    val lifestyleNotes: String = "",
    val comfortFoodsAndDrinks: String = "",
    val calmingHabits: String = "",
    val thingsToAvoid: String = "",
    val preferredAffectionStyle: String = "",
    val rawContextStory: String = "",
    val aiContextSummary: String = "",
    val cityName: String = "Bengaluru",
    val latitude: Double = 12.9716,
    val longitude: Double = 77.5946,
    val timeZoneOffsetHours: Double = 5.5
) {
    fun toDomain() = ContextProfile(
        mode = runCatching { AppMode.valueOf(mode) }.getOrDefault(AppMode.COMPANION),
        distance = runCatching { CompanionDistance.valueOf(distance) }.getOrDefault(CompanionDistance.IN_PERSON),
        baselineCycleLength = baselineCycleLength,
        baselineBleedLength = baselineBleedLength,
        exactAge = exactAge,
        weightKg = weightKg,
        heightCm = heightCm,
        ageRange = ageRange,
        lengthensUnderStress = lengthensUnderStress,
        lifestyleNotes = lifestyleNotes,
        comfortFoodsAndDrinks = comfortFoodsAndDrinks,
        calmingHabits = calmingHabits,
        thingsToAvoid = thingsToAvoid,
        preferredAffectionStyle = preferredAffectionStyle,
        rawContextStory = rawContextStory,
        aiContextSummary = aiContextSummary,
        cityName = cityName,
        latitude = latitude,
        longitude = longitude,
        timeZoneOffsetHours = timeZoneOffsetHours
    )

    companion object {
        fun fromDomain(p: ContextProfile) = ContextProfileEntity(
            id = 1,
            mode = p.mode.name,
            distance = p.distance.name,
            baselineCycleLength = p.baselineCycleLength,
            baselineBleedLength = p.baselineBleedLength,
            exactAge = p.exactAge,
            weightKg = p.weightKg,
            heightCm = p.heightCm,
            ageRange = p.exactAge.toString(),
            lengthensUnderStress = p.lengthensUnderStress,
            lifestyleNotes = p.lifestyleNotes,
            comfortFoodsAndDrinks = p.comfortFoodsAndDrinks,
            calmingHabits = p.calmingHabits,
            thingsToAvoid = p.thingsToAvoid,
            preferredAffectionStyle = p.preferredAffectionStyle,
            rawContextStory = p.rawContextStory,
            aiContextSummary = p.aiContextSummary,
            cityName = p.cityName,
            latitude = p.latitude,
            longitude = p.longitude,
            timeZoneOffsetHours = p.timeZoneOffsetHours
        )
    }
}
