package com.kbseyam.prayertimes.feature.qibla.domain.repository

import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.Resource

interface QiblaRepository {
    fun getCachedAutoGpsLocation(): LocationData? = null
    suspend fun refreshLocation(): Resource<LocationData>
}
