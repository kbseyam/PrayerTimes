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
import com.kbseyam.prayertimes.core.database.dao.CityDao
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.core.model.UserLocation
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
    private val cityDao: CityDao,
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
        val activeLocale = context.resources.configuration.locales[0]
        val cachedPrefs = runCatching {
            dataStoreManager.userPreferencesFlow.first()
        }.getOrNull()
        val cachedUserLocation = cachedPrefs?.userLocation ?: UserLocation.MAKKAH_DEFAULT
        val fallbackLocation = cachedPrefs?.locationData ?: cachedUserLocation.toLocationData(activeLocale)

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
            val deviceTimeZoneId = TimeZone.getDefault().id ?: ZoneId.systemDefault().id

            val nearestCity = runCatching { cityDao.getNearestCity(lat, lng) }.getOrNull()

            val newUserLocation = if (nearestCity != null) {
                val resolvedZone = nearestCity.timezone
                    .takeIf { it.isNotBlank() && runCatching { ZoneId.of(it) }.isSuccess }
                    ?: deviceTimeZoneId
                UserLocation(
                    cityNameAr = nearestCity.nameAr,
                    cityNameEn = nearestCity.nameEn,
                    countryCode = nearestCity.country,
                    latitude = lat,
                    longitude = lng,
                    elevation = nearestCity.elevation,
                    timeZoneId = resolvedZone,
                    isAutoGps = true,
                )
            } else {
                val addressResult = getAddressFromGeocoder(lat, lng, activeLocale)
                val cityName = addressResult?.first?.takeIf { it.isNotBlank() }
                    ?: cachedUserLocation.cityNameEn
                val countryCode = addressResult?.third?.takeIf { it.isNotBlank() }
                    ?: cachedUserLocation.countryCode
                UserLocation(
                    cityNameAr = null,
                    cityNameEn = cityName,
                    countryCode = countryCode,
                    latitude = lat,
                    longitude = lng,
                    elevation = 0,
                    timeZoneId = deviceTimeZoneId,
                    isAutoGps = true,
                )
            }

            dataStoreManager.updateUserLocation(newUserLocation)
            Resource.Success(newUserLocation.toLocationData(activeLocale))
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
        val activeLocale = context.resources.configuration.locales[0]
        val nearestCity = runCatching { cityDao.getNearestCity(latitude, longitude) }.getOrNull()
        if (nearestCity != null) {
            return@withContext UserLocation(
                cityNameAr = nearestCity.nameAr,
                cityNameEn = nearestCity.nameEn,
                countryCode = nearestCity.country,
                latitude = latitude,
                longitude = longitude,
                elevation = nearestCity.elevation,
                timeZoneId = nearestCity.timezone,
                isAutoGps = false,
            ).toLocationData(activeLocale)
        }

        val addressResult = getAddressFromGeocoder(latitude, longitude, activeLocale)
        val timeZoneId = TimeZone.getDefault().id ?: ZoneId.systemDefault().id

        addressResult?.let { (city, country, countryCode) ->
            LocationData(
                latitude = latitude,
                longitude = longitude,
                cityName = city.ifBlank { context.getString(R.string.unknown_city) },
                countryName = country.ifBlank { context.getString(R.string.unknown_country) },
                timeZoneId = timeZoneId,
                isCustomLocation = true,
                countryCode = countryCode,
            )
        }
    }

    override suspend fun regeocodeStoredLocation(locale: Locale?): LocationData? = withContext(ioDispatcher) {
        val prefs = runCatching {
            dataStoreManager.userPreferencesFlow.first()
        }.getOrNull() ?: return@withContext null

        val targetLocale = locale ?: context.resources.configuration.locales[0]
        val stored = prefs.userLocation

        if (stored.countryCode.isNotBlank() && stored.cityNameEn.isNotBlank()) {
            return@withContext stored.toLocationData(targetLocale)
        }

        val nearestCity = runCatching {
            cityDao.getNearestCity(stored.latitude, stored.longitude)
        }.getOrNull()

        if (nearestCity != null) {
            val updated = stored.copy(
                cityNameAr = nearestCity.nameAr,
                cityNameEn = nearestCity.nameEn,
                countryCode = nearestCity.country,
                elevation = nearestCity.elevation,
            )
            dataStoreManager.updateUserLocation(updated, triggerPresetPrompt = false)
            return@withContext updated.toLocationData(targetLocale)
        }

        resolveGeocodedLocation(prefs.locationData, targetLocale)
    }

    private suspend fun resolveGeocodedLocation(fallback: LocationData, locale: Locale? = null): LocationData {
        val (geocodedCity, geocodedCountry, geocodedCountryCode) = getAddressFromGeocoder(
            fallback.latitude,
            fallback.longitude,
            locale,
        ) ?: return fallback

        val city = geocodedCity.ifBlank { fallback.cityName }
        val country = geocodedCountry.ifBlank { fallback.countryName }
        val countryCode = geocodedCountryCode.ifBlank { fallback.countryCode }
        val updated = fallback.copy(
            cityName = city,
            countryName = country,
            countryCode = countryCode,
        )

        if ((updated.cityName != fallback.cityName) ||
            (updated.countryName != fallback.countryName) ||
            (updated.countryCode != fallback.countryCode)
        ) {
            dataStoreManager.updateLocation(updated, triggerPresetPrompt = false)
        }
        return updated
    }

    private suspend fun getAddressFromGeocoder(
        latitude: Double,
        longitude: Double,
        locale: Locale? = null,
    ): Triple<String, String, String>? = withContext(ioDispatcher) {
        val activeLocale = locale ?: context.resources.configuration.locales[0]
        val currentGeocoder = if (locale == null) geocoder else Geocoder(context, activeLocale)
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
                                        val countryCode = address.countryCode?.takeIf { it.isNotBlank() } ?: ""
                                        continuation.resume(Triple(city, country, countryCode))
                                    } else {
                                        continuation.resume(null)
                                    }
                                }

                                override fun onError(errorMessage: String?) {
                                    continuation.resume(null)
                                }
                            },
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
                    val countryCode = address.countryCode?.takeIf { it.isNotBlank() } ?: ""
                    Triple(city, country, countryCode)
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}
