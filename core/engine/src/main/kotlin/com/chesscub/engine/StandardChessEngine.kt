package com.chesscub.engine

object StandardChessEngine {
    private val KNIGHT_OFFSETS = arrayOf(
        -2 to -1, -2 to 1, -1 to -2, -1 to 2,
        1 to -2, 1 to 2, 2 to -1, 2 to 1,
    )
    private val BISHOP_DIRS = arrayOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
    private val ROOK_DIRS = arrayOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
    private val ALL_DIRS = BISHOP_DIRS + ROOK_DIRS
    private val PROMOTION_PIECES = listOf(
        PieceType.QUEEN,
        PieceType.ROOK,
        PieceType.BISHOP,
        PieceType.KNIGHT,
    )

    fun findKing(board: ChessBoard, color: PieceColor): Square? {
        for (row in 0 until board.dimensions.rows) {
            for (col in 0 until board.dimensions.cols) {
                val piece = board[row, col]
                if (piece != null && piece.color == color && piece.type == PieceType.KING) {
                    return Square(row, col)
                }
            }
        }
        return null
    }

    fun isInCheck(board: ChessBoard, color: PieceColor): Boolean {
        val kingSq = findKing(board, color) ?: return false
        return isSquareAttacked(board, kingSq, color.opposite())
    }

    fun isSquareAttacked(board: ChessBoard, target: Square, byColor: PieceColor): Boolean =
        attackersOf(board, target, byColor).isNotEmpty()

    fun attackersOf(
        board: ChessBoard,
        target: Square,
        byColor: PieceColor,
    ): List<Pair<Square, Piece>> {
        if (board.isBlocked(target)) return emptyList()
        val attackers = mutableListOf<Pair<Square, Piece>>()

        // Pawns attacking `target`: a `byColor` pawn attacks forward from its row to target.row
        val pawnSourceRow = target.row - if (byColor == PieceColor.WHITE) 1 else -1
        for (dc in intArrayOf(-1, 1)) {
            val sc = target.col + dc
            if (board.isInBounds(pawnSourceRow, sc)) {
                val p = board[pawnSourceRow, sc]
                if (p != null && p.color == byColor && p.type == PieceType.PAWN) {
                    attackers.add(Square(pawnSourceRow, sc) to p)
                }
            }
        }

        // Knights
        for ((dr, dc) in KNIGHT_OFFSETS) {
            val r = target.row + dr
            val c = target.col + dc
            if (board.isInBounds(r, c)) {
                val p = board[r, c]
                if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) {
                    attackers.add(Square(r, c) to p)
                }
            }
        }

        // Kings (adjacent)
        for ((dr, dc) in ALL_DIRS) {
            val r = target.row + dr
            val c = target.col + dc
            if (board.isInBounds(r, c)) {
                val p = board[r, c]
                if (p != null && p.color == byColor && p.type == PieceType.KING) {
                    attackers.add(Square(r, c) to p)
                }
            }
        }

