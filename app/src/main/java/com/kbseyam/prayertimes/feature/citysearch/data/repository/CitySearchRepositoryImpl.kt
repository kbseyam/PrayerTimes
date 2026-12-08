package com.kbseyam.prayertimes.feature.citysearch.data.repository

import android.content.ComponentCallbacks
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import com.kbseyam.prayertimes.core.alarm.PrayerAlarmSynchronizer
import com.kbseyam.prayertimes.core.database.dao.CityDao
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.SavedManualCity
import com.kbseyam.prayertimes.feature.citysearch.domain.repository.CitySearchRepository
import com.kbseyam.prayertimes.widget.PrayerTimesWidgetUpdater
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CitySearchRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cityDao: CityDao,
    private val dataStoreManager: DataStoreManager,
    private val prayerAlarmSynchronizer: PrayerAlarmSynchronizer,
    private val widgetUpdater: PrayerTimesWidgetUpdater,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : CitySearchRepository {

    private val backgroundSyncScope = CoroutineScope(SupervisorJob() + ioDispatcher)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getLocalCities(): Flow<List<CityEntity>> {
        return observeUserLocaleCountryCode()
            .distinctUntilChanged()
            .flatMapLatest { countryCode ->
                if (countryCode.isBlank()) {
                    flowOf(emptyList())
                } else {
                    cityDao.getCitiesByCountry(countryCode, LOCAL_CITIES_LIMIT)
                }
            }
            .flowOn(ioDispatcher)
    }

    private fun observeUserLocaleCountryCode(): Flow<String> = callbackFlow {
        trySend(resolveUserLocaleCountryCode(context))
        val callback = object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) {
                trySend(resolveUserLocaleCountryCode(context, newConfig))
            }

            @Deprecated("Deprecated in Java")
            override fun onLowMemory() = Unit
        }
        context.registerComponentCallbacks(callback)
        awaitClose {
            context.unregisterComponentCallbacks(callback)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getTopCities(): Flow<List<CityEntity>> {
        return cityDao.getCitiesByIds(CURATED_POPULAR_CITY_IDS)
            .flatMapLatest { curatedCities ->
                if (curatedCities.isEmpty()) {
                    cityDao.getTopCities()
                } else {
                    val orderIndex = CURATED_POPULAR_CITY_IDS.withIndex()
                        .associate { (index, id) -> id to index }
                    flowOf(curatedCities.sortedBy { orderIndex[it.id] ?: Int.MAX_VALUE })
                }
            }
            .flowOn(ioDispatcher)
    }

    override fun searchCitiesFast(ftsQuery: String): Flow<List<CityEntity>> {
        return cityDao.searchCitiesFast(ftsQuery).flowOn(ioDispatcher)
    }

    override fun observeSavedManualCity(): Flow<SavedManualCity?> {
        return dataStoreManager.savedManualCityFlow.flowOn(ioDispatcher)
    }

    override suspend fun selectManualCity(city: CityEntity) = withContext(ioDispatcher + NonCancellable) {
        dataStoreManager.selectManualCity(city)
        backgroundSyncScope.launch {
            runCatching { prayerAlarmSynchronizer.syncAlarms(clearExisting = true) }
        }
        runCatching { widgetUpdater.updateWidget() }
        Unit
    }

    companion object {
        private const val LOCAL_CITIES_LIMIT = 8

        val CURATED_POPULAR_CITY_IDS: List<Int> = listOf(
            104515, // Makkah
            109223, // Madinah
            281184, // Jerusalem
            108410, // Riyadh
            105343, // Jeddah
            360630, // Cairo
            292223, // Dubai
            292968, // Abu Dhabi
            290030, // Doha
            285787, // Kuwait City
            290340, // Manama
            287286, // Muscat
            250441, // Amman
            98182, // Baghdad
            170654, // Damascus
            276781, // Beirut
            361058, // Alexandria
            2553604, // Casablanca
            2538475, // Rabat
            2464470, // Tunis
            2507480, // Algiers
            745044, // Istanbul
            323786, // Ankara
            1642911, // Jakarta
            1735161, // Kuala Lumpur
            1174872, // Karachi
            1172451, // Lahore
            1185241, // Dhaka
            2643743, // London
            2988507, // Paris
            2950159, // Berlin
            5128581, // New York City
            6167865, // Toronto
        )
    }
}

private fun resolveUserLocaleCountryCode(
    context: Context,
    configuration: Configuration = context.resources.configuration,
): String {
    val candidates = buildList {
        val appLocales = configuration.locales
        for (i in 0 until appLocales.size()) {
            add(appLocales[i])
        }
        val systemLocales = Resources.getSystem().configuration.locales
        for (i in 0 until systemLocales.size()) {
            add(systemLocales[i])
        }
        add(Locale.getDefault())
    }
    return extractCountryCodeFromLocales(candidates)
}

internal fun extractCountryCodeFromLocales(locales: Iterable<Locale>): String {
    for (locale in locales) {
        val country = locale.country.trim().uppercase(Locale.US)
        if (country.length == 2 && country.all { it in 'A'..'Z' }) {
            return country
        }
    }
    return ""
}
