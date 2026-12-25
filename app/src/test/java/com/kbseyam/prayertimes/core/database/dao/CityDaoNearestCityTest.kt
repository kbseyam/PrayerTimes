package com.kbseyam.prayertimes.core.database.dao

import com.kbseyam.prayertimes.core.database.entity.CityEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CityDaoNearestCityTest {

    @Test
    fun `getNearestCity uses cos squared near equator instead of hardcoded 0_7`() = runBlocking {
        val dao = RecordingCityDao(inBoundsResult = sampleCity)

        val result = dao.getNearestCity(lat = 0.0, lon = 103.8)

        assertNotNull(result)
        assertEquals(1, dao.inBoundsCalls.size)
        assertEquals(0, dao.globalCalls.size)
        val call = dao.inBoundsCalls.single()
        assertEquals(1.0, call.cosLatSquared, 1e-4)
        assertEquals(-1.5, call.minLat, 1e-4)
        assertEquals(1.5, call.maxLat, 1e-4)
        assertEquals(102.3, call.minLon, 1e-4)
        assertEquals(105.3, call.maxLon, 1e-4)
    }

    @Test
    fun `getNearestCity scales cos squared and widens longitude bounds at high latitude`() = runBlocking {
        val dao = RecordingCityDao(inBoundsResult = sampleCity)

        dao.getNearestCity(lat = 60.0, lon = 18.0)

        val call = dao.inBoundsCalls.single()
        assertEquals(0.25, call.cosLatSquared, 1e-4)
        assertEquals(15.0, call.minLon, 1e-4)
        assertEquals(21.0, call.maxLon, 1e-4)
    }

    @Test
    fun `getNearestCity falls back to global query when bounded query returns null`() = runBlocking {
        val dao = RecordingCityDao(inBoundsResult = null, globalResult = sampleCity)

        val result = dao.getNearestCity(lat = 21.4, lon = 39.8)

        assertEquals(sampleCity, result)
        assertEquals(1, dao.inBoundsCalls.size)
        assertEquals(1, dao.globalCalls.size)
    }

    @Test
    fun `getNearestCity uses global query directly near antimeridian`() = runBlocking {
        val dao = RecordingCityDao(inBoundsResult = sampleCity, globalResult = sampleCity)

        val result = dao.getNearestCity(lat = -17.8, lon = 179.5)

        assertEquals(sampleCity, result)
        assertNull(dao.inBoundsCalls.firstOrNull())
        assertEquals(1, dao.globalCalls.size)
    }

    private data class InBoundsCall(
        val lat: Double,
        val lon: Double,
        val minLat: Double,
        val maxLat: Double,
        val minLon: Double,
        val maxLon: Double,
        val cosLatSquared: Double,
    )

    private class RecordingCityDao(
        private val inBoundsResult: CityEntity?,
        private val globalResult: CityEntity? = inBoundsResult,
    ) : CityDao {
        val inBoundsCalls = mutableListOf<InBoundsCall>()
        val globalCalls = mutableListOf<Double>()

        override fun getTopCities(): Flow<List<CityEntity>> = emptyFlow()
        override fun getCitiesByCountry(countryCode: String, limit: Int): Flow<List<CityEntity>> = emptyFlow()
        override fun getCitiesByIds(ids: List<Int>): Flow<List<CityEntity>> = emptyFlow()
        override suspend fun getCityById(id: Int): CityEntity? = null
        override fun searchCitiesFast(ftsQuery: String): Flow<List<CityEntity>> = emptyFlow()

        override suspend fun getNearestCityInBounds(
            lat: Double,
            lon: Double,
            minLat: Double,
            maxLat: Double,
            minLon: Double,
            maxLon: Double,
            cosLatSquared: Double,
        ): CityEntity? {
            inBoundsCalls += InBoundsCall(lat, lon, minLat, maxLat, minLon, maxLon, cosLatSquared)
            return inBoundsResult
        }

        override suspend fun getNearestCityGlobal(
            lat: Double,
            lon: Double,
            cosLatSquared: Double,
        ): CityEntity? {
            globalCalls += cosLatSquared
            return globalResult
        }
    }

    private companion object {
        val sampleCity = CityEntity(
            id = 1,
            nameAr = "مكة المكرمة",
            nameEn = "Makkah",
            searchAliases = "makkah",
            country = "SA",
            latitude = 21.4225,
            longitude = 39.8262,
            elevation = 277,
            timezone = "Asia/Riyadh",
            population = 1500000,
        )
    }
}
