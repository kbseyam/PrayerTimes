package com.kbseyam.prayertimes.feature.prayertimes.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.kbseyam.prayertimes.core.alarm.PrayerAlarmScheduler
import com.kbseyam.prayertimes.core.alarm.PrayerAlarmSynchronizer
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.core.model.UserLocation
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.core.prayer.HijriOffsetProvider
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import com.kbseyam.prayertimes.feature.prayertimes.domain.repository.PrayerTimesRepository
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.CalculateNextPrayerUseCase
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.FetchLocationUseCase
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.GetInitialPrayerScheduleUseCase
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.GetPrayerTimesUseCase
import com.kbseyam.prayertimes.widget.PrayerTimesWidgetUpdater
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.seconds

class PrayerTimesViewModelTest {

    // 2026-12-04T04:15:00Z = 07:15 Dec 4 in Asia/Riyadh, 23:15 Dec 3 in America/New_York
    private val fixedInstant = Instant.parse("2026-12-04T04:15:00Z")
    private val mutableClock = MutableTestClock(fixedInstant)

    private val newYorkLocation = LocationData(
        latitude = 40.7128,
        longitude = -74.0060,
        cityName = "New York",
        countryName = "United States",
        timeZoneId = "America/New_York",
        isCustomLocation = true,
        countryCode = "US",
    )

    private lateinit var repository: FakePrayerTimesRepository
    private lateinit var getPrayerTimesUseCase: GetPrayerTimesUseCase
    private lateinit var getInitialPrayerScheduleUseCase: GetInitialPrayerScheduleUseCase
    private val calculateNextPrayerUseCase = CalculateNextPrayerUseCase()
    private lateinit var fetchLocationUseCase: FetchLocationUseCase
    private val alarmScheduler = RecordingPrayerAlarmScheduler()
    private val prayerAlarmSynchronizer = PrayerAlarmSynchronizer(
        getUserPreferences = {
            UserPreferences(
                userLocation = UserLocation.MAKKAH_DEFAULT,
                locationData = LocationData.MAKKAH_DEFAULT,
                isNotificationEnabled = true,
            )
        },
        prayerCalculator = PrayerCalculator(HijriOffsetProvider()),
        prayerAlarmScheduler = alarmScheduler,
        clock = mutableClock,
        ioDispatcher = Dispatchers.Unconfined,
    )

    private val widgetUpdater = object : PrayerTimesWidgetUpdater {
        override suspend fun updateWidget() {}
    }

    private lateinit var viewModel: PrayerTimesViewModel

    @Before
    fun setUp() {
        mutableClock.setInstant(fixedInstant)
        repository = FakePrayerTimesRepository(
            initialLocation = LocationData.MAKKAH_DEFAULT,
            clock = mutableClock,
        )
        getPrayerTimesUseCase = GetPrayerTimesUseCase(repository, Dispatchers.Unconfined)
        getInitialPrayerScheduleUseCase = GetInitialPrayerScheduleUseCase(repository)
        fetchLocationUseCase = FetchLocationUseCase(repository, Dispatchers.Unconfined)

        viewModel = createViewModel()
    }

