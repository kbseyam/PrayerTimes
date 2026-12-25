package com.kbseyam.prayertimes.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.di.MainDispatcher
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.PermissionStatus
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import com.kbseyam.prayertimes.core.ui.model.messageResId
import com.kbseyam.prayertimes.feature.settings.domain.usecase.ApplyCountryPresetUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.GetUserSettingsUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateCalculationMethodUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateDarkThemeUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateHighLatitudeRuleUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateHijriOffsetUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateLocationModeUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateMadhabUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

typealias CountryPreset = com.kbseyam.prayertimes.core.model.CountryPreset

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val getUserSettingsUseCase: GetUserSettingsUseCase,
    private val updateCalculationMethodUseCase: UpdateCalculationMethodUseCase,
    private val updateMadhabUseCase: UpdateMadhabUseCase,
    private val updateHighLatitudeRuleUseCase: UpdateHighLatitudeRuleUseCase,
    private val updateHijriOffsetUseCase: UpdateHijriOffsetUseCase,
    private val updateLocationModeUseCase: UpdateLocationModeUseCase,
    private val updateDarkThemeUseCase: UpdateDarkThemeUseCase,
    private val applyCountryPresetUseCase: ApplyCountryPresetUseCase,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        observeUserPreferences()
    }

    private fun observeUserPreferences() {
        viewModelScope.launch(ioDispatcher) {
            getUserSettingsUseCase().collectLatest { preferences ->
                val recommendedPreset = getPresetForCountry(
                    countryName = preferences.locationData.countryName,
                    countryCode = preferences.userLocation.countryCode,
                )
                val isMatched = (preferences.calculationConfig.method == recommendedPreset.method) &&
                        (preferences.calculationConfig.asrJuristic == recommendedPreset.madhab)
                val showHighLatitudeRule = preferences.locationData.isValidCoordinates &&
                        PrayerCalculator.isHighLatitude(preferences.locationData.latitude)

                withContext(mainDispatcher) {
                    _uiState.update { currentState ->
                        currentState.copy(
                            selectedMethod = preferences.calculationConfig.method,
                            selectedMadhab = preferences.calculationConfig.asrJuristic,
                            selectedHighLatitudeRule = preferences.calculationConfig.highLatitudeRule,
                            showHighLatitudeRule = showHighLatitudeRule,
                            hijriOffsetDays = preferences.calculationConfig.hijriOffsetDays,
                            locationData = preferences.locationData,
                            savedManualCity = preferences.savedManualCity,
                            isCustomLocation = !preferences.userLocation.isAutoGps,
                            darkThemeConfig = preferences.darkThemeConfig,
                            recommendedPreset = recommendedPreset,
                            isPresetMatched = isMatched,
                        )
                    }
                }
            }
        }
    }

    fun onSelectCalculationMethod(method: CalculationMethod) {
        viewModelScope.launch(ioDispatcher) {
            updateCalculationMethodUseCase(method)
        }
    }

    fun onSelectMadhab(madhab: AsrJuristic) {
        viewModelScope.launch(ioDispatcher) {
            updateMadhabUseCase(madhab)
        }
    }

    fun onSelectHighLatitudeRule(rule: HighLatitudeRule) {
        viewModelScope.launch(ioDispatcher) {
            updateHighLatitudeRuleUseCase(rule)
        }
    }

    fun onUpdateHijriOffset(offsetDays: Int) {
        viewModelScope.launch(ioDispatcher) {
            updateHijriOffsetUseCase(offsetDays)
        }
    }

    fun onToggleLocationMode(
        isCustomLocation: Boolean,
        fallbackErrorMessage: String = "",
    ) {
        if (isCustomLocation && _uiState.value.isCustomLocation) {
            return
        }
        viewModelScope.launch(ioDispatcher) {
            withContext(mainDispatcher) {
                _uiState.update {
                    it.copy(
                        isFetchingGpsLocation = !isCustomLocation,
                        locationErrorMessage = null,
                        locationErrorResId = null,
                    )
                }
            }
            try {
                when (val result = updateLocationModeUseCase(isCustomLocation)) {
                    is Resource.Error -> {
                        val errorResId = result.locationError?.messageResId
                        val resolvedError = result.message?.takeIf { it.isNotBlank() }
                            ?: if (errorResId == null) fallbackErrorMessage.takeIf { it.isNotBlank() } else null
                        withContext(mainDispatcher) {
                            _uiState.update {
                                it.copy(
                                    locationErrorMessage = resolvedError,
                                    locationErrorResId = errorResId,
                                )
                            }
                        }
                    }
                    is Resource.Success, is Resource.Loading -> Unit
                }
            } finally {
                if (!isCustomLocation) {
                    withContext(mainDispatcher) {
                        _uiState.update { it.copy(isFetchingGpsLocation = false) }
                    }
                }
            }
        }
    }

    fun onShowLocationError(message: String) {
        _uiState.update {
            it.copy(
                locationErrorMessage = message.takeIf { m -> m.isNotBlank() },
                locationErrorResId = null,
            )
        }
    }

    fun onLocationPermissionStatusChanged(status: PermissionStatus) {
        _uiState.update { it.copy(locationPermissionStatus = status) }
    }

    fun onClearLocationError() {
        _uiState.update { it.copy(locationErrorMessage = null, locationErrorResId = null) }
    }

    fun onSelectDarkTheme(darkThemeConfig: DarkThemeConfig) {
        viewModelScope.launch(ioDispatcher) {
            updateDarkThemeUseCase(darkThemeConfig)
        }
    }

    fun onAutoConfigureForCountry() {
        val locationData = _uiState.value.locationData
        val preset = getPresetForCountry(
            countryName = locationData.countryName,
            countryCode = locationData.countryCode,
        )
        viewModelScope.launch(ioDispatcher) {
            applyCountryPresetUseCase(preset.method, preset.madhab)
        }
    }

    companion object {
        fun getPresetForCountry(
            countryName: String,
            countryCode: String = "",
        ): CountryPreset {
            return CountryPreset.forCountry(
                countryName = countryName,
                countryCode = countryCode,
            )
        }
    }
}
