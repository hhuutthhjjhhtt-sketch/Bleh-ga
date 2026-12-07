package com.example.model

import kotlin.random.Random

data class GridCell(val row: Int, val col: Int)

data class MazeArrow(
    val id: Int,
    val cells: List<GridCell>,
    val exitDirection: ArrowDirection,
    val rarity: ArrowRarity
) {
    val head: GridCell get() = cells.last()
}

data class ArrowMazeBoard(
    val gridSize: Int,
    val arrows: List<MazeArrow>,
    val totalInitialArrows: Int,
    val hintedArrowId: Int? = null
)

object ArrowMazeGenerator {

    fun difficultyForLevel(level: Long): DifficultyTier = when {
        level >= 22 -> DifficultyTier.CELESTIAL
        level >= 15 -> DifficultyTier.DEMON
        level >= 10 -> DifficultyTier.EXTREME
        level >= 6 -> DifficultyTier.HARD
        level >= 3 -> DifficultyTier.MEDIUM
        else -> DifficultyTier.EASY
    }

    fun gridSizeForLevel(level: Long, difficulty: DifficultyTier = DifficultyTier.EASY): Int {
        val base = when {
            level <= 1 -> 4
            level <= 2 -> 5
            level <= 4 -> 6
            level <= 6 -> 7
            level <= 9 -> 8
            level <= 12 -> 10
            level <= 17 -> 12
            level <= 24 -> 14
            else -> 16
        }
        val bonus = when (difficulty) {
            DifficultyTier.EASY -> 0
            DifficultyTier.MEDIUM -> 1
            DifficultyTier.HARD -> 2
            DifficultyTier.EXTREME -> 3
            DifficultyTier.DEMON -> 4
            DifficultyTier.CELESTIAL -> 5
        }
        return (base + bonus).coerceIn(4, 16)
    }

    /**
     * Easy stages & low levels get shorter timers.
     * Harder stages (Hard / Extreme / Demon / Celestial) and higher levels
     * with lots of arrows receive much more time so large mazes feel fair and epic.
     */
    fun computeTimeBudgetSeconds(level: Long, difficulty: DifficultyTier, arrowCount: Int): Int {
        val safeLevel = level.coerceIn(1L, 9999L)
        val diffBaseSec = when (difficulty) {
            DifficultyTier.EASY -> 12
            DifficultyTier.MEDIUM -> 22
            DifficultyTier.HARD -> 36
            DifficultyTier.EXTREME -> 54
            DifficultyTier.DEMON -> 78
            DifficultyTier.CELESTIAL -> 105
        }
        val secPerArrow = when (difficulty) {
            DifficultyTier.EASY -> 1.4f
            DifficultyTier.MEDIUM -> 1.9f
            DifficultyTier.HARD -> 2.4f
            DifficultyTier.EXTREME -> 2.9f
            DifficultyTier.DEMON -> 3.4f
            DifficultyTier.CELESTIAL -> 3.9f
        }
        val levelBonus = ((safeLevel - 1L).coerceAtMost(200L) * 2L) + ((safeLevel / 100L).coerceAtMost(99L) * 2L)
        return (diffBaseSec + (arrowCount * secPerArrow).toInt() + levelBonus.toInt()).coerceIn(18, 600)
    }

    fun computeMatchDurationSeconds(level: Long, difficulty: DifficultyTier): Int {
        val safeLevel = level.coerceIn(1L, 9999L)
        val diffBase = when (difficulty) {
            DifficultyTier.EASY -> 35
            DifficultyTier.MEDIUM -> 50
            DifficultyTier.HARD -> 70
            DifficultyTier.EXTREME -> 95
            DifficultyTier.DEMON -> 125
            DifficultyTier.CELESTIAL -> 160
        }
        val lvlExtra = ((safeLevel - 1L).coerceAtMost(100L) * 2L) + ((safeLevel / 250L).coerceAtMost(40L) * 2L)
        return (diffBase + lvlExtra.toInt()).coerceIn(30, 420)
    }

