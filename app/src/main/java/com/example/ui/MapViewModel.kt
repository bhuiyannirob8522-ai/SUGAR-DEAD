package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.audio.SoundManager
import com.example.data.GameRepository
import com.example.data.LevelProgressEntity
import com.example.data.PlayerSettingsEntity
import com.example.game.BoosterType
import com.example.game.LevelCatalog
import com.example.update.AppUpdateInfo
import com.example.update.GitHubSyncManager
import com.example.update.LiveContentValidator
import com.example.update.LiveLevelsResult
import com.example.update.UpdateCheckResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MapUiState(
    val levels: List<LevelProgressEntity> = emptyList(),
    val boosters: Map<BoosterType, Int> = emptyMap(),
    val claimedChests: Set<Int> = emptySet(),
    val settings: PlayerSettingsEntity = PlayerSettingsEntity(),
    val dailyRewardAvailable: Boolean = false,
    val totalStars: Int = 0,
    val maxStars: Int = LevelCatalog.allLevels.size * 3,
    val highestUnlockedLevel: Int = 1,
    val messageBanner: String? = null,
    val isReady: Boolean = false,
    val currentVersionName: String = BuildConfig.VERSION_NAME,
    val availableUpdate: AppUpdateInfo? = null,
    val isSyncing: Boolean = false,
    val syncStatusText: String? = null,
    val liveAnnouncement: String? = null,
    val totalLevelCount: Int = LevelCatalog.allLevels.size,
)

