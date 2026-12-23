package com.kbseyam.prayertimes.core.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.data.WidgetRefresher
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.model.nameResId
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class PrayerAlarmReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface AlarmReceiverEntryPoint {
        fun prayerAlarmSynchronizer(): PrayerAlarmSynchronizer
        fun widgetUpdater(): WidgetRefresher
        fun notificationIntentFactory(): PrayerNotificationIntentFactory
        @IoDispatcher fun ioDispatcher(): CoroutineDispatcher
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_PRAYER_ALARM) return
        val prayerTypeName = intent.getStringExtra(EXTRA_PRAYER_TYPE) ?: return
        val rawLocationName = intent.getStringExtra(EXTRA_LOCATION_NAME)
        val locationName = rawLocationName.takeIf { !it.isNullOrBlank() }
            ?: context.getString(R.string.unknown_city)

        val prayerType = try {
            PrayerType.valueOf(prayerTypeName)
        } catch (_: IllegalArgumentException) {
            return
        }

        val isJumuahExtra = if (intent.hasExtra(EXTRA_IS_JUMUAH)) {
            intent.getBooleanExtra(EXTRA_IS_JUMUAH, false)
        } else {
            null
        }
        val prayerTimeMillis = intent.getLongExtra(EXTRA_PRAYER_TIME_MILLIS, -1L)

        showPrayerNotification(
            context = context,
            prayerType = prayerType,
            locationName = locationName,
            isJumuahExtra = isJumuahExtra,
            prayerTimeMillis = prayerTimeMillis,
        )
        rescheduleUpcomingAlarms(context)
    }

    private fun rescheduleUpcomingAlarms(context: Context) {
        val pendingResult = goAsync()
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            AlarmReceiverEntryPoint::class.java,
        )

        val alarmSynchronizer = entryPoint.prayerAlarmSynchronizer()
        val widgetUpdater = entryPoint.widgetUpdater()
        val dispatcher = entryPoint.ioDispatcher()

        CoroutineScope(dispatcher).launch {
            try {
                withTimeoutOrNull(GO_ASYNC_TIMEOUT) {
                    try {
                        widgetUpdater.updateWidget()
                    } catch (_: Exception) {
                    }

                    alarmSynchronizer.syncAlarms()
                }
            } catch (_: Exception) {
                // Silently finish if data not available
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showPrayerNotification(
        context: Context,
        prayerType: PrayerType,
        locationName: String,
        isJumuahExtra: Boolean?,
        prayerTimeMillis: Long,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissionCheck = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            )
            if (permissionCheck != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        createNotificationChannel(context, notificationManager)

        val prayerNameResId = resolvePrayerDisplayNameResId(
            prayerType = prayerType,
            isJumuahExtra = isJumuahExtra,
            prayerTimeMillis = prayerTimeMillis,
        )
        val prayerName = context.getString(prayerNameResId)
        val spec = resolveNotificationMessageSpec(prayerType)

        val title = if (spec.includesNameArg) {
            context.getString(spec.titleResId, prayerName)
        } else {
            context.getString(spec.titleResId)
        }
        val message = if (spec.includesNameArg) {
            context.getString(spec.textResId, prayerName, locationName)
        } else {
            context.getString(spec.textResId, locationName)
        }

        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            AlarmReceiverEntryPoint::class.java,
        )
        val mainActivityIntent = entryPoint.notificationIntentFactory()
            .createOpenPrayerTimesIntent(context)

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_REQUEST_CODE_BASE + prayerType.ordinal,
            mainActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setSound(defaultSoundUri)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pendingIntent)
            .build()

        notifySafely {
            notificationManager.notify(NOTIFICATION_ID_BASE + prayerType.ordinal, notification)
        }
    }

    private fun createNotificationChannel(context: Context, notificationManager: NotificationManager) {
        val channelName = context.getString(R.string.prayer_notification_channel_name)
        val channelDesc = context.getString(R.string.prayer_notification_channel_desc)
        val importance = NotificationManager.IMPORTANCE_HIGH
        val channel = NotificationChannel(CHANNEL_ID, channelName, importance).apply {
            description = channelDesc
            enableVibration(true)
        }
        notificationManager.createNotificationChannel(channel)
    }

    companion object {
        const val ACTION_PRAYER_ALARM = "com.kbseyam.prayertimes.ACTION_PRAYER_ALARM"
        const val CHANNEL_ID = "prayer_adhan_channel"
        const val EXTRA_PRAYER_TYPE = "extra_prayer_type"
        const val EXTRA_LOCATION_NAME = "extra_location_name"
        const val EXTRA_PRAYER_TIME_MILLIS = "extra_prayer_time_millis"
        const val EXTRA_IS_JUMUAH = "extra_is_jumuah"

        internal val GO_ASYNC_TIMEOUT: Duration = 8.seconds
        private const val NOTIFICATION_REQUEST_CODE_BASE = 1000
        private const val NOTIFICATION_ID_BASE = 2000

        internal fun resolvePrayerDisplayNameResId(
            prayerType: PrayerType,
            isJumuahExtra: Boolean? = null,
            prayerTimeMillis: Long = -1L,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): Int {
            if (prayerType == PrayerType.DHUHR) {
                val isFriday = isJumuahExtra ?: run {
                    val instant = if (prayerTimeMillis > 0L) {
                        Instant.ofEpochMilli(prayerTimeMillis)
                    } else {
                        Instant.now()
                    }
                    instant.atZone(zoneId).dayOfWeek == DayOfWeek.FRIDAY
                }
                if (isFriday) {
                    return R.string.prayer_jumuah
                }
            }
            return prayerType.nameResId
        }

        internal data class NotificationMessageSpec(
            val titleResId: Int,
            val textResId: Int,
            val includesNameArg: Boolean,
        )

        internal fun resolveNotificationMessageSpec(prayerType: PrayerType): NotificationMessageSpec {
            return if (prayerType.isActualPrayer) {
                NotificationMessageSpec(
                    titleResId = R.string.prayer_notification_title,
                    textResId = R.string.prayer_notification_text,
                    includesNameArg = true,
                )
            } else {
                NotificationMessageSpec(
                    titleResId = R.string.sunrise_notification_title,
                    textResId = R.string.sunrise_notification_text,
                    includesNameArg = false,
                )
            }
        }

        internal fun notifySafely(notifyAction: () -> Unit): Boolean {
            return try {
                notifyAction()
                true
            } catch (_: SecurityException) {
                false
            }
        }
    }
}
