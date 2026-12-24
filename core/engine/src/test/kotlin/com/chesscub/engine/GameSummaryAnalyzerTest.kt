package com.chesscub.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSummaryAnalyzerTest {

    @Test
    fun `identifies fools mate checkmate move as key turning point`() {
        var board = ChessBoard.standard()
        val records = mutableListOf<MoveRecord>()
        val ucis = listOf("f2f3", "e7e5", "g2g4", "d8h4")
        ucis.forEachIndexed { idx, uci ->
            val move = StandardChessEngine.generateLegalMoves(board).first { it.toUci() == uci }
            records.add(
                MoveRecord(
                    plyIndex = idx,
                    side = board.sideToMove,
                    move = move,
                    boardBefore = board,
                    capturedPiece = board[move.to],
                ),
            )
            board = StandardChessEngine.applyMove(board, move)
        }

        val summary = GameSummaryAnalyzer.analyze(records)
        assertEquals(4, summary.totalPlies)
        assertNotNull(summary.turningPoint)
        assertEquals(2, summary.turningPoint?.fullMoveNumber)
        assertEquals(PieceColor.BLACK, summary.turningPoint?.side)
        assertEquals("d8h4", summary.turningPoint?.move?.toUci())
        assertTrue(summary.turningPoint?.detail?.contains("Checkmate") == true)
    }

    @Test
    fun `identifies big queen capture as turning point`() {
        // White Rook captures undefended Black Queen on d5
        val board0 = ChessBoard.fromFen("4k3/8/8/3q4/8/8/8/3RK3 w - - 0 1")
        val capMove = StandardChessEngine.generateLegalMoves(board0).first { it.toUci() == "d1d5" }
        val records = listOf(
            MoveRecord(
                plyIndex = 0,
                side = PieceColor.WHITE,
                move = capMove,
                boardBefore = board0,
                capturedPiece = board0[capMove.to],
            ),
        )

        val summary = GameSummaryAnalyzer.analyze(records)
        assertEquals(1, summary.whiteCaptures)
        assertEquals("d1d5", summary.turningPoint?.move?.toUci())
        assertTrue((summary.turningPoint?.evalSwingCp ?: 0) >= 800)
    }

    @Test
    fun `builds chronological turning points including checkmate`() {
        var board = ChessBoard.standard()
        val records = mutableListOf<MoveRecord>()
        val ucis = listOf("f2f3", "e7e5", "g2g4", "d8h4")
        ucis.forEachIndexed { idx, uci ->
            val move = StandardChessEngine.generateLegalMoves(board).first { it.toUci() == uci }
            records.add(
                MoveRecord(
                    plyIndex = idx,
                    side = board.sideToMove,
                    move = move,
                    boardBefore = board,
                    capturedPiece = board[move.to],
                ),
            )
            board = StandardChessEngine.applyMove(board, move)
        }

        val summary = GameSummaryAnalyzer.analyze(records)

        assertTrue(summary.turningPoints.isNotEmpty())
        assertEquals(3, summary.turningPoints.last().plyIndex)
        assertEquals("d8h4", summary.turningPoints.last().move.toUci())
        assertEquals(PieceColor.BLACK, summary.turningPoints.last().side)
    }
}
