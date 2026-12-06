package com.kbseyam.prayertimes.feature.qibla.domain.usecase

import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.feature.qibla.domain.repository.QiblaRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

class RefreshQiblaLocationUseCase @Inject constructor(
    private val qiblaRepository: QiblaRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend operator fun invoke(): Resource<LocationData> = withContext(ioDispatcher) {
        qiblaRepository.refreshLocation()
    }
}
