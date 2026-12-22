package com.kbseyam.prayertimes.core.model

import androidx.compose.runtime.Immutable
import java.time.ZoneId
import java.util.Locale

@Immutable
data class UserLocation(
    val cityNameAr: String?,
    val cityNameEn: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val elevation: Int,
    val timeZoneId: String,
    val isAutoGps: Boolean,
) {
    fun getLocalizedCityName(locale: Locale = Locale.getDefault()): String {
        val isArabic = locale.language.equals("ar", ignoreCase = true)
        return if (isArabic && !cityNameAr.isNullOrBlank()) cityNameAr else cityNameEn
    }

    fun getLocalizedCountryName(locale: Locale = Locale.getDefault()): String {
        return getCachedDisplayCountry(countryCode, locale)
    }

    fun getZoneId(): ZoneId {
        return runCatching { ZoneId.of(timeZoneId) }.getOrElse { ZoneId.systemDefault() }
    }

    fun toLocationData(locale: Locale = Locale.getDefault()): LocationData {
        return LocationData(
            latitude = latitude,
            longitude = longitude,
            cityName = cityNameEn,
            countryName = getLocalizedCountryName(locale),
            timeZoneId = timeZoneId,
            isCustomLocation = !isAutoGps,
            cityNameAr = cityNameAr,
            countryCode = countryCode,
            elevation = elevation,
        )
    }

    companion object {
        val MAKKAH_DEFAULT = UserLocation(
            cityNameAr = "مكة المكرمة",
            cityNameEn = "Makkah",
            countryCode = "SA",
            latitude = LocationData.MAKKAH_LATITUDE,
            longitude = LocationData.MAKKAH_LONGITUDE,
            elevation = 333,
            timeZoneId = LocationData.MAKKAH_TIMEZONE,
            isAutoGps = true,
        )
    }
}

@Immutable
data class SavedManualCity(
    val cityId: Int,
    val cityNameAr: String?,
    val cityNameEn: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val elevation: Int,
    val timeZoneId: String,
) {
    fun getLocalizedCityName(locale: Locale = Locale.getDefault()): String {
        val isArabic = locale.language.equals("ar", ignoreCase = true)
        return if (isArabic && !cityNameAr.isNullOrBlank()) cityNameAr else cityNameEn
    }

    fun getLocalizedCountryName(locale: Locale = Locale.getDefault()): String {
        return getCachedDisplayCountry(countryCode, locale)
    }

    fun toUserLocation(isAutoGps: Boolean = false): UserLocation {
        return UserLocation(
            cityNameAr = cityNameAr,
            cityNameEn = cityNameEn,
            countryCode = countryCode,
            latitude = latitude,
            longitude = longitude,
            elevation = elevation,
            timeZoneId = timeZoneId,
            isAutoGps = isAutoGps,
        )
    }
}
