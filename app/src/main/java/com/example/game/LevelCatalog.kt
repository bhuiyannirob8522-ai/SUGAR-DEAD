package com.example.game

object LevelCatalog {
    val milestoneLevels = setOf(5, 10, 15, 20, 25, 30)

    @Volatile
    private var liveLevelsOverlay: List<LevelDefinition> = emptyList()

    val allLevels: List<LevelDefinition>
        get() {
            if (liveLevelsOverlay.isEmpty()) return builtInLevels
            val merged = builtInLevels.associateBy { it.number }.toMutableMap()
            liveLevelsOverlay.forEach { merged[it.number] = it }
            return merged.values.sortedBy { it.number }
        }

    fun applyLiveLevels(levels: List<LevelDefinition>) {
        liveLevelsOverlay = levels
    }

    fun resetToBuiltIn() {
        liveLevelsOverlay = emptyList()
    }

    private fun jellyFromPattern(rows: List<String>): Map<GridPos, Int> {
        val map = mutableMapOf<GridPos, Int>()
        rows.forEachIndexed { r, line ->
            line.forEachIndexed { c, ch ->
                val depth = when (ch) {
                    '1' -> 1
                    '2' -> 2
                    else -> 0
                }
                if (depth > 0) map[GridPos(r, c)] = depth
            }
        }
        return map
    }

    private fun buildJellyLevel(
        number: Int,
        title: String,
        size: Int,
        moves: Int,
        stars: Triple<Int, Int, Int>,
        colors: Int,
        pattern: List<String>,
        extraGoals: List<GoalSpec> = emptyList(),
    ): LevelDefinition {
        val map = jellyFromPattern(pattern)
        val totalJelly = map.values.sum()
        val goals = buildList {
            if (totalJelly > 0) add(GoalSpec.ClearJelly(totalJelly))
            addAll(extraGoals)
        }
        return LevelDefinition(
            number = number,
            title = title,
            size = size,
            moves = moves,
            starScores = stars,
            colorCount = colors,
            jellyMap = map,
            goals = goals,
            hasMilestoneChest = number in milestoneLevels,
        )
    }

