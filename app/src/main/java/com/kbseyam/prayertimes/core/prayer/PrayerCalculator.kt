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

        val isToday = (date == referenceInstant.atZone(zoneId).toLocalDate())

        val nextPrayerType = if (isToday) {
            rawPrayers.firstOrNull { (_, instant) ->
                (instant != null) && instant.isAfter(referenceInstant)
            }?.first
        } else null

        val currentPrayerType = if (isToday) {
            rawPrayers.lastOrNull { (_, instant) ->
                (instant != null) && !instant.isAfter(referenceInstant)
            }?.first?.takeIf { it.isActualPrayer }
        } else null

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

        val baseNextItem = items.firstOrNull { item -> item.isNext }
        val baseCurrentItem = items.firstOrNull { item -> item.isCurrent }

        // Post-midnight edge case: between 00:00 and today's Fajr, calculate yesterday's Isha as current prayer
        val resolvedCurrentItem = if (isToday && (baseNextItem?.type == PrayerType.FAJR || nextPrayerType == PrayerType.FAJR) && baseCurrentItem == null) {
            val yesterdayComponents = DateComponents(date.minusDays(1).year, date.minusDays(1).monthValue, date.minusDays(1).dayOfMonth)
            val yesterdayTimes = PrayerTimes(coordinates, yesterdayComponents, params)
            yesterdayTimes.isha?.toInstant()?.plus(Duration.ofMinutes(config.ishaAdjustmentMinutes.toLong()))?.let { yesterdayIshaInstant ->
                PrayerItem(
                    type = PrayerType.ISHA,
                    instant = yesterdayIshaInstant,
                    localTime = yesterdayIshaInstant.atZone(zoneId).toLocalTime(),
                    isNext = false,
                    isCurrent = true,
                    isNotificationEnabled = !disabledPrayerNotifications.contains(PrayerType.ISHA)
                )
            }
        } else {
            baseCurrentItem
        }

        val tomorrowFajrItem = if (isToday) {
            val tomorrowComponents = DateComponents(date.plusDays(1).year, date.plusDays(1).monthValue, date.plusDays(1).dayOfMonth)
            val tomorrowTimes = PrayerTimes(coordinates, tomorrowComponents, params)
            tomorrowTimes.fajr?.toInstant()?.plus(Duration.ofMinutes(config.fajrAdjustmentMinutes.toLong()))?.let { tomorrowFajrInstant ->
                PrayerItem(
                    type = PrayerType.FAJR,
                    instant = tomorrowFajrInstant,
                    localTime = tomorrowFajrInstant.atZone(zoneId).toLocalTime(),
                    isNext = false,
                    isCurrent = false,
                    isNotificationEnabled = !disabledPrayerNotifications.contains(PrayerType.FAJR)
                )
            }
        } else {
            null
        }

        // After Isha edge case: all today's prayers have passed, evaluate tomorrow's Fajr as next prayer
        val resolvedNextItem = if (isToday && baseNextItem == null && rawPrayers.all { (_, instant) -> instant != null && !instant.isAfter(referenceInstant) }) {
            tomorrowFajrItem?.copy(isNext = true)
        } else {
            baseNextItem
        }

        val timeRemaining = resolvedNextItem?.let { Duration.between(referenceInstant, it.instant) }

        val hijrahDate = hijriOffsetProvider.getHijrahDate(date, config.hijriOffsetDays)
        val formattedHijriDate = hijriOffsetProvider.getFormattedHijriDate(date, config.hijriOffsetDays)

        return DailyPrayerSchedule(
            date = date,
            hijrahDate = hijrahDate,
            hijriDateFormatted = formattedHijriDate,
            prayers = items,
            nextPrayer = resolvedNextItem,
            currentPrayer = resolvedCurrentItem,
            timeRemainingToNext = timeRemaining,
            locationData = locationData,
            nextDayFajr = tomorrowFajrItem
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