    private fun createViewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        updater: PrayerTimesWidgetUpdater = widgetUpdater,
        ioDispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Unconfined,
        mainDispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Unconfined,
    ): PrayerTimesViewModel {
        return PrayerTimesViewModel(
            savedStateHandle = savedStateHandle,
            getPrayerTimesUseCase = getPrayerTimesUseCase,
            getInitialPrayerScheduleUseCase = getInitialPrayerScheduleUseCase,
            calculateNextPrayerUseCase = calculateNextPrayerUseCase,
            fetchLocationUseCase = fetchLocationUseCase,
            prayerAlarmSynchronizer = prayerAlarmSynchronizer,
            prayerTimesRepository = repository,
            widgetUpdater = updater,
            clock = mutableClock,
            ioDispatcher = ioDispatcher,
            mainDispatcher = mainDispatcher,
        )
    }

    @Test
    fun `initial uiState contains schedule`() {
        assertNotNull(viewModel.uiState.value.schedule)
        assertEquals(LocalDate.of(2026, 12, 4), viewModel.uiState.value.selectedDate)
        assertEquals(LocalDate.of(2026, 12, 4), viewModel.uiState.value.cityToday)
    }

    @Test
    fun `countdownRemaining initializes with schedule remaining duration`() {
        val remaining = viewModel.countdownRemaining.value
        assertNotNull(remaining)
        assertEquals(Duration.ofHours(1).toMinutes(), remaining.toMinutes())
    }

    @Test
    fun `onNextDay and onPreviousDay update selectedDate`() {
        val cityToday = LocalDate.of(2026, 12, 4)
        viewModel.onNextDay()
        assertEquals(cityToday.plusDays(1), viewModel.uiState.value.selectedDate)

        viewModel.onPreviousDay()
        assertEquals(cityToday, viewModel.uiState.value.selectedDate)
    }

    @Test
    fun `restored SavedStateHandle preserves selected day offset`() {
        val restoredHandle = SavedStateHandle(mapOf("day_offset" to 2L))
        val restoredVm = createViewModel(savedStateHandle = restoredHandle)

        assertEquals(LocalDate.of(2026, 12, 6), restoredVm.uiState.value.selectedDate)
        assertEquals(LocalDate.of(2026, 12, 4), restoredVm.uiState.value.cityToday)
        assertEquals(LocalDate.of(2026, 12, 6), restoredVm.uiState.value.schedule?.date)
    }

    @Test
    fun `initial date and switching city follow selected city timezone without duplicate alarm sync`() {
        assertEquals(LocalDate.of(2026, 12, 4), viewModel.uiState.value.selectedDate)
        assertEquals(LocalDate.of(2026, 12, 4), viewModel.uiState.value.schedule?.date)
        assertEquals(listOf("scheduleAlarms"), alarmScheduler.events)

        repository.emitLocation(newYorkLocation)

        assertEquals(LocalDate.of(2026, 12, 3), viewModel.uiState.value.cityToday)
        assertEquals(LocalDate.of(2026, 12, 3), viewModel.uiState.value.selectedDate)
        assertEquals(LocalDate.of(2026, 12, 3), viewModel.uiState.value.schedule?.date)
        // Location changes are already synced by the repository; ViewModel does not duplicate sync
        assertEquals(listOf("scheduleAlarms"), alarmScheduler.events)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `midnight rollover in selected city timezone updates date when viewing today`() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val beforeMidnightNewYork = Instant.parse("2026-12-04T04:59:59Z") // 23:59:59 EST Dec 3
        mutableClock.setInstant(beforeMidnightNewYork)
        repository = FakePrayerTimesRepository(
            initialLocation = newYorkLocation,
            clock = mutableClock,
        )
        getPrayerTimesUseCase = GetPrayerTimesUseCase(repository, testDispatcher)
        getInitialPrayerScheduleUseCase = GetInitialPrayerScheduleUseCase(repository)
        fetchLocationUseCase = FetchLocationUseCase(repository, testDispatcher)

        val vm = createViewModel(ioDispatcher = testDispatcher, mainDispatcher = testDispatcher)
        runCurrent()
        assertEquals(LocalDate.of(2026, 12, 3), vm.uiState.value.cityToday)
        assertEquals(LocalDate.of(2026, 12, 3), vm.uiState.value.selectedDate)

        vm.startTicker()
        runCurrent()

        mutableClock.setInstant(beforeMidnightNewYork.plusSeconds(1)) // 00:00:00 EST Dec 4
        advanceTimeBy(1.seconds)
        runCurrent()

        assertEquals(LocalDate.of(2026, 12, 4), vm.uiState.value.cityToday)
        assertEquals(LocalDate.of(2026, 12, 4), vm.uiState.value.selectedDate)
        assertEquals(LocalDate.of(2026, 12, 4), vm.uiState.value.schedule?.date)

        vm.stopTicker()
    }

    @Test
    fun `onLanguageChanged skips initial call and updates only when locale changes`() {
        var updateCalls = 0
        val countingUpdater = object : PrayerTimesWidgetUpdater {
            override suspend fun updateWidget() {
                updateCalls++
            }
        }
        val vm = createViewModel(updater = countingUpdater)

        vm.onLanguageChanged(java.util.Locale.ENGLISH)
        vm.onLanguageChanged(java.util.Locale.ENGLISH)
        assertEquals(0, updateCalls)

        vm.onLanguageChanged(java.util.Locale.forLanguageTag("ar"))
        assertEquals(1, updateCalls)
    }

    @Test
    fun `onRefreshLocation updates widget on success and clears loading state`() {
        var updateCalls = 0
        val countingUpdater = object : PrayerTimesWidgetUpdater {
            override suspend fun updateWidget() {
                updateCalls++
            }
        }
        val vm = createViewModel(updater = countingUpdater)

        vm.onRefreshLocation()

        assertFalse(vm.uiState.value.isLoadingLocation)
        assertNull(vm.uiState.value.userErrorMessage)
        assertEquals(1, updateCalls)
    }

    @Test
    fun `onRefreshLocation does not update widget on error`() {
        var updateCalls = 0
        val countingUpdater = object : PrayerTimesWidgetUpdater {
            override suspend fun updateWidget() {
                updateCalls++
            }
        }
        repository.refreshResultOverride = Resource.Error(message = "GPS unavailable")
        val vm = createViewModel(updater = countingUpdater)

        vm.onRefreshLocation()

        assertFalse(vm.uiState.value.isLoadingLocation)
        assertEquals("GPS unavailable", vm.uiState.value.userErrorMessage)
        assertEquals(0, updateCalls)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `onRefreshLocation completes widget update even when viewModelScope is cleared`() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val widgetStarted = CompletableDeferred<Unit>()
            val allowWidgetFinish = CompletableDeferred<Unit>()
            var widgetCompleted = false
            val suspendingUpdater = object : PrayerTimesWidgetUpdater {
                override suspend fun updateWidget() {
                    widgetStarted.complete(Unit)
                    allowWidgetFinish.await()
                    widgetCompleted = true
                }
            }
            val store = ViewModelStore()
            val factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return createViewModel(
                        updater = suspendingUpdater,
                        ioDispatcher = testDispatcher,
                        mainDispatcher = testDispatcher,
                    ) as T
                }
            }
            val vm = ViewModelProvider(store, factory)[PrayerTimesViewModel::class.java]

            vm.onRefreshLocation()
            runCurrent()
            assertTrue(widgetStarted.isCompleted)

            // Simulate user pressing Home / leaving screen while widget update is in flight
            store.clear()
            allowWidgetFinish.complete(Unit)
            advanceUntilIdle()

            assertTrue(widgetCompleted)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `ticker updates countdownRemaining every second without emitting new uiState unless prayer changes`() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val initialTime = Instant.parse("2026-12-04T04:15:00Z")
            mutableClock.setInstant(initialTime)

            val dhuhrInstant = initialTime.plusSeconds(10)
            val asrInstant = initialTime.plusSeconds(3600)
            val twoPrayerRepo = object : PrayerTimesRepository {
                private val locationFlow = MutableStateFlow(LocationData.MAKKAH_DEFAULT)

                override fun getInitialPrayerSchedule(date: LocalDate?, referenceInstant: Instant): DailyPrayerSchedule {
                    return buildTwoPrayerSchedule(referenceInstant)
                }

                override fun getPrayerScheduleFlow(
                    date: LocalDate?,
                    referenceInstant: Instant?,
                    dayOffset: Long,
                ): Flow<DailyPrayerSchedule> {
                    return locationFlow.map { buildTwoPrayerSchedule(referenceInstant ?: mutableClock.instant()) }
                }

                private fun buildTwoPrayerSchedule(now: Instant): DailyPrayerSchedule {
                    val dhuhr = PrayerItem(
                        type = PrayerType.DHUHR,
                        instant = dhuhrInstant,
                        localTime = LocalTime.of(12, 15),
                        isCurrent = false,
                        isNext = now.isBefore(dhuhrInstant),
                    )
                    val asr = PrayerItem(
                        type = PrayerType.ASR,
                        instant = asrInstant,
                        localTime = LocalTime.of(15, 30),
                        isCurrent = false,
                        isNext = !now.isBefore(dhuhrInstant),
                    )
                    val next = if (now.isBefore(dhuhrInstant)) dhuhr else asr
                    return DailyPrayerSchedule(
                        date = LocalDate.of(2026, 12, 4),
                        hijrahDate = null,
                        locationData = LocationData.MAKKAH_DEFAULT,
                        prayers = listOf(dhuhr, asr),
                        currentPrayer = null,
                        nextPrayer = next,
                        timeRemainingToNext = Duration.between(now, next.instant),
                    )
                }

                override fun observeLocation(): Flow<LocationData> = locationFlow
                override suspend fun refreshLocation(): Resource<LocationData> = Resource.Success(locationFlow.value)
                override suspend fun regeocodeLocation(locale: java.util.Locale?): LocationData = locationFlow.value
            }

            val vm = PrayerTimesViewModel(
                savedStateHandle = SavedStateHandle(),
                getPrayerTimesUseCase = GetPrayerTimesUseCase(twoPrayerRepo, testDispatcher),
                getInitialPrayerScheduleUseCase = GetInitialPrayerScheduleUseCase(twoPrayerRepo),
                calculateNextPrayerUseCase = calculateNextPrayerUseCase,
                fetchLocationUseCase = FetchLocationUseCase(twoPrayerRepo, testDispatcher),
                prayerAlarmSynchronizer = prayerAlarmSynchronizer,
                prayerTimesRepository = twoPrayerRepo,
                widgetUpdater = widgetUpdater,
                clock = mutableClock,
                ioDispatcher = testDispatcher,
                mainDispatcher = testDispatcher,
            )

            val collectJob = launch(testDispatcher) { vm.countdownRemaining.collect() }
            val uiStateEmissions = mutableListOf<PrayerTimesUiState>()
            val uiStateJob = launch(testDispatcher) { vm.uiState.collect { uiStateEmissions += it } }
            runCurrent()

            val stableStateBeforeTicks = vm.uiState.value
            val emissionsBeforeTicks = uiStateEmissions.size
            assertEquals(Duration.ofSeconds(10), vm.countdownRemaining.value)

            vm.startTicker()
            runCurrent()

            // Advance 3 seconds without crossing Dhuhr: countdownRemaining updates, uiState must NOT emit
            repeat(3) { step ->
                mutableClock.setInstant(initialTime.plusSeconds(step + 1L))
                advanceTimeBy(1.seconds)
                runCurrent()
            }

            assertEquals(Duration.ofSeconds(7), vm.countdownRemaining.value)
            assertEquals(emissionsBeforeTicks, uiStateEmissions.size)
            assertSame(stableStateBeforeTicks, vm.uiState.value)

            // Advance past Dhuhr (+10s total): uiState must update to ASR as next prayer
            mutableClock.setInstant(dhuhrInstant)
            advanceTimeBy(7.seconds)
            runCurrent()

            assertEquals(PrayerType.ASR, vm.uiState.value.schedule?.nextPrayer?.type)
            assertEquals(PrayerType.DHUHR, vm.uiState.value.schedule?.currentPrayer?.type)
            assertEquals(Duration.ofSeconds(3590), vm.countdownRemaining.value)

            vm.stopTicker()
            collectJob.cancel()
            uiStateJob.cancel()
            advanceTimeBy(6.seconds)
            runCurrent()
        } finally {
            Dispatchers.resetMain()
        }
    }
}