    private val builtInLevels: List<LevelDefinition> = listOf(
        // Levels 1-5: 7x7 inviting intro
        LevelDefinition(
            number = 1,
            title = "Candy Meadow",
            size = 7,
            moves = 16,
            starScores = Triple(900, 1800, 2800),
            colorCount = 4,
            jellyMap = emptyMap(),
            goals = listOf(GoalSpec.Score(900)),
        ),
        LevelDefinition(
            number = 2,
            title = "Berry Basket",
            size = 7,
            moves = 18,
            starScores = Triple(1200, 2200, 3400),
            colorCount = 4,
            jellyMap = emptyMap(),
            goals = listOf(
                GoalSpec.CollectCandy(CandyColor.RED, 14),
                GoalSpec.CollectCandy(CandyColor.BLUE, 14),
            ),
        ),
        buildJellyLevel(
            number = 3,
            title = "Frosting Lane",
            size = 7,
            moves = 18,
            stars = Triple(1400, 2500, 3800),
            colors = 4,
            pattern = listOf(
                ".......",
                ".......",
                "..111..",
                "..111..",
                "..111..",
                ".......",
                ".......",
            ),
        ),
        LevelDefinition(
            number = 4,
            title = "Citrus Splash",
            size = 7,
            moves = 20,
            starScores = Triple(1600, 2900, 4400),
            colorCount = 5,
            jellyMap = emptyMap(),
            goals = listOf(
                GoalSpec.CollectCandy(CandyColor.YELLOW, 18),
                GoalSpec.CollectCandy(CandyColor.GREEN, 18),
            ),
        ),
        buildJellyLevel(
            number = 5,
            title = "Sugar Gate",
            size = 7,
            moves = 22,
            stars = Triple(2000, 3500, 5200),
            colors = 5,
            pattern = listOf(
                ".......",
                ".11.11.",
                ".12121.",
                "..111..",
                ".12121.",
                ".11.11.",
                ".......",
            ),
        ),
        // Levels 6-20: 8x8 full tactical board
        LevelDefinition(
            number = 6,
            title = "Lollipop Bridge",
            size = 8,
            moves = 22,
            starScores = Triple(2400, 4000, 6000),
            colorCount = 5,
            jellyMap = emptyMap(),
            goals = listOf(
                GoalSpec.CollectCandy(CandyColor.PURPLE, 22),
                GoalSpec.Score(2400),
            ),
        ),
        buildJellyLevel(
            number = 7,
            title = "Icy Checker",
            size = 8,
            moves = 24,
            stars = Triple(2600, 4400, 6400),
            colors = 5,
            pattern = listOf(
                "........",
                ".1.1.1..",
                "..1.1.1.",
                ".1.1.1..",
                "..1.1.1.",
                ".1.1.1..",
                "..1.1.1.",
                "........",
            ),
        ),
        buildJellyLevel(
            number = 8,
            title = "Twin Islands",
            size = 8,
            moves = 24,
            stars = Triple(2800, 4600, 6800),
            colors = 5,
            pattern = listOf(
                "........",
                ".11..11.",
                ".12..21.",
                ".11..11.",
                ".11..11.",
                ".12..21.",
                ".11..11.",
                "........",
            ),
        ),
        LevelDefinition(
            number = 9,
            title = "Rainbow Falls",
            size = 8,
            moves = 23,
            starScores = Triple(3200, 5200, 7600),
            colorCount = 5,
            jellyMap = emptyMap(),
            goals = listOf(
                GoalSpec.CollectCandy(CandyColor.RED, 20),
                GoalSpec.CollectCandy(CandyColor.YELLOW, 20),
                GoalSpec.CollectCandy(CandyColor.GREEN, 20),
            ),
        ),
        buildJellyLevel(
            number = 10,
            title = "Caramel Plaza",
            size = 8,
            moves = 26,
            stars = Triple(3400, 5600, 8200),
            colors = 5,
            pattern = listOf(
                "........",
                "..1111..",
                ".122221.",
                ".12..21.",
                ".12..21.",
                ".122221.",
                "..1111..",
                "........",
            ),
        ),
        buildJellyLevel(
            number = 11,
            title = "Mint Canyon",
            size = 8,
            moves = 24,
            stars = Triple(3600, 5800, 8400),
            colors = 5,
            pattern = listOf(
                "........",
                "11....11",
                ".11..11.",
                "..1221..",
                "..1221..",
                ".11..11.",
                "11....11",
                "........",
            ),
            extraGoals = listOf(GoalSpec.CollectCandy(CandyColor.BLUE, 18)),
        ),
        LevelDefinition(
            number = 12,
            title = "Tangerine Grove",
            size = 8,
            moves = 22,
            starScores = Triple(3800, 6200, 9000),
            colorCount = 6,
            jellyMap = emptyMap(),
            goals = listOf(
                GoalSpec.CollectCandy(CandyColor.ORANGE, 22),
                GoalSpec.CollectCandy(CandyColor.PURPLE, 22),
            ),
        ),
        buildJellyLevel(
            number = 13,
            title = "Frosty Heart",
            size = 8,
            moves = 26,
            stars = Triple(3800, 6200, 9000),
            colors = 5,
            pattern = listOf(
                "........",
                ".11..11.",
                "12211221",
                "12222221",
                ".122221.",
                "..1221..",
                "...11...",
                "........",
            ),
        ),
        buildJellyLevel(
            number = 14,
            title = "Sprinkle Alley",
            size = 8,
            moves = 25,
            stars = Triple(4000, 6400, 9200),
            colors = 6,
            pattern = listOf(
                "........",
                "1.1..1.1",
                "1.1..1.1",
                "11211211",
                "11211211",
                "1.1..1.1",
                "1.1..1.1",
                "........",
            ),
        ),
        buildJellyLevel(
            number = 15,
            title = "Cupcake Tower",
            size = 8,
            moves = 28,
            stars = Triple(4400, 7000, 10200),
            colors = 5,
            pattern = listOf(
                "...11...",
                "..1221..",
                ".122221.",
                "11111111",
                "12222221",
                ".111111.",
                "..1221..",
                "........",
            ),
        ),
        LevelDefinition(
            number = 16,
            title = "Disco Swirl",
            size = 8,
            moves = 24,
            starScores = Triple(4600, 7400, 10600),
            colorCount = 6,
            jellyMap = emptyMap(),
            goals = listOf(
                GoalSpec.Score(5000),
                GoalSpec.CollectCandy(CandyColor.RED, 24),
                GoalSpec.CollectCandy(CandyColor.ORANGE, 24),
            ),
        ),
        buildJellyLevel(
            number = 17,
            title = "Glazed Diamond",
            size = 8,
            moves = 26,
            stars = Triple(4800, 7600, 11000),
            colors = 6,
            pattern = listOf(
                "...11...",
                "..1221..",
                ".121121.",
                "12122121",
                "12122121",
                ".121121.",
                "..1221..",
                "...11...",
            ),
        ),
        buildJellyLevel(
            number = 18,
            title = "Gumdrop Reef",
            size = 8,
            moves = 27,
            stars = Triple(5000, 7800, 11200),
            colors = 5,
            pattern = listOf(
                "11.11.11",
                "12.12.21",
                "...11...",
                ".122221.",
                ".122221.",
                "...11...",
                "12.12.21",
                "11.11.11",
            ),
            extraGoals = listOf(GoalSpec.CollectCandy(CandyColor.GREEN, 24)),
        ),
        buildJellyLevel(
            number = 19,
            title = "Ribbon Maze",
            size = 8,
            moves = 27,
            stars = Triple(5200, 8200, 11800),
            colors = 6,
            pattern = listOf(
                "11111111",
                "1......1",
                "1.2222.1",
                "1.2..2.1",
                "1.2..2.1",
                "1.2222.1",
                "1......1",
                "11111111",
            ),
        ),
        buildJellyLevel(
            number = 20,
            title = "Royal Citadel",
            size = 8,
            moves = 30,
            stars = Triple(6000, 9500, 13500),
            colors = 5,
            pattern = listOf(
                "11.11.11",
                "12122121",
                ".122221.",
                "12211221",
                "12211221",
                ".122221.",
                "12122121",
                "11.11.11",
            ),
        ),
    )

    fun getLevel(number: Int): LevelDefinition =
        allLevels.firstOrNull { it.number == number } ?: allLevels.first()
}
