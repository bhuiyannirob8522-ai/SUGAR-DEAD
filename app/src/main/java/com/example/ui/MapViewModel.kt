package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundManager
import com.example.data.GameRepository
import com.example.data.LevelProgressEntity
import com.example.data.PlayerSettingsEntity
import com.example.game.BoosterType
import com.example.game.LevelCatalog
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
)

class MapViewModel(
    private val repository: GameRepository,
    private val soundManager: SoundManager,
) : ViewModel() {

    private val _messageBanner = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                soundManager.enabled = settings.soundEnabled
            }
        }
    }

    val uiState: StateFlow<MapUiState> = combine(
        repository.allLevelsFlow,
        repository.boostersFlow,
        repository.claimedChestsFlow,
        repository.settingsFlow,
        _messageBanner,
    ) { levels, boosters, claimed, settings, msg ->
        val today = repository.currentEpochDay()
        val totalStars = levels.sumOf { it.stars }
        val highestUnlocked = levels.filter { it.unlocked }.maxOfOrNull { it.levelNumber } ?: 1
        MapUiState(
            levels = levels,
            boosters = boosters,
            claimedChests = claimed,
            settings = settings,
            dailyRewardAvailable = settings.lastDailyRewardDay < today,
            totalStars = totalStars,
            highestUnlockedLevel = highestUnlocked,
            messageBanner = msg,
            isReady = levels.isNotEmpty(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MapUiState(),
    )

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
