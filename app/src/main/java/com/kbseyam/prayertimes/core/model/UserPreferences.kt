package com.kbseyam.prayertimes.core.model

data class UserPreferences(
    val locationData: LocationData = LocationData.MAKKAH_DEFAULT,
    val calculationConfig: CalculationConfig = CalculationConfig(),
    val use24HourFormat: Boolean = false,
    val isNotificationEnabled: Boolean = true,
    val disabledPrayerNotifications: Set<PrayerType> = emptySet(),
    val darkThemeConfig: DarkThemeConfig = DarkThemeConfig.SYSTEM
)
