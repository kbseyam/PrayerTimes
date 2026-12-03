package com.kbseyam.prayertimes.core.model

import androidx.annotation.Keep
import com.kbseyam.prayertimes.R

@Keep
enum class DarkThemeConfig(val displayNameResId: Int) {
    SYSTEM(R.string.theme_system),
    LIGHT(R.string.theme_light),
    DARK(R.string.theme_dark)
}
