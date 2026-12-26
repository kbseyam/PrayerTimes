package com.kbseyam.prayertimes.feature.monthlytimes.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.data.repository.SavedCitiesRepository
import com.kbseyam.prayertimes.core.di.DefaultDispatcher
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.CountryPreset
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.HijriYearMonth
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyCalendarBounds
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyCalendarMode
import com.kbseyam.prayertimes.feature.monthlytimes.domain.usecase.CalculateMonthlyPrayerTimesUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.DateTimeException
import java.time.LocalDate
import java.time.YearMonth
import java.time.chrono.HijrahChronology
import java.util.Locale

@HiltViewModel(assistedFactory = MonthlyPrayerTimesViewModel.Factory::class)
class MonthlyPrayerTimesViewModel @AssistedInject constructor(
    @Assisted val cityId: Int?,
    @Assisted val initialDateIso: String?,
    private val savedStateHandle: SavedStateHandle,
    private val savedCitiesRepository: SavedCitiesRepository,
    private val calculateMonthlyPrayerTimesUseCase: CalculateMonthlyPrayerTimesUseCase,
    private val clock: Clock,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(
            cityId: Int?,
            initialDateIso: String?,
        ): MonthlyPrayerTimesViewModel
    }

    private data class ResolvedTarget(
        val locationData: LocationData,
        val config: CalculationConfig,
    )

    private data class MonthSelection(
        val calendarMode: MonthlyCalendarMode,
        val gregorianMonth: YearMonth,
        val hijriMonth: HijriYearMonth?,
    )

    private val parsedInitialDate: LocalDate? = initialDateIso?.let {
        runCatching { LocalDate.parse(it) }.getOrNull()
    }

    private val savedCalendarMode: MonthlyCalendarMode =
        savedStateHandle.get<String>(KEY_CALENDAR_MODE)
            ?.let { runCatching { MonthlyCalendarMode.valueOf(it) }.getOrNull() }
            ?: MonthlyCalendarMode.GREGORIAN

    private val savedGregorianMonth: YearMonth? =
        savedStateHandle.get<String>(KEY_GREGORIAN_MONTH)
            ?.let { runCatching { YearMonth.parse(it) }.getOrNull() }

    private val savedHijriMonth: HijriYearMonth? = run {
        val year = savedStateHandle.get<Int>(KEY_HIJRI_YEAR)
        val month = savedStateHandle.get<Int>(KEY_HIJRI_MONTH)
        if ((year != null) && (month != null)) HijriYearMonth(year, month) else null
    }

    private val selectionFlow = MutableStateFlow(
        MonthSelection(
            calendarMode = savedCalendarMode,
            gregorianMonth = savedGregorianMonth
                ?: parsedInitialDate?.let { YearMonth.from(it) }
                ?: YearMonth.now(clock),
            hijriMonth = savedHijriMonth,
        ),
    )

    private val retryTrigger = MutableStateFlow(0)
    private var hasInitializedMonthForTarget = (savedGregorianMonth != null) || (savedHijriMonth != null)
    private var lastScrollToTodayRequestId = 0

    private val _uiState = MutableStateFlow<MonthlyPrayerTimesUiState>(MonthlyPrayerTimesUiState.Loading)
    val uiState: StateFlow<MonthlyPrayerTimesUiState> = _uiState.asStateFlow()

    init {
        observeMonthlyTable()
    }

    private fun observeMonthlyTable() {
        viewModelScope.launch(ioDispatcher) {
            combine(
                savedCitiesRepository.observeUserPreferences(),
                selectionFlow,
                retryTrigger,
            ) { prefs, selection, _ ->
                prefs to selection
            }.collect { [prefs, selection] ->
                try {
                    val target = resolveTarget(prefs)
                    if (target == null) {
                        _uiState.value = MonthlyPrayerTimesUiState.Error(
                            messageResId = R.string.monthly_times_error_city_not_found,
                            canRetry = false,
                        )
                        return@collect
                    }

                    val now = clock.instant()
                    val cityToday = now.atZone(target.locationData.getZoneId()).toLocalDate()
                    if (!hasInitializedMonthForTarget) {
                        hasInitializedMonthForTarget = true
                        val anchorDate = parsedInitialDate ?: cityToday
                        val initSelection = MonthSelection(
                            calendarMode = selection.calendarMode,
                            gregorianMonth = YearMonth.from(anchorDate),
                            hijriMonth = calculateMonthlyPrayerTimesUseCase.hijriMonthForDate(
                                date = anchorDate,
                                hijriOffsetDays = target.config.hijriOffsetDays,
                            ),
                        )
                        persistSelection(initSelection)
                        selectionFlow.value = initSelection
                        return@collect
                    }

                    val table = withContext(defaultDispatcher) {
                        when (selection.calendarMode) {
                            MonthlyCalendarMode.GREGORIAN -> {
                                calculateMonthlyPrayerTimesUseCase.forGregorianMonth(
                                    yearMonth = selection.gregorianMonth,
                                    locationData = target.locationData,
                                    config = target.config,
                                    referenceInstant = now,
                                )
                            }
                            MonthlyCalendarMode.HIJRI -> {
                                val hijriMonth = selection.hijriMonth
                                    ?: calculateMonthlyPrayerTimesUseCase.hijriMonthForDate(
                                        date = parsedInitialDate ?: cityToday,
                                        hijriOffsetDays = target.config.hijriOffsetDays,
                                    )
                                calculateMonthlyPrayerTimesUseCase.forHijriMonth(
                                    hijriMonth = hijriMonth,
                                    locationData = target.locationData,
                                    config = target.config,
                                    referenceInstant = now,
                                )
                            }
                        }
                    }

                    _uiState.value = MonthlyPrayerTimesUiState.Content(
                        table = table,
                        scrollToTodayRequestId = lastScrollToTodayRequestId,
                    )
                } catch (_: DateTimeException) {
                    _uiState.value = MonthlyPrayerTimesUiState.Error(
                        messageResId = R.string.monthly_times_error_load,
                        canRetry = true,
                    )
                } catch (_: Exception) {
                    _uiState.value = MonthlyPrayerTimesUiState.Error(
                        messageResId = R.string.monthly_times_error_load,
                        canRetry = true,
                    )
                }
            }
        }
    }

    private suspend fun resolveTarget(prefs: UserPreferences): ResolvedTarget? {
        if (cityId == null) {
            return ResolvedTarget(
                locationData = prefs.locationData,
                config = prefs.calculationConfig,
            )
        }
        val city = savedCitiesRepository.getCityById(cityId) ?: return null
        val englishCountryName = city.getLocalizedCountryName(Locale.ENGLISH)
        val preset = CountryPreset.forCountry(
            countryName = englishCountryName,
            countryCode = city.country,
        )
        return ResolvedTarget(
            locationData = LocationData(
                latitude = city.latitude,
                longitude = city.longitude,
                cityName = city.nameEn,
                countryName = englishCountryName,
                timeZoneId = city.timezone,
                isCustomLocation = true,
                cityNameAr = city.nameAr,
                countryCode = city.country,
                elevation = city.elevation,
            ),
            config = CalculationConfig(
                method = preset.method,
                asrJuristic = preset.madhab,
                highLatitudeRule = prefs.calculationConfig.highLatitudeRule,
                hijriOffsetDays = prefs.calculationConfig.hijriOffsetDays,
            ),
        )
    }

    fun onCalendarModeSelected(mode: MonthlyCalendarMode) {
        val current = selectionFlow.value
        if (current.calendarMode == mode) return

        val content = _uiState.value as? MonthlyPrayerTimesUiState.Content
        val updated = if (content != null) {
            MonthSelection(
                calendarMode = mode,
                gregorianMonth = content.table.gregorianMonth,
                hijriMonth = content.table.hijriMonth,
            )
        } else {
            current.copy(calendarMode = mode)
        }
        persistSelection(updated)
        selectionFlow.value = updated
    }

    fun onPreviousMonth() {
        shiftMonth(-1L)
    }

    fun onNextMonth() {
        shiftMonth(1L)
    }

    fun onGregorianMonthSelected(yearMonth: YearMonth) {
        val current = selectionFlow.value
        if ((current.calendarMode == MonthlyCalendarMode.GREGORIAN) && (current.gregorianMonth == yearMonth)) {
            return
        }
        val updated = current.copy(
            calendarMode = MonthlyCalendarMode.GREGORIAN,
            gregorianMonth = yearMonth,
        )
        persistSelection(updated)
        selectionFlow.value = updated
    }

    fun onHijriMonthSelected(hijriMonth: HijriYearMonth) {
        val isValid = runCatching {
            HijrahChronology.INSTANCE.date(hijriMonth.year, hijriMonth.month, 1)
        }.isSuccess
        if (!isValid) return

        val current = selectionFlow.value
        if ((current.calendarMode == MonthlyCalendarMode.HIJRI) && (current.hijriMonth == hijriMonth)) {
            return
        }
        val updated = current.copy(
            calendarMode = MonthlyCalendarMode.HIJRI,
            hijriMonth = hijriMonth,
        )
        persistSelection(updated)
        selectionFlow.value = updated
    }

    fun onCurrentMonth() {
        val content = _uiState.value as? MonthlyPrayerTimesUiState.Content
        val cityToday = content?.table?.cityToday ?: LocalDate.now(clock)
        val hijriOffset = content?.table?.calculationConfig?.hijriOffsetDays ?: 0
        val mode = selectionFlow.value.calendarMode
        lastScrollToTodayRequestId++
        if (content != null && content.table.containsToday) {
            _uiState.value = content.copy(scrollToTodayRequestId = lastScrollToTodayRequestId)
            return
        }
        val updated = MonthSelection(
            calendarMode = mode,
            gregorianMonth = YearMonth.from(cityToday),
            hijriMonth = calculateMonthlyPrayerTimesUseCase.hijriMonthForDate(
                date = cityToday,
                hijriOffsetDays = hijriOffset,
            ),
        )
        persistSelection(updated)
        selectionFlow.value = updated
    }

    fun onRetry() {
        hasInitializedMonthForTarget = false
        retryTrigger.value++
    }

    private fun shiftMonth(delta: Long) {
        val current = selectionFlow.value
        val content = _uiState.value as? MonthlyPrayerTimesUiState.Content
        val updated = when (current.calendarMode) {
            MonthlyCalendarMode.GREGORIAN -> {
                val target = current.gregorianMonth.plusMonths(delta)
                if (target < MonthlyCalendarBounds.minGregorianMonth ||
                    target > MonthlyCalendarBounds.maxGregorianMonth
                ) {
                    return
                }
                current.copy(gregorianMonth = target)
            }
            MonthlyCalendarMode.HIJRI -> {
                val baseHijri = content?.table?.hijriMonth ?: current.hijriMonth ?: return
                val shifted = runCatching {
                    calculateMonthlyPrayerTimesUseCase.stepHijriMonth(baseHijri, delta)
                }.getOrNull() ?: return
                if (shifted < MonthlyCalendarBounds.minHijriMonth() ||
                    shifted > MonthlyCalendarBounds.maxHijriMonth()
                ) {
                    return
                }
                current.copy(hijriMonth = shifted)
            }
        }
        persistSelection(updated)
        selectionFlow.value = updated
    }

    private fun persistSelection(selection: MonthSelection) {
        savedStateHandle[KEY_CALENDAR_MODE] = selection.calendarMode.name
        savedStateHandle[KEY_GREGORIAN_MONTH] = selection.gregorianMonth.toString()
        selection.hijriMonth?.let {
            savedStateHandle[KEY_HIJRI_YEAR] = it.year
            savedStateHandle[KEY_HIJRI_MONTH] = it.month
        }
    }

    private companion object {
        const val KEY_CALENDAR_MODE = "monthly_calendar_mode"
        const val KEY_GREGORIAN_MONTH = "monthly_gregorian_month"
        const val KEY_HIJRI_YEAR = "monthly_hijri_year"
        const val KEY_HIJRI_MONTH = "monthly_hijri_month"
    }
}
