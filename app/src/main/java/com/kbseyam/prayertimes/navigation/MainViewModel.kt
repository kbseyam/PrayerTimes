package com.kbseyam.prayertimes.navigation

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kbseyam.prayertimes.core.alarm.PrayerAlarmSynchronizer
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.di.MainDispatcher
import com.kbseyam.prayertimes.core.model.CountryPreset
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.widget.PrayerTimesWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@Immutable
data class PresetPromptUiState(
    val locationData: LocationData,
    val recommendedPreset: CountryPreset,
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val dataStoreManager: DataStoreManager,
    private val prayerAlarmSynchronizer: PrayerAlarmSynchronizer,
    private val widgetUpdater: PrayerTimesWidgetUpdater,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _presetPromptState = MutableStateFlow<PresetPromptUiState?>(null)
    val presetPromptState: StateFlow<PresetPromptUiState?> = _presetPromptState.asStateFlow()

    init {
        observePresetPrompt()
    }

    private fun observePresetPrompt() {
        viewModelScope.launch(ioDispatcher) {
            dataStoreManager.userPreferencesFlow.collectLatest { preferences ->
                val promptState = computePresetPromptState(preferences)
                withContext(mainDispatcher) {
                    _presetPromptState.value = promptState
                }
            }
        }
    }

    fun onApplyRecommendedPreset() {
        val currentPrompt = _presetPromptState.value ?: return
        viewModelScope.launch(ioDispatcher) {
            withContext(NonCancellable) {
                dataStoreManager.updatePreset(
                    method = currentPrompt.recommendedPreset.method,
                    asrJuristic = currentPrompt.recommendedPreset.madhab,
                )
                coroutineScope {
                    launch { runCatching { prayerAlarmSynchronizer.syncAlarms(clearExisting = true) } }
                    launch { runCatching { widgetUpdater.updateWidget() } }
                }
            }
        }
    }

    fun onDismissPresetPrompt() {
        viewModelScope.launch(ioDispatcher) {
            dataStoreManager.dismissPendingPresetPrompt()
        }
    }

    internal companion object {
        fun computePresetPromptState(preferences: UserPreferences): PresetPromptUiState? {
            val pendingCountry = preferences.pendingPresetPromptCountryCode
            if (pendingCountry.isNullOrBlank()) return null

            val recommended = CountryPreset.forCountry(
                countryName = preferences.locationData.countryName,
                countryCode = preferences.userLocation.countryCode.ifBlank { pendingCountry },
            )
            val isMatched = (preferences.calculationConfig.method == recommended.method) &&
                (preferences.calculationConfig.asrJuristic == recommended.madhab)
            return if (!isMatched) {
                PresetPromptUiState(
                    locationData = preferences.locationData,
                    recommendedPreset = recommended,
                )
            } else {
                null
            }
        }
    }
}
