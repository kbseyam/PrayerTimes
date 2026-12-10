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
import com.kbseyam.prayertimes.MainActivity
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.widget.PrayerTimesWidgetUpdater
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class PrayerAlarmReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface AlarmReceiverEntryPoint {
        fun prayerAlarmSynchronizer(): PrayerAlarmSynchronizer
        fun widgetUpdater(): PrayerTimesWidgetUpdater
        @IoDispatcher fun ioDispatcher(): CoroutineDispatcher
    }

    override fun onReceive(context: Context, intent: Intent) {
        val prayerTypeName = intent.getStringExtra(EXTRA_PRAYER_TYPE) ?: return
        val rawLocationName = intent.getStringExtra(EXTRA_LOCATION_NAME)
        val locationName = rawLocationName.takeIf { !it.isNullOrBlank() }
            ?: context.getString(R.string.unknown_city)

        val prayerType = try {
            PrayerType.valueOf(prayerTypeName)
        } catch (_: IllegalArgumentException) {
            return
        }

        showPrayerNotification(context, prayerType, locationName)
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

    private fun showPrayerNotification(context: Context, prayerType: PrayerType, locationName: String) {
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

        val prayerNameResId = getPrayerDisplayNameResId(prayerType)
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

        val mainActivityIntent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_SHOW_PRAYER_TIMES
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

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

    private fun getPrayerDisplayNameResId(prayerType: PrayerType): Int {
        return when (prayerType) {
            PrayerType.FAJR -> R.string.prayer_fajr
            PrayerType.SUNRISE -> R.string.prayer_sunrise
            PrayerType.DHUHR -> R.string.prayer_dhuhr
            PrayerType.ASR -> R.string.prayer_asr
            PrayerType.MAGHRIB -> R.string.prayer_maghrib
            PrayerType.ISHA -> R.string.prayer_isha
        }
    }

    companion object {
        const val CHANNEL_ID = "prayer_adhan_channel"
        const val EXTRA_PRAYER_TYPE = "extra_prayer_type"
        const val EXTRA_LOCATION_NAME = "extra_location_name"
        const val EXTRA_PRAYER_TIME_MILLIS = "extra_prayer_time_millis"

        internal val GO_ASYNC_TIMEOUT: Duration = 8.seconds
        private const val NOTIFICATION_REQUEST_CODE_BASE = 1000
        private const val NOTIFICATION_ID_BASE = 2000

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
