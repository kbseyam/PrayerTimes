package com.kbseyam.prayertimes.feature.prayertimes.presentation

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
class PrayerTimesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val today = LocalDate.of(2026, 12, 6)

    private val sampleSchedule = DailyPrayerSchedule(
        date = today,
        hijrahDate = null,
        hijriDateFormatted = "25 Jumada Al-Akhirah 1448 AH",
        locationData = LocationData(
            latitude = 21.4225,
            longitude = 39.8262,
            cityName = "Makkah",
            countryName = "Saudi Arabia",
            timeZoneId = "Asia/Riyadh",
            cityNameAr = "مكة المكرمة",
            countryCode = "SA",
        ),
        prayers = listOf(
            PrayerItem(PrayerType.FAJR, Instant.now(), LocalTime.of(5, 0), isCurrent = false, isNext = false),
            PrayerItem(PrayerType.SUNRISE, Instant.now(), LocalTime.of(6, 20), isCurrent = false, isNext = false),
            PrayerItem(PrayerType.DHUHR, Instant.now(), LocalTime.of(12, 15), isCurrent = true, isNext = false),
            PrayerItem(PrayerType.ASR, Instant.now(), LocalTime.of(15, 30), isCurrent = false, isNext = true),
            PrayerItem(PrayerType.MAGHRIB, Instant.now(), LocalTime.of(18, 10), isCurrent = false, isNext = false),
            PrayerItem(PrayerType.ISHA, Instant.now(), LocalTime.of(19, 40), isCurrent = false, isNext = false),
        ),
        currentPrayer = PrayerItem(PrayerType.DHUHR, Instant.now(), LocalTime.of(12, 15), isCurrent = true, isNext = false),
        nextPrayer = PrayerItem(PrayerType.ASR, Instant.now(), LocalTime.of(15, 30), isCurrent = false, isNext = true),
        timeRemainingToNext = Duration.ofMinutes(45),
        nextDayFajr = null,
    )

    @Test
    fun todaySchedule_rendersLocationNextPrayerHeroAndPrayers_andTriggersDayNavigation() {
        var previousClicks = 0
        var nextClicks = 0

        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                PrayerTimesScreen(
                    uiState = PrayerTimesUiState(
                        schedule = sampleSchedule,
                        selectedDate = today,
                        cityToday = today,
                    ),
                    onRefreshLocation = {},
                    onClearError = {},
                    onPreviousDay = { previousClicks++ },
                    onNextDay = { nextClicks++ },
                    countdownRemaining = MutableStateFlow(Duration.ofMinutes(45)),
                    currentInstant = MutableStateFlow(Instant.now()),
                )
            }
        }

        // Next prayer label appears on both the hero card and the next prayer row badge
        composeRule.onAllNodesWithText(context.getString(R.string.next_prayer), useUnmergedTree = true)
            .assertCountEquals(2)
        composeRule.onNodeWithText(context.getString(R.string.prayer_fajr), useUnmergedTree = true)
            .assertIsDisplayed()

        composeRule.onNodeWithContentDescription(
            context.getString(R.string.nav_previous_day),
            useUnmergedTree = true,
        ).performClick()
        composeRule.onNodeWithContentDescription(
            context.getString(R.string.nav_next_day),
            useUnmergedTree = true,
        ).performClick()

        composeRule.onNodeWithText(context.getString(R.string.prayer_isha), useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()

        assertEquals(1, previousClicks)
        assertEquals(1, nextClicks)
    }

    @Test
    fun nonTodaySchedule_hidesNextPrayerHeroAndShowsTodayButton() {
        var todayClicks = 0
        val tomorrowSchedule = sampleSchedule.copy(
            date = today.plusDays(1),
            prayers = sampleSchedule.prayers.map { it.copy(isCurrent = false, isNext = false) },
            currentPrayer = null,
            nextPrayer = null,
            timeRemainingToNext = null,
            nextDayFajr = null,
        )

        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                PrayerTimesScreen(
                    uiState = PrayerTimesUiState(
                        schedule = tomorrowSchedule,
                        selectedDate = today.plusDays(1),
                        cityToday = today,
                    ),
                    onRefreshLocation = {},
                    onClearError = {},
                    onToday = { todayClicks++ },
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.next_prayer), useUnmergedTree = true)
            .assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.nav_today), useUnmergedTree = true)
            .assertIsDisplayed()
            .performClick()

        assertEquals(1, todayClicks)
    }

    @Test
    fun errorMessage_triggersClearErrorCallbackAfterShowingSnackbar() {
        var clearCalls = 0

        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                PrayerTimesScreen(
                    uiState = PrayerTimesUiState(
                        schedule = sampleSchedule,
                        selectedDate = today,
                        cityToday = today,
                        userErrorMessage = "Sample error",
                    ),
                    onRefreshLocation = {},
                    onClearError = { clearCalls++ },
                )
            }
        }

        composeRule.onNodeWithText("Sample error").assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(5_000L)
        composeRule.waitUntil(timeoutMillis = 5_000L) { clearCalls == 1 }
        assertEquals(1, clearCalls)
    }

    @Test
    fun todaySchedule_tappingPrayerCards_usesSingleCardAccordionIncludingSunriseAndNextDayFajr() {
        val now = Instant.parse("2026-12-06T10:30:00Z")
        val scheduleWithTimes = sampleSchedule.copy(
            prayers = listOf(
                PrayerItem(PrayerType.FAJR, now.minusSeconds(5 * 3600L + 30 * 60L), LocalTime.of(5, 0), isCurrent = false, isNext = false),
                PrayerItem(PrayerType.SUNRISE, now.minusSeconds(4 * 3600L + 10 * 60L), LocalTime.of(6, 20), isCurrent = false, isNext = false),
                PrayerItem(PrayerType.DHUHR, now.plusSeconds(1 * 3600L + 45 * 60L), LocalTime.of(12, 15), isCurrent = false, isNext = true),
                PrayerItem(PrayerType.ASR, now.plusSeconds(5 * 3600L), LocalTime.of(15, 30), isCurrent = false, isNext = false),
                PrayerItem(PrayerType.MAGHRIB, now.plusSeconds(7 * 3600L + 40 * 60L), LocalTime.of(18, 10), isCurrent = false, isNext = false),
                PrayerItem(PrayerType.ISHA, now.plusSeconds(9 * 3600L + 10 * 60L), LocalTime.of(19, 40), isCurrent = false, isNext = false),
            ),
            currentPrayer = null,
            nextPrayer = PrayerItem(PrayerType.DHUHR, now.plusSeconds(1 * 3600L + 45 * 60L), LocalTime.of(12, 15), isCurrent = false, isNext = true),
            nextDayFajr = PrayerItem(PrayerType.FAJR, now.plusSeconds(18 * 3600L + 30 * 60L), LocalTime.of(5, 0), isCurrent = false, isNext = false),
        )

        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                PrayerTimesScreen(
                    uiState = PrayerTimesUiState(
                        schedule = scheduleWithTimes,
                        selectedDate = today,
                        cityToday = today,
                    ),
                    onRefreshLocation = {},
                    onClearError = {},
                    countdownRemaining = MutableStateFlow(Duration.ofMinutes(105)),
                    currentInstant = MutableStateFlow(now),
                )
            }
        }

        // Starts collapsed
        composeRule.onNodeWithText("5h 30m ago", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("in 1h 45m", useUnmergedTree = true).assertDoesNotExist()

        // Tap passed Fajr -> reveals elapsed time
        composeRule.onAllNodesWithText(context.getString(R.string.prayer_fajr), useUnmergedTree = true)
            .onFirst()
            .performClick()
        composeRule.onNodeWithText("5h 30m ago", useUnmergedTree = true).assertIsDisplayed()

        // Tap Sunrise -> expands Sunrise and collapses Fajr
        composeRule.onNodeWithText(context.getString(R.string.prayer_sunrise), useUnmergedTree = true)
            .performClick()
        composeRule.onNodeWithText("4h 10m ago", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("5h 30m ago", useUnmergedTree = true).assertDoesNotExist()

        // Tap Tomorrow's Fajr -> expands NextDayFajrCard and collapses Sunrise
        composeRule.onNodeWithText(context.getString(R.string.tomorrow), useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("in 18h 30m", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("4h 10m ago", useUnmergedTree = true).assertDoesNotExist()

        // Tap Tomorrow's Fajr again -> collapses
        composeRule.onNodeWithText(context.getString(R.string.tomorrow), useUnmergedTree = true)
            .performClick()
        composeRule.onNodeWithText("in 18h 30m", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun nonTodaySchedule_disablesPrayerCardExpansion() {
        val now = Instant.parse("2026-12-06T10:30:00Z")
        val tomorrowSchedule = sampleSchedule.copy(
            date = today.plusDays(1),
            prayers = listOf(
                PrayerItem(PrayerType.FAJR, now.plusSeconds(18 * 3600L + 30 * 60L), LocalTime.of(5, 0), isCurrent = false, isNext = false),
                PrayerItem(PrayerType.SUNRISE, now.plusSeconds(19 * 3600L + 50 * 60L), LocalTime.of(6, 20), isCurrent = false, isNext = false),
                PrayerItem(PrayerType.DHUHR, now.plusSeconds(25 * 3600L + 45 * 60L), LocalTime.of(12, 15), isCurrent = false, isNext = false),
                PrayerItem(PrayerType.ASR, now.plusSeconds(29 * 3600L), LocalTime.of(15, 30), isCurrent = false, isNext = false),
                PrayerItem(PrayerType.MAGHRIB, now.plusSeconds(31 * 3600L + 40 * 60L), LocalTime.of(18, 10), isCurrent = false, isNext = false),
                PrayerItem(PrayerType.ISHA, now.plusSeconds(33 * 3600L + 10 * 60L), LocalTime.of(19, 40), isCurrent = false, isNext = false),
            ),
            currentPrayer = null,
            nextPrayer = null,
            timeRemainingToNext = null,
            nextDayFajr = null,
        )

        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                PrayerTimesScreen(
                    uiState = PrayerTimesUiState(
                        schedule = tomorrowSchedule,
                        selectedDate = today.plusDays(1),
                        cityToday = today,
                    ),
                    onRefreshLocation = {},
                    onClearError = {},
                    currentInstant = MutableStateFlow(now),
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.prayer_fajr), useUnmergedTree = true)
            .performClick()
        composeRule.onNodeWithText("in 18h 30m", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun collapsingPrayerCard_animatesSiblingCardTopGraduallyAcrossFrames() {
        val now = Instant.parse("2026-12-06T10:30:00Z")
        val scheduleWithTimes = sampleSchedule.copy(
            prayers = listOf(
                PrayerItem(PrayerType.FAJR, now.minusSeconds(5 * 3600L + 30 * 60L), LocalTime.of(5, 0), isCurrent = false, isNext = false),
                PrayerItem(PrayerType.SUNRISE, now.minusSeconds(4 * 3600L + 10 * 60L), LocalTime.of(6, 20), isCurrent = false, isNext = false),
                PrayerItem(PrayerType.DHUHR, now.plusSeconds(1 * 3600L + 45 * 60L), LocalTime.of(12, 15), isCurrent = false, isNext = true),
                PrayerItem(PrayerType.ASR, now.plusSeconds(5 * 3600L), LocalTime.of(15, 30), isCurrent = false, isNext = false),
                PrayerItem(PrayerType.MAGHRIB, now.plusSeconds(7 * 3600L + 40 * 60L), LocalTime.of(18, 10), isCurrent = false, isNext = false),
                PrayerItem(PrayerType.ISHA, now.plusSeconds(9 * 3600L + 10 * 60L), LocalTime.of(19, 40), isCurrent = false, isNext = false),
            ),
            currentPrayer = null,
            nextPrayer = PrayerItem(PrayerType.DHUHR, now.plusSeconds(1 * 3600L + 45 * 60L), LocalTime.of(12, 15), isCurrent = false, isNext = true),
            nextDayFajr = null,
        )

        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                PrayerTimesScreen(
                    uiState = PrayerTimesUiState(
                        schedule = scheduleWithTimes,
                        selectedDate = today,
                        cityToday = today,
                    ),
                    onRefreshLocation = {},
                    onClearError = {},
                    countdownRemaining = MutableStateFlow(Duration.ofMinutes(105)),
                    currentInstant = MutableStateFlow(now),
                )
            }
        }

        val sunriseTitle = context.getString(R.string.prayer_sunrise)
        val fajrTitle = context.getString(R.string.prayer_fajr)

        val collapsedSunriseTop = composeRule.onNodeWithText(sunriseTitle, useUnmergedTree = true)
            .fetchSemanticsNode().positionInRoot.y

        // Expand Fajr and wait for animations to settle
        composeRule.onNodeWithText(fajrTitle, useUnmergedTree = true).performClick()
        composeRule.waitForIdle()

        val expandedSunriseTop = composeRule.onNodeWithText(sunriseTitle, useUnmergedTree = true)
            .fetchSemanticsNode().positionInRoot.y
        assertTrue(expandedSunriseTop > collapsedSunriseTop)

        // Pause auto-advance, trigger collapse, and sample an intermediate frame (~80ms into collapse)
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithText(fajrTitle, useUnmergedTree = true).performClick()
        composeRule.mainClock.advanceTimeBy(80L)

        val midCollapseSunriseTop = composeRule.onNodeWithText(sunriseTitle, useUnmergedTree = true)
            .fetchSemanticsNode().positionInRoot.y
        assertTrue(
            "Expected Sunrise card to be partway between expanded ($expandedSunriseTop) and collapsed ($collapsedSunriseTop), was $midCollapseSunriseTop",
            midCollapseSunriseTop < expandedSunriseTop && midCollapseSunriseTop > collapsedSunriseTop,
        )

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        val finalSunriseTop = composeRule.onNodeWithText(sunriseTitle, useUnmergedTree = true)
            .fetchSemanticsNode().positionInRoot.y
        assertEquals(collapsedSunriseTop, finalSunriseTop, 1f)
    }
}
