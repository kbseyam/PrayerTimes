package com.kbseyam.prayertimes.feature.savedcities.presentation

import androidx.lifecycle.SavedStateHandle
import com.kbseyam.prayertimes.core.data.repository.SavedCitiesRepository
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.SavedManualCity
import com.kbseyam.prayertimes.core.model.UserLocation
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.core.prayer.HijriOffsetProvider
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import com.kbseyam.prayertimes.feature.savedcities.domain.usecase.MoveSavedCityUseCase
import com.kbseyam.prayertimes.feature.savedcities.domain.usecase.ObserveSavedCitiesSchedulesUseCase
import com.kbseyam.prayertimes.feature.savedcities.domain.usecase.RemoveSavedCityUseCase
import com.kbseyam.prayertimes.feature.savedcities.domain.usecase.SetPrimaryCityUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahDate

@OptIn(ExperimentalCoroutinesApi::class)
class SavedCitiesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    // 2026-12-05T22:30:00Z -> In Riyadh (+03:00) it is 2026-12-06 01:30; in London (+00:00) it is 2026-12-05 22:30
    private val fixedInstant = Instant.parse("2026-12-05T22:30:00Z")
    private val fixedClock = Clock.fixed(fixedInstant, ZoneId.of("UTC"))

    private val cairoCity = CityEntity(
        id = 360630,
        nameAr = "القاهرة",
        nameEn = "Cairo",
        searchAliases = "Cairo",
        country = "EG",
        latitude = 30.06263,
        longitude = 31.24967,
        elevation = 23,
        timezone = "Africa/Cairo",
        population = 7734614,
    )

    private val londonCity = CityEntity(
        id = 2643743,
        nameAr = "لندن",
        nameEn = "London",
        searchAliases = "London",
        country = "GB",
        latitude = 51.50853,
        longitude = -0.12574,
        elevation = 25,
        timezone = "Europe/London",
        population = 8961989,
    )

    private val karachiCity = CityEntity(
        id = 1174872,
        nameAr = "كراتشي",
        nameEn = "Karachi",
        searchAliases = "Karachi",
        country = "PK",
        latitude = 24.8608,
        longitude = 67.0104,
        elevation = 10,
        timezone = "Asia/Karachi",
        population = 11624219,
    )

    private val fakeHijriOffsetProvider = object : HijriOffsetProvider {
        override fun getHijrahDate(localDate: LocalDate, offsetDays: Int): HijrahDate {
            return HijrahDate.from(localDate.plusDays(offsetDays.toLong()))
        }

        override fun getFormattedHijriDate(localDate: LocalDate, offsetDays: Int): String {
            return "25 Jumada Al-Akhirah 1448 AH"
        }
    }

    private lateinit var fakeRepository: FakeSavedCitiesRepository
    private lateinit var viewModel: SavedCitiesViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeSavedCitiesRepository(
            initialCities = listOf(cairoCity, londonCity, karachiCity),
        )
        viewModel = createViewModel()
    }

    private fun createViewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ): SavedCitiesViewModel {
        val prayerCalculator = PrayerCalculator(fakeHijriOffsetProvider)
        return SavedCitiesViewModel(
            savedStateHandle = savedStateHandle,
            observeSavedCitiesSchedulesUseCase = ObserveSavedCitiesSchedulesUseCase(
                savedCitiesRepository = fakeRepository,
                prayerCalculator = prayerCalculator,
                ioDispatcher = testDispatcher,
            ),
            removeSavedCityUseCase = RemoveSavedCityUseCase(fakeRepository, testDispatcher),
            moveSavedCityUseCase = MoveSavedCityUseCase(fakeRepository, testDispatcher),
            setPrimaryCityUseCase = SetPrimaryCityUseCase(fakeRepository, testDispatcher),
            clock = fixedClock,
            ioDispatcher = testDispatcher,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_appliesRegionalPresetsAndComputesTimezoneAndDayDeltas() = runTest(testDispatcher) {
        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(3, state.cities.size)

        val cairo = state.cities[0]
        assertEquals(CalculationMethod.EGYPTIAN, cairo.preset.method)
        assertEquals(AsrJuristic.SHAFI, cairo.preset.madhab)
        assertEquals(LocalDate.of(2026, 12, 6), cairo.cityLocalDate)
        assertEquals(0L, cairo.dayDifferenceFromHome)
        assertEquals(-3600, cairo.timezoneOffsetDeltaSeconds)

        val london = state.cities[1]
        assertEquals(CalculationMethod.MUSLIM_WORLD_LEAGUE, london.preset.method)
        assertEquals(AsrJuristic.SHAFI, london.preset.madhab)
        assertEquals(LocalDate.of(2026, 12, 5), london.cityLocalDate)
        assertEquals(-1L, london.dayDifferenceFromHome)
        assertEquals(-10800, london.timezoneOffsetDeltaSeconds)

        val karachi = state.cities[2]
        assertEquals(CalculationMethod.KARACHI, karachi.preset.method)
        assertEquals(AsrJuristic.HANAFI, karachi.preset.madhab)
        assertEquals(7200, karachi.timezoneOffsetDeltaSeconds)
        collectJob.cancel()
    }

    @Test
    fun dayNavigation_shiftsAllCitySchedulesAndClearsNextPrayerOffToday() = runTest(testDispatcher) {
        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.onNextDay()
        advanceUntilIdle()

        val tomorrowState = viewModel.uiState.value
        assertEquals(1L, tomorrowState.dayOffset)
        assertEquals(0L, tomorrowState.cities[0].dayDifferenceFromHome)
        assertEquals(-1L, tomorrowState.cities[1].dayDifferenceFromHome)
        assertEquals(LocalDate.of(2026, 12, 6), tomorrowState.cities[1].schedule.date)
        assertNull(tomorrowState.cities[1].schedule.nextPrayer)

        viewModel.onNextDay()
        advanceUntilIdle()
        assertEquals(2L, viewModel.uiState.value.dayOffset)
        assertEquals(0L, viewModel.uiState.value.cities[0].dayDifferenceFromHome)

        viewModel.onToday()
        advanceUntilIdle()

        val todayState = viewModel.uiState.value
        assertEquals(0L, todayState.dayOffset)
        assertEquals(LocalDate.of(2026, 12, 5), todayState.cities[1].schedule.date)
        assertTrue(todayState.cities[1].schedule.nextPrayer != null)
        collectJob.cancel()
    }

    @Test
    fun reorderAndRemove_updateSavedCitiesOrder() = runTest(testDispatcher) {
        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.onMoveCityUp(londonCity.id)
        advanceUntilIdle()
        assertEquals(
            listOf(londonCity.id, cairoCity.id, karachiCity.id),
            viewModel.uiState.value.cities.map { it.city.id },
        )

        viewModel.onRemoveCity(cairoCity)
        advanceUntilIdle()
        assertEquals(
            listOf(londonCity.id, karachiCity.id),
            viewModel.uiState.value.cities.map { it.city.id },
        )
        collectJob.cancel()
    }

    @Test
    fun setAsPrimary_updatesPrimaryState() = runTest(testDispatcher) {
        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.cities.none { it.isPrimaryCity })

        viewModel.onSetAsPrimaryCity(londonCity)
        advanceUntilIdle()

        assertEquals(londonCity, fakeRepository.lastPrimaryCity)
        val updatedCities = viewModel.uiState.value.cities
        assertFalse(updatedCities.first { it.city.id == cairoCity.id }.isPrimaryCity)
        assertTrue(updatedCities.first { it.city.id == londonCity.id }.isPrimaryCity)
        assertFalse(updatedCities.first { it.city.id == karachiCity.id }.isPrimaryCity)
        collectJob.cancel()
    }

    @Test
    fun restoredSavedStateHandle_preservesDayOffsetEditModeAndSelectedCity() = runTest(testDispatcher) {
        val restoredHandle = SavedStateHandle(
            mapOf(
                "day_offset" to 1L,
                "is_edit_mode" to true,
                "selected_city_id" to londonCity.id,
            ),
        )
        val restoredVm = createViewModel(savedStateHandle = restoredHandle)
        val collectJob = launch { restoredVm.uiState.collect {} }
        advanceUntilIdle()

        val state = restoredVm.uiState.value
        assertEquals(1L, state.dayOffset)
        assertTrue(state.isEditMode)
        assertEquals(londonCity.id, state.selectedCityId)
        collectJob.cancel()
    }
}

