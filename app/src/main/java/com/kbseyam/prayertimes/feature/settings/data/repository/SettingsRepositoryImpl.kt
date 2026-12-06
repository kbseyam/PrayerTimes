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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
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

    override fun getUserPreferences(): Flow<UserPreferences> {
        return dataStoreManager.userPreferencesFlow.flowOn(ioDispatcher)
    }

    private suspend fun refreshAlarms(clearExisting: Boolean = false) {
        runCatching { prayerAlarmSynchronizer.syncAlarms(clearExisting = clearExisting) }
    }

    private suspend fun refreshWidget() {
        runCatching { widgetUpdater.updateWidget() }
    }

    override suspend fun updateCalculationMethod(method: CalculationMethod) = withContext(ioDispatcher) {
        dataStoreManager.updateCalculationMethod(method)
        refreshAlarms(clearExisting = true)
        refreshWidget()
    }

    override suspend fun updateMadhab(madhab: AsrJuristic) = withContext(ioDispatcher) {
        dataStoreManager.updateAsrJuristic(madhab)
        refreshAlarms(clearExisting = true)
        refreshWidget()
    }

    override suspend fun updateHighLatitudeRule(rule: HighLatitudeRule) = withContext(ioDispatcher) {
        dataStoreManager.updateHighLatitudeRule(rule)
        refreshAlarms(clearExisting = true)
        refreshWidget()
    }

    override suspend fun updateHijriOffset(offsetDays: Int) = withContext(ioDispatcher) {
        dataStoreManager.updateHijriOffset(offsetDays)
        refreshWidget()
    }

    override suspend fun updateLocationMode(isCustomLocation: Boolean): Resource<Unit> = withContext(ioDispatcher) {
        if (isCustomLocation) {
            if (dataStoreManager.switchToSavedManualCity()) {
                refreshAlarms(clearExisting = true)
                refreshWidget()
            }
            return@withContext Resource.Success(Unit)
        }

        val current = dataStoreManager.userPreferencesFlow.first()
        val wasAutoGps = current.userLocation.isAutoGps
        if (!wasAutoGps) {
            dataStoreManager.updateUserLocation(current.userLocation.copy(isAutoGps = true))
        }
        // Resolve current GPS coordinates & nearest city offline via CityDao.getNearestCity
        val result = locationTracker.getCurrentLocation()
        if (!wasAutoGps || result is Resource.Success) {
            refreshAlarms(clearExisting = true)
            refreshWidget()
        }
        when (result) {
            is Resource.Success -> Resource.Success(Unit)
            is Resource.Error -> Resource.Error(
                message = result.message,
                exception = result.exception,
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
    ) = withContext(ioDispatcher) {
        dataStoreManager.updatePreset(method, madhab)
        refreshAlarms(clearExisting = true)
        refreshWidget()
    }

    override suspend fun updateAllNotifications(enabled: Boolean) = withContext(ioDispatcher) {
        dataStoreManager.updateNotificationEnabled(enabled)
        if (!enabled) {
            runCatching { prayerAlarmScheduler.cancelAlarms() }
        }
        refreshAlarms()
    }

    override suspend fun updatePrayerNotification(
        prayerType: PrayerType,
        enabled: Boolean,
    ) = withContext(ioDispatcher) {
        dataStoreManager.updatePrayerNotification(prayerType, enabled)
        if (!enabled) {
            runCatching { prayerAlarmScheduler.cancelPrayerAlarm(prayerType) }
        }
        refreshAlarms()
    }
}
