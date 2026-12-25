package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundManager
import com.example.data.GameRepository
import com.example.game.BoardCell
import com.example.game.BoosterType
import com.example.game.CandyColor
import com.example.game.CandyParticle
import com.example.game.ColorArcEffect
import com.example.game.GamePhase
import com.example.game.GoalProgress
import com.example.game.GoalSpec
import com.example.game.GridPos
import com.example.game.LaserEffect
import com.example.game.LevelCatalog
import com.example.game.LevelDefinition
import com.example.game.Match3Engine
import com.example.game.ScorePopup
import com.example.game.ShockwaveEffect
import com.example.game.SpecialType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class GameUiState(
    val level: LevelDefinition = LevelCatalog.allLevels.first(),
    val grid: List<List<BoardCell>> = emptyList(),
    val movesLeft: Int = 16,
    val score: Int = 0,
    val goals: List<GoalProgress> = emptyList(),
    val phase: GamePhase = GamePhase.IDLE,
    val selectedCell: GridPos? = null,
    val clearingCells: Set<GridPos> = emptySet(),
    val invalidSwapPair: Pair<GridPos, GridPos>? = null,
    val hintPair: Pair<GridPos, GridPos>? = null,
    val armedBooster: BoosterType? = null,
    val boosters: Map<BoosterType, Int> = emptyMap(),
    val lasers: List<LaserEffect> = emptyList(),
    val shockwaves: List<ShockwaveEffect> = emptyList(),
    val arcs: List<ColorArcEffect> = emptyList(),
    val popups: List<ScorePopup> = emptyList(),
    val particles: List<CandyParticle> = emptyList(),
    val comboBanner: String? = null,
    val statusBanner: String? = null,
    val shakeCount: Int = 0,
    val hapticCount: Int = 0,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val earnedStars: Int = 0,
    val bestScore: Int = 0,
    val awardedBonusBooster: Boolean = false,
)

