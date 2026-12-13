package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Local-only Room database storing menstrual cycle records strictly on-device.
 */
@Database(
    entities = [PeriodLogEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(LocalDateConverters::class)
abstract class CycleDatabase : RoomDatabase() {

    abstract fun periodLogDao(): PeriodLogDao

    companion object {
        private const val DATABASE_NAME = "lunacycle_local.db"

        @Volatile
        private var INSTANCE: CycleDatabase? = null

        fun getInstance(context: Context): CycleDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CycleDatabase::class.java,
                    DATABASE_NAME
                ).build().also { INSTANCE = it }
            }
        }
    }
}
