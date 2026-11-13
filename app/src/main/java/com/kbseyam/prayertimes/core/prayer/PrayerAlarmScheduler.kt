package com.kbseyam.prayertimes.core.prayer

import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType

interface PrayerAlarmScheduler {
    fun scheduleAlarms(schedule: DailyPrayerSchedule)
    fun schedulePrayerAlarm(prayerItem: PrayerItem, locationName: String)
    fun cancelPrayerAlarm(prayerType: PrayerType)
    fun cancelAlarms()
}
