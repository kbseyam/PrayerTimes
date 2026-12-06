package com.kbseyam.prayertimes.feature.citysearch.presentation

import com.kbseyam.prayertimes.core.data.repository.SavedCitiesRepository
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.model.CitySearchPurpose
import com.kbseyam.prayertimes.core.model.SavedManualCity
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.feature.citysearch.domain.repository.CitySearchRepository
import com.kbseyam.prayertimes.feature.citysearch.domain.usecase.GetTopCitiesUseCase
import com.kbseyam.prayertimes.feature.citysearch.domain.usecase.NormalizeCitySearchQueryUseCase
import com.kbseyam.prayertimes.feature.citysearch.domain.usecase.ObserveSavedManualCityUseCase
import com.kbseyam.prayertimes.feature.citysearch.domain.usecase.SearchCitiesUseCase
import com.kbseyam.prayertimes.feature.citysearch.domain.usecase.SelectManualCityUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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

@OptIn(ExperimentalCoroutinesApi::class)
class CitySearchViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val topCity = CityEntity(
        id = 104515,
        nameAr = "مكة المكرمة",
        nameEn = "Makkah",
        searchAliases = "Makkah Mecca مكه المكرمه",
        country = "SA",
        latitude = 21.42664,
        longitude = 39.82563,
        elevation = 333,
        timezone = "Asia/Riyadh",
        population = 1578722,
    )

    private val riyadhCity = CityEntity(
        id = 108410,
        nameAr = "الرياض",
        nameEn = "Riyadh",
        searchAliases = "Riyadh الرياض",
        country = "SA",
        latitude = 24.68773,
        longitude = 46.72185,
        elevation = 612,
        timezone = "Asia/Riyadh",
        population = 4205961,
    )

    private val cairoCity = CityEntity(
        id = 360630,
        nameAr = "القاهرة",
        nameEn = "Cairo",
        searchAliases = "Cairo القاهرة",
        country = "EG",
        latitude = 30.06263,
        longitude = 31.24967,
        elevation = 23,
        timezone = "Africa/Cairo",
        population = 9606916,
    )

    private lateinit var fakeRepository: FakeCitySearchRepository
    private lateinit var fakeSavedCitiesRepository: FakeCitySearchSavedCitiesRepository
    private lateinit var viewModel: CitySearchViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeCitySearchRepository(
            localCities = listOf(riyadhCity),
            topCities = listOf(topCity, riyadhCity, cairoCity),
            searchResults = mapOf("الري*" to listOf(riyadhCity)),
        )
        fakeSavedCitiesRepository = FakeCitySearchSavedCitiesRepository()
        viewModel = CitySearchViewModel(
            getTopCitiesUseCase = GetTopCitiesUseCase(fakeRepository, testDispatcher),
            searchCitiesUseCase = SearchCitiesUseCase(fakeRepository, testDispatcher),
            normalizeCitySearchQueryUseCase = NormalizeCitySearchQueryUseCase(),
            selectManualCityUseCase = SelectManualCityUseCase(fakeRepository, testDispatcher),
            observeSavedManualCityUseCase = ObserveSavedManualCityUseCase(fakeRepository, testDispatcher),
            savedCitiesRepository = fakeSavedCitiesRepository,
            ioDispatcher = testDispatcher,
            mainDispatcher = testDispatcher,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun blankQuery_emitsLocalAndDeduplicatedPopularCitiesAfterDebounce() = runTest(testDispatcher) {
        val collectJob = launch { viewModel.uiState.collect {} }
        advanceTimeBy(151L)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isSearchMode)
        assertEquals(listOf(riyadhCity), state.localCities)
        assertEquals(listOf(topCity, cairoCity), state.cities)
        collectJob.cancel()
    }

    @Test
    fun nonBlankArabicQuery_normalizesAndSearchesAfterDebounce() = runTest(testDispatcher) {
        val collectJob = launch { viewModel.uiState.collect {} }
        advanceTimeBy(151L)
        advanceUntilIdle()

        viewModel.onSearchQueryChange("الري")
        advanceTimeBy(149L)
        assertEquals(emptyList<String>(), fakeRepository.recordedQueries)

        advanceTimeBy(2L)
        advanceUntilIdle()

        assertEquals(listOf("الري*"), fakeRepository.recordedQueries)
        assertTrue(viewModel.uiState.value.isSearchMode)
        assertTrue(viewModel.uiState.value.localCities.isEmpty())
        assertEquals(listOf(riyadhCity), viewModel.uiState.value.cities)
        collectJob.cancel()
    }

    @Test
    fun onClearSearch_resetsQueryAndRestoresTopCities() = runTest(testDispatcher) {
        val collectJob = launch { viewModel.uiState.collect {} }
        advanceTimeBy(151L)
        advanceUntilIdle()

        viewModel.onSearchQueryChange("الري")
        advanceTimeBy(151L)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isSearchMode)

        viewModel.onClearSearch()
        assertEquals("", viewModel.searchQuery.value)
        advanceTimeBy(151L)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isSearchMode)
        assertEquals(listOf(riyadhCity), viewModel.uiState.value.localCities)
        assertEquals(listOf(topCity, cairoCity), viewModel.uiState.value.cities)
        collectJob.cancel()
    }

    @Test
    fun onSelectCity_persistsManualCityAndEmitsSelectedEvent() = runTest(testDispatcher) {
        viewModel.onSelectCity(riyadhCity, CitySearchPurpose.SELECT_PRIMARY_CITY)
        advanceUntilIdle()

        assertEquals(riyadhCity, fakeRepository.lastSelectedCity)
        val event = viewModel.events.first()
        assertEquals(CitySearchEvent.CitySelected, event)
    }

    @Test
    fun onSelectCity_inAddSavedCityMode_addsSavedCityWithoutReplacingPrimary() = runTest(testDispatcher) {
        viewModel.onSelectCity(cairoCity, CitySearchPurpose.ADD_SAVED_CITY)
        advanceUntilIdle()

        assertNull(fakeRepository.lastSelectedCity)
        assertEquals(listOf(cairoCity.id), fakeSavedCitiesRepository.addedCityIds)
        val event = viewModel.events.first()
        assertEquals(CitySearchEvent.CitySelected, event)
    }
}

