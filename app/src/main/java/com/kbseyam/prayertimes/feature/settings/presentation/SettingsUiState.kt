package com.kbseyam.prayertimes.feature.settings.presentation

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.CountryPreset
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PermissionStatus
import com.kbseyam.prayertimes.core.model.SavedManualCity

@Immutable
data class SettingsUiState(
    val selectedMethod: CalculationMethod = CalculationMethod.UMM_AL_QURA,
    val selectedMadhab: AsrJuristic = AsrJuristic.SHAFI,
    val selectedHighLatitudeRule: HighLatitudeRule = HighLatitudeRule.MIDDLE_OF_NIGHT,
    val showHighLatitudeRule: Boolean = false,
    val hijriOffsetDays: Int = 0,
    val locationData: LocationData = LocationData.MAKKAH_DEFAULT,
    val savedManualCity: SavedManualCity? = null,
    val isCustomLocation: Boolean = false,
    val isFetchingGpsLocation: Boolean = false,
    val locationPermissionStatus: PermissionStatus = PermissionStatus.DENIED,
    val locationErrorMessage: String? = null,
    @StringRes val locationErrorResId: Int? = null,
    val darkThemeConfig: DarkThemeConfig = DarkThemeConfig.SYSTEM,
    val recommendedPreset: CountryPreset = CountryPreset(CalculationMethod.UMM_AL_QURA, AsrJuristic.SHAFI),
    val isPresetMatched: Boolean = true,
)
