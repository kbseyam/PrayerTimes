package com.kbseyam.prayertimes.feature.qibla.domain.usecase

import android.hardware.GeomagneticField
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.Qibla
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.feature.qibla.domain.model.QiblaInfo
import javax.inject.Inject
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class CalculateQiblaUseCase @Inject constructor() {

    operator fun invoke(
        locationData: LocationData,
        timestampMillis: Long = System.currentTimeMillis(),
    ): QiblaInfo {
        val rawDirection = Qibla(Coordinates(locationData.latitude, locationData.longitude)).direction
        val normalizedBearing = ((rawDirection % 360.0) + 360.0) % 360.0
        val distanceKm = calculateHaversineDistanceKm(
            lat1 = locationData.latitude,
            lon1 = locationData.longitude,
        )
        val declination = runCatching {
            GeomagneticField(
                locationData.latitude.toFloat(),
                locationData.longitude.toFloat(),
                locationData.elevation.toFloat(),
                timestampMillis,
            ).declination
        }.getOrDefault(0f)

        return QiblaInfo(
            bearingDegrees = normalizedBearing,
            declinationDegrees = declination,
            isAtKaaba = distanceKm < AT_KAABA_THRESHOLD_KM,
        )
    }

    private fun calculateHaversineDistanceKm(
        lat1: Double,
        lon1: Double,
    ): Double {
        val dLat = Math.toRadians(KAABA_LATITUDE - lat1)
        val dLon = Math.toRadians(KAABA_LONGITUDE - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(KAABA_LATITUDE)

        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(rLat1) * cos(rLat2) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_KM * c
    }

    private companion object {
        const val KAABA_LATITUDE = 21.4225241
        const val KAABA_LONGITUDE = 39.8261818
        const val EARTH_RADIUS_KM = 6371.0
        const val AT_KAABA_THRESHOLD_KM = 0.5
    }
}
