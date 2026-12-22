package com.kbseyam.prayertimes

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.CitySearchPurpose
import com.kbseyam.prayertimes.core.model.CountryPreset
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PermissionStatus
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.components.FormFactorPreviews
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.feature.citysearch.presentation.CitySearchScreen
import com.kbseyam.prayertimes.feature.citysearch.presentation.CitySearchUiState
import com.kbseyam.prayertimes.feature.prayertimes.presentation.PrayerTimesScreen
import com.kbseyam.prayertimes.feature.prayertimes.presentation.PrayerTimesUiState
import com.kbseyam.prayertimes.feature.qibla.domain.model.CompassAccuracy
import com.kbseyam.prayertimes.feature.qibla.domain.model.QiblaInfo
import com.kbseyam.prayertimes.feature.qibla.presentation.QiblaScreen
import com.kbseyam.prayertimes.feature.qibla.presentation.QiblaUiState
import com.kbseyam.prayertimes.feature.savedcities.domain.model.SavedCitySchedule
import com.kbseyam.prayertimes.feature.savedcities.presentation.SavedCitiesScreen
import com.kbseyam.prayertimes.feature.savedcities.presentation.SavedCitiesUiState
import com.kbseyam.prayertimes.feature.savedcities.presentation.SavedCityDetailScreen
import com.kbseyam.prayertimes.feature.settings.presentation.SettingsScreen
import com.kbseyam.prayertimes.feature.settings.presentation.SettingsUiState
import com.kbseyam.prayertimes.feature.settings.presentation.alarms.AlarmSettingsScreen
import com.kbseyam.prayertimes.feature.settings.presentation.alarms.AlarmSettingsUiState
import com.kbseyam.prayertimes.feature.widgetconfig.presentation.WidgetCityOption
import com.kbseyam.prayertimes.feature.widgetconfig.presentation.WidgetConfigScreen
import com.kbseyam.prayertimes.widget.WidgetThemeMode
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

private val fixedInstant: Instant = Instant.parse("2026-12-06T09:00:00Z")
private val fixedDate: LocalDate = LocalDate.of(2026, 12, 6)

private val makkahLocation = LocationData(
    latitude = 21.4225,
    longitude = 39.8262,
    cityName = "Makkah",
    countryName = "Saudi Arabia",
    timeZoneId = "Asia/Riyadh",
    cityNameAr = "مكة المكرمة",
    countryCode = "SA",
    elevation = 333,
)

private val makkahSchedule = DailyPrayerSchedule(
    date = fixedDate,
    hijrahDate = null,
    locationData = makkahLocation,
    prayers = listOf(
        PrayerItem(PrayerType.FAJR, fixedInstant.minusSeconds(14400), LocalTime.of(5, 0), isCurrent = false, isNext = false),
        PrayerItem(PrayerType.SUNRISE, fixedInstant.minusSeconds(9600), LocalTime.of(6, 20), isCurrent = false, isNext = false),
        PrayerItem(PrayerType.DHUHR, fixedInstant, LocalTime.of(12, 15), isCurrent = true, isNext = false),
        PrayerItem(PrayerType.ASR, fixedInstant.plusSeconds(11700), LocalTime.of(15, 30), isCurrent = false, isNext = true),
        PrayerItem(PrayerType.MAGHRIB, fixedInstant.plusSeconds(21300), LocalTime.of(18, 10), isCurrent = false, isNext = false),
        PrayerItem(PrayerType.ISHA, fixedInstant.plusSeconds(26700), LocalTime.of(19, 40), isCurrent = false, isNext = false),
    ),
    currentPrayer = PrayerItem(PrayerType.DHUHR, fixedInstant, LocalTime.of(12, 15), isCurrent = true, isNext = false),
    nextPrayer = PrayerItem(PrayerType.ASR, fixedInstant.plusSeconds(11700), LocalTime.of(15, 30), isCurrent = false, isNext = true),
    timeRemainingToNext = Duration.ofMinutes(45),
    nextDayFajr = PrayerItem(PrayerType.FAJR, fixedInstant.plusSeconds(72000), LocalTime.of(5, 1), isCurrent = false, isNext = false),
)

