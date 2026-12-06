package com.kbseyam.prayertimes.feature.qibla.data.repository

import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.location.LocationTracker
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.feature.qibla.domain.repository.QiblaRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QiblaRepositoryImpl @Inject constructor(
    private val dataStoreManager: DataStoreManager,
    private val locationTracker: LocationTracker,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : QiblaRepository {

    override fun getInitialLocation(): LocationData {
        return dataStoreManager.getInitialUserPreferences().locationData
    }

    override fun observeLocation(): Flow<LocationData> {
        return dataStoreManager.userPreferencesFlow
            .map { it.locationData }
            .distinctUntilChanged()
            .flowOn(ioDispatcher)
    }

    override suspend fun refreshLocation(): Resource<LocationData> = withContext(ioDispatcher) {
        locationTracker.getCurrentLocation()
    }
}
