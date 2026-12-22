package com.kbseyam.prayertimes.feature.qibla.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.di.MainDispatcher
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PermissionStatus
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.core.ui.model.messageResId
import com.kbseyam.prayertimes.feature.qibla.data.sensor.CompassSensorManager
import com.kbseyam.prayertimes.feature.qibla.domain.model.CompassAccuracy
import com.kbseyam.prayertimes.feature.qibla.domain.usecase.CalculateQiblaUseCase
import com.kbseyam.prayertimes.feature.qibla.domain.usecase.ObserveQiblaLocationUseCase
import com.kbseyam.prayertimes.feature.qibla.domain.usecase.RefreshQiblaLocationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class QiblaViewModel @Inject constructor(
    private val observeQiblaLocationUseCase: ObserveQiblaLocationUseCase,
    private val refreshQiblaLocationUseCase: RefreshQiblaLocationUseCase,
    private val calculateQiblaUseCase: CalculateQiblaUseCase,
    private val compassSensorManager: CompassSensorManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val initialLocation: LocationData = observeQiblaLocationUseCase.getInitial()
    private val initialQiblaInfo = calculateQiblaUseCase(initialLocation)
    private val hasSensor: Boolean = compassSensorManager.hasCompassSensor()

    private val _uiState = MutableStateFlow(
        QiblaUiState(
            locationData = initialLocation,
            qiblaInfo = initialQiblaInfo,
            sensorAccuracy = if (hasSensor) CompassAccuracy.HIGH else CompassAccuracy.UNAVAILABLE,
            hasCompassSensor = hasSensor,
        ),
    )
    val uiState: StateFlow<QiblaUiState> = _uiState.asStateFlow()

    private val _azimuthDegrees = MutableStateFlow(0f)
    val azimuthDegrees: StateFlow<Float> = _azimuthDegrees.asStateFlow()

    private var compassJob: Job? = null

    init {
        observeLocationUpdates()
    }

    private fun observeLocationUpdates() {
        viewModelScope.launch(ioDispatcher) {
            observeQiblaLocationUseCase().collectLatest { location ->
                val info = calculateQiblaUseCase(location)
                withContext(mainDispatcher) {
                    _uiState.update { state ->
                        state.copy(
                            locationData = location,
                            qiblaInfo = info,
                        )
                    }
                }
            }
        }
    }

    fun startCompass() {
        if (!hasSensor || compassJob?.isActive == true) return
        compassJob = viewModelScope.launch(ioDispatcher) {
            compassSensorManager.observeCompass(
                declinationProvider = { _uiState.value.qiblaInfo.declinationDegrees },
            ).collect { reading ->
                _azimuthDegrees.value = reading.trueAzimuthDegrees
                if (_uiState.value.sensorAccuracy != reading.accuracy) {
                    withContext(mainDispatcher) {
                        _uiState.update { state ->
                            state.copy(sensorAccuracy = reading.accuracy)
                        }
                    }
                }
            }
        }
    }

    fun stopCompass() {
        compassJob?.cancel()
        compassJob = null
    }

    fun onRefreshLocation() {
        viewModelScope.launch(ioDispatcher) {
            withContext(mainDispatcher) {
                _uiState.update { it.copy(isLoadingLocation = true, userErrorMessage = null, userErrorResId = null) }
            }

            when (val result = refreshQiblaLocationUseCase()) {
                is Resource.Success<LocationData> -> {
                    withContext(mainDispatcher) {
                        _uiState.update { it.copy(isLoadingLocation = false) }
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
                is Resource.Loading<LocationData> -> Unit
            }
        }
    }

    fun onLocationPermissionStatusChanged(status: PermissionStatus) {
        _uiState.update { it.copy(locationPermissionStatus = status) }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(userErrorMessage = null, userErrorResId = null) }
    }

    override fun onCleared() {
        stopCompass()
        super.onCleared()
    }
}
