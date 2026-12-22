package com.kbseyam.prayertimes.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily

val Typography = Typography(fontFamily = FontFamily.Default)

fun TextStyle.withTabularFigures(): TextStyle {
    val features = fontFeatureSettings
    return when {
        features.isNullOrBlank() -> copy(fontFeatureSettings = "tnum")
        features == "tnum" -> this
        features.split(',').any { it.trim() == "tnum" } -> this
        else -> copy(fontFeatureSettings = "$features, tnum")
    }
}
