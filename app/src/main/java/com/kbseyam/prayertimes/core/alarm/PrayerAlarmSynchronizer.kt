package com.kbseyam.prayertimes.core.alarm

interface PrayerAlarmSynchronizer {
    suspend fun syncAlarms(clearExisting: Boolean = false)
}
