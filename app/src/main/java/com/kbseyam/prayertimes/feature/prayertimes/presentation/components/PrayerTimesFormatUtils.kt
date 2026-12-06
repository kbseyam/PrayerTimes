package com.kbseyam.prayertimes.feature.prayertimes.presentation.components

import androidx.compose.ui.graphics.vector.ImageVector
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.prayer.getPrayerDisplayNameResId as coreGetPrayerDisplayNameResId
import com.kbseyam.prayertimes.core.ui.prayer.getPrayerIcon as coreGetPrayerIcon
import com.kbseyam.prayertimes.core.ui.prayer.resolveCityLocalDate as coreResolveCityLocalDate
import com.kbseyam.prayertimes.core.ui.prayer.resolveCityLocalTime as coreResolveCityLocalTime
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

fun getPrayerIcon(type: PrayerType): ImageVector = coreGetPrayerIcon(type)

fun getPrayerDisplayNameResId(type: PrayerType, date: LocalDate): Int =
    coreGetPrayerDisplayNameResId(type, date)

fun resolveCityLocalDate(
    instant: Instant,
    timeZoneId: String,
    fallbackZoneId: ZoneId = ZoneId.systemDefault(),
): LocalDate = coreResolveCityLocalDate(instant, timeZoneId, fallbackZoneId)

fun resolveCityLocalTime(
    instant: Instant,
    timeZoneId: String,
    fallbackZoneId: ZoneId = ZoneId.systemDefault(),
): LocalTime = coreResolveCityLocalTime(instant, timeZoneId, fallbackZoneId)

