package com.kbseyam.prayertimes.core.alarm

import android.app.AlarmManager
import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AlarmModule {

    @Binds
    @Singleton
    abstract fun bindPrayerAlarmScheduler(
        impl: PrayerAlarmSchedulerImpl
    ): PrayerAlarmScheduler

    @Binds
    @Singleton
    abstract fun bindPrayerAlarmSynchronizer(
        impl: PrayerAlarmSynchronizerImpl
    ): PrayerAlarmSynchronizer

    companion object {
        @Provides
        @Singleton
        fun provideAlarmManager(
            @ApplicationContext context: Context
        ): AlarmManager {
            return context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        }
    }
}
