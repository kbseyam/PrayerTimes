package com.kbseyam.prayertimes.core.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCityName
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrayerAlarmSchedulerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val alarmManager: AlarmManager,
    private val clock: Clock,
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
        val plan = buildAlarmSchedulePlan(
            todaySchedule = todaySchedule,
            tomorrowSchedule = tomorrowSchedule,
            todayLocationName = todaySchedule.locationData.getLocalizedCityName(context),
            tomorrowLocationName = tomorrowSchedule?.locationData?.getLocalizedCityName(context),
            now = clock.instant(),
        )
        plan.requestCodesToCancel.forEach(::cancelAlarmForCode)
        plan.alarmsToSchedule.forEach { alarm ->
            schedulePrayerAlarm(
                prayerItem = alarm.prayerItem,
                locationName = alarm.locationName,
                isTomorrow = alarm.isTomorrow,
                isJumuah = alarm.isJumuah,
            )
        }
    }

    override fun schedulePrayerAlarm(prayerItem: PrayerItem, locationName: String) {
        schedulePrayerAlarm(prayerItem, locationName, isTomorrow = false, isJumuah = false)
    }

    override fun schedulePrayerAlarm(
        prayerItem: PrayerItem,
        locationName: String,
        isTomorrow: Boolean
    ) {
        schedulePrayerAlarm(prayerItem, locationName, isTomorrow = isTomorrow, isJumuah = false)
    }

    override fun schedulePrayerAlarm(
        prayerItem: PrayerItem,
        locationName: String,
        isTomorrow: Boolean,
        isJumuah: Boolean,
    ) {
        if (!prayerItem.instant.isAfter(clock.instant())) {
            return
        }

        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = PrayerAlarmReceiver.ACTION_PRAYER_ALARM
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TYPE, prayerItem.type.name)
            putExtra(PrayerAlarmReceiver.EXTRA_LOCATION_NAME, locationName)
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME_MILLIS, prayerItem.instant.toEpochMilli())
            putExtra(PrayerAlarmReceiver.EXTRA_IS_JUMUAH, isJumuah)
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

        scheduleExactWithFallback(
            canScheduleExact = canScheduleExactAlarms(),
            scheduleExact = {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTimeMillis,
                    pendingIntent
                )
            },
            scheduleInexact = {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTimeMillis,
                    pendingIntent
                )
            },
        )
    }

    override fun cancelPrayerAlarm(prayerType: PrayerType) {
        cancelAlarmForCode(prayerType.ordinal)
        cancelAlarmForCode(TOMORROW_REQUEST_CODE_OFFSET + prayerType.ordinal)
    }

    private fun cancelAlarmForCode(requestCode: Int) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = PrayerAlarmReceiver.ACTION_PRAYER_ALARM
        }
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

        internal data class PlannedPrayerAlarm(
            val requestCode: Int,
            val prayerItem: PrayerItem,
            val locationName: String,
            val isTomorrow: Boolean,
            val isJumuah: Boolean = false,
        )

        internal data class AlarmSchedulePlan(
            val alarmsToSchedule: List<PlannedPrayerAlarm>,
            val requestCodesToCancel: List<Int>,
        )

        internal fun buildAlarmSchedulePlan(
            todaySchedule: DailyPrayerSchedule,
            tomorrowSchedule: DailyPrayerSchedule?,
            todayLocationName: String,
            tomorrowLocationName: String?,
            now: Instant,
        ): AlarmSchedulePlan {
            val alarmsToSchedule = mutableListOf<PlannedPrayerAlarm>()
            val requestCodesToCancel = mutableListOf<Int>()

            val isTodayFriday = todaySchedule.date.dayOfWeek == DayOfWeek.FRIDAY
            val todayByType = todaySchedule.prayers.associateBy { it.type }
            for (type in PrayerType.entries) {
                val requestCode = type.ordinal
                val prayer = todayByType[type]
                if (prayer != null && prayer.isNotificationEnabled && prayer.instant.isAfter(now)) {
                    alarmsToSchedule += PlannedPrayerAlarm(
                        requestCode = requestCode,
                        prayerItem = prayer,
                        locationName = todayLocationName,
                        isTomorrow = false,
                        isJumuah = (type == PrayerType.DHUHR) && isTodayFriday,
                    )
                } else {
                    requestCodesToCancel += requestCode
                }
            }

            val isTomorrowFriday = tomorrowSchedule?.date?.dayOfWeek == DayOfWeek.FRIDAY
            val tomorrowByType = tomorrowSchedule?.prayers?.associateBy { it.type }.orEmpty()
            val resolvedTomorrowLocation = tomorrowLocationName ?: todayLocationName
            for (type in PrayerType.entries) {
                val requestCode = TOMORROW_REQUEST_CODE_OFFSET + type.ordinal
                val prayer = tomorrowByType[type]
                if (prayer != null && prayer.isNotificationEnabled && prayer.instant.isAfter(now)) {
                    alarmsToSchedule += PlannedPrayerAlarm(
                        requestCode = requestCode,
                        prayerItem = prayer,
                        locationName = resolvedTomorrowLocation,
                        isTomorrow = true,
                        isJumuah = (type == PrayerType.DHUHR) && isTomorrowFriday,
                    )
                } else {
                    requestCodesToCancel += requestCode
                }
            }

            return AlarmSchedulePlan(
                alarmsToSchedule = alarmsToSchedule,
                requestCodesToCancel = requestCodesToCancel,
            )
        }

        internal fun scheduleExactWithFallback(
            canScheduleExact: Boolean,
            scheduleExact: () -> Unit,
            scheduleInexact: () -> Unit,
        ) {
            if (canScheduleExact) {
                try {
                    scheduleExact()
                } catch (_: SecurityException) {
                    scheduleInexact()
                }
            } else {
                scheduleInexact()
            }
        }
    }
}
