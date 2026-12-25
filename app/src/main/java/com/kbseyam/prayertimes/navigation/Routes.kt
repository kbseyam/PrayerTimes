package com.kbseyam.prayertimes.navigation

import androidx.navigation3.runtime.NavKey
import com.kbseyam.prayertimes.core.model.CitySearchPurpose
import kotlinx.serialization.Serializable

@Serializable
data object PrayerTimesDestination : NavKey

@Serializable
data object QiblaDestination : NavKey

@Serializable
data object SavedCitiesDestination : NavKey

@Serializable
data class SavedCityDetailDestination(
    val cityId: Int,
) : NavKey

@Serializable
data object SettingsDestination : NavKey

@Serializable
data object AlarmSettingsDestination : NavKey

@Serializable
data class CitySearchDestination(
    val purpose: CitySearchPurpose = CitySearchPurpose.SELECT_PRIMARY_CITY,
) : NavKey

@Serializable
data class MonthlyPrayerTimesDestination(
    val cityId: Int? = null,
    val initialDateIso: String? = null,
) : NavKey
