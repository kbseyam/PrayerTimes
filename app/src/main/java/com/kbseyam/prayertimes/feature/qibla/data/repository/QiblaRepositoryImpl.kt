package com.kbseyam.prayertimes.feature.qibla.data.repository

import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.location.LocationTracker
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.core.model.UserLocation
import com.kbseyam.prayertimes.feature.qibla.domain.repository.QiblaRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QiblaRepositoryImpl @Inject constructor(
    private val locationTracker: LocationTracker,
    private val dataStoreManager: DataStoreManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : QiblaRepository {

    override fun getCachedAutoGpsLocation(): LocationData? {
        val prefs = dataStoreManager.getInitialUserPreferences()
        val userLocation = prefs.userLocation
        return if (userLocation.isAutoGps && (userLocation != UserLocation.MAKKAH_DEFAULT)) {
            prefs.locationData
        } else {
            null
        }
    }

    override suspend fun refreshLocation(): Resource<LocationData> = withContext(ioDispatcher) {
        locationTracker.getCurrentGpsLocationOnly()
    }
}
