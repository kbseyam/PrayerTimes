package com.kbseyam.prayertimes.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kbseyam.prayertimes.core.database.dao.CityDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CityDatabaseTest {

    private lateinit var database: CityDatabase
    private lateinit var cityDao: CityDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.databaseBuilder(
            context,
            CityDatabase::class.java,
            "test_cities.db",
        )
            .createFromAsset(CityDatabase.DATABASE_NAME)
            .allowMainThreadQueries()
            .build()
        cityDao = database.cityDao()
    }

    @After
    fun tearDown() {
        database.close()
        ApplicationProvider.getApplicationContext<Context>().deleteDatabase("test_cities.db")
    }

    @Test
    fun prePackagedDatabase_loadsTopCitiesAndFtsSearchAndNearestCity() = runBlocking {
        val topCities = cityDao.getTopCities().first()
        assertEquals(30, topCities.size)

        val saudiCities = cityDao.getCitiesByCountry("SA", 8).first()
        assertEquals(8, saudiCities.size)
        assertTrue(saudiCities.all { it.country == "SA" })

        val curatedIds = listOf(104515, 109223, 281184, 108410, 360630, 745044)
        val curatedCities = cityDao.getCitiesByIds(curatedIds).first()
        assertEquals(curatedIds.size, curatedCities.size)

        val riyadhResults = cityDao.searchCitiesFast("الري*").first()
        assertTrue(riyadhResults.any { it.nameEn == "Riyadh" })

        val nearestMakkah = cityDao.getNearestCity(21.4225, 39.8262)
        assertNotNull(nearestMakkah)
        assertEquals("SA", nearestMakkah?.country)

        val nearestSingapore = cityDao.getNearestCity(1.3521, 103.8198)
        assertNotNull(nearestSingapore)
        assertEquals("SG", nearestSingapore?.country)

        val nearestIstanbul = cityDao.getNearestCity(41.0082, 28.9784)
        assertNotNull(nearestIstanbul)
        assertEquals("TR", nearestIstanbul?.country)

        val nearestHighLatitude = cityDao.getNearestCity(59.3293, 18.0686)
        assertNotNull(nearestHighLatitude)
        assertEquals("SE", nearestHighLatitude?.country)
    }
}
