package com.kbseyam.prayertimes.core.model

import androidx.annotation.Keep
import com.kbseyam.prayertimes.R

@Keep
enum class AsrJuristic(
    val displayNameResId: Int
) {
    SHAFI(R.string.juristic_shafi),
    HANAFI(R.string.juristic_hanafi)
}
