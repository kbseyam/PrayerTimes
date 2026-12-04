package com.kbseyam.prayertimes.feature.prayertimes.presentation

import com.kbseyam.prayertimes.core.alarm.PrayerAlarmSynchronizer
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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
    private lateinit var togglePrayerNotificationUseCase: TogglePrayerNotificationUseCase
    private val prayerAlarmSynchronizer = FakePrayerAlarmSynchronizer()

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
        togglePrayerNotificationUseCase = TogglePrayerNotificationUseCase(repository, Dispatchers.Unconfined)

        viewModel = createViewModel()
    }

    private fun createViewModel(
        updater: PrayerTimesWidgetUpdater = widgetUpdater,
        ioDispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Unconfined,
        mainDispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Unconfined,
    ): PrayerTimesViewModel {
        return PrayerTimesViewModel(
            getPrayerTimesUseCase = getPrayerTimesUseCase,
            getInitialPrayerScheduleUseCase = getInitialPrayerScheduleUseCase,
            calculateNextPrayerUseCase = calculateNextPrayerUseCase,
            fetchLocationUseCase = fetchLocationUseCase,
            togglePrayerNotificationUseCase = togglePrayerNotificationUseCase,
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
    fun `initial date and switching city follow selected city timezone without duplicate alarm sync`() {
        assertEquals(LocalDate.of(2026, 12, 4), viewModel.uiState.value.selectedDate)
        assertEquals(LocalDate.of(2026, 12, 4), viewModel.uiState.value.schedule?.date)
        assertEquals(listOf(false), prayerAlarmSynchronizer.syncCalls)

        repository.emitLocation(newYorkLocation)

        assertEquals(LocalDate.of(2026, 12, 3), viewModel.uiState.value.cityToday)
        assertEquals(LocalDate.of(2026, 12, 3), viewModel.uiState.value.selectedDate)
        assertEquals(LocalDate.of(2026, 12, 3), viewModel.uiState.value.schedule?.date)
        // Location changes are already synced by the repository; ViewModel does not duplicate sync
        assertEquals(listOf(false), prayerAlarmSynchronizer.syncCalls)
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
        togglePrayerNotificationUseCase = TogglePrayerNotificationUseCase(repository, testDispatcher)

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

private class FakePrayerAlarmSynchronizer : PrayerAlarmSynchronizer {
    val syncCalls = mutableListOf<Boolean>()

    override suspend fun syncAlarms(clearExisting: Boolean) {
        syncCalls += clearExisting
    }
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
            hijriDateFormatted = "14 Ramadan 1447 AH",
            locationData = locationData,
            prayers = listOf(fajrItem),
            currentPrayer = null,
            nextPrayer = fajrItem,
            timeRemainingToNext = Duration.ofHours(1),
        )
    }

    override fun observeLocation(): Flow<LocationData> = locationFlow

    override suspend fun refreshLocation(): Resource<LocationData> {
        return Resource.Success(locationFlow.value)
    }

    override suspend fun regeocodeLocation(locale: java.util.Locale?): LocationData {
        return locationFlow.value
    }

    override suspend fun togglePrayerNotification(prayerType: PrayerType, enabled: Boolean) {}
}
