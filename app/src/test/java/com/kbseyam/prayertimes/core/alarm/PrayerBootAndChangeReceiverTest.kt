package com.kbseyam.prayertimes.core.alarm

import android.app.AlarmManager
import android.content.Intent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerBootAndChangeReceiverTest {

    @Test
    fun `isSupportedAction accepts boot, time, locale, package replace, and exact alarm state change`() {
        assertTrue(PrayerBootAndChangeReceiver.isSupportedAction(Intent.ACTION_BOOT_COMPLETED))
        assertTrue(PrayerBootAndChangeReceiver.isSupportedAction(Intent.ACTION_TIMEZONE_CHANGED))
        assertTrue(PrayerBootAndChangeReceiver.isSupportedAction(Intent.ACTION_TIME_CHANGED))
        assertTrue(PrayerBootAndChangeReceiver.isSupportedAction(Intent.ACTION_LOCALE_CHANGED))
        assertTrue(PrayerBootAndChangeReceiver.isSupportedAction(Intent.ACTION_MY_PACKAGE_REPLACED))
        assertTrue(
            PrayerBootAndChangeReceiver.isSupportedAction(
                AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            ),
        )
        assertFalse(PrayerBootAndChangeReceiver.isSupportedAction("com.example.UNRELATED_ACTION"))
    }
}
