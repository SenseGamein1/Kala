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

        // 100% fictional generic sample data (zero resemblance to any real person's history)
        val c5Start = todayEpochDay - 2   // Active cycle: Day 3 (Menstrual)
        val c4Start = c5Start - 31        // 31d
        val c3Start = c4Start - 29        // 29d
        val c2Start = c3Start - 30        // 30d
        val c1Start = c2Start - 28        // 28d baseline

        val cycles = listOf(
            CycleEntity(startEpochDay = c1Start, bleedEndEpochDay = c1Start + 3, notes = "Steady baseline cycle"),
            CycleEntity(startEpochDay = c2Start, bleedEndEpochDay = c2Start + 4, stressAdjusted = true, notes = "Travel week shift"),
            CycleEntity(startEpochDay = c3Start, bleedEndEpochDay = c3Start + 3, notes = "Calm routine cycle"),
            CycleEntity(startEpochDay = c4Start, bleedEndEpochDay = c4Start + 4, stressAdjusted = true, notes = "Busy project sprint"),
            CycleEntity(startEpochDay = c5Start, bleedEndEpochDay = null, notes = "Current cycle")
        )
        cycleDao.insertAll(cycles)

        val logs = mutableListOf<DailyLogEntity>()

        // Pre-bleed spotting/cramps right before active Day 1
        logs += DailyLogEntity(
            epochDay = c5Start - 1,
            flow = FlowIntensity.SPOTTING.name,
            crampIntensity = 3,
            crampLocation = "Lower abdomen",
            moodTagsCsv = "Tender,Tired",
            energyLevel = 2,
            stressLevel = 2,
            sleepHours = 7.0f,
            hydrationCups = 6,
            isPreBleedSpotting = true,
            notes = "Mild evening ache before Day 1"
        )

        // Active cycle Day 1..3
        logs += DailyLogEntity(
            epochDay = c5Start,
            flow = FlowIntensity.MEDIUM.name,
            clotSize = ClotSize.NONE.name,
            clotCount = 0,
            crampIntensity = 5,
            crampLocation = "Lower abdomen",
            moodTagsCsv = "Tender,Quiet",
            energyLevel = 2,
            stressLevel = 2,
            sleepHours = 7.5f,
            hydrationCups = 7,
            notes = "Warm compress & chamomile tea helped"
        )
        logs += DailyLogEntity(
            epochDay = c5Start + 1,
            flow = FlowIntensity.HEAVY.name,
            clotSize = ClotSize.SMALL.name,
            clotCount = 1,
            crampIntensity = 4,
            crampLocation = "Lower back",
            moodTagsCsv = "Calm,Tired",
            energyLevel = 3,
            stressLevel = 2,
            sleepHours = 8.0f,
            hydrationCups = 8,
            didGentleMovement = true,
            notes = "Short evening walk & stretching"
        )
        logs += DailyLogEntity(
            epochDay = todayEpochDay,
            flow = FlowIntensity.MEDIUM.name,
            clotSize = ClotSize.NONE.name,
            clotCount = 0,
            crampIntensity = 2,
            crampLocation = "Mild",
            moodTagsCsv = "Calm,Warm",
            energyLevel = 3,
            stressLevel = 2,
            sleepHours = 8.0f,
            hydrationCups = 7,
            didGentleMovement = true,
            notes = "Feeling steady today after restful sleep"
        )

        // Previous cycle illustrative logs
        logs += DailyLogEntity(
            epochDay = c4Start + 9,
            moodTagsCsv = "Focused,Upbeat",
            energyLevel = 4,
            stressLevel = 4,
            sleepHours = 6.5f,
            hydrationCups = 6,
            notes = "Busy week at the studio"
        )
        logs += DailyLogEntity(
            epochDay = c4Start + 11,
            moodTagsCsv = "Tired",
            energyLevel = 3,
            stressLevel = 4,
            sleepHours = 6.5f,
            hydrationCups = 5,
            notes = "Late evening deadline"
        )
        logs += DailyLogEntity(
            epochDay = c4Start + 16,
            moodTagsCsv = "Warm,Upbeat",
            energyLevel = 5,
            stressLevel = 1,
            sleepHours = 8.0f,
            hydrationCups = 8,
            didGentleMovement = true,
            notes = "Peak mid-cycle energy & outdoor walk"
        )
        logs += DailyLogEntity(
            epochDay = c4Start + 26,
            crampIntensity = 3,
            moodTagsCsv = "Sensitive",
            energyLevel = 2,
            stressLevel = 3,
            sleepHours = 7.0f,
            hydrationCups = 6,
            notes = "Late luteal wind-down"
        )

        dailyLogDao.insertAll(logs)

        contextProfileDao.upsert(
            ContextProfileEntity.fromDomain(
                ContextProfile(
                    mode = AppMode.COMPANION,
                    distance = CompanionDistance.IN_PERSON,
                    baselineCycleLength = 29,
                    baselineBleedLength = 4,
                    exactAge = 24,
                    weightKg = 58f,
                    heightCm = 165,
                    ageRange = "24",
                    lengthensUnderStress = true,
                    lifestyleNotes = "Design studio schedule, enjoys morning walks and evening reading",
                    comfortFoodsAndDrinks = "Chamomile tea, warm soup, dark chocolate",
                    calmingHabits = "Warm heating pad, soft music, unhurried evening walk",
                    thingsToAvoid = "Skipped meals, iced drinks on Day 1, rushed mornings",
                    preferredAffectionStyle = "Thoughtful check-ins, warm hugs, calm company",
                    rawContextStory = "24 years old, works in a creative studio, enjoys morning walks, chamomile tea, and calm evenings.",
                    aiContextSummary = "Age 24 FIGO range (21–38d) • stress-adaptive window (+2–3d) & 1.9L hydration target.",
                    cityName = "Pune",
                    latitude = 18.5204,
                    longitude = 73.8567,
                    timeZoneOffsetHours = 5.5
                )
            )
        )
    }
}