private class MutableTestClock(
    private var currentInstant: Instant,
    private val zone: ZoneId = ZoneOffset.UTC,
) : Clock() {
    fun setInstant(instant: Instant) {
        currentInstant = instant
    }

    override fun getZone(): ZoneId = zone

    override fun withZone(zone: ZoneId): Clock = MutableTestClock(currentInstant, zone)

    override fun instant(): Instant = currentInstant
}

private class RecordingPrayerAlarmScheduler : PrayerAlarmScheduler {
    val events = mutableListOf<String>()

    override fun scheduleAlarms(schedule: DailyPrayerSchedule) {
        scheduleAlarms(schedule, null)
    }

    override fun scheduleAlarms(
        todaySchedule: DailyPrayerSchedule,
        tomorrowSchedule: DailyPrayerSchedule?,
    ) {
        events += "scheduleAlarms"
    }

    override fun schedulePrayerAlarm(prayerItem: PrayerItem, locationName: String) {}
    override fun cancelPrayerAlarm(prayerType: PrayerType) {}

    override fun cancelAlarms() {
        events += "cancelAlarms"
    }

    override fun canScheduleExactAlarms(): Boolean = true
}

private class FakePrayerTimesRepository(
    initialLocation: LocationData,
    private val clock: Clock,
) : PrayerTimesRepository {

    private val locationFlow = MutableStateFlow(initialLocation)

    fun emitLocation(locationData: LocationData) {
        locationFlow.value = locationData
    }

    override fun getInitialPrayerSchedule(date: LocalDate?, referenceInstant: Instant): DailyPrayerSchedule {
        return buildSchedule(locationFlow.value, date, referenceInstant, dayOffset = 0L)
    }

    override fun getPrayerScheduleFlow(
        date: LocalDate?,
        referenceInstant: Instant?,
        dayOffset: Long,
    ): Flow<DailyPrayerSchedule> {
        return locationFlow.map { location ->
            buildSchedule(location, date, referenceInstant ?: clock.instant(), dayOffset)
        }
    }

    private fun buildSchedule(
        locationData: LocationData,
        date: LocalDate?,
        referenceInstant: Instant,
        dayOffset: Long,
    ): DailyPrayerSchedule {
        val zoneId = locationData.getZoneId()
        val resolvedDate = date ?: referenceInstant.atZone(zoneId).toLocalDate().plusDays(dayOffset)
        val nextInstant = referenceInstant.plusSeconds(3600)
        val fajrItem = PrayerItem(
            type = PrayerType.FAJR,
            instant = nextInstant,
            localTime = LocalTime.of(5, 0),
            isCurrent = false,
            isNext = true,
        )
        return DailyPrayerSchedule(
            date = resolvedDate,
            hijrahDate = null,
            locationData = locationData,
            prayers = listOf(fajrItem),
            currentPrayer = null,
            nextPrayer = fajrItem,
            timeRemainingToNext = Duration.ofHours(1),
        )
    }

    var refreshResultOverride: Resource<LocationData>? = null

    override fun observeLocation(): Flow<LocationData> = locationFlow

    override suspend fun refreshLocation(): Resource<LocationData> {
        return refreshResultOverride ?: Resource.Success(locationFlow.value)
    }

    override suspend fun regeocodeLocation(locale: java.util.Locale?): LocationData {
        return locationFlow.value
    }
}
