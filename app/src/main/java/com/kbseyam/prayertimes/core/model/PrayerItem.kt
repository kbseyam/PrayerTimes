package com.kbseyam.prayertimes.core.model

import java.time.Instant
import java.time.LocalTime

data class PrayerItem(
    val type: PrayerType,
    val instant: Instant,
    val localTime: LocalTime,
    val isNext: Boolean = false,
    val isCurrent: Boolean = false,
    val isNotificationEnabled: Boolean = true
)
