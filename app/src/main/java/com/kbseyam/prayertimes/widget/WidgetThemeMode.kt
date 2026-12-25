package com.kbseyam.prayertimes.widget

import android.app.LocaleManager
import android.content.Context
import android.content.res.Resources
import android.os.Build
import androidx.annotation.ColorRes
import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.color.ColorProvider as DayNightColorProvider
import androidx.glance.color.ColorProviders
import androidx.glance.color.colorProviders
import androidx.glance.unit.ColorProvider
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.CountryPreset
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import com.kbseyam.prayertimes.core.ui.model.nameResId
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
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
    val SHOW_CITY_NAME_KEY = booleanPreferencesKey("widget_show_city_name")
    val SHOW_REFRESH_BUTTON_KEY = booleanPreferencesKey("widget_show_refresh_button")
    val REVISION_KEY = longPreferencesKey("widget_revision")

    fun readThemeMode(preferences: Preferences): WidgetThemeMode {
        val rawName = preferences[THEME_MODE_KEY] ?: return WidgetThemeMode.SYSTEM
        return runCatching { WidgetThemeMode.valueOf(rawName) }
            .getOrDefault(WidgetThemeMode.SYSTEM)
    }

    fun readSelectedCityId(preferences: Preferences): Int? {
        return preferences[CITY_ID_KEY]?.takeIf { it > 0 }
    }

    fun readShowCityName(preferences: Preferences): Boolean {
        return preferences[SHOW_CITY_NAME_KEY] ?: false
    }

    fun readShowRefreshButton(preferences: Preferences): Boolean {
        return preferences[SHOW_REFRESH_BUTTON_KEY] ?: false
    }

    fun readRevision(preferences: Preferences): Long {
        return preferences[REVISION_KEY] ?: 0L
    }

    fun isConfigured(preferences: Preferences): Boolean {
        return (preferences[THEME_MODE_KEY] != null) ||
            (preferences[CITY_ID_KEY] != null) ||
            (preferences[SHOW_CITY_NAME_KEY] != null) ||
            (preferences[SHOW_REFRESH_BUTTON_KEY] != null)
    }

    fun resolveColorProviders(
        context: Context,
        mode: WidgetThemeMode,
    ): ColorProviders {
        fun token(
            @ColorRes lightResId: Int,
            @ColorRes darkResId: Int,
        ): ColorProvider {
            val lightColor = Color(context.getColor(lightResId))
            val darkColor = Color(context.getColor(darkResId))
            return when (mode) {
                WidgetThemeMode.SYSTEM -> DayNightColorProvider(day = lightColor, night = darkColor)
                WidgetThemeMode.LIGHT -> DayNightColorProvider(day = lightColor, night = lightColor)
                WidgetThemeMode.DARK -> DayNightColorProvider(day = darkColor, night = darkColor)
            }
        }

        return colorProviders(
            primary = token(R.color.widget_light_primary, R.color.widget_dark_primary),
            onPrimary = token(R.color.widget_light_on_primary, R.color.widget_dark_on_primary),
            primaryContainer = token(R.color.widget_light_primary_container, R.color.widget_dark_primary_container),
            onPrimaryContainer = token(R.color.widget_light_on_primary_container, R.color.widget_dark_on_primary_container),
            secondary = token(R.color.widget_light_secondary, R.color.widget_dark_secondary),
            onSecondary = token(R.color.widget_light_on_secondary, R.color.widget_dark_on_secondary),
            secondaryContainer = token(R.color.widget_light_secondary_container, R.color.widget_dark_secondary_container),
            onSecondaryContainer = token(R.color.widget_light_on_secondary_container, R.color.widget_dark_on_secondary_container),
            tertiary = token(R.color.widget_light_tertiary, R.color.widget_dark_tertiary),
            onTertiary = token(R.color.widget_light_on_tertiary, R.color.widget_dark_on_tertiary),
            tertiaryContainer = token(R.color.widget_light_tertiary_container, R.color.widget_dark_tertiary_container),
            onTertiaryContainer = token(R.color.widget_light_on_tertiary_container, R.color.widget_dark_on_tertiary_container),
            error = token(R.color.widget_light_error, R.color.widget_dark_error),
            errorContainer = token(R.color.widget_light_error_container, R.color.widget_dark_error_container),
            onError = token(R.color.widget_light_on_error, R.color.widget_dark_on_error),
            onErrorContainer = token(R.color.widget_light_on_error_container, R.color.widget_dark_on_error_container),
            background = token(R.color.widget_light_background, R.color.widget_dark_background),
            onBackground = token(R.color.widget_light_on_background, R.color.widget_dark_on_background),
            surface = token(R.color.widget_light_surface, R.color.widget_dark_surface),
            onSurface = token(R.color.widget_light_on_surface, R.color.widget_dark_on_surface),
            surfaceVariant = token(R.color.widget_light_surface_variant, R.color.widget_dark_surface_variant),
            onSurfaceVariant = token(R.color.widget_light_on_surface_variant, R.color.widget_dark_on_surface_variant),
            outline = token(R.color.widget_light_outline, R.color.widget_dark_outline),
            inverseOnSurface = token(R.color.widget_light_inverse_on_surface, R.color.widget_dark_inverse_on_surface),
            inverseSurface = token(R.color.widget_light_inverse_surface, R.color.widget_dark_inverse_surface),
            inversePrimary = token(R.color.widget_light_inverse_primary, R.color.widget_dark_inverse_primary),
            widgetBackground = token(R.color.widget_light_widget_background, R.color.widget_dark_widget_background),
        )
    }
}

