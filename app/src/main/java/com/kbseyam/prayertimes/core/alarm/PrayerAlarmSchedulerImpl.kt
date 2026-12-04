package com.kbseyam.prayertimes.core.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrayerAlarmSchedulerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val alarmManager: AlarmManager
) : PrayerAlarmScheduler {

    override fun canScheduleExactAlarms(): Boolean {
        return alarmManager.canScheduleExactAlarms()
    }

    override fun scheduleAlarms(schedule: DailyPrayerSchedule) {
        scheduleAlarms(schedule, null)
    }

    override fun scheduleAlarms(
        todaySchedule: DailyPrayerSchedule,
        tomorrowSchedule: DailyPrayerSchedule?
    ) {
        val now = Instant.now()
        // 1. Schedule remaining prayers for today
        for (prayer in todaySchedule.prayers) {
            if (prayer.isNotificationEnabled && prayer.instant.isAfter(now)) {
                schedulePrayerAlarm(prayer, todaySchedule.locationData.getLocalizedCityName(context), isTomorrow = false)
            } else if (!prayer.isNotificationEnabled) {
                cancelAlarmForCode(prayer.type.ordinal)
            }
        }

        // 2. Schedule upcoming prayers for tomorrow (if provided)
        tomorrowSchedule?.let { schedule ->
            for (prayer in schedule.prayers) {
                if (prayer.isNotificationEnabled && prayer.instant.isAfter(now)) {
                    schedulePrayerAlarm(prayer, schedule.locationData.getLocalizedCityName(context), isTomorrow = true)
                } else if (!prayer.isNotificationEnabled) {
                    cancelAlarmForCode(TOMORROW_REQUEST_CODE_OFFSET + prayer.type.ordinal)
                }
            }
        }
    }

    override fun schedulePrayerAlarm(prayerItem: PrayerItem, locationName: String) {
        schedulePrayerAlarm(prayerItem, locationName, isTomorrow = false)
    }

    override fun schedulePrayerAlarm(
        prayerItem: PrayerItem,
        locationName: String,
        isTomorrow: Boolean
    ) {
        if (!prayerItem.instant.isAfter(Instant.now())) {
            return
        }

        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TYPE, prayerItem.type.name)
            putExtra(PrayerAlarmReceiver.EXTRA_LOCATION_NAME, locationName)
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME_MILLIS, prayerItem.instant.toEpochMilli())
        }

        val requestCode = if (isTomorrow) {
            TOMORROW_REQUEST_CODE_OFFSET + prayerItem.type.ordinal
        } else {
            prayerItem.type.ordinal
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerTimeMillis = prayerItem.instant.toEpochMilli()

        if (canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTimeMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTimeMillis,
                pendingIntent
            )
        }
    }

    override fun cancelPrayerAlarm(prayerType: PrayerType) {
        cancelAlarmForCode(prayerType.ordinal)
        cancelAlarmForCode(TOMORROW_REQUEST_CODE_OFFSET + prayerType.ordinal)
    }

    private fun cancelAlarmForCode(requestCode: Int) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    override fun cancelAlarms() {
        for (type in PrayerType.entries) {
            cancelPrayerAlarm(type)
        }
    }

    companion object {
        const val TOMORROW_REQUEST_CODE_OFFSET = 100
    }
}
