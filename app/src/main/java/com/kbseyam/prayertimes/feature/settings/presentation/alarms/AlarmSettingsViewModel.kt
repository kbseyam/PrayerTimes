package com.kbseyam.prayertimes.feature.settings.presentation.alarms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kbseyam.prayertimes.core.alarm.PrayerAlarmScheduler
import com.kbseyam.prayertimes.core.model.PermissionStatus
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.feature.settings.domain.usecase.GetUserSettingsUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateAllNotificationsUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateJumuahNotificationUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdatePrayerNotificationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SystemAlarmPermissionState(
    val notificationPermissionStatus: PermissionStatus = PermissionStatus.GRANTED,
    val areSystemNotificationsEnabled: Boolean = true,
    val isNotificationChannelBlocked: Boolean = false,
    val isIgnoringBatteryOptimizations: Boolean = true,
)

@HiltViewModel
class AlarmSettingsViewModel @Inject constructor(
    getUserSettingsUseCase: GetUserSettingsUseCase,
    private val updateAllNotificationsUseCase: UpdateAllNotificationsUseCase,
    private val updatePrayerNotificationUseCase: UpdatePrayerNotificationUseCase,
    private val updateJumuahNotificationUseCase: UpdateJumuahNotificationUseCase,
    private val prayerAlarmScheduler: PrayerAlarmScheduler,
) : ViewModel() {

    private val systemPermissionState = MutableStateFlow(SystemAlarmPermissionState())
    private val exactAlarmRefreshTrigger = MutableStateFlow(0L)

    val uiState: StateFlow<AlarmSettingsUiState> = combine(
        getUserSettingsUseCase(),
        systemPermissionState,
        exactAlarmRefreshTrigger,
    ) { prefs, permissionState, _ ->
        AlarmSettingsUiState(
            isMasterNotificationEnabled = prefs.isNotificationEnabled,
            disabledPrayerNotifications = prefs.disabledPrayerNotifications,
            isJumuahNotificationEnabled = prefs.isJumuahNotificationEnabled,
            notificationPermissionStatus = permissionState.notificationPermissionStatus,
            areSystemNotificationsEnabled = permissionState.areSystemNotificationsEnabled,
            isNotificationChannelBlocked = permissionState.isNotificationChannelBlocked,
            canScheduleExactAlarms = prayerAlarmScheduler.canScheduleExactAlarms(),
            isIgnoringBatteryOptimizations = permissionState.isIgnoringBatteryOptimizations,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AlarmSettingsUiState(
            canScheduleExactAlarms = prayerAlarmScheduler.canScheduleExactAlarms(),
            isLoading = true,
        ),
    )

    fun onPermissionStateChanged(permissionState: SystemAlarmPermissionState) {
        systemPermissionState.value = permissionState
        exactAlarmRefreshTrigger.update { it + 1 }
    }

    fun onToggleMasterNotification(enabled: Boolean) {
        viewModelScope.launch {
            updateAllNotificationsUseCase(enabled)
        }
    }

    fun onTogglePrayerNotification(prayerType: PrayerType, enabled: Boolean) {
        viewModelScope.launch {
            updatePrayerNotificationUseCase(prayerType, enabled)
        }
    }

    fun onToggleJumuahNotification(enabled: Boolean) {
        viewModelScope.launch {
            updateJumuahNotificationUseCase(enabled)
        }
    }
}
