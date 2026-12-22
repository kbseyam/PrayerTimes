package com.kbseyam.prayertimes.navigation

import android.content.Context
import android.content.Intent
import com.kbseyam.prayertimes.MainActivity
import com.kbseyam.prayertimes.core.alarm.PrayerNotificationIntentFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AlarmNavigationModule {

    @Provides
    @Singleton
    fun providePrayerNotificationIntentFactory(): PrayerNotificationIntentFactory =
        object : PrayerNotificationIntentFactory {
            override fun createOpenPrayerTimesIntent(context: Context): Intent {
                return Intent(context, MainActivity::class.java).apply {
                    action = MainActivity.ACTION_SHOW_PRAYER_TIMES
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
            }
        }
}
