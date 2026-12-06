package com.kbseyam.prayertimes.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.UserLocation
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.core.prayer.HijriOffsetProvider
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate

class WidgetThemeStateTest {

    private val testCalculator = PrayerCalculator(
        hijriOffsetProvider = object : HijriOffsetProvider {
            override fun getHijrahDate(localDate: LocalDate, offsetDays: Int): HijrahDate {
                return HijrahChronology.INSTANCE.date(localDate.plusDays(offsetDays.toLong()))
            }

            override fun getFormattedHijriDate(localDate: LocalDate, offsetDays: Int): String = "1447 AH"
        },
    )

    @Test
    fun readThemeMode_defaultsToSystemWhenMissing() {
        val mode = WidgetThemeState.readThemeMode(emptyPreferences())
        assertEquals(WidgetThemeMode.SYSTEM, mode)
    }

    @Test
    fun readThemeMode_defaultsToSystemWhenInvalidValue() {
        val prefs = mutablePreferencesOf(
            WidgetThemeState.THEME_MODE_KEY to "UNSUPPORTED_MODE",
        )
        val mode = WidgetThemeState.readThemeMode(prefs)
        assertEquals(WidgetThemeMode.SYSTEM, mode)
    }

    @Test
    fun readThemeMode_returnsStoredModeWhenValid() {
        val lightPrefs = mutablePreferencesOf(
            WidgetThemeState.THEME_MODE_KEY to WidgetThemeMode.LIGHT.name,
        )
        val darkPrefs = mutablePreferencesOf(
            WidgetThemeState.THEME_MODE_KEY to WidgetThemeMode.DARK.name,
        )
        val systemPrefs = mutablePreferencesOf(
            WidgetThemeState.THEME_MODE_KEY to WidgetThemeMode.SYSTEM.name,
        )

        assertEquals(WidgetThemeMode.LIGHT, WidgetThemeState.readThemeMode(lightPrefs))
        assertEquals(WidgetThemeMode.DARK, WidgetThemeState.readThemeMode(darkPrefs))
        assertEquals(WidgetThemeMode.SYSTEM, WidgetThemeState.readThemeMode(systemPrefs))
    }

    @Test
    fun readSelectedCityId_handlesMissingInvalidAndValidIds() {
        assertNull(WidgetThemeState.readSelectedCityId(emptyPreferences()))

        val zeroPrefs = mutablePreferencesOf(WidgetThemeState.CITY_ID_KEY to 0)
        assertNull(WidgetThemeState.readSelectedCityId(zeroPrefs))

        val validPrefs = mutablePreferencesOf(WidgetThemeState.CITY_ID_KEY to 108410)
        assertEquals(108410, WidgetThemeState.readSelectedCityId(validPrefs))
    }

    @Test
    fun resolveWidgetTimePattern_respects24HourAndLayoutOrientation() {
        assertEquals("HH:mm", resolveWidgetTimePattern(isHorizontal = true, use24HourFormat = true))
        assertEquals("HH:mm", resolveWidgetTimePattern(isHorizontal = false, use24HourFormat = true))
        assertEquals("h:mm", resolveWidgetTimePattern(isHorizontal = true, use24HourFormat = false))
        assertEquals("hh:mm a", resolveWidgetTimePattern(isHorizontal = false, use24HourFormat = false))
    }

    @Test
    fun calculateWidgetSchedule_usesSelectedCityAndFallsBackToPrimaryWhenRemoved() {
        val london = CityEntity(
            id = 2643743,
            nameAr = "لندن",
            nameEn = "London",
            searchAliases = "london",
            country = "GB",
            latitude = 51.5074,
            longitude = -0.1278,
            elevation = 11,
            timezone = "Europe/London",
            population = 8900000,
        )
        val prefs = UserPreferences(
            userLocation = UserLocation.MAKKAH_DEFAULT,
            locationData = UserLocation.MAKKAH_DEFAULT.toLocationData(),
        )
        val instant = Instant.parse("2026-12-04T10:00:00Z")

        val primarySchedule = calculateWidgetSchedule(
            prayerCalculator = testCalculator,
            userPreferences = prefs,
            savedCities = listOf(london),
            selectedCityId = null,
            referenceInstant = instant,
        )
        assertNotNull(primarySchedule)
        assertEquals("Makkah", primarySchedule?.locationData?.cityName)

        val londonSchedule = calculateWidgetSchedule(
            prayerCalculator = testCalculator,
            userPreferences = prefs,
            savedCities = listOf(london),
            selectedCityId = london.id,
            referenceInstant = instant,
        )
        assertNotNull(londonSchedule)
        assertEquals("London", londonSchedule?.locationData?.cityName)
        assertEquals("Europe/London", londonSchedule?.locationData?.timeZoneId)

        val fallbackSchedule = calculateWidgetSchedule(
            prayerCalculator = testCalculator,
            userPreferences = prefs,
            savedCities = emptyList(),
            selectedCityId = london.id,
            referenceInstant = instant,
        )
        assertNotNull(fallbackSchedule)
        assertEquals("Makkah", fallbackSchedule?.locationData?.cityName)
    }

