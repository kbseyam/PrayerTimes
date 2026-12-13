package com.kbseyam.prayertimes.core.model

import androidx.compose.runtime.Immutable

@Immutable
data class UserPreferences(
    val userLocation: UserLocation = UserLocation.MAKKAH_DEFAULT,
    val savedManualCity: SavedManualCity? = null,
    val locationData: LocationData = userLocation.toLocationData(),
    val calculationConfig: CalculationConfig = CalculationConfig(),
    val isNotificationEnabled: Boolean = true,
    val disabledPrayerNotifications: Set<PrayerType> = emptySet(),
    val isJumuahNotificationEnabled: Boolean = true,
    val darkThemeConfig: DarkThemeConfig = DarkThemeConfig.SYSTEM,
    val pendingPresetPromptCountryCode: String? = null,
)
