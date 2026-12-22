package com.kbseyam.prayertimes.feature.settings.presentation.alarms

import androidx.compose.runtime.Immutable
import com.kbseyam.prayertimes.core.model.PermissionStatus
import com.kbseyam.prayertimes.core.model.PrayerType

@Immutable
data class AlarmSettingsUiState(
    val isMasterNotificationEnabled: Boolean = true,
    val disabledPrayerNotifications: Set<PrayerType> = emptySet(),
    val isJumuahNotificationEnabled: Boolean = true,
    val notificationPermissionStatus: PermissionStatus = PermissionStatus.GRANTED,
    val areSystemNotificationsEnabled: Boolean = true,
    val isNotificationChannelBlocked: Boolean = false,
    val canScheduleExactAlarms: Boolean = true,
    val isIgnoringBatteryOptimizations: Boolean = true,
    val isLoading: Boolean = false,
) {
    val hasNotificationPermission: Boolean
        get() = (notificationPermissionStatus == PermissionStatus.GRANTED) && areSystemNotificationsEnabled

    fun isPrayerEnabled(prayerType: PrayerType): Boolean =
        !disabledPrayerNotifications.contains(prayerType)
}