    fun generateSolvableMaze(
        level: Long,
        difficulty: DifficultyTier = DifficultyTier.EASY,
        forcedRarity: ArrowRarity? = null,
        seed: Long? = null,
        activeEvent: GameEvent = GameEvent.NONE
    ): ArrowMazeBoard {
        val rng = if (seed != null) Random(seed) else Random(System.nanoTime())
        val n = gridSizeForLevel(level, difficulty)
        val occupied = Array(n) { BooleanArray(n) }
        val placed = mutableListOf<MazeArrow>()
        var nextId = 1
        var forcedPending = forcedRarity

        val minLen = if (n >= 10) 2 else 2
        val maxLen = when {
            n <= 5 -> 4
            n <= 8 -> 6
            n <= 12 -> 8
            else -> 10
        }

        // Constructive reverse-peel placement:
        // Each newly placed arrow A_i has an exit ray that misses all previously placed arrows {A_1..A_{i-1}}.
        // Therefore, removing arrows in reverse order A_m..A_1 is mathematically guaranteed 100% solvable.
        val attempts = n * n * 10
        repeat(attempts) {
            val emptyCells = mutableListOf<GridCell>()
            for (r in 0 until n) {
                for (c in 0 until n) {
                    if (!occupied[r][c]) emptyCells.add(GridCell(r, c))
                }
            }
            if (emptyCells.isEmpty()) return@repeat

            val start = emptyCells[rng.nextInt(emptyCells.size)]
            val targetLen = rng.nextInt(minLen, maxLen + 1)
            val path = mutableListOf(start)
            val inPath = HashSet<GridCell>().apply { add(start) }

            var current = start
            var lastDir: ArrowDirection? = null
            for (step in 1 until targetLen) {
                val neighbors = ArrowDirection.entries.mapNotNull { dir ->
                    val nr = current.row + dRow(dir)
                    val nc = current.col + dCol(dir)
                    val cell = GridCell(nr, nc)
                    if (nr in 0 until n && nc in 0 until n && !occupied[nr][nc] && !inPath.contains(cell)) {
                        dir to cell
                    } else null
                }
                if (neighbors.isEmpty()) break
                // Bias toward turns and clean bends so -| interlocking mazes feel engaging
                val turnBias = if (n >= 8) 0.42f else 0.55f
                val chosen = if (lastDir != null && rng.nextFloat() < turnBias) {
                    neighbors.firstOrNull { it.first == lastDir } ?: neighbors[rng.nextInt(neighbors.size)]
                } else {
                    neighbors[rng.nextInt(neighbors.size)]
                }
                lastDir = chosen.first
                current = chosen.second
                path.add(current)
                inPath.add(current)
            }

            if (path.size < 2) return@repeat

            // Exit direction MUST match the direction entering the head cell so the arrow head continues cleanly
            val prev = path[path.size - 2]
            val head = path.last()
            val exitDir = directionBetween(prev, head)

            // Verify exit ray from head along exitDir does not hit occupied cells OR self cells
            if (isRayClear(head, exitDir, n, occupied, inPath)) {
                path.forEach { occupied[it.row][it.col] = true }
                val rarity = forcedPending ?: rollRarity(level, rng, activeEvent)
                forcedPending = null
                placed.add(
                    MazeArrow(
                        id = nextId++,
                        cells = path,
                        exitDirection = exitDir,
                        rarity = rarity
                    )
                )
            }
        }

        // Fill remaining pair gaps on board edges so higher levels are densely packed with arrows
        for (r in 0 until n) {
            for (c in 0 until n) {
                if (!occupied[r][c]) {
                    val cell = GridCell(r, c)
                    val validDirs = ArrowDirection.entries.filter { dir ->
                        val nr = r + dRow(dir)
                        val nc = c + dCol(dir)
                        nr in 0 until n && nc in 0 until n && !occupied[nr][nc] &&
                            isRayClear(GridCell(nr, nc), dir, n, occupied, setOf(cell, GridCell(nr, nc)))
                    }
                    if (validDirs.isNotEmpty()) {
                        val dir = validDirs[rng.nextInt(validDirs.size)]
                        val second = GridCell(r + dRow(dir), c + dCol(dir))
                        occupied[r][c] = true
                        occupied[second.row][second.col] = true
                        val rarity = forcedPending ?: rollRarity(level, rng, activeEvent)
                        forcedPending = null
                        placed.add(MazeArrow(nextId++, listOf(cell, second), dir, rarity))
                    }
                }
            }
        }

        return ArrowMazeBoard(
            gridSize = n,
            arrows = placed,
            totalInitialArrows = placed.size
        )
    }

