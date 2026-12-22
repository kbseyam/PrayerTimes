package com.kbseyam.prayertimes.core.alarm

import android.content.Context
import android.content.Intent

interface PrayerNotificationIntentFactory {
    fun createOpenPrayerTimesIntent(context: Context): Intent
}
