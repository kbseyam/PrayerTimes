package com.kbseyam.prayertimes.feature.citysearch.domain.repository

import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.model.SavedManualCity
import kotlinx.coroutines.flow.Flow

interface CitySearchRepository {
    fun getLocalCities(): Flow<List<CityEntity>>
    fun getTopCities(): Flow<List<CityEntity>>
    fun searchCitiesFast(ftsQuery: String): Flow<List<CityEntity>>
    fun observeSavedManualCity(): Flow<SavedManualCity?>
    suspend fun selectManualCity(city: CityEntity)
}
