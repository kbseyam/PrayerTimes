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
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.kbseyam.prayertimes.core.database.dao.CityDao
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.LocationError
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.core.model.UserLocation
import com.kbseyam.prayertimes.core.model.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.ZoneId
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.seconds

@Singleton
class FusedLocationTrackerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fusedLocationProviderClient: FusedLocationProviderClient,
    private val geocoder: Geocoder,
    private val cityDao: CityDao,
    private val dataStoreManager: DataStoreManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : LocationTracker {

    private val backgroundGeocodeScope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val backgroundGeocodeJob = AtomicReference<Job?>(null)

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

    override suspend fun getCurrentLocation(): Resource<LocationData> =
        fetchCurrentLocation(persistToDataStore = true)

    override suspend fun getCurrentGpsLocationOnly(): Resource<LocationData> =
        fetchCurrentLocation(persistToDataStore = false)

    @SuppressLint("MissingPermission")
    private suspend fun fetchCurrentLocation(
        persistToDataStore: Boolean,
    ): Resource<LocationData> = withContext(ioDispatcher) {
        val activeLocale = context.resources.configuration.locales[0]

        suspend fun loadCachedPrefs(): UserPreferences? = if (persistToDataStore) {
            runCatching { dataStoreManager.userPreferencesFlow.first() }.getOrNull()
        } else {
            null
        }

        suspend fun loadFallbackLocation(): LocationData? {
            if (!persistToDataStore) return null
            val prefs = loadCachedPrefs()
            val cachedUserLocation = prefs?.userLocation ?: UserLocation.MAKKAH_DEFAULT
            return prefs?.locationData ?: cachedUserLocation.toLocationData(activeLocale)
        }

        if (!hasLocationPermission()) {
            return@withContext Resource.Error(
                locationError = LocationError.PERMISSION_DENIED,
                data = loadFallbackLocation(),
            )
        }

        try {
            val currentLocationRequest = CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .setMaxUpdateAgeMillis(MAX_UPDATE_AGE_MILLIS)
                .setDurationMillis(GPS_REQUEST_TIMEOUT.inWholeMilliseconds)
                .build()

            val location: Location? = coroutineScope {
                val cancellationTokenSource = CancellationTokenSource()
                val currentLocationTask = try {
                    fusedLocationProviderClient.getCurrentLocation(
                        currentLocationRequest,
                        cancellationTokenSource.token,
                    )
                } catch (e: SecurityException) {
                    cancellationTokenSource.cancel()
                    throw e
                } catch (e: CancellationException) {
                    cancellationTokenSource.cancel()
                    throw e
                } catch (_: Exception) {
                    cancellationTokenSource.cancel()
                    null
                }

                val lastLocationDeferred = async {
                    try {
                        Result.success(
                            withTimeoutOrNull(LAST_LOCATION_TIMEOUT) {
                                fusedLocationProviderClient.lastLocation.await()
                            },
                        )
                    } catch (e: SecurityException) {
                        Result.failure(e)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        Result.success(null)
                    }
                }

                val freshResult: Result<Location?> = if (currentLocationTask != null) {
                    try {
                        Result.success(
                            withTimeoutOrNull(GPS_REQUEST_TIMEOUT) {
                                currentLocationTask.await()
                            },
                        )
                    } catch (e: SecurityException) {
                        Result.failure(e)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        Result.success(null)
                    } finally {
                        cancellationTokenSource.cancel()
                    }
                } else {
                    Result.success(null)
                }

                val freshLocation = freshResult.getOrNull()
                if (freshLocation != null) {
                    lastLocationDeferred.cancel()
                    freshLocation
                } else {
                    val freshError = freshResult.exceptionOrNull()
                    if (freshError is SecurityException) {
                        lastLocationDeferred.cancel()
                        throw freshError
                    }
                    lastLocationDeferred.await().getOrThrow()
                }
            }

            if (location == null) {
                return@withContext Resource.Error(
                    locationError = LocationError.UNAVAILABLE,
                    data = loadFallbackLocation(),
                )
            }

            val lat = location.latitude
            val lng = location.longitude
            val resolvedTimeZoneId = resolveAutoGpsTimeZoneId(
                deviceTimeZoneId = TimeZone.getDefault().id,
                nearestCityTimezone = null,
            )

            val nearestCity = runCatching { cityDao.getNearestCity(lat, lng) }.getOrNull()

            val newUserLocation = if (nearestCity != null) {
                backgroundGeocodeJob.getAndSet(null)?.cancel()
                val cityAwareZoneId = resolveAutoGpsTimeZoneId(
                    deviceTimeZoneId = TimeZone.getDefault().id,
                    nearestCityTimezone = nearestCity.timezone,
                )
                UserLocation(
                    cityNameAr = nearestCity.nameAr,
                    cityNameEn = nearestCity.nameEn,
                    countryCode = nearestCity.country,
                    latitude = lat,
                    longitude = lng,
                    elevation = nearestCity.elevation,
                    timeZoneId = cityAwareZoneId,
                    isAutoGps = true,
                )
            } else {
                val cachedUserLocation = if (persistToDataStore) {
                    loadCachedPrefs()?.userLocation ?: UserLocation.MAKKAH_DEFAULT
                } else {
                    null
                }
                val tempCityName = cachedUserLocation?.cityNameEn.orEmpty()
                val tempCountryCode = cachedUserLocation?.countryCode.orEmpty()
                UserLocation(
                    cityNameAr = null,
                    cityNameEn = tempCityName,
                    countryCode = tempCountryCode,
                    latitude = lat,
                    longitude = lng,
                    elevation = 0,
                    timeZoneId = resolvedTimeZoneId,
                    isAutoGps = true,
                )
            }

            if (persistToDataStore) {
                dataStoreManager.updateUserLocation(newUserLocation)
                if (nearestCity == null) {
                    scheduleBackgroundGeocode(
                        latitude = lat,
                        longitude = lng,
                        initialCityName = newUserLocation.cityNameEn,
                        initialCountryCode = newUserLocation.countryCode,
                        locale = activeLocale,
                    )
                }
            }
            Resource.Success(newUserLocation.toLocationData(activeLocale))
        } catch (e: SecurityException) {
            Resource.Error(
                exception = e,
                locationError = LocationError.PERMISSION_DENIED,
                data = loadFallbackLocation(),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Resource.Error(
                exception = e,
                message = e.localizedMessage,
                locationError = LocationError.FAILED,
                data = loadFallbackLocation(),
            )
        }
    }

    private fun scheduleBackgroundGeocode(
        latitude: Double,
        longitude: Double,
        initialCityName: String,
        initialCountryCode: String,
        locale: Locale,
    ) {
        val geocodeJob = backgroundGeocodeScope.launch {
            val addressResult = getAddressFromGeocoder(latitude, longitude, locale) ?: return@launch
            val geocodedCity = addressResult.first.takeIf { it.isNotBlank() } ?: initialCityName
            val geocodedCountryCode = addressResult.third.takeIf { it.isNotBlank() } ?: initialCountryCode
            if ((geocodedCity == initialCityName) && (geocodedCountryCode == initialCountryCode)) {
                return@launch
            }
            val latest = runCatching {
                dataStoreManager.userPreferencesFlow.first().userLocation
            }.getOrNull() ?: return@launch
            if (latest.isAutoGps && (latest.latitude == latitude) && (latest.longitude == longitude)) {
                val updated = latest.copy(
                    cityNameAr = null,
                    cityNameEn = geocodedCity,
                    countryCode = geocodedCountryCode,
                )
                if (updated != latest) {
                    dataStoreManager.updateUserLocation(updated, triggerPresetPrompt = false)
                }
            }
        }
        backgroundGeocodeJob.getAndSet(geocodeJob)?.cancel()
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
                cityName = city.trim(),
                countryName = country.trim(),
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
        withTimeoutOrNull(GEOCODER_TIMEOUT) {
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
                                            if (continuation.isActive) {
                                                continuation.resume(Triple(city, country, countryCode))
                                            }
                                        } else if (continuation.isActive) {
                                            continuation.resume(null)
                                        }
                                    }

                                    override fun onError(errorMessage: String?) {
                                        if (continuation.isActive) {
                                            continuation.resume(null)
                                        }
                                    }
                                },
                            )
                        } catch (_: Exception) {
                            if (continuation.isActive) {
                                continuation.resume(null)
                            }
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

    internal companion object {
        const val MAX_UPDATE_AGE_MILLIS = 30_000L
        val GPS_REQUEST_TIMEOUT = 10.seconds
        val LAST_LOCATION_TIMEOUT = 2.seconds
        val GEOCODER_TIMEOUT = 5.seconds

        internal fun resolveAutoGpsTimeZoneId(
            deviceTimeZoneId: String?,
            nearestCityTimezone: String?,
        ): String {
            val validDeviceZone = deviceTimeZoneId
                ?.takeIf { it.isNotBlank() && runCatching { ZoneId.of(it) }.isSuccess }
            if (validDeviceZone != null) return validDeviceZone

            val validCityZone = nearestCityTimezone
                ?.takeIf { it.isNotBlank() && runCatching { ZoneId.of(it) }.isSuccess }
            return validCityZone ?: ZoneId.systemDefault().id
        }
    }
}
