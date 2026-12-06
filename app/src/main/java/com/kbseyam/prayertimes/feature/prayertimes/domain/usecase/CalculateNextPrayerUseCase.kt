package com.kbseyam.prayertimes.feature.prayertimes.domain.usecase

import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.PrayerType
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

class CalculateNextPrayerUseCase @Inject constructor() {
    operator fun invoke(
        schedule: DailyPrayerSchedule,
        referenceInstant: Instant = Instant.now(),
    ): DailyPrayerSchedule {
        val zoneId = runCatching { ZoneId.of(schedule.locationData.timeZoneId) }
            .getOrElse { ZoneId.systemDefault() }
        val isToday = (schedule.date == referenceInstant.atZone(zoneId).toLocalDate())

        if (!isToday) {
            val updatedItems = schedule.prayers.map { item ->
                if (item.isNext || item.isCurrent) {
                    item.copy(isNext = false, isCurrent = false)
                } else {
                    item
                }
            }
            return schedule.copy(
                prayers = updatedItems,
                nextPrayer = null,
                currentPrayer = null,
                timeRemainingToNext = null,
                nextDayFajr = null,
            )
        }

        val nextPrayerType = schedule.prayers.firstOrNull { item ->
            item.instant.isAfter(referenceInstant)
        }?.type

        val currentPrayerType = schedule.prayers.lastOrNull { item ->
            !item.instant.isAfter(referenceInstant)
        }?.type?.takeIf { it.isActualPrayer }

        val updatedItems = schedule.prayers.map { item ->
            item.copy(
                isNext = (item.type == nextPrayerType),
                isCurrent = (item.type == currentPrayerType),
            )
        }

        val nextItem = updatedItems.firstOrNull { it.isNext }
        val currentItem = updatedItems.firstOrNull { it.isCurrent }

        // Retain yesterday's Isha if current time is post-midnight before Fajr
        val resolvedCurrentItem = if (currentItem == null && (nextItem?.type == PrayerType.FAJR || nextPrayerType == PrayerType.FAJR) && schedule.currentPrayer?.type == PrayerType.ISHA) {
            schedule.currentPrayer
        } else {
            currentItem
        }

        // Retain or transition to tomorrow's Fajr if all today's prayers have passed (after Isha)
        val resolvedNextItem = when {
            nextItem != null -> nextItem
            schedule.nextPrayer?.type == PrayerType.FAJR && schedule.nextPrayer.instant.isAfter(referenceInstant) ->
                schedule.nextPrayer
            schedule.nextDayFajr != null && schedule.nextDayFajr.instant.isAfter(referenceInstant) ->
                schedule.nextDayFajr.copy(isNext = true)
            else -> null
        }

        val timeRemaining = resolvedNextItem?.let { Duration.between(referenceInstant, it.instant) }

        return schedule.copy(
            prayers = updatedItems,
            nextPrayer = resolvedNextItem,
            currentPrayer = resolvedCurrentItem,
            timeRemainingToNext = timeRemaining,
        )
    }
}
