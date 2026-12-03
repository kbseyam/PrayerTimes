package com.kbseyam.prayertimes.feature.prayertimes.domain.usecase

import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.feature.prayertimes.domain.repository.PrayerTimesRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

class TogglePrayerNotificationUseCase @Inject constructor(
    private val prayerTimesRepository: PrayerTimesRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend operator fun invoke(prayerType: PrayerType, enabled: Boolean) = withContext(ioDispatcher) {
        prayerTimesRepository.togglePrayerNotification(prayerType, enabled)
    }
}
