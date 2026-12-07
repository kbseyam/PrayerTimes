package com.kbseyam.prayertimes.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.DpSize
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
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
    private val clock: Clock,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private data class SelectionSnapshot(
        val selectedMode: WidgetThemeMode,
        val selectedCityId: Int?,
        val hasLoadedInitialConfig: Boolean,
        val widgetSizes: ImmutableList<DpSize>,
        val isSaving: Boolean,
    )

    private val selectedModeFlow = MutableStateFlow(WidgetThemeMode.SYSTEM)
    private val selectedCityIdFlow = MutableStateFlow<Int?>(null)
    private val hasLoadedInitialConfigFlow = MutableStateFlow(false)
    private val widgetSizesFlow = MutableStateFlow<ImmutableList<DpSize>>(persistentListOf())
    private val isSavingFlow = MutableStateFlow(false)
    private var loadedWidgetId: Int? = null

    private val _events = Channel<WidgetConfigEvent>(Channel.BUFFERED)
    val events: Flow<WidgetConfigEvent> = _events.receiveAsFlow()

    val initialUserPreferences: UserPreferences = dataStoreManager.getInitialUserPreferences()

    private val selectionFlow = combine(
        selectedModeFlow,
        selectedCityIdFlow,
        hasLoadedInitialConfigFlow,
        widgetSizesFlow,
        isSavingFlow,
    ) { mode, cityId, hasLoaded, sizes, isSaving ->
        SelectionSnapshot(
            selectedMode = mode,
            selectedCityId = cityId,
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
                Triple(
                    WidgetThemeState.readThemeMode(prefs),
                    WidgetThemeState.readSelectedCityId(prefs),
                    sizes.toImmutableList(),
                )
            }.onSuccess { (existingMode, existingCityId, sizes) ->
                if (shouldLoadSelection && !hasLoadedInitialConfigFlow.value) {
                    selectedModeFlow.value = existingMode
                    selectedCityIdFlow.value = existingCityId
                    hasLoadedInitialConfigFlow.value = true
                }
                widgetSizesFlow.value = sizes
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

    fun saveConfig(appWidgetId: Int) {
        if (isSavingFlow.value) return
        isSavingFlow.value = true
        val modeToSave = selectedModeFlow.value
        val currentCities = uiState.value.savedCities
        val cityIdToSave = selectedCityIdFlow.value?.takeIf { id ->
            currentCities.any { it.id == id }
        }
        viewModelScope.launch {
            val saved = withContext(ioDispatcher + NonCancellable) {
                runCatching {
                    val manager = GlanceAppWidgetManager(appContext)
                    val glanceId = manager.getGlanceIdBy(appWidgetId)
                    updateAppWidgetState(
                        context = appContext,
                        glanceId = glanceId,
                    ) { prefs ->
                        prefs[WidgetThemeState.THEME_MODE_KEY] = modeToSave.name
                        if (cityIdToSave != null) {
                            prefs[WidgetThemeState.CITY_ID_KEY] = cityIdToSave
                        } else {
                            prefs.remove(WidgetThemeState.CITY_ID_KEY)
                        }
                    }
                    PrayerTimesWidget().update(
                        context = appContext,
                        id = glanceId,
                    )
                    WidgetUpdateWorker.scheduleNextTransitionUpdate(appContext)
                }.isSuccess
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
