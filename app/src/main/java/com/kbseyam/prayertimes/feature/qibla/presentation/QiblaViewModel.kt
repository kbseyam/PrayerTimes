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
import com.kbseyam.prayertimes.feature.qibla.domain.repository.QiblaRepository
import com.kbseyam.prayertimes.feature.qibla.domain.usecase.CalculateQiblaUseCase
import com.kbseyam.prayertimes.feature.qibla.domain.usecase.RefreshQiblaLocationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class QiblaViewModel @Inject constructor(
    qiblaRepository: QiblaRepository,
    private val refreshQiblaLocationUseCase: RefreshQiblaLocationUseCase,
    private val calculateQiblaUseCase: CalculateQiblaUseCase,
    private val compassSensorManager: CompassSensorManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val hasSensor: Boolean = compassSensorManager.hasCompassSensor()
    private val initialCachedLocation: LocationData? = qiblaRepository.getCachedAutoGpsLocation()
    private val initialLocationData: LocationData = initialCachedLocation ?: LocationData.MAKKAH_DEFAULT

    private val _uiState = MutableStateFlow(
        QiblaUiState(
            locationData = initialLocationData,
            qiblaInfo = calculateQiblaUseCase(initialLocationData),
            sensorAccuracy = if (hasSensor) CompassAccuracy.HIGH else CompassAccuracy.UNAVAILABLE,
            hasCompassSensor = hasSensor,
            hasGpsLocation = initialCachedLocation != null,
            hasCheckedLocationPermission = false,
        ),
    )
    val uiState: StateFlow<QiblaUiState> = _uiState.asStateFlow()

    private val _azimuthDegrees = MutableStateFlow(0f)
    val azimuthDegrees: StateFlow<Float> = _azimuthDegrees.asStateFlow()

    private var compassJob: Job? = null
    private var refreshJob: Job? = null
    private var lastPermissionStatus: PermissionStatus? = null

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
        if (refreshJob?.isActive == true) return
        _uiState.update {
            it.copy(
                isLoadingLocation = true,
                userErrorMessage = null,
                userErrorResId = null,
            )
        }
        refreshJob = viewModelScope.launch(ioDispatcher) {

            when (val result = refreshQiblaLocationUseCase()) {
                is Resource.Success<LocationData> -> {
                    val info = calculateQiblaUseCase(result.data)
                    withContext(mainDispatcher) {
                        _uiState.update {
                            it.copy(
                                locationData = result.data,
                                qiblaInfo = info,
                                hasGpsLocation = true,
                                isLoadingLocation = false,
                            )
                        }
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
        val previousStatus = lastPermissionStatus
        lastPermissionStatus = status
        val isGranted = status == PermissionStatus.GRANTED
        val currentState = _uiState.value
        val shouldAutoFetch = isGranted &&
            !currentState.isLoadingLocation &&
            (refreshJob?.isActive != true) &&
            (!currentState.hasGpsLocation || (previousStatus != PermissionStatus.GRANTED))
        _uiState.update { state ->
            state.copy(
                locationPermissionStatus = status,
                hasCheckedLocationPermission = true,
                hasGpsLocation = if (isGranted) state.hasGpsLocation else false,
                isLoadingLocation = if (shouldAutoFetch) true else state.isLoadingLocation,
                userErrorMessage = if (shouldAutoFetch) null else state.userErrorMessage,
                userErrorResId = if (shouldAutoFetch) null else state.userErrorResId,
            )
        }
        if (shouldAutoFetch) {
            onRefreshLocation()
        }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(userErrorMessage = null, userErrorResId = null) }
    }

    override fun onCleared() {
        stopCompass()
        super.onCleared()
    }
}
