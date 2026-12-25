package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LevelProgressEntity::class,
        BoosterInventoryEntity::class,
        ClaimedChestEntity::class,
        PlayerSettingsEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class SugarPopDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var instance: SugarPopDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_settings ADD COLUMN githubRepo TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN cachedLiveLevelsJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN liveLevelsVersion TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN liveAnnouncement TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN lastSyncMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN dismissedUpdateTag TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): SugarPopDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SugarPopDatabase::class.java,
                    "sugar_pop.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
