package com.kbseyam.prayertimes.core.model

import androidx.annotation.Keep
import com.kbseyam.prayertimes.R

@Keep
enum class DarkThemeConfig(
    val displayNameResId: Int,
    val shortNameResId: Int,
) {
    SYSTEM(R.string.theme_system, R.string.theme_system_short),
    LIGHT(R.string.theme_light, R.string.theme_light),
    DARK(R.string.theme_dark, R.string.theme_dark)
}
