package com.kbseyam.prayertimes.core.model

import androidx.annotation.Keep
import com.kbseyam.prayertimes.R

@Keep
enum class AsrJuristic(
    val displayNameResId: Int,
    val descriptionResId: Int
) {
    SHAFI(R.string.juristic_shafi, R.string.juristic_shafi_desc),
    HANAFI(R.string.juristic_hanafi, R.string.juristic_hanafi_desc)
}
