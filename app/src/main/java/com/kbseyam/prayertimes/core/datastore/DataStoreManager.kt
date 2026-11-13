package com.kbseyam.prayertimes.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataStoreManager @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object PreferencesKeys {
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val CITY_NAME = stringPreferencesKey("city_name")
        val COUNTRY_NAME = stringPreferencesKey("country_name")
        val TIMEZONE_ID = stringPreferencesKey("timezone_id")
        val IS_CUSTOM_LOCATION = booleanPreferencesKey("is_custom_location")

        val CALCULATION_METHOD = stringPreferencesKey("calculation_method")
        val ASR_JURISTIC = stringPreferencesKey("asr_juristic")
        val HIGH_LATITUDE_RULE = stringPreferencesKey("high_latitude_rule")
        val HIJRI_OFFSET_DAYS = intPreferencesKey("hijri_offset_days")

        val FAJR_ADJUSTMENT = intPreferencesKey("fajr_adjustment")
        val SUNRISE_ADJUSTMENT = intPreferencesKey("sunrise_adjustment")
        val DHUHR_ADJUSTMENT = intPreferencesKey("dhuhr_adjustment")
        val ASR_ADJUSTMENT = intPreferencesKey("asr_adjustment")
        val MAGHRIB_ADJUSTMENT = intPreferencesKey("maghrib_adjustment")
        val ISHA_ADJUSTMENT = intPreferencesKey("isha_adjustment")

        val USE_24_HOUR_FORMAT = booleanPreferencesKey("use_24_hour_format")
        val IS_NOTIFICATION_ENABLED = booleanPreferencesKey("is_notification_enabled")
        val DISABLED_PRAYER_NOTIFICATIONS = stringSetPreferencesKey("disabled_prayer_notifications")
        val DARK_THEME_CONFIG = stringPreferencesKey("dark_theme_config")
    }

    val userPreferencesFlow: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val locationData = LocationData(
                latitude = preferences[PreferencesKeys.LATITUDE] ?: LocationData.MAKKAH_DEFAULT.latitude,
                longitude = preferences[PreferencesKeys.LONGITUDE] ?: LocationData.MAKKAH_DEFAULT.longitude,
                cityName = preferences[PreferencesKeys.CITY_NAME] ?: LocationData.MAKKAH_DEFAULT.cityName,
                countryName = preferences[PreferencesKeys.COUNTRY_NAME] ?: LocationData.MAKKAH_DEFAULT.countryName,
                timeZoneId = preferences[PreferencesKeys.TIMEZONE_ID] ?: LocationData.MAKKAH_DEFAULT.timeZoneId,
                isCustomLocation = preferences[PreferencesKeys.IS_CUSTOM_LOCATION] ?: false
            )

            val method = preferences[PreferencesKeys.CALCULATION_METHOD]?.let { name ->
                runCatching { CalculationMethod.valueOf(name) }.getOrNull()
            } ?: CalculationMethod.MUSLIM_WORLD_LEAGUE

            val asrJuristic = preferences[PreferencesKeys.ASR_JURISTIC]?.let { name ->
                runCatching { AsrJuristic.valueOf(name) }.getOrNull()
            } ?: AsrJuristic.SHAFI

            val highLatitudeRule = preferences[PreferencesKeys.HIGH_LATITUDE_RULE]?.let { name ->
                runCatching { HighLatitudeRule.valueOf(name) }.getOrNull()
            } ?: HighLatitudeRule.MIDDLE_OF_NIGHT

            val config = CalculationConfig(
                method = method,
                asrJuristic = asrJuristic,
                highLatitudeRule = highLatitudeRule,
                hijriOffsetDays = preferences[PreferencesKeys.HIJRI_OFFSET_DAYS] ?: 0,
                fajrAdjustmentMinutes = preferences[PreferencesKeys.FAJR_ADJUSTMENT] ?: 0,
                sunriseAdjustmentMinutes = preferences[PreferencesKeys.SUNRISE_ADJUSTMENT] ?: 0,
                dhuhrAdjustmentMinutes = preferences[PreferencesKeys.DHUHR_ADJUSTMENT] ?: 0,
                asrAdjustmentMinutes = preferences[PreferencesKeys.ASR_ADJUSTMENT] ?: 0,
                maghribAdjustmentMinutes = preferences[PreferencesKeys.MAGHRIB_ADJUSTMENT] ?: 0,
                ishaAdjustmentMinutes = preferences[PreferencesKeys.ISHA_ADJUSTMENT] ?: 0
            )

            val disabledPrayers = (preferences[PreferencesKeys.DISABLED_PRAYER_NOTIFICATIONS] ?: emptySet())
                .mapNotNull { name -> runCatching { PrayerType.valueOf(name) }.getOrNull() }
                .toSet()

            val darkThemeConfig = preferences[PreferencesKeys.DARK_THEME_CONFIG]?.let { name ->
                runCatching { DarkThemeConfig.valueOf(name) }.getOrNull()
            } ?: DarkThemeConfig.SYSTEM

            UserPreferences(
                locationData = locationData,
                calculationConfig = config,
                use24HourFormat = preferences[PreferencesKeys.USE_24_HOUR_FORMAT] ?: false,
                isNotificationEnabled = preferences[PreferencesKeys.IS_NOTIFICATION_ENABLED] ?: true,
                disabledPrayerNotifications = disabledPrayers,
                darkThemeConfig = darkThemeConfig
            )
        }

    suspend fun updateLocation(locationData: LocationData) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LATITUDE] = locationData.latitude
            preferences[PreferencesKeys.LONGITUDE] = locationData.longitude
            preferences[PreferencesKeys.CITY_NAME] = locationData.cityName
            preferences[PreferencesKeys.COUNTRY_NAME] = locationData.countryName
            preferences[PreferencesKeys.TIMEZONE_ID] = locationData.timeZoneId
            preferences[PreferencesKeys.IS_CUSTOM_LOCATION] = locationData.isCustomLocation
        }
    }

    suspend fun updateCalculationConfig(config: CalculationConfig) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.CALCULATION_METHOD] = config.method.name
            preferences[PreferencesKeys.ASR_JURISTIC] = config.asrJuristic.name
            preferences[PreferencesKeys.HIGH_LATITUDE_RULE] = config.highLatitudeRule.name
            preferences[PreferencesKeys.HIJRI_OFFSET_DAYS] = config.hijriOffsetDays
            preferences[PreferencesKeys.FAJR_ADJUSTMENT] = config.fajrAdjustmentMinutes
            preferences[PreferencesKeys.SUNRISE_ADJUSTMENT] = config.sunriseAdjustmentMinutes
            preferences[PreferencesKeys.DHUHR_ADJUSTMENT] = config.dhuhrAdjustmentMinutes
            preferences[PreferencesKeys.ASR_ADJUSTMENT] = config.asrAdjustmentMinutes
            preferences[PreferencesKeys.MAGHRIB_ADJUSTMENT] = config.maghribAdjustmentMinutes
            preferences[PreferencesKeys.ISHA_ADJUSTMENT] = config.ishaAdjustmentMinutes
        }
    }

    suspend fun updateNotificationEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_NOTIFICATION_ENABLED] = enabled
        }
    }

    suspend fun updatePrayerNotification(prayerType: PrayerType, enabled: Boolean) {
        dataStore.edit { preferences ->
            val current = preferences[PreferencesKeys.DISABLED_PRAYER_NOTIFICATIONS] ?: emptySet()
            val updated = if (enabled) {
                current - prayerType.name
            } else {
                current + prayerType.name
            }
            preferences[PreferencesKeys.DISABLED_PRAYER_NOTIFICATIONS] = updated
        }
    }

    suspend fun updateDarkTheme(config: DarkThemeConfig) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.DARK_THEME_CONFIG] = config.name
        }
    }

    suspend fun updateUse24HourFormat(use24Hour: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.USE_24_HOUR_FORMAT] = use24Hour
        }
    }

    suspend fun updateHijriOffset(offsetDays: Int) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.HIJRI_OFFSET_DAYS] = offsetDays
        }
    }

    suspend fun clearAll() {
        dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}
