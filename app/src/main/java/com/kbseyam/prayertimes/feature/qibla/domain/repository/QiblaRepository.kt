package com.kbseyam.prayertimes.feature.qibla.domain.repository

import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.Resource
import kotlinx.coroutines.flow.Flow

interface QiblaRepository {
    fun getInitialLocation(): LocationData
    fun observeLocation(): Flow<LocationData>
    suspend fun refreshLocation(): Resource<LocationData>
}
