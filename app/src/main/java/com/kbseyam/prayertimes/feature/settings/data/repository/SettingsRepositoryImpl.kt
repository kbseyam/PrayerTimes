package com.kbseyam.prayertimes.feature.settings.data.repository

import com.kbseyam.prayertimes.core.alarm.PrayerAlarmScheduler
import com.kbseyam.prayertimes.core.alarm.PrayerAlarmSynchronizer
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.location.LocationTracker
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.feature.settings.domain.repository.SettingsRepository
import com.kbseyam.prayertimes.widget.PrayerTimesWidgetUpdater
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val dataStoreManager: DataStoreManager,
    private val locationTracker: LocationTracker,
    private val prayerAlarmScheduler: PrayerAlarmScheduler,
    private val prayerAlarmSynchronizer: PrayerAlarmSynchronizer,
    private val widgetUpdater: PrayerTimesWidgetUpdater,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : SettingsRepository {

    private val backgroundSyncScope = CoroutineScope(SupervisorJob() + ioDispatcher)

    override fun getUserPreferences(): Flow<UserPreferences> {
        return dataStoreManager.userPreferencesFlow.flowOn(ioDispatcher)
    }

    private fun refreshAlarmsAsync() {
        backgroundSyncScope.launch {
            runCatching { prayerAlarmSynchronizer.syncAlarms(clearExisting = true) }
        }
    }

    private suspend fun refreshWidget() {
        runCatching { widgetUpdater.updateWidget() }
    }

    override suspend fun updateCalculationMethod(method: CalculationMethod) = withContext(ioDispatcher + NonCancellable) {
        dataStoreManager.updateCalculationMethod(method)
        refreshAlarmsAsync()
        refreshWidget()
    }

    override suspend fun updateMadhab(madhab: AsrJuristic) = withContext(ioDispatcher + NonCancellable) {
        dataStoreManager.updateAsrJuristic(madhab)
        refreshAlarmsAsync()
        refreshWidget()
    }

    override suspend fun updateHighLatitudeRule(rule: HighLatitudeRule) = withContext(ioDispatcher + NonCancellable) {
        dataStoreManager.updateHighLatitudeRule(rule)
        refreshAlarmsAsync()
        refreshWidget()
    }

    override suspend fun updateHijriOffset(offsetDays: Int) = withContext(ioDispatcher + NonCancellable) {
        dataStoreManager.updateHijriOffset(offsetDays)
        refreshWidget()
    }

    override suspend fun updateLocationMode(isCustomLocation: Boolean): Resource<Unit> = withContext(ioDispatcher) {
        if (isCustomLocation) {
            return@withContext withContext(NonCancellable) {
                if (dataStoreManager.switchToSavedManualCity()) {
                    refreshAlarmsAsync()
                    refreshWidget()
                }
                Resource.Success(Unit)
            }
        }

        val current = dataStoreManager.userPreferencesFlow.first()
        val wasAutoGps = current.userLocation.isAutoGps
        if (!wasAutoGps) {
            withContext(NonCancellable) {
                dataStoreManager.updateUserLocation(current.userLocation.copy(isAutoGps = true))
            }
        }
        // Resolve current GPS coordinates & nearest city offline via CityDao.getNearestCity
        val result = locationTracker.getCurrentLocation()
        if (!wasAutoGps || result is Resource.Success) {
            withContext(NonCancellable) {
                refreshAlarmsAsync()
                refreshWidget()
            }
        }
        when (result) {
            is Resource.Success -> Resource.Success(Unit)
            is Resource.Error -> Resource.Error(
                message = result.message,
                exception = result.exception,
                locationError = result.locationError,
            )
            is Resource.Loading -> Resource.Success(Unit)
        }
    }

    override suspend fun updateDarkTheme(darkThemeConfig: DarkThemeConfig) = withContext(ioDispatcher) {
        dataStoreManager.updateDarkTheme(darkThemeConfig)
    }

    override suspend fun updatePreset(
        method: CalculationMethod,
        madhab: AsrJuristic,
    ) = withContext(ioDispatcher + NonCancellable) {
        dataStoreManager.updatePreset(method, madhab)
        refreshAlarmsAsync()
        refreshWidget()
    }

    override suspend fun updateAllNotifications(enabled: Boolean) = withContext(ioDispatcher + NonCancellable) {
        dataStoreManager.updateNotificationEnabled(enabled)
        backgroundSyncScope.launch {
            if (!enabled) {
                runCatching { prayerAlarmScheduler.cancelAlarms() }
            }
            runCatching { prayerAlarmSynchronizer.syncAlarms(clearExisting = false) }
        }
        Unit
    }

    override suspend fun updatePrayerNotification(
        prayerType: PrayerType,
        enabled: Boolean,
    ) = withContext(ioDispatcher + NonCancellable) {
        dataStoreManager.updatePrayerNotification(prayerType, enabled)
        backgroundSyncScope.launch {
            if (!enabled) {
                runCatching { prayerAlarmScheduler.cancelPrayerAlarm(prayerType) }
            }
            runCatching { prayerAlarmSynchronizer.syncAlarms(clearExisting = false) }
        }
        Unit
    }

    override suspend fun updateJumuahNotification(
        enabled: Boolean,
    ) = withContext(ioDispatcher + NonCancellable) {
        dataStoreManager.updateJumuahNotification(enabled)
        backgroundSyncScope.launch {
            runCatching { prayerAlarmSynchronizer.syncAlarms(clearExisting = false) }
        }
        Unit
    }
}