internal fun getActiveWidgetLocale(context: Context): Locale {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        try {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            if (localeManager != null) {
                val appLocale = localeManager.applicationLocales[0]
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

internal fun resolveNextPrayerBannerTextResId(isTomorrow: Boolean): Int {
    return if (isTomorrow) {
        R.string.widget_next_prayer_tomorrow_prefix
    } else {
        R.string.widget_next_prayer_prefix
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
    if ((selectedCityId == null) || (selectedCityId <= 0)) return null
    return savedCities.firstOrNull { city -> city.id == selectedCityId }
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

internal fun isCachedWidgetScheduleValid(
    cachedSchedule: DailyPrayerSchedule?,
    now: Instant,
): Boolean {
    if (cachedSchedule == null) return false
    val zoneId = resolveLocationZoneId(cachedSchedule.locationData.timeZoneId)
    val currentDate = now.atZone(zoneId).toLocalDate()
    if (currentDate != cachedSchedule.date) return false

    val nextPrayer = cachedSchedule.nextPrayer
    if ((nextPrayer != null) && !now.isBefore(nextPrayer.instant)) {
        return false
    }

    val nextIndex = cachedSchedule.prayers.indexOfFirst { it.isNext }
    val passedCount = if (nextIndex >= 0) nextIndex else cachedSchedule.prayers.size
    for (index in 0 until passedCount) {
        if (now.isBefore(cachedSchedule.prayers[index].instant)) {
            return false
        }
    }
    return true
}

internal enum class WidgetLayoutTier {
    TOO_SMALL,
    HORIZONTAL_STRIP,
    COMPACT_VERTICAL,
    STANDARD_VERTICAL,
    WIDE_HERO_SPLIT,
}

internal enum class WidgetPrayerVisualState {
    PASSED,
    NEXT,
    UPCOMING,
}

internal data class WidgetNextPrayerTarget(
    val nameResId: Int,
    val localTime: LocalTime,
    val isTomorrow: Boolean,
)

internal enum class WidgetHeaderMode {
    NONE,
    TITLE_BAR,
    COMPACT_REFRESH_ONLY,
}

internal fun resolveWidgetHeaderMode(
    tier: WidgetLayoutTier,
    height: Dp,
    hasSchedule: Boolean,
    showCityName: Boolean,
    showRefreshButton: Boolean,
): WidgetHeaderMode {
    if (!hasSchedule) return WidgetHeaderMode.NONE
    val supportsHeader = when (tier) {
        WidgetLayoutTier.STANDARD_VERTICAL -> true
        WidgetLayoutTier.WIDE_HERO_SPLIT -> height >= 210.dp
        else -> false
    }
    if (!supportsHeader) return WidgetHeaderMode.NONE
    return when {
        showCityName -> WidgetHeaderMode.TITLE_BAR
        showRefreshButton -> WidgetHeaderMode.COMPACT_REFRESH_ONLY
        else -> WidgetHeaderMode.NONE
    }
}

internal fun shouldShowHorizontalHeader(
    totalHeight: Dp,
    showCityName: Boolean,
    showRefreshButton: Boolean,
): Boolean {
    return (totalHeight >= 74.dp) && (showCityName || showRefreshButton)
}

internal fun resolveWidgetLayoutTier(size: DpSize): WidgetLayoutTier {
    val isTooNarrow = size.width < 100.dp
    val isOneCellHeight = size.height < 105.dp
    val isAtLeastThreeCellsWide = size.width >= 220.dp

    return when {
        isTooNarrow || (isOneCellHeight && !isAtLeastThreeCellsWide) -> WidgetLayoutTier.TOO_SMALL
        isOneCellHeight -> WidgetLayoutTier.HORIZONTAL_STRIP
        (size.width >= 250.dp) && (size.height >= 140.dp) -> WidgetLayoutTier.WIDE_HERO_SPLIT
        (size.width >= 150.dp) && (size.height >= 190.dp) -> WidgetLayoutTier.STANDARD_VERTICAL
        else -> WidgetLayoutTier.COMPACT_VERTICAL
    }
}

internal fun resolveWidgetPrayerStates(prayers: List<PrayerItem>): List<WidgetPrayerVisualState> {
    val nextIndex = prayers.indexOfFirst { item -> item.isNext }
    return prayers.mapIndexed { index, prayer ->
        when {
            prayer.isNext -> WidgetPrayerVisualState.NEXT
            nextIndex < 0 -> WidgetPrayerVisualState.PASSED
            index < nextIndex -> WidgetPrayerVisualState.PASSED
            else -> WidgetPrayerVisualState.UPCOMING
        }
    }
}

internal fun resolveWidgetNextPrayerTarget(schedule: DailyPrayerSchedule): WidgetNextPrayerTarget? {
    val activeNext = schedule.nextPrayer
    if (activeNext != null) {
        val zoneId = resolveLocationZoneId(schedule.locationData.timeZoneId)
        val targetDate = activeNext.instant.atZone(zoneId).toLocalDate()
        return WidgetNextPrayerTarget(
            nameResId = resolveWidgetPrayerNameResId(activeNext.type, targetDate),
            localTime = activeNext.localTime,
            isTomorrow = targetDate.isAfter(schedule.date),
        )
    }

    val nextDayFajr = schedule.nextDayFajr ?: return null
    val targetDate = schedule.date.plusDays(1)
    return WidgetNextPrayerTarget(
        nameResId = resolveWidgetPrayerNameResId(nextDayFajr.type, targetDate),
        localTime = nextDayFajr.localTime,
        isTomorrow = true,
    )
}
