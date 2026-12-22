package com.kbseyam.prayertimes.feature.settings.presentation.alarms

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kbseyam.prayertimes.core.alarm.PrayerAlarmScheduler
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.PermissionStatus
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.feature.settings.domain.repository.SettingsRepository
import com.kbseyam.prayertimes.feature.settings.domain.usecase.GetUserSettingsUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateAllNotificationsUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateJumuahNotificationUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdatePrayerNotificationUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class AlarmSettingsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var fakeRepository: FakeAlarmSettingsRepository
    private lateinit var fakeScheduler: FakeExactAlarmScheduler
    private lateinit var viewModel: AlarmSettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeAlarmSettingsRepository()
        fakeScheduler = FakeExactAlarmScheduler(canSchedule = false)
        viewModel = AlarmSettingsViewModel(
            getUserSettingsUseCase = GetUserSettingsUseCase(fakeRepository, testDispatcher),
            updateAllNotificationsUseCase = UpdateAllNotificationsUseCase(fakeRepository, testDispatcher),
            updatePrayerNotificationUseCase = UpdatePrayerNotificationUseCase(fakeRepository, testDispatcher),
            updateJumuahNotificationUseCase = UpdateJumuahNotificationUseCase(fakeRepository, testDispatcher),
            prayerAlarmScheduler = fakeScheduler,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_reflectsMasterToggleIndividualPrayerTogglesAndPermissionRefresh() = runTest {
        val collectJob = backgroundScope.launch(testDispatcher) {
            viewModel.uiState.collect {}
        }

        val initialState = viewModel.uiState.first { !it.isLoading }
        assertTrue(initialState.isMasterNotificationEnabled)
        assertTrue(initialState.disabledPrayerNotifications.isEmpty())
        assertTrue(initialState.isJumuahNotificationEnabled)
        assertFalse(initialState.canScheduleExactAlarms)

        viewModel.onToggleMasterNotification(false)
        assertFalse(viewModel.uiState.value.isMasterNotificationEnabled)

        viewModel.onTogglePrayerNotification(PrayerType.FAJR, false)
        assertTrue(viewModel.uiState.value.disabledPrayerNotifications.contains(PrayerType.FAJR))

        viewModel.onTogglePrayerNotification(PrayerType.FAJR, true)
        assertFalse(viewModel.uiState.value.disabledPrayerNotifications.contains(PrayerType.FAJR))

        viewModel.onToggleJumuahNotification(false)
        assertFalse(viewModel.uiState.value.isJumuahNotificationEnabled)
        assertFalse(viewModel.uiState.value.disabledPrayerNotifications.contains(PrayerType.DHUHR))

        viewModel.onToggleJumuahNotification(true)
        assertTrue(viewModel.uiState.value.isJumuahNotificationEnabled)

        fakeScheduler.canSchedule = true
        viewModel.onPermissionStateChanged(
            SystemAlarmPermissionState(
                notificationPermissionStatus = PermissionStatus.PERMANENTLY_DENIED,
                areSystemNotificationsEnabled = false,
                isNotificationChannelBlocked = true,
                isIgnoringBatteryOptimizations = false,
            ),
        )
        assertEquals(true, viewModel.uiState.value.canScheduleExactAlarms)
        assertEquals(PermissionStatus.PERMANENTLY_DENIED, viewModel.uiState.value.notificationPermissionStatus)
        assertFalse(viewModel.uiState.value.hasNotificationPermission)
        assertTrue(viewModel.uiState.value.isNotificationChannelBlocked)
        assertFalse(viewModel.uiState.value.isIgnoringBatteryOptimizations)

        collectJob.cancel()
    }
}

private class FakeAlarmSettingsRepository : SettingsRepository {
    private val prefsFlow = MutableStateFlow(UserPreferences())

    override fun getUserPreferences(): Flow<UserPreferences> = prefsFlow

    override suspend fun updateAllNotifications(enabled: Boolean) {
        prefsFlow.update { it.copy(isNotificationEnabled = enabled) }
    }

    override suspend fun updatePrayerNotification(prayerType: PrayerType, enabled: Boolean) {
        prefsFlow.update { current ->
            val updated = if (enabled) {
                current.disabledPrayerNotifications - prayerType
            } else {
                current.disabledPrayerNotifications + prayerType
            }
            current.copy(disabledPrayerNotifications = updated)
        }
    }

    override suspend fun updateJumuahNotification(enabled: Boolean) {
        prefsFlow.update { current ->
            current.copy(isJumuahNotificationEnabled = enabled)
        }
    }

    override suspend fun updateCalculationMethod(method: CalculationMethod) {}
    override suspend fun updateMadhab(madhab: AsrJuristic) {}
    override suspend fun updateHighLatitudeRule(rule: HighLatitudeRule) {}
    override suspend fun updateHijriOffset(offsetDays: Int) {}
    override suspend fun updateLocationMode(isCustomLocation: Boolean): Resource<Unit> = Resource.Success(Unit)
    override suspend fun updateDarkTheme(darkThemeConfig: DarkThemeConfig) {}
    override suspend fun updatePreset(method: CalculationMethod, madhab: AsrJuristic) {}
}

private class FakeExactAlarmScheduler(
    var canSchedule: Boolean,
) : PrayerAlarmScheduler {
    override fun scheduleAlarms(schedule: DailyPrayerSchedule) {}
    override fun schedulePrayerAlarm(prayerItem: PrayerItem, locationName: String) {}
    override fun cancelPrayerAlarm(prayerType: PrayerType) {}
    override fun cancelAlarms() {}
    override fun canScheduleExactAlarms(): Boolean = canSchedule
}
