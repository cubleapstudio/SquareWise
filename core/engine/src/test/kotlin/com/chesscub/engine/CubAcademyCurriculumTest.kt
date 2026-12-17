package com.chesscub.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CubAcademyCurriculumTest {

    @Test
    fun `curriculum has 6 worlds and unique quest ids`() {
        val worlds = CubAcademyCurriculum.worlds
        assertEquals(6, worlds.size)
        val allQuests = worlds.flatMap { it.quests }
        assertTrue(allQuests.size >= 15)
        assertEquals(allQuests.size, allQuests.map { it.id }.toSet().size)
    }

    @Test
    fun `world 6 castling and en passant quests are solvable in 1 move`() {
        val castleQuest = CubAcademyCurriculum.findQuestById("w6_l1")!!
        val castleSession = QuestSession(castleQuest)
        val castleMove = castleSession.legalMovesFrom(Square(0, 4)).first { it.isCastleKingside }
        castleSession.makePlayerMove(castleMove)
        assertEquals(QuestOutcome.WON_THREE_STARS, castleSession.state.outcome)

        val epQuest = CubAcademyCurriculum.findQuestById("w6_l2")!!
        val epSession = QuestSession(epQuest)
        val epMove = epSession.legalMovesFrom(Square(4, 4)).first { it.isEnPassant }
        epSession.makePlayerMove(epMove)
        assertEquals(QuestOutcome.WON_THREE_STARS, epSession.state.outcome)
    }

    @Test
    fun `world 5 checkmate quest is solvable in 1 move`() {
        val mateQuest = CubAcademyCurriculum.findQuestById("w5_l2")!!
        val session = QuestSession(mateQuest)
        val winningMove = StandardChessEngine.generateLegalMoves(session.state.board).firstOrNull { move ->
            val next = StandardChessEngine.applyMove(session.state.board, move)
            StandardChessEngine.evaluateStatus(next) is GameStatus.Checkmate
        }
        assertNotNull(winningMove)
        session.makePlayerMove(winningMove!!)
        assertEquals(QuestOutcome.WON_THREE_STARS, session.state.outcome)
    }
}
