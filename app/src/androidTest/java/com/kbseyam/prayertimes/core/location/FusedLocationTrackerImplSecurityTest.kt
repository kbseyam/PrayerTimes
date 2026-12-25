package com.kbseyam.prayertimes.core.location

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.Geocoder
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.tasks.Tasks
import com.kbseyam.prayertimes.core.database.dao.CityDao
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.model.LocationError
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.core.model.UserLocation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.lang.reflect.Proxy
import java.util.Locale
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class FusedLocationTrackerImplSecurityTest {

    private lateinit var baseContext: Context
    private lateinit var testId: String
    private lateinit var testFile: File
    private lateinit var dataStoreScope: CoroutineScope
    private lateinit var dataStoreManager: DataStoreManager

    @Before
    fun setUp() {
        baseContext = ApplicationProvider.getApplicationContext()
        testId = UUID.randomUUID().toString()
        testFile = File(baseContext.filesDir, "test_loc_sec_$testId.preferences_pb")
        dataStoreScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = dataStoreScope,
            produceFile = { testFile },
        )
        val prefsContext = object : ContextWrapper(baseContext) {
            override fun getSharedPreferences(name: String, mode: Int): SharedPreferences {
                return super.getSharedPreferences("test_loc_${testId}_$name", mode)
            }
        }
        dataStoreManager = DataStoreManager(dataStore, prefsContext)
    }

    @After
    fun tearDown() = runBlocking {
        dataStoreManager.clearAll()
        dataStoreScope.cancel()
        if (testFile.exists()) {
            testFile.delete()
        }
    }

    @Test
    fun getCurrentLocation_whenPermissionDenied_returnsErrorWithCachedFallback() = runBlocking {
        val deniedContext = PermissionOverrideContext(
            base = baseContext,
            grantLocation = false,
        )
        val tracker = createTracker(
            context = deniedContext,
            client = throwingSecurityClient(),
        )

        val result = tracker.getCurrentLocation()

        assertTrue(result is Resource.Error)
        val error = result as Resource.Error
        assertEquals(LocationError.PERMISSION_DENIED, error.locationError)
        assertEquals(UserLocation.MAKKAH_DEFAULT.cityNameEn, error.data?.cityName)
    }

    @Test
    fun getCurrentLocation_whenFusedClientThrowsSecurityException_returnsPermissionErrorWithFallback() = runBlocking {
        val grantedContext = PermissionOverrideContext(
            base = baseContext,
            grantLocation = true,
        )
        val tracker = createTracker(
            context = grantedContext,
            client = throwingSecurityClient(),
        )

        val result = tracker.getCurrentLocation()

        assertTrue(result is Resource.Error)
        val error = result as Resource.Error
        assertTrue(error.exception is SecurityException)
        assertEquals(LocationError.PERMISSION_DENIED, error.locationError)
        assertEquals(UserLocation.MAKKAH_DEFAULT.cityNameEn, error.data?.cityName)
    }

    private fun createTracker(
        context: Context,
        client: FusedLocationProviderClient,
    ): FusedLocationTrackerImpl {
        return FusedLocationTrackerImpl(
            context = context,
            fusedLocationProviderClient = client,
            geocoder = Geocoder(baseContext, Locale.ENGLISH),
            cityDao = FakeEmptyCityDao(),
            dataStoreManager = dataStoreManager,
            ioDispatcher = Dispatchers.IO,
        )
    }

    private fun throwingSecurityClient(): FusedLocationProviderClient {
        return Proxy.newProxyInstance(
            FusedLocationProviderClient::class.java.classLoader,
            arrayOf(FusedLocationProviderClient::class.java),
        ) { _, method, _ ->
            when (method.name) {
                "getCurrentLocation",
                "getLastLocation",
                -> Tasks.forException<Any>(SecurityException("Permission revoked concurrently"))
                else -> null
            }
        } as FusedLocationProviderClient
    }

    private class PermissionOverrideContext(
        base: Context,
        private val grantLocation: Boolean,
    ) : ContextWrapper(base) {
        override fun checkPermission(permission: String, pid: Int, uid: Int): Int {
            return if (
                permission == Manifest.permission.ACCESS_FINE_LOCATION ||
                permission == Manifest.permission.ACCESS_COARSE_LOCATION
            ) {
                if (grantLocation) {
                    PackageManager.PERMISSION_GRANTED
                } else {
                    PackageManager.PERMISSION_DENIED
                }
            } else {
                super.checkPermission(permission, pid, uid)
            }
        }
    }

    private class FakeEmptyCityDao : CityDao {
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
        ): CityEntity? = null

        override suspend fun getNearestCityGlobal(
            lat: Double,
            lon: Double,
            cosLatSquared: Double,
        ): CityEntity? = null
    }
}