private class FakeSavedCitiesRepository(
    initialCities: List<CityEntity>,
) : SavedCitiesRepository {

    private val citiesFlow = MutableStateFlow(initialCities)
    private val preferencesFlow = MutableStateFlow(UserPreferences())
    var lastPrimaryCity: CityEntity? = null

    override fun observeSavedCityIds(): Flow<List<Int>> = citiesFlow.map { list -> list.map { it.id } }

    override fun observeSavedCities(): Flow<List<CityEntity>> = citiesFlow

    override fun observeUserPreferences(): Flow<UserPreferences> = preferencesFlow

    override suspend fun addSavedCity(cityId: Int) = Unit

    override suspend fun removeSavedCity(cityId: Int) {
        citiesFlow.value = citiesFlow.value.filterNot { it.id == cityId }
    }

    override suspend fun moveSavedCity(cityId: Int, moveUp: Boolean) {
        val list = citiesFlow.value.toMutableList()
        val index = list.indexOfFirst { it.id == cityId }
        if (index == -1) return
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (targetIndex in list.indices) {
            val moved = list.removeAt(index)
            list.add(targetIndex, moved)
            citiesFlow.value = list
        }
    }

    override suspend fun selectPrimaryManualCity(city: CityEntity) {
        lastPrimaryCity = city
        val manualCity = SavedManualCity(
            cityId = city.id,
            cityNameAr = city.nameAr,
            cityNameEn = city.nameEn,
            countryCode = city.country,
            latitude = city.latitude,
            longitude = city.longitude,
            elevation = city.elevation,
            timeZoneId = city.timezone,
        )
        preferencesFlow.value = preferencesFlow.value.copy(
            userLocation = UserLocation(
                cityNameAr = city.nameAr,
                cityNameEn = city.nameEn,
                countryCode = city.country,
                latitude = city.latitude,
                longitude = city.longitude,
                elevation = city.elevation,
                timeZoneId = city.timezone,
                isAutoGps = false,
            ),
            savedManualCity = manualCity,
        )
    }
}
