package com.kbseyam.prayertimes.core.prayer

import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.CalendarUtil
import com.batoulapps.adhan2.data.DateComponents
import com.batoulapps.adhan2.data.TimeComponents
import com.batoulapps.adhan2.internal.SolarTime
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.UserPreferences
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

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
            referenceInstant = referenceInstant,
            isJumuahNotificationEnabled = userPreferences.isJumuahNotificationEnabled,
        )
    }

    fun calculateSchedule(
        date: LocalDate,
        locationData: LocationData,
        config: CalculationConfig,
        disabledPrayerNotifications: Set<PrayerType> = emptySet(),
        referenceInstant: Instant = Instant.now(),
        isJumuahNotificationEnabled: Boolean = true,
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

        val params = mapCalculationMethod(config.method).copy(
            madhab = mapMadhab(config.asrJuristic),
            highLatitudeRule = mapHighLatitudeRule(config.highLatitudeRule)
        )

        val prayerTimes = runCatching {
            PrayerTimes(
                coordinates,
                dateComponents,
                params
            )
        }.getOrNull()

        val resolvedMaghrib = resolveMaghribInstant(
            method = config.method,
            coordinates = coordinates,
            dateComponents = dateComponents,
            params = params,
            defaultMaghrib = prayerTimes?.maghrib?.toJavaInstant(),
        )

        val rawPrayers: List<Pair<PrayerType, Instant?>> = listOf(
            Pair(PrayerType.FAJR, prayerTimes?.fajr?.toJavaInstant()?.plus(Duration.ofMinutes(config.fajrAdjustmentMinutes.toLong()))),
            Pair(PrayerType.SUNRISE, prayerTimes?.sunrise?.toJavaInstant()?.plus(Duration.ofMinutes(config.sunriseAdjustmentMinutes.toLong()))),
            Pair(PrayerType.DHUHR, prayerTimes?.dhuhr?.toJavaInstant()?.plus(Duration.ofMinutes(config.dhuhrAdjustmentMinutes.toLong()))),
            Pair(PrayerType.ASR, prayerTimes?.asr?.toJavaInstant()?.plus(Duration.ofMinutes(config.asrAdjustmentMinutes.toLong()))),
            Pair(PrayerType.MAGHRIB, resolvedMaghrib?.plus(Duration.ofMinutes(config.maghribAdjustmentMinutes.toLong()))),
            Pair(PrayerType.ISHA, prayerTimes?.isha?.toJavaInstant()?.plus(Duration.ofMinutes(config.ishaAdjustmentMinutes.toLong())))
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

        val isFriday = date.dayOfWeek == DayOfWeek.FRIDAY
        val items = rawPrayers.mapNotNull { (type, instant) ->
            if (instant == null) return@mapNotNull null
            val localTime = instant.atZone(zoneId).toLocalTime()
            val isNotificationEnabled = if ((type == PrayerType.DHUHR) && isFriday) {
                isJumuahNotificationEnabled
            } else {
                !disabledPrayerNotifications.contains(type)
            }
            PrayerItem(
                type = type,
                instant = instant,
                localTime = localTime,
                isNext = (type == nextPrayerType),
                isCurrent = (type == currentPrayerType),
                isNotificationEnabled = isNotificationEnabled,
            )
        }

        val baseNextItem = items.firstOrNull { item -> item.isNext }
        val baseCurrentItem = items.firstOrNull { item -> item.isCurrent }

        // Post-midnight edge case: between 00:00 and today's Fajr, calculate yesterday's Isha as current prayer
        val resolvedCurrentItem = if (isToday && (baseNextItem?.type == PrayerType.FAJR || nextPrayerType == PrayerType.FAJR) && baseCurrentItem == null) {
            val yesterday = date.minusDays(1)
            val yesterdayComponents = DateComponents(yesterday.year, yesterday.monthValue, yesterday.dayOfMonth)
            val yesterdayTimes = runCatching { PrayerTimes(coordinates, yesterdayComponents, params) }.getOrNull()
            yesterdayTimes?.isha?.toJavaInstant()?.plus(Duration.ofMinutes(config.ishaAdjustmentMinutes.toLong()))?.let { yesterdayIshaInstant ->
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
            val tomorrow = date.plusDays(1)
            val tomorrowComponents = DateComponents(tomorrow.year, tomorrow.monthValue, tomorrow.dayOfMonth)
            val tomorrowTimes = runCatching { PrayerTimes(coordinates, tomorrowComponents, params) }.getOrNull()
            tomorrowTimes?.fajr?.toJavaInstant()?.plus(Duration.ofMinutes(config.fajrAdjustmentMinutes.toLong()))?.let { tomorrowFajrInstant ->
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

        return DailyPrayerSchedule(
            date = date,
            hijrahDate = hijrahDate,
            prayers = items,
            nextPrayer = resolvedNextItem,
            currentPrayer = resolvedCurrentItem,
            timeRemainingToNext = timeRemaining,
            locationData = locationData,
            nextDayFajr = tomorrowFajrItem
        )
    }

    private fun resolveMaghribInstant(
        method: CalculationMethod,
        coordinates: Coordinates,
        dateComponents: DateComponents,
        params: com.batoulapps.adhan2.CalculationParameters,
        defaultMaghrib: Instant?,
    ): Instant? {
        if (method != CalculationMethod.TEHRAN || defaultMaghrib == null) return defaultMaghrib
        val solarTime = SolarTime(dateComponents, coordinates)
        val maghribHours = solarTime.timeForSolarAngle(-TEHRAN_MAGHRIB_ANGLE, true)
        val timeComponents = TimeComponents.fromDouble(maghribHours) ?: return defaultMaghrib
        val localDateTime = timeComponents.dateComponents(dateComponents)
        val rounded = CalendarUtil.roundedMinute(localDateTime, rounding = params.rounding)
        return with(CalendarUtil) { rounded.toUtcInstant() }.toJavaInstant()
    }

    private fun mapCalculationMethod(method: CalculationMethod): com.batoulapps.adhan2.CalculationParameters {
        return when (method) {
            CalculationMethod.MUSLIM_WORLD_LEAGUE -> com.batoulapps.adhan2.CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
            CalculationMethod.EGYPTIAN -> com.batoulapps.adhan2.CalculationMethod.EGYPTIAN.parameters
            CalculationMethod.KARACHI -> com.batoulapps.adhan2.CalculationMethod.KARACHI.parameters
            CalculationMethod.UMM_AL_QURA -> com.batoulapps.adhan2.CalculationMethod.UMM_AL_QURA.parameters
            CalculationMethod.DUBAI -> com.batoulapps.adhan2.CalculationMethod.DUBAI.parameters
            CalculationMethod.MOON_SIGHTING_COMMITTEE -> com.batoulapps.adhan2.CalculationMethod.MOON_SIGHTING_COMMITTEE.parameters
            CalculationMethod.NORTH_AMERICA -> com.batoulapps.adhan2.CalculationMethod.NORTH_AMERICA.parameters
            CalculationMethod.KUWAIT -> com.batoulapps.adhan2.CalculationMethod.KUWAIT.parameters
            CalculationMethod.QATAR -> com.batoulapps.adhan2.CalculationMethod.QATAR.parameters
            CalculationMethod.SINGAPORE -> com.batoulapps.adhan2.CalculationMethod.SINGAPORE.parameters
            CalculationMethod.TEHRAN -> com.batoulapps.adhan2.CalculationMethod.OTHER.parameters.copy(
                fajrAngle = 17.7,
                ishaAngle = 14.0,
            )
            CalculationMethod.TURKEY -> com.batoulapps.adhan2.CalculationMethod.TURKEY.parameters
            CalculationMethod.OTHER -> com.batoulapps.adhan2.CalculationMethod.OTHER.parameters
        }
    }

    private fun mapMadhab(juristic: AsrJuristic): com.batoulapps.adhan2.Madhab {
        return when (juristic) {
            AsrJuristic.SHAFI -> com.batoulapps.adhan2.Madhab.SHAFI
            AsrJuristic.HANAFI -> com.batoulapps.adhan2.Madhab.HANAFI
        }
    }

    private fun mapHighLatitudeRule(rule: HighLatitudeRule): com.batoulapps.adhan2.HighLatitudeRule {
        return when (rule) {
            HighLatitudeRule.MIDDLE_OF_NIGHT -> com.batoulapps.adhan2.HighLatitudeRule.MIDDLE_OF_THE_NIGHT
            HighLatitudeRule.SEVENTH_OF_NIGHT -> com.batoulapps.adhan2.HighLatitudeRule.SEVENTH_OF_THE_NIGHT
            HighLatitudeRule.TWILIGHT_ANGLE -> com.batoulapps.adhan2.HighLatitudeRule.TWILIGHT_ANGLE
        }
    }

    private fun kotlin.time.Instant.toJavaInstant(): Instant {
        return Instant.ofEpochMilli(toEpochMilliseconds())
    }

    companion object {
        private const val TEHRAN_MAGHRIB_ANGLE = 4.5
        const val HIGH_LATITUDE_THRESHOLD_DEGREES = 48.0

        fun isHighLatitude(latitude: Double): Boolean {
            return abs(latitude) in HIGH_LATITUDE_THRESHOLD_DEGREES..90.0
        }
    }
}
