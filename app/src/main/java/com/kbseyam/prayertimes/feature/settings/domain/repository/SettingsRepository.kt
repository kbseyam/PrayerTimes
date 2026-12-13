package com.kbseyam.prayertimes.feature.settings.domain.repository

import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun getUserPreferences(): Flow<UserPreferences>
    suspend fun updateCalculationMethod(method: CalculationMethod)
    suspend fun updateMadhab(madhab: AsrJuristic)
    suspend fun updateHighLatitudeRule(rule: HighLatitudeRule)
    suspend fun updateHijriOffset(offsetDays: Int)
    suspend fun updateLocationMode(isCustomLocation: Boolean): Resource<Unit>
    suspend fun updateDarkTheme(darkThemeConfig: DarkThemeConfig)
    suspend fun updatePreset(method: CalculationMethod, madhab: AsrJuristic)
    suspend fun updateAllNotifications(enabled: Boolean)
    suspend fun updatePrayerNotification(prayerType: PrayerType, enabled: Boolean)
    suspend fun updateJumuahNotification(enabled: Boolean)
}
