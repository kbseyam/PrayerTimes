package com.kbseyam.prayertimes.feature.prayertimes.domain.usecase

import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.feature.prayertimes.domain.repository.PrayerTimesRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

class FetchLocationUseCase @Inject constructor(
    private val prayerTimesRepository: PrayerTimesRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend operator fun invoke(): Resource<LocationData> = withContext(ioDispatcher) {
        prayerTimesRepository.refreshLocation()
    }
}
