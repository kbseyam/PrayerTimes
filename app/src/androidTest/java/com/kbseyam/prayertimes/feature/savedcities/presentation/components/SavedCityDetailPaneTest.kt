package com.kbseyam.prayertimes.feature.savedcities.presentation.components

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.CountryPreset
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.feature.savedcities.domain.model.SavedCitySchedule
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
class SavedCityDetailPaneTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val now = Instant.parse("2026-12-06T10:30:00Z")
    private val cityToday = LocalDate.of(2026, 12, 6)

    private fun buildCitySchedule(date: LocalDate): SavedCitySchedule {
        val city = CityEntity(
            id = 42,
            nameAr = "القاهرة",
            nameEn = "Cairo",
            searchAliases = "Cairo,القاهرة",
            country = "EG",
            latitude = 30.0444,
            longitude = 31.2357,
            elevation = 23,
            timezone = "Africa/Cairo",
            population = 9500000,
        )
        val location = LocationData(
            latitude = city.latitude,
            longitude = city.longitude,
            cityName = city.nameEn,
            countryName = "Egypt",
            timeZoneId = city.timezone,
            isCustomLocation = true,
            cityNameAr = city.nameAr,
            countryCode = city.country,
            elevation = city.elevation,
        )
        val isToday = date == cityToday
        val prayers = listOf(
            PrayerItem(PrayerType.FAJR, now.minusSeconds(5 * 3600L + 30 * 60L), LocalTime.of(5, 0)),
            PrayerItem(PrayerType.SUNRISE, now.minusSeconds(4 * 3600L + 10 * 60L), LocalTime.of(6, 20)),
            PrayerItem(PrayerType.DHUHR, now.plusSeconds(1 * 3600L + 45 * 60L), LocalTime.of(12, 15), isNext = isToday),
            PrayerItem(PrayerType.ASR, now.plusSeconds(5 * 3600L), LocalTime.of(15, 30)),
            PrayerItem(PrayerType.MAGHRIB, now.plusSeconds(7 * 3600L + 40 * 60L), LocalTime.of(18, 10)),
            PrayerItem(PrayerType.ISHA, now.plusSeconds(9 * 3600L + 10 * 60L), LocalTime.of(19, 40)),
        )
        val nextPrayer = if (isToday) prayers[2] else null
        return SavedCitySchedule(
            city = city,
            schedule = DailyPrayerSchedule(
                date = date,
                hijrahDate = null,
                hijriDateFormatted = "25 Jumada Al-Akhirah 1448 AH",
                prayers = prayers,
                nextPrayer = nextPrayer,
                currentPrayer = null,
                timeRemainingToNext = if (isToday) Duration.ofMinutes(105) else null,
                locationData = location,
            ),
            preset = CountryPreset(CalculationMethod.EGYPTIAN, AsrJuristic.SHAFI),
            cityLocalDate = cityToday,
            dayDifferenceFromHome = 0L,
            timezoneOffsetDeltaSeconds = 0,
            isPrimaryCity = false,
        )
    }

    @Test
    fun todaySchedule_tappingDetailPrayerRows_usesSingleCardAccordion() {
        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                SavedCityDetailPane(
                    citySchedule = buildCitySchedule(cityToday),
                    use24HourFormat = false,
                    currentInstant = MutableStateFlow(now),
                    onSetAsPrimary = {},
                    onRemove = {},
                )
            }
        }

        // Starts collapsed
        composeRule.onNodeWithText("5h 30m ago", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("in 5h", useUnmergedTree = true).assertDoesNotExist()

        // Tap Fajr -> shows elapsed time
        composeRule.onNodeWithText(context.getString(R.string.prayer_fajr), useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("5h 30m ago", useUnmergedTree = true).assertIsDisplayed()

        // Tap Asr -> expands Asr and collapses Fajr
        composeRule.onNodeWithText(context.getString(R.string.prayer_asr), useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("in 5h", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("5h 30m ago", useUnmergedTree = true).assertDoesNotExist()

        // Tap Asr again -> collapses
        composeRule.onNodeWithText(context.getString(R.string.prayer_asr), useUnmergedTree = true)
            .performClick()
        composeRule.onNodeWithText("in 5h", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun nonTodaySchedule_disablesDetailPrayerRowExpansion() {
        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                SavedCityDetailPane(
                    citySchedule = buildCitySchedule(cityToday.plusDays(1)),
                    use24HourFormat = false,
                    currentInstant = MutableStateFlow(now),
                    onSetAsPrimary = {},
                    onRemove = {},
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.prayer_fajr), useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("5h 30m ago", useUnmergedTree = true).assertDoesNotExist()
    }
}
