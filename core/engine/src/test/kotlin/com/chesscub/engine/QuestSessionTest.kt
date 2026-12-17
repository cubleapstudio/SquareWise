package com.chesscub.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class QuestSessionTest {

    @Test
    fun `4x4 kingless elephant rook collects stars around fence obstacle and supports undo`() {
        val board = ChessBoard.fromPieces(
            dimensions = BoardDimensions.MINI_4X4,
            pieces = mapOf(
                Square(0, 0) to Piece(PieceColor.WHITE, PieceType.ROOK),
            ),
            blockedSquares = setOf(Square(0, 1)), // Fence blocks horizontal slide right on row 0
        )
        val stars = setOf(Square(3, 0), Square(3, 3))
        val quest = QuestDefinition(
            id = "w2_l1",
            title = "Elephant's Star Dash",
            world = 2,
            order = 1,
            initialBoard = board,
            goal = QuestGoal.CollectAllStars(stars),
            maxMoves = 4,
            parMoves = 2,
            hintText = "Dash up to grab the first star, then turn right!",
        )

        val session = QuestSession(quest)
        // Fence at (0,1) should block moving right on row 0
        val legalDestinations = session.legalMovesFrom(Square(0, 0)).map { it.to }.toSet()
        assertEquals(setOf(Square(1, 0), Square(2, 0), Square(3, 0)), legalDestinations)

        // Move to first star
        session.makePlayerMove(Move(Square(0, 0), Square(3, 0)))
        assertEquals(QuestOutcome.IN_PROGRESS, session.state.outcome)
        assertEquals(setOf(Square(3, 0)), session.state.collectedStars)

        // Test undo
        session.undo()
        assertEquals(0, session.state.movesTaken)
        assertEquals(emptySet<Square>(), session.state.collectedStars)

        // Complete in par (2 moves)
        session.makePlayerMove(Move(Square(0, 0), Square(3, 0)))
        session.makePlayerMove(Move(Square(3, 0), Square(3, 3)))
        assertEquals(QuestOutcome.WON_THREE_STARS, session.state.outcome)
    }
}
