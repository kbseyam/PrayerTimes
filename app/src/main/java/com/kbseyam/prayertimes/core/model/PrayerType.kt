package com.kbseyam.prayertimes.core.model

import androidx.annotation.Keep

@Keep
enum class PrayerType(val order: Int) {
    FAJR(1),
    SUNRISE(2),
    DHUHR(3),
    ASR(4),
    MAGHRIB(5),
    ISHA(6);

    val isActualPrayer: Boolean
        get() = this != SUNRISE
}
