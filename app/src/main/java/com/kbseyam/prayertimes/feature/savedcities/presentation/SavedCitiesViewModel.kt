package com.kbseyam.prayertimes.feature.savedcities.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.feature.savedcities.domain.usecase.MoveSavedCityUseCase
import com.kbseyam.prayertimes.feature.savedcities.domain.usecase.ObserveSavedCitiesSchedulesUseCase
import com.kbseyam.prayertimes.feature.savedcities.domain.usecase.RemoveSavedCityUseCase
import com.kbseyam.prayertimes.feature.savedcities.domain.usecase.SetPrimaryCityUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class SavedCitiesViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    observeSavedCitiesSchedulesUseCase: ObserveSavedCitiesSchedulesUseCase,
    private val removeSavedCityUseCase: RemoveSavedCityUseCase,
    private val moveSavedCityUseCase: MoveSavedCityUseCase,
    private val setPrimaryCityUseCase: SetPrimaryCityUseCase,
    private val clock: Clock,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _currentInstant = MutableStateFlow(clock.instant())
    val currentInstant: StateFlow<Instant> = _currentInstant.asStateFlow()

    private val dayOffsetFlow: StateFlow<Long> = savedStateHandle.getStateFlow(KEY_DAY_OFFSET, 0L)
    private val recalculationTriggerFlow = MutableStateFlow(clock.instant())
    private val isEditModeFlow: StateFlow<Boolean> = savedStateHandle.getStateFlow(KEY_IS_EDIT_MODE, false)
    private val expandedCityIdFlow: StateFlow<Int?> = savedStateHandle.getStateFlow(KEY_EXPANDED_CITY_ID, null)
    private val selectedCityIdFlow: StateFlow<Int?> = savedStateHandle.getStateFlow(KEY_SELECTED_CITY_ID, null)

    private val activeTickerOwners = LinkedHashSet<Any>()
    private var tickerJob: Job? = null

    val uiState: StateFlow<SavedCitiesUiState> = combine(
        observeSavedCitiesSchedulesUseCase(
            dayOffsetFlow = dayOffsetFlow,
            recalculationTriggerFlow = recalculationTriggerFlow,
        ),
        dayOffsetFlow,
        isEditModeFlow,
        expandedCityIdFlow,
        selectedCityIdFlow,
    ) { schedules, dayOffset, isEditMode, expandedCityId, selectedCityId ->
        val validIds = schedules.map { it.city.id }.toSet()
        SavedCitiesUiState(
            cities = schedules.toImmutableList(),
            dayOffset = dayOffset,
            isEditMode = isEditMode && schedules.isNotEmpty(),
            expandedCityId = expandedCityId?.takeIf { it in validIds },
            selectedCityId = selectedCityId?.takeIf { it in validIds } ?: schedules.firstOrNull()?.city?.id,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SavedCitiesUiState(isLoading = true),
    )

    fun acquireTicker(owner: Any) {
        activeTickerOwners.add(owner)
        startTicker()
    }

    fun releaseTicker(owner: Any) {
        activeTickerOwners.remove(owner)
        if (activeTickerOwners.isEmpty()) {
            stopTicker()
        }
    }

    fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = viewModelScope.launch(ioDispatcher) {
            syncForInstant(clock.instant())
            while (true) {
                delay(1000.milliseconds)
                syncForInstant(clock.instant())
            }
        }
    }

    fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun syncForInstant(now: Instant) {
        _currentInstant.value = now
        val state = uiState.value
        if (state.cities.isEmpty()) return

        val needsRecalculation = state.cities.any { citySchedule ->
            val zoneId = runCatching { ZoneId.of(citySchedule.city.timezone) }
                .getOrElse { ZoneId.systemDefault() }
            val currentCityDate = now.atZone(zoneId).toLocalDate()
            val dateChanged = currentCityDate != citySchedule.cityLocalDate
            val nextPrayerElapsed = (state.dayOffset == 0L) &&
                (citySchedule.schedule.nextPrayer?.instant?.let { !it.isAfter(now) } == true)
            dateChanged || nextPrayerElapsed
        }

        if (needsRecalculation) {
            recalculationTriggerFlow.value = now
        }
    }

    fun onPreviousDay() {
        savedStateHandle[KEY_DAY_OFFSET] = dayOffsetFlow.value - 1L
    }

    fun onNextDay() {
        savedStateHandle[KEY_DAY_OFFSET] = dayOffsetFlow.value + 1L
    }

    fun onToday() {
        savedStateHandle[KEY_DAY_OFFSET] = 0L
        recalculationTriggerFlow.value = clock.instant()
    }

    fun onSelectDateForCity(cityId: Int, date: LocalDate) {
        val now = clock.instant()
        val citySchedule = uiState.value.cities.firstOrNull { it.city.id == cityId }
        val cityZoneId = citySchedule?.city?.timezone?.let {
            runCatching { ZoneId.of(it) }.getOrNull()
        } ?: ZoneId.systemDefault()
        val cityToday = now.atZone(cityZoneId).toLocalDate()
        savedStateHandle[KEY_DAY_OFFSET] = ChronoUnit.DAYS.between(cityToday, date)
        recalculationTriggerFlow.value = now
    }

    fun onToggleEditMode() {
        savedStateHandle[KEY_IS_EDIT_MODE] = !isEditModeFlow.value
    }

    fun onToggleExpandCity(cityId: Int) {
        savedStateHandle[KEY_EXPANDED_CITY_ID] =
            if (expandedCityIdFlow.value == cityId) null else cityId
        savedStateHandle[KEY_SELECTED_CITY_ID] = cityId
    }

    fun onSelectCityForDetail(cityId: Int) {
        savedStateHandle[KEY_SELECTED_CITY_ID] = cityId
        savedStateHandle[KEY_EXPANDED_CITY_ID] = cityId
    }

    fun onRemoveCity(city: CityEntity) {
        val currentCities = uiState.value.cities
        if ((currentCities.size <= 1) && currentCities.any { it.city.id == city.id }) {
            savedStateHandle[KEY_IS_EDIT_MODE] = false
        }
        viewModelScope.launch(ioDispatcher) {
            removeSavedCityUseCase(city.id)
        }
    }

    fun onMoveCityUp(cityId: Int) {
        viewModelScope.launch(ioDispatcher) {
            moveSavedCityUseCase(cityId = cityId, moveUp = true)
        }
    }

    fun onMoveCityDown(cityId: Int) {
        viewModelScope.launch(ioDispatcher) {
            moveSavedCityUseCase(cityId = cityId, moveUp = false)
        }
    }

    fun onSetAsPrimaryCity(city: CityEntity) {
        viewModelScope.launch(ioDispatcher) {
            setPrimaryCityUseCase(city)
        }
    }

    private companion object {
        const val KEY_DAY_OFFSET = "day_offset"
        const val KEY_IS_EDIT_MODE = "is_edit_mode"
        const val KEY_EXPANDED_CITY_ID = "expanded_city_id"
        const val KEY_SELECTED_CITY_ID = "selected_city_id"
    }
}
