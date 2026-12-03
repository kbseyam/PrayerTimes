package com.kbseyam.prayertimes.core.model

import androidx.annotation.Keep
import com.kbseyam.prayertimes.R

@Keep
enum class PrayerType(val nameResId: Int, val order: Int) {
    FAJR(R.string.prayer_fajr, 1),
    SUNRISE(R.string.prayer_sunrise, 2),
    DHUHR(R.string.prayer_dhuhr, 3),
    ASR(R.string.prayer_asr, 4),
    MAGHRIB(R.string.prayer_maghrib, 5),
    ISHA(R.string.prayer_isha, 6);

    val isActualPrayer: Boolean
        get() = this != SUNRISE
}
