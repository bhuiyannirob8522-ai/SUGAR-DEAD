package com.example.data

import com.example.game.BoosterType
import com.example.game.LevelCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

data class LevelSaveResult(
    val isFirstClear: Boolean,
    val awardedBonusBooster: Boolean,
    val stars: Int,
    val bestScore: Int,
)

class GameRepository(private val dao: GameDao) {
    val allLevelsFlow: Flow<List<LevelProgressEntity>> = dao.observeAllLevels()

    val boostersFlow: Flow<Map<BoosterType, Int>> = dao.observeBoosters().map { list ->
        val map = list.associate { it.boosterKey to it.count }
        BoosterType.entries.associateWith { map[it.name] ?: 0 }
    }

    val claimedChestsFlow: Flow<Set<Int>> = dao.observeClaimedChests().map { list ->
        list.map { it.levelNumber }.toSet()
    }

    val settingsFlow: Flow<PlayerSettingsEntity> = dao.observeSettings().map {
        it ?: PlayerSettingsEntity()
    }

    suspend fun ensureSeeded() {
        val existingLevels = dao.getLevel(1)
        if (existingLevels == null) {
            seedDefaults()
        } else if (dao.getSettings() == null) {
            dao.upsertSettings(PlayerSettingsEntity())
        }
    }

    private suspend fun seedDefaults() {
        val levels = LevelCatalog.allLevels.map { def ->
            LevelProgressEntity(
                levelNumber = def.number,
                unlocked = def.number == 1,
                stars = 0,
                bestScore = 0,
                cleared = false,
            )
        }
        dao.upsertLevels(levels)
        dao.upsertBoosters(
            listOf(
                BoosterInventoryEntity(BoosterType.HAMMER.name, 3),
                BoosterInventoryEntity(BoosterType.ROW_BLAST.name, 2),
                BoosterInventoryEntity(BoosterType.SHUFFLE.name, 2),
            )
        )
        if (dao.getSettings() == null) {
            dao.upsertSettings(PlayerSettingsEntity())
        }
    }

    suspend fun recordVictory(levelNumber: Int, score: Int, stars: Int): LevelSaveResult {
        ensureSeeded()
        val existing = dao.getLevel(levelNumber) ?: LevelProgressEntity(
            levelNumber = levelNumber,
            unlocked = true,
            stars = 0,
            bestScore = 0,
            cleared = false,
        )
        val firstClear = !existing.cleared
        val earnedFirstThreeStars = existing.stars < 3 && stars >= 3
        val updatedBest = maxOf(existing.bestScore, score)
        val updatedStars = maxOf(existing.stars, stars.coerceIn(1, 3))

        dao.upsertLevel(
            existing.copy(
                unlocked = true,
                stars = updatedStars,
                bestScore = updatedBest,
                cleared = true,
            )
        )

        val nextNum = levelNumber + 1
        if (nextNum <= LevelCatalog.allLevels.size) {
            val nextLevel = dao.getLevel(nextNum) ?: LevelProgressEntity(
                levelNumber = nextNum,
                unlocked = false,
                stars = 0,
                bestScore = 0,
                cleared = false,
            )
            if (!nextLevel.unlocked) {
                dao.upsertLevel(nextLevel.copy(unlocked = true))
            }
        }

        if (earnedFirstThreeStars) {
            addBooster(BoosterType.HAMMER, 1)
        }

        return LevelSaveResult(
            isFirstClear = firstClear,
            awardedBonusBooster = earnedFirstThreeStars,
            stars = updatedStars,
            bestScore = updatedBest,
        )
    }

    suspend fun consumeBooster(type: BoosterType): Boolean {
        val current = dao.getBooster(type.name)?.count ?: 0
        if (current <= 0) return false
        dao.upsertBooster(BoosterInventoryEntity(type.name, current - 1))
        return true
    }

    suspend fun addBooster(type: BoosterType, amount: Int) {
        val current = dao.getBooster(type.name)?.count ?: 0
        dao.upsertBooster(BoosterInventoryEntity(type.name, (current + amount).coerceAtLeast(0)))
    }

    fun currentEpochDay(): Long = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())

    suspend fun claimDailyReward(): Boolean {
        ensureSeeded()
        val settings = dao.getSettings() ?: PlayerSettingsEntity()
        val today = currentEpochDay()
        if (settings.lastDailyRewardDay >= today) return false
        dao.upsertSettings(settings.copy(lastDailyRewardDay = today))
        BoosterType.entries.forEach { addBooster(it, 1) }
        return true
    }

    suspend fun claimMilestoneChest(levelNumber: Int): Boolean {
        ensureSeeded()
        if (levelNumber !in LevelCatalog.milestoneLevels) return false
        val level = dao.getLevel(levelNumber) ?: return false
        if (!level.cleared) return false
        if (dao.getClaimedChest(levelNumber) != null) return false

        dao.insertClaimedChest(ClaimedChestEntity(levelNumber, System.currentTimeMillis()))
        addBooster(BoosterType.HAMMER, 2)
        addBooster(BoosterType.ROW_BLAST, 1)
        addBooster(BoosterType.SHUFFLE, 1)
        return true
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        val settings = dao.getSettings() ?: PlayerSettingsEntity()
        dao.upsertSettings(settings.copy(soundEnabled = enabled))
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        val settings = dao.getSettings() ?: PlayerSettingsEntity()
        dao.upsertSettings(settings.copy(hapticsEnabled = enabled))
    }

    suspend fun setGithubRepo(repo: String) {
        val settings = dao.getSettings() ?: PlayerSettingsEntity()
        dao.upsertSettings(settings.copy(githubRepo = repo))
    }

    suspend fun saveCachedLiveLevels(
        rawJson: String,
        version: String,
        announcement: String?,
        newLevelNumbers: List<Int>,
    ) {
        ensureSeeded()
        val settings = dao.getSettings() ?: PlayerSettingsEntity()
        dao.upsertSettings(
            settings.copy(
                cachedLiveLevelsJson = rawJson,
                liveLevelsVersion = version,
                liveAnnouncement = announcement.orEmpty(),
                lastSyncMillis = System.currentTimeMillis(),
            )
        )
        // Ensure newly added live levels have progress rows (unlock if previous level is cleared)
        for (num in newLevelNumbers.sorted()) {
            if (dao.getLevel(num) == null) {
                val prevCleared = dao.getLevel(num - 1)?.cleared ?: (num == 1)
                dao.upsertLevel(
                    LevelProgressEntity(
                        levelNumber = num,
                        unlocked = prevCleared,
                        stars = 0,
                        bestScore = 0,
                        cleared = false,
                    )
                )
            }
        }
    }

    suspend fun setDismissedUpdateTag(tag: String) {
        val settings = dao.getSettings() ?: PlayerSettingsEntity()
        dao.upsertSettings(settings.copy(dismissedUpdateTag = tag))
    }

    suspend fun getSettingsOnce(): PlayerSettingsEntity = dao.getSettings() ?: PlayerSettingsEntity()

    suspend fun resetAllProgress() {
        val settings = dao.getSettings() ?: PlayerSettingsEntity()
        dao.clearClaimedChests()
        dao.clearBoosters()
        dao.clearLevels()
        seedDefaults()
        dao.upsertSettings(settings.copy(lastDailyRewardDay = 0L))
    }
}
