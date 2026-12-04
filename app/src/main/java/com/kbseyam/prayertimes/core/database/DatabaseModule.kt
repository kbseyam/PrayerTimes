package com.kbseyam.prayertimes.core.database

import android.content.Context
import androidx.room.Room
import com.kbseyam.prayertimes.core.database.dao.CityDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideCityDatabase(
        @ApplicationContext context: Context,
    ): CityDatabase {
        return Room.databaseBuilder(
            context,
            CityDatabase::class.java,
            CityDatabase.DATABASE_NAME,
        )
            .createFromAsset(CityDatabase.DATABASE_NAME)
            .build()
    }

    @Provides
    @Singleton
    fun provideCityDao(database: CityDatabase): CityDao {
        return database.cityDao()
    }
}
