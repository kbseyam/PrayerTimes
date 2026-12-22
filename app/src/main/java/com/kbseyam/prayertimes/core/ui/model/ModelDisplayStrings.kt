package com.kbseyam.prayertimes.core.ui.model

import androidx.annotation.StringRes
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.LocationError
import com.kbseyam.prayertimes.core.model.PrayerType

@get:StringRes
val PrayerType.nameResId: Int
    get() = when (this) {
        PrayerType.FAJR -> R.string.prayer_fajr
        PrayerType.SUNRISE -> R.string.prayer_sunrise
        PrayerType.DHUHR -> R.string.prayer_dhuhr
        PrayerType.ASR -> R.string.prayer_asr
        PrayerType.MAGHRIB -> R.string.prayer_maghrib
        PrayerType.ISHA -> R.string.prayer_isha
    }

@get:StringRes
val AsrJuristic.displayNameResId: Int
    get() = when (this) {
        AsrJuristic.SHAFI -> R.string.juristic_shafi
        AsrJuristic.HANAFI -> R.string.juristic_hanafi
    }

@get:StringRes
val CalculationMethod.displayNameResId: Int
    get() = when (this) {
        CalculationMethod.MUSLIM_WORLD_LEAGUE -> R.string.calc_method_mwl
        CalculationMethod.EGYPTIAN -> R.string.calc_method_egyptian
        CalculationMethod.KARACHI -> R.string.calc_method_karachi
        CalculationMethod.UMM_AL_QURA -> R.string.calc_method_umm_al_qura
        CalculationMethod.DUBAI -> R.string.calc_method_dubai
        CalculationMethod.MOON_SIGHTING_COMMITTEE -> R.string.calc_method_moonsighting
        CalculationMethod.NORTH_AMERICA -> R.string.calc_method_isna
        CalculationMethod.KUWAIT -> R.string.calc_method_kuwait
        CalculationMethod.QATAR -> R.string.calc_method_qatar
        CalculationMethod.SINGAPORE -> R.string.calc_method_singapore
        CalculationMethod.TEHRAN -> R.string.calc_method_tehran
        CalculationMethod.TURKEY -> R.string.calc_method_turkey
        CalculationMethod.OTHER -> R.string.calc_method_other
    }

@get:StringRes
val DarkThemeConfig.displayNameResId: Int
    get() = when (this) {
        DarkThemeConfig.SYSTEM -> R.string.theme_system
        DarkThemeConfig.LIGHT -> R.string.theme_light
        DarkThemeConfig.DARK -> R.string.theme_dark
    }

@get:StringRes
val DarkThemeConfig.shortNameResId: Int
    get() = when (this) {
        DarkThemeConfig.SYSTEM -> R.string.theme_system_short
        DarkThemeConfig.LIGHT -> R.string.theme_light
        DarkThemeConfig.DARK -> R.string.theme_dark
    }

@get:StringRes
val HighLatitudeRule.displayNameResId: Int
    get() = when (this) {
        HighLatitudeRule.MIDDLE_OF_NIGHT -> R.string.high_latitude_middle_night
        HighLatitudeRule.SEVENTH_OF_NIGHT -> R.string.high_latitude_seventh_night
        HighLatitudeRule.TWILIGHT_ANGLE -> R.string.high_latitude_angle_based
    }

@get:StringRes
val LocationError.messageResId: Int
    get() = when (this) {
        LocationError.PERMISSION_DENIED -> R.string.location_error_permission_denied
        LocationError.UNAVAILABLE -> R.string.location_error_unavailable
        LocationError.FAILED -> R.string.location_error_failed
    }
