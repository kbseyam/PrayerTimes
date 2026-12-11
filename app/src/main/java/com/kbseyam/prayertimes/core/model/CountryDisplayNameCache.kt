package com.kbseyam.prayertimes.core.model

import java.util.Locale

private const val COUNTRY_NAME_CACHE_LIMIT = 128

private val countryDisplayNameCache = object : LinkedHashMap<String, String>(
    COUNTRY_NAME_CACHE_LIMIT,
    0.75f,
    true,
) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
        size > COUNTRY_NAME_CACHE_LIMIT
}

internal fun getCachedDisplayCountry(countryCode: String, locale: Locale): String {
    if (countryCode.isBlank()) return ""
    val normalizedCode = countryCode.trim().uppercase(Locale.ROOT)
    val key = "$normalizedCode|${locale.toLanguageTag()}"
    synchronized(countryDisplayNameCache) {
        countryDisplayNameCache[key]?.let { return it }
    }
    val resolved = runCatching {
        Locale.Builder().setRegion(normalizedCode).build().getDisplayCountry(locale)
    }.getOrDefault("")
    synchronized(countryDisplayNameCache) {
        return countryDisplayNameCache.getOrPut(key) { resolved }
    }
}
