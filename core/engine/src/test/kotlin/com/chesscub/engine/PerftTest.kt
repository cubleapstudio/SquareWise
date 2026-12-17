package com.chesscub.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class PerftTest {

    @Test
    fun `initial position perft depths 1 to 4`() {
        val board = ChessBoard.standard()
        assertEquals(20L, StandardChessEngine.perft(board, 1))
        assertEquals(400L, StandardChessEngine.perft(board, 2))
        assertEquals(8_902L, StandardChessEngine.perft(board, 3))
        assertEquals(197_281L, StandardChessEngine.perft(board, 4))
    }

    @Test
    fun `kiwipete position perft depths 1 to 3`() {
        val fen = "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1"
        val board = ChessBoard.fromFen(fen)
        assertEquals(48L, StandardChessEngine.perft(board, 1))
        assertEquals(2_039L, StandardChessEngine.perft(board, 2))
        assertEquals(97_862L, StandardChessEngine.perft(board, 3))
    }

    @Test
    fun `en passant discovered check position perft depths 1 to 4`() {
        val fen = "8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1"
        val board = ChessBoard.fromFen(fen)
        assertEquals(14L, StandardChessEngine.perft(board, 1))
        assertEquals(191L, StandardChessEngine.perft(board, 2))
        assertEquals(2_812L, StandardChessEngine.perft(board, 3))
        assertEquals(43_238L, StandardChessEngine.perft(board, 4))
    }

    @Test
    fun `promotion and castling edge case perft depths 1 to 3`() {
        val fen = "r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1"
        val board = ChessBoard.fromFen(fen)
        assertEquals(6L, StandardChessEngine.perft(board, 1))
        assertEquals(264L, StandardChessEngine.perft(board, 2))
        assertEquals(9_467L, StandardChessEngine.perft(board, 3))
    }
}
