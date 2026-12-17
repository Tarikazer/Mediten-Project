package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [BonEntity::class, PlanningEntity::class, CounterEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MeditenDatabase : RoomDatabase() {
    abstract fun bonDao(): BonDao
    abstract fun planningDao(): PlanningDao
    abstract fun counterDao(): CounterDao

    companion object {
        @Volatile
        private var INSTANCE: MeditenDatabase? = null

        fun getInstance(context: Context): MeditenDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MeditenDatabase::class.java,
                    "mediten_sav.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
