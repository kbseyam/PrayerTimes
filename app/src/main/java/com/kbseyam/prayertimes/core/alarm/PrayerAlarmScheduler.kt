package com.kbseyam.prayertimes.core.alarm

import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType

interface PrayerAlarmScheduler {
    fun scheduleAlarms(schedule: DailyPrayerSchedule)
    fun scheduleAlarms(todaySchedule: DailyPrayerSchedule, tomorrowSchedule: DailyPrayerSchedule?) {
        scheduleAlarms(todaySchedule)
    }
    fun schedulePrayerAlarm(prayerItem: PrayerItem, locationName: String)
    fun schedulePrayerAlarm(prayerItem: PrayerItem, locationName: String, isTomorrow: Boolean) {
        schedulePrayerAlarm(prayerItem, locationName)
    }
    fun schedulePrayerAlarm(
        prayerItem: PrayerItem,
        locationName: String,
        isTomorrow: Boolean,
        isJumuah: Boolean,
    ) {
        schedulePrayerAlarm(prayerItem, locationName, isTomorrow)
    }
    fun cancelPrayerAlarm(prayerType: PrayerType)
    fun cancelAlarms()
    fun canScheduleExactAlarms(): Boolean
}
