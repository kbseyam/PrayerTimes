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
import java.util.Locale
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

        val fallbackLocation = resolveGeocodedLocation(cachedLocation)

        if (!hasLocationPermission()) {
            return@withContext Resource.Error(
                message = context.getString(R.string.location_error_permission_denied),
                data = fallbackLocation,
            )
        }

        try {
            val location: Location? = try {
                fusedLocationProviderClient.getCurrentLocation(
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    CancellationTokenSource().token,
                ).await()
            } catch (_: Exception) {
                fusedLocationProviderClient.lastLocation.await()
            }

            if (location == null) {
                return@withContext Resource.Error(
                    message = context.getString(R.string.location_error_unavailable),
                    data = fallbackLocation,
                )
            }

            val lat = location.latitude
            val lng = location.longitude
            val timeZoneId = TimeZone.getDefault().id ?: ZoneId.systemDefault().id

            val addressResult = getAddressFromGeocoder(lat, lng)
            val cityName = addressResult?.first?.takeIf { it.isNotBlank() } ?: fallbackLocation.cityName
            val countryName = addressResult?.second?.takeIf { it.isNotBlank() } ?: fallbackLocation.countryName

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
                data = fallbackLocation,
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

    override suspend fun regeocodeStoredLocation(locale: Locale?): LocationData? = withContext(ioDispatcher) {
        val cachedLocation = runCatching {
            dataStoreManager.userPreferencesFlow.first().locationData
        }.getOrNull() ?: return@withContext null

        resolveGeocodedLocation(cachedLocation, locale)
    }

    private suspend fun resolveGeocodedLocation(fallback: LocationData, locale: Locale? = null): LocationData {
        val (geocodedCity, geocodedCountry) = getAddressFromGeocoder(
            fallback.latitude,
            fallback.longitude,
            locale,
        ) ?: return fallback

        val city = geocodedCity.ifBlank { fallback.cityName }
        val country = geocodedCountry.ifBlank { fallback.countryName }
        val updated = fallback.copy(cityName = city, countryName = country)

        if ((updated.cityName != fallback.cityName) || (updated.countryName != fallback.countryName)) {
            dataStoreManager.updateLocation(updated)
        }
        return updated
    }

    private suspend fun getAddressFromGeocoder(
        latitude: Double,
        longitude: Double,
        locale: Locale? = null,
    ): Pair<String, String>? = withContext(ioDispatcher) {
        val activeLocale = locale ?: context.resources.configuration.locales[0]
        val currentGeocoder = Geocoder(context, activeLocale)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { continuation ->
                    try {
                        currentGeocoder.getFromLocation(
                            latitude,
                            longitude,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    val address = addresses.firstOrNull()
                                    if (address != null) {
                                        val city = address.locality?.takeIf { it.isNotBlank() }
                                            ?: address.subAdminArea?.takeIf { it.isNotBlank() }
                                            ?: address.adminArea?.takeIf { it.isNotBlank() }
                                            ?: address.featureName?.takeIf { it.isNotBlank() }
                                            ?: ""
                                        val country = address.countryName?.takeIf { it.isNotBlank() } ?: ""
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
                val addresses = currentGeocoder.getFromLocation(latitude, longitude, 1)
                val address = addresses?.firstOrNull()
                if (address != null) {
                    val city = address.locality?.takeIf { it.isNotBlank() }
                        ?: address.subAdminArea?.takeIf { it.isNotBlank() }
                        ?: address.adminArea?.takeIf { it.isNotBlank() }
                        ?: address.featureName?.takeIf { it.isNotBlank() }
                        ?: ""
                    val country = address.countryName?.takeIf { it.isNotBlank() } ?: ""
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
