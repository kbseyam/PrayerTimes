package com.kbseyam.prayertimes.feature.settings.presentation

import androidx.compose.runtime.Immutable
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.SavedManualCity

@Immutable
data class SettingsUiState(
    val selectedMethod: CalculationMethod = CalculationMethod.MUSLIM_WORLD_LEAGUE,
    val selectedMadhab: AsrJuristic = AsrJuristic.SHAFI,
    val selectedHighLatitudeRule: HighLatitudeRule = HighLatitudeRule.MIDDLE_OF_NIGHT,
    val hijriOffsetDays: Int = 0,
    val locationData: LocationData = LocationData.MAKKAH_DEFAULT,
    val savedManualCity: SavedManualCity? = null,
    val isCustomLocation: Boolean = false,
    val isFetchingGpsLocation: Boolean = false,
    val darkThemeConfig: DarkThemeConfig = DarkThemeConfig.SYSTEM,
    val isPresetMatched: Boolean = false,
    val isAutoConfiguredMessageShown: Boolean = false,
    val autoConfiguredCountryName: String? = null,
)
