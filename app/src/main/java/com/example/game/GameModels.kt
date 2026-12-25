package com.example.game

enum class CandyColor(val displayName: String) {
    RED("Ruby"),
    YELLOW("Lemon"),
    GREEN("Apple"),
    BLUE("Berry"),
    PURPLE("Grape"),
    ORANGE("Citrus"),
}

enum class SpecialType {
    NONE,
    STRIPED_H,
    STRIPED_V,
    WRAPPED,
    COLOR_BOMB,
}

enum class BoosterType(val title: String) {
    HAMMER("Hammer"),
    ROW_BLAST("Row Zap"),
    SHUFFLE("Shuffle"),
}

data class GridPos(val row: Int, val col: Int) {
    fun isAdjacentTo(other: GridPos): Boolean {
        val dr = kotlin.math.abs(row - other.row)
        val dc = kotlin.math.abs(col - other.col)
        return (dr == 1 && dc == 0) || (dr == 0 && dc == 1)
    }
}

data class CandyPiece(
    val id: Long,
    val color: CandyColor,
    val special: SpecialType = SpecialType.NONE,
)

data class BoardCell(
    val row: Int,
    val col: Int,
    val piece: CandyPiece? = null,
    val jelly: Int = 0, // 0 = none, 1 = single frost, 2 = double frost
)

sealed interface GoalSpec {
    val target: Int

    data class Score(override val target: Int) : GoalSpec
    data class CollectCandy(val color: CandyColor, override val target: Int) : GoalSpec
    data class ClearJelly(override val target: Int) : GoalSpec
}

data class GoalProgress(
    val spec: GoalSpec,
    val current: Int,
) {
    val remaining: Int get() = (spec.target - current).coerceAtLeast(0)
    val completed: Boolean get() = current >= spec.target
}

data class LevelDefinition(
    val number: Int,
    val title: String,
    val size: Int,
    val moves: Int,
    val starScores: Triple<Int, Int, Int>,
    val colorCount: Int,
    val jellyMap: Map<GridPos, Int>,
    val goals: List<GoalSpec>,
    val hasMilestoneChest: Boolean = false,
)

data class SpecialSpawn(
    val pos: GridPos,
    val color: CandyColor,
    val special: SpecialType,
)

data class MatchAnalysis(
    val matchedCells: Set<GridPos>,
    val spawns: List<SpecialSpawn>,
)

data class LaserEffect(
    val id: Long,
    val isHorizontal: Boolean,
    val index: Int, // row if horizontal, col if vertical
    val color: CandyColor,
)

data class ShockwaveEffect(
    val id: Long,
    val center: GridPos,
    val radiusCells: Float,
    val color: CandyColor,
)

data class ColorArcEffect(
    val id: Long,
    val from: GridPos,
    val to: GridPos,
    val color: CandyColor,
)

data class ScorePopup(
    val id: Long,
    val pos: GridPos,
    val text: String,
    val color: CandyColor?,
)

data class CandyParticle(
    val id: Long,
    val startRow: Float,
    val startCol: Float,
    val vx: Float,
    val vy: Float,
    val color: CandyColor,
    val sizeFactor: Float,
)

enum class GamePhase {
    IDLE,
    SWAPPING,
    RESOLVING,
    SHUFFLING,
    SUGAR_RUSH,
    VICTORY,
    OUT_OF_MOVES,
}