class MapViewModel(
    private val repository: GameRepository,
    private val soundManager: SoundManager,
    private val syncManager: GitHubSyncManager = GitHubSyncManager(),
) : ViewModel() {

    private val _messageBanner = MutableStateFlow<String?>(null)
    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    private val _isSyncing = MutableStateFlow(false)
    private val _syncStatusText = MutableStateFlow<String?>(null)

    private data class SyncState(
        val update: AppUpdateInfo?,
        val syncing: Boolean,
        val status: String?,
        val msg: String?,
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            val initialSettings = repository.getSettingsOnce()
            // Apply cached live levels immediately for full offline play
            if (initialSettings.cachedLiveLevelsJson.isNotBlank()) {
                val cached = LiveContentValidator.parseLiveLevelsJson(initialSettings.cachedLiveLevelsJson)
                if (cached != null) {
                    LevelCatalog.applyLiveLevels(cached.levels)
                }
            }
            // Silent background update + live levels check if GitHub repo is configured
            if (initialSettings.githubRepo.isNotBlank()) {
                performSync(initialSettings.githubRepo, manual = false)
            }
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                soundManager.enabled = settings.soundEnabled
            }
        }
    }

    private val syncStateFlow = combine(
        _availableUpdate,
        _isSyncing,
        _syncStatusText,
        _messageBanner,
    ) { update, syncing, status, msg -> SyncState(update, syncing, status, msg) }

    val uiState: StateFlow<MapUiState> = combine(
        repository.allLevelsFlow,
        repository.boostersFlow,
        repository.claimedChestsFlow,
        repository.settingsFlow,
        syncStateFlow,
    ) { levels, boosters, claimed, settings, sync ->
        val today = repository.currentEpochDay()
        val totalStars = levels.sumOf { it.stars }
        val highestUnlocked = levels.filter { it.unlocked }.maxOfOrNull { it.levelNumber } ?: 1
        val levelCount = LevelCatalog.allLevels.size
        MapUiState(
            levels = levels,
            boosters = boosters,
            claimedChests = claimed,
            settings = settings,
            dailyRewardAvailable = settings.lastDailyRewardDay < today,
            totalStars = totalStars,
            maxStars = levelCount * 3,
            highestUnlockedLevel = highestUnlocked,
            messageBanner = sync.msg,
            isReady = levels.isNotEmpty(),
            currentVersionName = BuildConfig.VERSION_NAME,
            availableUpdate = sync.update,
            isSyncing = sync.syncing,
            syncStatusText = sync.status,
            liveAnnouncement = settings.liveAnnouncement.ifBlank { null },
            totalLevelCount = levelCount,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MapUiState(),
    )

    fun saveGithubRepoAndSync(rawRepo: String) {
        val normalized = LiveContentValidator.normalizeGithubRepo(rawRepo)
        if (normalized.isBlank()) {
            viewModelScope.launch {
                repository.setGithubRepo("")
                _syncStatusText.value = "Auto-sync disabled (enter username/repo to enable)"
            }
            return
        }
        if (!LiveContentValidator.isValidGithubRepo(normalized)) {
            _syncStatusText.value = "Use format: username/repo-name"
            return
        }
        viewModelScope.launch {
            repository.setGithubRepo(normalized)
            performSync(normalized, manual = true)
        }
    }

    fun checkNow() {
        viewModelScope.launch {
            val repo = repository.getSettingsOnce().githubRepo
            if (repo.isBlank()) {
                _syncStatusText.value = "Enter your GitHub repo first (e.g. username/sugar-pop)"
            } else {
                performSync(repo, manual = true)
            }
        }
    }

    private suspend fun performSync(repo: String, manual: Boolean) {
        if (_isSyncing.value) return
        _isSyncing.value = true
        if (manual) _syncStatusText.value = "Checking GitHub..."

        val statusParts = mutableListOf<String>()

        // 1) Sync live_levels.json
        when (val liveRes = syncManager.fetchLiveLevels(repo)) {
            is LiveLevelsResult.Success -> {
                LevelCatalog.applyLiveLevels(liveRes.payload.levels)
                repository.saveCachedLiveLevels(
                    rawJson = liveRes.rawJson,
                    version = liveRes.payload.version,
                    announcement = liveRes.payload.announcement,
                    newLevelNumbers = liveRes.payload.levels.map { it.number },
                )
                statusParts.add("Levels v${liveRes.payload.version} synced")
            }
            is LiveLevelsResult.Error -> {
                if (manual) statusParts.add(liveRes.message)
            }
            LiveLevelsResult.NotConfigured -> Unit
        }

        // 2) Check latest GitHub Release APK
        val settings = repository.getSettingsOnce()
        when (val updRes = syncManager.checkLatestRelease(repo, BuildConfig.VERSION_NAME)) {
            is UpdateCheckResult.Available -> {
                val shouldShow = manual || settings.dismissedUpdateTag != updRes.info.latestVersion
                if (shouldShow) {
                    _availableUpdate.value = updRes.info
                    soundManager.playBooster()
                }
                statusParts.add("Update ${updRes.info.latestVersion} available!")
            }
            is UpdateCheckResult.UpToDate -> {
                if (manual) statusParts.add("App v${updRes.currentVersion} is up to date")
            }
            is UpdateCheckResult.Error -> {
                if (manual) statusParts.add(updRes.message)
            }
            UpdateCheckResult.NotConfigured -> Unit
        }

        if (statusParts.isNotEmpty()) {
            _syncStatusText.value = statusParts.joinToString(" • ")
            if (manual) {
                _messageBanner.value = statusParts.first()
            }
        }
        _isSyncing.value = false
    }

    fun dismissUpdate(remindLaterOnly: Boolean = true) {
        val info = _availableUpdate.value
        _availableUpdate.value = null
        if (!remindLaterOnly && info != null) {
            viewModelScope.launch {
                repository.setDismissedUpdateTag(info.latestVersion)
            }
        }
    }

    fun claimDailyReward() {
        viewModelScope.launch {
            val ok = repository.claimDailyReward()
            if (ok) {
                soundManager.playVictory()
                _messageBanner.value = "Daily Gift! +1 Hammer, +1 Row Zap, +1 Shuffle"
            }
        }
    }

    fun claimMilestoneChest(levelNumber: Int) {
        viewModelScope.launch {
            val ok = repository.claimMilestoneChest(levelNumber)
            if (ok) {
                soundManager.playVictory()
                _messageBanner.value = "Chest Opened! +2 Hammers, +1 Row Zap, +1 Shuffle"
            }
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        soundManager.enabled = enabled
        if (enabled) soundManager.playButtonClick()
        viewModelScope.launch {
            repository.setSoundEnabled(enabled)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHapticsEnabled(enabled)
        }
    }

    fun resetAllProgress() {
        soundManager.playButtonClick()
        viewModelScope.launch {
            repository.resetAllProgress()
            _messageBanner.value = "Progress reset to Level 1"
        }
    }

    fun clearMessage() {
        _messageBanner.value = null
    }
}
