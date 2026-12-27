package com.kbseyam.prayertimes.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.CountryPreset
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.SavedManualCity
import com.kbseyam.prayertimes.core.model.UserLocation
import com.kbseyam.prayertimes.core.model.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataStoreManager @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    @ApplicationContext private val context: Context,
) {
    private val cachePrefs by lazy {
        context.getSharedPreferences("user_preferences_cache", Context.MODE_PRIVATE)
    }

    private object PreferencesKeys {
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val CITY_NAME = stringPreferencesKey("city_name")
        val COUNTRY_NAME = stringPreferencesKey("country_name")
        val CITY_NAME_AR = stringPreferencesKey("city_name_ar")
        val CITY_NAME_EN = stringPreferencesKey("city_name_en")
        val COUNTRY_CODE = stringPreferencesKey("country_code")
        val ELEVATION = intPreferencesKey("elevation")
        val TIMEZONE_ID = stringPreferencesKey("timezone_id")
        val IS_CUSTOM_LOCATION = booleanPreferencesKey("is_custom_location")
        val IS_AUTO_GPS = booleanPreferencesKey("is_auto_gps")

        val MANUAL_CITY_ID = intPreferencesKey("manual_city_id")
        val MANUAL_CITY_NAME_AR = stringPreferencesKey("manual_city_name_ar")
        val MANUAL_CITY_NAME_EN = stringPreferencesKey("manual_city_name_en")
        val MANUAL_CITY_COUNTRY_CODE = stringPreferencesKey("manual_city_country_code")
        val MANUAL_CITY_LATITUDE = doublePreferencesKey("manual_city_latitude")
        val MANUAL_CITY_LONGITUDE = doublePreferencesKey("manual_city_longitude")
        val MANUAL_CITY_ELEVATION = intPreferencesKey("manual_city_elevation")
        val MANUAL_CITY_TIMEZONE_ID = stringPreferencesKey("manual_city_timezone_id")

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

        val IS_NOTIFICATION_ENABLED = booleanPreferencesKey("is_notification_enabled")
        val DISABLED_PRAYER_NOTIFICATIONS = stringSetPreferencesKey("disabled_prayer_notifications")
        val IS_JUMUAH_NOTIFICATION_ENABLED = booleanPreferencesKey("is_jumuah_notification_enabled")
        val DARK_THEME_CONFIG = stringPreferencesKey("dark_theme_config")
        val PENDING_PRESET_PROMPT_COUNTRY = stringPreferencesKey("pending_preset_prompt_country")
        val SAVED_CITY_IDS = stringPreferencesKey("saved_city_ids")
    }

    private val safeDataFlow: Flow<Preferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    val userLocationFlow: Flow<UserLocation> = safeDataFlow
        .map { preferences -> mapUserLocation(preferences) }
        .distinctUntilChanged()

    val savedManualCityFlow: Flow<SavedManualCity?> = safeDataFlow
        .map { preferences -> mapSavedManualCity(preferences) }
        .distinctUntilChanged()

    val savedCityIdsFlow: Flow<List<Int>> = safeDataFlow
        .map { preferences -> parseSavedCityIds(preferences[PreferencesKeys.SAVED_CITY_IDS]) }
        .distinctUntilChanged()

    val userPreferencesFlow: Flow<UserPreferences> = safeDataFlow
        .map(::mapUserPreferences)
        .distinctUntilChanged()

    private fun mapUserPreferences(preferences: Preferences): UserPreferences {
        val userLocation = mapUserLocation(preferences)
        val savedManualCity = mapSavedManualCity(preferences)
        val legacyCountryName = preferences[PreferencesKeys.COUNTRY_NAME] ?: ""
        val activeLocale = context.resources.configuration.locales[0]
        val derivedLocation = userLocation.toLocationData(activeLocale).let { loc ->
            if (loc.countryName.isBlank() && legacyCountryName.isNotBlank()) {
                loc.copy(countryName = legacyCountryName)
            } else {
                loc
            }
        }

        val method = preferences[PreferencesKeys.CALCULATION_METHOD]?.let { name ->
            runCatching { CalculationMethod.valueOf(name) }.getOrNull()
        } ?: CalculationMethod.UMM_AL_QURA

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
            ishaAdjustmentMinutes = preferences[PreferencesKeys.ISHA_ADJUSTMENT] ?: 0,
        )

        val disabledPrayers = (preferences[PreferencesKeys.DISABLED_PRAYER_NOTIFICATIONS] ?: emptySet())
            .mapNotNull { name -> runCatching { PrayerType.valueOf(name) }.getOrNull() }
            .toSet()

        val darkThemeConfig = preferences[PreferencesKeys.DARK_THEME_CONFIG]?.let { name ->
            runCatching { DarkThemeConfig.valueOf(name) }.getOrNull()
        } ?: DarkThemeConfig.SYSTEM

        val pendingPresetPromptCountryCode = preferences[PreferencesKeys.PENDING_PRESET_PROMPT_COUNTRY]
            ?.takeIf { it.isNotBlank() }

        return UserPreferences(
            userLocation = userLocation,
            savedManualCity = savedManualCity,
            locationData = derivedLocation,
            calculationConfig = config,
            isNotificationEnabled = preferences[PreferencesKeys.IS_NOTIFICATION_ENABLED] ?: true,
            disabledPrayerNotifications = disabledPrayers,
            isJumuahNotificationEnabled = preferences[PreferencesKeys.IS_JUMUAH_NOTIFICATION_ENABLED] ?: true,
            darkThemeConfig = darkThemeConfig,
            pendingPresetPromptCountryCode = pendingPresetPromptCountryCode,
        )
    }

    private fun mapUserLocation(preferences: Preferences): UserLocation {
        val hasNewOrOldCity = (preferences[PreferencesKeys.CITY_NAME_EN] != null) ||
                (preferences[PreferencesKeys.CITY_NAME] != null) ||
                (preferences[PreferencesKeys.LATITUDE] != null)

        if (!hasNewOrOldCity) {
            return UserLocation.MAKKAH_DEFAULT
        }

        val isAutoGps = preferences[PreferencesKeys.IS_AUTO_GPS]
            ?: !(preferences[PreferencesKeys.IS_CUSTOM_LOCATION] ?: false)

        return UserLocation(
            cityNameAr = preferences[PreferencesKeys.CITY_NAME_AR],
            cityNameEn = preferences[PreferencesKeys.CITY_NAME_EN]
                ?: preferences[PreferencesKeys.CITY_NAME]
                ?: UserLocation.MAKKAH_DEFAULT.cityNameEn,
            countryCode = preferences[PreferencesKeys.COUNTRY_CODE] ?: "",
            latitude = preferences[PreferencesKeys.LATITUDE] ?: UserLocation.MAKKAH_DEFAULT.latitude,
            longitude = preferences[PreferencesKeys.LONGITUDE] ?: UserLocation.MAKKAH_DEFAULT.longitude,
            elevation = preferences[PreferencesKeys.ELEVATION] ?: 0,
            timeZoneId = preferences[PreferencesKeys.TIMEZONE_ID] ?: UserLocation.MAKKAH_DEFAULT.timeZoneId,
            isAutoGps = isAutoGps,
        )
    }

    private fun mapSavedManualCity(preferences: Preferences): SavedManualCity? {
        if (mapUserLocation(preferences).isAutoGps) return null
        val cityId = preferences[PreferencesKeys.MANUAL_CITY_ID] ?: return null
        val cityNameEn = preferences[PreferencesKeys.MANUAL_CITY_NAME_EN] ?: return null
        val countryCode = preferences[PreferencesKeys.MANUAL_CITY_COUNTRY_CODE] ?: return null
        val latitude = preferences[PreferencesKeys.MANUAL_CITY_LATITUDE] ?: return null
        val longitude = preferences[PreferencesKeys.MANUAL_CITY_LONGITUDE] ?: return null
        val elevation = preferences[PreferencesKeys.MANUAL_CITY_ELEVATION] ?: 0
        val timeZoneId = preferences[PreferencesKeys.MANUAL_CITY_TIMEZONE_ID] ?: return null

        return SavedManualCity(
            cityId = cityId,
            cityNameAr = preferences[PreferencesKeys.MANUAL_CITY_NAME_AR],
            cityNameEn = cityNameEn,
            countryCode = countryCode,
            latitude = latitude,
            longitude = longitude,
            elevation = elevation,
            timeZoneId = timeZoneId,
        )
    }

    private fun cacheUserPreferences(preferences: UserPreferences) {
        cachePrefs.edit().apply {
            putLong(CACHE_KEY_LATITUDE_BITS, java.lang.Double.doubleToRawLongBits(preferences.userLocation.latitude))
            putLong(CACHE_KEY_LONGITUDE_BITS, java.lang.Double.doubleToRawLongBits(preferences.userLocation.longitude))
            remove(CACHE_KEY_LEGACY_LATITUDE)
            remove(CACHE_KEY_LEGACY_LONGITUDE)
            putString("city_name", preferences.locationData.cityName)
            putString("country_name", preferences.locationData.countryName)
            if (!preferences.userLocation.cityNameAr.isNullOrBlank()) {
                putString("city_name_ar", preferences.userLocation.cityNameAr)
            } else {
                remove("city_name_ar")
            }
            putString("city_name_en", preferences.userLocation.cityNameEn)
            putString("country_code", preferences.userLocation.countryCode)
            putInt("elevation", preferences.userLocation.elevation)
            putString("timezone_id", preferences.userLocation.timeZoneId)
            putBoolean("is_custom_location", !preferences.userLocation.isAutoGps)
            putBoolean("is_auto_gps", preferences.userLocation.isAutoGps)

            val manual = preferences.savedManualCity
            if (manual != null) {
                putInt("manual_city_id", manual.cityId)
                if (!manual.cityNameAr.isNullOrBlank()) {
                    putString("manual_city_name_ar", manual.cityNameAr)
                } else {
                    remove("manual_city_name_ar")
                }
                putString("manual_city_name_en", manual.cityNameEn)
                putString("manual_city_country_code", manual.countryCode)
                putLong(CACHE_KEY_MANUAL_LATITUDE_BITS, java.lang.Double.doubleToRawLongBits(manual.latitude))
                putLong(CACHE_KEY_MANUAL_LONGITUDE_BITS, java.lang.Double.doubleToRawLongBits(manual.longitude))
                remove(CACHE_KEY_LEGACY_MANUAL_LATITUDE)
                remove(CACHE_KEY_LEGACY_MANUAL_LONGITUDE)
                putInt("manual_city_elevation", manual.elevation)
                putString("manual_city_timezone_id", manual.timeZoneId)
            } else {
                remove("manual_city_id")
                remove("manual_city_name_ar")
                remove("manual_city_name_en")
                remove("manual_city_country_code")
                remove(CACHE_KEY_MANUAL_LATITUDE_BITS)
                remove(CACHE_KEY_MANUAL_LONGITUDE_BITS)
                remove(CACHE_KEY_LEGACY_MANUAL_LATITUDE)
                remove(CACHE_KEY_LEGACY_MANUAL_LONGITUDE)
                remove("manual_city_elevation")
                remove("manual_city_timezone_id")
            }

            putString("calculation_method", preferences.calculationConfig.method.name)
            putString("asr_juristic", preferences.calculationConfig.asrJuristic.name)
            putString("high_latitude_rule", preferences.calculationConfig.highLatitudeRule.name)
            putInt("hijri_offset_days", preferences.calculationConfig.hijriOffsetDays)

            putInt("fajr_adjustment", preferences.calculationConfig.fajrAdjustmentMinutes)
            putInt("sunrise_adjustment", preferences.calculationConfig.sunriseAdjustmentMinutes)
            putInt("dhuhr_adjustment", preferences.calculationConfig.dhuhrAdjustmentMinutes)
            putInt("asr_adjustment", preferences.calculationConfig.asrAdjustmentMinutes)
            putInt("maghrib_adjustment", preferences.calculationConfig.maghribAdjustmentMinutes)
            putInt("isha_adjustment", preferences.calculationConfig.ishaAdjustmentMinutes)

            putBoolean("is_notification_enabled", preferences.isNotificationEnabled)
            putStringSet("disabled_prayer_notifications", preferences.disabledPrayerNotifications.map { it.name }.toSet())
            putBoolean("is_jumuah_notification_enabled", preferences.isJumuahNotificationEnabled)
            putString("dark_theme_config", preferences.darkThemeConfig.name)
            if (!preferences.pendingPresetPromptCountryCode.isNullOrBlank()) {
                putString("pending_preset_prompt_country", preferences.pendingPresetPromptCountryCode)
            } else {
                remove("pending_preset_prompt_country")
            }
            apply()
        }
    }

    private fun readCachedDouble(bitsKey: String, legacyFloatKey: String, default: Double): Double {
        return when {
            cachePrefs.contains(bitsKey) -> {
                java.lang.Double.longBitsToDouble(
                    cachePrefs.getLong(bitsKey, java.lang.Double.doubleToRawLongBits(default)),
                )
            }
            cachePrefs.contains(legacyFloatKey) -> {
                runCatching { cachePrefs.getFloat(legacyFloatKey, default.toFloat()).toDouble() }
                    .getOrDefault(default)
            }
            else -> default
        }
    }

    fun getInitialUserPreferences(): UserPreferences {
        if (!cachePrefs.contains(CACHE_KEY_LATITUDE_BITS) && !cachePrefs.contains(CACHE_KEY_LEGACY_LATITUDE)) {
            return UserPreferences()
        }

        val isAutoGps = if (cachePrefs.contains("is_auto_gps")) {
            cachePrefs.getBoolean("is_auto_gps", true)
        } else {
            !cachePrefs.getBoolean("is_custom_location", false)
        }

        val userLocation = UserLocation(
            cityNameAr = cachePrefs.getString("city_name_ar", null),
            cityNameEn = cachePrefs.getString("city_name_en", null)
                ?: cachePrefs.getString("city_name", null)
                ?: UserLocation.MAKKAH_DEFAULT.cityNameEn,
            countryCode = cachePrefs.getString("country_code", "") ?: "",
            latitude = readCachedDouble(
                bitsKey = CACHE_KEY_LATITUDE_BITS,
                legacyFloatKey = CACHE_KEY_LEGACY_LATITUDE,
                default = UserLocation.MAKKAH_DEFAULT.latitude,
            ),
            longitude = readCachedDouble(
                bitsKey = CACHE_KEY_LONGITUDE_BITS,
                legacyFloatKey = CACHE_KEY_LEGACY_LONGITUDE,
                default = UserLocation.MAKKAH_DEFAULT.longitude,
            ),
            elevation = cachePrefs.getInt("elevation", 0),
            timeZoneId = cachePrefs.getString("timezone_id", UserLocation.MAKKAH_DEFAULT.timeZoneId)
                ?: UserLocation.MAKKAH_DEFAULT.timeZoneId,
            isAutoGps = isAutoGps,
        )

        val savedManualCity = if (!isAutoGps && cachePrefs.contains("manual_city_id")) {
            val nameEn = cachePrefs.getString("manual_city_name_en", null)
            val countryCode = cachePrefs.getString("manual_city_country_code", null)
            val tz = cachePrefs.getString("manual_city_timezone_id", null)
            if (nameEn != null && countryCode != null && tz != null) {
                SavedManualCity(
                    cityId = cachePrefs.getInt("manual_city_id", 0),
                    cityNameAr = cachePrefs.getString("manual_city_name_ar", null),
                    cityNameEn = nameEn,
                    countryCode = countryCode,
                    latitude = readCachedDouble(
                        bitsKey = CACHE_KEY_MANUAL_LATITUDE_BITS,
                        legacyFloatKey = CACHE_KEY_LEGACY_MANUAL_LATITUDE,
                        default = 0.0,
                    ),
                    longitude = readCachedDouble(
                        bitsKey = CACHE_KEY_MANUAL_LONGITUDE_BITS,
                        legacyFloatKey = CACHE_KEY_LEGACY_MANUAL_LONGITUDE,
                        default = 0.0,
                    ),
                    elevation = cachePrefs.getInt("manual_city_elevation", 0),
                    timeZoneId = tz,
                )
            } else {
                null
            }
        } else {
            null
        }

        val activeLocale = context.resources.configuration.locales[0]
        val legacyCountry = cachePrefs.getString("country_name", "") ?: ""
        val derivedLocation = userLocation.toLocationData(activeLocale).let { loc ->
            if (loc.countryName.isBlank() && legacyCountry.isNotBlank()) {
                loc.copy(countryName = legacyCountry)
            } else {
                loc
            }
        }

        val method = cachePrefs.getString("calculation_method", null)?.let { name ->
            runCatching { CalculationMethod.valueOf(name) }.getOrNull()
        } ?: CalculationMethod.UMM_AL_QURA

        val asrJuristic = cachePrefs.getString("asr_juristic", null)?.let { name ->
            runCatching { AsrJuristic.valueOf(name) }.getOrNull()
        } ?: AsrJuristic.SHAFI

        val highLatitudeRule = cachePrefs.getString("high_latitude_rule", null)?.let { name ->
            runCatching { HighLatitudeRule.valueOf(name) }.getOrNull()
        } ?: HighLatitudeRule.MIDDLE_OF_NIGHT

        val config = CalculationConfig(
            method = method,
            asrJuristic = asrJuristic,
            highLatitudeRule = highLatitudeRule,
            hijriOffsetDays = cachePrefs.getInt("hijri_offset_days", 0),
            fajrAdjustmentMinutes = cachePrefs.getInt("fajr_adjustment", 0),
            sunriseAdjustmentMinutes = cachePrefs.getInt("sunrise_adjustment", 0),
            dhuhrAdjustmentMinutes = cachePrefs.getInt("dhuhr_adjustment", 0),
            asrAdjustmentMinutes = cachePrefs.getInt("asr_adjustment", 0),
            maghribAdjustmentMinutes = cachePrefs.getInt("maghrib_adjustment", 0),
            ishaAdjustmentMinutes = cachePrefs.getInt("isha_adjustment", 0),
        )

        val disabledPrayers = (cachePrefs.getStringSet("disabled_prayer_notifications", null) ?: emptySet())
            .mapNotNull { name -> runCatching { PrayerType.valueOf(name) }.getOrNull() }
            .toSet()

        val darkThemeConfig = cachePrefs.getString("dark_theme_config", null)?.let { name ->
            runCatching { DarkThemeConfig.valueOf(name) }.getOrNull()
        } ?: DarkThemeConfig.SYSTEM

        val pendingPresetPromptCountryCode = cachePrefs.getString("pending_preset_prompt_country", null)
            ?.takeIf { it.isNotBlank() }

        return UserPreferences(
            userLocation = userLocation,
            savedManualCity = savedManualCity,
            locationData = derivedLocation,
            calculationConfig = config,
            isNotificationEnabled = cachePrefs.getBoolean("is_notification_enabled", true),
            disabledPrayerNotifications = disabledPrayers,
            isJumuahNotificationEnabled = cachePrefs.getBoolean("is_jumuah_notification_enabled", true),
            darkThemeConfig = darkThemeConfig,
            pendingPresetPromptCountryCode = pendingPresetPromptCountryCode,
        )
    }

    private suspend fun editUserPreferences(transform: (MutablePreferences) -> Unit) {
        val updated = dataStore.edit(transform)
        cacheUserPreferences(mapUserPreferences(updated))
    }

    suspend fun updateUserLocation(
        userLocation: UserLocation,
        triggerPresetPrompt: Boolean = true,
    ) {
        editUserPreferences { preferences ->
            writeUserLocation(preferences, userLocation, triggerPresetPrompt = triggerPresetPrompt)
        }
    }

    suspend fun selectManualCity(city: CityEntity) {
        val userLocation = UserLocation(
            cityNameAr = city.nameAr,
            cityNameEn = city.nameEn,
            countryCode = city.country,
            latitude = city.latitude,
            longitude = city.longitude,
            elevation = city.elevation,
            timeZoneId = city.timezone,
            isAutoGps = false,
        )
        editUserPreferences { preferences ->
            preferences[PreferencesKeys.MANUAL_CITY_ID] = city.id
            if (city.nameAr != null) {
                preferences[PreferencesKeys.MANUAL_CITY_NAME_AR] = city.nameAr
            } else {
                preferences.remove(PreferencesKeys.MANUAL_CITY_NAME_AR)
            }
            preferences[PreferencesKeys.MANUAL_CITY_NAME_EN] = city.nameEn
            preferences[PreferencesKeys.MANUAL_CITY_COUNTRY_CODE] = city.country
            preferences[PreferencesKeys.MANUAL_CITY_LATITUDE] = city.latitude
            preferences[PreferencesKeys.MANUAL_CITY_LONGITUDE] = city.longitude
            preferences[PreferencesKeys.MANUAL_CITY_ELEVATION] = city.elevation
            preferences[PreferencesKeys.MANUAL_CITY_TIMEZONE_ID] = city.timezone

            writeUserLocation(preferences, userLocation, triggerPresetPrompt = true)
        }
    }

    suspend fun switchToSavedManualCity(): Boolean {
        var switched = false
        val updated = dataStore.edit { preferences ->
            val savedManual = mapSavedManualCity(preferences) ?: return@edit
            writeUserLocation(
                preferences = preferences,
                userLocation = savedManual.toUserLocation(isAutoGps = false),
                triggerPresetPrompt = true,
            )
            switched = true
        }
        if (switched) {
            cacheUserPreferences(mapUserPreferences(updated))
        }
        return switched
    }

    suspend fun switchToManualModeCleared() {
        editUserPreferences { preferences ->
            clearManualCity(preferences)
            preferences[PreferencesKeys.IS_AUTO_GPS] = false
        }
    }

    private fun clearManualCity(preferences: MutablePreferences) {
        preferences.remove(PreferencesKeys.MANUAL_CITY_ID)
        preferences.remove(PreferencesKeys.MANUAL_CITY_NAME_AR)
        preferences.remove(PreferencesKeys.MANUAL_CITY_NAME_EN)
        preferences.remove(PreferencesKeys.MANUAL_CITY_COUNTRY_CODE)
        preferences.remove(PreferencesKeys.MANUAL_CITY_LATITUDE)
        preferences.remove(PreferencesKeys.MANUAL_CITY_LONGITUDE)
        preferences.remove(PreferencesKeys.MANUAL_CITY_ELEVATION)
        preferences.remove(PreferencesKeys.MANUAL_CITY_TIMEZONE_ID)
    }

    suspend fun updateLocation(
        locationData: LocationData,
        triggerPresetPrompt: Boolean = true,
    ) {
        val userLocation = UserLocation(
            cityNameAr = locationData.cityNameAr,
            cityNameEn = locationData.cityName,
            countryCode = locationData.countryCode,
            latitude = locationData.latitude,
            longitude = locationData.longitude,
            elevation = locationData.elevation,
            timeZoneId = locationData.timeZoneId,
            isAutoGps = !locationData.isCustomLocation,
        )
        editUserPreferences { preferences ->
            writeUserLocation(preferences, userLocation, triggerPresetPrompt = triggerPresetPrompt)
            if (locationData.countryName.isNotBlank()) {
                preferences[PreferencesKeys.COUNTRY_NAME] = locationData.countryName
            }
        }
    }

    private fun writeUserLocation(
        preferences: MutablePreferences,
        userLocation: UserLocation,
        triggerPresetPrompt: Boolean,
    ) {
        val previousCountryCode = mapUserLocation(preferences).countryCode.trim().uppercase(Locale.ROOT)
        val newCountryCode = userLocation.countryCode.trim().uppercase(Locale.ROOT)

        preferences[PreferencesKeys.LATITUDE] = userLocation.latitude
        preferences[PreferencesKeys.LONGITUDE] = userLocation.longitude
        if (!userLocation.cityNameAr.isNullOrBlank()) {
            preferences[PreferencesKeys.CITY_NAME_AR] = userLocation.cityNameAr
        } else {
            preferences.remove(PreferencesKeys.CITY_NAME_AR)
        }
        preferences[PreferencesKeys.CITY_NAME_EN] = userLocation.cityNameEn
        preferences[PreferencesKeys.CITY_NAME] = userLocation.cityNameEn
        preferences[PreferencesKeys.COUNTRY_CODE] = userLocation.countryCode
        val countryDisplay = userLocation.getLocalizedCountryName()
        if (countryDisplay.isNotBlank()) {
            preferences[PreferencesKeys.COUNTRY_NAME] = countryDisplay
        } else {
            preferences.remove(PreferencesKeys.COUNTRY_NAME)
        }
        preferences[PreferencesKeys.ELEVATION] = userLocation.elevation
        preferences[PreferencesKeys.TIMEZONE_ID] = userLocation.timeZoneId
        preferences[PreferencesKeys.IS_AUTO_GPS] = userLocation.isAutoGps
        preferences[PreferencesKeys.IS_CUSTOM_LOCATION] = !userLocation.isAutoGps
        if (userLocation.isAutoGps) {
            clearManualCity(preferences)
        }

        val activeLocale = context.resources.configuration.locales[0]
        val currentMethod = preferences[PreferencesKeys.CALCULATION_METHOD]?.let { name ->
            runCatching { CalculationMethod.valueOf(name) }.getOrNull()
        } ?: CalculationMethod.UMM_AL_QURA
        val currentMadhab = preferences[PreferencesKeys.ASR_JURISTIC]?.let { name ->
            runCatching { AsrJuristic.valueOf(name) }.getOrNull()
        } ?: AsrJuristic.SHAFI
        val newPreset = CountryPreset.forCountry(
            countryName = userLocation.getLocalizedCountryName(activeLocale),
            countryCode = newCountryCode,
        )
        val isPresetMatched = (currentMethod == newPreset.method) && (currentMadhab == newPreset.madhab)

        if (isPresetMatched) {
            preferences.remove(PreferencesKeys.PENDING_PRESET_PROMPT_COUNTRY)
        } else if (triggerPresetPrompt && newCountryCode.isNotBlank() && (newCountryCode != previousCountryCode)) {
            preferences[PreferencesKeys.PENDING_PRESET_PROMPT_COUNTRY] = newCountryCode
        }
    }

    suspend fun updateCalculationMethod(method: CalculationMethod) {
        editUserPreferences { preferences ->
            preferences[PreferencesKeys.CALCULATION_METHOD] = method.name
            clearPromptIfPresetMatches(preferences, methodOverride = method)
        }
    }

    suspend fun updateAsrJuristic(asrJuristic: AsrJuristic) {
        editUserPreferences { preferences ->
            preferences[PreferencesKeys.ASR_JURISTIC] = asrJuristic.name
            clearPromptIfPresetMatches(preferences, madhabOverride = asrJuristic)
        }
    }

    suspend fun updateHighLatitudeRule(rule: HighLatitudeRule) {
        editUserPreferences { preferences ->
            preferences[PreferencesKeys.HIGH_LATITUDE_RULE] = rule.name
        }
    }

    suspend fun updatePreset(method: CalculationMethod, asrJuristic: AsrJuristic) {
        editUserPreferences { preferences ->
            preferences[PreferencesKeys.CALCULATION_METHOD] = method.name
            preferences[PreferencesKeys.ASR_JURISTIC] = asrJuristic.name
            preferences.remove(PreferencesKeys.PENDING_PRESET_PROMPT_COUNTRY)
        }
    }

    suspend fun dismissPendingPresetPrompt() {
        editUserPreferences { preferences ->
            preferences.remove(PreferencesKeys.PENDING_PRESET_PROMPT_COUNTRY)
        }
    }

    private fun clearPromptIfPresetMatches(
        preferences: MutablePreferences,
        methodOverride: CalculationMethod? = null,
        madhabOverride: AsrJuristic? = null,
    ) {
        val userLocation = mapUserLocation(preferences)
        val activeLocale = context.resources.configuration.locales[0]
        val derivedLocation = userLocation.toLocationData(activeLocale)
        val recommended = CountryPreset.forCountry(
            countryName = derivedLocation.countryName,
            countryCode = userLocation.countryCode,
        )
        val currentMethod = methodOverride ?: preferences[PreferencesKeys.CALCULATION_METHOD]?.let { name ->
            runCatching { CalculationMethod.valueOf(name) }.getOrNull()
        } ?: CalculationMethod.UMM_AL_QURA
        val currentMadhab = madhabOverride ?: preferences[PreferencesKeys.ASR_JURISTIC]?.let { name ->
            runCatching { AsrJuristic.valueOf(name) }.getOrNull()
        } ?: AsrJuristic.SHAFI

        if ((currentMethod == recommended.method) && (currentMadhab == recommended.madhab)) {
            preferences.remove(PreferencesKeys.PENDING_PRESET_PROMPT_COUNTRY)
        }
    }

    suspend fun updateCalculationConfig(config: CalculationConfig) {
        editUserPreferences { preferences ->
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
            clearPromptIfPresetMatches(
                preferences = preferences,
                methodOverride = config.method,
                madhabOverride = config.asrJuristic,
            )
        }
    }

    suspend fun updateNotificationEnabled(enabled: Boolean) {
        editUserPreferences { preferences ->
            preferences[PreferencesKeys.IS_NOTIFICATION_ENABLED] = enabled
        }
    }

    suspend fun updatePrayerNotification(prayerType: PrayerType, enabled: Boolean) {
        editUserPreferences { preferences ->
            val current = preferences[PreferencesKeys.DISABLED_PRAYER_NOTIFICATIONS] ?: emptySet()
            val updated = if (enabled) {
                current - prayerType.name
            } else {
                current + prayerType.name
            }
            preferences[PreferencesKeys.DISABLED_PRAYER_NOTIFICATIONS] = updated
        }
    }

    suspend fun updateJumuahNotification(enabled: Boolean) {
        editUserPreferences { preferences ->
            preferences[PreferencesKeys.IS_JUMUAH_NOTIFICATION_ENABLED] = enabled
        }
    }

    suspend fun updateDarkTheme(config: DarkThemeConfig) {
        editUserPreferences { preferences ->
            preferences[PreferencesKeys.DARK_THEME_CONFIG] = config.name
        }
    }

    suspend fun updateHijriOffset(offsetDays: Int) {
        editUserPreferences { preferences ->
            preferences[PreferencesKeys.HIJRI_OFFSET_DAYS] = offsetDays
        }
    }

    suspend fun addSavedCity(cityId: Int) {
        dataStore.edit { preferences ->
            val current = parseSavedCityIds(preferences[PreferencesKeys.SAVED_CITY_IDS])
            if (!current.contains(cityId)) {
                preferences[PreferencesKeys.SAVED_CITY_IDS] = (current + cityId).joinToString(",")
            }
        }
    }

    suspend fun removeSavedCity(cityId: Int) {
        dataStore.edit { preferences ->
            val current = parseSavedCityIds(preferences[PreferencesKeys.SAVED_CITY_IDS])
            val updated = current.filterNot { it == cityId }
            if (updated.isEmpty()) {
                preferences.remove(PreferencesKeys.SAVED_CITY_IDS)
            } else {
                preferences[PreferencesKeys.SAVED_CITY_IDS] = updated.joinToString(",")
            }
        }
    }

    suspend fun moveSavedCity(cityId: Int, moveUp: Boolean) {
        dataStore.edit { preferences ->
            val current = parseSavedCityIds(preferences[PreferencesKeys.SAVED_CITY_IDS]).toMutableList()
            val index = current.indexOf(cityId)
            if (index == -1) return@edit
            val targetIndex = if (moveUp) index - 1 else index + 1
            if (targetIndex in current.indices) {
                val moved = current.removeAt(index)
                current.add(targetIndex, moved)
                preferences[PreferencesKeys.SAVED_CITY_IDS] = current.joinToString(",")
            }
        }
    }

    private fun parseSavedCityIds(raw: String?): List<Int> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(',')
            .mapNotNull { token -> token.trim().toIntOrNull() }
            .distinct()
    }

    suspend fun clearAll() {
        dataStore.edit { preferences ->
            preferences.clear()
        }
        cachePrefs.edit().clear().apply()
    }

    private companion object {
        const val CACHE_KEY_LATITUDE_BITS = "latitude_bits"
        const val CACHE_KEY_LONGITUDE_BITS = "longitude_bits"
        const val CACHE_KEY_LEGACY_LATITUDE = "latitude"
        const val CACHE_KEY_LEGACY_LONGITUDE = "longitude"
        const val CACHE_KEY_MANUAL_LATITUDE_BITS = "manual_city_latitude_bits"
        const val CACHE_KEY_MANUAL_LONGITUDE_BITS = "manual_city_longitude_bits"
        const val CACHE_KEY_LEGACY_MANUAL_LATITUDE = "manual_city_latitude"
        const val CACHE_KEY_LEGACY_MANUAL_LONGITUDE = "manual_city_longitude"
    }
}
