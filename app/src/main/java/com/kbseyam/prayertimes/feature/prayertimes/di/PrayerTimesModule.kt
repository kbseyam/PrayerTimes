package com.kbseyam.prayertimes.feature.prayertimes.di

import com.kbseyam.prayertimes.feature.prayertimes.data.repository.PrayerTimesRepositoryImpl
import com.kbseyam.prayertimes.feature.prayertimes.domain.repository.PrayerTimesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PrayerTimesModule {

    @Binds
    @Singleton
    abstract fun bindPrayerTimesRepository(
        impl: PrayerTimesRepositoryImpl
    ): PrayerTimesRepository
}
