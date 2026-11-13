package com.kbseyam.prayertimes.core.model

data class LocationData(
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val countryName: String,
    val timeZoneId: String,
    val isCustomLocation: Boolean = false
) {
    companion object {
        val MAKKAH_DEFAULT = LocationData(
            latitude = 21.4225,
            longitude = 39.8262,
            cityName = "Makkah",
            countryName = "Saudi Arabia",
            timeZoneId = "Asia/Riyadh",
            isCustomLocation = false
        )
    }
}
