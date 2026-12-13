package com.kbseyam.prayertimes.feature.settings.domain.usecase

import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.Resource
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmSettingsUseCasesTest {

    private class FakeSettingsRepository : SettingsRepository {
        var masterNotificationEnabled: Boolean = true
        var jumuahNotificationEnabled: Boolean = true
        val disabledPrayers = mutableSetOf<PrayerType>()

        override fun getUserPreferences(): Flow<UserPreferences> {
            return MutableStateFlow(
                UserPreferences(
                    isNotificationEnabled = masterNotificationEnabled,
                    disabledPrayerNotifications = disabledPrayers,
                    isJumuahNotificationEnabled = jumuahNotificationEnabled,
                )
            )
        }

        override suspend fun updateAllNotifications(enabled: Boolean) {
            masterNotificationEnabled = enabled
        }

        override suspend fun updatePrayerNotification(prayerType: PrayerType, enabled: Boolean) {
            if (enabled) {
                disabledPrayers.remove(prayerType)
            } else {
                disabledPrayers.add(prayerType)
            }
        }

        override suspend fun updateJumuahNotification(enabled: Boolean) {
            jumuahNotificationEnabled = enabled
        }

        override suspend fun updateCalculationMethod(method: CalculationMethod) {}
        override suspend fun updateMadhab(madhab: AsrJuristic) {}
        override suspend fun updateHighLatitudeRule(rule: HighLatitudeRule) {}
        override suspend fun updateHijriOffset(offsetDays: Int) {}
        override suspend fun updateLocationMode(isCustomLocation: Boolean): Resource<Unit> = Resource.Success(Unit)
        override suspend fun updateDarkTheme(darkThemeConfig: DarkThemeConfig) {}
        override suspend fun updatePreset(method: CalculationMethod, madhab: AsrJuristic) {}
    }

    private val fakeRepository = FakeSettingsRepository()
    private val testDispatcher = Dispatchers.Unconfined

    @Test
    fun updateAllNotifications_updatesMasterSetting() = runBlocking {
        val useCase = UpdateAllNotificationsUseCase(fakeRepository, testDispatcher)

        useCase(false)
        assertFalse(fakeRepository.masterNotificationEnabled)

        useCase(true)
        assertTrue(fakeRepository.masterNotificationEnabled)
    }

    @Test
    fun updatePrayerNotification_enablesAndDisablesIndividualPrayers() = runBlocking {
        val useCase = UpdatePrayerNotificationUseCase(fakeRepository, testDispatcher)

        useCase(PrayerType.FAJR, false)
        assertTrue(fakeRepository.disabledPrayers.contains(PrayerType.FAJR))

        useCase(PrayerType.FAJR, true)
        assertFalse(fakeRepository.disabledPrayers.contains(PrayerType.FAJR))
    }

    @Test
    fun updateJumuahNotification_updatesJumuahIndependentlyFromDhuhr() = runBlocking {
        val useCase = UpdateJumuahNotificationUseCase(fakeRepository, testDispatcher)

        useCase(false)
        assertFalse(fakeRepository.jumuahNotificationEnabled)
        assertFalse(fakeRepository.disabledPrayers.contains(PrayerType.DHUHR))

        useCase(true)
        assertTrue(fakeRepository.jumuahNotificationEnabled)
    }
}
