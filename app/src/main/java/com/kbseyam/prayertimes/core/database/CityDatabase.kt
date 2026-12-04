package com.kbseyam.prayertimes.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.kbseyam.prayertimes.core.database.dao.CityDao
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.database.entity.CityFtsEntity

@Database(
    entities = [CityEntity::class, CityFtsEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CityDatabase : RoomDatabase() {
    abstract fun cityDao(): CityDao

    companion object {
        const val DATABASE_NAME = "cities.db"
    }
}