    @Test
    fun computeNextWidgetTransitionDelayMillis_picksEarliestPrayerOrMidnightAcrossWidgets() {
        val now = Instant.parse("2026-12-04T20:00:00Z") // 23:00 in Riyadh
        val riyadhMidnight = Instant.parse("2026-12-04T21:00:00Z") // 00:00 Dec 5 in Asia/Riyadh
        val nextFajr = Instant.parse("2026-12-05T02:15:00Z")
        val londonIsha = Instant.parse("2026-12-04T20:30:00Z")

        val riyadhSchedule = DailyPrayerSchedule(
            date = LocalDate.of(2026, 12, 4),
            hijrahDate = null,
            hijriDateFormatted = "1447 AH",
            locationData = LocationData.MAKKAH_DEFAULT,
            prayers = listOf(
                PrayerItem(
                    type = PrayerType.ISHA,
                    instant = Instant.parse("2026-12-04T16:00:00Z"),
                    localTime = LocalTime.of(19, 0),
                ),
            ),
            currentPrayer = null,
            nextPrayer = null,
            timeRemainingToNext = null,
            nextDayFajr = PrayerItem(
                type = PrayerType.FAJR,
                instant = nextFajr,
                localTime = LocalTime.of(5, 15),
            ),
        )
        val riyadhOnlyDelay = WidgetUpdateWorker.computeNextWidgetTransitionDelayMillis(
            schedules = listOf(riyadhSchedule),
            now = now,
        )
        assertEquals(
            riyadhMidnight.toEpochMilli() - now.toEpochMilli() + WidgetUpdateWorker.TRANSITION_BUFFER_MS,
            riyadhOnlyDelay,
        )

        val londonIshaItem = PrayerItem(
            type = PrayerType.ISHA,
            instant = londonIsha,
            localTime = LocalTime.of(20, 30),
            isNext = true,
        )
        val londonSchedule = DailyPrayerSchedule(
            date = LocalDate.of(2026, 12, 4),
            hijrahDate = null,
            hijriDateFormatted = "1447 AH",
            locationData = LocationData(
                latitude = 51.5074,
                longitude = -0.1278,
                cityName = "London",
                countryName = "United Kingdom",
                timeZoneId = "Europe/London",
            ),
            prayers = listOf(londonIshaItem),
            currentPrayer = null,
            nextPrayer = londonIshaItem,
            timeRemainingToNext = null,
        )
        val multiWidgetDelay = WidgetUpdateWorker.computeNextWidgetTransitionDelayMillis(
            schedules = listOf(riyadhSchedule, londonSchedule),
            now = now,
        )
        assertEquals(
            londonIsha.toEpochMilli() - now.toEpochMilli() + WidgetUpdateWorker.TRANSITION_BUFFER_MS,
            multiWidgetDelay,
        )
    }

    @Test
    fun resolvePreviewWidgetSize_picksMatchingOrientationSize() {
        val portraitSize = DpSize(180.dp, 220.dp)
        val landscapeSize = DpSize(310.dp, 92.dp)
        val sizes = listOf(portraitSize, landscapeSize)

        assertEquals(portraitSize, resolvePreviewWidgetSize(sizes, isLandscape = false))
        assertEquals(landscapeSize, resolvePreviewWidgetSize(sizes, isLandscape = true))
    }

    @Test
    fun resolvePreviewWidgetSize_fallsBackWhenEmptyOrZero() {
        val emptySizes = listOf(DpSize.Zero)

        val portraitFallback = resolvePreviewWidgetSize(emptySizes, isLandscape = false)
        val landscapeFallback = resolvePreviewWidgetSize(emptySizes, isLandscape = true)

        assertEquals(DpSize(220.dp, 220.dp), portraitFallback)
        assertEquals(DpSize(300.dp, 96.dp), landscapeFallback)
    }

    @Test
    fun calculateFittedPreviewSize_scalesProportionallyWhenConstrained() {
        val fitted = calculateFittedPreviewSize(
            widgetSize = DpSize(320.dp, 100.dp),
            maxAvailableWidth = 240.dp,
        )

        assertEquals(240f, fitted.width.value, 0.01f)
        assertEquals(75f, fitted.height.value, 0.01f)
    }

    @Test
    fun calculateFittedPreviewSize_doesNotUpscaleWhenRoomIsAmple() {
        val fitted = calculateFittedPreviewSize(
            widgetSize = DpSize(220.dp, 220.dp),
            maxAvailableWidth = 400.dp,
        )

        assertEquals(220f, fitted.width.value, 0.01f)
        assertEquals(220f, fitted.height.value, 0.01f)
    }

    @Test
    fun calculatePreviewScale_returnsClampedScale() {
        assertEquals(
            0.75f,
            calculatePreviewScale(DpSize(320.dp, 100.dp), maxAvailableWidth = 240.dp),
            0.001f,
        )
        assertEquals(
            1.0f,
            calculatePreviewScale(DpSize(220.dp, 220.dp), maxAvailableWidth = 400.dp),
            0.001f,
        )
        assertEquals(
            0f,
            calculatePreviewScale(DpSize.Zero, maxAvailableWidth = 240.dp),
            0.001f,
        )
    }

    @Test
    fun resolveLocationZoneId_parsesValidAndFallsBackOnInvalid() {
        assertEquals(ZoneId.of("Asia/Riyadh"), resolveLocationZoneId("Asia/Riyadh"))
        assertEquals(ZoneId.systemDefault(), resolveLocationZoneId("Invalid/Timezone"))
    }

    @Test
    fun resolveWidgetPrayerNameResId_returnsJumuahForDhuhrOnFriday() {
        val friday = LocalDate.of(2026, 12, 4)
        val thursday = LocalDate.of(2026, 12, 3)

        assertEquals(R.string.prayer_jumuah, resolveWidgetPrayerNameResId(PrayerType.DHUHR, friday))
        assertEquals(R.string.prayer_dhuhr, resolveWidgetPrayerNameResId(PrayerType.DHUHR, thursday))
        assertEquals(R.string.prayer_fajr, resolveWidgetPrayerNameResId(PrayerType.FAJR, friday))
    }
}
