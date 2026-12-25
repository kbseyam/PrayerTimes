package com.kbseyam.prayertimes.feature.widgetconfig.presentation

import android.appwidget.AppWidgetManager
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.DpSize
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kbseyam.prayertimes.core.data.repository.SavedCitiesRepository
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import com.kbseyam.prayertimes.widget.PrayerTimesWidgetUpdater
import com.kbseyam.prayertimes.widget.WidgetThemeMode
import com.kbseyam.prayertimes.widget.calculateWidgetSchedule
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Clock
import javax.inject.Inject

@Immutable
data class WidgetConfigUiState(
    val selectedMode: WidgetThemeMode = WidgetThemeMode.SYSTEM,
    val selectedCityId: Int? = null,
    val showCityName: Boolean = false,
    val showRefreshButton: Boolean = false,
    val hasLoadedInitialConfig: Boolean = false,
    val widgetSizes: ImmutableList<DpSize> = persistentListOf(),
    val isSaving: Boolean = false,
    val isSaveEnabled: Boolean = true,
    val userPreferences: UserPreferences,
    val savedCities: ImmutableList<CityEntity> = persistentListOf(),
    val previewSchedule: DailyPrayerSchedule? = null,
)

sealed interface WidgetConfigEvent {
    data class SaveSucceeded(val appWidgetId: Int) : WidgetConfigEvent
    data object SaveFailed : WidgetConfigEvent
}