class GameViewModel(
    private val repository: GameRepository,
    private val soundManager: SoundManager,
) : ViewModel() {

    private val engine = Match3Engine()
    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var hintJob: Job? = null
    private var collectedColors: MutableMap<CandyColor, Int> = mutableMapOf()

    init {
        viewModelScope.launch {
            repository.boostersFlow.collect { map ->
                _uiState.update { it.copy(boosters = map) }
            }
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                soundManager.enabled = settings.soundEnabled
                _uiState.update {
                    it.copy(
                        soundEnabled = settings.soundEnabled,
                        hapticsEnabled = settings.hapticsEnabled,
                    )
                }
            }
        }
    }

    fun startLevel(levelNumber: Int) {
        activeJob?.cancel()
        hintJob?.cancel()
        val level = LevelCatalog.getLevel(levelNumber)
        val initialGrid = engine.createInitialBoard(level)
        collectedColors = mutableMapOf()

        _uiState.update { current ->
            current.copy(
                level = level,
                grid = initialGrid,
                movesLeft = level.moves,
                score = 0,
                goals = buildGoalProgress(level, initialGrid, 0),
                phase = GamePhase.IDLE,
                selectedCell = null,
                clearingCells = emptySet(),
                invalidSwapPair = null,
                hintPair = null,
                armedBooster = null,
                lasers = emptyList(),
                shockwaves = emptyList(),
                arcs = emptyList(),
                popups = emptyList(),
                particles = emptyList(),
                comboBanner = null,
                statusBanner = null,
                earnedStars = 0,
                awardedBonusBooster = false,
            )
        }
        scheduleHintTimer()
    }

    fun onCellTapped(pos: GridPos) {
        val state = _uiState.value
        if (state.phase != GamePhase.IDLE) return

        // Handle armed booster tap
        val armed = state.armedBooster
        if (armed != null) {
            when (armed) {
                BoosterType.HAMMER -> useHammerAt(pos)
                BoosterType.ROW_BLAST -> useRowBlastAt(pos)
                BoosterType.SHUFFLE -> Unit
            }
            return
        }

        val currentSelected = state.selectedCell
        if (currentSelected == null) {
            soundManager.playButtonClick()
            _uiState.update { it.copy(selectedCell = pos, hintPair = null) }
            return
        }
        if (currentSelected == pos) {
            _uiState.update { it.copy(selectedCell = null) }
            return
        }
        if (currentSelected.isAdjacentTo(pos)) {
            attemptSwap(currentSelected, pos)
        } else {
            soundManager.playButtonClick()
            _uiState.update { it.copy(selectedCell = pos, hintPair = null) }
        }
    }

    fun onSwipe(from: GridPos, to: GridPos) {
        val state = _uiState.value
        if (state.phase != GamePhase.IDLE) return
        if (state.armedBooster != null) return
        if (!from.isAdjacentTo(to)) return
        val size = state.level.size
        if (to.row !in 0 until size || to.col !in 0 until size) return
        attemptSwap(from, to)
    }

    fun onBoosterClicked(type: BoosterType) {
        val state = _uiState.value
        if (state.phase != GamePhase.IDLE) return
        val count = state.boosters[type] ?: 0
        if (count <= 0) {
            _uiState.update { it.copy(statusBanner = "No ${type.title} left — earn more from chests!") }
            viewModelScope.launch {
                delay(1800)
                _uiState.update { it.copy(statusBanner = null) }
            }
            return
        }

        if (state.armedBooster == type) {
            _uiState.update { it.copy(armedBooster = null, statusBanner = null) }
            return
        }

        soundManager.playButtonClick()
        if (type == BoosterType.SHUFFLE) {
            useShuffleBooster()
        } else {
            val hint = if (type == BoosterType.HAMMER) {
                "Tap any candy or jelly to smash it!"
            } else {
                "Tap any candy to zap its whole row!"
            }
            _uiState.update { it.copy(armedBooster = type, selectedCell = null, statusBanner = hint) }
        }
    }

    fun cancelArmedBooster() {
        _uiState.update { it.copy(armedBooster = null, statusBanner = null) }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        soundManager.enabled = next
        if (next) soundManager.playButtonClick()
        viewModelScope.launch { repository.setSoundEnabled(next) }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.hapticsEnabled
        viewModelScope.launch { repository.setHapticsEnabled(next) }
    }

    private fun useHammerAt(pos: GridPos) {
        activeJob?.cancel()
        hintJob?.cancel()
        activeJob = viewModelScope.launch {
            val ok = repository.consumeBooster(BoosterType.HAMMER)
            if (!ok) {
                _uiState.update { it.copy(armedBooster = null, statusBanner = null) }
                return@launch
            }
            soundManager.playBooster()
            val grid = _uiState.value.grid
            val expanded = engine.expandSpecialClears(grid, setOf(pos))
            _uiState.update {
                it.copy(
                    phase = GamePhase.RESOLVING,
                    armedBooster = null,
                    statusBanner = null,
                    selectedCell = null,
                    hintPair = null,
                    hapticCount = it.hapticCount + 1,
                    shakeCount = it.shakeCount + 1,
                )
            }
            executeClearAndCascade(
                gridBefore = grid,
                cellsToClear = expanded.cellsToClear,
                spawns = emptyList(),
                lasers = expanded.lasers,
                shockwaves = expanded.shockwaves,
                arcs = expanded.arcs,
                combo = 1,
            )
            finishTurnCheck()
        }
    }

    private fun useRowBlastAt(pos: GridPos) {
        activeJob?.cancel()
        hintJob?.cancel()
        activeJob = viewModelScope.launch {
            val ok = repository.consumeBooster(BoosterType.ROW_BLAST)
            if (!ok) {
                _uiState.update { it.copy(armedBooster = null, statusBanner = null) }
                return@launch
            }
            soundManager.playSpecialBlast()
            val grid = _uiState.value.grid
            val size = grid.size
            val rowCells = (0 until size).map { GridPos(pos.row, it) }.toSet()
            val color = grid[pos.row][pos.col].piece?.color ?: CandyColor.RED
            val expanded = engine.expandSpecialClears(grid, rowCells)
            val beam = LaserEffect(engine.nextId(), isHorizontal = true, index = pos.row, color = color)
            _uiState.update {
                it.copy(
                    phase = GamePhase.RESOLVING,
                    armedBooster = null,
                    statusBanner = null,
                    selectedCell = null,
                    hintPair = null,
                    hapticCount = it.hapticCount + 1,
                    shakeCount = it.shakeCount + 1,
                )
            }
            executeClearAndCascade(
                gridBefore = grid,
                cellsToClear = expanded.cellsToClear,
                spawns = emptyList(),
                lasers = listOf(beam) + expanded.lasers,
                shockwaves = expanded.shockwaves,
                arcs = expanded.arcs,
                combo = 1,
            )
            finishTurnCheck()
        }
    }

    private fun useShuffleBooster() {
        activeJob?.cancel()
        hintJob?.cancel()
        activeJob = viewModelScope.launch {
            val ok = repository.consumeBooster(BoosterType.SHUFFLE)
            if (!ok) return@launch
            soundManager.playBooster()
            _uiState.update {
                it.copy(
                    phase = GamePhase.SHUFFLING,
                    armedBooster = null,
                    selectedCell = null,
                    hintPair = null,
                    statusBanner = "Shuffling candies!",
                    hapticCount = it.hapticCount + 1,
                )
            }
            delay(360)
            val shuffled = engine.shuffleBoard(_uiState.value.grid, _uiState.value.level.colorCount)
            _uiState.update {
                it.copy(
                    grid = shuffled,
                    phase = GamePhase.IDLE,
                    statusBanner = null,
                )
            }
            scheduleHintTimer()
        }
    }

    private fun attemptSwap(a: GridPos, b: GridPos) {
        activeJob?.cancel()
        hintJob?.cancel()
        activeJob = viewModelScope.launch {
            val initialGrid = _uiState.value.grid
            val swapped = engine.swapPieces(initialGrid, a, b)

            soundManager.playSwap()
            _uiState.update {
                it.copy(
                    phase = GamePhase.SWAPPING,
                    grid = swapped,
                    selectedCell = null,
                    hintPair = null,
                    invalidSwapPair = null,
                )
            }
            delay(130)

            // Check special+special or color bomb combo first
            val comboClear = engine.resolveSpecialCombo(swapped, a, b)
            if (comboClear != null) {
                soundManager.playSpecialBlast()
                _uiState.update {
                    it.copy(
                        phase = GamePhase.RESOLVING,
                        movesLeft = (it.movesLeft - 1).coerceAtLeast(0),
                        hapticCount = it.hapticCount + 1,
                        shakeCount = it.shakeCount + 1,
                    )
                }
                executeClearAndCascade(
                    gridBefore = swapped,
                    cellsToClear = comboClear.cellsToClear,
                    spawns = emptyList(),
                    lasers = comboClear.lasers,
                    shockwaves = comboClear.shockwaves,
                    arcs = comboClear.arcs,
                    combo = 1,
                )
                finishTurnCheck()
                return@launch
            }

            // Standard match check
            val analysis = engine.analyzeMatches(swapped, preferredPositions = listOf(b, a))
            if (analysis.matchedCells.isEmpty()) {
                soundManager.playInvalidSwap()
                _uiState.update {
                    it.copy(
                        grid = initialGrid,
                        invalidSwapPair = a to b,
                    )
                }
                delay(240)
                _uiState.update {
                    it.copy(
                        phase = GamePhase.IDLE,
                        invalidSwapPair = null,
                    )
                }
                scheduleHintTimer()
                return@launch
            }

            val expanded = engine.expandSpecialClears(swapped, analysis.matchedCells)
            _uiState.update {
                it.copy(
                    phase = GamePhase.RESOLVING,
                    movesLeft = (it.movesLeft - 1).coerceAtLeast(0),
                    hapticCount = it.hapticCount + 1,
                )
            }
            executeClearAndCascade(
                gridBefore = swapped,
                cellsToClear = expanded.cellsToClear,
                spawns = analysis.spawns,
                lasers = expanded.lasers,
                shockwaves = expanded.shockwaves,
                arcs = expanded.arcs,
                combo = 1,
            )
            finishTurnCheck()
        }
    }

    private suspend fun executeClearAndCascade(
        gridBefore: List<List<BoardCell>>,
        cellsToClear: Set<GridPos>,
        spawns: List<com.example.game.SpecialSpawn>,
        lasers: List<LaserEffect>,
        shockwaves: List<ShockwaveEffect>,
        arcs: List<ColorArcEffect>,
        combo: Int,
    ) {
        var currentGrid = gridBefore
        var currentClear = cellsToClear
        var currentSpawns = spawns
        var currentLasers = lasers
        var currentWaves = shockwaves
        var currentArcs = arcs
        var currentCombo = combo

        while (currentClear.isNotEmpty()) {
            if (currentLasers.isNotEmpty() || currentWaves.isNotEmpty() || currentArcs.isNotEmpty()) {
                soundManager.playSpecialBlast()
            } else {
                soundManager.playMatch(currentCombo)
            }

            // Score calculation with combo multiplier
            val basePoints = currentClear.size * 50
            val comboBonus = (basePoints * (1.0 + (currentCombo - 1) * 0.45)).toInt()
            val jellyBonus = currentClear.count { pos -> currentGrid[pos.row][pos.col].jelly > 0 } * 80
            val gained = comboBonus + jellyBonus

            // Collect candy stats
            currentClear.forEach { pos ->
                val p = currentGrid[pos.row][pos.col].piece
                if (p != null && p.special != SpecialType.COLOR_BOMB) {
                    collectedColors[p.color] = (collectedColors[p.color] ?: 0) + 1
                }
            }

            // Build popups & particles
            val avgRow = currentClear.map { it.row }.average().toInt().coerceIn(0, currentGrid.lastIndex)
            val avgCol = currentClear.map { it.col }.average().toInt().coerceIn(0, currentGrid.lastIndex)
            val popupColor = currentGrid[avgRow][avgCol].piece?.color
            val popup = ScorePopup(
                id = engine.nextId(),
                pos = GridPos(avgRow, avgCol),
                text = "+$gained",
                color = popupColor,
            )
            val burstParticles = buildParticles(currentGrid, currentClear)
            val banner = when {
                currentCombo >= 5 -> "DIVINE!"
                currentCombo == 4 -> "DELICIOUS!"
                currentCombo == 3 -> "TASTY!"
                currentCombo == 2 -> "SWEET!"
                currentClear.size >= 6 -> "SUGAR POP!"
                else -> null
            }

            val shouldShake = currentLasers.isNotEmpty() || currentWaves.isNotEmpty() || currentCombo >= 3

            _uiState.update { state ->
                state.copy(
                    clearingCells = currentClear,
                    lasers = currentLasers,
                    shockwaves = currentWaves,
                    arcs = currentArcs,
                    popups = state.popups + popup,
                    particles = burstParticles,
                    comboBanner = banner ?: state.comboBanner,
                    score = state.score + gained,
                    shakeCount = if (shouldShake) state.shakeCount + 1 else state.shakeCount,
                    hapticCount = if (shouldShake) state.hapticCount + 1 else state.hapticCount,
                )
            }

            delay(250)

            // Apply removals, jelly damage, and special spawns
            val mutable = currentGrid.map { it.toMutableList() }.toMutableList()
            val spawnMap = currentSpawns.associateBy { it.pos }
            for (pos in currentClear) {
                val cell = mutable[pos.row][pos.col]
                val newJelly = (cell.jelly - 1).coerceAtLeast(0)
                val spawn = spawnMap[pos]
                val nextPiece = if (spawn != null) {
                    com.example.game.CandyPiece(
                        id = engine.nextId(),
                        color = spawn.color,
                        special = spawn.special,
                    )
                } else {
                    null
                }
                mutable[pos.row][pos.col] = cell.copy(piece = nextPiece, jelly = newJelly)
            }

            // Gravity drop & refill
            val refilled = engine.applyGravityAndRefill(
                grid = mutable.map { it.toList() },
                colorCount = _uiState.value.level.colorCount,
            )

            val updatedScore = _uiState.value.score
            _uiState.update { state ->
                state.copy(
                    grid = refilled,
                    goals = buildGoalProgress(state.level, refilled, updatedScore),
                    clearingCells = emptySet(),
                    lasers = emptyList(),
                    shockwaves = emptyList(),
                    arcs = emptyList(),
                    particles = emptyList(),
                )
            }

            delay(210)

            // Check for cascade matches
            val nextAnalysis = engine.analyzeMatches(refilled)
            if (nextAnalysis.matchedCells.isEmpty()) {
                currentGrid = refilled
                currentClear = emptySet()
                currentSpawns = emptyList()
                currentLasers = emptyList()
                currentWaves = emptyList()
                currentArcs = emptyList()
            } else {
                val nextExpanded = engine.expandSpecialClears(refilled, nextAnalysis.matchedCells)
                currentGrid = refilled
                currentClear = nextExpanded.cellsToClear
                currentSpawns = nextAnalysis.spawns
                currentLasers = nextExpanded.lasers
                currentWaves = nextExpanded.shockwaves
                currentArcs = nextExpanded.arcs
                currentCombo++
            }
        }

        // Clear floating popups/banner shortly after cascade finishes
        delay(220)
        _uiState.update { it.copy(popups = emptyList(), comboBanner = null) }
    }

    private suspend fun finishTurnCheck() {
        val state = _uiState.value
        val allGoalsDone = state.goals.all { it.completed }
        if (allGoalsDone) {
            runSugarRushAndVictory()
            return
        }

        if (state.movesLeft <= 0) {
            soundManager.playOutOfMoves()
            _uiState.update { it.copy(phase = GamePhase.OUT_OF_MOVES, armedBooster = null) }
            return
        }

        // Guarantee at least one valid move (auto-shuffle if deadlocked)
        if (engine.findValidMove(state.grid) == null) {
            _uiState.update {
                it.copy(
                    phase = GamePhase.SHUFFLING,
                    statusBanner = "No moves — shuffling candies!",
                )
            }
            delay(500)
            val reshuffled = engine.shuffleBoard(state.grid, state.level.colorCount)
            _uiState.update {
                it.copy(
                    grid = reshuffled,
                    phase = GamePhase.IDLE,
                    statusBanner = null,
                )
            }
        } else {
            _uiState.update { it.copy(phase = GamePhase.IDLE) }
        }
        scheduleHintTimer()
    }

    private suspend fun runSugarRushAndVictory() {
        val remaining = _uiState.value.movesLeft
        if (remaining > 0) {
            _uiState.update {
                it.copy(
                    phase = GamePhase.SUGAR_RUSH,
                    statusBanner = "Sugar Rush!",
                )
            }
            delay(280)
            repeat(remaining) {
                val g = _uiState.value.grid
                val size = g.size
                val r = Random.nextInt(size)
                val c = Random.nextInt(size)
                val color = g[r][c].piece?.color ?: CandyColor.YELLOW
                val bonus = 250
                soundManager.playMatch((it % 5) + 1)
                _uiState.update { st ->
                    val newScore = st.score + bonus
                    st.copy(
                        movesLeft = (st.movesLeft - 1).coerceAtLeast(0),
                        score = newScore,
                        goals = buildGoalProgress(st.level, st.grid, newScore),
                        lasers = listOf(LaserEffect(engine.nextId(), it % 2 == 0, if (it % 2 == 0) r else c, color)),
                        popups = listOf(ScorePopup(engine.nextId(), GridPos(r, c), "+$bonus", color)),
                        shakeCount = st.shakeCount + 1,
                    )
                }
                delay(150)
            }
            _uiState.update { it.copy(lasers = emptyList(), popups = emptyList(), statusBanner = null) }
        }

        val finalState = _uiState.value
        val (s1, s2, s3) = finalState.level.starScores
        val stars = when {
            finalState.score >= s3 -> 3
            finalState.score >= s2 -> 2
            finalState.score >= s1 -> 1
            else -> 1 // Always award at least 1 star on clearing all goals
        }

        val saveResult = repository.recordVictory(
            levelNumber = finalState.level.number,
            score = finalState.score,
            stars = stars,
        )
        soundManager.playVictory()
        _uiState.update {
            it.copy(
                phase = GamePhase.VICTORY,
                earnedStars = stars,
                bestScore = saveResult.bestScore,
                awardedBonusBooster = saveResult.awardedBonusBooster,
                hapticCount = it.hapticCount + 1,
            )
        }
    }

    private fun buildParticles(
        grid: List<List<BoardCell>>,
        cells: Set<GridPos>,
    ): List<CandyParticle> {
        val list = mutableListOf<CandyParticle>()
        val perCell = if (cells.size > 10) 3 else 5
        for (pos in cells) {
            val color = grid[pos.row][pos.col].piece?.color ?: continue
            repeat(perCell) { idx ->
                val angle = (2.0 * Math.PI * idx / perCell) + Random.nextDouble(-0.4, 0.4)
                val speed = Random.nextFloat() * 1.4f + 0.6f
                list.add(
                    CandyParticle(
                        id = engine.nextId(),
                        startRow = pos.row + 0.5f,
                        startCol = pos.col + 0.5f,
                        vx = (cos(angle) * speed).toFloat(),
                        vy = (sin(angle) * speed - 0.5f).toFloat(),
                        color = color,
                        sizeFactor = Random.nextFloat() * 0.45f + 0.55f,
                    )
                )
            }
        }
        return list
    }

    private fun buildGoalProgress(
        level: LevelDefinition,
        grid: List<List<BoardCell>>,
        score: Int,
    ): List<GoalProgress> {
        val remainingJelly = grid.sumOf { row -> row.sumOf { it.jelly } }
        val totalJelly = level.jellyMap.values.sum()
        return level.goals.map { spec ->
            val current = when (spec) {
                is GoalSpec.Score -> score
                is GoalSpec.CollectCandy -> collectedColors[spec.color] ?: 0
                is GoalSpec.ClearJelly -> (totalJelly - remainingJelly).coerceAtLeast(0)
            }
            GoalProgress(spec, current)
        }
    }

    private fun scheduleHintTimer() {
        hintJob?.cancel()
        hintJob = viewModelScope.launch {
            delay(4800)
            val state = _uiState.value
            if (state.phase == GamePhase.IDLE && state.armedBooster == null) {
                val pair = engine.findValidMove(state.grid)
                if (pair != null) {
                    _uiState.update { it.copy(hintPair = pair) }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeJob?.cancel()
        hintJob?.cancel()
    }
}
