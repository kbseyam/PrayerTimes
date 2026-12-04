package com.kbseyam.prayertimes.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.di.MainDispatcher
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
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
import java.util.Locale
import javax.inject.Inject

data class CountryPreset(
    val method: CalculationMethod,
    val madhab: AsrJuristic,
)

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

                withContext(mainDispatcher) {
                    _uiState.update { currentState ->
                        currentState.copy(
                            selectedMethod = preferences.calculationConfig.method,
                            selectedMadhab = preferences.calculationConfig.asrJuristic,
                            selectedHighLatitudeRule = preferences.calculationConfig.highLatitudeRule,
                            hijriOffsetDays = preferences.calculationConfig.hijriOffsetDays,
                            locationData = preferences.locationData,
                            savedManualCity = preferences.savedManualCity,
                            isCustomLocation = !preferences.userLocation.isAutoGps,
                            darkThemeConfig = preferences.darkThemeConfig,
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

    fun onToggleLocationMode(isCustomLocation: Boolean) {
        if (isCustomLocation && _uiState.value.savedManualCity == null) {
            return
        }
        viewModelScope.launch(ioDispatcher) {
            if (!isCustomLocation) {
                withContext(mainDispatcher) {
                    _uiState.update { it.copy(isFetchingGpsLocation = true) }
                }
            }
            try {
                updateLocationModeUseCase(isCustomLocation)
            } finally {
                if (!isCustomLocation) {
                    withContext(mainDispatcher) {
                        _uiState.update { it.copy(isFetchingGpsLocation = false) }
                    }
                }
            }
        }
    }

    fun onSelectDarkTheme(darkThemeConfig: DarkThemeConfig) {
        viewModelScope.launch(ioDispatcher) {
            updateDarkThemeUseCase(darkThemeConfig)
        }
    }

    fun onAutoConfigureForCountry() {
        val locationData = _uiState.value.locationData
        val countryName = locationData.countryName
        val preset = getPresetForCountry(
            countryName = countryName,
            countryCode = locationData.countryCode,
        )
        viewModelScope.launch(ioDispatcher) {
            applyCountryPresetUseCase(preset.method, preset.madhab)
            withContext(mainDispatcher) {
                _uiState.update {
                    it.copy(
                        isAutoConfiguredMessageShown = true,
                        autoConfiguredCountryName = countryName,
                    )
                }
            }
        }
    }

    fun clearAutoConfiguredMessage() {
        _uiState.update {
            it.copy(
                isAutoConfiguredMessageShown = false,
                autoConfiguredCountryName = null,
            )
        }
    }

    companion object {
        fun getPresetForCountry(
            countryName: String,
            countryCode: String = "",
        ): CountryPreset {
            val code = countryCode.uppercase(Locale.ROOT)
            when (code) {
                "SA" -> return CountryPreset(CalculationMethod.UMM_AL_QURA, AsrJuristic.SHAFI)
                "EG" -> return CountryPreset(CalculationMethod.EGYPTIAN, AsrJuristic.SHAFI)
                "PK", "IN", "BD" -> return CountryPreset(CalculationMethod.KARACHI, AsrJuristic.HANAFI)
                "AE" -> return CountryPreset(CalculationMethod.DUBAI, AsrJuristic.SHAFI)
                "TR" -> return CountryPreset(CalculationMethod.TURKEY, AsrJuristic.HANAFI)
                "SG" -> return CountryPreset(CalculationMethod.SINGAPORE, AsrJuristic.SHAFI)
                "US", "CA" -> return CountryPreset(CalculationMethod.NORTH_AMERICA, AsrJuristic.SHAFI)
                "KW" -> return CountryPreset(CalculationMethod.KUWAIT, AsrJuristic.SHAFI)
                "QA" -> return CountryPreset(CalculationMethod.QATAR, AsrJuristic.SHAFI)
                "IR" -> return CountryPreset(CalculationMethod.TEHRAN, AsrJuristic.SHAFI)
            }

            val normalized = countryName.lowercase(Locale.ROOT)
            return when {
                normalized.contains("saudi") || normalized.contains("makkah") || normalized.contains("ksa") ||
                        normalized.contains("السعودية") || normalized.contains("مكة") ->
                    CountryPreset(CalculationMethod.UMM_AL_QURA, AsrJuristic.SHAFI)

                normalized.contains("egypt") || normalized.contains("مصر") ->
                    CountryPreset(CalculationMethod.EGYPTIAN, AsrJuristic.SHAFI)

                normalized.contains("pakistan") || normalized.contains("پاکستان") || normalized.contains("باكستان") ||
                        normalized.contains("india") || normalized.contains("الهند") ||
                        normalized.contains("bangladesh") || normalized.contains("بنغلاديش") ->
                    CountryPreset(CalculationMethod.KARACHI, AsrJuristic.HANAFI)

                normalized.contains("emirates") || normalized.contains("uae") || normalized.contains("dubai") ||
                        normalized.contains("الإمارات") || normalized.contains("دبي") ->
                    CountryPreset(CalculationMethod.DUBAI, AsrJuristic.SHAFI)

                normalized.contains("turkey") || normalized.contains("türkiye") || normalized.contains("تركيا") ->
                    CountryPreset(CalculationMethod.TURKEY, AsrJuristic.HANAFI)

                normalized.contains("singapore") || normalized.contains("سنغافورة") ->
                    CountryPreset(CalculationMethod.SINGAPORE, AsrJuristic.SHAFI)

                normalized.contains("united states") || normalized.contains("usa") || normalized.contains("canada") ||
                        normalized.contains("أمريكا") || normalized.contains("كندا") || normalized.contains("الولايات المتحدة") ->
                    CountryPreset(CalculationMethod.NORTH_AMERICA, AsrJuristic.SHAFI)

                normalized.contains("kuwait") || normalized.contains("الكويت") ->
                    CountryPreset(CalculationMethod.KUWAIT, AsrJuristic.SHAFI)

                normalized.contains("qatar") || normalized.contains("قطر") ->
                    CountryPreset(CalculationMethod.QATAR, AsrJuristic.SHAFI)

                normalized.contains("iran") || normalized.contains("ایران") || normalized.contains("إيران") ->
                    CountryPreset(CalculationMethod.TEHRAN, AsrJuristic.SHAFI)

                else ->
                    CountryPreset(CalculationMethod.MUSLIM_WORLD_LEAGUE, AsrJuristic.SHAFI)
            }
        }
    }
}
