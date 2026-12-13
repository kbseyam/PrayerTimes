package com.kbseyam.prayertimes.core.alarm

import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.UserLocation
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.core.prayer.HijriOffsetProvider
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate

class PrayerAlarmSynchronizerImplTest {

    // 2026-12-04T10:00:00Z = 13:00 in Riyadh, 05:00 in New York
    private val fixedInstant = Instant.parse("2026-12-04T10:00:00Z")
    private val fixedClock = Clock.fixed(fixedInstant, ZoneOffset.UTC)

    private lateinit var currentPreferences: UserPreferences
    private lateinit var scheduler: RecordingPrayerAlarmScheduler
    private lateinit var synchronizer: PrayerAlarmSynchronizerImpl

    @Before
    fun setUp() {
        currentPreferences = UserPreferences(
            userLocation = UserLocation.MAKKAH_DEFAULT,
            locationData = UserLocation.MAKKAH_DEFAULT.toLocationData(),
            isNotificationEnabled = true,
        )
        scheduler = RecordingPrayerAlarmScheduler()
        val hijriOffsetProvider = object : HijriOffsetProvider {
            override fun getHijrahDate(localDate: LocalDate, offsetDays: Int): HijrahDate {
                return HijrahChronology.INSTANCE.date(localDate.plusDays(offsetDays.toLong()))
            }

            override fun getFormattedHijriDate(localDate: LocalDate, offsetDays: Int): String = "1447 AH"
        }
        val calculator = PrayerCalculator(hijriOffsetProvider)
        synchronizer = PrayerAlarmSynchronizerImpl(
            getUserPreferences = { currentPreferences },
            prayerCalculator = calculator,
            prayerAlarmScheduler = scheduler,
            clock = fixedClock,
            ioDispatcher = Dispatchers.Unconfined,
        )
    }

    @Test
    fun `syncAlarms with clearExisting cancels old city alarms before scheduling new city`() = runBlocking {
        val newYork = UserLocation(
            cityNameAr = null,
            cityNameEn = "New York",
            countryCode = "US",
            latitude = 40.7128,
            longitude = -74.0060,
            elevation = 10,
            timeZoneId = "America/New_York",
            isAutoGps = false,
        )
        currentPreferences = currentPreferences.copy(
            userLocation = newYork,
            locationData = newYork.toLocationData(),
        )

        synchronizer.syncAlarms(clearExisting = true)

        assertEquals(listOf("cancelAlarms", "scheduleAlarms"), scheduler.events)
        val (todaySchedule, tomorrowSchedule) = scheduler.scheduledPairs.single()
        assertEquals("New York", todaySchedule.locationData.cityName)
        assertEquals(LocalDate.of(2026, 12, 4), todaySchedule.date)
        assertEquals(LocalDate.of(2026, 12, 5), tomorrowSchedule?.date)
    }

    @Test
    fun `syncAlarms when master notifications disabled cancels alarms and schedules nothing`() = runBlocking {
        currentPreferences = currentPreferences.copy(isNotificationEnabled = false)

        synchronizer.syncAlarms(clearExisting = true)

        assertEquals(listOf("cancelAlarms"), scheduler.events)
        assertTrue(scheduler.scheduledPairs.isEmpty())
    }

    @Test
    fun `syncAlarms without clearExisting still cancels alarms if master notifications disabled`() = runBlocking {
        currentPreferences = currentPreferences.copy(isNotificationEnabled = false)

        synchronizer.syncAlarms(clearExisting = false)

        assertEquals(listOf("cancelAlarms"), scheduler.events)
        assertTrue(scheduler.scheduledPairs.isEmpty())
    }

    @Test
    fun `syncAlarms skips redundant schedule when state snapshot is unchanged`() = runBlocking {
        synchronizer.syncAlarms(clearExisting = true)
        synchronizer.syncAlarms(clearExisting = false)

        assertEquals(listOf("cancelAlarms", "scheduleAlarms"), scheduler.events)
        assertEquals(1, scheduler.scheduledPairs.size)
    }

    @Test
    fun `syncAlarms reschedules when isJumuahNotificationEnabled changes`() = runBlocking {
        // 2026-12-04 is Friday
        currentPreferences = currentPreferences.copy(
            disabledPrayerNotifications = setOf(PrayerType.DHUHR),
            isJumuahNotificationEnabled = true,
        )
        synchronizer.syncAlarms(clearExisting = false)

        val initialFridayDhuhr = scheduler.scheduledPairs.last().first.prayers.first { it.type == PrayerType.DHUHR }
        assertTrue(initialFridayDhuhr.isNotificationEnabled)

        currentPreferences = currentPreferences.copy(isJumuahNotificationEnabled = false)
        synchronizer.syncAlarms(clearExisting = false)

        assertEquals(2, scheduler.scheduledPairs.size)
        val updatedFridayDhuhr = scheduler.scheduledPairs.last().first.prayers.first { it.type == PrayerType.DHUHR }
        assertEquals(false, updatedFridayDhuhr.isNotificationEnabled)
    }
}

private class RecordingPrayerAlarmScheduler : PrayerAlarmScheduler {
    val events = mutableListOf<String>()
    val scheduledPairs = mutableListOf<Pair<DailyPrayerSchedule, DailyPrayerSchedule?>>()

    override fun scheduleAlarms(schedule: DailyPrayerSchedule) {
        scheduleAlarms(schedule, null)
    }

    override fun scheduleAlarms(
        todaySchedule: DailyPrayerSchedule,
        tomorrowSchedule: DailyPrayerSchedule?,
    ) {
        events += "scheduleAlarms"
        scheduledPairs += todaySchedule to tomorrowSchedule
    }

    override fun schedulePrayerAlarm(prayerItem: PrayerItem, locationName: String) {}
    override fun cancelPrayerAlarm(prayerType: PrayerType) {}

    override fun cancelAlarms() {
        events += "cancelAlarms"
    }

    override fun canScheduleExactAlarms(): Boolean = true
}
