package com.kbseyam.prayertimes.core.prayer

import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.UserPreferences
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrayerCalculator @Inject constructor(
    private val hijriOffsetProvider: HijriOffsetProvider
) {
    fun calculateSchedule(
        date: LocalDate,
        userPreferences: UserPreferences,
        referenceInstant: Instant = Instant.now()
    ): DailyPrayerSchedule {
        return calculateSchedule(
            date = date,
            locationData = userPreferences.locationData,
            config = userPreferences.calculationConfig,
            disabledPrayerNotifications = userPreferences.disabledPrayerNotifications,
            referenceInstant = referenceInstant
        )
    }

    fun calculateSchedule(
        date: LocalDate,
        locationData: LocationData,
        config: CalculationConfig,
        disabledPrayerNotifications: Set<PrayerType> = emptySet(),
        referenceInstant: Instant = Instant.now()
    ): DailyPrayerSchedule {
        val zoneId = try {
            ZoneId.of(locationData.timeZoneId)
        } catch (_: Exception) {
            ZoneId.systemDefault()
        }

        val coordinates = Coordinates(
            locationData.latitude,
            locationData.longitude
        )
        val dateComponents = DateComponents(
            date.year,
            date.monthValue,
            date.dayOfMonth
        )

        val params = mapCalculationMethod(config.method)
        params.madhab = mapMadhab(config.asrJuristic)
        params.highLatitudeRule = mapHighLatitudeRule(config.highLatitudeRule)

        val prayerTimes = PrayerTimes(
            coordinates,
            dateComponents,
            params
        )

        val rawPrayers: List<Pair<PrayerType, Instant?>> = listOf(
            Pair(PrayerType.FAJR, prayerTimes.fajr?.toInstant()?.plus(Duration.ofMinutes(config.fajrAdjustmentMinutes.toLong()))),
            Pair(PrayerType.SUNRISE, prayerTimes.sunrise?.toInstant()?.plus(Duration.ofMinutes(config.sunriseAdjustmentMinutes.toLong()))),
            Pair(PrayerType.DHUHR, prayerTimes.dhuhr?.toInstant()?.plus(Duration.ofMinutes(config.dhuhrAdjustmentMinutes.toLong()))),
            Pair(PrayerType.ASR, prayerTimes.asr?.toInstant()?.plus(Duration.ofMinutes(config.asrAdjustmentMinutes.toLong()))),
            Pair(PrayerType.MAGHRIB, prayerTimes.maghrib?.toInstant()?.plus(Duration.ofMinutes(config.maghribAdjustmentMinutes.toLong()))),
            Pair(PrayerType.ISHA, prayerTimes.isha?.toInstant()?.plus(Duration.ofMinutes(config.ishaAdjustmentMinutes.toLong())))
        )

        val nextPrayerType = rawPrayers.firstOrNull { (_, instant) ->
            (instant != null) && instant.isAfter(referenceInstant)
        }?.first

        val currentPrayerType = rawPrayers.lastOrNull { (_, instant) ->
            (instant != null) && !instant.isAfter(referenceInstant)
        }?.first

        val items = rawPrayers.mapNotNull { (type, instant) ->
            if (instant == null) return@mapNotNull null
            val localTime = instant.atZone(zoneId).toLocalTime()
            PrayerItem(
                type = type,
                instant = instant,
                localTime = localTime,
                isNext = (type == nextPrayerType),
                isCurrent = (type == currentPrayerType),
                isNotificationEnabled = !disabledPrayerNotifications.contains(type)
            )
        }

        val nextItem = items.firstOrNull { item -> item.isNext }
        val currentItem = items.firstOrNull { item -> item.isCurrent }
        val timeRemaining = nextItem?.let { Duration.between(referenceInstant, it.instant) }

        val formattedHijriDate = hijriOffsetProvider.getFormattedHijriDate(date, config.hijriOffsetDays)

        return DailyPrayerSchedule(
            date = date,
            hijriDateFormatted = formattedHijriDate,
            prayers = items,
            nextPrayer = nextItem,
            currentPrayer = currentItem,
            timeRemainingToNext = timeRemaining,
            locationData = locationData
        )
    }

    private fun mapCalculationMethod(method: CalculationMethod): com.batoulapps.adhan.CalculationParameters {
        return when (method) {
            CalculationMethod.MUSLIM_WORLD_LEAGUE -> com.batoulapps.adhan.CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
            CalculationMethod.EGYPTIAN -> com.batoulapps.adhan.CalculationMethod.EGYPTIAN.parameters
            CalculationMethod.KARACHI -> com.batoulapps.adhan.CalculationMethod.KARACHI.parameters
            CalculationMethod.UMM_AL_QURA -> com.batoulapps.adhan.CalculationMethod.UMM_AL_QURA.parameters
            CalculationMethod.DUBAI -> com.batoulapps.adhan.CalculationMethod.DUBAI.parameters
            CalculationMethod.MOON_SIGHTING_COMMITTEE -> com.batoulapps.adhan.CalculationMethod.MOON_SIGHTING_COMMITTEE.parameters
            CalculationMethod.NORTH_AMERICA -> com.batoulapps.adhan.CalculationMethod.NORTH_AMERICA.parameters
            CalculationMethod.KUWAIT -> com.batoulapps.adhan.CalculationMethod.KUWAIT.parameters
            CalculationMethod.QATAR -> com.batoulapps.adhan.CalculationMethod.QATAR.parameters
            CalculationMethod.SINGAPORE -> com.batoulapps.adhan.CalculationMethod.SINGAPORE.parameters
            CalculationMethod.TEHRAN -> {
                val params = com.batoulapps.adhan.CalculationMethod.OTHER.parameters
                params.fajrAngle = 17.7
                params.ishaAngle = 14.0
                params
            }
            CalculationMethod.TURKEY -> {
                val params = com.batoulapps.adhan.CalculationMethod.OTHER.parameters
                params.fajrAngle = 18.0
                params.ishaAngle = 17.0
                params
            }
            CalculationMethod.OTHER -> com.batoulapps.adhan.CalculationMethod.OTHER.parameters
        }
    }

    private fun mapMadhab(juristic: AsrJuristic): com.batoulapps.adhan.Madhab {
        return when (juristic) {
            AsrJuristic.SHAFI -> com.batoulapps.adhan.Madhab.SHAFI
            AsrJuristic.HANAFI -> com.batoulapps.adhan.Madhab.HANAFI
        }
    }

    private fun mapHighLatitudeRule(rule: HighLatitudeRule): com.batoulapps.adhan.HighLatitudeRule {
        return when (rule) {
            HighLatitudeRule.MIDDLE_OF_NIGHT -> com.batoulapps.adhan.HighLatitudeRule.MIDDLE_OF_THE_NIGHT
            HighLatitudeRule.SEVENTH_OF_NIGHT -> com.batoulapps.adhan.HighLatitudeRule.SEVENTH_OF_THE_NIGHT
            HighLatitudeRule.TWILIGHT_ANGLE -> com.batoulapps.adhan.HighLatitudeRule.TWILIGHT_ANGLE
        }
    }
}
