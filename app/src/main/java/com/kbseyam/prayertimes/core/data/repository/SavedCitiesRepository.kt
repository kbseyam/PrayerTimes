package com.kbseyam.prayertimes.core.data.repository

import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface SavedCitiesRepository {
    fun observeSavedCityIds(): Flow<List<Int>>
    fun observeSavedCities(): Flow<List<CityEntity>>
    fun observeUserPreferences(): Flow<UserPreferences>
    suspend fun addSavedCity(cityId: Int)
    suspend fun removeSavedCity(cityId: Int)
    suspend fun moveSavedCity(cityId: Int, moveUp: Boolean)
    suspend fun selectPrimaryManualCity(city: CityEntity)
    suspend fun getCityById(cityId: Int): CityEntity?
}
