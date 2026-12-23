package com.kbseyam.prayertimes.navigation

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kbseyam.prayertimes.core.alarm.PrayerAlarmScheduler
import com.kbseyam.prayertimes.core.alarm.PrayerAlarmSynchronizer
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.prayer.HijriOffsetProvider
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import com.kbseyam.prayertimes.widget.PrayerTimesWidgetUpdater
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class MainViewModelTest {

    private lateinit var baseContext: Context
    private lateinit var testContext: Context
    private lateinit var testId: String
    private lateinit var testFile: File
    private lateinit var dataStoreScope: CoroutineScope
    private lateinit var dataStoreManager: DataStoreManager
    private lateinit var alarmScheduler: RecordingAlarmScheduler
    private lateinit var alarmSynchronizer: PrayerAlarmSynchronizer
    private lateinit var widgetUpdater: FakeWidgetUpdater
    private lateinit var viewModel: MainViewModel

    private val karachiCity = CityEntity(
        id = 1174872,
        nameAr = "كراتشي",
        nameEn = "Karachi",
        searchAliases = "Karachi",
        country = "PK",
        latitude = 24.8607,
        longitude = 67.0011,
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

        testFile = File(baseContext.filesDir, "test_main_vm_$testId.preferences_pb")
        dataStoreScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = dataStoreScope,
            produceFile = { testFile },
        )
        dataStoreManager = DataStoreManager(dataStore, testContext)
        alarmScheduler = RecordingAlarmScheduler()
        val testDispatcher = UnconfinedTestDispatcher()
        alarmSynchronizer = PrayerAlarmSynchronizer(
            dataStoreManager = dataStoreManager,
            prayerCalculator = PrayerCalculator(HijriOffsetProvider()),
            prayerAlarmScheduler = alarmScheduler,
            clock = Clock.systemUTC(),
            ioDispatcher = testDispatcher,
        )
        widgetUpdater = FakeWidgetUpdater()

        viewModel = MainViewModel(
            dataStoreManager = dataStoreManager,
            prayerAlarmSynchronizer = alarmSynchronizer,
            widgetUpdater = widgetUpdater,
            ioDispatcher = testDispatcher,
            mainDispatcher = testDispatcher,
        )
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
    fun selectingCityInNewCountry_showsPromptAndApplyUpdatesPresetAlarmsAndWidget() = runBlocking {
        assertNull(viewModel.presetPromptState.value)

        dataStoreManager.selectManualCity(karachiCity)

        val prompt = viewModel.presetPromptState.first { it != null }
        assertNotNull(prompt)
        assertEquals(CalculationMethod.KARACHI, prompt?.recommendedPreset?.method)
        assertEquals(AsrJuristic.HANAFI, prompt?.recommendedPreset?.madhab)

        viewModel.onApplyRecommendedPreset()

        val clearedPrompt = viewModel.presetPromptState.first { it == null }
        assertNull(clearedPrompt)
        withTimeout(5_000L) {
            alarmScheduler.firstScheduleDone.await()
            widgetUpdater.firstUpdateDone.await()
        }
        val updatedPrefs = dataStoreManager.userPreferencesFlow.first()
        assertEquals(CalculationMethod.KARACHI, updatedPrefs.calculationConfig.method)
        assertEquals(AsrJuristic.HANAFI, updatedPrefs.calculationConfig.asrJuristic)
        assertEquals(listOf("cancelAlarms", "scheduleAlarms"), alarmScheduler.events)
        assertEquals(1, widgetUpdater.updateCount)
    }

    @Test
    fun onDismissPresetPrompt_hidesPromptWithoutChangingCalculationMethod() = runBlocking {
        dataStoreManager.selectManualCity(karachiCity)
        viewModel.presetPromptState.first { it != null }

        viewModel.onDismissPresetPrompt()

        val clearedPrompt = viewModel.presetPromptState.first { it == null }
        assertNull(clearedPrompt)
        val prefs = dataStoreManager.userPreferencesFlow.first()
        assertEquals(CalculationMethod.UMM_AL_QURA, prefs.calculationConfig.method)
        assertEquals(0, alarmScheduler.events.size)
        assertEquals(0, widgetUpdater.updateCount)
    }
}

private class RecordingAlarmScheduler : PrayerAlarmScheduler {
    val events = mutableListOf<String>()
    val firstScheduleDone = CompletableDeferred<Unit>()

    override fun scheduleAlarms(schedule: DailyPrayerSchedule) {
        scheduleAlarms(schedule, null)
    }

    override fun scheduleAlarms(
        todaySchedule: DailyPrayerSchedule,
        tomorrowSchedule: DailyPrayerSchedule?,
    ) {
        events += "scheduleAlarms"
        firstScheduleDone.complete(Unit)
    }

    override fun schedulePrayerAlarm(prayerItem: PrayerItem, locationName: String) {}
    override fun cancelPrayerAlarm(prayerType: PrayerType) {}

    override fun cancelAlarms() {
        events += "cancelAlarms"
    }

    override fun canScheduleExactAlarms(): Boolean = true
}

private class FakeWidgetUpdater : PrayerTimesWidgetUpdater {
    var updateCount = 0
    val firstUpdateDone = CompletableDeferred<Unit>()

    override suspend fun updateWidget() {
        updateCount++
        firstUpdateDone.complete(Unit)
    }
}
