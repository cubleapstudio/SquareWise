package com.chesscub.engine

import com.chesscub.engine.ai.ChessAiEngine
import kotlin.math.abs

data class MoveRecord(
    val plyIndex: Int,
    val side: PieceColor,
    val move: Move,
    val boardBefore: ChessBoard,
    val capturedPiece: Piece?,
)

data class TurningPoint(
    val fullMoveNumber: Int,
    val side: PieceColor,
    val move: Move,
    val evalSwingCp: Int,
    val headline: String,
    val detail: String,
)

data class GameSummary(
    val totalPlies: Int,
    val whiteCaptures: Int,
    val blackCaptures: Int,
    val turningPoint: TurningPoint?,
)

object GameSummaryAnalyzer {

    fun analyze(records: List<MoveRecord>): GameSummary {
        if (records.isEmpty()) {
            return GameSummary(
                totalPlies = 0,
                whiteCaptures = 0,
                blackCaptures = 0,
                turningPoint = null,
            )
        }

        val whiteCaptures = records.count { it.side == PieceColor.WHITE && it.capturedPiece != null }
        val blackCaptures = records.count { it.side == PieceColor.BLACK && it.capturedPiece != null }

        var bestRecord: MoveRecord = records.last()
        var bestAbsSwing = -1
        var bestSignedSwing = 0

        var prevWhiteEval = evaluateWhitePerspective(records.first().boardBefore)

        for (record in records) {
            val boardAfter = StandardChessEngine.applyMove(record.boardBefore, record.move)
            val statusAfter = StandardChessEngine.evaluateStatus(boardAfter)
            val whiteEvalAfter = when (statusAfter) {
                is GameStatus.Checkmate -> if (statusAfter.winner == PieceColor.WHITE) 25_000 else -25_000
                GameStatus.Stalemate -> 0
                else -> evaluateWhitePerspective(boardAfter)
            }

            val signedSwing = whiteEvalAfter - prevWhiteEval
            val absSwing = abs(signedSwing)
            if (absSwing > bestAbsSwing) {
                bestAbsSwing = absSwing
                bestSignedSwing = signedSwing
                bestRecord = record
            }
            prevWhiteEval = whiteEvalAfter
        }

        val turningPoint = buildTurningPoint(bestRecord, bestSignedSwing)
        return GameSummary(
            totalPlies = records.size,
            whiteCaptures = whiteCaptures,
            blackCaptures = blackCaptures,
            turningPoint = turningPoint,
        )
    }

    private fun evaluateWhitePerspective(board: ChessBoard): Int {
        val sideScore = ChessAiEngine.evaluate(board)
        return if (board.sideToMove == PieceColor.WHITE) sideScore else -sideScore
    }

    private fun buildTurningPoint(record: MoveRecord, whiteSignedSwing: Int): TurningPoint {
        val fullMove = (record.plyIndex / 2) + 1
        val sideLabel = if (record.side == PieceColor.WHITE) "Ivory" else "Midnight"
        val mover = record.boardBefore[record.move.from]?.type?.kidName ?: "Piece"
        val targetSq = record.move.to.toAlgebraic().uppercase()
        val boardAfter = StandardChessEngine.applyMove(record.boardBefore, record.move)
        val statusAfter = StandardChessEngine.evaluateStatus(boardAfter)

        val moverHelpedSelf = (record.side == PieceColor.WHITE && whiteSignedSwing > 0) ||
            (record.side == PieceColor.BLACK && whiteSignedSwing < 0)

        val headline = "Move $fullMove ($sideLabel): $mover to $targetSq"
        val detail = when {
            statusAfter is GameStatus.Checkmate ->
                "$sideLabel's $mover delivered Checkmate on $targetSq!"
            record.capturedPiece != null && moverHelpedSelf ->
                "$sideLabel's $mover captured the ${record.capturedPiece.type.kidName} on $targetSq — huge momentum swing!"
            !moverHelpedSelf && abs(whiteSignedSwing) >= 250 ->
                "Moving $mover to $targetSq left an opening for the other side. Watch out for undefended squares!"
            record.capturedPiece != null ->
                "Trading ${record.capturedPiece.type.kidName} on $targetSq shifted the balance!"
            else ->
                "This move on $targetSq changed control of the board!"
        }

        return TurningPoint(
            fullMoveNumber = fullMove,
            side = record.side,
            move = record.move,
            evalSwingCp = abs(whiteSignedSwing),
            headline = headline,
            detail = detail,
        )
    }
}
