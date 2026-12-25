package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val levelNumber: Int,
    val unlocked: Boolean,
    val stars: Int,
    val bestScore: Int,
    val cleared: Boolean,
)

@Entity(tableName = "booster_inventory")
data class BoosterInventoryEntity(
    @PrimaryKey val boosterKey: String,
    val count: Int,
)

@Entity(tableName = "claimed_chests")
data class ClaimedChestEntity(
    @PrimaryKey val levelNumber: Int,
    val claimedAtMillis: Long,
)

@Entity(tableName = "player_settings")
data class PlayerSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val lastDailyRewardDay: Long = 0L,
    val githubRepo: String = "",
    val cachedLiveLevelsJson: String = "",
    val liveLevelsVersion: String = "",
    val liveAnnouncement: String = "",
    val lastSyncMillis: Long = 0L,
    val dismissedUpdateTag: String = "",
)
