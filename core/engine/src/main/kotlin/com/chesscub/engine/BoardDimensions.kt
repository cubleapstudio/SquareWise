package com.chesscub.engine

/**
 * Defines board geometry for standard 8x8 chess as well as 4x4–6x6 Cub Academy mini-boards.
 */
data class BoardDimensions(
    val rows: Int = 8,
    val cols: Int = 8,
) {
    init {
        require(rows in 4..8) { "Board rows must be between 4 and 8, got $rows" }
        require(cols in 4..8) { "Board cols must be between 4 and 8, got $cols" }
    }

    val squareCount: Int get() = rows * cols

    companion object {
        val STANDARD_8X8 = BoardDimensions(8, 8)
        val MINI_4X4 = BoardDimensions(4, 4)
        val MINI_5X5 = BoardDimensions(5, 5)
        val MINI_6X6 = BoardDimensions(6, 6)
    }
}
