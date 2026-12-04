package com.kbseyam.prayertimes.core.prayer

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PrayerModule {

    @Binds
    @Singleton
    abstract fun bindHijriOffsetProvider(
        impl: HijriOffsetProviderImpl
    ): HijriOffsetProvider

    companion object {
        @Provides
        @Singleton
        fun provideClock(): Clock = Clock.systemUTC()
    }
}
