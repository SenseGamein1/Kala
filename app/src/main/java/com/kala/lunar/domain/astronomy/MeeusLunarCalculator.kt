package com.kala.lunar.domain.astronomy

import com.kala.lunar.domain.model.CityCoordinates
import com.kala.lunar.domain.model.LunarSnapshot
import com.kala.lunar.domain.model.Paksha
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

object MeeusLunarCalculator {

    private const val SYNODIC_MONTH_DAYS = 29.530588853

    val curatedCities: List<CityCoordinates> = listOf(
        CityCoordinates("Bengaluru", 12.9716, 77.5946, 5.5),
        CityCoordinates("Mumbai", 19.0760, 72.8777, 5.5),
        CityCoordinates("New Delhi", 28.6139, 77.2090, 5.5),
        CityCoordinates("Hyderabad", 17.3850, 78.4867, 5.5),
        CityCoordinates("Chennai", 13.0827, 80.2707, 5.5),
        CityCoordinates("Pune", 18.5204, 73.8567, 5.5),
        CityCoordinates("Kolkata", 22.5726, 88.3639, 5.5),
        CityCoordinates("Jaipur", 26.9124, 75.7873, 5.5),
        CityCoordinates("Ahmedabad", 23.0225, 72.5714, 5.5),
        CityCoordinates("Kochi", 9.9312, 76.2673, 5.5),
        CityCoordinates("Chandigarh", 30.7333, 76.7794, 5.5),
        CityCoordinates("Lucknow", 26.8467, 80.9462, 5.5),
        CityCoordinates("Varanasi", 25.3176, 82.9739, 5.5),
        CityCoordinates("London", 51.5074, -0.1278, 0.0),
        CityCoordinates("Singapore", 1.3521, 103.8198, 8.0),
        CityCoordinates("New York", 40.7128, -74.0060, -5.0),
        CityCoordinates("San Francisco", 37.7749, -122.4194, -8.0),
        CityCoordinates("Tokyo", 35.6762, 139.6503, 9.0),
        CityCoordinates("Sydney", -33.8688, 151.2093, 10.0)
    )

    private val shuklaTithiNames = listOf(
        "Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
        "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami",
        "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Purnima"
    )

    private val krishnaTithiNames = listOf(
        "Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
        "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami",
        "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Amavasya"
    )

    fun calculateForDate(
        epochDay: Long,
        longitudeDeg: Double = 77.5946,
        timeZoneOffsetHours: Double = 5.5,
        localHour: Int = 20
    ): LunarSnapshot {
        val date = LocalDate.ofEpochDay(epochDay)
        // Use local solar-aligned evening instant for consistent daily Tithi & calendar moon
        val offsetSeconds = (timeZoneOffsetHours * 3600.0).roundToInt()
        val zoneOffset = ZoneOffset.ofTotalSeconds(offsetSeconds)
        val localInstant = date.atTime(localHour.coerceIn(0, 23), 0).toInstant(zoneOffset)
        return calculateForInstant(
            instant = localInstant,
            epochDay = epochDay,
            longitudeDeg = longitudeDeg
        )
    }

