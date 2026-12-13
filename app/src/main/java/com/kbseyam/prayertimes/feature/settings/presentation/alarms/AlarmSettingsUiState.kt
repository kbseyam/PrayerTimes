package com.kbseyam.prayertimes.feature.settings.presentation.alarms

import androidx.compose.runtime.Immutable
import com.kbseyam.prayertimes.core.model.PrayerType

@Immutable
data class AlarmSettingsUiState(
    val isMasterNotificationEnabled: Boolean = true,
    val disabledPrayerNotifications: Set<PrayerType> = emptySet(),
    val isJumuahNotificationEnabled: Boolean = true,
    val hasNotificationPermission: Boolean = true,
    val isNotificationChannelBlocked: Boolean = false,
    val canScheduleExactAlarms: Boolean = true,
    val isIgnoringBatteryOptimizations: Boolean = true,
    val isLoading: Boolean = false,
) {
    fun isPrayerEnabled(prayerType: PrayerType): Boolean =
        !disabledPrayerNotifications.contains(prayerType)
}
