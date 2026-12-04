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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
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
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val initialSchedule: DailyPrayerSchedule = getInitialPrayerScheduleUseCase()

    private val _uiState = MutableStateFlow(PrayerTimesUiState(schedule = initialSchedule))
    val uiState: StateFlow<PrayerTimesUiState> = _uiState.asStateFlow()

    val countdownRemaining: StateFlow<Duration> = _uiState
        .map { it.schedule?.timeRemainingToNext ?: Duration.ZERO }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = initialSchedule.timeRemainingToNext ?: Duration.ZERO,
        )

    private var tickerJob: Job? = null
    private var lastProcessedLocale: java.util.Locale? = null

    init {
        val initialDate = _uiState.value.selectedDate
        observePrayerSchedule(initialDate)
    }

    fun onPreviousDay() {
        val previousDay = _uiState.value.selectedDate.minusDays(1)
        _uiState.update { it.copy(selectedDate = previousDay) }
        observePrayerSchedule(previousDay)
    }

    fun onNextDay() {
        val nextDay = _uiState.value.selectedDate.plusDays(1)
        _uiState.update { it.copy(selectedDate = nextDay) }
        observePrayerSchedule(nextDay)
    }

    fun onToday() {
        val today = LocalDate.now()
        _uiState.update { it.copy(selectedDate = today) }
        observePrayerSchedule(today)
    }

    private fun observePrayerSchedule(date: LocalDate) {
        viewModelScope.launch(ioDispatcher) {
            getPrayerTimesUseCase(date).collectLatest { schedule ->
                withContext(mainDispatcher) {
                    _uiState.update {
                        it.copy(
                            schedule = schedule,
                            userErrorMessage = null,
                        )
                    }
                }
                if (schedule.date == LocalDate.now()) {
                    val tomorrow = LocalDate.now().plusDays(1)
                    val tomorrowSchedule = try {
                        getPrayerTimesUseCase(tomorrow).first()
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
            while (true) {
                delay(1000.milliseconds)
                val currentSchedule = _uiState.value.schedule
                val selectedDate = _uiState.value.selectedDate
                val today = LocalDate.now()

                if (currentSchedule != null && currentSchedule.date == today) {
                    val updatedSchedule = calculateNextPrayerUseCase(currentSchedule, Instant.now())
                    withContext(mainDispatcher) {
                        _uiState.update { it.copy(schedule = updatedSchedule) }
                    }
                } else if (selectedDate != today && currentSchedule != null && currentSchedule.date == selectedDate.minusDays(1)) {
                    withContext(mainDispatcher) {
                        _uiState.update { it.copy(selectedDate = today) }
                    }
                    observePrayerSchedule(today)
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
                if (currentSchedule.date == LocalDate.now()) {
                    val tomorrow = LocalDate.now().plusDays(1)
                    val tomorrowSchedule = try {
                        getPrayerTimesUseCase(tomorrow).first()
                    } catch (_: Exception) {
                        null
                    }
                    prayerAlarmScheduler.scheduleAlarms(currentSchedule, tomorrowSchedule)
                }
            }
        }
    }
}
