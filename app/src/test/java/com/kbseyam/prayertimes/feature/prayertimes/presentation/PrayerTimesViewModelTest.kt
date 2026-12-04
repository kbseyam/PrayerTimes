package com.kbseyam.prayertimes.feature.prayertimes.presentation

import com.kbseyam.prayertimes.core.alarm.PrayerAlarmScheduler
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.feature.prayertimes.domain.repository.PrayerTimesRepository
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.CalculateNextPrayerUseCase
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.FetchLocationUseCase
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.GetInitialPrayerScheduleUseCase
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.GetPrayerTimesUseCase
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.TogglePrayerNotificationUseCase
import com.kbseyam.prayertimes.widget.PrayerTimesWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class PrayerTimesViewModelTest {

    private val sampleSchedule = DailyPrayerSchedule(
        date = LocalDate.now(),
        hijrahDate = null,
        hijriDateFormatted = "14 Ramadan 1447 AH",
        locationData = LocationData.MAKKAH_DEFAULT,
        prayers = listOf(
            PrayerItem(PrayerType.FAJR, Instant.now().plusSeconds(3600), LocalTime.of(5, 0), isCurrent = false, isNext = true),
        ),
        currentPrayer = null,
        nextPrayer = PrayerItem(PrayerType.FAJR, Instant.now().plusSeconds(3600), LocalTime.of(5, 0), isCurrent = false, isNext = true),
        timeRemainingToNext = Duration.ofHours(1),
    )

    private val repository = FakePrayerTimesRepository(sampleSchedule)
    private val getPrayerTimesUseCase = GetPrayerTimesUseCase(repository, Dispatchers.Unconfined)
    private val getInitialPrayerScheduleUseCase = GetInitialPrayerScheduleUseCase(repository)
    private val calculateNextPrayerUseCase = CalculateNextPrayerUseCase()
    private val fetchLocationUseCase = FetchLocationUseCase(repository, Dispatchers.Unconfined)
    private val togglePrayerNotificationUseCase = TogglePrayerNotificationUseCase(repository, Dispatchers.Unconfined)
    private val prayerAlarmScheduler = FakePrayerAlarmScheduler()

    private val widgetUpdater = object : PrayerTimesWidgetUpdater {
        override suspend fun updateWidget() {}
    }

    private lateinit var viewModel: PrayerTimesViewModel

    @Before
    fun setUp() {
        viewModel = PrayerTimesViewModel(
            getPrayerTimesUseCase = getPrayerTimesUseCase,
            getInitialPrayerScheduleUseCase = getInitialPrayerScheduleUseCase,
            calculateNextPrayerUseCase = calculateNextPrayerUseCase,
            fetchLocationUseCase = fetchLocationUseCase,
            togglePrayerNotificationUseCase = togglePrayerNotificationUseCase,
            prayerAlarmScheduler = prayerAlarmScheduler,
            prayerTimesRepository = repository,
            widgetUpdater = widgetUpdater,
            ioDispatcher = Dispatchers.Unconfined,
            mainDispatcher = Dispatchers.Unconfined,
        )
    }

    @Test
    fun `initial uiState contains schedule`() {
        assertNotNull(viewModel.uiState.value.schedule)
        assertEquals(LocalDate.now(), viewModel.uiState.value.selectedDate)
    }

    @Test
    fun `countdownRemaining initializes with schedule remaining duration`() {
        val remaining = viewModel.countdownRemaining.value
        assertNotNull(remaining)
        assertEquals(Duration.ofHours(1).toMinutes(), remaining.toMinutes())
    }

    @Test
    fun `onNextDay and onPreviousDay update selectedDate`() {
        val today = LocalDate.now()
        viewModel.onNextDay()
        assertEquals(today.plusDays(1), viewModel.uiState.value.selectedDate)

        viewModel.onPreviousDay()
        assertEquals(today, viewModel.uiState.value.selectedDate)
    }

    @Test
    fun `onLanguageChanged skips initial call and updates only when locale changes`() {
        var updateCalls = 0
        val countingUpdater = object : PrayerTimesWidgetUpdater {
            override suspend fun updateWidget() {
                updateCalls++
            }
        }
        val vm = PrayerTimesViewModel(
            getPrayerTimesUseCase = getPrayerTimesUseCase,
            getInitialPrayerScheduleUseCase = getInitialPrayerScheduleUseCase,
            calculateNextPrayerUseCase = calculateNextPrayerUseCase,
            fetchLocationUseCase = fetchLocationUseCase,
            togglePrayerNotificationUseCase = togglePrayerNotificationUseCase,
            prayerAlarmScheduler = prayerAlarmScheduler,
            prayerTimesRepository = repository,
            widgetUpdater = countingUpdater,
            ioDispatcher = Dispatchers.Unconfined,
            mainDispatcher = Dispatchers.Unconfined,
        )

        vm.onLanguageChanged(java.util.Locale.ENGLISH)
        vm.onLanguageChanged(java.util.Locale.ENGLISH)
        assertEquals(0, updateCalls)

        vm.onLanguageChanged(java.util.Locale.forLanguageTag("ar"))
        assertEquals(1, updateCalls)
    }
}

private class FakePrayerAlarmScheduler : PrayerAlarmScheduler {
    override fun scheduleAlarms(schedule: DailyPrayerSchedule) {}
    override fun schedulePrayerAlarm(prayerItem: PrayerItem, locationName: String) {}
    override fun cancelPrayerAlarm(prayerType: PrayerType) {}
    override fun cancelAlarms() {}
    override fun canScheduleExactAlarms(): Boolean = true
}

private class FakePrayerTimesRepository(private val schedule: DailyPrayerSchedule) : PrayerTimesRepository {
    override fun getInitialPrayerSchedule(date: LocalDate, referenceInstant: Instant): DailyPrayerSchedule {
        return schedule
    }

    override fun getPrayerScheduleFlow(date: LocalDate, referenceInstant: Instant): Flow<DailyPrayerSchedule> {
        return flowOf(schedule)
    }

    override fun observeLocation(): Flow<LocationData> {
        return flowOf(LocationData.MAKKAH_DEFAULT)
    }

    override suspend fun refreshLocation(): Resource<LocationData> {
        return Resource.Success(LocationData.MAKKAH_DEFAULT)
    }

    override suspend fun regeocodeLocation(locale: java.util.Locale?): LocationData? {
        return LocationData.MAKKAH_DEFAULT
    }

    override suspend fun togglePrayerNotification(prayerType: PrayerType, enabled: Boolean) {}
}
