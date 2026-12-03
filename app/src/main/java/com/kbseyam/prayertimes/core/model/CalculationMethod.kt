package com.kbseyam.prayertimes.core.model

import androidx.annotation.Keep
import com.kbseyam.prayertimes.R

@Keep
enum class CalculationMethod(
    val displayNameResId: Int,
    val descriptionResId: Int
) {
    MUSLIM_WORLD_LEAGUE(R.string.calc_method_mwl, R.string.calc_method_mwl_desc),
    EGYPTIAN(R.string.calc_method_egyptian, R.string.calc_method_egyptian_desc),
    KARACHI(R.string.calc_method_karachi, R.string.calc_method_karachi_desc),
    UMM_AL_QURA(R.string.calc_method_umm_al_qura, R.string.calc_method_umm_al_qura_desc),
    DUBAI(R.string.calc_method_dubai, R.string.calc_method_dubai_desc),
    MOON_SIGHTING_COMMITTEE(R.string.calc_method_moonsighting, R.string.calc_method_moonsighting_desc),
    NORTH_AMERICA(R.string.calc_method_isna, R.string.calc_method_isna_desc),
    KUWAIT(R.string.calc_method_kuwait, R.string.calc_method_kuwait_desc),
    QATAR(R.string.calc_method_qatar, R.string.calc_method_qatar_desc),
    SINGAPORE(R.string.calc_method_singapore, R.string.calc_method_singapore_desc),
    TEHRAN(R.string.calc_method_tehran, R.string.calc_method_tehran_desc),
    TURKEY(R.string.calc_method_turkey, R.string.calc_method_turkey_desc),
    OTHER(R.string.calc_method_other, R.string.calc_method_other_desc)
}
