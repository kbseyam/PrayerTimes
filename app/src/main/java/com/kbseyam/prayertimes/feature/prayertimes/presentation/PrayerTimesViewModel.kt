package com.kbseyam.prayertimes.feature.prayertimes.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.di.MainDispatcher
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.CalculateNextPrayerUseCase
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.FetchLocationUseCase
import com.kbseyam.prayertimes.feature.prayertimes.domain.usecase.GetPrayerTimesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class PrayerTimesViewModel @Inject constructor(
    private val getPrayerTimesUseCase: GetPrayerTimesUseCase,
    private val calculateNextPrayerUseCase: CalculateNextPrayerUseCase,
    private val fetchLocationUseCase: FetchLocationUseCase,
    private val dataStoreManager: DataStoreManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrayerTimesUiState())
    val uiState: StateFlow<PrayerTimesUiState> = _uiState.asStateFlow()

    private var tickerJob: Job? = null
    private var observeJob: Job? = null

    init {
        observePreferencesAndSchedule()
        startTicker()
    }

    private fun observePreferencesAndSchedule() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch(ioDispatcher) {
            dataStoreManager.userPreferencesFlow.collectLatest { preferences ->
                val currentDate = LocalDate.now()
                val currentInstant = Instant.now()

                getPrayerTimesUseCase(currentDate, currentInstant).collectLatest { dailySchedule ->
                    withContext(mainDispatcher) {
                        _uiState.update { currentState ->
                            currentState.copy(
                                schedule = dailySchedule,
                                use24HourFormat = preferences.use24HourFormat,
                            )
                        }
                    }
                }
            }
        }
    }

    fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = viewModelScope.launch(ioDispatcher) {
            while (true) {
                delay(1000.milliseconds)
                val currentSchedule = _uiState.value.schedule ?: continue
                val updatedSchedule = calculateNextPrayerUseCase(currentSchedule, Instant.now())
                withContext(mainDispatcher) {
                    _uiState.update { currentState ->
                        currentState.copy(schedule = updatedSchedule)
                    }
                }
            }
        }
    }

    fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    fun onRefreshLocation() {
        viewModelScope.launch(ioDispatcher) {
            withContext(mainDispatcher) {
                _uiState.update { it.copy(isLoadingLocation = true, userErrorMessage = null) }
            }

            val result = fetchLocationUseCase()

            withContext(mainDispatcher) {
                when (result) {
                    is Resource.Success -> {
                        _uiState.update { it.copy(isLoadingLocation = false) }
                    }
                    is Resource.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoadingLocation = false,
                                userErrorMessage = result.message,
                            )
                        }
                    }
                    is Resource.Loading -> {
                        _uiState.update { it.copy(isLoadingLocation = true) }
                    }
                }
            }
        }
    }

    fun onTogglePrayerNotification(prayerType: PrayerType) {
        val schedule = _uiState.value.schedule ?: return
        val item = schedule.prayers.firstOrNull { it.type == prayerType } ?: return
        val newStatus = !item.isNotificationEnabled

        viewModelScope.launch(ioDispatcher) {
            dataStoreManager.updatePrayerNotification(prayerType, newStatus)
        }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(userErrorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        stopTicker()
    }
}
