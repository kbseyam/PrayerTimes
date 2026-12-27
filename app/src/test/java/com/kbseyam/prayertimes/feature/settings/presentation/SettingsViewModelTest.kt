package com.kbseyam.prayertimes.feature.settings.presentation

import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.core.model.SavedManualCity
import com.kbseyam.prayertimes.core.model.UserLocation
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.feature.settings.domain.repository.SettingsRepository
import com.kbseyam.prayertimes.feature.settings.domain.usecase.ApplyCountryPresetUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.GetUserSettingsUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateCalculationMethodUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateDarkThemeUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateHighLatitudeRuleUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateHijriOffsetUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateLocationModeUseCase
import com.kbseyam.prayertimes.feature.settings.domain.usecase.UpdateMadhabUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SettingsViewModelTest {

    private lateinit var fakeRepository: FakeSettingsRepositoryForViewModel
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        fakeRepository = FakeSettingsRepositoryForViewModel()
        val dispatcher = Dispatchers.Unconfined
        viewModel = SettingsViewModel(
            getUserSettingsUseCase = GetUserSettingsUseCase(fakeRepository, dispatcher),
            updateCalculationMethodUseCase = UpdateCalculationMethodUseCase(fakeRepository, dispatcher),
            updateMadhabUseCase = UpdateMadhabUseCase(fakeRepository, dispatcher),
            updateHighLatitudeRuleUseCase = UpdateHighLatitudeRuleUseCase(fakeRepository, dispatcher),
            updateHijriOffsetUseCase = UpdateHijriOffsetUseCase(fakeRepository, dispatcher),
            updateLocationModeUseCase = UpdateLocationModeUseCase(fakeRepository, dispatcher),
            updateDarkThemeUseCase = UpdateDarkThemeUseCase(fakeRepository, dispatcher),
            applyCountryPresetUseCase = ApplyCountryPresetUseCase(fakeRepository, dispatcher),
            ioDispatcher = dispatcher,
            mainDispatcher = dispatcher,
        )
    }

    @Test
    fun initialUiState_withDefaultLocation_usesUmmAlQuraAndShafiAndMatchesPreset() {
        val state = viewModel.uiState.value
        assertEquals(CalculationMethod.UMM_AL_QURA, state.selectedMethod)
        assertEquals(AsrJuristic.SHAFI, state.selectedMadhab)
        assertTrue(state.isPresetMatched)
    }

    @Test
    fun onToggleLocationMode_customWithNoSavedManualCity_switchesToManualWithEmptyCity() {
        assertFalse(viewModel.uiState.value.isCustomLocation)

        viewModel.onToggleLocationMode(true)

        assertTrue(viewModel.uiState.value.isCustomLocation)
        assertNull(viewModel.uiState.value.savedManualCity)
        assertEquals(listOf(true), fakeRepository.locationModeCalls)
    }

    @Test
    fun onToggleLocationMode_customWithSavedManualCity_clearsSavedCityAndKeepsCurrentLocation() {
        val manualCity = SavedManualCity(
            cityId = 108410,
            cityNameAr = "الرياض",
            cityNameEn = "Riyadh",
            countryCode = "SA",
            latitude = 24.68773,
            longitude = 46.72185,
            elevation = 612,
            timeZoneId = "Asia/Riyadh",
        )
        fakeRepository.setSavedManualCity(manualCity)
        val initialCityName = viewModel.uiState.value.locationData.cityName

        viewModel.onToggleLocationMode(true)
        assertTrue(viewModel.uiState.value.isCustomLocation)
        assertNull(viewModel.uiState.value.savedManualCity)
        assertEquals(initialCityName, viewModel.uiState.value.locationData.cityName)

        // Calling manual again while already in manual mode is a no-op
        viewModel.onToggleLocationMode(true)
        assertEquals(listOf(true), fakeRepository.locationModeCalls)

        viewModel.onToggleLocationMode(false)
        assertFalse(viewModel.uiState.value.isCustomLocation)
        assertEquals(listOf(true, false), fakeRepository.locationModeCalls)
    }

    @Test
    fun onToggleLocationMode_gpsFromManualLocation_clearsSavedManualCity() {
        val manualCity = SavedManualCity(
            cityId = 108410,
            cityNameAr = "الرياض",
            cityNameEn = "Riyadh",
            countryCode = "SA",
            latitude = 24.68773,
            longitude = 46.72185,
            elevation = 612,
            timeZoneId = "Asia/Riyadh",
        )
        fakeRepository.setManualLocation(manualCity)
        assertEquals(manualCity, viewModel.uiState.value.savedManualCity)

        viewModel.onToggleLocationMode(false)

        assertFalse(viewModel.uiState.value.isCustomLocation)
        assertNull(viewModel.uiState.value.savedManualCity)
    }

    @Test
    fun getPresetForCountry_resolvesIsoCountryCodesAccurately() {
        val saPreset = SettingsViewModel.getPresetForCountry("", "SA")
        assertEquals(CalculationMethod.UMM_AL_QURA, saPreset.method)
        assertEquals(AsrJuristic.SHAFI, saPreset.madhab)

        val pkPreset = SettingsViewModel.getPresetForCountry("", "PK")
        assertEquals(CalculationMethod.KARACHI, pkPreset.method)
        assertEquals(AsrJuristic.HANAFI, pkPreset.madhab)
    }

    @Test
    fun locationChangeToDifferentCountry_keepsMethodAndMadhabAndMarksPresetUnmatchedUntilApplied() {
        val manualCity = SavedManualCity(
            cityId = 1174872,
            cityNameAr = "كراتشي",
            cityNameEn = "Karachi",
            countryCode = "PK",
            latitude = 24.8607,
            longitude = 67.0011,
            elevation = 8,
            timeZoneId = "Asia/Karachi",
        )
        fakeRepository.setManualLocation(manualCity)

        val stateAfterLocationChange = viewModel.uiState.value
        assertEquals(CalculationMethod.UMM_AL_QURA, stateAfterLocationChange.selectedMethod)
        assertEquals(AsrJuristic.SHAFI, stateAfterLocationChange.selectedMadhab)
        assertFalse(stateAfterLocationChange.isPresetMatched)

        viewModel.onAutoConfigureForCountry()

        val stateAfterApply = viewModel.uiState.value
        assertEquals(CalculationMethod.KARACHI, stateAfterApply.selectedMethod)
        assertEquals(AsrJuristic.HANAFI, stateAfterApply.selectedMadhab)
        assertTrue(stateAfterApply.isPresetMatched)
    }

    @Test
    fun onToggleLocationMode_gpsFailureSetsLocationErrorMessageAndClearDismissesIt() {
        fakeRepository.nextLocationModeResult = Resource.Error(message = "GPS unavailable")

        viewModel.onToggleLocationMode(
            isCustomLocation = false,
            fallbackErrorMessage = "Fallback error",
        )

        assertEquals("GPS unavailable", viewModel.uiState.value.locationErrorMessage)
        assertFalse(viewModel.uiState.value.isFetchingGpsLocation)

        viewModel.onClearLocationError()
        assertNull(viewModel.uiState.value.locationErrorMessage)
    }

    @Test
    fun onToggleLocationMode_gpsFailureWithBlankMessageUsesFallbackErrorMessage() {
        fakeRepository.nextLocationModeResult = Resource.Error(message = "")

        viewModel.onToggleLocationMode(
            isCustomLocation = false,
            fallbackErrorMessage = "Failed to get location",
        )

        assertEquals("Failed to get location", viewModel.uiState.value.locationErrorMessage)
    }

    @Test
    fun onShowLocationError_displaysMessageUntilClearedOrSwitched() {
        viewModel.onShowLocationError("Location permission denied")
        assertEquals("Location permission denied", viewModel.uiState.value.locationErrorMessage)

        val manualCity = SavedManualCity(
            cityId = 108410,
            cityNameAr = "الرياض",
            cityNameEn = "Riyadh",
            countryCode = "SA",
            latitude = 24.68773,
            longitude = 46.72185,
            elevation = 612,
            timeZoneId = "Asia/Riyadh",
        )
        fakeRepository.setSavedManualCity(manualCity)
        viewModel.onToggleLocationMode(true)

        assertNull(viewModel.uiState.value.locationErrorMessage)
    }

    @Test
    fun showHighLatitudeRule_hiddenForDefaultAndLowLatitude_visibleForNorthAndSouthHighLatitude_preservesRule() {
        // Default Makkah location (21.4225 N) keeps the option hidden
        assertFalse(viewModel.uiState.value.showHighLatitudeRule)

        // Northern high latitude (Stockholm, 59.3293 N) shows the option
        val stockholm = SavedManualCity(
            cityId = 2673730,
            cityNameAr = "ستوكهولم",
            cityNameEn = "Stockholm",
            countryCode = "SE",
            latitude = 59.3293,
            longitude = 18.0686,
            elevation = 28,
            timeZoneId = "Europe/Stockholm",
        )
        fakeRepository.setManualLocation(stockholm)
        assertTrue(viewModel.uiState.value.showHighLatitudeRule)

        // User selects a non-default high-latitude rule
        viewModel.onSelectHighLatitudeRule(HighLatitudeRule.TWILIGHT_ANGLE)
        assertEquals(HighLatitudeRule.TWILIGHT_ANGLE, viewModel.uiState.value.selectedHighLatitudeRule)

        // Southern high latitude (Ushuaia, -54.8019 S) also shows the option
        val ushuaia = SavedManualCity(
            cityId = 3833367,
            cityNameAr = "أوشوايا",
            cityNameEn = "Ushuaia",
            countryCode = "AR",
            latitude = -54.8019,
            longitude = -68.3030,
            elevation = 31,
            timeZoneId = "America/Argentina/Ushuaia",
        )
        fakeRepository.setManualLocation(ushuaia)
        assertTrue(viewModel.uiState.value.showHighLatitudeRule)
        assertEquals(HighLatitudeRule.TWILIGHT_ANGLE, viewModel.uiState.value.selectedHighLatitudeRule)

        // Returning to a low-latitude city hides the option without wiping the saved preference
        val riyadh = SavedManualCity(
            cityId = 108410,
            cityNameAr = "الرياض",
            cityNameEn = "Riyadh",
            countryCode = "SA",
            latitude = 24.68773,
            longitude = 46.72185,
            elevation = 612,
            timeZoneId = "Asia/Riyadh",
        )
        fakeRepository.setManualLocation(riyadh)
        assertFalse(viewModel.uiState.value.showHighLatitudeRule)
        assertEquals(HighLatitudeRule.TWILIGHT_ANGLE, viewModel.uiState.value.selectedHighLatitudeRule)
    }

    @Test
    fun showHighLatitudeRule_respectsExactThresholdAndRejectsInvalidCoordinates() {
        val belowThreshold = SavedManualCity(
            cityId = 1,
            cityNameAr = null,
            cityNameEn = "South of 48",
            countryCode = "FR",
            latitude = 47.99,
            longitude = 2.0,
            elevation = 0,
            timeZoneId = "Europe/Paris",
        )
        fakeRepository.setManualLocation(belowThreshold)
        assertFalse(viewModel.uiState.value.showHighLatitudeRule)

        val atThreshold = belowThreshold.copy(cityNameEn = "At 48", latitude = 48.0)
        fakeRepository.setManualLocation(atThreshold)
        assertTrue(viewModel.uiState.value.showHighLatitudeRule)

        val invalidLongitude = atThreshold.copy(cityNameEn = "Invalid", longitude = 181.0)
        fakeRepository.setManualLocation(invalidLongitude)
        assertFalse(viewModel.uiState.value.showHighLatitudeRule)
    }
}

