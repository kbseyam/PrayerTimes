package com.kbseyam.prayertimes.navigation

import com.kbseyam.prayertimes.core.model.CitySearchPurpose
import kotlinx.serialization.Serializable

@Serializable
object MainDestination

@Serializable
object PrayerTimesDestination

@Serializable
object QiblaDestination

@Serializable
object SavedCitiesDestination

@Serializable
object SettingsDestination

@Serializable
object AlarmSettingsDestination

@Serializable
data class CitySearchDestination(
    val purpose: CitySearchPurpose = CitySearchPurpose.SELECT_PRIMARY_CITY,
)
