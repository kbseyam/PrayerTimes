package com.kbseyam.prayertimes

import android.app.Application
import android.content.res.Configuration as AndroidConfiguration
import androidx.work.Configuration
import com.kbseyam.prayertimes.core.alarm.PrayerAlarmSynchronizer
import com.kbseyam.prayertimes.core.di.DefaultDispatcher
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.widget.WidgetUpdateWorker
import com.kbseyam.prayertimes.widget.updatePrayerTimesWidgets
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

@HiltAndroidApp
class PrayerTimesApplication : Application(), Configuration.Provider {

    @Inject
    @DefaultDispatcher
    lateinit var defaultDispatcher: CoroutineDispatcher

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    @Inject
    lateinit var prayerAlarmSynchronizer: PrayerAlarmSynchronizer

    private val applicationScope by lazy {
        CoroutineScope(defaultDispatcher + SupervisorJob())
    }

    private var lastNightModeMask: Int = 0

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        lastNightModeMask = resources.configuration.uiMode and AndroidConfiguration.UI_MODE_NIGHT_MASK
        applicationScope.launch {
            runCatching { prayerAlarmSynchronizer.syncAlarms() }
            delay(3.seconds)
            WidgetUpdateWorker.syncScheduleWithWidgetPresence(this@PrayerTimesApplication)
        }
    }

    override fun onConfigurationChanged(newConfig: AndroidConfiguration) {
        super.onConfigurationChanged(newConfig)
        val newNightModeMask = newConfig.uiMode and AndroidConfiguration.UI_MODE_NIGHT_MASK
        if (newNightModeMask != lastNightModeMask) {
            lastNightModeMask = newNightModeMask
            applicationScope.launch {
                try {
                    updatePrayerTimesWidgets(
                        context = this@PrayerTimesApplication,
                        ioDispatcher = ioDispatcher,
                    )
                } catch (_: Exception) {}
            }
        }
    }
}
