package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM level_progress ORDER BY levelNumber ASC")
    fun observeAllLevels(): Flow<List<LevelProgressEntity>>

    @Query("SELECT * FROM level_progress WHERE levelNumber = :levelNumber")
    suspend fun getLevel(levelNumber: Int): LevelProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevel(progress: LevelProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevels(progress: List<LevelProgressEntity>)

    @Query("DELETE FROM level_progress")
    suspend fun clearLevels()

    @Query("SELECT * FROM booster_inventory")
    fun observeBoosters(): Flow<List<BoosterInventoryEntity>>

    @Query("SELECT * FROM booster_inventory WHERE boosterKey = :key")
    suspend fun getBooster(key: String): BoosterInventoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBooster(entity: BoosterInventoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBoosters(entities: List<BoosterInventoryEntity>)

    @Query("DELETE FROM booster_inventory")
    suspend fun clearBoosters()

    @Query("SELECT * FROM claimed_chests")
    fun observeClaimedChests(): Flow<List<ClaimedChestEntity>>

    @Query("SELECT * FROM claimed_chests WHERE levelNumber = :levelNumber")
    suspend fun getClaimedChest(levelNumber: Int): ClaimedChestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClaimedChest(entity: ClaimedChestEntity)

    @Query("DELETE FROM claimed_chests")
    suspend fun clearClaimedChests()

    @Query("SELECT * FROM player_settings WHERE id = 1")
    fun observeSettings(): Flow<PlayerSettingsEntity?>

    @Query("SELECT * FROM player_settings WHERE id = 1")
    suspend fun getSettings(): PlayerSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: PlayerSettingsEntity)
}