private class FakeCitySearchRepository(
    private val localCities: List<CityEntity>,
    private val topCities: List<CityEntity>,
    private val searchResults: Map<String, List<CityEntity>>,
) : CitySearchRepository {

    val recordedQueries = mutableListOf<String>()
    var lastSelectedCity: CityEntity? = null
    private val savedManualCityFlow = MutableStateFlow<SavedManualCity?>(null)

    override fun getLocalCities(): Flow<List<CityEntity>> = flowOf(localCities)

    override fun getTopCities(): Flow<List<CityEntity>> = flowOf(topCities)

    override fun searchCitiesFast(ftsQuery: String): Flow<List<CityEntity>> {
        recordedQueries += ftsQuery
        return flowOf(searchResults[ftsQuery].orEmpty())
    }

    override fun observeSavedManualCity(): Flow<SavedManualCity?> = savedManualCityFlow

    override suspend fun selectManualCity(city: CityEntity) {
        lastSelectedCity = city
        savedManualCityFlow.value = SavedManualCity(
            cityId = city.id,
            cityNameAr = city.nameAr,
            cityNameEn = city.nameEn,
            countryCode = city.country,
            latitude = city.latitude,
            longitude = city.longitude,
            elevation = city.elevation,
            timeZoneId = city.timezone,
        )
    }
}

private class FakeCitySearchSavedCitiesRepository : SavedCitiesRepository {
    val addedCityIds = mutableListOf<Int>()
    private val savedIdsFlow = MutableStateFlow<List<Int>>(emptyList())

    override fun observeSavedCityIds(): Flow<List<Int>> = savedIdsFlow
    override fun observeSavedCities(): Flow<List<CityEntity>> = flowOf(emptyList())
    override fun observeUserPreferences(): Flow<UserPreferences> = flowOf(UserPreferences())

    override suspend fun addSavedCity(cityId: Int) {
        addedCityIds += cityId
        savedIdsFlow.value = (savedIdsFlow.value + cityId).distinct()
    }

    override suspend fun removeSavedCity(cityId: Int) = Unit
    override suspend fun moveSavedCity(cityId: Int, moveUp: Boolean) = Unit
    override suspend fun selectPrimaryManualCity(city: CityEntity) = Unit
}
