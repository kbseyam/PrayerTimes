package com.kbseyam.prayertimes.feature.prayertimes.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kbseyam.prayertimes.core.alarm.PrayerAlarmScheduler
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.di.MainDispatcher
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.feature.prayertimes.domain.repository.PrayerTimesRepository
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.CalculateNextPrayerUseCase
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.FetchLocationUseCase
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.GetInitialPrayerScheduleUseCase
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.GetPrayerTimesUseCase
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.TogglePrayerNotificationUseCase
import com.kbseyam.prayertimes.widget.PrayerTimesWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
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
    private val getPrayerTimesUseCase: GetPrayerTimesUseCase,
    getInitialPrayerScheduleUseCase: GetInitialPrayerScheduleUseCase,
    private val calculateNextPrayerUseCase: CalculateNextPrayerUseCase,
    private val fetchLocationUseCase: FetchLocationUseCase,
    private val togglePrayerNotificationUseCase: TogglePrayerNotificationUseCase,
    private val prayerAlarmScheduler: PrayerAlarmScheduler,
    private val prayerTimesRepository: PrayerTimesRepository,
    private val widgetUpdater: PrayerTimesWidgetUpdater,
    private val clock: Clock,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val initialSchedule: DailyPrayerSchedule = getInitialPrayerScheduleUseCase(
        referenceInstant = clock.instant(),
    )

    private val _uiState = MutableStateFlow(
        PrayerTimesUiState(
            schedule = initialSchedule,
            selectedDate = initialSchedule.date,
            cityToday = initialSchedule.date,
        ),
    )
    val uiState: StateFlow<PrayerTimesUiState> = _uiState.asStateFlow()

    private val _currentInstant = MutableStateFlow(clock.instant())
    val currentInstant: StateFlow<Instant> = _currentInstant.asStateFlow()

    val countdownRemaining: StateFlow<Duration> = _uiState
        .map { it.schedule?.timeRemainingToNext ?: Duration.ZERO }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = initialSchedule.timeRemainingToNext ?: Duration.ZERO,
        )

    private data class ScheduleTrigger(
        val dayOffset: Long = 0L,
        val cityTodayMarker: LocalDate,
    )

    private val scheduleTrigger = MutableStateFlow(
        ScheduleTrigger(
            dayOffset = 0L,
            cityTodayMarker = initialSchedule.date,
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
        _uiState.update { it.copy(selectedDate = nextDay) }
        scheduleTrigger.value = ScheduleTrigger(
            dayOffset = newOffset,
            cityTodayMarker = state.cityToday,
        )
    }

    fun onToday() {
        val now = clock.instant()
        val state = _uiState.value
        val cityZoneId = state.schedule?.locationData?.getZoneId() ?: ZoneId.systemDefault()
        val cityToday = now.atZone(cityZoneId).toLocalDate()
        _uiState.update { it.copy(selectedDate = cityToday, cityToday = cityToday) }
        scheduleTrigger.value = ScheduleTrigger(
            dayOffset = 0L,
            cityTodayMarker = cityToday,
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeScheduleUpdates() {
        viewModelScope.launch(ioDispatcher) {
            scheduleTrigger
                .flatMapLatest { trigger ->
                    getPrayerTimesUseCase(dayOffset = trigger.dayOffset)
                }
                .collectLatest { schedule ->
                    val now = clock.instant()
                    val cityToday = now.atZone(schedule.locationData.getZoneId()).toLocalDate()
                    withContext(mainDispatcher) {
                        _uiState.update {
                            it.copy(
                                schedule = schedule,
                                selectedDate = schedule.date,
                                cityToday = cityToday,
                                userErrorMessage = null,
                            )
                        }
                    }
                    if (schedule.date == cityToday) {
                        val tomorrow = cityToday.plusDays(1)
                        val tomorrowSchedule = try {
                            getPrayerTimesUseCase(date = tomorrow, referenceInstant = now).first()
                        } catch (_: Exception) {
                            null
                        }
                        prayerAlarmScheduler.scheduleAlarms(schedule, tomorrowSchedule)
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
            withContext(mainDispatcher) {
                _uiState.update { it.copy(schedule = updatedSchedule) }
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
            prayerTimesRepository.regeocodeLocation(locale)
            widgetUpdater.updateWidget()
        }
    }

    fun onRefreshLocation() {
        viewModelScope.launch(ioDispatcher) {
            withContext(mainDispatcher) {
                _uiState.update { it.copy(isLoadingLocation = true, userErrorMessage = null) }
            }

            val result = fetchLocationUseCase()

            withContext(mainDispatcher) {
                when (result) {
                    is Resource.Success<LocationData> -> {
                        _uiState.update { it.copy(isLoadingLocation = false) }
                        viewModelScope.launch(ioDispatcher) {
                            widgetUpdater.updateWidget()
                        }
                    }
                    is Resource.Error<LocationData> -> {
                        _uiState.update {
                            it.copy(
                                isLoadingLocation = false,
                                userErrorMessage = result.message,
                            )
                        }
                    }
                    is Resource.Loading<LocationData> -> {}
                }
            }
        }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(userErrorMessage = null) }
    }

    fun onTogglePrayerNotification(prayerType: PrayerType, enabled: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            togglePrayerNotificationUseCase(prayerType, enabled)
            _uiState.value.schedule?.let { currentSchedule ->
                val now = clock.instant()
                val cityToday = now.atZone(currentSchedule.locationData.getZoneId()).toLocalDate()
                if (currentSchedule.date == cityToday) {
                    val tomorrow = cityToday.plusDays(1)
                    val tomorrowSchedule = try {
                        getPrayerTimesUseCase(date = tomorrow, referenceInstant = now).first()
                    } catch (_: Exception) {
                        null
                    }
                    prayerAlarmScheduler.scheduleAlarms(currentSchedule, tomorrowSchedule)
                }
            }
        }
    }
}
