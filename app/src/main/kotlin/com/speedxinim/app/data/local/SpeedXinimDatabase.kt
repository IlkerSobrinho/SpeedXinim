package com.speedxinim.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SpeedTestHistoryEntity::class,
        ThermalSampleEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SpeedXinimDatabase : RoomDatabase() {
    abstract fun speedTestDao(): SpeedTestDao
    abstract fun thermalDao(): ThermalDao

    companion object {
        @Volatile
        private var INSTANCE: SpeedXinimDatabase? = null

        fun getInstance(context: Context): SpeedXinimDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SpeedXinimDatabase::class.java,
                    "speedxinim_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
