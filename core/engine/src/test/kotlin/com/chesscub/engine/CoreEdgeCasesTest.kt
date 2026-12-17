package com.chesscub.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreEdgeCasesTest {

    @Test
    fun `en passant capture removes victim pawn and expires after one turn`() {
        val board = ChessBoard.fromFen("4k3/3p4/8/4P3/8/8/8/4K3 b - - 0 1")
        val doublePush = StandardChessEngine.generateLegalMoves(board).first { it.toUci() == "d7d5" }
        val afterDoublePush = StandardChessEngine.applyMove(board, doublePush)
        assertEquals(Square.fromAlgebraic("d6"), afterDoublePush.enPassantTarget)

        val epMove = StandardChessEngine.generateLegalMoves(afterDoublePush).first { it.toUci() == "e5d6" }
        assertTrue(epMove.isEnPassant)

        val afterEp = StandardChessEngine.applyMove(afterDoublePush, epMove)
        assertNull(afterEp[Square.fromAlgebraic("d5")])
        assertEquals(Piece(PieceColor.WHITE, PieceType.PAWN), afterEp[Square.fromAlgebraic("d6")])
        assertNull(afterEp.enPassantTarget)

        // If White plays a different move instead, en passant target must expire
        val kingMove = StandardChessEngine.generateLegalMoves(afterDoublePush).first { it.toUci() == "e1d1" }
        val afterKingMove = StandardChessEngine.applyMove(afterDoublePush, kingMove)
        assertNull(afterKingMove.enPassantTarget)
    }

    @Test
    fun `pinned piece cannot leave pin ray but can capture pinner`() {
        // White Rook on e2 is pinned to White King on e1 by Black Rook on e8
        val board = ChessBoard.fromFen("4r2k/8/8/8/8/8/4R3/4K3 w - - 0 1")
        val rookMoves = StandardChessEngine.generateLegalMovesFrom(board, Square.fromAlgebraic("e2"))
            .map { it.toUci() }
            .toSet()

        assertFalse("e2d2" in rookMoves)
        assertFalse("e2f2" in rookMoves)
        assertTrue("e2e3" in rookMoves)
        assertTrue("e2e8" in rookMoves)
    }

    @Test
    fun `double check restricts legal responses to king moves only`() {
        // White King on e1 is in double check from Black Rook on e8 and Black Knight on f3 (wait: Nf3 checks e1)
        // Use Black Rook on e8 + Black Bishop on b4 checking e1; White has a Queen on d2 that could block b4 or e8 individually, but not both
        val board = ChessBoard.fromFen("4r2k/8/8/8/1b6/8/3Q4/4K3 w - - 0 1")
        val legal = StandardChessEngine.generateLegalMoves(board)
        assertTrue(legal.isNotEmpty())
        assertTrue(legal.all { board[it.from]?.type == PieceType.KING })
    }

    @Test
    fun `pawn promotion supports all four pieces and multiple queens`() {
        val board = ChessBoard.fromFen("7k/P7/8/8/8/8/8/3QK3 w - - 0 1")
        val promos = StandardChessEngine.generateLegalMovesFrom(board, Square.fromAlgebraic("a7"))
        assertEquals(4, promos.size)
        assertEquals(
            setOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT),
            promos.mapNotNull { it.promotion }.toSet(),
        )

        val queenPromo = promos.first { it.promotion == PieceType.QUEEN }
        val next = StandardChessEngine.applyMove(board, queenPromo)
        val whiteQueens = next.allPieces().count { (_, p) ->
            p.color == PieceColor.WHITE && p.type == PieceType.QUEEN
        }
        assertEquals(2, whiteQueens)
    }

    @Test
    fun `insufficient material covers K vs K, K+B vs K, K+N vs K, and same-color bishops`() {
        assertTrue(StandardChessEngine.hasInsufficientMaterial(ChessBoard.fromFen("4k3/8/8/8/8/8/8/4K3 w - - 0 1")))
        assertTrue(StandardChessEngine.hasInsufficientMaterial(ChessBoard.fromFen("4k3/8/8/8/8/8/8/4KB2 w - - 0 1")))
        assertTrue(StandardChessEngine.hasInsufficientMaterial(ChessBoard.fromFen("4k3/8/8/8/8/8/8/4KN2 w - - 0 1")))
        // Same-color bishops (c1 dark, f8 dark -> wait: c1=0+2=2 even(dark), f8=7+5=12 even(dark))
        assertTrue(StandardChessEngine.hasInsufficientMaterial(ChessBoard.fromFen("5b1k/8/8/8/8/8/8/2B1K3 w - - 0 1")))
        // Opposite-color bishops (c1 dark, c8 light -> 0+2=2 even, 7+2=9 odd)
        assertFalse(StandardChessEngine.hasInsufficientMaterial(ChessBoard.fromFen("2b4k/8/8/8/8/8/8/2B1K3 w - - 0 1")))
    }

    @Test
    fun `fifty move rule and threefold repetition trigger draws`() {
        val fiftyMoveBoard = ChessBoard.fromFen("4k3/8/8/8/8/8/4R3/4K3 w - - 100 60")
        assertEquals(GameStatus.DrawFiftyMove, StandardChessEngine.evaluateStatus(fiftyMoveBoard))

        val normalBoard = ChessBoard.fromFen("4k3/8/8/8/8/8/4R3/4K3 w - - 0 1")
        val counts = mapOf(normalBoard.toPositionKey() to 3)
        assertEquals(
            GameStatus.DrawThreefoldRepetition,
            StandardChessEngine.evaluateStatus(normalBoard, counts),
        )
    }

    @Test
    fun `irrelevant en passant target produces identical position key for repetition`() {
        // After 1. e4, Black has no pawn on d4 or f4, so e3 is not a legal en-passant capture
        val start = ChessBoard.standard()
        val e4 = StandardChessEngine.generateLegalMoves(start).first { it.toUci() == "e2e4" }
        val afterE4 = StandardChessEngine.applyMove(start, e4)
        val sameWithoutEp = ChessBoard.fromFen("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1")
        assertEquals(sameWithoutEp.toPositionKey(), afterE4.toPositionKey())
    }

    @Test
    fun `quest session supports reach square, capture all enemies, and out of moves`() {
        val reachQuest = QuestDefinition(
            id = "w1_reach",
            title = "March to the Wall",
            world = 1,
            order = 1,
            initialBoard = ChessBoard.fromPieces(
                dimensions = BoardDimensions.MINI_4X4,
                pieces = mapOf(Square(1, 1) to Piece(PieceColor.WHITE, PieceType.PAWN)),
            ),
            goal = QuestGoal.ReachSquare(Square(3, 1)),
            maxMoves = 2,
            parMoves = 2,
        )
        val s1 = QuestSession(reachQuest)
        s1.makePlayerMove(Move(Square(1, 1), Square(2, 1)))
        assertEquals(QuestOutcome.IN_PROGRESS, s1.state.outcome)
        // Pawn promotes on row 3 (4x4 top row)
        val promoMove = s1.legalMovesFrom(Square(2, 1)).first { it.promotion == PieceType.QUEEN }
        s1.makePlayerMove(promoMove)
        assertEquals(QuestOutcome.WON_THREE_STARS, s1.state.outcome)

        // Out of moves test
        val limitedQuest = reachQuest.copy(maxMoves = 1)
        val s2 = QuestSession(limitedQuest)
        s2.makePlayerMove(Move(Square(1, 1), Square(2, 1)))
        assertEquals(QuestOutcome.LOST_OUT_OF_MOVES, s2.state.outcome)
    }
}
