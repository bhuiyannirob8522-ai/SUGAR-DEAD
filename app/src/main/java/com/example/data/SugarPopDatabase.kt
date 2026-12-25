package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LevelProgressEntity::class,
        BoosterInventoryEntity::class,
        ClaimedChestEntity::class,
        PlayerSettingsEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class SugarPopDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var instance: SugarPopDatabase? = null

        fun getInstance(context: Context): SugarPopDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SugarPopDatabase::class.java,
                    "sugar_pop.db",
                ).build().also { instance = it }
            }
    }
}
