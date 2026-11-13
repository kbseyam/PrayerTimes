package com.kbseyam.prayertimes.core.model

import com.kbseyam.prayertimes.R

enum class HighLatitudeRule(val displayNameResId: Int) {
    MIDDLE_OF_NIGHT(R.string.high_latitude_middle_night),
    SEVENTH_OF_NIGHT(R.string.high_latitude_seventh_night),
    TWILIGHT_ANGLE(R.string.high_latitude_angle_based)
}
