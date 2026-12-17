package com.chesscub.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class BoardDimensionsTest {
    @Test
    fun `standard and mini board dimensions compute square count`() {
        assertEquals(64, BoardDimensions.STANDARD_8X8.squareCount)
        assertEquals(16, BoardDimensions.MINI_4X4.squareCount)
        assertEquals(25, BoardDimensions.MINI_5X5.squareCount)
        assertEquals(36, BoardDimensions.MINI_6X6.squareCount)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects board smaller than 4x4`() {
        BoardDimensions(3, 4)
    }
}
