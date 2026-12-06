package com.kbseyam.prayertimes.feature.qibla.domain.usecase

import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.feature.qibla.domain.repository.QiblaRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject

class ObserveQiblaLocationUseCase @Inject constructor(
    private val qiblaRepository: QiblaRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    fun getInitial(): LocationData = qiblaRepository.getInitialLocation()

    operator fun invoke(): Flow<LocationData> {
        return qiblaRepository.observeLocation()
            .flowOn(ioDispatcher)
    }
}
