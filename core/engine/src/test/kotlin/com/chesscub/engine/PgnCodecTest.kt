package com.chesscub.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PgnCodecTest {
    @Test
    fun `round trips fools mate through SAN`() {
        var board = ChessBoard.standard()
        val ucis = listOf("f2f3", "e7e5", "g2g4", "d8h4")
        val moves = ucis.map { uci ->
            val move = StandardChessEngine.generateLegalMoves(board).first { it.toUci() == uci }
            board = StandardChessEngine.applyMove(board, move)
            move
        }

        val pgn = PgnCodec.export(
            moves = moves,
            tags = mapOf("Event" to "Test", "Result" to "0-1"),
            result = "0-1",
        )
        val parsed = PgnCodec.parse(pgn)

        assertNull(parsed.error)
        assertNotNull(parsed.game)
        assertEquals(4, parsed.game?.moves?.size)
        assertEquals("0-1", parsed.game?.result)
        assertEquals("Test", parsed.game?.tags?.get("Event"))
        assertEquals(listOf("f2f3", "e7e5", "g2g4", "d8h4"), parsed.game?.moves?.map { it.toUci() })
        assertTrue(pgn.contains("Qh4#"))
    }

    @Test
    fun `rejects illegal SAN`() {
        val parsed = PgnCodec.parse(
            """
            [Event "Test"]

            1. Ke8 *
            """.trimIndent(),
        )

        assertNull(parsed.game)
        assertTrue(parsed.error?.contains("Illegal or unsupported SAN") == true)
    }

    @Test
    fun `parses castling and pawn move`() {
        val parsed = PgnCodec.parse("1. e4 e5 2. Nf3 Nc6 3. Bb5 a6 4. Ba4 Nf6 5. O-O")

        assertNull(parsed.error)
        assertNotNull(parsed.game)
        assertEquals(9, parsed.game?.moves?.size)
        assertTrue(parsed.game?.moves?.last()?.isCastleKingside == true)
    }

    @Test
    fun `round trips promotion and check suffix`() {
        val board = ChessBoard.fromFen("7k/P7/8/8/8/8/8/7K w - - 0 1")
        val move = StandardChessEngine.generateLegalMoves(board).first {
            it.to == Square.fromAlgebraic("a8") &&
                it.promotion == PieceType.QUEEN
        }
        val san = PgnCodec.moveToSan(board, move)
        val parsed = PgnCodec.parse(
            "[SetUp \"1\"]\n" +
                "[FEN \"7k/P7/8/8/8/8/8/7K w - - 0 1\"]\n" +
                "[Result \"1-0\"]\n\n1. $san",
        )

        assertNull(parsed.error)
        assertEquals("1-0", parsed.game?.result)
        assertEquals(move, parsed.game?.moves?.first())
        assertTrue(san.startsWith("a8=Q"))
    }

    @Test
    fun `round trips en passant capture`() {
        val board = ChessBoard.fromFen("7k/8/8/3pP3/8/8/8/7K w - d6 0 1")
        val move = StandardChessEngine.generateLegalMoves(board).first { it.isEnPassant }
        val san = PgnCodec.moveToSan(board, move)
        val parsed = PgnCodec.parse(
            "[SetUp \"1\"]\n" +
                "[FEN \"7k/8/8/3pP3/8/8/8/7K w - d6 0 1\"]\n\n1. $san",
        )

        assertNull(parsed.error)
        assertEquals(move, parsed.game?.moves?.first())
        assertEquals("exd6", san)
    }

    @Test
    fun `uses piece disambiguation in SAN`() {
        val board = ChessBoard.fromFen("7k/8/8/8/8/8/8/1N1NK3 w - - 0 1")
        val move = StandardChessEngine.generateLegalMoves(board).first {
            it.from == Square.fromAlgebraic("d1") &&
                it.to == Square.fromAlgebraic("c3")
        }
        val san = PgnCodec.moveToSan(board, move)
        val parsed = PgnCodec.parse(
            "[SetUp \"1\"]\n" +
                "[FEN \"7k/8/8/8/8/8/8/1N1NK3 w - - 0 1\"]\n\n1. $san",
        )

        assertNull(parsed.error)
        assertEquals(move, parsed.game?.moves?.first())
        assertEquals("Ndc3", san)
    }
}
