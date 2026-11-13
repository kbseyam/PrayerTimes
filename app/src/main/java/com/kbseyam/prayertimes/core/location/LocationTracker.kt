package com.kbseyam.prayertimes.core.location

import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.Resource

interface LocationTracker {
    suspend fun getCurrentLocation(): Resource<LocationData>
    suspend fun getAddressFromCoordinates(latitude: Double, longitude: Double): LocationData?
    fun hasLocationPermission(): Boolean
}
