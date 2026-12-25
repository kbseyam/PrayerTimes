package com.kbseyam.prayertimes.core.location

import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.Resource
import java.util.Locale

interface LocationTracker {
    suspend fun getCurrentLocation(): Resource<LocationData>
    suspend fun getCurrentGpsLocationOnly(): Resource<LocationData> = getCurrentLocation()
    suspend fun getAddressFromCoordinates(latitude: Double, longitude: Double): LocationData?
    suspend fun regeocodeStoredLocation(locale: Locale? = null): LocationData?
    fun hasLocationPermission(): Boolean
}
