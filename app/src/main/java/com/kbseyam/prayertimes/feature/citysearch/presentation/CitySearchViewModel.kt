package com.kbseyam.prayertimes.feature.citysearch.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.di.MainDispatcher
import com.kbseyam.prayertimes.feature.citysearch.domain.usecase.GetTopCitiesUseCase
import com.kbseyam.prayertimes.feature.citysearch.domain.usecase.NormalizeCitySearchQueryUseCase
import com.kbseyam.prayertimes.feature.citysearch.domain.usecase.ObserveSavedManualCityUseCase
import com.kbseyam.prayertimes.feature.citysearch.domain.usecase.SearchCitiesUseCase
import com.kbseyam.prayertimes.feature.citysearch.domain.usecase.SelectManualCityUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
import javax.inject.Inject

sealed interface CitySearchEvent {
    data object CitySelected : CitySearchEvent
}

@HiltViewModel
class CitySearchViewModel @Inject constructor(
    private val getTopCitiesUseCase: GetTopCitiesUseCase,
    private val searchCitiesUseCase: SearchCitiesUseCase,
    private val normalizeCitySearchQueryUseCase: NormalizeCitySearchQueryUseCase,
    private val selectManualCityUseCase: SelectManualCityUseCase,
    observeSavedManualCityUseCase: ObserveSavedManualCityUseCase,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _events = Channel<CitySearchEvent>(Channel.BUFFERED)
    val events: Flow<CitySearchEvent> = _events.receiveAsFlow()

    private data class QueryResult(
        val rawQuery: String,
        val isSearchMode: Boolean,
        val localCities: List<CityEntity>,
        val cities: List<CityEntity>,
    )

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<CitySearchUiState> = combine(
        _searchQuery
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
    ) { queryResult, savedManualCity ->
        CitySearchUiState(
            localCities = queryResult.localCities.toImmutableList(),
            cities = queryResult.cities.toImmutableList(),
            isSearchMode = queryResult.isSearchMode,
            debouncedQuery = queryResult.rawQuery,
            savedManualCityId = savedManualCity?.cityId,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CitySearchUiState(isLoading = true),
    )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onClearSearch() {
        _searchQuery.value = ""
    }

    fun onSelectCity(city: CityEntity) {
        viewModelScope.launch(ioDispatcher) {
            selectManualCityUseCase(city)
            withContext(mainDispatcher) {
                _events.send(CitySearchEvent.CitySelected)
            }
        }
    }
}
