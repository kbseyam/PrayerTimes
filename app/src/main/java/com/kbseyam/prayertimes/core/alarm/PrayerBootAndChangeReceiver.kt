package com.kbseyam.prayertimes.core.alarm

import android.app.AlarmManager
import android.app.LocaleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.location.LocationTracker
import com.kbseyam.prayertimes.widget.PrayerTimesWidgetUpdater
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class PrayerBootAndChangeReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface BootReceiverEntryPoint {
        fun prayerAlarmSynchronizer(): PrayerAlarmSynchronizer
        fun widgetUpdater(): PrayerTimesWidgetUpdater
        fun locationTracker(): LocationTracker
        @IoDispatcher fun ioDispatcher(): CoroutineDispatcher
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val isApplicationLocaleChanged = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            action == Intent.ACTION_APPLICATION_LOCALE_CHANGED
        if (!isSupportedAction(action)) {
            return
        }

        val pendingResult = goAsync()
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            BootReceiverEntryPoint::class.java,
        )

        val alarmSynchronizer = entryPoint.prayerAlarmSynchronizer()
        val widgetUpdater = entryPoint.widgetUpdater()
        val locationTracker = entryPoint.locationTracker()
        val dispatcher = entryPoint.ioDispatcher()

        CoroutineScope(dispatcher).launch {
            try {
                withTimeoutOrNull(GO_ASYNC_TIMEOUT) {
                    if (action == Intent.ACTION_LOCALE_CHANGED || isApplicationLocaleChanged) {
                        try {
                            val targetLocale = resolveTargetLocale(context, intent, isApplicationLocaleChanged)
                            locationTracker.regeocodeStoredLocation(targetLocale)
                        } catch (_: Exception) {
                        }
                    }

                    try {
                        widgetUpdater.updateWidget()
                    } catch (_: Exception) {
                    }

                    alarmSynchronizer.syncAlarms(clearExisting = true)
                }
            } catch (_: Exception) {
                // Silently finish if data not available
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun resolveTargetLocale(
        context: Context,
        intent: Intent,
        isApplicationLocaleChanged: Boolean,
    ): Locale? {
        if (isApplicationLocaleChanged && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val extraLocale = intent.getParcelableExtra(Intent.EXTRA_LOCALE_LIST, LocaleList::class.java)
                ?.takeIf { !it.isEmpty }
                ?.get(0)
            if (extraLocale != null) {
                return extraLocale
            }
            val appLocale = context.getSystemService(LocaleManager::class.java)
                ?.applicationLocales
                ?.takeIf { !it.isEmpty }
                ?.get(0)
            return appLocale ?: Resources.getSystem().configuration.locales[0]
        }
        return null
    }

    companion object {
        internal val GO_ASYNC_TIMEOUT: Duration = 8.seconds

        internal fun isSupportedAction(action: String): Boolean {
            val isApplicationLocaleChanged = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                action == Intent.ACTION_APPLICATION_LOCALE_CHANGED
            return action == Intent.ACTION_BOOT_COMPLETED ||
                action == Intent.ACTION_TIMEZONE_CHANGED ||
                action == Intent.ACTION_TIME_CHANGED ||
                action == Intent.ACTION_LOCALE_CHANGED ||
                isApplicationLocaleChanged ||
                action == Intent.ACTION_MY_PACKAGE_REPLACED ||
                action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        }
    }
}