        // Diagonal sliders (Bishop, Queen)
        for ((dr, dc) in BISHOP_DIRS) {
            var r = target.row + dr
            var c = target.col + dc
            while (board.isInBounds(r, c)) {
                val sq = Square(r, c)
                if (board.isBlocked(sq)) break
                val p = board[r, c]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        attackers.add(sq to p)
                    }
                    break
                }
                r += dr
                c += dc
            }
        }

        // Orthogonal sliders (Rook, Queen)
        for ((dr, dc) in ROOK_DIRS) {
            var r = target.row + dr
            var c = target.col + dc
            while (board.isInBounds(r, c)) {
                val sq = Square(r, c)
                if (board.isBlocked(sq)) break
                val p = board[r, c]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        attackers.add(sq to p)
                    }
                    break
                }
                r += dr
                c += dc
            }
        }

        return attackers
    }

    fun generateLegalMoves(board: ChessBoard): List<Move> {
        val us = board.sideToMove
        val hasKing = findKing(board, us) != null
        val pseudo = generatePseudoLegalMoves(board)
        if (!hasKing) return pseudo // Supports kingless mini-board quests cleanly
        return pseudo.filter { move ->
            val next = applyMove(board, move)
            !isInCheck(next, us)
        }
    }

    fun generateLegalMovesFrom(board: ChessBoard, from: Square): List<Move> =
        generateLegalMoves(board).filter { it.from == from }

    fun generatePseudoLegalMoves(board: ChessBoard): List<Move> {
        val moves = mutableListOf<Move>()
        val us = board.sideToMove
        for (row in 0 until board.dimensions.rows) {
            for (col in 0 until board.dimensions.cols) {
                val piece = board[row, col] ?: continue
                if (piece.color != us) continue
                val from = Square(row, col)
                when (piece.type) {
                    PieceType.PAWN -> addPawnMoves(board, from, us, moves)
                    PieceType.KNIGHT -> addKnightMoves(board, from, us, moves)
                    PieceType.BISHOP -> addSlidingMoves(board, from, us, BISHOP_DIRS, moves)
                    PieceType.ROOK -> addSlidingMoves(board, from, us, ROOK_DIRS, moves)
                    PieceType.QUEEN -> addSlidingMoves(board, from, us, ALL_DIRS, moves)
                    PieceType.KING -> addKingMoves(board, from, us, moves)
                }
            }
        }
        return moves
    }

    private fun addPawnMoves(
        board: ChessBoard,
        from: Square,
        us: PieceColor,
        out: MutableList<Move>,
    ) {
        val dir = if (us == PieceColor.WHITE) 1 else -1
        val promoRow = if (us == PieceColor.WHITE) board.dimensions.rows - 1 else 0
        val startRow = if (us == PieceColor.WHITE) 1 else board.dimensions.rows - 2

        // Single push
        val oneRow = from.row + dir
        if (board.isInBounds(oneRow, from.col)) {
            val oneSq = Square(oneRow, from.col)
            if (!board.isBlocked(oneSq) && board[oneSq] == null) {
                if (oneRow == promoRow) {
                    for (promo in PROMOTION_PIECES) {
                        out.add(Move(from, oneSq, promotion = promo))
                    }
                } else {
                    out.add(Move(from, oneSq))
                    // Double push (only when board has at least 6 rows or standard start row)
                    val twoRow = from.row + 2 * dir
                    if (from.row == startRow && board.dimensions.rows >= 6 && board.isInBounds(twoRow, from.col)) {
                        val twoSq = Square(twoRow, from.col)
                        if (!board.isBlocked(twoSq) && board[twoSq] == null) {
                            out.add(Move(from, twoSq))
                        }
                    }
                }
            }
        }

        // Captures (including en passant)
        for (dc in intArrayOf(-1, 1)) {
            val capCol = from.col + dc
            if (!board.isInBounds(oneRow, capCol)) continue
            val capSq = Square(oneRow, capCol)
            if (board.isBlocked(capSq)) continue
            val targetPiece = board[capSq]
            if (targetPiece != null && targetPiece.color != us) {
                if (oneRow == promoRow) {
                    for (promo in PROMOTION_PIECES) {
                        out.add(Move(from, capSq, promotion = promo))
                    }
                } else {
                    out.add(Move(from, capSq))
                }
            } else if (board.enPassantTarget == capSq) {
                val epVictimSq = Square(from.row, capCol)
                val epVictim = board[epVictimSq]
                if (epVictim != null && epVictim.color != us && epVictim.type == PieceType.PAWN) {
                    out.add(Move(from, capSq, isEnPassant = true))
                }
            }
        }
    }

    private fun addKnightMoves(
        board: ChessBoard,
        from: Square,
        us: PieceColor,
        out: MutableList<Move>,
    ) {
        for ((dr, dc) in KNIGHT_OFFSETS) {
            val r = from.row + dr
            val c = from.col + dc
            if (!board.isInBounds(r, c)) continue
            val to = Square(r, c)
            if (board.isBlocked(to)) continue
            val dest = board[to]
            if (dest == null || dest.color != us) {
                out.add(Move(from, to))
            }
        }
    }

    private fun addSlidingMoves(
        board: ChessBoard,
        from: Square,
        us: PieceColor,
        dirs: Array<Pair<Int, Int>>,
        out: MutableList<Move>,
    ) {
        for ((dr, dc) in dirs) {
            var r = from.row + dr
            var c = from.col + dc
            while (board.isInBounds(r, c)) {
                val to = Square(r, c)
                if (board.isBlocked(to)) break
                val dest = board[to]
                if (dest == null) {
                    out.add(Move(from, to))
                } else {
                    if (dest.color != us) out.add(Move(from, to))
                    break
                }
                r += dr
                c += dc
            }
        }
    }

    private fun addKingMoves(
        board: ChessBoard,
        from: Square,
        us: PieceColor,
        out: MutableList<Move>,
    ) {
        for ((dr, dc) in ALL_DIRS) {
            val r = from.row + dr
            val c = from.col + dc
            if (!board.isInBounds(r, c)) continue
            val to = Square(r, c)
            if (board.isBlocked(to)) continue
            val dest = board[to]
            if (dest == null || dest.color != us) {
                out.add(Move(from, to))
            }
        }

        // Castling on standard 8x8 board
        if (board.dimensions == BoardDimensions.STANDARD_8X8) {
            val homeRow = if (us == PieceColor.WHITE) 0 else 7
            val enemy = us.opposite()
            if (from.row == homeRow && from.col == 4 && !isSquareAttacked(board, from, enemy)) {
                val canKingside = if (us == PieceColor.WHITE) {
                    board.castlingRights.whiteKingside
                } else {
                    board.castlingRights.blackKingside
                }
                if (canKingside) {
                    val fSq = Square(homeRow, 5)
                    val gSq = Square(homeRow, 6)
                    val rookSq = Square(homeRow, 7)
                    val rook = board[rookSq]
                    if (rook != null && rook.color == us && rook.type == PieceType.ROOK &&
                        board[fSq] == null && board[gSq] == null &&
                        !isSquareAttacked(board, fSq, enemy) &&
                        !isSquareAttacked(board, gSq, enemy)
                    ) {
                        out.add(Move(from, gSq, isCastleKingside = true))
                    }
                }

                val canQueenside = if (us == PieceColor.WHITE) {
                    board.castlingRights.whiteQueenside
                } else {
                    board.castlingRights.blackQueenside
                }
                if (canQueenside) {
                    val dSq = Square(homeRow, 3)
                    val cSq = Square(homeRow, 2)
                    val bSq = Square(homeRow, 1)
                    val rookSq = Square(homeRow, 0)
                    val rook = board[rookSq]
                    if (rook != null && rook.color == us && rook.type == PieceType.ROOK &&
                        board[dSq] == null && board[cSq] == null && board[bSq] == null &&
                        !isSquareAttacked(board, dSq, enemy) &&
                        !isSquareAttacked(board, cSq, enemy)
                    ) {
                        out.add(Move(from, cSq, isCastleQueenside = true))
                    }
                }
            }
        }
    }

    fun applyMove(board: ChessBoard, move: Move): ChessBoard {
        val movingPiece = requireNotNull(board[move.from]) {
            "No piece at source square ${move.from}"
        }
        val cols = board.dimensions.cols
        val capturedPiece = if (move.isEnPassant) {
            board[move.from.row, move.to.col]
        } else {
            board[move.to]
        }

        val nextEpTarget = if (movingPiece.type == PieceType.PAWN &&
            kotlin.math.abs(move.to.row - move.from.row) == 2
        ) {
            Square((move.from.row + move.to.row) / 2, move.from.col)
        } else {
            null
        }

        val nextCastling = updateCastlingRights(board.castlingRights, movingPiece, move)
        val nextHalfmove = if (movingPiece.type == PieceType.PAWN || capturedPiece != null) {
            0
        } else {
            board.halfmoveClock + 1
        }
        val nextFullmove = if (board.sideToMove == PieceColor.BLACK) {
            board.fullmoveNumber + 1
        } else {
            board.fullmoveNumber
        }

        return board.withUpdates(
            sideToMove = board.sideToMove.opposite(),
            castlingRights = nextCastling,
            enPassantTarget = nextEpTarget,
            halfmoveClock = nextHalfmove,
            fullmoveNumber = nextFullmove,
        ) { grid ->
            grid[move.from.row * cols + move.from.col] = null
            if (move.isEnPassant) {
                grid[move.from.row * cols + move.to.col] = null
            }
            if (move.isCastleKingside) {
                val r = move.from.row
                grid[r * cols + 5] = grid[r * cols + 7]
                grid[r * cols + 7] = null
            } else if (move.isCastleQueenside) {
                val r = move.from.row
                grid[r * cols + 3] = grid[r * cols + 0]
                grid[r * cols + 0] = null
            }
            val placedPiece = if (move.promotion != null) {
                Piece(movingPiece.color, move.promotion)
            } else {
                movingPiece
            }
            grid[move.to.row * cols + move.to.col] = placedPiece
        }
    }

    private fun updateCastlingRights(
        rights: CastlingRights,
        movingPiece: Piece,
        move: Move,
    ): CastlingRights {
        var wk = rights.whiteKingside
        var wq = rights.whiteQueenside
        var bk = rights.blackKingside
        var bq = rights.blackQueenside

        if (movingPiece.type == PieceType.KING) {
            if (movingPiece.color == PieceColor.WHITE) {
                wk = false
                wq = false
            } else {
                bk = false
                bq = false
            }
        }
        // Moving or capturing on rook home squares clears corresponding right
        val touched = listOf(move.from, move.to)
        for (sq in touched) {
            when (sq) {
                Square(0, 7) -> wk = false
                Square(0, 0) -> wq = false
                Square(7, 7) -> bk = false
                Square(7, 0) -> bq = false
            }
        }
        return CastlingRights(wk, wq, bk, bq)
    }

    fun evaluateStatus(
        board: ChessBoard,
        positionCounts: Map<String, Int> = emptyMap(),
    ): GameStatus {
        val us = board.sideToMove
        val legalMoves = generateLegalMoves(board)
        val inCheck = isInCheck(board, us)

        if (legalMoves.isEmpty()) {
            return if (inCheck) {
                GameStatus.Checkmate(winner = us.opposite())
            } else {
                GameStatus.Stalemate
            }
        }
        if (board.halfmoveClock >= 100) return GameStatus.DrawFiftyMove
        if ((positionCounts[board.toPositionKey()] ?: 0) >= 3) {
            return GameStatus.DrawThreefoldRepetition
        }
        if (hasInsufficientMaterial(board)) return GameStatus.DrawInsufficientMaterial
        return if (inCheck) GameStatus.Check(us) else GameStatus.InProgress
    }

    fun hasInsufficientMaterial(board: ChessBoard): Boolean {
        val nonKings = mutableListOf<Pair<Square, Piece>>()
        for ((sq, piece) in board.allPieces()) {
            if (piece.type != PieceType.KING) nonKings.add(sq to piece)
        }
        if (nonKings.isEmpty()) return true
        if (nonKings.size == 1) {
            val type = nonKings[0].second.type
            return type == PieceType.BISHOP || type == PieceType.KNIGHT
        }
        if (nonKings.size == 2) {
            val (sq1, p1) = nonKings[0]
            val (sq2, p2) = nonKings[1]
            if (p1.type == PieceType.BISHOP && p2.type == PieceType.BISHOP && p1.color != p2.color) {
                val sq1Light = (sq1.row + sq1.col) % 2 == 1
                val sq2Light = (sq2.row + sq2.col) % 2 == 1
                return sq1Light == sq2Light
            }
        }
        return false
    }

    fun perft(board: ChessBoard, depth: Int): Long {
        if (depth == 0) return 1L
        val moves = generateLegalMoves(board)
        if (depth == 1) return moves.size.toLong()
        var nodes = 0L
        for (move in moves) {
            nodes += perft(applyMove(board, move), depth - 1)
        }
        return nodes
    }
}
