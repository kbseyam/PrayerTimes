package com.kbseyam.prayertimes.core.data.repository

import com.kbseyam.prayertimes.core.alarm.PrayerAlarmSynchronizer
import com.kbseyam.prayertimes.core.database.dao.CityDao
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.data.WidgetRefresher
import com.kbseyam.prayertimes.core.model.UserPreferences
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SavedCitiesRepositoryImpl @Inject constructor(
    private val cityDao: CityDao,
    private val dataStoreManager: DataStoreManager,
    private val prayerAlarmSynchronizer: PrayerAlarmSynchronizer,
    private val widgetUpdater: WidgetRefresher,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : SavedCitiesRepository {

    private val backgroundSyncScope = CoroutineScope(SupervisorJob() + ioDispatcher)

    override fun observeSavedCityIds(): Flow<List<Int>> {
        return dataStoreManager.savedCityIdsFlow.flowOn(ioDispatcher)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeSavedCities(): Flow<List<CityEntity>> {
        return dataStoreManager.savedCityIdsFlow
            .flatMapLatest { orderedIds ->
                if (orderedIds.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    val orderIndex = orderedIds.withIndex()
                        .associateBy({ it.value }, { it.index })
                    cityDao.getCitiesByIds(orderedIds)
                        .map { cities ->
                            cities.sortedBy { orderIndex[it.id] ?: Int.MAX_VALUE }
                        }
                }
            }
            .flowOn(ioDispatcher)
    }

    override fun observeUserPreferences(): Flow<UserPreferences> {
        return dataStoreManager.userPreferencesFlow.flowOn(ioDispatcher)
    }

    override suspend fun addSavedCity(cityId: Int) = withContext(ioDispatcher) {
        dataStoreManager.addSavedCity(cityId)
    }

    override suspend fun removeSavedCity(cityId: Int) = withContext(ioDispatcher + NonCancellable) {
        dataStoreManager.removeSavedCity(cityId)
        runCatching { widgetUpdater.updateWidget() }
        Unit
    }

    override suspend fun moveSavedCity(cityId: Int, moveUp: Boolean) = withContext(ioDispatcher) {
        dataStoreManager.moveSavedCity(cityId = cityId, moveUp = moveUp)
    }

    override suspend fun selectPrimaryManualCity(city: CityEntity) = withContext(ioDispatcher + NonCancellable) {
        dataStoreManager.selectManualCity(city)
        backgroundSyncScope.launch {
            runCatching { prayerAlarmSynchronizer.syncAlarms(clearExisting = true) }
        }
        runCatching { widgetUpdater.updateWidget() }
        Unit
    }

    override suspend fun getCityById(cityId: Int): CityEntity? = withContext(ioDispatcher) {
        cityDao.getCityById(cityId)
    }
}
