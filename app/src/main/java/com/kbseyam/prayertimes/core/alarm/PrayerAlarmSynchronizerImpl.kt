package com.kbseyam.prayertimes.core.alarm

import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.UserLocation
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrayerAlarmSynchronizerImpl internal constructor(
    private val getUserPreferences: suspend () -> UserPreferences,
    private val prayerCalculator: PrayerCalculator,
    private val prayerAlarmScheduler: PrayerAlarmScheduler,
    private val clock: Clock,
    private val ioDispatcher: CoroutineDispatcher,
) : PrayerAlarmSynchronizer {

    @Inject
    constructor(
        dataStoreManager: DataStoreManager,
        prayerCalculator: PrayerCalculator,
        prayerAlarmScheduler: PrayerAlarmScheduler,
        clock: Clock,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ) : this(
        getUserPreferences = { dataStoreManager.userPreferencesFlow.first() },
        prayerCalculator = prayerCalculator,
        prayerAlarmScheduler = prayerAlarmScheduler,
        clock = clock,
        ioDispatcher = ioDispatcher,
    )

    private data class SyncSnapshot(
        val userLocation: UserLocation,
        val calculationConfig: CalculationConfig,
        val isNotificationEnabled: Boolean,
        val disabledPrayerNotifications: Set<PrayerType>,
        val isJumuahNotificationEnabled: Boolean,
        val cityToday: LocalDate,
    )

    private val syncMutex = Mutex()
    private var lastSyncedSnapshot: SyncSnapshot? = null

    override suspend fun syncAlarms(clearExisting: Boolean) {
        withContext(ioDispatcher) {
            syncMutex.withLock {
                val preferences = getUserPreferences()
                val now = clock.instant()
                val today = now.atZone(preferences.locationData.getZoneId()).toLocalDate()
                val snapshot = SyncSnapshot(
                    userLocation = preferences.userLocation,
                    calculationConfig = preferences.calculationConfig,
                    isNotificationEnabled = preferences.isNotificationEnabled,
                    disabledPrayerNotifications = preferences.disabledPrayerNotifications,
                    isJumuahNotificationEnabled = preferences.isJumuahNotificationEnabled,
                    cityToday = today,
                )

                if (!clearExisting && (snapshot == lastSyncedSnapshot)) {
                    return@withLock
                }

                if (clearExisting) {
                    prayerAlarmScheduler.cancelAlarms()
                }

                if (!preferences.isNotificationEnabled) {
                    if (!clearExisting) {
                        prayerAlarmScheduler.cancelAlarms()
                    }
                    lastSyncedSnapshot = snapshot
                    return@withLock
                }

                val todaySchedule = prayerCalculator.calculateSchedule(
                    date = today,
                    userPreferences = preferences,
                    referenceInstant = now,
                )
                val tomorrowSchedule = prayerCalculator.calculateSchedule(
                    date = today.plusDays(1),
                    userPreferences = preferences,
                    referenceInstant = now,
                )
                prayerAlarmScheduler.scheduleAlarms(todaySchedule, tomorrowSchedule)
                lastSyncedSnapshot = snapshot
            }
        }
    }
}
