package com.kbseyam.prayertimes.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import kotlinx.coroutines.flow.Flow
import kotlin.math.cos

@Dao
interface CityDao {
    @Query("SELECT * FROM cities ORDER BY population DESC LIMIT 30")
    fun getTopCities(): Flow<List<CityEntity>>

    @Query("SELECT * FROM cities WHERE country = :countryCode ORDER BY population DESC LIMIT :limit")
    fun getCitiesByCountry(countryCode: String, limit: Int = 8): Flow<List<CityEntity>>

    @Query("SELECT * FROM cities WHERE id IN (:ids)")
    fun getCitiesByIds(ids: List<Int>): Flow<List<CityEntity>>

    @Query("SELECT * FROM cities WHERE id = :id LIMIT 1")
    suspend fun getCityById(id: Int): CityEntity?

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
        WHERE latitude BETWEEN :minLat AND :maxLat
          AND longitude BETWEEN :minLon AND :maxLon
        ORDER BY ((latitude - :lat) * (latitude - :lat)) + (
            (CASE WHEN ABS(longitude - :lon) > 180.0 THEN 360.0 - ABS(longitude - :lon) ELSE ABS(longitude - :lon) END) *
            (CASE WHEN ABS(longitude - :lon) > 180.0 THEN 360.0 - ABS(longitude - :lon) ELSE ABS(longitude - :lon) END) *
            :cosLatSquared
        ) ASC
        LIMIT 1
        """
    )
    suspend fun getNearestCityInBounds(
        lat: Double,
        lon: Double,
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        cosLatSquared: Double,
    ): CityEntity?

    @Query(
        """
        SELECT * FROM cities
        ORDER BY ((latitude - :lat) * (latitude - :lat)) + (
            (CASE WHEN ABS(longitude - :lon) > 180.0 THEN 360.0 - ABS(longitude - :lon) ELSE ABS(longitude - :lon) END) *
            (CASE WHEN ABS(longitude - :lon) > 180.0 THEN 360.0 - ABS(longitude - :lon) ELSE ABS(longitude - :lon) END) *
            :cosLatSquared
        ) ASC
        LIMIT 1
        """
    )
    suspend fun getNearestCityGlobal(
        lat: Double,
        lon: Double,
        cosLatSquared: Double,
    ): CityEntity?

    suspend fun getNearestCity(lat: Double, lon: Double): CityEntity? {
        val cosLat = cos(Math.toRadians(lat)).coerceAtLeast(0.1)
        val cosLatSquared = (cosLat * cosLat).coerceAtLeast(0.01)
        val latDelta = NEAREST_CITY_BOUNDING_BOX_DEGREES
        val lonDelta = (NEAREST_CITY_BOUNDING_BOX_DEGREES / cosLat).coerceAtMost(180.0)
        val minLat = (lat - latDelta).coerceAtLeast(-90.0)
        val maxLat = (lat + latDelta).coerceAtMost(90.0)
        val minLon = lon - lonDelta
        val maxLon = lon + lonDelta

        val boundedMatch = if (minLon >= -180.0 && maxLon <= 180.0 && lonDelta < 180.0) {
            getNearestCityInBounds(
                lat = lat,
                lon = lon,
                minLat = minLat,
                maxLat = maxLat,
                minLon = minLon,
                maxLon = maxLon,
                cosLatSquared = cosLatSquared,
            )
        } else {
            null
        }

        return boundedMatch ?: getNearestCityGlobal(
            lat = lat,
            lon = lon,
            cosLatSquared = cosLatSquared,
        )
    }

    private companion object {
        const val NEAREST_CITY_BOUNDING_BOX_DEGREES = 1.5
    }
}
