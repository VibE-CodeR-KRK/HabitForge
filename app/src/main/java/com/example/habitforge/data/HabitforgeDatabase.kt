package com.example.habitforge.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        HabitEntity::class,
        CompletionLogEntity::class,
        RelapseLogEntity::class,
        XpAwardEntity::class,
        UserProgressEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HabitforgeDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao

    companion object {
        @Volatile
        private var INSTANCE: HabitforgeDatabase? = null

        fun getInstance(context: Context): HabitforgeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HabitforgeDatabase::class.java,
                    "habitforge.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
