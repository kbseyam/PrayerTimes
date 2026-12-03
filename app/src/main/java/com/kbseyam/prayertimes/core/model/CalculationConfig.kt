package com.kbseyam.prayertimes.core.model

import androidx.compose.runtime.Immutable

@Immutable
data class CalculationConfig(
    val method: CalculationMethod = CalculationMethod.MUSLIM_WORLD_LEAGUE,
    val asrJuristic: AsrJuristic = AsrJuristic.SHAFI,
    val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.MIDDLE_OF_NIGHT,
    val hijriOffsetDays: Int = 0,
    val fajrAdjustmentMinutes: Int = 0,
    val sunriseAdjustmentMinutes: Int = 0,
    val dhuhrAdjustmentMinutes: Int = 0,
    val asrAdjustmentMinutes: Int = 0,
    val maghribAdjustmentMinutes: Int = 0,
    val ishaAdjustmentMinutes: Int = 0
)
