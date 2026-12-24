package com.chesscub.engine

enum class PieceColor {
    WHITE,
    BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(
    val fenChar: Char,
    val valueCp: Int,
    val displayName: String,
) {
    PAWN('p', 100, "Pawn"),
    KNIGHT('n', 320, "Knight"),
    BISHOP('b', 330, "Bishop"),
    ROOK('r', 500, "Rook"),
    QUEEN('q', 900, "Queen"),
    KING('k', 20000, "King");

    fun toFenChar(color: PieceColor): Char =
        if (color == PieceColor.WHITE) fenChar.uppercaseChar() else fenChar

    companion object {
        fun fromFenChar(c: Char): Pair<PieceColor, PieceType>? {
            val color = if (c.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
            val type = entries.firstOrNull { it.fenChar == c.lowercaseChar() } ?: return null
            return color to type
        }
    }
}

data class Piece(
    val color: PieceColor,
    val type: PieceType,
)

data class Square(
    val row: Int,
    val col: Int,
) {
    fun toAlgebraic(): String = "${'a' + col}${row + 1}"

    companion object {
        fun fromAlgebraic(str: String): Square {
            require(str.length == 2) { "Invalid square: $str" }
            val col = str[0].lowercaseChar() - 'a'
            val row = str[1].digitToInt() - 1
            return Square(row = row, col = col)
        }
    }
}

data class Move(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isCastleKingside: Boolean = false,
    val isCastleQueenside: Boolean = false,
    val isEnPassant: Boolean = false,
) {
    fun toUci(): String = buildString {
        append(from.toAlgebraic())
        append(to.toAlgebraic())
        if (promotion != null) append(promotion.fenChar)
    }
}

data class CastlingRights(
    val whiteKingside: Boolean = true,
    val whiteQueenside: Boolean = true,
    val blackKingside: Boolean = true,
    val blackQueenside: Boolean = true,
) {
    fun toFen(): String = buildString {
        if (whiteKingside) append('K')
        if (whiteQueenside) append('Q')
        if (blackKingside) append('k')
        if (blackQueenside) append('q')
        if (isEmpty()) append('-')
    }

    companion object {
        val NONE = CastlingRights(false, false, false, false)

        fun fromFen(token: String): CastlingRights {
            if (token == "-") return NONE
            return CastlingRights(
                whiteKingside = 'K' in token,
                whiteQueenside = 'Q' in token,
                blackKingside = 'k' in token,
                blackQueenside = 'q' in token,
            )
        }
    }
}

sealed interface GameStatus {
    data object InProgress : GameStatus
    data class Check(val checkedColor: PieceColor) : GameStatus
    data class Checkmate(val winner: PieceColor) : GameStatus
    data object Stalemate : GameStatus
    data object DrawFiftyMove : GameStatus
    data object DrawInsufficientMaterial : GameStatus
    data object DrawThreefoldRepetition : GameStatus
}
