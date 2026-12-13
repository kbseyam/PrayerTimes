package com.kbseyam.prayertimes.core.alarm

import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.PrayerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class PrayerAlarmReceiverTest {

    @Test
    fun `sunrise uses dedicated sunrise notification strings without prayer wording`() {
        val spec = PrayerAlarmReceiver.resolveNotificationMessageSpec(PrayerType.SUNRISE)

        assertEquals(R.string.sunrise_notification_title, spec.titleResId)
        assertEquals(R.string.sunrise_notification_text, spec.textResId)
        assertFalse(spec.includesNameArg)
    }

    @Test
    fun `actual prayers use prayer notification strings`() {
        val actualPrayers = PrayerType.entries.filter { it.isActualPrayer }

        assertEquals(5, actualPrayers.size)
        actualPrayers.forEach { prayerType ->
            val spec = PrayerAlarmReceiver.resolveNotificationMessageSpec(prayerType)
            assertEquals(R.string.prayer_notification_title, spec.titleResId)
            assertEquals(R.string.prayer_notification_text, spec.textResId)
            assertTrue(spec.includesNameArg)
        }
    }

    @Test
    fun `notifySafely returns true when notification succeeds`() {
        var invoked = false

        val result = PrayerAlarmReceiver.notifySafely {
            invoked = true
        }

        assertTrue(invoked)
        assertTrue(result)
    }

    @Test
    fun `notifySafely catches SecurityException and returns false`() {
        val result = PrayerAlarmReceiver.notifySafely {
            throw SecurityException("POST_NOTIFICATIONS revoked")
        }

        assertFalse(result)
    }

    @Test
    fun `resolvePrayerDisplayNameResId returns Jumuah when DHUHR has isJumuahExtra true`() {
        assertEquals(
            R.string.prayer_jumuah,
            PrayerAlarmReceiver.resolvePrayerDisplayNameResId(
                prayerType = PrayerType.DHUHR,
                isJumuahExtra = true,
            ),
        )
        assertEquals(
            R.string.prayer_dhuhr,
            PrayerAlarmReceiver.resolvePrayerDisplayNameResId(
                prayerType = PrayerType.DHUHR,
                isJumuahExtra = false,
            ),
        )
        assertEquals(
            R.string.prayer_asr,
            PrayerAlarmReceiver.resolvePrayerDisplayNameResId(
                prayerType = PrayerType.ASR,
                isJumuahExtra = true,
            ),
        )
    }

    @Test
    fun `resolvePrayerDisplayNameResId falls back to prayerTimeMillis day of week when extra is absent`() {
        val fridayNoonUtc = Instant.parse("2026-12-04T12:00:00Z").toEpochMilli()
        val thursdayNoonUtc = Instant.parse("2026-12-03T12:00:00Z").toEpochMilli()

        assertEquals(
            R.string.prayer_jumuah,
            PrayerAlarmReceiver.resolvePrayerDisplayNameResId(
                prayerType = PrayerType.DHUHR,
                isJumuahExtra = null,
                prayerTimeMillis = fridayNoonUtc,
                zoneId = ZoneOffset.UTC,
            ),
        )
        assertEquals(
            R.string.prayer_dhuhr,
            PrayerAlarmReceiver.resolvePrayerDisplayNameResId(
                prayerType = PrayerType.DHUHR,
                isJumuahExtra = null,
                prayerTimeMillis = thursdayNoonUtc,
                zoneId = ZoneOffset.UTC,
            ),
        )
    }
}
