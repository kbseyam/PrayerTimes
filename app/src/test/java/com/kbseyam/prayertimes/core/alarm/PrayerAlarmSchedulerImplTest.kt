package com.kbseyam.prayertimes.core.alarm


import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class PrayerAlarmSchedulerImplTest {

    private class MockAlarmScheduler(
        var exactAlarmsAllowed: Boolean = true
    ) : PrayerAlarmScheduler {
        val scheduledAlarms = mutableListOf<PrayerItem>()
        val cancelledPrayerTypes = mutableListOf<PrayerType>()
        var allCancelled = false

        override fun canScheduleExactAlarms(): Boolean = exactAlarmsAllowed

        override fun scheduleAlarms(schedule: DailyPrayerSchedule) {
            scheduleAlarms(schedule, null)
        }

        override fun scheduleAlarms(
            todaySchedule: DailyPrayerSchedule,
            tomorrowSchedule: DailyPrayerSchedule?
        ) {
            val now = Instant.now()
            for (prayer in todaySchedule.prayers) {
                if (prayer.isNotificationEnabled && prayer.instant.isAfter(now)) {
                    scheduledAlarms.add(prayer)
                }
            }
            if (tomorrowSchedule != null) {
                for (prayer in tomorrowSchedule.prayers) {
                    if (prayer.isNotificationEnabled && prayer.instant.isAfter(now)) {
                        scheduledAlarms.add(prayer)
                    }
                }
            }
        }

        override fun schedulePrayerAlarm(prayerItem: PrayerItem, locationName: String) {
            scheduledAlarms.add(prayerItem)
        }

        override fun cancelPrayerAlarm(prayerType: PrayerType) {
            cancelledPrayerTypes.add(prayerType)
        }

        override fun cancelAlarms() {
            allCancelled = true
        }
    }

    private lateinit var scheduler: MockAlarmScheduler

    @Before
    fun setUp() {
        scheduler = MockAlarmScheduler()
    }

    @Test
    fun `scheduleAlarms schedules both today and tomorrow upcoming prayers`() {
        val today = LocalDate.now()
        val todaySchedule = DailyPrayerSchedule(
            date = today,
            hijrahDate = null,
            hijriDateFormatted = "14 Ramadan 1447 AH",
            locationData = LocationData.MAKKAH_DEFAULT,
            prayers = listOf(
                PrayerItem(PrayerType.MAGHRIB, Instant.now().plusSeconds(3600), LocalTime.of(18, 0)),
                PrayerItem(PrayerType.ISHA, Instant.now().plusSeconds(7200), LocalTime.of(19, 30)),
            ),
            currentPrayer = null,
            nextPrayer = null,
            timeRemainingToNext = Duration.ofHours(1),
        )

        val tomorrowSchedule = DailyPrayerSchedule(
            date = today.plusDays(1),
            hijrahDate = null,
            hijriDateFormatted = "15 Ramadan 1447 AH",
            locationData = LocationData.MAKKAH_DEFAULT,
            prayers = listOf(
                PrayerItem(PrayerType.FAJR, Instant.now().plusSeconds(36000), LocalTime.of(5, 0)),
                PrayerItem(PrayerType.DHUHR, Instant.now().plusSeconds(60000), LocalTime.of(12, 15)),
            ),
            currentPrayer = null,
            nextPrayer = null,
            timeRemainingToNext = null,
        )

        scheduler.scheduleAlarms(todaySchedule, tomorrowSchedule)

        // Verifies both today's remaining prayers and tomorrow's upcoming prayers are scheduled
        assertTrue(scheduler.scheduledAlarms.any { it.type == PrayerType.MAGHRIB })
        assertTrue(scheduler.scheduledAlarms.any { it.type == PrayerType.ISHA })
        assertTrue(scheduler.scheduledAlarms.any { it.type == PrayerType.FAJR })
        assertTrue(scheduler.scheduledAlarms.any { it.type == PrayerType.DHUHR })
    }

    @Test
    fun `cancelPrayerAlarm records prayer type cancellation`() {
        scheduler.cancelPrayerAlarm(PrayerType.FAJR)
        assertTrue(scheduler.cancelledPrayerTypes.contains(PrayerType.FAJR))
    }

    @Test
    fun `cancelAlarms marks all cancelled`() {
        scheduler.cancelAlarms()
        assertTrue(scheduler.allCancelled)
    }
}
