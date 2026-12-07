package com.kbseyam.prayertimes.feature.citysearch.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kbseyam.prayertimes.core.data.repository.SavedCitiesRepository
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.di.MainDispatcher
import com.kbseyam.prayertimes.core.model.CitySearchPurpose
import com.kbseyam.prayertimes.feature.citysearch.domain.usecase.GetTopCitiesUseCase
import com.kbseyam.prayertimes.feature.citysearch.domain.usecase.NormalizeCitySearchQueryUseCase
import com.kbseyam.prayertimes.feature.citysearch.domain.usecase.ObserveSavedManualCityUseCase
import com.kbseyam.prayertimes.feature.citysearch.domain.usecase.SearchCitiesUseCase
import com.kbseyam.prayertimes.feature.citysearch.domain.usecase.SelectManualCityUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

sealed interface CitySearchEvent {
    data object CitySelected : CitySearchEvent
}

@HiltViewModel(assistedFactory = CitySearchViewModel.Factory::class)
class CitySearchViewModel @AssistedInject constructor(
    @Assisted val purpose: CitySearchPurpose,
    private val savedStateHandle: SavedStateHandle,
    private val getTopCitiesUseCase: GetTopCitiesUseCase,
    private val searchCitiesUseCase: SearchCitiesUseCase,
    private val normalizeCitySearchQueryUseCase: NormalizeCitySearchQueryUseCase,
    private val selectManualCityUseCase: SelectManualCityUseCase,
    observeSavedManualCityUseCase: ObserveSavedManualCityUseCase,
    private val savedCitiesRepository: SavedCitiesRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(purpose: CitySearchPurpose): CitySearchViewModel
    }

    val searchQuery: StateFlow<String> = savedStateHandle.getStateFlow(KEY_SEARCH_QUERY, "")

    private val _events = Channel<CitySearchEvent>(Channel.BUFFERED)
    val events: Flow<CitySearchEvent> = _events.receiveAsFlow()

    private val isCitySelectionHandled = AtomicBoolean(false)

    private data class QueryResult(
        val rawQuery: String,
        val isSearchMode: Boolean,
        val localCities: List<CityEntity>,
        val cities: List<CityEntity>,
    )

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<CitySearchUiState> = combine(
        searchQuery
            .debounce(150L)
            .distinctUntilChanged()
            .flatMapLatest { rawQuery ->
                val normalizedFtsQuery = normalizeCitySearchQueryUseCase(rawQuery)
                if (normalizedFtsQuery.isBlank()) {
                    getTopCitiesUseCase()
                        .map { feed ->
                            QueryResult(
                                rawQuery = rawQuery,
                                isSearchMode = false,
                                localCities = feed.localCities,
                                cities = feed.popularCities,
                            )
                        }
                } else {
                    searchCitiesUseCase(normalizedFtsQuery)
                        .map { cities ->
                            QueryResult(
                                rawQuery = rawQuery,
                                isSearchMode = true,
                                localCities = emptyList(),
                                cities = cities,
                            )
                        }
                        .catch {
                            emit(
                                QueryResult(
                                    rawQuery = rawQuery,
                                    isSearchMode = true,
                                    localCities = emptyList(),
                                    cities = emptyList(),
                                ),
                            )
                        }
                }
            }
            .flowOn(ioDispatcher),
        observeSavedManualCityUseCase(),
        savedCitiesRepository.observeSavedCityIds(),
    ) { queryResult, savedManualCity, savedCityIds ->
        CitySearchUiState(
            localCities = queryResult.localCities.toImmutableList(),
            cities = queryResult.cities.toImmutableList(),
            isSearchMode = queryResult.isSearchMode,
            debouncedQuery = queryResult.rawQuery,
            savedManualCityId = savedManualCity?.cityId,
            savedCityIds = savedCityIds.toImmutableSet(),
            purpose = purpose,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CitySearchUiState(
            purpose = purpose,
            isLoading = true,
        ),
    )

    fun onSearchQueryChange(query: String) {
        savedStateHandle[KEY_SEARCH_QUERY] = query
    }

    fun onClearSearch() {
        savedStateHandle[KEY_SEARCH_QUERY] = ""
    }

    fun onSelectCity(
        city: CityEntity,
        purpose: CitySearchPurpose = this.purpose,
    ) {
        if (!isCitySelectionHandled.compareAndSet(false, true)) return

        viewModelScope.launch(ioDispatcher) {
            try {
                when (purpose) {
                    CitySearchPurpose.SELECT_PRIMARY_CITY -> selectManualCityUseCase(city)
                    CitySearchPurpose.ADD_SAVED_CITY -> savedCitiesRepository.addSavedCity(city.id)
                }
                withContext(mainDispatcher) {
                    _events.send(CitySearchEvent.CitySelected)
                }
            } catch (throwable: Throwable) {
                isCitySelectionHandled.set(false)
                throw throwable
            }
        }
    }

    private companion object {
        const val KEY_SEARCH_QUERY = "search_query"
    }
}
