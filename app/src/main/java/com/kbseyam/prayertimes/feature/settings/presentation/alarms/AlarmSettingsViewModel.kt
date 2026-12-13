package com.kbseyam.prayertimes.feature.settings.presentation.alarms

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kbseyam.prayertimes.core.alarm.PrayerAlarmReceiver
import com.kbseyam.prayertimes.core.alarm.PrayerAlarmScheduler
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.feature.settings.domain.usecase.GetUserSettingsUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateAllNotificationsUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateJumuahNotificationUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdatePrayerNotificationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AlarmSettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    getUserSettingsUseCase: GetUserSettingsUseCase,
    private val updateAllNotificationsUseCase: UpdateAllNotificationsUseCase,
    private val updatePrayerNotificationUseCase: UpdatePrayerNotificationUseCase,
    private val updateJumuahNotificationUseCase: UpdateJumuahNotificationUseCase,
    private val prayerAlarmScheduler: PrayerAlarmScheduler,
) : ViewModel() {

    private val refreshTrigger = MutableStateFlow(0L)

    val uiState: StateFlow<AlarmSettingsUiState> = combine(
        getUserSettingsUseCase(),
        refreshTrigger,
    ) { prefs, _ ->
        AlarmSettingsUiState(
            isMasterNotificationEnabled = prefs.isNotificationEnabled,
            disabledPrayerNotifications = prefs.disabledPrayerNotifications,
            isJumuahNotificationEnabled = prefs.isJumuahNotificationEnabled,
            hasNotificationPermission = checkNotificationPermission(),
            isNotificationChannelBlocked = checkNotificationChannelBlocked(),
            canScheduleExactAlarms = prayerAlarmScheduler.canScheduleExactAlarms(),
            isIgnoringBatteryOptimizations = checkBatteryOptimization(),
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AlarmSettingsUiState(
            hasNotificationPermission = checkNotificationPermission(),
            isNotificationChannelBlocked = checkNotificationChannelBlocked(),
            canScheduleExactAlarms = prayerAlarmScheduler.canScheduleExactAlarms(),
            isIgnoringBatteryOptimizations = checkBatteryOptimization(),
            isLoading = true,
        ),
    )

    fun refreshPermissions() {
        refreshTrigger.update { it + 1 }
    }

    private fun checkNotificationPermission(): Boolean {
        val runtimeGranted = (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) ||
            (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED)
        val notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        return runtimeGranted && notificationsEnabled
    }

    private fun checkNotificationChannelBlocked(): Boolean {
        val notificationManager = context.getSystemService(NotificationManager::class.java)
            ?: return false
        val channel = notificationManager.getNotificationChannel(PrayerAlarmReceiver.CHANNEL_ID)
            ?: return false
        return isChannelImportanceBlocked(channel.importance)
    }

    private fun checkBatteryOptimization(): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true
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

    companion object {
        internal fun isChannelImportanceBlocked(importance: Int): Boolean {
            return importance == NotificationManager.IMPORTANCE_NONE
        }
    }
}
