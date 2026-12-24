package com.chesscub.engine.ai

import com.chesscub.engine.BoardDimensions
import com.chesscub.engine.CastlingRights
import com.chesscub.engine.ChessBoard
import com.chesscub.engine.Piece
import com.chesscub.engine.PieceColor
import com.chesscub.engine.PieceType
import com.chesscub.engine.Square

enum class BotPlayStyle(val label: String, val aggressionBias: Float) {
    COZY_DEFENSIVE("Cozy", -0.35f),
    BALANCED("Balanced", 0.0f),
    CURIOUS_AGGRESSIVE("Curious", 0.45f),
}

enum class PieceHandicap(val label: String) {
    NONE("Fair Game"),
    BOT_NO_QUEEN("Bot: No Queen"),
    BOT_NO_ROOKS("Bot: No Rooks"),
    PLAYER_EXTRA_QUEEN("You: +1 Queen");

    fun applyToStandardBoard(humanColor: PieceColor): ChessBoard {
        val base = ChessBoard.standard()
        if (this == NONE) return base
        val botColor = humanColor.opposite()
        val botBackRow = if (botColor == PieceColor.WHITE) 0 else 7
        val humanSecondRow = if (humanColor == PieceColor.WHITE) 1 else 6

        return when (this) {
            NONE -> base
            BOT_NO_QUEEN -> base.withUpdates { grid ->
                grid[botBackRow * 8 + 3] = null
            }
            BOT_NO_ROOKS -> {
                val nextCastling = if (botColor == PieceColor.WHITE) {
                    base.castlingRights.copy(whiteKingside = false, whiteQueenside = false)
                } else {
                    base.castlingRights.copy(blackKingside = false, blackQueenside = false)
                }
                base.withUpdates(castlingRights = nextCastling) { grid ->
                    grid[botBackRow * 8 + 0] = null
                    grid[botBackRow * 8 + 7] = null
                }
            }
            PLAYER_EXTRA_QUEEN -> {
                // Place extra Queen on b1/b8 (replacing Knight) so pawns and castling remain clean
                val humanBackRow = if (humanColor == PieceColor.WHITE) 0 else 7
                base.withUpdates { grid ->
                    grid[humanBackRow * 8 + 1] = Piece(humanColor, PieceType.QUEEN)
                }
            }
        }
    }
}

data class BotProfile(
    val id: String,
    val name: String,
    val tagline: String,
    val approxElo: Int,
    val searchDepth: Int,
    val blunderChance: Float,
    val softmaxTemperature: Float,
    val playStyle: BotPlayStyle,
    val mercyFilter: Boolean,
    val thinkDelayMs: Long,
    val avatarPiece: PieceType,
)

object BotRoster {
    val SLEEPY_TURTLE = BotProfile(
        id = "sleepy_turtle",
        name = "Beginner",
        tagline = "Low-pressure practice with generous mistakes.",
        approxElo = 200,
        searchDepth = 1,
        blunderChance = 0.55f,
        softmaxTemperature = 2.2f,
        playStyle = BotPlayStyle.COZY_DEFENSIVE,
        mercyFilter = true,
        thinkDelayMs = 450L,
        avatarPiece = PieceType.PAWN,
    )

    val CURIOUS_SQUIRREL = BotProfile(
        id = "curious_squirrel",
        name = "Developing",
        tagline = "Active play with occasional tactical oversights.",
        approxElo = 500,
        searchDepth = 2,
        blunderChance = 0.30f,
        softmaxTemperature = 1.2f,
        playStyle = BotPlayStyle.CURIOUS_AGGRESSIVE,
        mercyFilter = false,
        thinkDelayMs = 450L,
        avatarPiece = PieceType.KNIGHT,
    )

    val BRAVE_FOX = BotProfile(
        id = "brave_fox",
        name = "Club Player",
        tagline = "Balanced development and basic tactical awareness.",
        approxElo = 900,
        searchDepth = 3,
        blunderChance = 0.12f,
        softmaxTemperature = 0.6f,
        playStyle = BotPlayStyle.BALANCED,
        mercyFilter = false,
        thinkDelayMs = 500L,
        avatarPiece = PieceType.BISHOP,
    )

    val CLEVER_BADGER = BotProfile(
        id = "clever_badger",
        name = "Advanced",
        tagline = "Reliable defense with stronger tactical conversion.",
        approxElo = 1350,
        searchDepth = 3,
        blunderChance = 0.04f,
        softmaxTemperature = 0.25f,
        playStyle = BotPlayStyle.COZY_DEFENSIVE,
        mercyFilter = false,
        thinkDelayMs = 550L,
        avatarPiece = PieceType.ROOK,
    )

    val WISE_OWL = BotProfile(
        id = "wise_owl",
        name = "Expert",
        tagline = "Deep calculation for serious training games.",
        approxElo = 1800,
        searchDepth = 4,
        blunderChance = 0.0f,
        softmaxTemperature = 0.0f,
        playStyle = BotPlayStyle.BALANCED,
        mercyFilter = false,
        thinkDelayMs = 600L,
        avatarPiece = PieceType.KING,
    )

    val ALL_BOTS: List<BotProfile> = listOf(
        SLEEPY_TURTLE,
        CURIOUS_SQUIRREL,
        BRAVE_FOX,
        CLEVER_BADGER,
        WISE_OWL,
    )
}
