package com.kbseyam.prayertimes.feature.prayertimes.domain.usecase

import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.feature.prayertimes.domain.repository.PrayerTimesRepository
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

class GetInitialPrayerScheduleUseCase @Inject constructor(
    private val prayerTimesRepository: PrayerTimesRepository,
) {
    operator fun invoke(
        date: LocalDate = LocalDate.now(),
        referenceInstant: Instant = Instant.now(),
    ): DailyPrayerSchedule {
        return prayerTimesRepository.getInitialPrayerSchedule(date, referenceInstant)
    }
}
