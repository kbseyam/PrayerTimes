package com.kbseyam.prayertimes.feature.widgetconfig.presentation

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.DpSize
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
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
import com.kbseyam.prayertimes.widget.WidgetThemeState
import com.kbseyam.prayertimes.widget.calculateWidgetSchedule
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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
    @ApplicationContext private val appContext: Context,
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

    private data class SelectionSnapshot(
        val selectedMode: WidgetThemeMode,
        val selectedCityId: Int?,
        val displayOptions: DisplayOptions,
        val hasLoadedInitialConfig: Boolean,
        val widgetSizes: ImmutableList<DpSize>,
        val isSaving: Boolean,
    )

    private data class LoadedWidgetConfig(
        val mode: WidgetThemeMode,
        val cityId: Int?,
        val displayOptions: DisplayOptions,
        val sizes: ImmutableList<DpSize>,
    )

    private val selectedModeFlow = MutableStateFlow(WidgetThemeMode.SYSTEM)
    private val selectedCityIdFlow = MutableStateFlow<Int?>(null)
    private val displayOptionsFlow = MutableStateFlow(DisplayOptions())
    private val hasLoadedInitialConfigFlow = MutableStateFlow(false)
    private val widgetSizesFlow = MutableStateFlow<ImmutableList<DpSize>>(persistentListOf())
    private val isSavingFlow = MutableStateFlow(false)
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
    ) { (mode, cityId, display), (hasLoaded, sizes, isSaving) ->
        SelectionSnapshot(
            selectedMode = mode,
            selectedCityId = cityId,
            displayOptions = display,
            hasLoadedInitialConfig = hasLoaded,
            widgetSizes = sizes,
            isSaving = isSaving,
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
        WidgetConfigUiState(
            selectedMode = selection.selectedMode,
            selectedCityId = selection.selectedCityId,
            showCityName = selection.displayOptions.showCityName,
            showRefreshButton = selection.displayOptions.showRefreshButton,
            hasLoadedInitialConfig = selection.hasLoadedInitialConfig,
            widgetSizes = selection.widgetSizes,
            isSaving = selection.isSaving,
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
            runCatching {
                val manager = GlanceAppWidgetManager(appContext)
                val glanceId = manager.getGlanceIdBy(appWidgetId)
                val prefs: Preferences = getAppWidgetState(
                    context = appContext,
                    definition = PreferencesGlanceStateDefinition,
                    glanceId = glanceId,
                )
                val sizes = manager.getAppWidgetSizes(glanceId)
                LoadedWidgetConfig(
                    mode = WidgetThemeState.readThemeMode(prefs),
                    cityId = WidgetThemeState.readSelectedCityId(prefs),
                    displayOptions = DisplayOptions(
                        showCityName = WidgetThemeState.readShowCityName(prefs),
                        showRefreshButton = WidgetThemeState.readShowRefreshButton(prefs),
                    ),
                    sizes = sizes.toImmutableList(),
                )
            }.onSuccess { loaded ->
                if (shouldLoadSelection && !hasLoadedInitialConfigFlow.value) {
                    selectedModeFlow.value = loaded.mode
                    selectedCityIdFlow.value = loaded.cityId
                    displayOptionsFlow.value = loaded.displayOptions
                    hasLoadedInitialConfigFlow.value = true
                }
                widgetSizesFlow.value = loaded.sizes
            }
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
        isSavingFlow.value = true
        val modeToSave = selectedModeFlow.value
        val displayToSave = displayOptionsFlow.value
        val currentCities = uiState.value.savedCities
        val cityIdToSave = selectedCityIdFlow.value?.takeIf { id ->
            currentCities.any { it.id == id }
        }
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
