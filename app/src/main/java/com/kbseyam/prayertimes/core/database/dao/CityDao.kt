package com.kbseyam.prayertimes.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CityDao {
    @Query("SELECT * FROM cities ORDER BY population DESC LIMIT 30")
    fun getTopCities(): Flow<List<CityEntity>>

    @Query("SELECT * FROM cities WHERE country = :countryCode ORDER BY population DESC LIMIT :limit")
    fun getCitiesByCountry(countryCode: String, limit: Int = 8): Flow<List<CityEntity>>

    @Query("SELECT * FROM cities WHERE id IN (:ids)")
    fun getCitiesByIds(ids: List<Int>): Flow<List<CityEntity>>

    @Query(
        """
        SELECT cities.* FROM cities
        JOIN cities_fts ON cities.id = cities_fts.rowid
        WHERE cities_fts MATCH :ftsQuery
        ORDER BY cities.population DESC
        LIMIT 30
        """
    )
    fun searchCitiesFast(ftsQuery: String): Flow<List<CityEntity>>

    @Query(
        """
        SELECT * FROM cities
        ORDER BY ((latitude - :lat) * (latitude - :lat)) + ((longitude - :lon) * (longitude - :lon) * 0.7) ASC
        LIMIT 1
        """
    )
    suspend fun getNearestCity(lat: Double, lon: Double): CityEntity?
}
