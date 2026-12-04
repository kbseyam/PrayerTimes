package com.kbseyam.prayertimes.feature.prayertimes.domain.repository

import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.Resource
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import java.util.Locale

interface PrayerTimesRepository {
    fun getInitialPrayerSchedule(
        date: LocalDate? = null,
        referenceInstant: Instant = Instant.now(),
    ): DailyPrayerSchedule

    fun getPrayerScheduleFlow(
        date: LocalDate? = null,
        referenceInstant: Instant? = null,
        dayOffset: Long = 0L,
    ): Flow<DailyPrayerSchedule>

    fun observeLocation(): Flow<LocationData>
    suspend fun refreshLocation(): Resource<LocationData>
    suspend fun regeocodeLocation(locale: Locale? = null): LocationData?
    suspend fun togglePrayerNotification(prayerType: PrayerType, enabled: Boolean)
}