private val makkahCityEntity = CityEntity(
    id = 104515,
    nameAr = "مكة المكرمة",
    nameEn = "Makkah",
    searchAliases = "Makkah Mecca",
    country = "SA",
    latitude = 21.42664,
    longitude = 39.82563,
    elevation = 333,
    timezone = "Asia/Riyadh",
    population = 1578722,
)

private val tokyoCityEntity = CityEntity(
    id = 1850147,
    nameAr = "طوكيو",
    nameEn = "Tokyo",
    searchAliases = "Tokyo",
    country = "JP",
    latitude = 35.6895,
    longitude = 139.6917,
    elevation = 40,
    timezone = "Asia/Tokyo",
    population = 8336599,
)

private val cairoCityEntity = CityEntity(
    id = 360630,
    nameAr = "القاهرة",
    nameEn = "Cairo",
    searchAliases = "Cairo",
    country = "EG",
    latitude = 30.06263,
    longitude = 31.24967,
    elevation = 23,
    timezone = "Africa/Cairo",
    population = 7734614,
)

private val sampleSavedCities = persistentListOf(
    SavedCitySchedule(
        city = makkahCityEntity,
        schedule = makkahSchedule,
        preset = CountryPreset(CalculationMethod.UMM_AL_QURA, AsrJuristic.SHAFI),
        cityLocalDate = fixedDate,
        dayDifferenceFromHome = 0L,
        timezoneOffsetDeltaSeconds = 0,
    ),
    SavedCitySchedule(
        city = tokyoCityEntity,
        schedule = makkahSchedule.copy(
            locationData = LocationData(
                latitude = 35.6895,
                longitude = 139.6917,
                cityName = "Tokyo",
                countryName = "Japan",
                timeZoneId = "Asia/Tokyo",
                isCustomLocation = true,
                cityNameAr = "طوكيو",
                countryCode = "JP",
            ),
        ),
        preset = CountryPreset(CalculationMethod.MUSLIM_WORLD_LEAGUE, AsrJuristic.SHAFI),
        cityLocalDate = fixedDate,
        dayDifferenceFromHome = 0L,
        timezoneOffsetDeltaSeconds = 21600,
    ),
)

@PreviewTest
@FormFactorPreviews
@Composable
fun PrayerTimesScreenFormFactorScreenshot() {
    PrayerTimesTheme(dynamicColor = false) {
        PrayerTimesScreen(
            uiState = PrayerTimesUiState(
                schedule = makkahSchedule,
                selectedDate = fixedDate,
                cityToday = fixedDate,
            ),
            onRefreshLocation = {},
            onClearError = {},
            countdownRemaining = MutableStateFlow(Duration.ofMinutes(45)),
            currentInstant = MutableStateFlow(fixedInstant),
        )
    }
}