@HiltViewModel
class WidgetConfigViewModel @Inject constructor(
    dataStoreManager: DataStoreManager,
    savedCitiesRepository: SavedCitiesRepository,
    private val prayerCalculator: PrayerCalculator,
    private val widgetUpdater: PrayerTimesWidgetUpdater,
    private val clock: Clock,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private data class DisplayOptions(
        val showCityName: Boolean = false,
        val showRefreshButton: Boolean = false,
    )

    private data class ConfigValues(
        val mode: WidgetThemeMode,
        val cityId: Int?,
        val showCityName: Boolean,
        val showRefreshButton: Boolean,
    )

    private data class SelectionSnapshot(
        val selectedMode: WidgetThemeMode,
        val selectedCityId: Int?,
        val displayOptions: DisplayOptions,
        val hasLoadedInitialConfig: Boolean,
        val widgetSizes: ImmutableList<DpSize>,
        val isSaving: Boolean,
        val initialSavedConfig: ConfigValues?,
    )

    private val selectedModeFlow = MutableStateFlow(WidgetThemeMode.SYSTEM)
    private val selectedCityIdFlow = MutableStateFlow<Int?>(null)
    private val displayOptionsFlow = MutableStateFlow(DisplayOptions())
    private val hasLoadedInitialConfigFlow = MutableStateFlow(false)
    private val widgetSizesFlow = MutableStateFlow<ImmutableList<DpSize>>(persistentListOf())
    private val isSavingFlow = MutableStateFlow(false)
    private val initialSavedConfigFlow = MutableStateFlow<ConfigValues?>(null)
    private var loadedWidgetId: Int? = null

    private val _events = Channel<WidgetConfigEvent>(Channel.BUFFERED)
    val events: Flow<WidgetConfigEvent> = _events.receiveAsFlow()

    val initialUserPreferences: UserPreferences = dataStoreManager.getInitialUserPreferences()

    private val selectionFlow = combine(
        combine(selectedModeFlow, selectedCityIdFlow, displayOptionsFlow) { mode, cityId, display ->
            Triple(mode, cityId, display)
        },
        combine(hasLoadedInitialConfigFlow, widgetSizesFlow, isSavingFlow) { hasLoaded, sizes, isSaving ->
            Triple(hasLoaded, sizes, isSaving)
        },
        initialSavedConfigFlow,
    ) { (mode, cityId, display), (hasLoaded, sizes, isSaving), initialSavedConfig ->
        SelectionSnapshot(
            selectedMode = mode,
            selectedCityId = cityId,
            displayOptions = display,
            hasLoadedInitialConfig = hasLoaded,
            widgetSizes = sizes,
            isSaving = isSaving,
            initialSavedConfig = initialSavedConfig,
        )
    }

    val uiState: StateFlow<WidgetConfigUiState> = combine(
        selectionFlow,
        dataStoreManager.userPreferencesFlow,
        savedCitiesRepository.observeSavedCities(),
    ) { selection, userPreferences, savedCities ->
        val schedule = calculateWidgetSchedule(
            prayerCalculator = prayerCalculator,
            userPreferences = userPreferences,
            savedCities = savedCities,
            selectedCityId = selection.selectedCityId,
            referenceInstant = clock.instant(),
        )
        val normalizedSelectedCityId = selection.selectedCityId?.takeIf { id ->
            savedCities.any { it.id == id }
        }
        val currentConfig = ConfigValues(
            mode = selection.selectedMode,
            cityId = normalizedSelectedCityId,
            showCityName = selection.displayOptions.showCityName,
            showRefreshButton = selection.displayOptions.showRefreshButton,
        )
        val initialSaved = selection.initialSavedConfig
        val isSaveEnabled = (initialSaved == null) || (currentConfig != initialSaved)
        WidgetConfigUiState(
            selectedMode = selection.selectedMode,
            selectedCityId = selection.selectedCityId,
            showCityName = selection.displayOptions.showCityName,
            showRefreshButton = selection.displayOptions.showRefreshButton,
            hasLoadedInitialConfig = selection.hasLoadedInitialConfig,
            widgetSizes = selection.widgetSizes,
            isSaving = selection.isSaving,
            isSaveEnabled = isSaveEnabled,
            userPreferences = userPreferences,
            savedCities = savedCities.toImmutableList(),
            previewSchedule = schedule,
        )
    }
        .flowOn(ioDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = WidgetConfigUiState(userPreferences = initialUserPreferences),
        )

    fun loadInitialConfig(appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val shouldLoadSelection = (loadedWidgetId != appWidgetId) && !hasLoadedInitialConfigFlow.value
        loadedWidgetId = appWidgetId
        viewModelScope.launch(ioDispatcher) {
            val loaded = widgetUpdater.loadWidgetConfig(appWidgetId) ?: return@launch
            if (shouldLoadSelection && !hasLoadedInitialConfigFlow.value) {
                selectedModeFlow.value = loaded.mode
                selectedCityIdFlow.value = loaded.cityId
                displayOptionsFlow.value = DisplayOptions(
                    showCityName = loaded.showCityName,
                    showRefreshButton = loaded.showRefreshButton,
                )
                initialSavedConfigFlow.value = if (loaded.isConfigured) {
                    ConfigValues(
                        mode = loaded.mode,
                        cityId = loaded.cityId,
                        showCityName = loaded.showCityName,
                        showRefreshButton = loaded.showRefreshButton,
                    )
                } else {
                    null
                }
                hasLoadedInitialConfigFlow.value = true
            }
            widgetSizesFlow.value = loaded.sizes.toImmutableList()
        }
    }

    fun onSelectMode(mode: WidgetThemeMode) {
        if (isSavingFlow.value) return
        selectedModeFlow.value = mode
        hasLoadedInitialConfigFlow.value = true
    }

    fun onSelectCity(cityId: Int?) {
        if (isSavingFlow.value) return
        selectedCityIdFlow.value = cityId
        hasLoadedInitialConfigFlow.value = true
    }

    fun onToggleShowCityName(show: Boolean) {
        if (isSavingFlow.value) return
        displayOptionsFlow.value = displayOptionsFlow.value.copy(showCityName = show)
        hasLoadedInitialConfigFlow.value = true
    }

    fun onToggleShowRefreshButton(show: Boolean) {
        if (isSavingFlow.value) return
        displayOptionsFlow.value = displayOptionsFlow.value.copy(showRefreshButton = show)
        hasLoadedInitialConfigFlow.value = true
    }

    fun saveConfig(appWidgetId: Int) {
        if (isSavingFlow.value) return
        val modeToSave = selectedModeFlow.value
        val displayToSave = displayOptionsFlow.value
        val currentCities = uiState.value.savedCities
        val cityIdToSave = selectedCityIdFlow.value?.takeIf { id ->
            currentCities.any { it.id == id }
        }
        val currentConfig = ConfigValues(
            mode = modeToSave,
            cityId = cityIdToSave,
            showCityName = displayToSave.showCityName,
            showRefreshButton = displayToSave.showRefreshButton,
        )
        val initialSaved = initialSavedConfigFlow.value
        if ((initialSaved != null) && (currentConfig == initialSaved)) return
        isSavingFlow.value = true
        viewModelScope.launch {
            val saved = withContext(ioDispatcher + NonCancellable) {
                widgetUpdater.updateWidgetConfig(
                    appWidgetId = appWidgetId,
                    mode = modeToSave,
                    cityId = cityIdToSave,
                    showCityName = displayToSave.showCityName,
                    showRefreshButton = displayToSave.showRefreshButton,
                ).isSuccess
            }

            if (saved) {
                _events.send(WidgetConfigEvent.SaveSucceeded(appWidgetId))
            } else {
                isSavingFlow.value = false
                _events.send(WidgetConfigEvent.SaveFailed)
            }
        }
    }
}
