package com.kbseyam.prayertimes.feature.citysearch.di

import com.kbseyam.prayertimes.feature.citysearch.data.repository.CitySearchRepositoryImpl
import com.kbseyam.prayertimes.feature.citysearch.domain.repository.CitySearchRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CitySearchModule {

    @Binds
    @Singleton
    abstract fun bindCitySearchRepository(
        impl: CitySearchRepositoryImpl,
    ): CitySearchRepository
}
