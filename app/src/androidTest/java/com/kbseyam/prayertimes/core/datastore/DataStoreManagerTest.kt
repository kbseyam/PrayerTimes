package com.kbseyam.prayertimes.core.datastore

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.UserLocation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DataStoreManagerTest {

    private lateinit var baseContext: Context
    private lateinit var testContext: Context
    private lateinit var testId: String
    private lateinit var testFile: File
    private lateinit var dataStoreScope: CoroutineScope
    private lateinit var dataStoreManager: DataStoreManager

    private val karachiCity = CityEntity(
        id = 1174872,
        nameAr = "كراتشي",
        nameEn = "Karachi",
        searchAliases = "Karachi",
        country = "PK",
        latitude = 24.86071234,
        longitude = 67.00115678,
        elevation = 8,
        timezone = "Asia/Karachi",
        population = 11624219,
    )

    @Before
    fun setUp() = runBlocking {
        baseContext = ApplicationProvider.getApplicationContext()
        testId = UUID.randomUUID().toString()
        testContext = object : ContextWrapper(baseContext) {
            override fun getSharedPreferences(name: String, mode: Int): SharedPreferences {
                return super.getSharedPreferences("test_${testId}_$name", mode)
            }
        }

        testFile = File(baseContext.filesDir, "test_prefs_$testId.preferences_pb")
        dataStoreScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = dataStoreScope,
            produceFile = { testFile },
        )
        dataStoreManager = DataStoreManager(dataStore, testContext)
    }

    @After
    fun tearDown() = runBlocking {
        dataStoreManager.clearAll()
        testContext.deleteSharedPreferences("user_preferences_cache")
        dataStoreScope.cancel()
        if (testFile.exists()) {
            testFile.delete()
        }
    }

    @Test
    fun selectManualCity_preservesFullDoublePrecisionInCacheAndFlow() = runBlocking {
        dataStoreManager.selectManualCity(karachiCity)

        val stored = dataStoreManager.userPreferencesFlow.first()
        assertEquals(24.86071234, stored.userLocation.latitude, 1e-9)
        assertEquals(67.00115678, stored.userLocation.longitude, 1e-9)
        assertFalse(stored.userLocation.isAutoGps)
        assertEquals("PK", stored.pendingPresetPromptCountryCode)

        val cached = dataStoreManager.getInitialUserPreferences()
        assertEquals(24.86071234, cached.userLocation.latitude, 1e-9)
        assertEquals(67.00115678, cached.userLocation.longitude, 1e-9)
        assertEquals(karachiCity.id, cached.savedManualCity?.cityId)
        assertEquals(24.86071234, cached.savedManualCity?.latitude ?: 0.0, 1e-9)
        assertEquals(67.00115678, cached.savedManualCity?.longitude ?: 0.0, 1e-9)
    }

    @Test
    fun updateUserLocation_withAutoGpsClearsSavedManualCityInFlowAndCache() = runBlocking {
        dataStoreManager.selectManualCity(karachiCity)
        assertEquals(karachiCity.id, dataStoreManager.userPreferencesFlow.first().savedManualCity?.cityId)

        dataStoreManager.updateUserLocation(
            UserLocation.MAKKAH_DEFAULT.copy(isAutoGps = true),
            triggerPresetPrompt = false,
        )

        val updated = dataStoreManager.userPreferencesFlow.first()
        assertTrue(updated.userLocation.isAutoGps)
        assertNull(updated.savedManualCity)

        val cached = dataStoreManager.getInitialUserPreferences()
        assertTrue(cached.userLocation.isAutoGps)
        assertNull(cached.savedManualCity)
    }

    @Test
    fun switchToSavedManualCity_returnsFalseWhenEmptyOrAfterGpsAndRestoresCityWhenPresent() = runBlocking {
        assertFalse(dataStoreManager.switchToSavedManualCity())

        dataStoreManager.selectManualCity(karachiCity)
        dataStoreManager.updateUserLocation(
            UserLocation.MAKKAH_DEFAULT.copy(isAutoGps = false),
            triggerPresetPrompt = false,
        )
        assertTrue(dataStoreManager.switchToSavedManualCity())
        val restored = dataStoreManager.userLocationFlow.first()
        assertFalse(restored.isAutoGps)
        assertEquals("Karachi", restored.cityNameEn)
        assertEquals("PK", restored.countryCode)

        dataStoreManager.updateUserLocation(
            UserLocation.MAKKAH_DEFAULT.copy(isAutoGps = true),
            triggerPresetPrompt = false,
        )
        assertFalse(dataStoreManager.switchToSavedManualCity())
        assertNull(dataStoreManager.userPreferencesFlow.first().savedManualCity)
    }

    @Test
    fun updatePreset_updatesMethodAndMadhabAndClearsPendingPrompt() = runBlocking {
        dataStoreManager.selectManualCity(karachiCity)
        assertEquals("PK", dataStoreManager.userPreferencesFlow.first().pendingPresetPromptCountryCode)

        dataStoreManager.updatePreset(
            method = CalculationMethod.KARACHI,
            asrJuristic = AsrJuristic.HANAFI,
        )

        val updated = dataStoreManager.userPreferencesFlow.first()
        assertEquals(CalculationMethod.KARACHI, updated.calculationConfig.method)
        assertEquals(AsrJuristic.HANAFI, updated.calculationConfig.asrJuristic)
        assertNull(updated.pendingPresetPromptCountryCode)
    }

    @Test
    fun savedCityIds_supportsAddMoveUpMoveDownAndRemoveWithoutDuplicates() = runBlocking {
        dataStoreManager.addSavedCity(101)
        dataStoreManager.addSavedCity(202)
        dataStoreManager.addSavedCity(303)
        dataStoreManager.addSavedCity(202) // duplicate ignored

        assertEquals(listOf(101, 202, 303), dataStoreManager.savedCityIdsFlow.first())

        dataStoreManager.moveSavedCity(303, moveUp = true)
        assertEquals(listOf(101, 303, 202), dataStoreManager.savedCityIdsFlow.first())

        dataStoreManager.moveSavedCity(101, moveUp = false)
        assertEquals(listOf(303, 101, 202), dataStoreManager.savedCityIdsFlow.first())

        dataStoreManager.removeSavedCity(101)
        assertEquals(listOf(303, 202), dataStoreManager.savedCityIdsFlow.first())
    }

    @Test
    fun clearAll_resetsDataStoreAndSharedPreferencesCache() = runBlocking {
        dataStoreManager.selectManualCity(karachiCity)
        dataStoreManager.updateNotificationEnabled(false)

        dataStoreManager.clearAll()

        val prefs = dataStoreManager.userPreferencesFlow.first()
        assertEquals(UserLocation.MAKKAH_DEFAULT.cityNameEn, prefs.userLocation.cityNameEn)
        assertTrue(prefs.isNotificationEnabled)
        assertNull(prefs.savedManualCity)

        val cached = dataStoreManager.getInitialUserPreferences()
        assertEquals(UserLocation.MAKKAH_DEFAULT.cityNameEn, cached.userLocation.cityNameEn)
        assertNull(cached.savedManualCity)
    }
}
