package com.kbseyam.prayertimes.feature.prayertimes.data.repository

import com.kbseyam.prayertimes.core.alarm.PrayerAlarmSynchronizer
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.location.LocationTracker
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import com.kbseyam.prayertimes.feature.prayertimes.domain.repository.PrayerTimesRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrayerTimesRepositoryImpl @Inject constructor(
    private val prayerCalculator: PrayerCalculator,
    private val dataStoreManager: DataStoreManager,
    private val locationTracker: LocationTracker,
    private val prayerAlarmSynchronizer: PrayerAlarmSynchronizer,
    private val clock: Clock,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : PrayerTimesRepository {

    override fun getInitialPrayerSchedule(
        date: LocalDate?,
        referenceInstant: Instant,
    ): DailyPrayerSchedule {
        val initialPrefs = dataStoreManager.getInitialUserPreferences()
        val cityZoneId = initialPrefs.locationData.getZoneId()
        val resolvedDate = date ?: referenceInstant.atZone(cityZoneId).toLocalDate()
        return prayerCalculator.calculateSchedule(
            date = resolvedDate,
            userPreferences = initialPrefs,
            referenceInstant = referenceInstant,
        )
    }

    override fun getPrayerScheduleFlow(
        date: LocalDate?,
        referenceInstant: Instant?,
        dayOffset: Long,
    ): Flow<DailyPrayerSchedule> {
        return dataStoreManager.userPreferencesFlow
            .map { preferences ->
                val instant = referenceInstant ?: clock.instant()
                val cityZoneId = preferences.locationData.getZoneId()
                val resolvedDate = date ?: instant.atZone(cityZoneId).toLocalDate().plusDays(dayOffset)
                prayerCalculator.calculateSchedule(
                    date = resolvedDate,
                    userPreferences = preferences,
                    referenceInstant = instant,
                )
            }
            .flowOn(ioDispatcher)
    }

    override fun observeLocation(): Flow<LocationData> {
        return dataStoreManager.userPreferencesFlow
            .map { it.locationData }
            .flowOn(ioDispatcher)
    }

    override suspend fun refreshLocation(): Resource<LocationData> = withContext(ioDispatcher) {
        val result = locationTracker.getCurrentLocation()
        if (result is Resource.Success) {
            runCatching { prayerAlarmSynchronizer.syncAlarms(clearExisting = true) }
        }
        result
    }

    override suspend fun regeocodeLocation(locale: Locale?): LocationData? = withContext(ioDispatcher) {
        locationTracker.regeocodeStoredLocation(locale)
    }

    override suspend fun togglePrayerNotification(
        prayerType: PrayerType,
        enabled: Boolean,
    ) = withContext(ioDispatcher) {
        dataStoreManager.updatePrayerNotification(prayerType, enabled)
    }
}
