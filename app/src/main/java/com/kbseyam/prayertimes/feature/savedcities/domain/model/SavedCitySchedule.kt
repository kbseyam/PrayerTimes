package com.kbseyam.prayertimes.feature.savedcities.domain.model

import androidx.compose.runtime.Immutable
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.model.CountryPreset
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import java.time.LocalDate

@Immutable
data class SavedCitySchedule(
    val city: CityEntity,
    val schedule: DailyPrayerSchedule,
    val preset: CountryPreset,
    val cityLocalDate: LocalDate,
    val dayDifferenceFromHome: Long,
    val timezoneOffsetDeltaSeconds: Int,
    val isPrimaryCity: Boolean = false,
)
