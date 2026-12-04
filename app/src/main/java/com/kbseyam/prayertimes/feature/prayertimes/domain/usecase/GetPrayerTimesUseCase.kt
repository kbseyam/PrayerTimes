package com.kbseyam.prayertimes.feature.prayertimes.domain.usecase

import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.feature.prayertimes.domain.repository.PrayerTimesRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

class GetPrayerTimesUseCase @Inject constructor(
    private val prayerTimesRepository: PrayerTimesRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    operator fun invoke(
        date: LocalDate? = null,
        referenceInstant: Instant? = null,
        dayOffset: Long = 0L,
    ): Flow<DailyPrayerSchedule> {
        return prayerTimesRepository.getPrayerScheduleFlow(date, referenceInstant, dayOffset)
            .flowOn(ioDispatcher)
    }
}
