package com.kbseyam.prayertimes.widget.di

import com.kbseyam.prayertimes.core.data.WidgetRefresher
import com.kbseyam.prayertimes.widget.PrayerTimesWidgetUpdater
import com.kbseyam.prayertimes.widget.PrayerTimesWidgetUpdaterImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class WidgetModule {

    @Binds
    @Singleton
    abstract fun bindPrayerTimesWidgetUpdater(
        impl: PrayerTimesWidgetUpdaterImpl,
    ): PrayerTimesWidgetUpdater

    @Binds
    @Singleton
    abstract fun bindWidgetRefresher(
        impl: PrayerTimesWidgetUpdaterImpl,
    ): WidgetRefresher
}