    fun isArrowBlocked(arrow: MazeArrow, allRemaining: List<MazeArrow>): Boolean {
        val occupiedByOthers = HashSet<GridCell>()
        allRemaining.forEach { other ->
            if (other.id != arrow.id) {
                occupiedByOthers.addAll(other.cells)
            }
        }
        val selfSet = arrow.cells.toHashSet()
        var r = arrow.head.row + dRow(arrow.exitDirection)
        var c = arrow.head.col + dCol(arrow.exitDirection)
        // Determine board bound conservatively from coordinates
        val maxCoord = (allRemaining.flatMap { it.cells }.maxOfOrNull { maxOf(it.row, it.col) } ?: 12) + 1
        while (r in 0 until maxCoord && c in 0 until maxCoord) {
            val cell = GridCell(r, c)
            if (occupiedByOthers.contains(cell) || selfSet.contains(cell)) {
                return true
            }
            r += dRow(arrow.exitDirection)
            c += dCol(arrow.exitDirection)
        }
        return false
    }

    fun findUnblockedArrow(board: ArrowMazeBoard): MazeArrow? {
        return board.arrows.firstOrNull { !isArrowBlocked(it, board.arrows) }
    }

    private fun isRayClear(
        head: GridCell,
        dir: ArrowDirection,
        n: Int,
        occupied: Array<BooleanArray>,
        selfCells: Set<GridCell>
    ): Boolean {
        var r = head.row + dRow(dir)
        var c = head.col + dCol(dir)
        while (r in 0 until n && c in 0 until n) {
            val cell = GridCell(r, c)
            if (occupied[r][c] || selfCells.contains(cell)) return false
            r += dRow(dir)
            c += dCol(dir)
        }
        return true
    }

    private fun rollRarity(level: Long, rng: Random, activeEvent: GameEvent = GameEvent.NONE): ArrowRarity {
        val safeLevel = level.coerceIn(1L, 9999L)
        val highTierBoost = (safeLevel / 1000.0).coerceAtMost(2.5) * 0.01
        when (activeEvent) {
            GameEvent.CELESTIAL -> if (rng.nextDouble() < 0.34) return ArrowRarity.CELESTIAL
            GameEvent.GOLDEN_RUSH -> if (rng.nextDouble() < 0.40) return if (rng.nextDouble() < 0.30) ArrowRarity.DIAMOND else ArrowRarity.GOLD
            GameEvent.RAINBOW_STORM -> if (rng.nextDouble() < 0.36) return ArrowRarity.RAINBOW
            GameEvent.VOID_ECLIPSE -> if (rng.nextDouble() < 0.36) return if (rng.nextDouble() < 0.35) ArrowRarity.AMETHYST else ArrowRarity.VOID
            GameEvent.NONE -> Unit
        }
        val r = rng.nextDouble()
        val celestial = (if (safeLevel >= 12) 0.015 else 0.004) + highTierBoost
        val amethyst = (if (safeLevel >= 8) 0.03 else 0.01) + highTierBoost
        val voidC = (if (safeLevel >= 5) 0.04 else 0.015) + highTierBoost
        val rainbow = 0.055 + highTierBoost
        val diamond = 0.09
        val gold = 0.14
        return when {
            r < celestial -> ArrowRarity.CELESTIAL
            r < celestial + amethyst -> ArrowRarity.AMETHYST
            r < celestial + amethyst + voidC -> ArrowRarity.VOID
            r < celestial + amethyst + voidC + rainbow -> ArrowRarity.RAINBOW
            r < celestial + amethyst + voidC + rainbow + diamond -> ArrowRarity.DIAMOND
            r < celestial + amethyst + voidC + rainbow + diamond + gold -> ArrowRarity.GOLD
            else -> ArrowRarity.STANDARD
        }
    }

    private fun dRow(dir: ArrowDirection): Int = when (dir) {
        ArrowDirection.UP -> -1
        ArrowDirection.DOWN -> 1
        ArrowDirection.LEFT -> 0
        ArrowDirection.RIGHT -> 0
    }

    private fun dCol(dir: ArrowDirection): Int = when (dir) {
        ArrowDirection.UP -> 0
        ArrowDirection.DOWN -> 0
        ArrowDirection.LEFT -> -1
        ArrowDirection.RIGHT -> 1
    }

    private fun directionBetween(from: GridCell, to: GridCell): ArrowDirection = when {
        to.row < from.row -> ArrowDirection.UP
        to.row > from.row -> ArrowDirection.DOWN
        to.col < from.col -> ArrowDirection.LEFT
        else -> ArrowDirection.RIGHT
    }
}
