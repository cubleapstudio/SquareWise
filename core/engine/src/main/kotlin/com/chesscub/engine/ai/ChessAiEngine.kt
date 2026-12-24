package com.chesscub.engine.ai

import com.chesscub.engine.ChessBoard
import com.chesscub.engine.Move
import com.chesscub.engine.PieceColor
import com.chesscub.engine.PieceType
import com.chesscub.engine.StandardChessEngine
import kotlin.math.exp
import kotlin.random.Random

data class AnalysisLine(
    val move: Move,
    val scoreCp: Int,
    val mateIn: Int?,
    val moves: List<Move>,
)

enum class AnalysisStatus {
    IDLE,
    SEARCHING,
    COMPLETE,
    CANCELED,
}

object ChessAiEngine {

    private const val INF = 1_000_000
    private const val MATE_SCORE = 900_000

    fun analyzeCandidates(
        board: ChessBoard,
        depth: Int = 3,
        lineCount: Int = 3,
        timeBudgetMs: Long = 450L,
        isCanceled: () -> Boolean = { false },
    ): List<AnalysisLine> {
        val safeDepth = depth.coerceIn(1, 4)
        val safeLineCount = lineCount.coerceIn(1, 5)
        val deadlineNs = System.nanoTime() + timeBudgetMs.coerceIn(50L, 2_000L) * 1_000_000L
        val legalMoves = orderMoves(board, StandardChessEngine.generateLegalMoves(board))
        if (legalMoves.isEmpty()) return emptyList()

        val scored = mutableListOf<AnalysisLine>()
        for (move in legalMoves) {
            if (isCanceled() || System.nanoTime() >= deadlineNs) break
            val next = StandardChessEngine.applyMove(board, move)
            val score = -negamax(
                board = next,
                depth = (safeDepth - 1).coerceAtLeast(0),
                alpha = -INF,
                beta = INF,
                ply = 1,
                useQuiescence = safeDepth >= 3,
                deadlineNs = deadlineNs,
            )
            if (isCanceled() || System.nanoTime() >= deadlineNs) break

            val mateIn = mateDistance(score)
            scored += AnalysisLine(
                move = move,
                scoreCp = if (mateIn == null) score else 0,
                mateIn = mateIn,
                moves = buildPrincipalVariation(
                    board = board,
                    firstMove = move,
                    depth = safeDepth,
                    deadlineNs = deadlineNs,
                    isCanceled = isCanceled,
                ),
            )
        }
        if (scored.isEmpty()) return emptyList()

        return scored.sortedWith(
            compareByDescending<AnalysisLine> { it.mateIn != null && it.mateIn > 0 }
                .thenByDescending { it.mateIn }
                .thenByDescending { it.scoreCp }
        ).take(safeLineCount)
    }

    private fun buildPrincipalVariation(
        board: ChessBoard,
        firstMove: Move,
        depth: Int,
        deadlineNs: Long,
        isCanceled: () -> Boolean,
    ): List<Move> {
        val variation = mutableListOf(firstMove)
        var current = StandardChessEngine.applyMove(board, firstMove)
        repeat((depth - 1).coerceAtLeast(0)) {
            if (isCanceled() || System.nanoTime() >= deadlineNs) return variation
            val moves = orderMoves(current, StandardChessEngine.generateLegalMoves(current))
            if (moves.isEmpty()) return variation

            val best = moves.maxByOrNull { move ->
                val next = StandardChessEngine.applyMove(current, move)
                -negamax(
                    board = next,
                    depth = 0,
                    alpha = -INF,
                    beta = INF,
                    ply = variation.size,
                    useQuiescence = false,
                    deadlineNs = deadlineNs,
                )
            } ?: return variation
            variation += best
            current = StandardChessEngine.applyMove(current, best)
        }
        return variation
    }

    private fun mateDistance(score: Int): Int? {
        val distance = MATE_SCORE - kotlin.math.abs(score)
        if (distance <= 0 || distance > 100) return null
        val plies = (MATE_SCORE - kotlin.math.abs(score) + 1) / 2
        return if (plies in 1..50) if (score < 0) -plies else plies else null
    }

    private val PAWN_PST = intArrayOf(
        0,  0,  0,  0,  0,  0,  0,  0,
        5, 10, 10,-20,-20, 10, 10,  5,
        5, -5,-10,  0,  0,-10, -5,  5,
        0,  0,  0, 20, 20,  0,  0,  0,
        5,  5, 10, 25, 25, 10,  5,  5,
       10, 10, 20, 30, 30, 20, 10, 10,
       50, 50, 50, 50, 50, 50, 50, 50,
        0,  0,  0,  0,  0,  0,  0,  0,
    )

    private val KNIGHT_PST = intArrayOf(
       -50,-40,-30,-30,-30,-30,-40,-50,
       -40,-20,  0,  5,  5,  0,-20,-40,
       -30,  5, 10, 15, 15, 10,  5,-30,
       -30,  0, 15, 20, 20, 15,  0,-30,
       -30,  5, 15, 20, 20, 15,  5,-30,
       -30,  0, 10, 15, 15, 10,  0,-30,
       -40,-20,  0,  0,  0,  0,-20,-40,
       -50,-40,-30,-30,-30,-30,-40,-50,
    )