    fun calculateForInstant(
        instant: Instant,
        epochDay: Long = LocalDate.ofInstant(instant, ZoneOffset.UTC).toEpochDay(),
        longitudeDeg: Double = 77.5946
    ): LunarSnapshot {
        // Julian Day from Unix epoch + slight local meridian correction for local lunar aspect
        val jd = instant.epochSecond / 86400.0 + 2440587.5
        val jde = jd + 69.184 / 86400.0 // TT ~ UTC + deltaT
        val t = (jde - 2451545.0) / 36525.0
        val t2 = t * t
        val t3 = t2 * t
        val t4 = t3 * t

        // Sun (Jean Meeus Chapter 25)
        val l0 = normalize360(280.46646 + 36000.76983 * t + 0.0003032 * t2)
        val mSun = normalize360(357.52911 + 35999.05029 * t - 0.0001537 * t2)
        val mSunRad = Math.toRadians(mSun)
        val cSun = (1.914602 - 0.004817 * t - 0.000014 * t2) * sin(mSunRad) +
            (0.019993 - 0.000101 * t) * sin(2.0 * mSunRad) +
            0.000289 * sin(3.0 * mSunRad)
        val sunTrueLon = l0 + cSun
        val omega = normalize360(125.04 - 1934.136 * t)
        val sunApparentLon = normalize360(sunTrueLon - 0.00569 - 0.00478 * sin(Math.toRadians(omega)))

        // Moon (Jean Meeus Chapter 47)
        val lPrime = normalize360(
            218.3164477 + 481267.88123421 * t - 0.0015786 * t2 + t3 / 538841.0 - t4 / 65194000.0
        )
        val d = normalize360(
            297.8501921 + 445267.1114034 * t - 0.0018819 * t2 + t3 / 545868.0 - t4 / 113065000.0
        )
        val mMoon = normalize360(
            134.9633964 + 477198.8675055 * t + 0.0087414 * t2 + t3 / 69699.0 - t4 / 14712000.0
        )
        val f = normalize360(
            93.2720950 + 483202.0175233 * t - 0.0036539 * t2 - t3 / 3526000.0 + t4 / 863310000.0
        )
        val a1 = normalize360(119.75 + 131.849 * t)
        val a2 = normalize360(53.09 + 479264.290 * t)
        val e = 1.0 - 0.002516 * t - 0.0000074 * t2

        val dR = Math.toRadians(d)
        val mSR = Math.toRadians(mSun)
        val mMR = Math.toRadians(mMoon)
        val fR = Math.toRadians(f)

        var sigmaL = 0.0
        sigmaL += 6288774.0 * sin(mMR)
        sigmaL += 1274027.0 * sin(2.0 * dR - mMR)
        sigmaL += 658314.0 * sin(2.0 * dR)
        sigmaL += 213618.0 * sin(2.0 * mMR)
        sigmaL -= 185116.0 * e * sin(mSR)
        sigmaL -= 114332.0 * sin(2.0 * fR)
        sigmaL += 58793.0 * sin(2.0 * dR - 2.0 * mMR)
        sigmaL += 57066.0 * e * sin(2.0 * dR - mSR - mMR)
        sigmaL += 53322.0 * sin(2.0 * dR + mMR)
        sigmaL += 45758.0 * e * sin(2.0 * dR - mSR)
        sigmaL -= 40923.0 * e * sin(mSR - mMR)
        sigmaL -= 34720.0 * sin(dR)
        sigmaL -= 30383.0 * e * sin(mSR + mMR)
        sigmaL += 15327.0 * sin(2.0 * dR - 2.0 * fR)
        sigmaL -= 12528.0 * sin(mMR + 2.0 * fR)
        sigmaL += 10980.0 * sin(mMR - 2.0 * fR)
        sigmaL += 10675.0 * sin(4.0 * dR - mMR)
        sigmaL += 10034.0 * sin(3.0 * mMR)
        sigmaL += 8548.0 * sin(4.0 * dR - 2.0 * mMR)
        sigmaL -= 7888.0 * e * sin(2.0 * dR + mSR - mMR)
        sigmaL -= 6766.0 * e * sin(2.0 * dR + mSR)
        sigmaL -= 5163.0 * sin(dR - mMR)
        sigmaL += 4987.0 * e * sin(dR + mSR)
        sigmaL += 4036.0 * e * sin(2.0 * dR - mSR + mMR)
        sigmaL += 3994.0 * sin(2.0 * dR + 2.0 * mMR)
        sigmaL += 3861.0 * sin(4.0 * dR)
        sigmaL += 3665.0 * sin(2.0 * dR - 3.0 * mMR)
        sigmaL -= 2689.0 * e * sin(mSR - 2.0 * mMR)
        sigmaL -= 2602.0 * sin(2.0 * dR - mMR + 2.0 * fR)
        sigmaL += 2390.0 * e * sin(2.0 * dR - mSR - 2.0 * mMR)
        sigmaL -= 2348.0 * sin(dR + mMR)
        sigmaL += 2236.0 * e * e * sin(2.0 * dR - 2.0 * mSR)
        sigmaL -= 2120.0 * e * sin(mSR + 2.0 * mMR)
        sigmaL -= 2069.0 * e * e * sin(2.0 * mSR)
        sigmaL += 2048.0 * e * e * sin(2.0 * dR - 2.0 * mSR - mMR)
        sigmaL -= 1773.0 * sin(2.0 * dR + mMR - 2.0 * fR)
        sigmaL -= 1595.0 * sin(2.0 * dR + 2.0 * fR)
        sigmaL += 1215.0 * e * sin(4.0 * dR - mSR - mMR)
        sigmaL -= 1110.0 * sin(2.0 * mMR + 2.0 * fR)
        sigmaL += 3958.0 * sin(Math.toRadians(a1))
        sigmaL += 1962.0 * sin(Math.toRadians(lPrime - f))
        sigmaL += 318.0 * sin(Math.toRadians(a2))

        val moonLon = normalize360(lPrime + sigmaL / 1_000_000.0 - 0.00478 * sin(Math.toRadians(omega)))
        val elongation = normalize360(moonLon - sunApparentLon)

        // Subtle local meridian factor unused for geocentric Tithi, kept for future rise/set precision
        @Suppress("UNUSED_VARIABLE")
        val meridianRef = longitudeDeg

        val phaseFraction = elongation / 360.0
        val illumination = ((1.0 - cos(Math.toRadians(elongation))) / 2.0 * 100.0)
            .roundToInt()
            .coerceIn(0, 100)
        val lunarAge = phaseFraction * SYNODIC_MONTH_DAYS

        val tithiIndex30 = (floor(elongation / 12.0).toInt() + 1).coerceIn(1, 30)
        val isShukla = tithiIndex30 <= 15
        val paksha = if (isShukla) Paksha.SHUKLA else Paksha.KRISHNA
        val tithiInPaksha = if (isShukla) tithiIndex30 else (tithiIndex30 - 15)
        val tithiName = if (isShukla) {
            "${paksha.label} ${shuklaTithiNames[tithiInPaksha - 1]}"
        } else {
            "${paksha.label} ${krishnaTithiNames[tithiInPaksha - 1]}"
        }

        val phaseDisplay = when {
            elongation < 12.0 || elongation >= 348.0 -> "New Moon"
            elongation < 78.0 -> "Waxing Crescent"
            elongation < 102.0 -> "First Quarter"
            elongation < 168.0 -> "Waxing Gibbous"
            elongation < 192.0 -> "Full Moon"
            elongation < 258.0 -> "Waning Gibbous"
            elongation < 282.0 -> "Last Quarter"
            else -> "Waning Crescent"
        }

        return LunarSnapshot(
            epochDay = epochDay,
            phaseFraction = phaseFraction,
            illuminationPercent = illumination,
            lunarAgeDays = lunarAge,
            paksha = paksha,
            tithiNumberInPaksha = tithiInPaksha,
            tithiIndex30 = tithiIndex30,
            tithiName = tithiName,
            phaseDisplayName = phaseDisplay,
            solarLongitudeDeg = sunApparentLon,
            lunarLongitudeDeg = moonLon
        )
    }

    private fun normalize360(angle: Double): Double {
        var res = angle % 360.0
        if (res < 0.0) res += 360.0
        return res
    }
}
