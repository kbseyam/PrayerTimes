package com.kbseyam.prayertimes.core.model

import androidx.compose.runtime.Immutable
import java.time.Instant
import java.time.LocalTime

@Immutable
data class PrayerItem(
    val type: PrayerType,
    val instant: Instant,
    val localTime: LocalTime,
    val isNext: Boolean = false,
    val isCurrent: Boolean = false,
    val isNotificationEnabled: Boolean = true
)
