package com.kbseyam.prayertimes.core.ui.model

import android.content.Context
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.UserLocation
import com.kbseyam.prayertimes.core.model.getCachedDisplayCountry
import java.util.Locale

fun LocationData.getLocalizedCityName(context: Context): String {
    val locale = context.resources.configuration.locales[0]
    val isArabic = locale.language.equals("ar", ignoreCase = true)
    val resolved = if (isArabic && !cityNameAr.isNullOrBlank()) cityNameAr else cityName
    return resolved.ifBlank { context.getString(R.string.unknown_city) }
}

fun LocationData.getLocalizedCountryName(context: Context): String {
    val locale = context.resources.configuration.locales[0]
    if (countryCode.isNotBlank()) {
        val localized = getCachedDisplayCountry(countryCode, locale)
        if (localized.isNotBlank()) return localized
    }
    return countryName.ifBlank { context.getString(R.string.unknown_country) }
}

fun UserLocation.getLocalizedCityName(
    context: Context,
    locale: Locale = context.resources.configuration.locales[0],
): String {
    return getLocalizedCityName(locale).ifBlank { context.getString(R.string.unknown_city) }
}

fun UserLocation.getLocalizedCountryName(
    context: Context,
    locale: Locale = context.resources.configuration.locales[0],
): String {
    return getLocalizedCountryName(locale).ifBlank { context.getString(R.string.unknown_country) }
}
