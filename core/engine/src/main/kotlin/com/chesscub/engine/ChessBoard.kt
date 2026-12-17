package com.chesscub.engine

/**
 * Immutable snapshot of a chess position on any 4x4..8x8 board.
 * Row 0 corresponds to Rank 1 (White's back rank); Col 0 corresponds to File 'a'.
 */
class ChessBoard private constructor(
    val dimensions: BoardDimensions,
    private val grid: Array<Piece?>,
    val sideToMove: PieceColor,
    val castlingRights: CastlingRights,
    val enPassantTarget: Square?,
    val halfmoveClock: Int,
    val fullmoveNumber: Int,
    val blockedSquares: Set<Square>,
) {
    fun isInBounds(row: Int, col: Int): Boolean =
        row in 0 until dimensions.rows && col in 0 until dimensions.cols

    fun isInBounds(square: Square): Boolean = isInBounds(square.row, square.col)

    fun isBlocked(square: Square): Boolean = square in blockedSquares

    operator fun get(row: Int, col: Int): Piece? {
        if (!isInBounds(row, col)) return null
        return grid[row * dimensions.cols + col]
    }

    operator fun get(square: Square): Piece? = get(square.row, square.col)

    fun withUpdates(
        sideToMove: PieceColor = this.sideToMove,
        castlingRights: CastlingRights = this.castlingRights,
        enPassantTarget: Square? = this.enPassantTarget,
        halfmoveClock: Int = this.halfmoveClock,
        fullmoveNumber: Int = this.fullmoveNumber,
        blockedSquares: Set<Square> = this.blockedSquares,
        mutator: (Array<Piece?>) -> Unit = {},
    ): ChessBoard {
        val nextGrid = grid.copyOf()
        mutator(nextGrid)
        return ChessBoard(
            dimensions = dimensions,
            grid = nextGrid,
            sideToMove = sideToMove,
            castlingRights = castlingRights,
            enPassantTarget = enPassantTarget,
            halfmoveClock = halfmoveClock,
            fullmoveNumber = fullmoveNumber,
            blockedSquares = blockedSquares,
        )
    }

    fun toPositionKey(): String {
        val effectiveEp = if (enPassantTarget != null && hasLegalEnPassantCapture()) {
            enPassantTarget.toAlgebraic()
        } else {
            "-"
        }
        return buildString {
            append(boardPlacementFen())
            append(' ')
            append(if (sideToMove == PieceColor.WHITE) 'w' else 'b')
            append(' ')
            append(castlingRights.toFen())
            append(' ')
            append(effectiveEp)
        }
    }

    private fun hasLegalEnPassantCapture(): Boolean {
        val ep = enPassantTarget ?: return false
        return StandardChessEngine.generateLegalMoves(this).any { it.isEnPassant && it.to == ep }
    }

    fun toFen(): String = buildString {
        append(boardPlacementFen())
        append(' ')
        append(if (sideToMove == PieceColor.WHITE) 'w' else 'b')
        append(' ')
        append(castlingRights.toFen())
        append(' ')
        append(enPassantTarget?.toAlgebraic() ?: "-")
        append(' ')
        append(halfmoveClock)
        append(' ')
        append(fullmoveNumber)
    }

    private fun boardPlacementFen(): String = buildString {
        for (row in dimensions.rows - 1 downTo 0) {
            var emptyRun = 0
            for (col in 0 until dimensions.cols) {
                val piece = get(row, col)
                if (piece == null) {
                    emptyRun++
                } else {
                    if (emptyRun > 0) {
                        append(emptyRun)
                        emptyRun = 0
                    }
                    append(piece.type.toFenChar(piece.color))
                }
            }
            if (emptyRun > 0) append(emptyRun)
            if (row > 0) append('/')
        }
    }

    fun allPieces(): List<Pair<Square, Piece>> = buildList {
        for (row in 0 until dimensions.rows) {
            for (col in 0 until dimensions.cols) {
                val piece = get(row, col)
                if (piece != null) add(Square(row, col) to piece)
            }
        }
    }

    companion object {
        const val STANDARD_START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        fun standard(): ChessBoard = fromFen(STANDARD_START_FEN, BoardDimensions.STANDARD_8X8)

        fun empty(
            dimensions: BoardDimensions = BoardDimensions.STANDARD_8X8,
            sideToMove: PieceColor = PieceColor.WHITE,
            blockedSquares: Set<Square> = emptySet(),
        ): ChessBoard = ChessBoard(
            dimensions = dimensions,
            grid = arrayOfNulls(dimensions.squareCount),
            sideToMove = sideToMove,
            castlingRights = CastlingRights.NONE,
            enPassantTarget = null,
            halfmoveClock = 0,
            fullmoveNumber = 1,
            blockedSquares = blockedSquares,
        )

        fun fromPieces(
            dimensions: BoardDimensions,
            pieces: Map<Square, Piece>,
            sideToMove: PieceColor = PieceColor.WHITE,
            castlingRights: CastlingRights = CastlingRights.NONE,
            enPassantTarget: Square? = null,
            blockedSquares: Set<Square> = emptySet(),
        ): ChessBoard {
            val grid = arrayOfNulls<Piece?>(dimensions.squareCount)
            for ((sq, piece) in pieces) {
                require(sq.row in 0 until dimensions.rows && sq.col in 0 until dimensions.cols) {
                    "Square $sq out of bounds for $dimensions"
                }
                grid[sq.row * dimensions.cols + sq.col] = piece
            }
            return ChessBoard(
                dimensions = dimensions,
                grid = grid,
                sideToMove = sideToMove,
                castlingRights = castlingRights,
                enPassantTarget = enPassantTarget,
                halfmoveClock = 0,
                fullmoveNumber = 1,
                blockedSquares = blockedSquares,
            )
        }

        fun fromFen(
            fen: String,
            dimensions: BoardDimensions = BoardDimensions.STANDARD_8X8,
        ): ChessBoard {
            val parts = fen.trim().split(Regex("\\s+"))
            require(parts.size >= 4) { "Invalid FEN (expected at least 4 fields): $fen" }

            val ranks = parts[0].split('/')
            require(ranks.size == dimensions.rows) {
                "FEN rank count ${ranks.size} does not match board rows ${dimensions.rows}"
            }

            val grid = arrayOfNulls<Piece?>(dimensions.squareCount)
            for ((fenRankIdx, rankStr) in ranks.withIndex()) {
                val row = dimensions.rows - 1 - fenRankIdx
                var col = 0
                for (ch in rankStr) {
                    if (ch.isDigit()) {
                        col += ch.digitToInt()
                    } else {
                        val (color, type) = PieceType.fromFenChar(ch)
                            ?: throw IllegalArgumentException("Unknown FEN piece char: $ch")
                        require(col < dimensions.cols) { "FEN rank overflow in '$rankStr'" }
                        grid[row * dimensions.cols + col] = Piece(color, type)
                        col++
                    }
                }
                require(col == dimensions.cols) {
                    "FEN rank '$rankStr' has $col columns, expected ${dimensions.cols}"
                }
            }

            val sideToMove = when (parts[1]) {
                "w" -> PieceColor.WHITE
                "b" -> PieceColor.BLACK
                else -> throw IllegalArgumentException("Invalid FEN side to move: ${parts[1]}")
            }
            val castling = CastlingRights.fromFen(parts[2])
            val ep = if (parts[3] == "-") null else Square.fromAlgebraic(parts[3])
            val halfmove = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val fullmove = parts.getOrNull(5)?.toIntOrNull() ?: 1

            return ChessBoard(
                dimensions = dimensions,
                grid = grid,
                sideToMove = sideToMove,
                castlingRights = castling,
                enPassantTarget = ep,
                halfmoveClock = halfmove,
                fullmoveNumber = fullmove,
                blockedSquares = emptySet(),
            )
        }
    }
}
