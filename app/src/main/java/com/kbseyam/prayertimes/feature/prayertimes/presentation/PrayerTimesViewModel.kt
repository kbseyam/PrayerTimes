package com.kbseyam.prayertimes.feature.prayertimes.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kbseyam.prayertimes.core.alarm.PrayerAlarmSynchronizer
import com.kbseyam.prayertimes.core.data.WidgetRefresher
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.di.MainDispatcher
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PermissionStatus
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.core.ui.model.messageResId
import com.kbseyam.prayertimes.feature.prayertimes.domain.repository.PrayerTimesRepository
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.CalculateNextPrayerUseCase
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.FetchLocationUseCase
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.GetInitialPrayerScheduleUseCase
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.GetPrayerTimesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class PrayerTimesViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val getPrayerTimesUseCase: GetPrayerTimesUseCase,
    getInitialPrayerScheduleUseCase: GetInitialPrayerScheduleUseCase,
    private val calculateNextPrayerUseCase: CalculateNextPrayerUseCase,
    private val fetchLocationUseCase: FetchLocationUseCase,
    private val prayerAlarmSynchronizer: PrayerAlarmSynchronizer,
    private val prayerTimesRepository: PrayerTimesRepository,
    private val widgetUpdater: WidgetRefresher,
    private val clock: Clock,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val initialDayOffset: Long = savedStateHandle[KEY_DAY_OFFSET] ?: 0L
    private val baseInitialSchedule: DailyPrayerSchedule = getInitialPrayerScheduleUseCase(
        referenceInstant = clock.instant(),
    )
    private val initialSchedule: DailyPrayerSchedule = if (initialDayOffset == 0L) {
        baseInitialSchedule
    } else {
        getInitialPrayerScheduleUseCase(
            date = baseInitialSchedule.date.plusDays(initialDayOffset),
            referenceInstant = clock.instant(),
        )
    }

    private val _uiState = MutableStateFlow(
        PrayerTimesUiState(
            schedule = initialSchedule,
            selectedDate = initialSchedule.date,
            cityToday = baseInitialSchedule.date,
        ),
    )
    val uiState: StateFlow<PrayerTimesUiState> = _uiState.asStateFlow()

    private val _currentInstant = MutableStateFlow(clock.instant())
    val currentInstant: StateFlow<Instant> = _currentInstant.asStateFlow()

    val countdownRemaining: StateFlow<Duration> = combine(_uiState, _currentInstant) { state, now ->
        val schedule = state.schedule
        val nextInstant = schedule?.nextPrayer?.instant
        if (schedule == null || nextInstant == null || schedule.date != state.cityToday) {
            Duration.ZERO
        } else {
            val remaining = Duration.between(now, nextInstant)
            if (remaining.isNegative) Duration.ZERO else remaining
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = (initialSchedule.timeRemainingToNext ?: Duration.ZERO).let {
            if (it.isNegative) Duration.ZERO else it
        },
    )

    private data class ScheduleTrigger(
        val dayOffset: Long = 0L,
        val cityTodayMarker: LocalDate,
    )

    private val scheduleTrigger = MutableStateFlow(
        ScheduleTrigger(
            dayOffset = initialDayOffset,
            cityTodayMarker = baseInitialSchedule.date,
        ),
    )

    private var tickerJob: Job? = null
    private var lastProcessedLocale: java.util.Locale? = null

    init {
        observeScheduleUpdates()
    }

    fun onPreviousDay() {
        val state = _uiState.value
        val currentOffset = ChronoUnit.DAYS.between(state.cityToday, state.selectedDate)
        val newOffset = currentOffset - 1L
        val previousDay = state.cityToday.plusDays(newOffset)
        savedStateHandle[KEY_DAY_OFFSET] = newOffset
        _uiState.update { it.copy(selectedDate = previousDay) }
        scheduleTrigger.value = ScheduleTrigger(
            dayOffset = newOffset,
            cityTodayMarker = state.cityToday,
        )
    }

    fun onNextDay() {
        val state = _uiState.value
        val currentOffset = ChronoUnit.DAYS.between(state.cityToday, state.selectedDate)
        val newOffset = currentOffset + 1L
        val nextDay = state.cityToday.plusDays(newOffset)
        savedStateHandle[KEY_DAY_OFFSET] = newOffset
        _uiState.update { it.copy(selectedDate = nextDay) }
        scheduleTrigger.value = ScheduleTrigger(
            dayOffset = newOffset,
            cityTodayMarker = state.cityToday,
        )
    }

    fun onToday() {
        val now = clock.instant()
        _currentInstant.value = now
        val state = _uiState.value
        val cityZoneId = state.schedule?.locationData?.getZoneId() ?: ZoneId.systemDefault()
        val cityToday = now.atZone(cityZoneId).toLocalDate()
        savedStateHandle[KEY_DAY_OFFSET] = 0L
        _uiState.update { it.copy(selectedDate = cityToday, cityToday = cityToday) }
        scheduleTrigger.value = ScheduleTrigger(
            dayOffset = 0L,
            cityTodayMarker = cityToday,
        )
    }

    fun onSelectDate(date: LocalDate) {
        val now = clock.instant()
        _currentInstant.value = now
        val state = _uiState.value
        val cityZoneId = state.schedule?.locationData?.getZoneId() ?: ZoneId.systemDefault()
        val cityToday = now.atZone(cityZoneId).toLocalDate()
        val newOffset = ChronoUnit.DAYS.between(cityToday, date)
        savedStateHandle[KEY_DAY_OFFSET] = newOffset
        _uiState.update { it.copy(selectedDate = date, cityToday = cityToday) }
        scheduleTrigger.value = ScheduleTrigger(
            dayOffset = newOffset,
            cityTodayMarker = cityToday,
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeScheduleUpdates() {
        viewModelScope.launch(ioDispatcher) {
            var lastObservedLocation: LocationData? = null
            scheduleTrigger
                .flatMapLatest { trigger ->
                    getPrayerTimesUseCase(dayOffset = trigger.dayOffset)
                }
                .collectLatest { schedule ->
                    val now = clock.instant()
                    _currentInstant.value = now
                    val cityToday = now.atZone(schedule.locationData.getZoneId()).toLocalDate()
                    val locationChanged = (lastObservedLocation != null) && (lastObservedLocation != schedule.locationData)
                    lastObservedLocation = schedule.locationData
                    withContext(mainDispatcher) {
                        _uiState.update {
                            it.copy(
                                schedule = schedule,
                                selectedDate = schedule.date,
                                cityToday = cityToday,
                                userErrorMessage = null,
                                userErrorResId = null,
                            )
                        }
                    }
                    // Location-change alarm clearing/rescheduling is handled directly by the
                    // repository that updates the city, avoiding a second cancel+schedule pass here.
                    if (!locationChanged && (schedule.date == cityToday)) {
                        prayerAlarmSynchronizer.syncAlarms(clearExisting = false)
                    }
                }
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

    private suspend fun syncForInstant(now: Instant) {
        _currentInstant.value = now
        val state = _uiState.value
        val currentSchedule = state.schedule ?: return
        val newCityToday = now.atZone(currentSchedule.locationData.getZoneId()).toLocalDate()

        if (newCityToday != state.cityToday) {
            val wasViewingToday = (state.selectedDate == state.cityToday)
            val newSelectedDate = if (wasViewingToday) newCityToday else state.selectedDate
            val newOffset = ChronoUnit.DAYS.between(newCityToday, newSelectedDate)
            savedStateHandle[KEY_DAY_OFFSET] = newOffset
            withContext(mainDispatcher) {
                _uiState.update {
                    it.copy(
                        selectedDate = newSelectedDate,
                        cityToday = newCityToday,
                    )
                }
            }
            scheduleTrigger.value = ScheduleTrigger(
                dayOffset = newOffset,
                cityTodayMarker = newCityToday,
            )
        } else if (currentSchedule.date == newCityToday) {
            val updatedSchedule = calculateNextPrayerUseCase(currentSchedule, now)
            val hasPrayerTransition =
                (updatedSchedule.prayers != currentSchedule.prayers) ||
                (updatedSchedule.nextPrayer != currentSchedule.nextPrayer) ||
                (updatedSchedule.currentPrayer != currentSchedule.currentPrayer)
            if (hasPrayerTransition) {
                withContext(mainDispatcher) {
                    _uiState.update { it.copy(schedule = updatedSchedule) }
                }
            }
        }
    }

    fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    fun onLanguageChanged(locale: java.util.Locale) {
        val previous = lastProcessedLocale
        lastProcessedLocale = locale
        if (previous == null || previous == locale) {
            return
        }
        viewModelScope.launch(ioDispatcher) {
            withContext(NonCancellable) {
                prayerTimesRepository.regeocodeLocation(locale)
                runCatching { widgetUpdater.updateWidget() }
            }
        }
    }

    fun onRefreshLocation() {
        viewModelScope.launch(ioDispatcher) {
            withContext(mainDispatcher) {
                _uiState.update { it.copy(isLoadingLocation = true, userErrorMessage = null, userErrorResId = null) }
            }

            val result = fetchLocationUseCase()

            when (result) {
                is Resource.Success<LocationData> -> {
                    withContext(mainDispatcher) {
                        _uiState.update { it.copy(isLoadingLocation = false) }
                    }
                    withContext(NonCancellable) {
                        runCatching { widgetUpdater.updateWidget() }
                    }
                }
                is Resource.Error<LocationData> -> {
                    withContext(mainDispatcher) {
                        _uiState.update {
                            it.copy(
                                isLoadingLocation = false,
                                userErrorMessage = result.message,
                                userErrorResId = result.locationError?.messageResId,
                            )
                        }
                    }
                }
                is Resource.Loading<LocationData> -> {}
            }
        }
    }

    fun onLocationPermissionStatusChanged(status: PermissionStatus) {
        _uiState.update { it.copy(locationPermissionStatus = status) }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(userErrorMessage = null, userErrorResId = null) }
    }

    private companion object {
        const val KEY_DAY_OFFSET = "day_offset"
    }
}
