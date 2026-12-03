package com.kbseyam.prayertimes.core.model

import androidx.compose.runtime.Immutable

@Immutable
data class UserPreferences(
    val locationData: LocationData = LocationData.MAKKAH_DEFAULT,
    val calculationConfig: CalculationConfig = CalculationConfig(),
    val isNotificationEnabled: Boolean = true,
    val disabledPrayerNotifications: Set<PrayerType> = emptySet(),
    val darkThemeConfig: DarkThemeConfig = DarkThemeConfig.SYSTEM
)
