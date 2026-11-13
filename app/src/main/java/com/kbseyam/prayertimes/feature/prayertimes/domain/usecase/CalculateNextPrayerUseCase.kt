package com.kbseyam.prayertimes.feature.prayertimes.domain.usecase

import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

class CalculateNextPrayerUseCase @Inject constructor() {
    operator fun invoke(
        schedule: DailyPrayerSchedule,
        referenceInstant: Instant = Instant.now(),
    ): DailyPrayerSchedule {
        val nextPrayerType = schedule.prayers.firstOrNull { item ->
            item.instant.isAfter(referenceInstant)
        }?.type

        val currentPrayerType = schedule.prayers.lastOrNull { item ->
            !item.instant.isAfter(referenceInstant)
        }?.type

        val updatedItems = schedule.prayers.map { item ->
            item.copy(
                isNext = (item.type == nextPrayerType),
                isCurrent = (item.type == currentPrayerType),
            )
        }

        val nextItem = updatedItems.firstOrNull { it.isNext }
        val currentItem = updatedItems.firstOrNull { it.isCurrent }
        val timeRemaining = nextItem?.let { Duration.between(referenceInstant, it.instant) }

        return schedule.copy(
            prayers = updatedItems,
            nextPrayer = nextItem,
            currentPrayer = currentItem,
            timeRemainingToNext = timeRemaining,
        )
    }
}
