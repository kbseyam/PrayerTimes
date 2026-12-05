package com.kbseyam.prayertimes.core.model

import androidx.annotation.Keep
import com.kbseyam.prayertimes.R

@Keep
enum class CalculationMethod(
    val displayNameResId: Int
) {
    MUSLIM_WORLD_LEAGUE(R.string.calc_method_mwl),
    EGYPTIAN(R.string.calc_method_egyptian),
    KARACHI(R.string.calc_method_karachi),
    UMM_AL_QURA(R.string.calc_method_umm_al_qura),
    DUBAI(R.string.calc_method_dubai),
    MOON_SIGHTING_COMMITTEE(R.string.calc_method_moonsighting),
    NORTH_AMERICA(R.string.calc_method_isna),
    KUWAIT(R.string.calc_method_kuwait),
    QATAR(R.string.calc_method_qatar),
    SINGAPORE(R.string.calc_method_singapore),
    TEHRAN(R.string.calc_method_tehran),
    TURKEY(R.string.calc_method_turkey),
    OTHER(R.string.calc_method_other)
}
