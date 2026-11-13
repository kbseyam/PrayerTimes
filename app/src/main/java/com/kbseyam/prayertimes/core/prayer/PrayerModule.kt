package com.kbseyam.prayertimes.core.prayer

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PrayerModule {

    @Binds
    @Singleton
    abstract fun bindHijriOffsetProvider(
        impl: HijriOffsetProviderImpl
    ): HijriOffsetProvider
}
