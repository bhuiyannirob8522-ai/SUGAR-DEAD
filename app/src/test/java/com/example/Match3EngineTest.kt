package com.example

import com.example.game.BoardCell
import com.example.game.CandyColor
import com.example.game.CandyPiece
import com.example.game.GridPos
import com.example.game.LevelCatalog
import com.example.game.Match3Engine
import com.example.game.SpecialType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class Match3EngineTest {
    private val engine = Match3Engine(Random(42))

    private fun buildGrid(rows: List<String>): List<List<BoardCell>> {
        var id = 1L
        return rows.mapIndexed { r, line ->
            line.mapIndexed { c, ch ->
                val color = when (ch) {
                    'R' -> CandyColor.RED
                    'Y' -> CandyColor.YELLOW
                    'G' -> CandyColor.GREEN
                    'B' -> CandyColor.BLUE
                    'P' -> CandyColor.PURPLE
                    'O' -> CandyColor.ORANGE
                    else -> CandyColor.RED
                }
                BoardCell(r, c, CandyPiece(id++, color), jelly = 0)
            }
        }
    }

    @Test
    fun allLevelsHaveValidDimensionsAndNoInitialMatches() {
        for (level in LevelCatalog.allLevels) {
            val board = engine.createInitialBoard(level)
            assertEquals(level.size, board.size)
            assertTrue(board.all { it.size == level.size })
            val matches = engine.analyzeMatches(board)
            assertTrue("Level ${level.number} spawned with pre-existing matches", matches.matchedCells.isEmpty())
            assertNotNull("Level ${level.number} must have at least one valid move", engine.findValidMove(board))
        }
    }

    @Test
    fun matchFourCreatesStripedCandy() {
        val grid = buildGrid(
            listOf(
                "RRRRY",
                "GBPOG",
                "YGBPO",
                "PYGBP",
                "OYGBY",
            )
        )
        val analysis = engine.analyzeMatches(grid, preferredPositions = listOf(GridPos(0, 2)))
        assertEquals(4, analysis.matchedCells.size)
        assertEquals(1, analysis.spawns.size)
        assertEquals(SpecialType.STRIPED_H, analysis.spawns.first().special)
        assertEquals(GridPos(0, 2), analysis.spawns.first().pos)
    }

    @Test
    fun matchFiveCreatesColorBomb() {
        val grid = buildGrid(
            listOf(
                "RRRRR",
                "GBPOG",
                "YGBPO",
                "PYGBP",
                "OYGBY",
            )
        )
        val analysis = engine.analyzeMatches(grid)
        assertEquals(5, analysis.matchedCells.size)
        assertEquals(SpecialType.COLOR_BOMB, analysis.spawns.first().special)
    }

    @Test
    fun tShapeMatchCreatesWrappedCandy() {
        val grid = buildGrid(
            listOf(
                "RRRYG",
                "GRGBP",
                "BRPYO",
                "YGBPO",
                "PYGBY",
            )
        )
        val analysis = engine.analyzeMatches(grid)
        assertEquals(5, analysis.matchedCells.size)
        assertEquals(SpecialType.WRAPPED, analysis.spawns.first().special)
        assertEquals(GridPos(0, 1), analysis.spawns.first().pos)
    }

    @Test
    fun stripedPlusWrappedClearsMegaCross() {
        val grid = buildGrid(
            listOf(
                "GBPOY",
                "YGBPO",
                "PYGBP",
                "OYGBY",
                "BPOYG",
            )
        ).map { it.toMutableList() }.toMutableList()
        grid[2][2] = grid[2][2].copy(piece = CandyPiece(901, CandyColor.RED, SpecialType.STRIPED_H))
        grid[2][3] = grid[2][3].copy(piece = CandyPiece(902, CandyColor.BLUE, SpecialType.WRAPPED))

        val combo = engine.resolveSpecialCombo(grid, GridPos(2, 2), GridPos(2, 3))
        assertNotNull(combo)
        // Rows 1,2,3 and cols 2,3,4 on 5x5 grid => 25 - 4 = 21 cells
        assertTrue(combo!!.cellsToClear.size >= 21)
    }

    @Test
    fun gravityAndRefillFillsAllCells() {
        val grid = buildGrid(
            listOf(
                "RYGB",
                "GBRY",
                "YRGB",
                "BRYG",
            )
        ).map { it.toMutableList() }.toMutableList()
        grid[3][1] = grid[3][1].copy(piece = null)
        grid[2][1] = grid[2][1].copy(piece = null)

        val refilled = engine.applyGravityAndRefill(grid, colorCount = 4)
        assertTrue(refilled.all { row -> row.all { it.piece != null } })
    }
}
