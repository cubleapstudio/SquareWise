package com.chesscub.engine

enum class MoveSafety {
    SAFE,
    RISKY_UNDEFENDED,
    CAPTURE_FREE,
    CAPTURE_TRADE,
    CHECK_MATE,
}

sealed interface CoachReason {
    data object SafeSquare : CoachReason
    data class ThreatenedBy(val attackerType: PieceType, val attackerSquare: Square) : CoachReason
    data class CapturesFreePiece(val victimType: PieceType) : CoachReason
    data class CapturesTrade(val victimType: PieceType) : CoachReason
    data object DeliversCheck : CoachReason
    data object DeliversCheckmate : CoachReason

    fun toKidFriendlyText(): String = when (this) {
        SafeSquare -> "This square looks cozy and safe!"
        is ThreatenedBy -> "Watch out! The enemy ${attackerType.kidName} can jump here!"
        is CapturesFreePiece -> "Awesome! You can capture a free ${victimType.kidName}!"
        is CapturesTrade -> "Capture! Be careful, they might capture back."
        DeliversCheck -> "Roar! That puts the Lion King in Check!"
        DeliversCheckmate -> "Checkmate! You trapped the Lion King!"
    }
}

data class MoveCoachingInfo(
    val move: Move,
    val safety: MoveSafety,
    val reasons: List<CoachReason>,
)

object SafetyCoach {

    fun computeAttackMap(
        board: ChessBoard,
        byColor: PieceColor,
    ): Map<Square, List<Pair<Square, Piece>>> = buildMap {
        for (row in 0 until board.dimensions.rows) {
            for (col in 0 until board.dimensions.cols) {
                val sq = Square(row, col)
                val attackers = StandardChessEngine.attackersOf(board, sq, byColor)
                if (attackers.isNotEmpty()) {
                    put(sq, attackers)
                }
            }
        }
    }

    fun classifyMoveSafety(board: ChessBoard, move: Move): MoveCoachingInfo {
        val us = board.sideToMove
        val enemy = us.opposite()
        val captured = if (move.isEnPassant) {
            board[move.from.row, move.to.col]
        } else {
            board[move.to]
        }
        val nextBoard = StandardChessEngine.applyMove(board, move)

        // Check if this move delivers checkmate or check
        val hasEnemyKing = StandardChessEngine.findKing(nextBoard, enemy) != null
        val enemyLegalMoves = if (hasEnemyKing) {
            StandardChessEngine.generateLegalMoves(nextBoard)
        } else {
            emptyList()
        }
        val enemyInCheck = hasEnemyKing && StandardChessEngine.isInCheck(nextBoard, enemy)
        if (enemyInCheck && enemyLegalMoves.isEmpty()) {
            return MoveCoachingInfo(
                move = move,
                safety = MoveSafety.CHECK_MATE,
                reasons = listOf(CoachReason.DeliversCheckmate),
            )
        }

        val enemyAttackers = StandardChessEngine.attackersOf(nextBoard, move.to, enemy)
        val friendlyDefenders = StandardChessEngine.attackersOf(nextBoard, move.to, us)
        val reasons = mutableListOf<CoachReason>()

        if (enemyInCheck) {
            reasons.add(CoachReason.DeliversCheck)
        }

        val safety = when {
            captured != null && enemyAttackers.isEmpty() -> {
                reasons.add(CoachReason.CapturesFreePiece(captured.type))
                MoveSafety.CAPTURE_FREE
            }
            captured != null && enemyAttackers.isNotEmpty() -> {
                reasons.add(CoachReason.CapturesTrade(captured.type))
                enemyAttackers.firstOrNull()?.let { (sq, p) ->
                    reasons.add(CoachReason.ThreatenedBy(p.type, sq))
                }
                MoveSafety.CAPTURE_TRADE
            }
            enemyAttackers.isNotEmpty() && friendlyDefenders.isEmpty() -> {
                enemyAttackers.forEach { (sq, p) ->
                    reasons.add(CoachReason.ThreatenedBy(p.type, sq))
                }
                MoveSafety.RISKY_UNDEFENDED
            }
            enemyAttackers.isNotEmpty() -> {
                // Defended square, but still warn gently if a lower-value piece attacks us
                val movingPiece = nextBoard[move.to]
                val cheaperAttacker = enemyAttackers.firstOrNull { (_, p) ->
                    movingPiece != null && p.type.valueCp < movingPiece.type.valueCp
                }
                if (cheaperAttacker != null) {
                    reasons.add(CoachReason.ThreatenedBy(cheaperAttacker.second.type, cheaperAttacker.first))
                    MoveSafety.RISKY_UNDEFENDED
                } else {
                    if (reasons.isEmpty()) reasons.add(CoachReason.SafeSquare)
                    MoveSafety.SAFE
                }
            }
            else -> {
                if (reasons.isEmpty()) reasons.add(CoachReason.SafeSquare)
                MoveSafety.SAFE
            }
        }

        return MoveCoachingInfo(move = move, safety = safety, reasons = reasons)
    }

    fun analyzeMovesFrom(board: ChessBoard, from: Square): List<MoveCoachingInfo> =
        StandardChessEngine.generateLegalMovesFrom(board, from).map { move ->
            classifyMoveSafety(board, move)
        }
}
