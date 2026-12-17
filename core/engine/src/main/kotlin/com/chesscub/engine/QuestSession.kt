package com.chesscub.engine

sealed interface QuestGoal {
    data class CollectAllStars(val stars: Set<Square>) : QuestGoal
    data class ReachSquare(val target: Square) : QuestGoal
    data class CaptureAllEnemies(val enemyColor: PieceColor = PieceColor.BLACK) : QuestGoal
    data object CheckmateEnemy : QuestGoal
}

data class QuestDefinition(
    val id: String,
    val title: String,
    val world: Int,
    val order: Int,
    val initialBoard: ChessBoard,
    val goal: QuestGoal,
    val maxMoves: Int? = null,
    val parMoves: Int? = null,
    val hintText: String = "",
)

enum class QuestOutcome {
    IN_PROGRESS,
    WON_THREE_STARS,
    WON_TWO_STARS,
    WON_ONE_STAR,
    LOST_OUT_OF_MOVES,
    LOST_NO_LEGAL_MOVES,
}

data class QuestState(
    val board: ChessBoard,
    val collectedStars: Set<Square>,
    val movesTaken: Int,
    val outcome: QuestOutcome,
)

/**
 * Curriculum wrapper sitting above [StandardChessEngine] so mini-board & star-collection
 * rules never leak into standard FIDE chess legality.
 */
class QuestSession(val definition: QuestDefinition) {
    private val history = ArrayDeque<QuestState>()

    var state: QuestState = QuestState(
        board = definition.initialBoard,
        collectedStars = emptySet(),
        movesTaken = 0,
        outcome = QuestOutcome.IN_PROGRESS,
    )
        private set

    fun legalMovesFrom(from: Square): List<Move> {
        if (state.outcome != QuestOutcome.IN_PROGRESS) return emptyList()
        return StandardChessEngine.generateLegalMovesFrom(state.board, from)
    }

    fun makePlayerMove(move: Move): QuestState {
        require(state.outcome == QuestOutcome.IN_PROGRESS) {
            "Cannot move after quest finished (${state.outcome})"
        }
        val legal = StandardChessEngine.generateLegalMoves(state.board)
        require(move in legal) { "Illegal quest move: $move" }

        history.addLast(state)

        var nextBoard = StandardChessEngine.applyMove(state.board, move)
        val nextStars = if (definition.goal is QuestGoal.CollectAllStars &&
            move.to in definition.goal.stars
        ) {
            state.collectedStars + move.to
        } else {
            state.collectedStars
        }
        val nextMoves = state.movesTaken + 1

        // In single-player star/reach quests without enemy pieces, keep turn on WHITE
        val hasEnemyPieces = nextBoard.allPieces().any { (_, p) -> p.color == PieceColor.BLACK }
        if (!hasEnemyPieces && nextBoard.sideToMove == PieceColor.BLACK) {
            nextBoard = nextBoard.withUpdates(sideToMove = PieceColor.WHITE)
        }

        val outcome = evaluateOutcome(nextBoard, nextStars, nextMoves, move)
        state = QuestState(
            board = nextBoard,
            collectedStars = nextStars,
            movesTaken = nextMoves,
            outcome = outcome,
        )
        return state
    }

    fun undo(): QuestState {
        val prev = history.removeLastOrNull() ?: return state
        state = prev
        return state
    }

    private fun evaluateOutcome(
        board: ChessBoard,
        collectedStars: Set<Square>,
        movesTaken: Int,
        lastMove: Move,
    ): QuestOutcome {
        val won = when (val goal = definition.goal) {
            is QuestGoal.CollectAllStars -> collectedStars.containsAll(goal.stars)
            is QuestGoal.ReachSquare -> lastMove.to == goal.target
            is QuestGoal.CaptureAllEnemies ->
                board.allPieces().none { (_, p) -> p.color == goal.enemyColor }
            QuestGoal.CheckmateEnemy ->
                StandardChessEngine.evaluateStatus(board) is GameStatus.Checkmate
        }

        if (won) {
            val par = definition.parMoves
            return when {
                par == null || movesTaken <= par -> QuestOutcome.WON_THREE_STARS
                movesTaken <= par + 2 -> QuestOutcome.WON_TWO_STARS
                else -> QuestOutcome.WON_ONE_STAR
            }
        }

        val maxMoves = definition.maxMoves
        if (maxMoves != null && movesTaken >= maxMoves) {
            return QuestOutcome.LOST_OUT_OF_MOVES
        }

        if (StandardChessEngine.generateLegalMoves(board).isEmpty()) {
            return QuestOutcome.LOST_NO_LEGAL_MOVES
        }

        return QuestOutcome.IN_PROGRESS
    }
}
