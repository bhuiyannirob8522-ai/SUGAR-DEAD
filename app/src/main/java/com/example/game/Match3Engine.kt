package com.example.game

import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

class Match3Engine(
    private val random: Random = Random.Default,
) {
    private val idCounter = AtomicLong(1L)

    fun nextId(): Long = idCounter.getAndIncrement()

    fun availableColors(colorCount: Int): List<CandyColor> =
        CandyColor.entries.take(colorCount.coerceIn(3, CandyColor.entries.size))

    fun createInitialBoard(level: LevelDefinition): List<List<BoardCell>> {
        val size = level.size
        val colors = availableColors(level.colorCount)
        repeat(40) {
            val grid = MutableList(size) { r ->
                MutableList(size) { c ->
                    BoardCell(
                        row = r,
                        col = c,
                        piece = null,
                        jelly = level.jellyMap[GridPos(r, c)] ?: 0,
                    )
                }
            }
            for (r in 0 until size) {
                for (c in 0 until size) {
                    val forbidden = mutableSetOf<CandyColor>()
                    if (c >= 2) {
                        val c1 = grid[r][c - 1].piece?.color
                        val c2 = grid[r][c - 2].piece?.color
                        if (c1 != null && c1 == c2) forbidden.add(c1)
                    }
                    if (r >= 2) {
                        val r1 = grid[r - 1][c].piece?.color
                        val r2 = grid[r - 2][c].piece?.color
                        if (r1 != null && r1 == r2) forbidden.add(r1)
                    }
                    val choices = colors.filterNot { it in forbidden }.ifEmpty { colors }
                    val picked = choices[random.nextInt(choices.size)]
                    grid[r][c] = grid[r][c].copy(piece = CandyPiece(nextId(), picked))
                }
            }
            if (findValidMove(grid) != null) {
                return grid.map { it.toList() }
            }
        }
        // Fallback: force a simple valid board with guaranteed move
        val fallback = MutableList(size) { r ->
            MutableList(size) { c ->
                val color = colors[(r * 2 + c) % colors.size]
                BoardCell(r, c, CandyPiece(nextId(), color), level.jellyMap[GridPos(r, c)] ?: 0)
            }
        }
        // Guarantee a matchable pair near center
        if (size >= 4) {
            val c0 = colors[0]
            fallback[1][0] = fallback[1][0].copy(piece = CandyPiece(nextId(), c0))
            fallback[1][1] = fallback[1][1].copy(piece = CandyPiece(nextId(), c0))
            fallback[0][2] = fallback[0][2].copy(piece = CandyPiece(nextId(), c0))
        }
        return fallback.map { it.toList() }
    }

    private data class MatchRun(
        val cells: List<GridPos>,
        val color: CandyColor,
        val isHorizontal: Boolean,
    )

    private fun findRuns(grid: List<List<BoardCell>>): List<MatchRun> {
        val size = grid.size
        val runs = mutableListOf<MatchRun>()

        // Horizontal runs
        for (r in 0 until size) {
            var c = 0
            while (c < size) {
                val piece = grid[r][c].piece
                if (piece == null || piece.special == SpecialType.COLOR_BOMB) {
                    c++
                    continue
                }
                var end = c + 1
                while (end < size) {
                    val next = grid[r][end].piece
                    if (next != null && next.special != SpecialType.COLOR_BOMB && next.color == piece.color) {
                        end++
                    } else {
                        break
                    }
                }
                if (end - c >= 3) {
                    runs.add(MatchRun((c until end).map { GridPos(r, it) }, piece.color, true))
                }
                c = end
            }
        }

        // Vertical runs
        for (c in 0 until size) {
            var r = 0
            while (r < size) {
                val piece = grid[r][c].piece
                if (piece == null || piece.special == SpecialType.COLOR_BOMB) {
                    r++
                    continue
                }
                var end = r + 1
                while (end < size) {
                    val next = grid[end][c].piece
                    if (next != null && next.special != SpecialType.COLOR_BOMB && next.color == piece.color) {
                        end++
                    } else {
                        break
                    }
                }
                if (end - r >= 3) {
                    runs.add(MatchRun((r until end).map { GridPos(it, c) }, piece.color, false))
                }
                r = end
            }
        }
        return runs
    }

    fun analyzeMatches(
        grid: List<List<BoardCell>>,
        preferredPositions: List<GridPos> = emptyList(),
    ): MatchAnalysis {
        val runs = findRuns(grid)
        if (runs.isEmpty()) return MatchAnalysis(emptySet(), emptyList())

        // Group intersecting runs of the same color via BFS
        val visited = BooleanArray(runs.size)
        val matchedCells = mutableSetOf<GridPos>()
        val spawns = mutableListOf<SpecialSpawn>()

        for (i in runs.indices) {
            if (visited[i]) continue
            val group = mutableListOf<MatchRun>()
            val queue = ArrayDeque<Int>()
            queue.add(i)
            visited[i] = true
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                val curRun = runs[cur]
                group.add(curRun)
                val curSet = curRun.cells.toSet()
                for (j in runs.indices) {
                    if (!visited[j] && runs[j].color == curRun.color && runs[j].cells.any { it in curSet }) {
                        visited[j] = true
                        queue.add(j)
                    }
                }
            }

            val groupCells = group.flatMap { it.cells }.toSet()
            matchedCells.addAll(groupCells)

            val maxStraightLen = group.maxOf { it.cells.size }
            val hasHorizontal = group.any { it.isHorizontal }
            val hasVertical = group.any { !it.isHorizontal }

            val spawnType = when {
                maxStraightLen >= 5 -> SpecialType.COLOR_BOMB
                hasHorizontal && hasVertical -> SpecialType.WRAPPED
                maxStraightLen == 4 -> {
                    val run4 = group.first { it.cells.size == 4 }
                    // Striped orientation matches swipe/run axis
                    if (run4.isHorizontal) SpecialType.STRIPED_H else SpecialType.STRIPED_V
                }
                else -> SpecialType.NONE
            }

            if (spawnType != SpecialType.NONE) {
                val spawnPos = preferredPositions.firstOrNull { it in groupCells }
                    ?: run {
                        // Prefer intersection cell for L/T shapes
                        val counts = mutableMapOf<GridPos, Int>()
                        group.forEach { r -> r.cells.forEach { counts[it] = (counts[it] ?: 0) + 1 } }
                        counts.maxByOrNull { it.value }?.key ?: groupCells.first()
                    }
                spawns.add(SpecialSpawn(spawnPos, group.first().color, spawnType))
            }
        }

        return MatchAnalysis(matchedCells, spawns)
    }

    fun swapPieces(
        grid: List<List<BoardCell>>,
        a: GridPos,
        b: GridPos,
    ): List<List<BoardCell>> {
        val mutable = grid.map { it.toMutableList() }.toMutableList()
        val pieceA = mutable[a.row][a.col].piece
        val pieceB = mutable[b.row][b.col].piece
        mutable[a.row][a.col] = mutable[a.row][a.col].copy(piece = pieceB)
        mutable[b.row][b.col] = mutable[b.row][b.col].copy(piece = pieceA)
        return mutable.map { it.toList() }
    }

    data class ExpandedClear(
        val cellsToClear: Set<GridPos>,
        val lasers: List<LaserEffect>,
        val shockwaves: List<ShockwaveEffect>,
        val arcs: List<ColorArcEffect>,
    )

    fun expandSpecialClears(
        grid: List<List<BoardCell>>,
        initialCells: Set<GridPos>,
        forcedColorBombTarget: Pair<GridPos, CandyColor>? = null,
    ): ExpandedClear {
        val size = grid.size
        val toClear = initialCells.toMutableSet()
        val processedSpecials = mutableSetOf<GridPos>()
        val queue = ArrayDeque<GridPos>()
        val lasers = mutableListOf<LaserEffect>()
        val shockwaves = mutableListOf<ShockwaveEffect>()
        val arcs = mutableListOf<ColorArcEffect>()

        initialCells.forEach { queue.add(it) }

        if (forcedColorBombTarget != null) {
            val (bombPos, targetColor) = forcedColorBombTarget
            processedSpecials.add(bombPos)
            toClear.add(bombPos)
            for (r in 0 until size) {
                for (c in 0 until size) {
                    val p = grid[r][c].piece
                    if (p != null && p.color == targetColor) {
                        val pos = GridPos(r, c)
                        if (toClear.add(pos)) queue.add(pos)
                        arcs.add(ColorArcEffect(nextId(), bombPos, pos, targetColor))
                    }
                }
            }
        }

        while (queue.isNotEmpty()) {
            val pos = queue.removeFirst()
            if (pos in processedSpecials) continue
            val piece = grid.getOrNull(pos.row)?.getOrNull(pos.col)?.piece ?: continue
            if (piece.special == SpecialType.NONE) continue
            processedSpecials.add(pos)

            when (piece.special) {
                SpecialType.STRIPED_H -> {
                    lasers.add(LaserEffect(nextId(), isHorizontal = true, index = pos.row, color = piece.color))
                    for (c in 0 until size) {
                        val np = GridPos(pos.row, c)
                        if (toClear.add(np)) queue.add(np)
                    }
                }
                SpecialType.STRIPED_V -> {
                    lasers.add(LaserEffect(nextId(), isHorizontal = false, index = pos.col, color = piece.color))
                    for (r in 0 until size) {
                        val np = GridPos(r, pos.col)
                        if (toClear.add(np)) queue.add(np)
                    }
                }
                SpecialType.WRAPPED -> {
                    shockwaves.add(ShockwaveEffect(nextId(), pos, 1.8f, piece.color))
                    for (r in (pos.row - 1).coerceAtLeast(0)..(pos.row + 1).coerceAtMost(size - 1)) {
                        for (c in (pos.col - 1).coerceAtLeast(0)..(pos.col + 1).coerceAtMost(size - 1)) {
                            val np = GridPos(r, c)
                            if (toClear.add(np)) queue.add(np)
                        }
                    }
                }
                SpecialType.COLOR_BOMB -> {
                    val dominantColor = findMostFrequentColor(grid)
                    for (r in 0 until size) {
                        for (c in 0 until size) {
                            val p = grid[r][c].piece
                            if (p != null && p.color == dominantColor) {
                                val np = GridPos(r, c)
                                if (toClear.add(np)) queue.add(np)
                                arcs.add(ColorArcEffect(nextId(), pos, np, dominantColor))
                            }
                        }
                    }
                }
                SpecialType.NONE -> Unit
            }
        }

        return ExpandedClear(toClear, lasers, shockwaves, arcs)
    }

    fun resolveSpecialCombo(
        grid: List<List<BoardCell>>,
        a: GridPos,
        b: GridPos,
    ): ExpandedClear? {
        val pieceA = grid[a.row][a.col].piece ?: return null
        val pieceB = grid[b.row][b.col].piece ?: return null
        val spA = pieceA.special
        val spB = pieceB.special
        if (spA == SpecialType.NONE && spB == SpecialType.NONE) return null

        val size = grid.size
        val cells = mutableSetOf(a, b)
        val lasers = mutableListOf<LaserEffect>()
        val shockwaves = mutableListOf<ShockwaveEffect>()
        val arcs = mutableListOf<ColorArcEffect>()

        // Color Bomb + Color Bomb = Clear entire board!
        if (spA == SpecialType.COLOR_BOMB && spB == SpecialType.COLOR_BOMB) {
            shockwaves.add(ShockwaveEffect(nextId(), b, size.toFloat(), CandyColor.PURPLE))
            for (r in 0 until size) {
                for (c in 0 until size) cells.add(GridPos(r, c))
            }
            return ExpandedClear(cells, lasers, shockwaves, arcs)
        }

        // Color Bomb + Anything
        if (spA == SpecialType.COLOR_BOMB || spB == SpecialType.COLOR_BOMB) {
            val bombPos = if (spA == SpecialType.COLOR_BOMB) a else b
            val otherPos = if (spA == SpecialType.COLOR_BOMB) b else a
            val otherPiece = grid[otherPos.row][otherPos.col].piece ?: return null
            val targetColor = otherPiece.color
            val boostedSpecial = otherPiece.special
            for (r in 0 until size) {
                for (c in 0 until size) {
                    val p = grid[r][c].piece
                    if (p != null && p.color == targetColor) {
                        val pos = GridPos(r, c)
                        cells.add(pos)
                        arcs.add(ColorArcEffect(nextId(), bombPos, pos, targetColor))
                        if (boostedSpecial == SpecialType.STRIPED_H || boostedSpecial == SpecialType.STRIPED_V) {
                            val horiz = random.nextBoolean()
                            lasers.add(LaserEffect(nextId(), horiz, if (horiz) r else c, targetColor))
                            if (horiz) {
                                for (cc in 0 until size) cells.add(GridPos(r, cc))
                            } else {
                                for (rr in 0 until size) cells.add(GridPos(rr, c))
                            }
                        } else if (boostedSpecial == SpecialType.WRAPPED) {
                            shockwaves.add(ShockwaveEffect(nextId(), pos, 1.8f, targetColor))
                            for (rr in (r - 1).coerceAtLeast(0)..(r + 1).coerceAtMost(size - 1)) {
                                for (cc in (c - 1).coerceAtLeast(0)..(c + 1).coerceAtMost(size - 1)) {
                                    cells.add(GridPos(rr, cc))
                                }
                            }
                        }
                    }
                }
            }
            return expandSpecialClears(grid, cells)
                .let { it.copy(lasers = lasers + it.lasers, shockwaves = shockwaves + it.shockwaves, arcs = arcs + it.arcs) }
        }

        // Only continue for special + special combos below
        if (spA == SpecialType.NONE || spB == SpecialType.NONE) return null

        val isStripedA = spA == SpecialType.STRIPED_H || spA == SpecialType.STRIPED_V
        val isStripedB = spB == SpecialType.STRIPED_H || spB == SpecialType.STRIPED_V

        when {
            // Striped + Striped -> Cross clear
            isStripedA && isStripedB -> {
                lasers.add(LaserEffect(nextId(), true, b.row, pieceA.color))
                lasers.add(LaserEffect(nextId(), false, b.col, pieceB.color))
                for (i in 0 until size) {
                    cells.add(GridPos(b.row, i))
                    cells.add(GridPos(i, b.col))
                }
            }
            // Striped + Wrapped -> Giant 3-row + 3-col cross!
            (isStripedA && spB == SpecialType.WRAPPED) || (spA == SpecialType.WRAPPED && isStripedB) -> {
                for (offset in -1..1) {
                    val rr = b.row + offset
                    if (rr in 0 until size) {
                        lasers.add(LaserEffect(nextId(), true, rr, pieceA.color))
                        for (c in 0 until size) cells.add(GridPos(rr, c))
                    }
                    val cc = b.col + offset
                    if (cc in 0 until size) {
                        lasers.add(LaserEffect(nextId(), false, cc, pieceB.color))
                        for (r in 0 until size) cells.add(GridPos(r, cc))
                    }
                }
                shockwaves.add(ShockwaveEffect(nextId(), b, 2.5f, CandyColor.ORANGE))
            }
            // Wrapped + Wrapped -> 5x5 mega blast!
            spA == SpecialType.WRAPPED && spB == SpecialType.WRAPPED -> {
                shockwaves.add(ShockwaveEffect(nextId(), b, 3.0f, pieceA.color))
                for (r in (b.row - 2).coerceAtLeast(0)..(b.row + 2).coerceAtMost(size - 1)) {
                    for (c in (b.col - 2).coerceAtLeast(0)..(b.col + 2).coerceAtMost(size - 1)) {
                        cells.add(GridPos(r, c))
                    }
                }
            }
            else -> return null
        }

        val expanded = expandSpecialClears(grid, cells)
        return expanded.copy(
            lasers = lasers + expanded.lasers,
            shockwaves = shockwaves + expanded.shockwaves,
            arcs = arcs + expanded.arcs,
        )
    }

    fun applyGravityAndRefill(
        grid: List<List<BoardCell>>,
        colorCount: Int,
    ): List<List<BoardCell>> {
        val size = grid.size
        val colors = availableColors(colorCount)
        val result = grid.map { it.toMutableList() }.toMutableList()

        for (c in 0 until size) {
            val survivors = mutableListOf<CandyPiece>()
            for (r in size - 1 downTo 0) {
                val p = result[r][c].piece
                if (p != null) survivors.add(p)
            }
            var writeRow = size - 1
            for (piece in survivors) {
                result[writeRow][c] = result[writeRow][c].copy(piece = piece)
                writeRow--
            }
            while (writeRow >= 0) {
                val color = colors[random.nextInt(colors.size)]
                result[writeRow][c] = result[writeRow][c].copy(piece = CandyPiece(nextId(), color))
                writeRow--
            }
        }
        return result.map { it.toList() }
    }

    fun findValidMove(grid: List<List<BoardCell>>): Pair<GridPos, GridPos>? {
        val size = grid.size
        val dirs = listOf(0 to 1, 1 to 0)
        for (r in 0 until size) {
            for (c in 0 until size) {
                val a = GridPos(r, c)
                val pA = grid[r][c].piece ?: continue
                for ((dr, dc) in dirs) {
                    val nr = r + dr
                    val nc = c + dc
                    if (nr >= size || nc >= size) continue
                    val b = GridPos(nr, nc)
                    val pB = grid[nr][nc].piece ?: continue

                    if (pA.special == SpecialType.COLOR_BOMB || pB.special == SpecialType.COLOR_BOMB) {
                        return a to b
                    }
                    if (pA.special != SpecialType.NONE && pB.special != SpecialType.NONE) {
                        return a to b
                    }
                    if (pA.color == pB.color) continue
                    val swapped = swapPieces(grid, a, b)
                    if (findRuns(swapped).isNotEmpty()) {
                        return a to b
                    }
                }
            }
        }
        return null
    }

    fun shuffleBoard(
        grid: List<List<BoardCell>>,
        colorCount: Int,
    ): List<List<BoardCell>> {
        val size = grid.size
        val colors = availableColors(colorCount)
        repeat(25) {
            val regularPositions = mutableListOf<GridPos>()
            val regularColors = mutableListOf<CandyColor>()
            for (r in 0 until size) {
                for (c in 0 until size) {
                    val p = grid[r][c].piece
                    if (p != null && p.special == SpecialType.NONE) {
                        regularPositions.add(GridPos(r, c))
                        regularColors.add(p.color)
                    }
                }
            }
            regularColors.shuffle(random)
            val mutable = grid.map { it.toMutableList() }.toMutableList()
            regularPositions.forEachIndexed { idx, pos ->
                val old = mutable[pos.row][pos.col].piece!!
                mutable[pos.row][pos.col] = mutable[pos.row][pos.col].copy(
                    piece = old.copy(id = nextId(), color = regularColors[idx])
                )
            }
            val candidate = mutable.map { it.toList() }
            if (findRuns(candidate).isEmpty() && findValidMove(candidate) != null) {
                return candidate
            }
        }
        // Fallback: guarantee one matchable triple without pre-existing match
        val fallback = grid.map { it.toMutableList() }.toMutableList()
        for (r in 0 until size) {
            for (c in 0 until size) {
                val old = fallback[r][c].piece ?: continue
                if (old.special == SpecialType.NONE) {
                    val picked = colors[(r * 2 + c) % colors.size]
                    fallback[r][c] = fallback[r][c].copy(piece = CandyPiece(nextId(), picked))
                }
            }
        }
        if (size >= 4) {
            val c0 = colors[0]
            fallback[0][0] = fallback[0][0].copy(piece = CandyPiece(nextId(), c0))
            fallback[0][1] = fallback[0][1].copy(piece = CandyPiece(nextId(), c0))
            fallback[1][2] = fallback[1][2].copy(piece = CandyPiece(nextId(), c0))
        }
        return fallback.map { it.toList() }
    }

    private fun findMostFrequentColor(grid: List<List<BoardCell>>): CandyColor {
        val counts = mutableMapOf<CandyColor, Int>()
        grid.forEach { row ->
            row.forEach { cell ->
                val p = cell.piece
                if (p != null && p.special != SpecialType.COLOR_BOMB) {
                    counts[p.color] = (counts[p.color] ?: 0) + 1
                }
            }
        }
        return counts.maxByOrNull { it.value }?.key ?: CandyColor.RED
    }
}
