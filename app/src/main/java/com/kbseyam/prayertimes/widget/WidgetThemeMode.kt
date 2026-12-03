package com.kbseyam.prayertimes.widget

import android.app.LocaleManager
import android.content.Context
import android.content.res.Resources
import android.os.Build
import androidx.annotation.Keep
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.color.ColorProviders
import androidx.glance.material3.ColorProviders
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.PrayerType
import java.time.DayOfWeek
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

    fun readThemeMode(preferences: Preferences): WidgetThemeMode {
        val rawName = preferences[THEME_MODE_KEY] ?: return WidgetThemeMode.SYSTEM
        return runCatching { WidgetThemeMode.valueOf(rawName) }
            .getOrDefault(WidgetThemeMode.SYSTEM)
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
