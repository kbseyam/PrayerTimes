package com.kbseyam.prayertimes.core.alarm


import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import org.junit.Assert.assertEquals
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

    @Test
    fun `buildAlarmSchedulePlan cancels past and disabled prayers and missing tomorrow schedule`() {
        val now = Instant.parse("2026-12-04T10:00:00Z")
        val today = LocalDate.of(2026, 12, 4)
        val todaySchedule = DailyPrayerSchedule(
            date = today,
            hijrahDate = null,
            hijriDateFormatted = "14 Ramadan 1447 AH",
            locationData = LocationData.MAKKAH_DEFAULT,
            prayers = listOf(
                // Already passed in new city -> must be cancelled
                PrayerItem(PrayerType.FAJR, now.minusSeconds(3600), LocalTime.of(5, 0), isNotificationEnabled = true),
                // Disabled -> must be cancelled
                PrayerItem(PrayerType.DHUHR, now.plusSeconds(3600), LocalTime.of(12, 0), isNotificationEnabled = false),
                // Upcoming & enabled -> must be scheduled
                PrayerItem(PrayerType.ASR, now.plusSeconds(7200), LocalTime.of(15, 0), isNotificationEnabled = true),
            ),
            currentPrayer = null,
            nextPrayer = null,
            timeRemainingToNext = null,
        )

        val plan = PrayerAlarmSchedulerImpl.buildAlarmSchedulePlan(
            todaySchedule = todaySchedule,
            tomorrowSchedule = null,
            todayLocationName = "Makkah",
            tomorrowLocationName = null,
            now = now,
        )

        assertEquals(listOf(PrayerType.ASR.ordinal), plan.alarmsToSchedule.map { it.requestCode })
        assertTrue(plan.requestCodesToCancel.contains(PrayerType.FAJR.ordinal))
        assertTrue(plan.requestCodesToCancel.contains(PrayerType.DHUHR.ordinal))
        assertTrue(plan.requestCodesToCancel.contains(PrayerType.SUNRISE.ordinal))
        for (type in PrayerType.entries) {
            assertTrue(
                plan.requestCodesToCancel.contains(
                    PrayerAlarmSchedulerImpl.TOMORROW_REQUEST_CODE_OFFSET + type.ordinal
                )
            )
        }
    }

    @Test
    fun `buildAlarmSchedulePlan schedules upcoming enabled today and tomorrow prayers`() {
        val now = Instant.parse("2026-12-04T10:00:00Z")
        val today = LocalDate.of(2026, 12, 4)
        val todaySchedule = DailyPrayerSchedule(
            date = today,
            hijrahDate = null,
            hijriDateFormatted = "14 Ramadan 1447 AH",
            locationData = LocationData.MAKKAH_DEFAULT,
            prayers = listOf(
                PrayerItem(PrayerType.MAGHRIB, now.plusSeconds(3600), LocalTime.of(18, 0), isNotificationEnabled = true),
            ),
            currentPrayer = null,
            nextPrayer = null,
            timeRemainingToNext = null,
        )
        val tomorrowSchedule = DailyPrayerSchedule(
            date = today.plusDays(1),
            hijrahDate = null,
            hijriDateFormatted = "15 Ramadan 1447 AH",
            locationData = LocationData.MAKKAH_DEFAULT,
            prayers = listOf(
                PrayerItem(PrayerType.FAJR, now.plusSeconds(36000), LocalTime.of(5, 0), isNotificationEnabled = true),
                PrayerItem(PrayerType.SUNRISE, now.plusSeconds(40000), LocalTime.of(6, 20), isNotificationEnabled = false),
            ),
            currentPrayer = null,
            nextPrayer = null,
            timeRemainingToNext = null,
        )

        val plan = PrayerAlarmSchedulerImpl.buildAlarmSchedulePlan(
            todaySchedule = todaySchedule,
            tomorrowSchedule = tomorrowSchedule,
            todayLocationName = "Riyadh",
            tomorrowLocationName = "Riyadh",
            now = now,
        )

        assertEquals(
            listOf(
                PrayerType.MAGHRIB.ordinal,
                PrayerAlarmSchedulerImpl.TOMORROW_REQUEST_CODE_OFFSET + PrayerType.FAJR.ordinal,
            ),
            plan.alarmsToSchedule.map { it.requestCode }
        )
        assertTrue(
            plan.requestCodesToCancel.contains(
                PrayerAlarmSchedulerImpl.TOMORROW_REQUEST_CODE_OFFSET + PrayerType.SUNRISE.ordinal
            )
        )
    }

    @Test
    fun `scheduleExactWithFallback runs exact when allowed and skips inexact`() {
        var exactCalled = false
        var inexactCalled = false

        PrayerAlarmSchedulerImpl.scheduleExactWithFallback(
            canScheduleExact = true,
            scheduleExact = { exactCalled = true },
            scheduleInexact = { inexactCalled = true },
        )

        assertTrue(exactCalled)
        assertEquals(false, inexactCalled)
    }

    @Test
    fun `scheduleExactWithFallback falls back to inexact when SecurityException is thrown`() {
        var inexactCalled = false

        PrayerAlarmSchedulerImpl.scheduleExactWithFallback(
            canScheduleExact = true,
            scheduleExact = { throw SecurityException("Exact alarm permission revoked") },
            scheduleInexact = { inexactCalled = true },
        )

        assertTrue(inexactCalled)
    }

    @Test
    fun `scheduleExactWithFallback runs inexact directly when exact alarms are not allowed`() {
        var exactCalled = false
        var inexactCalled = false

        PrayerAlarmSchedulerImpl.scheduleExactWithFallback(
            canScheduleExact = false,
            scheduleExact = { exactCalled = true },
            scheduleInexact = { inexactCalled = true },
        )

        assertEquals(false, exactCalled)
        assertTrue(inexactCalled)
    }

    @Test
    fun `buildAlarmSchedulePlan marks Friday Dhuhr as Jumuah and Thursday Dhuhr as non-Jumuah`() {
        // 2026-12-03 is Thursday; 2026-12-04 is Friday
        val now = Instant.parse("2026-12-03T08:00:00Z")
        val thursday = LocalDate.of(2026, 12, 3)
        val friday = LocalDate.of(2026, 12, 4)

        val todaySchedule = DailyPrayerSchedule(
            date = thursday,
            hijrahDate = null,
            hijriDateFormatted = "23 Jumada II 1448 AH",
            locationData = LocationData.MAKKAH_DEFAULT,
            prayers = listOf(
                PrayerItem(PrayerType.DHUHR, now.plusSeconds(3600), LocalTime.of(12, 0), isNotificationEnabled = true),
            ),
            currentPrayer = null,
            nextPrayer = null,
            timeRemainingToNext = null,
        )
        val tomorrowSchedule = DailyPrayerSchedule(
            date = friday,
            hijrahDate = null,
            hijriDateFormatted = "24 Jumada II 1448 AH",
            locationData = LocationData.MAKKAH_DEFAULT,
            prayers = listOf(
                PrayerItem(PrayerType.DHUHR, now.plusSeconds(90000), LocalTime.of(12, 0), isNotificationEnabled = true),
            ),
            currentPrayer = null,
            nextPrayer = null,
            timeRemainingToNext = null,
        )

        val plan = PrayerAlarmSchedulerImpl.buildAlarmSchedulePlan(
            todaySchedule = todaySchedule,
            tomorrowSchedule = tomorrowSchedule,
            todayLocationName = "Makkah",
            tomorrowLocationName = "Makkah",
            now = now,
        )

        val todayDhuhr = plan.alarmsToSchedule.first { !it.isTomorrow }
        val tomorrowDhuhr = plan.alarmsToSchedule.first { it.isTomorrow }
        assertEquals(false, todayDhuhr.isJumuah)
        assertEquals(true, tomorrowDhuhr.isJumuah)
    }
}
