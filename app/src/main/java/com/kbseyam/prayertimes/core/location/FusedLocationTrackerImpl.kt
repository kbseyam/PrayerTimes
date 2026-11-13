package com.kbseyam.prayertimes.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.Resource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.time.ZoneId
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class FusedLocationTrackerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fusedLocationProviderClient: FusedLocationProviderClient,
    private val geocoder: Geocoder,
    private val dataStoreManager: DataStoreManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : LocationTracker {

    override fun hasLocationPermission(): Boolean {
        val fineLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

        val coarseLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

        return fineLocation || coarseLocation
    }

    @SuppressLint("MissingPermission")
    override suspend fun getCurrentLocation(): Resource<LocationData> = withContext(ioDispatcher) {
        val cachedLocation = runCatching {
            dataStoreManager.userPreferencesFlow.first().locationData
        }.getOrDefault(LocationData.MAKKAH_DEFAULT)

        if (!hasLocationPermission()) {
            return@withContext Resource.Error(
                message = context.getString(R.string.location_error_permission_denied),
                data = cachedLocation,
            )
        }

        try {
            val location: Location? = try {
                fusedLocationProviderClient.getCurrentLocation(
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    CancellationTokenSource().token
                ).await()
            } catch (_: Exception) {
                fusedLocationProviderClient.lastLocation.await()
            }

            if (location == null) {
                return@withContext Resource.Error(
                    message = context.getString(R.string.location_error_unavailable),
                    data = cachedLocation,
                )
            }

            val lat = location.latitude
            val lng = location.longitude
            val timeZoneId = TimeZone.getDefault().id ?: ZoneId.systemDefault().id

            val addressResult = getAddressFromGeocoder(lat, lng)
            val cityName = addressResult?.first?.takeIf { it.isNotBlank() } ?: cachedLocation.cityName
            val countryName = addressResult?.second?.takeIf { it.isNotBlank() } ?: cachedLocation.countryName

            val newLocation = LocationData(
                latitude = lat,
                longitude = lng,
                cityName = cityName,
                countryName = countryName,
                timeZoneId = timeZoneId,
                isCustomLocation = false,
            )

            dataStoreManager.updateLocation(newLocation)
            Resource.Success(newLocation)
        } catch (e: Exception) {
            Resource.Error(
                exception = e,
                message = e.localizedMessage ?: context.getString(R.string.location_error_failed),
                data = cachedLocation,
            )
        }
    }

    override suspend fun getAddressFromCoordinates(
        latitude: Double,
        longitude: Double,
    ): LocationData? = withContext(ioDispatcher) {
        val addressResult = getAddressFromGeocoder(latitude, longitude)
        val timeZoneId = TimeZone.getDefault().id ?: ZoneId.systemDefault().id

        addressResult?.let { (city, country) ->
            LocationData(
                latitude = latitude,
                longitude = longitude,
                cityName = city.ifBlank { context.getString(R.string.unknown_city) },
                countryName = country.ifBlank { context.getString(R.string.unknown_country) },
                timeZoneId = timeZoneId,
                isCustomLocation = true,
            )
        }
    }

    private suspend fun getAddressFromGeocoder(
        latitude: Double,
        longitude: Double,
    ): Pair<String, String>? = withContext(ioDispatcher) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { continuation ->
                    try {
                        geocoder.getFromLocation(
                            latitude,
                            longitude,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    val address = addresses.firstOrNull()
                                    if (address != null) {
                                        val city = address.locality
                                            ?: address.subAdminArea
                                            ?: address.adminArea
                                            ?: ""
                                        val country = address.countryName ?: ""
                                        continuation.resume(Pair(city, country))
                                    } else {
                                        continuation.resume(null)
                                    }
                                }

                                override fun onError(errorMessage: String?) {
                                    continuation.resume(null)
                                }
                            }
                        )
                    } catch (_: Exception) {
                        continuation.resume(null)
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                val address = addresses?.firstOrNull()
                if (address != null) {
                    val city = address.locality
                        ?: address.subAdminArea
                        ?: address.adminArea
                        ?: ""
                    val country = address.countryName ?: ""
                    Pair(city, country)
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}