    private val BISHOP_PST = intArrayOf(
       -20,-10,-10,-10,-10,-10,-10,-20,
       -10,  5,  0,  0,  0,  0,  5,-10,
       -10, 10, 10, 10, 10, 10, 10,-10,
       -10,  0, 10, 10, 10, 10,  0,-10,
       -10,  5,  5, 10, 10,  5,  5,-10,
       -10,  0,  5, 10, 10,  5,  0,-10,
       -10,  0,  0,  0,  0,  0,  0,-10,
       -20,-10,-10,-10,-10,-10,-10,-20,
    )

    private val ROOK_PST = intArrayOf(
         0,  0,  0,  5,  5,  0,  0,  0,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
         5, 10, 10, 10, 10, 10, 10,  5,
         0,  0,  0,  0,  0,  0,  0,  0,
    )

    private val QUEEN_PST = intArrayOf(
       -20,-10,-10, -5, -5,-10,-10,-20,
       -10,  0,  5,  0,  0,  0,  0,-10,
       -10,  5,  5,  5,  5,  5,  0,-10,
         0,  0,  5,  5,  5,  5,  0, -5,
        -5,  0,  5,  5,  5,  5,  0, -5,
       -10,  0,  5,  5,  5,  5,  0,-10,
       -10,  0,  0,  0,  0,  0,  0,-10,
       -20,-10,-10, -5, -5,-10,-10,-20,
    )

    private val KING_PST = intArrayOf(
        20, 30, 10,  0,  0, 10, 30, 20,
        20, 20,  0,  0,  0,  0, 20, 20,
       -10,-20,-20,-20,-20,-20,-20,-10,
       -20,-30,-30,-40,-40,-30,-30,-20,
       -30,-40,-40,-50,-50,-40,-40,-30,
       -30,-40,-40,-50,-50,-40,-40,-30,
       -30,-40,-40,-50,-50,-40,-40,-30,
       -30,-40,-40,-50,-50,-40,-40,-30,
    )

    fun chooseMove(
        board: ChessBoard,
        profile: BotProfile,
        random: Random = Random.Default,
        timeBudgetMs: Long = 450L,
    ): Move? {
        val legalMoves = orderMoves(board, StandardChessEngine.generateLegalMoves(board))
        if (legalMoves.isEmpty()) return null
        if (legalMoves.size == 1) return legalMoves.first()

        val maxDepth = profile.searchDepth.coerceIn(1, 4)
        val deadlineNs = System.nanoTime() + timeBudgetMs * 1_000_000L
        val aggressionCp = (profile.playStyle.aggressionBias * 45f).toInt()
        val exactMode = profile.blunderChance == 0f && profile.softmaxTemperature <= 0.05f && !profile.mercyFilter

        var scoredMoves: List<Pair<Move, Int>> = legalMoves.map { it to 0 }
        var completedBest: Move = legalMoves.first()

        for (currentDepth in 1..maxDepth) {
            if (currentDepth > 1 && System.nanoTime() >= deadlineNs) break
            val useQuiescence = currentDepth >= 3
            var alpha = -INF
            val currentScores = mutableListOf<Pair<Move, Int>>()
            var aborted = false

            // Order previous iteration's best move first for maximum alpha-beta cutoffs
            val ordered = if (currentDepth == 1) {
                legalMoves
            } else {
                listOf(completedBest) + legalMoves.filter { it != completedBest }
            }

            for (move in ordered) {
                if (currentDepth > 1 && System.nanoTime() >= deadlineNs) {
                    aborted = true
                    break
                }
                val next = StandardChessEngine.applyMove(board, move)
                val childAlpha = if (exactMode) alpha else -INF
                var score = -negamax(
                    board = next,
                    depth = currentDepth - 1,
                    alpha = -INF,
                    beta = -childAlpha,
                    ply = 1,
                    useQuiescence = useQuiescence,
                    deadlineNs = if (currentDepth > 1) deadlineNs else Long.MAX_VALUE,
                )
                if (board[move.to] != null || move.isEnPassant) {
                    score += aggressionCp
                }
                currentScores.add(move to score)
                if (score > alpha) alpha = score
            }

            if (!aborted && currentScores.isNotEmpty()) {
                scoredMoves = currentScores.sortedByDescending { it.second }
                completedBest = scoredMoves.first().first
            }
        }

        val bestMove = completedBest

        // Beginner mercy filter: occasionally declines an exposed major-piece capture.
        if (profile.mercyFilter) {
            val captured = board[bestMove.to]
            if (captured != null && (captured.type == PieceType.QUEEN || captured.type == PieceType.ROOK)) {
                if (random.nextFloat() < 0.70f) {
                    val gentleMoves = scoredMoves.filter { (m, _) ->
                        val v = board[m.to]
                        v == null || (v.type != PieceType.QUEEN && v.type != PieceType.ROOK)
                    }
                    if (gentleMoves.isNotEmpty()) {
                        val pickRange = gentleMoves.take(minOf(4, gentleMoves.size))
                        return pickRange[random.nextInt(pickRange.size)].first
                    }
                }
            }
        }

        // Intentional oversight layer for adjustable training opponents.
        if (profile.blunderChance > 0f && random.nextFloat() < profile.blunderChance) {
            val pool = scoredMoves.take(minOf(8, scoredMoves.size))
            return sampleSoftmax(pool, profile.softmaxTemperature.coerceAtLeast(0.5f), random)
        }

        if (profile.softmaxTemperature > 0.05f) {
            val topPool = scoredMoves.take(minOf(3, scoredMoves.size))
            return sampleSoftmax(topPool, profile.softmaxTemperature, random)
        }

        return bestMove
    }