private class FakeSettingsRepositoryForViewModel : SettingsRepository {
    private val prefsFlow = MutableStateFlow(UserPreferences())
    val locationModeCalls = mutableListOf<Boolean>()
    var nextLocationModeResult: Resource<Unit> = Resource.Success(Unit)

    fun setSavedManualCity(city: SavedManualCity) {
        prefsFlow.update { it.copy(savedManualCity = city) }
    }

    fun setManualLocation(city: SavedManualCity) {
        val location = city.toUserLocation(isAutoGps = false)
        prefsFlow.update {
            it.copy(
                savedManualCity = city,
                userLocation = location,
                locationData = location.toLocationData(),
            )
        }
    }

    override fun getUserPreferences(): Flow<UserPreferences> = prefsFlow

    override suspend fun updateLocationMode(isCustomLocation: Boolean): Resource<Unit> {
        locationModeCalls += isCustomLocation
        if (!isCustomLocation && nextLocationModeResult is Resource.Error) {
            return nextLocationModeResult
        }
        prefsFlow.update { current ->
            if (isCustomLocation) {
                val updatedLocation = current.userLocation.copy(isAutoGps = false)
                current.copy(
                    savedManualCity = null,
                    userLocation = updatedLocation,
                    locationData = updatedLocation.toLocationData(),
                )
            } else {
                val updatedLocation = UserLocation.MAKKAH_DEFAULT.copy(isAutoGps = true)
                current.copy(
                    savedManualCity = null,
                    userLocation = updatedLocation,
                    locationData = updatedLocation.toLocationData(),
                )
            }
        }
        return Resource.Success(Unit)
    }

    override suspend fun updateCalculationMethod(method: CalculationMethod) {}
    override suspend fun updateMadhab(madhab: AsrJuristic) {}
    override suspend fun updateHighLatitudeRule(rule: HighLatitudeRule) {
        prefsFlow.update { current ->
            current.copy(
                calculationConfig = current.calculationConfig.copy(highLatitudeRule = rule),
            )
        }
    }
    override suspend fun updateHijriOffset(offsetDays: Int) {}
    override suspend fun updateDarkTheme(darkThemeConfig: DarkThemeConfig) {}
    override suspend fun updatePreset(method: CalculationMethod, madhab: AsrJuristic) {
        prefsFlow.update { current ->
            current.copy(
                calculationConfig = current.calculationConfig.copy(
                    method = method,
                    asrJuristic = madhab,
                ),
            )
        }
    }
    override suspend fun updateAllNotifications(enabled: Boolean) {}
    override suspend fun updatePrayerNotification(prayerType: PrayerType, enabled: Boolean) {}
    override suspend fun updateJumuahNotification(enabled: Boolean) {}
}
