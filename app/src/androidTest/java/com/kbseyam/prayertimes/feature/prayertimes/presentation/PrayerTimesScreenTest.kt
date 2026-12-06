package com.kbseyam.prayertimes.feature.prayertimes.presentation

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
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

        composeRule.onNode(hasScrollAction()).performScrollToIndex(8)
        composeRule.onNodeWithText(context.getString(R.string.prayer_isha), useUnmergedTree = true)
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
}