@PreviewTest
@FormFactorPreviews
@Composable
fun SavedCitiesScreenFormFactorScreenshot() {
    PrayerTimesTheme(dynamicColor = false) {
        SavedCitiesScreen(
            uiState = SavedCitiesUiState(
                cities = sampleSavedCities,
                selectedCityId = makkahCityEntity.id,
                isLoading = false,
            ),
            activeDetailCityId = makkahCityEntity.id,
            currentInstant = MutableStateFlow(fixedInstant),
            onAddCityClick = {},
            onToggleEditMode = {},
            onPreviousDay = {},
            onNextDay = {},
            onToday = {},
            onOpenCityDetail = {},
            onSetAsPrimaryCity = {},
            onRemoveCity = {},
            onMoveCityUp = {},
            onMoveCityDown = {},
        )
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@PreviewTest
@FormFactorPreviews
@Composable
fun SavedCityDetailScreenFormFactorScreenshot() {
    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val directive = remember(windowAdaptiveInfo) {
        calculatePaneScaffoldDirective(windowAdaptiveInfo)
    }
    PrayerTimesTheme(dynamicColor = false) {
        SavedCityDetailScreen(
            citySchedule = sampleSavedCities.first(),
            currentInstant = MutableStateFlow(fixedInstant),
            showBackButton = directive.maxHorizontalPartitions <= 1,
            onSetAsPrimaryCity = {},
            onRemoveCity = {},
            onNavigateBack = {},
        )
    }
}

@PreviewTest
@FormFactorPreviews
@Composable
fun QiblaScreenFormFactorScreenshot() {
    PrayerTimesTheme(dynamicColor = false) {
        QiblaScreen(
            uiState = QiblaUiState(
                locationData = LocationData(
                    latitude = 24.7136,
                    longitude = 46.6753,
                    cityName = "Riyadh",
                    countryName = "Saudi Arabia",
                    timeZoneId = "Asia/Riyadh",
                    cityNameAr = "الرياض",
                    countryCode = "SA",
                    elevation = 612,
                ),
                qiblaInfo = QiblaInfo(
                    bearingDegrees = 244.6,
                    declinationDegrees = 3.4f,
                    isAtKaaba = false,
                ),
                sensorAccuracy = CompassAccuracy.HIGH,
                hasCompassSensor = true,
            ),
            azimuthDegrees = MutableStateFlow(228.0f),
            onRefreshLocation = {},
            onClearError = {},
        )
    }
}

@PreviewTest
@FormFactorPreviews
@Composable
fun SettingsScreenFormFactorScreenshot() {
    PrayerTimesTheme(dynamicColor = false) {
        SettingsScreen(
            uiState = SettingsUiState(
                selectedMethod = CalculationMethod.UMM_AL_QURA,
                selectedMadhab = AsrJuristic.SHAFI,
                selectedHighLatitudeRule = HighLatitudeRule.MIDDLE_OF_NIGHT,
                hijriOffsetDays = 0,
                isCustomLocation = false,
                darkThemeConfig = DarkThemeConfig.SYSTEM,
                locationData = makkahLocation,
                isPresetMatched = true,
            ),
            onSelectCalculationMethod = {},
            onSelectMadhab = {},
            onSelectHighLatitudeRule = {},
            onUpdateHijriOffset = {},
            onToggleLocationMode = {},
            onSelectDarkTheme = {},
            onAutoConfigureForCountry = {},
            onNavigateToAlarmSettings = {},
            onNavigateToCitySearch = {},
        )
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@PreviewTest
@FormFactorPreviews
@Composable
fun AlarmSettingsScreenFormFactorScreenshot() {
    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val directive = remember(windowAdaptiveInfo) {
        calculatePaneScaffoldDirective(windowAdaptiveInfo)
    }
    PrayerTimesTheme(dynamicColor = false) {
        AlarmSettingsScreen(
            uiState = AlarmSettingsUiState(
                isMasterNotificationEnabled = true,
                disabledPrayerNotifications = setOf(PrayerType.SUNRISE),
                notificationPermissionStatus = PermissionStatus.GRANTED,
                isLoading = false,
            ),
            onToggleMasterNotification = {},
            onTogglePrayerNotification = { _, _ -> },
            onNavigateBack = {},
            showBackButton = directive.maxHorizontalPartitions <= 1,
        )
    }
}

@PreviewTest
@FormFactorPreviews
@Composable
fun CitySearchScreenFormFactorScreenshot() {
    PrayerTimesTheme(dynamicColor = false) {
        CitySearchScreen(
            searchQuery = "",
            uiState = CitySearchUiState(
                localCities = persistentListOf(makkahCityEntity),
                cities = persistentListOf(tokyoCityEntity, cairoCityEntity),
                isSearchMode = false,
                savedManualCityId = makkahCityEntity.id,
                isLoading = false,
                purpose = CitySearchPurpose.SELECT_PRIMARY_CITY,
            ),
            onSearchQueryChange = {},
            onClearSearch = {},
            onCityClick = {},
            onNavigateBack = {},
        )
    }
}

@PreviewTest
@FormFactorPreviews
@Composable
fun WidgetConfigScreenFormFactorScreenshot() {
    PrayerTimesTheme(dynamicColor = false) {
        WidgetConfigScreen(
            selectedMode = WidgetThemeMode.SYSTEM,
            primaryLocationName = "Makkah",
            savedCities = persistentListOf(
                WidgetCityOption(id = 1, name = "Madinah", countryName = "Saudi Arabia"),
                WidgetCityOption(id = 2, name = "Tokyo", countryName = "Japan"),
            ),
            selectedCityId = 1,
            widgetSizes = listOf(DpSize(220.dp, 220.dp), DpSize(300.dp, 96.dp)),
            schedule = makkahSchedule,
            onSelectMode = {},
            onSave = {},
            onCancel = {},
        )
    }
}
