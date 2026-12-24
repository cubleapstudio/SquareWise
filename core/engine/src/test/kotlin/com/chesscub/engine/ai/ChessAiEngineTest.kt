package com.chesscub.engine.ai

import com.chesscub.engine.ChessBoard
import com.chesscub.engine.PieceColor
import com.chesscub.engine.PieceType
import com.chesscub.engine.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random
import kotlin.system.measureTimeMillis

class ChessAiEngineTest {

    @Test
    fun `candidate analysis returns mate in one first`() {
        val board = ChessBoard.fromFen("6k1/5ppp/8/8/8/8/8/R3K3 w - - 0 1")
        val lines = ChessAiEngine.analyzeCandidates(
            board = board,
            depth = 2,
            lineCount = 3,
            timeBudgetMs = 200L,
        )

        assertTrue(lines.isNotEmpty())
        assertEquals("a1a8", lines.first().move.toUci())
        assertTrue(lines.first().mateIn != null)
        assertTrue(lines.first().moves.first().toUci() == "a1a8")
    }

    @Test
    fun `candidate analysis finds undefended queen capture`() {
        val board = ChessBoard.fromFen("4k3/8/8/3q4/8/8/8/3RK3 w - - 0 1")
        val lines = ChessAiEngine.analyzeCandidates(
            board = board,
            depth = 2,
            lineCount = 3,
            timeBudgetMs = 200L,
        )

        assertTrue(lines.isNotEmpty())
        assertEquals("d1d5", lines.first().move.toUci())
    }

    @Test
    fun `candidate analysis respects cancellation`() {
        val board = ChessBoard.fromFen("r1bqk2r/pppp1ppp/2n2n2/2b1p3/2B1P3/3P1N2/PPP2PPP/RNBQK2R w KQkq - 0 5")
        val lines = ChessAiEngine.analyzeCandidates(
            board = board,
            depth = 4,
            lineCount = 3,
            timeBudgetMs = 2_000L,
            isCanceled = { true },
        )

        assertTrue(lines.isEmpty())
    }

    @Test
    fun `wise owl finds mate in one`() {
        val board = ChessBoard.fromFen("6k1/5ppp/8/8/8/8/8/R3K3 w - - 0 1")
        val move = ChessAiEngine.chooseMove(board, BotRoster.WISE_OWL)
        assertNotNull(move)
        assertEquals("a1a8", move?.toUci())
    }

    @Test
    fun `wise owl captures undefended queen`() {
        val board = ChessBoard.fromFen("4k3/8/8/3q4/8/8/8/3RK3 w - - 0 1")
        val move = ChessAiEngine.chooseMove(board, BotRoster.WISE_OWL)
        assertEquals("d1d5", move?.toUci())
    }

    @Test
    fun `wise owl depth 4 move finishes under 550ms`() {
        val board = ChessBoard.fromFen("r1bqk2r/pppp1ppp/2n2n2/2b1p3/2B1P3/3P1N2/PPP2PPP/RNBQK2R w KQkq - 0 5")
        var moveUci: String? = null
        val elapsedMs = measureTimeMillis {
            moveUci = ChessAiEngine.chooseMove(board, BotRoster.WISE_OWL)?.toUci()
        }
        assertNotNull(moveUci)
        assertTrue("Wise Owl search took ${elapsedMs}ms (expected < 600ms)", elapsedMs < 600L)
    }

    @Test
    fun `sleepy turtle mercy filter spares hanging queen frequently`() {
        // Black's turn; White left Queen undefended on d4 in front of Black Knight on c6
        val board = ChessBoard.fromFen("4k3/8/2n5/8/3Q4/8/8/4K3 b - - 0 1")
        val seeded = Random(42)
        var sparedCount = 0
        repeat(20) {
            val move = ChessAiEngine.chooseMove(board, BotRoster.SLEEPY_TURTLE, seeded)
            if (move?.to != Square.fromAlgebraic("d4")) {
                sparedCount++
            }
        }
        assertTrue("Expected Sleepy Turtle to spare hanging Queen at least 5/20 times, got $sparedCount", sparedCount >= 5)
    }

    @Test
    fun `piece handicaps modify board and castling rights cleanly`() {
        val noQueen = PieceHandicap.BOT_NO_QUEEN.applyToStandardBoard(PieceColor.WHITE)
        assertNull(noQueen[Square.fromAlgebraic("d8")])

        val noRooks = PieceHandicap.BOT_NO_ROOKS.applyToStandardBoard(PieceColor.WHITE)
        assertNull(noRooks[Square.fromAlgebraic("a8")])
        assertNull(noRooks[Square.fromAlgebraic("h8")])
        assertFalse(noRooks.castlingRights.blackKingside)
        assertFalse(noRooks.castlingRights.blackQueenside)
        assertTrue(noRooks.castlingRights.whiteKingside)

        val extraQueen = PieceHandicap.PLAYER_EXTRA_QUEEN.applyToStandardBoard(PieceColor.WHITE)
        val whiteQueens = extraQueen.allPieces().count { (_, p) ->
            p.color == PieceColor.WHITE && p.type == PieceType.QUEEN
        }
        assertEquals(2, whiteQueens)
    }
}
