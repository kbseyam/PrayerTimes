package com.kbseyam.prayertimes.feature.prayertimes.domain.usecase

import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.LocationData
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ObserveLocationUseCase @Inject constructor(
    private val dataStoreManager: DataStoreManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    operator fun invoke(): Flow<LocationData> {
        return dataStoreManager.userPreferencesFlow
            .map { it.locationData }
            .flowOn(ioDispatcher)
    }
}
