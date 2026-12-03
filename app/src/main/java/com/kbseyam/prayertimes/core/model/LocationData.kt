package com.kbseyam.prayertimes.core.model

import android.content.Context
import androidx.compose.runtime.Immutable
import com.kbseyam.prayertimes.R
import java.time.ZoneId
import kotlin.math.abs

@Immutable
data class LocationData(
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val countryName: String,
    val timeZoneId: String,
    val isCustomLocation: Boolean = false,
) {
    /**
     * Checks if this location corresponds to Makkah al-Mukarramah based purely on geographical coordinates.
     */
    fun isMakkahDefault(): Boolean {
        return abs(latitude - MAKKAH_LATITUDE) < COORDINATE_TOLERANCE_DEGREES &&
                abs(longitude - MAKKAH_LONGITUDE) < COORDINATE_TOLERANCE_DEGREES
    }

    /**
     * Returns the city name directly as resolved by Geocoder (or fallback if empty).
     */
    fun getLocalizedCityName(context: Context): String {
        return cityName.ifBlank { context.getString(R.string.unknown_city) }
    }

    /**
     * Returns the country name directly as resolved by Geocoder (or fallback if empty).
     */
    fun getLocalizedCountryName(context: Context): String {
        return countryName.ifBlank { context.getString(R.string.unknown_country) }
    }

    /**
     * Display name for the city.
     */
    val displayCityName: String
        get() = cityName.ifBlank { "Unknown City" }

    /**
     * Display name for the country.
     */
    val displayCountryName: String
        get() = countryName.ifBlank { "Unknown Country" }

    /**
     * Validates that latitude and longitude fall within standard geographical ranges.
     */
    val isValidCoordinates: Boolean
        get() = (latitude in -90.0..90.0) && (longitude in -180.0..180.0)

    /**
     * Safely parses and returns the [ZoneId], falling back to system default if invalid.
     */
    fun getZoneId(): ZoneId {
        return runCatching { ZoneId.of(timeZoneId) }.getOrElse { ZoneId.systemDefault() }
    }

    companion object {
        const val MAKKAH_LATITUDE = 21.4225
        const val MAKKAH_LONGITUDE = 39.8262
        const val MAKKAH_TIMEZONE = "Asia/Riyadh"

        private const val COORDINATE_TOLERANCE_DEGREES = 0.01

        val MAKKAH_DEFAULT = LocationData(
            latitude = MAKKAH_LATITUDE,
            longitude = MAKKAH_LONGITUDE,
            cityName = "",
            countryName = "",
            timeZoneId = MAKKAH_TIMEZONE,
            isCustomLocation = false,
        )
    }
}
