package com.kbseyam.prayertimes.feature.prayertimes.domain.usecase

import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.feature.prayertimes.domain.repository.PrayerTimesRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject

class ObserveLocationUseCase @Inject constructor(
    private val prayerTimesRepository: PrayerTimesRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    operator fun invoke(): Flow<LocationData> {
        return prayerTimesRepository.observeLocation()
            .flowOn(ioDispatcher)
    }
}
