package com.kbseyam.prayertimes.feature.prayertimes.domain.usecase

import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

class GetPrayerTimesUseCase @Inject constructor(
    private val prayerCalculator: PrayerCalculator,
    private val dataStoreManager: DataStoreManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    operator fun invoke(
        date: LocalDate = LocalDate.now(),
        referenceInstant: Instant = Instant.now(),
    ): Flow<DailyPrayerSchedule> {
        return dataStoreManager.userPreferencesFlow
            .map { preferences ->
                prayerCalculator.calculateSchedule(
                    date = date,
                    userPreferences = preferences,
                    referenceInstant = referenceInstant,
                )
            }
            .flowOn(ioDispatcher)
    }
}
