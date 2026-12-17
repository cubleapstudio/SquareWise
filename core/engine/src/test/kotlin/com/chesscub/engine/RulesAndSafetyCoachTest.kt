package com.chesscub.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesAndSafetyCoachTest {

    @Test
    fun `fen round trip preserves standard start position`() {
        val board = ChessBoard.standard()
        assertEquals(ChessBoard.STANDARD_START_FEN, board.toFen())
    }

    @Test
    fun `fools mate detected as checkmate for black`() {
        var board = ChessBoard.standard()
        val moves = listOf("f2f3", "e7e5", "g2g4", "d8h4")
        for (uci in moves) {
            val move = StandardChessEngine.generateLegalMoves(board).first { it.toUci() == uci }
            board = StandardChessEngine.applyMove(board, move)
        }
        assertEquals(GameStatus.Checkmate(PieceColor.BLACK), StandardChessEngine.evaluateStatus(board))
    }

    @Test
    fun `stalemate detected accurately`() {
        val board = ChessBoard.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        assertEquals(GameStatus.Stalemate, StandardChessEngine.evaluateStatus(board))
    }

    @Test
    fun `castling blocked when passing through attacked square`() {
        // Black rook on f8 attacks f1, so White cannot castle kingside
        val board = ChessBoard.fromFen("5r2/8/8/8/8/8/8/R3K2R w KQ - 0 1")
        val ucis = StandardChessEngine.generateLegalMoves(board).map { it.toUci() }
        assertFalse("e1g1" in ucis)
        assertTrue("e1c1" in ucis)
    }

    @Test
    fun `capturing rook on home square revokes castling right`() {
        val board = ChessBoard.fromFen("r3k2r/8/8/8/8/8/1B6/4K3 w kq - 0 1")
        val captureRook = StandardChessEngine.generateLegalMoves(board).first { it.toUci() == "b2h8" }
        val next = StandardChessEngine.applyMove(board, captureRook)
        assertFalse(next.castlingRights.blackKingside)
        assertTrue(next.castlingRights.blackQueenside)
    }

    @Test
    fun `safety coach classifies free capture, risky square, and checkmate`() {
        // White Rook on a1 can capture undefended Black Pawn on a5 (CAPTURE_FREE),
        // step to d1 attacked by Black Knight on c3 (RISKY_UNDEFENDED),
        // or step to c1 (SAFE).
        val board = ChessBoard.fromFen("4k3/8/8/p7/8/2n5/8/R3K3 w - - 0 1")
        val coachMoves = SafetyCoach.analyzeMovesFrom(board, Square.fromAlgebraic("a1"))
            .associateBy { it.move.toUci() }

        assertEquals(MoveSafety.CAPTURE_FREE, coachMoves["a1a5"]?.safety)
        assertEquals(MoveSafety.RISKY_UNDEFENDED, coachMoves["a1d1"]?.safety)
        assertEquals(MoveSafety.SAFE, coachMoves["a1c1"]?.safety)

        // Checkmate detection in SafetyCoach
        val mateBoard = ChessBoard.fromFen("6k1/5ppp/8/8/8/8/8/R3K3 w - - 0 1")
        val mateMove = StandardChessEngine.generateLegalMoves(mateBoard).first { it.toUci() == "a1a8" }
        assertEquals(MoveSafety.CHECK_MATE, SafetyCoach.classifyMoveSafety(mateBoard, mateMove).safety)
    }
}