    private fun sampleSoftmax(
        candidates: List<Pair<Move, Int>>,
        temperature: Float,
        random: Random,
    ): Move {
        val maxScore = candidates.maxOf { it.second }
        val scale = (temperature * 120.0).coerceAtLeast(15.0)
        val weights = candidates.map { (_, score) ->
            exp(((score - maxScore).toDouble() / scale).coerceAtLeast(-20.0))
        }
        val total = weights.sum()
        var pick = random.nextDouble() * total
        for (i in candidates.indices) {
            pick -= weights[i]
            if (pick <= 0.0) return candidates[i].first
        }
        return candidates.last().first
    }

    private fun negamax(
        board: ChessBoard,
        depth: Int,
        alpha: Int,
        beta: Int,
        ply: Int,
        useQuiescence: Boolean,
        deadlineNs: Long,
    ): Int {
        if (System.nanoTime() >= deadlineNs) return evaluate(board)
        var a = alpha
        val moves = StandardChessEngine.generateLegalMoves(board)
        if (moves.isEmpty()) {
            return if (StandardChessEngine.isInCheck(board, board.sideToMove)) {
                -MATE_SCORE + ply
            } else {
                0
            }
        }
        if (board.halfmoveClock >= 100 || StandardChessEngine.hasInsufficientMaterial(board)) {
            return 0
        }
        if (depth <= 0) {
            return if (useQuiescence) {
                quiescence(board, a, beta, qDepth = 2)
            } else {
                evaluate(board)
            }
        }

        val ordered = orderMoves(board, moves)
        var best = -INF
        for (move in ordered) {
            val next = StandardChessEngine.applyMove(board, move)
            val score = -negamax(next, depth - 1, -beta, -a, ply + 1, useQuiescence, deadlineNs)
            if (score > best) best = score
            if (score > a) a = score
            if (a >= beta) break
        }
        return best
    }

    private fun quiescence(
        board: ChessBoard,
        alpha: Int,
        beta: Int,
        qDepth: Int,
    ): Int {
        val standPat = evaluate(board)
        if (standPat >= beta) return beta
        var a = if (standPat > alpha) standPat else alpha
        if (qDepth <= 0) return a

        val captures = orderMoves(
            board,
            StandardChessEngine.generateLegalMoves(board).filter {
                board[it.to] != null || it.isEnPassant || it.promotion != null
            },
        )
        for (move in captures) {
            val next = StandardChessEngine.applyMove(board, move)
            val score = -quiescence(next, -beta, -a, qDepth - 1)
            if (score >= beta) return beta
            if (score > a) a = score
        }
        return a
    }

    private fun orderMoves(board: ChessBoard, moves: List<Move>): List<Move> =
        moves.sortedByDescending { move ->
            val victim = board[move.to]
            val attacker = board[move.from]
            var score = 0
            if (victim != null) {
                score += 10_000 + victim.type.valueCp * 10 - (attacker?.type?.valueCp ?: 0)
            } else if (move.isEnPassant) {
                score += 10_900
            }
            if (move.promotion != null) {
                score += 8_000 + move.promotion.valueCp
            }
            score
        }

    fun evaluate(board: ChessBoard): Int {
        var whiteScore = 0
        var blackScore = 0
        val rows = board.dimensions.rows
        val cols = board.dimensions.cols

        for (row in 0 until rows) {
            for (col in 0 until cols) {
                val piece = board[row, col] ?: continue
                val pstRow = if (piece.color == PieceColor.WHITE) row else (rows - 1 - row)
                val pstIdx = if (rows == 8 && cols == 8) pstRow * 8 + col else -1
                val positional = if (pstIdx in 0..63) {
                    when (piece.type) {
                        PieceType.PAWN -> PAWN_PST[pstIdx]
                        PieceType.KNIGHT -> KNIGHT_PST[pstIdx]
                        PieceType.BISHOP -> BISHOP_PST[pstIdx]
                        PieceType.ROOK -> ROOK_PST[pstIdx]
                        PieceType.QUEEN -> QUEEN_PST[pstIdx]
                        PieceType.KING -> KING_PST[pstIdx]
                    }
                } else {
                    0
                }
                val total = piece.type.valueCp + positional
                if (piece.color == PieceColor.WHITE) {
                    whiteScore += total
                } else {
                    blackScore += total
                }
            }
        }
        val diff = whiteScore - blackScore
        return if (board.sideToMove == PieceColor.WHITE) diff else -diff
    }
}
