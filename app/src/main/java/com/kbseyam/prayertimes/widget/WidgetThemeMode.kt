package com.kbseyam.prayertimes.widget

import android.app.LocaleManager
import android.content.Context
import android.content.res.Resources
import android.os.Build
import androidx.annotation.Keep
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.color.ColorProviders
import androidx.glance.material3.ColorProviders
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.CountryPreset
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

@Keep
enum class WidgetThemeMode(
    val displayNameResId: Int,
    val shortNameResId: Int,
    val descriptionResId: Int,
) {
    SYSTEM(
        displayNameResId = R.string.widget_theme_system,
        shortNameResId = R.string.widget_theme_system_short,
        descriptionResId = R.string.widget_theme_system_desc,
    ),
    LIGHT(
        displayNameResId = R.string.widget_theme_light,
        shortNameResId = R.string.widget_theme_light_short,
        descriptionResId = R.string.widget_theme_light_desc,
    ),
    DARK(
        displayNameResId = R.string.widget_theme_dark,
        shortNameResId = R.string.widget_theme_dark_short,
        descriptionResId = R.string.widget_theme_dark_desc,
    ),
}

object WidgetThemeState {
    val THEME_MODE_KEY = stringPreferencesKey("widget_theme_mode")
    val CITY_ID_KEY = intPreferencesKey("widget_city_id")

    fun readThemeMode(preferences: Preferences): WidgetThemeMode {
        val rawName = preferences[THEME_MODE_KEY] ?: return WidgetThemeMode.SYSTEM
        return runCatching { WidgetThemeMode.valueOf(rawName) }
            .getOrDefault(WidgetThemeMode.SYSTEM)
    }

    fun readSelectedCityId(preferences: Preferences): Int? {
        return preferences[CITY_ID_KEY]?.takeIf { it > 0 }
    }

    fun resolveColorProviders(
        context: Context,
        mode: WidgetThemeMode,
    ): ColorProviders {
        val lightScheme = dynamicLightColorScheme(context)
        val darkScheme = dynamicDarkColorScheme(context)

        return when (mode) {
            WidgetThemeMode.SYSTEM -> ColorProviders(
                light = lightScheme,
                dark = darkScheme,
            )
            WidgetThemeMode.LIGHT -> ColorProviders(scheme = lightScheme)
            WidgetThemeMode.DARK -> ColorProviders(scheme = darkScheme)
        }
    }
}

internal fun getActiveWidgetLocale(context: Context): Locale {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        try {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            if (localeManager != null) {
                val appLocale = localeManager.applicationLocales.get(0)
                return appLocale ?: Resources.getSystem().configuration.locales[0]
            }
        } catch (_: Throwable) {
            // Fallback for Compose Previews / layoutlib
        }
    }
    return context.resources.configuration.locales[0]
}

internal fun resolveLocationZoneId(timeZoneId: String): ZoneId {
    return runCatching { ZoneId.of(timeZoneId) }
        .getOrDefault(ZoneId.systemDefault())
}

internal fun resolveWidgetPrayerNameResId(type: PrayerType, date: LocalDate): Int {
    return if ((type == PrayerType.DHUHR) && (date.dayOfWeek == DayOfWeek.FRIDAY)) {
        R.string.prayer_jumuah
    } else {
        type.nameResId
    }
}

internal fun resolveWidgetTimePattern(
    isHorizontal: Boolean,
    use24HourFormat: Boolean,
): String {
    return when {
        use24HourFormat -> "HH:mm"
        isHorizontal -> "h:mm"
        else -> "hh:mm a"
    }
}

internal fun resolveWidgetCity(
    savedCities: List<CityEntity>,
    selectedCityId: Int?,
): CityEntity? {
    if (selectedCityId == null || selectedCityId <= 0) return null
    return savedCities.firstOrNull { it.id == selectedCityId }
}

internal fun calculateWidgetSchedule(
    prayerCalculator: PrayerCalculator,
    userPreferences: UserPreferences,
    savedCities: List<CityEntity>,
    selectedCityId: Int?,
    referenceInstant: Instant = Instant.now(),
): DailyPrayerSchedule? {
    return runCatching {
        val selectedCity = resolveWidgetCity(savedCities, selectedCityId)
        if (selectedCity == null) {
            val zoneId = resolveLocationZoneId(userPreferences.locationData.timeZoneId)
            val date = referenceInstant.atZone(zoneId).toLocalDate()
            prayerCalculator.calculateSchedule(
                date = date,
                userPreferences = userPreferences,
                referenceInstant = referenceInstant,
            )
        } else {
            val zoneId = resolveLocationZoneId(selectedCity.timezone)
            val date = referenceInstant.atZone(zoneId).toLocalDate()
            val englishCountryName = selectedCity.getLocalizedCountryName(Locale.ENGLISH)
            val preset = CountryPreset.forCountry(
                countryName = englishCountryName,
                countryCode = selectedCity.country,
            )
            val cityConfig = CalculationConfig(
                method = preset.method,
                asrJuristic = preset.madhab,
                highLatitudeRule = userPreferences.calculationConfig.highLatitudeRule,
                hijriOffsetDays = userPreferences.calculationConfig.hijriOffsetDays,
            )
            val cityLocationData = LocationData(
                latitude = selectedCity.latitude,
                longitude = selectedCity.longitude,
                cityName = selectedCity.nameEn,
                countryName = englishCountryName,
                timeZoneId = selectedCity.timezone,
                isCustomLocation = true,
                cityNameAr = selectedCity.nameAr,
                countryCode = selectedCity.country,
                elevation = selectedCity.elevation,
            )
            prayerCalculator.calculateSchedule(
                date = date,
                locationData = cityLocationData,
                config = cityConfig,
                disabledPrayerNotifications = userPreferences.disabledPrayerNotifications,
                referenceInstant = referenceInstant,
            )
        }
    }.getOrNull()
}
