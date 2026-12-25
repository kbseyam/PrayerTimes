package com.kbseyam.prayertimes.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkInfo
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
import com.kbseyam.prayertimes.feature.widgetconfig.presentation.calculateFittedPreviewSize
import com.kbseyam.prayertimes.feature.widgetconfig.presentation.calculatePreviewScale
import com.kbseyam.prayertimes.feature.widgetconfig.presentation.resolvePreviewWidgetSize
import android.appwidget.AppWidgetManager
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class WidgetThemeStateTest {

    private val testCalculator = PrayerCalculator(
        hijriOffsetProvider = HijriOffsetProvider(),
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
    fun readRevision_defaultsToZeroAndReadsStoredValue() {
        assertEquals(0L, WidgetThemeState.readRevision(emptyPreferences()))

        val revPrefs = mutablePreferencesOf(WidgetThemeState.REVISION_KEY to 7L)
        assertEquals(7L, WidgetThemeState.readRevision(revPrefs))
    }

    @Test
    fun refreshWidgetAction_hasZeroArgConstructorForGlanceRunCallback() {
        val instance = RefreshWidgetAction::class.java.getDeclaredConstructor().newInstance()
        assertNotNull(instance)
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
    fun resolvePreviewWidgetSize_picksPrimaryWidgetSize() {
        val primarySize = DpSize(180.dp, 220.dp)
        val secondarySize = DpSize(310.dp, 92.dp)
        val sizes = listOf(secondarySize, primarySize)

        assertEquals(primarySize, resolvePreviewWidgetSize(sizes))
    }

    @Test
    fun resolvePreviewWidgetSize_fallsBackToDefaultWhenEmptyOrZero() {
        val emptySizes = listOf(DpSize.Zero)

        assertEquals(DpSize(220.dp, 220.dp), resolvePreviewWidgetSize(emptySizes))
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

    @Test
    fun resolveWidgetLayoutTier_mapsDimensionsToExpectedTiers() {
        assertEquals(WidgetLayoutTier.TOO_SMALL, resolveWidgetLayoutTier(DpSize(90.dp, 180.dp)))
        assertEquals(WidgetLayoutTier.TOO_SMALL, resolveWidgetLayoutTier(DpSize(90.dp, 90.dp)))
        assertEquals(WidgetLayoutTier.TOO_SMALL, resolveWidgetLayoutTier(DpSize(200.dp, 95.dp)))
        assertEquals(WidgetLayoutTier.HORIZONTAL_STRIP, resolveWidgetLayoutTier(DpSize(220.dp, 95.dp)))
        assertEquals(WidgetLayoutTier.HORIZONTAL_STRIP, resolveWidgetLayoutTier(DpSize(320.dp, 92.dp)))
        assertEquals(WidgetLayoutTier.COMPACT_VERTICAL, resolveWidgetLayoutTier(DpSize(110.dp, 110.dp)))
        assertEquals(WidgetLayoutTier.COMPACT_VERTICAL, resolveWidgetLayoutTier(DpSize(109.dp, 115.dp)))
        assertEquals(WidgetLayoutTier.COMPACT_VERTICAL, resolveWidgetLayoutTier(DpSize(140.dp, 180.dp)))
        assertEquals(WidgetLayoutTier.COMPACT_VERTICAL, resolveWidgetLayoutTier(DpSize(140.dp, 220.dp)))
        assertEquals(WidgetLayoutTier.COMPACT_VERTICAL, resolveWidgetLayoutTier(DpSize(180.dp, 160.dp)))
        assertEquals(WidgetLayoutTier.STANDARD_VERTICAL, resolveWidgetLayoutTier(DpSize(210.dp, 240.dp)))
        assertEquals(WidgetLayoutTier.WIDE_HERO_SPLIT, resolveWidgetLayoutTier(DpSize(250.dp, 140.dp)))
        assertEquals(WidgetLayoutTier.WIDE_HERO_SPLIT, resolveWidgetLayoutTier(DpSize(360.dp, 240.dp)))
    }

    @Test
    fun resolveTransitionWorkPolicy_avoidsSelfCancellationForTaggedTransitionWork() {
        assertEquals(
            ExistingWorkPolicy.REPLACE,
            WidgetUpdateWorker.resolveTransitionWorkPolicy(emptySet()),
        )
        assertEquals(
            ExistingWorkPolicy.REPLACE,
            WidgetUpdateWorker.resolveTransitionWorkPolicy(setOf("unrelated_tag")),
        )
        assertEquals(
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            WidgetUpdateWorker.resolveTransitionWorkPolicy(
                setOf(WidgetUpdateWorker.TRANSITION_WORK_TAG),
            ),
        )
    }

    @Test
    fun resolveWidgetPrayerStates_marksPassedNextUpcomingAndAllPassedPostIsha() {
        val baseInstant = Instant.parse("2026-12-04T09:00:00Z")
        val middayPrayers = listOf(
            PrayerItem(PrayerType.FAJR, baseInstant, LocalTime.of(5, 6)),
            PrayerItem(PrayerType.SUNRISE, baseInstant, LocalTime.of(6, 26)),
            PrayerItem(PrayerType.DHUHR, baseInstant, LocalTime.of(12, 11), isNext = true),
            PrayerItem(PrayerType.ASR, baseInstant, LocalTime.of(15, 29)),
            PrayerItem(PrayerType.MAGHRIB, baseInstant, LocalTime.of(17, 51)),
            PrayerItem(PrayerType.ISHA, baseInstant, LocalTime.of(19, 10)),
        )
        assertEquals(
            listOf(
                WidgetPrayerVisualState.PASSED,
                WidgetPrayerVisualState.PASSED,
                WidgetPrayerVisualState.NEXT,
                WidgetPrayerVisualState.UPCOMING,
                WidgetPrayerVisualState.UPCOMING,
                WidgetPrayerVisualState.UPCOMING,
            ),
            resolveWidgetPrayerStates(middayPrayers),
        )

        val postIshaPrayers = middayPrayers.map { it.copy(isNext = false) }
        assertEquals(
            List(6) { WidgetPrayerVisualState.PASSED },
            resolveWidgetPrayerStates(postIshaPrayers),
        )
    }

    @Test
    fun resolveWidgetNextPrayerTarget_handlesSameDayFridayAndPostIshaTomorrow() {
        val fridayDhuhr = PrayerItem(
            type = PrayerType.DHUHR,
            instant = Instant.parse("2026-12-04T09:15:00Z"), // 12:15 Asia/Riyadh
            localTime = LocalTime.of(12, 15),
            isNext = true,
        )
        val fridaySchedule = DailyPrayerSchedule(
            date = LocalDate.of(2026, 12, 4),
            hijrahDate = null,
            locationData = LocationData.MAKKAH_DEFAULT,
            prayers = listOf(fridayDhuhr),
            currentPrayer = null,
            nextPrayer = fridayDhuhr,
            timeRemainingToNext = null,
        )
        val sameDayTarget = resolveWidgetNextPrayerTarget(fridaySchedule)
        assertNotNull(sameDayTarget)
        assertEquals(R.string.prayer_jumuah, sameDayTarget?.nameResId)
        assertEquals(LocalTime.of(12, 15), sameDayTarget?.localTime)
        assertFalse(sameDayTarget?.isTomorrow ?: true)

        val tomorrowFajr = PrayerItem(
            type = PrayerType.FAJR,
            instant = Instant.parse("2026-12-04T02:06:00Z"), // 05:06 Asia/Riyadh on Dec 4
            localTime = LocalTime.of(5, 6),
            isNext = true,
        )
        val postIshaWithNextPrayer = DailyPrayerSchedule(
            date = LocalDate.of(2026, 12, 3),
            hijrahDate = null,
            locationData = LocationData.MAKKAH_DEFAULT,
            prayers = emptyList(),
            currentPrayer = null,
            nextPrayer = tomorrowFajr,
            timeRemainingToNext = null,
        )
        val tomorrowFromNext = resolveWidgetNextPrayerTarget(postIshaWithNextPrayer)
        assertNotNull(tomorrowFromNext)
        assertEquals(R.string.prayer_fajr, tomorrowFromNext?.nameResId)
        assertEquals(LocalTime.of(5, 6), tomorrowFromNext?.localTime)
        assertTrue(tomorrowFromNext?.isTomorrow ?: false)

        val postIshaFallback = DailyPrayerSchedule(
            date = LocalDate.of(2026, 12, 3),
            hijrahDate = null,
            locationData = LocationData.MAKKAH_DEFAULT,
            prayers = emptyList(),
            currentPrayer = null,
            nextPrayer = null,
            timeRemainingToNext = null,
            nextDayFajr = tomorrowFajr.copy(isNext = false),
        )
        val tomorrowFromFallback = resolveWidgetNextPrayerTarget(postIshaFallback)
        assertNotNull(tomorrowFromFallback)
        assertEquals(R.string.prayer_fajr, tomorrowFromFallback?.nameResId)
        assertEquals(LocalTime.of(5, 6), tomorrowFromFallback?.localTime)
        assertTrue(tomorrowFromFallback?.isTomorrow ?: false)
    }

    @Test
    fun presenceSyncWorkPolicy_keepsPendingOrRunningTransitionWork() {
        assertEquals(ExistingWorkPolicy.KEEP, WidgetUpdateWorker.PRESENCE_SYNC_WORK_POLICY)
    }

    @Test
    fun isCachedWidgetScheduleValid_detectsRolloverTransitionAndBackwardClock() {
        assertFalse(isCachedWidgetScheduleValid(null, Instant.parse("2026-12-04T09:00:00Z")))

        val fajr = PrayerItem(
            type = PrayerType.FAJR,
            instant = Instant.parse("2026-12-04T02:06:00Z"), // 05:06 Asia/Riyadh
            localTime = LocalTime.of(5, 6),
        )
        val sunrise = PrayerItem(
            type = PrayerType.SUNRISE,
            instant = Instant.parse("2026-12-04T03:26:00Z"), // 06:26 Asia/Riyadh
            localTime = LocalTime.of(6, 26),
        )
        val dhuhr = PrayerItem(
            type = PrayerType.DHUHR,
            instant = Instant.parse("2026-12-04T09:11:00Z"), // 12:11 Asia/Riyadh
            localTime = LocalTime.of(12, 11),
            isNext = true,
        )
        val schedule = DailyPrayerSchedule(
            date = LocalDate.of(2026, 12, 4),
            hijrahDate = null,
            locationData = LocationData.MAKKAH_DEFAULT, // Asia/Riyadh
            prayers = listOf(fajr, sunrise, dhuhr),
            currentPrayer = sunrise,
            nextPrayer = dhuhr,
            timeRemainingToNext = null,
        )

        // Valid before next prayer transition on the same local date
        assertTrue(isCachedWidgetScheduleValid(schedule, Instant.parse("2026-12-04T08:00:00Z")))

        // Invalid once next prayer instant arrives
        assertFalse(isCachedWidgetScheduleValid(schedule, Instant.parse("2026-12-04T09:11:00Z")))

        // Invalid if system clock rolls back before a previously passed prayer
        assertFalse(isCachedWidgetScheduleValid(schedule, Instant.parse("2026-12-04T03:00:00Z")))

        // Invalid on local midnight rollover even post-Isha when nextPrayer is tomorrow's Fajr
        val postIshaSchedule = schedule.copy(
            prayers = listOf(fajr, sunrise, dhuhr.copy(isNext = false)),
            nextPrayer = PrayerItem(
                type = PrayerType.FAJR,
                instant = Instant.parse("2026-12-05T02:07:00Z"),
                localTime = LocalTime.of(5, 7),
                isNext = true,
            ),
        )
        assertTrue(isCachedWidgetScheduleValid(postIshaSchedule, Instant.parse("2026-12-04T20:59:59Z"))) // 23:59:59 Riyadh
        assertFalse(isCachedWidgetScheduleValid(postIshaSchedule, Instant.parse("2026-12-04T21:00:00Z"))) // 00:00:00 Dec 5 Riyadh
    }

    @Test
    fun refreshWidgetAction_hasPublicZeroArgConstructor() {
        val constructor = RefreshWidgetAction::class.java.getConstructor()
        assertNotNull(constructor)
        val instance = constructor.newInstance()
        assertTrue(instance is RefreshWidgetAction)
    }

    @Test
    fun hasPendingTransitionWork_detectsEnqueuedAndRunningStatesOnly() {
        fun workInfo(state: WorkInfo.State): WorkInfo = WorkInfo(
            id = java.util.UUID.randomUUID(),
            state = state,
            tags = setOf(WidgetUpdateWorker.TRANSITION_WORK_TAG),
        )

        assertFalse(WidgetUpdateWorker.hasPendingTransitionWork(emptyList()))
        assertFalse(WidgetUpdateWorker.hasPendingTransitionWork(listOf(workInfo(WorkInfo.State.SUCCEEDED))))
        assertFalse(WidgetUpdateWorker.hasPendingTransitionWork(listOf(workInfo(WorkInfo.State.CANCELLED))))
        assertTrue(WidgetUpdateWorker.hasPendingTransitionWork(listOf(workInfo(WorkInfo.State.ENQUEUED))))
        assertTrue(WidgetUpdateWorker.hasPendingTransitionWork(listOf(workInfo(WorkInfo.State.RUNNING))))
    }

    @Test
    fun widgetCompositionTracker_returnsTrueWhenAlreadyComposedAndFalseForInvalidId() = runBlocking {
        val widgetId = 1001
        WidgetCompositionTracker.clear(widgetId)
        try {
            assertFalse(
                WidgetCompositionTracker.awaitRevision(
                    appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID,
                    targetRevision = 1L,
                    timeoutMs = 50L,
                    postPublishDelayMs = 0L,
                ),
            )

            WidgetCompositionTracker.markComposed(widgetId, revision = 3L)
            assertTrue(
                WidgetCompositionTracker.awaitRevision(
                    appWidgetId = widgetId,
                    targetRevision = 3L,
                    timeoutMs = 100L,
                    postPublishDelayMs = 0L,
                ),
            )
            // Lower revision does not regress the stored composed revision.
            WidgetCompositionTracker.markComposed(widgetId, revision = 1L)
            assertTrue(
                WidgetCompositionTracker.awaitRevision(
                    appWidgetId = widgetId,
                    targetRevision = 3L,
                    timeoutMs = 100L,
                    postPublishDelayMs = 0L,
                ),
            )

            // Clearing removes tracked revision state.
            WidgetCompositionTracker.clear(widgetId)
            assertFalse(
                WidgetCompositionTracker.awaitRevision(
                    appWidgetId = widgetId,
                    targetRevision = 3L,
                    timeoutMs = 40L,
                    postPublishDelayMs = 0L,
                ),
            )
        } finally {
            WidgetCompositionTracker.clear(widgetId)
        }
    }

    @Test
    fun widgetCompositionTracker_awaitsAsyncMarkComposedAndTimesOutGracefully() = runBlocking {
        val widgetId = 1002
        WidgetCompositionTracker.clear(widgetId)
        try {
            val waiter = async {
                WidgetCompositionTracker.awaitRevision(
                    appWidgetId = widgetId,
                    targetRevision = 2L,
                    timeoutMs = 1_000L,
                    postPublishDelayMs = 0L,
                )
            }
            delay(30L)
            WidgetCompositionTracker.markComposed(widgetId, revision = 1L)
            delay(30L)
            assertFalse(waiter.isCompleted)

            WidgetCompositionTracker.markComposed(widgetId, revision = 2L)
            assertTrue(waiter.await())

            // Uncomposed revision times out cleanly and returns false.
            assertFalse(
                WidgetCompositionTracker.awaitRevision(
                    appWidgetId = widgetId,
                    targetRevision = 5L,
                    timeoutMs = 40L,
                    postPublishDelayMs = 0L,
                ),
            )
        } finally {
            WidgetCompositionTracker.clear(widgetId)
        }
    }

    @Test
    fun shouldCancelStalledSessionWork_cancelsOnlyWhenEnqueuedWithoutRunningWorker() {
        fun workInfo(state: WorkInfo.State): WorkInfo = WorkInfo(
            id = java.util.UUID.randomUUID(),
            state = state,
            tags = setOf("androidx.glance.session.SessionWorker"),
        )

        assertEquals("appWidget-114", sessionUniqueWorkName(114))
        assertFalse(shouldCancelStalledSessionWork(emptyList()))
        assertFalse(shouldCancelStalledSessionWork(listOf(workInfo(WorkInfo.State.SUCCEEDED))))
        assertFalse(shouldCancelStalledSessionWork(listOf(workInfo(WorkInfo.State.CANCELLED))))
        assertFalse(shouldCancelStalledSessionWork(listOf(workInfo(WorkInfo.State.RUNNING))))
        assertFalse(
            shouldCancelStalledSessionWork(
                listOf(workInfo(WorkInfo.State.RUNNING), workInfo(WorkInfo.State.ENQUEUED)),
            ),
        )
        assertTrue(shouldCancelStalledSessionWork(listOf(workInfo(WorkInfo.State.ENQUEUED))))
    }

    @Test
    fun resolveNextPrayerBannerTextResId_returnsTomorrowOrTodayString() {
        assertEquals(R.string.widget_next_prayer_prefix, resolveNextPrayerBannerTextResId(isTomorrow = false))
        assertEquals(R.string.widget_next_prayer_tomorrow_prefix, resolveNextPrayerBannerTextResId(isTomorrow = true))
    }

    @Test
    fun readDisplayOptions_defaultToFalseAndReadStoredValues() {
        val empty = emptyPreferences()
        assertFalse(WidgetThemeState.readShowCityName(empty))
        assertFalse(WidgetThemeState.readShowRefreshButton(empty))

        val cityOnly = mutablePreferencesOf(WidgetThemeState.SHOW_CITY_NAME_KEY to true)
        assertTrue(WidgetThemeState.readShowCityName(cityOnly))
        assertFalse(WidgetThemeState.readShowRefreshButton(cityOnly))

        val refreshOnly = mutablePreferencesOf(WidgetThemeState.SHOW_REFRESH_BUTTON_KEY to true)
        assertFalse(WidgetThemeState.readShowCityName(refreshOnly))
        assertTrue(WidgetThemeState.readShowRefreshButton(refreshOnly))

        val both = mutablePreferencesOf(
            WidgetThemeState.SHOW_CITY_NAME_KEY to true,
            WidgetThemeState.SHOW_REFRESH_BUTTON_KEY to true,
        )
        assertTrue(WidgetThemeState.readShowCityName(both))
        assertTrue(WidgetThemeState.readShowRefreshButton(both))
    }

    @Test
    fun resolveWidgetHeaderMode_handlesAllCombinationsAndTiers() {
        assertEquals(
            WidgetHeaderMode.NONE,
            resolveWidgetHeaderMode(WidgetLayoutTier.STANDARD_VERTICAL, 240.dp, hasSchedule = false, showCityName = true, showRefreshButton = true),
        )
        assertEquals(
            WidgetHeaderMode.NONE,
            resolveWidgetHeaderMode(WidgetLayoutTier.STANDARD_VERTICAL, 240.dp, hasSchedule = true, showCityName = false, showRefreshButton = false),
        )
        assertEquals(
            WidgetHeaderMode.TITLE_BAR,
            resolveWidgetHeaderMode(WidgetLayoutTier.STANDARD_VERTICAL, 240.dp, hasSchedule = true, showCityName = true, showRefreshButton = false),
        )
        assertEquals(
            WidgetHeaderMode.COMPACT_REFRESH_ONLY,
            resolveWidgetHeaderMode(WidgetLayoutTier.STANDARD_VERTICAL, 240.dp, hasSchedule = true, showCityName = false, showRefreshButton = true),
        )
        assertEquals(
            WidgetHeaderMode.TITLE_BAR,
            resolveWidgetHeaderMode(WidgetLayoutTier.STANDARD_VERTICAL, 240.dp, hasSchedule = true, showCityName = true, showRefreshButton = true),
        )

        // Wide hero split >= 210dp supports header; < 210dp collapses it.
        assertEquals(
            WidgetHeaderMode.COMPACT_REFRESH_ONLY,
            resolveWidgetHeaderMode(WidgetLayoutTier.WIDE_HERO_SPLIT, 210.dp, hasSchedule = true, showCityName = false, showRefreshButton = true),
        )
        assertEquals(
            WidgetHeaderMode.NONE,
            resolveWidgetHeaderMode(WidgetLayoutTier.WIDE_HERO_SPLIT, 209.dp, hasSchedule = true, showCityName = true, showRefreshButton = true),
        )

        // Compact vertical and horizontal strip never use scaffold header mode.
        assertEquals(
            WidgetHeaderMode.NONE,
            resolveWidgetHeaderMode(WidgetLayoutTier.COMPACT_VERTICAL, 160.dp, hasSchedule = true, showCityName = true, showRefreshButton = true),
        )
        assertEquals(
            WidgetHeaderMode.NONE,
            resolveWidgetHeaderMode(WidgetLayoutTier.HORIZONTAL_STRIP, 96.dp, hasSchedule = true, showCityName = true, showRefreshButton = true),
        )
    }

    @Test
    fun shouldShowHorizontalHeader_requiresTallStripAndAtLeastOneVisibleElement() {
        assertFalse(shouldShowHorizontalHeader(totalHeight = 73.dp, showCityName = true, showRefreshButton = true))
        assertFalse(shouldShowHorizontalHeader(totalHeight = 92.dp, showCityName = false, showRefreshButton = false))
        assertTrue(shouldShowHorizontalHeader(totalHeight = 74.dp, showCityName = true, showRefreshButton = false))
        assertTrue(shouldShowHorizontalHeader(totalHeight = 74.dp, showCityName = false, showRefreshButton = true))
        assertTrue(shouldShowHorizontalHeader(totalHeight = 92.dp, showCityName = true, showRefreshButton = true))
    }

    @Test
    fun isConfigured_ignoresRevisionOnlyAndDetectsSavedConfigKeys() {
        assertFalse(WidgetThemeState.isConfigured(mutablePreferencesOf()))
        assertFalse(WidgetThemeState.isConfigured(mutablePreferencesOf(WidgetThemeState.REVISION_KEY to 3L)))
        assertTrue(WidgetThemeState.isConfigured(mutablePreferencesOf(WidgetThemeState.THEME_MODE_KEY to WidgetThemeMode.SYSTEM.name)))
        assertTrue(WidgetThemeState.isConfigured(mutablePreferencesOf(WidgetThemeState.CITY_ID_KEY to 108410)))
        assertTrue(WidgetThemeState.isConfigured(mutablePreferencesOf(WidgetThemeState.SHOW_CITY_NAME_KEY to false)))
        assertTrue(WidgetThemeState.isConfigured(mutablePreferencesOf(WidgetThemeState.SHOW_REFRESH_BUTTON_KEY to false)))
    }
}
