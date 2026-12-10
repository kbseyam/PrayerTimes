package com.kbseyam.prayertimes.core.alarm

import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.PrayerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
