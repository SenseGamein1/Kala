package com.kala.lunar.data.local

import com.kala.lunar.BuildConfig
import com.kala.lunar.data.local.dao.ContextProfileDao
import com.kala.lunar.data.local.dao.CycleDao
import com.kala.lunar.data.local.dao.DailyLogDao
import com.kala.lunar.data.local.entity.ContextProfileEntity
import com.kala.lunar.data.local.entity.CycleEntity
import com.kala.lunar.data.local.entity.DailyLogEntity
import com.kala.lunar.domain.model.AppMode
import com.kala.lunar.domain.model.ClotSize
import com.kala.lunar.domain.model.CompanionDistance
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.FlowIntensity
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Debug-only realistic sample seeder used exclusively during local UI verification
 * and screenshot capture. Never populates personal data in release builds.
 */
@Singleton
class DemoSeeder @Inject constructor(
    private val cycleDao: CycleDao,
    private val dailyLogDao: DailyLogDao,
    private val contextProfileDao: ContextProfileDao
) {
    suspend fun seedRealisticDemo(todayEpochDay: Long = LocalDate.now().toEpochDay()) {
        if (!BuildConfig.DEBUG) return

        cycleDao.deleteAll()
        dailyLogDao.deleteAll()

        // Active cycle is on Day 3 (Menstrual) with an illustrative stress shift + unlogged gap
        val c5Start = todayEpochDay - 2   // Current cycle: Day 3
        val c4Start = c5Start - 33        // 33d (+4d)
        val c3Start = c4Start - 68        // 68d unlogged gap (~33-35d each)
        val c2Start = c3Start - 40        // 40d (+11d exam stress stretch)
        val c1Start = c2Start - 29        // 29d baseline

        val cycles = listOf(
            CycleEntity(startEpochDay = c1Start, bleedEndEpochDay = c1Start + 4, notes = "Baseline rhythm"),
            CycleEntity(startEpochDay = c2Start, bleedEndEpochDay = c2Start + 4, stressAdjusted = true, notes = "Mock exam sprint week"),
            CycleEntity(startEpochDay = c3Start, bleedEndEpochDay = c3Start + 4, notes = "Returned after unlogged month"),
            CycleEntity(startEpochDay = c4Start, bleedEndEpochDay = c4Start + 4, stressAdjusted = true, notes = "Late nights + study stress"),
            CycleEntity(startEpochDay = c5Start, bleedEndEpochDay = null, notes = "Current cycle")
        )
        cycleDao.insertAll(cycles)

        val logs = mutableListOf<DailyLogEntity>()

        // Pre-bleed spotting/cramps right before active Day 1
        logs += DailyLogEntity(
            epochDay = c5Start - 1,
            flow = FlowIntensity.SPOTTING.name,
            crampIntensity = 4,
            crampLocation = "Lower abdomen",
            moodTagsCsv = "Tender,Tired",
            energyLevel = 2,
            stressLevel = 3,
            sleepHours = 6.5f,
            hydrationCups = 5,
            isPreBleedSpotting = true,
            notes = "Pre-bleed cramps & faint spotting before Day 1"
        )

        // Active cycle Day 1..3
        logs += DailyLogEntity(
            epochDay = c5Start,
            flow = FlowIntensity.MEDIUM.name,
            clotSize = ClotSize.SMALL.name,
            clotCount = 1,
            crampIntensity = 6,
            crampLocation = "Lower abdomen & lower back",
            moodTagsCsv = "Tender,Quiet",
            energyLevel = 2,
            stressLevel = 3,
            sleepHours = 6.5f,
            hydrationCups = 6,
            notes = "Flow started evening; warm heating pad helped"
        )
        logs += DailyLogEntity(
            epochDay = c5Start + 1,
            flow = FlowIntensity.HEAVY.name,
            clotSize = ClotSize.SMALL.name,
            clotCount = 2,
            crampIntensity = 5,
            crampLocation = "Lower abdomen",
            moodTagsCsv = "Calm,Tired",
            energyLevel = 2,
            stressLevel = 2,
            sleepHours = 7.5f,
            hydrationCups = 7,
            didGentleMovement = true,
            notes = "Ginger tulsi tea + light stretching"
        )
        logs += DailyLogEntity(
            epochDay = todayEpochDay,
            flow = FlowIntensity.MEDIUM.name,
            clotSize = ClotSize.NONE.name,
            clotCount = 0,
            crampIntensity = 3,
            crampLocation = "Mild lower ache",
            moodTagsCsv = "Calm,Warm",
            energyLevel = 3,
            stressLevel = 2,
            sleepHours = 8.0f,
            hydrationCups = 6,
            didGentleMovement = true,
            notes = "Feeling steadier today after good rest"
        )

        // Previous cycle high-stress logs (so correlation & phase-pattern insights light up meaningfully)
        logs += DailyLogEntity(
            epochDay = c4Start + 9,
            moodTagsCsv = "Focused,Anxious",
            energyLevel = 3,
            stressLevel = 5,
            sleepHours = 5.5f,
            hydrationCups = 5,
            notes = "Heavy study schedule week"
        )
        logs += DailyLogEntity(
            epochDay = c4Start + 11,
            moodTagsCsv = "Overwhelmed",
            energyLevel = 2,
            stressLevel = 4,
            sleepHours = 6.0f,
            hydrationCups = 4,
            notes = "Long indoor desk hours"
        )
        logs += DailyLogEntity(
            epochDay = c4Start + 17,
            moodTagsCsv = "Warm,Upbeat",
            energyLevel = 5,
            stressLevel = 1,
            sleepHours = 8.0f,
            hydrationCups = 8,
            didGentleMovement = true,
            notes = "Great energy around mid-cycle"
        )
        logs += DailyLogEntity(
            epochDay = c4Start + 26,
            crampIntensity = 3,
            moodTagsCsv = "Sensitive",
            energyLevel = 2,
            stressLevel = 3,
            sleepHours = 7.0f,
            hydrationCups = 6,
            notes = "Late luteal sensitivity"
        )

        dailyLogDao.insertAll(logs)

        contextProfileDao.upsert(
            ContextProfileEntity.fromDomain(
                ContextProfile(
                    mode = AppMode.COMPANION,
                    distance = CompanionDistance.IN_PERSON,
                    baselineCycleLength = 29,
                    baselineBleedLength = 5,
                    exactAge = 18,
                    weightKg = 52f,
                    heightCm = 160,
                    ageRange = "18",
                    lengthensUnderStress = true,
                    lifestyleNotes = "Preparing for competitive exams, long indoor study hours, late evening reading",
                    comfortFoodsAndDrinks = "Ginger tulsi tea, warm dark chocolate, moong khichdi",
                    calmingHabits = "Warm heating pad, quiet hand-holding, soft lo-fi rain sounds",
                    thingsToAvoid = "Rushed debates, cold iced drinks, skipping dinner",
                    preferredAffectionStyle = "Calm reassurance, unhurried hugs, gentle forehead kiss",
                    rawContextStory = "18 years old, 52 kg, preparing for competitive exams with long indoor study hours, cycles lengthen under exam stress (like Class 11), loves ginger tea & dark chocolate.",
                    aiContextSummary = "Age 18 FIGO range (21–38d) • stress-adaptive upper window (+2–4d) & 1.7L hydration goal calibrated.",
                    cityName = "Bengaluru",
                    latitude = 12.9716,
                    longitude = 77.5946,
                    timeZoneOffsetHours = 5.5
                )
            )
        )
    }
}
