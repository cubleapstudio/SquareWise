package com.chesscub.engine

data class AcademyWorld(
    val id: Int,
    val title: String,
    val subtitle: String,
    val isFree: Boolean,
    val iconPiece: PieceType,
    val quests: List<QuestDefinition>,
)

object CubAcademyCurriculum {

    val worlds: List<AcademyWorld> by lazy {
        listOf(
            AcademyWorld(
                id = 1,
                title = "World 1: Tiny Soldiers",
                subtitle = "Board basics, Pawn marches & promotions",
                isFree = true,
                iconPiece = PieceType.PAWN,
                quests = listOf(
                    QuestDefinition(
                        id = "w1_l1",
                        title = "Soldier's First March",
                        world = 1,
                        order = 1,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.MINI_4X4,
                            pieces = mapOf(Square(1, 1) to Piece(PieceColor.WHITE, PieceType.PAWN)),
                        ),
                        goal = QuestGoal.ReachSquare(Square(3, 1)),
                        maxMoves = 3,
                        parMoves = 2,
                        hintText = "Tap your Soldier and march straight up to the top row!",
                    ),
                    QuestDefinition(
                        id = "w1_l2",
                        title = "Diagonal Tag!",
                        world = 1,
                        order = 2,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.MINI_4X4,
                            pieces = mapOf(
                                Square(1, 1) to Piece(PieceColor.WHITE, PieceType.PAWN),
                                Square(2, 2) to Piece(PieceColor.BLACK, PieceType.PAWN),
                            ),
                        ),
                        goal = QuestGoal.CaptureAllEnemies(),
                        maxMoves = 2,
                        parMoves = 1,
                        hintText = "Soldiers walk straight, but they capture diagonally! Tag the Midnight Soldier.",
                    ),
                    QuestDefinition(
                        id = "w1_l3",
                        title = "Promotion Magic",
                        world = 1,
                        order = 3,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.MINI_4X4,
                            pieces = mapOf(
                                Square(1, 0) to Piece(PieceColor.WHITE, PieceType.PAWN),
                                Square(2, 1) to Piece(PieceColor.BLACK, PieceType.PAWN),
                            ),
                        ),
                        goal = QuestGoal.ReachSquare(Square(3, 1)),
                        maxMoves = 3,
                        parMoves = 2,
                        hintText = "Tag the enemy Soldier on b3, then march to the top to transform!",
                    ),
                ),
            ),
            AcademyWorld(
                id = 2,
                title = "World 2: Friendly Elephants",
                subtitle = "Rook straight-line dashes & Safety Coach",
                isFree = true,
                iconPiece = PieceType.ROOK,
                quests = listOf(
                    QuestDefinition(
                        id = "w2_l1",
                        title = "Elephant's Star Dash",
                        world = 2,
                        order = 1,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.MINI_4X4,
                            pieces = mapOf(Square(0, 0) to Piece(PieceColor.WHITE, PieceType.ROOK)),
                            blockedSquares = setOf(Square(0, 1)),
                        ),
                        goal = QuestGoal.CollectAllStars(setOf(Square(3, 0), Square(3, 3))),
                        maxMoves = 4,
                        parMoves = 2,
                        hintText = "Fences block your path! Dash up to the corner star, then turn right.",
                    ),
                    QuestDefinition(
                        id = "w2_l2",
                        title = "Four-Corner Safari",
                        world = 2,
                        order = 2,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.MINI_5X5,
                            pieces = mapOf(Square(2, 2) to Piece(PieceColor.WHITE, PieceType.ROOK)),
                            blockedSquares = setOf(Square(2, 1), Square(1, 2)),
                        ),
                        goal = QuestGoal.CollectAllStars(setOf(Square(4, 2), Square(4, 4), Square(0, 4))),
                        maxMoves = 5,
                        parMoves = 3,
                        hintText = "Elephants zoom along straight rows and columns. Grab all 3 stars!",
                    ),
                    QuestDefinition(
                        id = "w2_l3",
                        title = "Trample the Raiders",
                        world = 2,
                        order = 3,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.MINI_5X5,
                            pieces = mapOf(
                                Square(0, 0) to Piece(PieceColor.WHITE, PieceType.ROOK),
                                Square(0, 4) to Piece(PieceColor.BLACK, PieceType.PAWN),
                                Square(4, 4) to Piece(PieceColor.BLACK, PieceType.PAWN),
                            ),
                        ),
                        goal = QuestGoal.CaptureAllEnemies(),
                        maxMoves = 4,
                        parMoves = 2,
                        hintText = "Slide right, then zoom up to capture both Midnight Soldiers!",
                    ),
                ),
            ),
            AcademyWorld(
                id = 3,
                title = "World 3: Garden Sliders",
                subtitle = "Bishop diagonal paths",
                isFree = false,
                iconPiece = PieceType.BISHOP,
                quests = listOf(
                    QuestDefinition(
                        id = "w3_l1",
                        title = "Diagonal Star Hop",
                        world = 3,
                        order = 1,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.MINI_5X5,
                            pieces = mapOf(Square(0, 0) to Piece(PieceColor.WHITE, PieceType.BISHOP)),
                        ),
                        goal = QuestGoal.CollectAllStars(setOf(Square(4, 4), Square(2, 2))),
                        maxMoves = 3,
                        parMoves = 2,
                        hintText = "Wizards slide diagonally! Stop on the middle star, then slide to the corner.",
                    ),
                    QuestDefinition(
                        id = "w3_l2",
                        title = "Around the Fence",
                        world = 3,
                        order = 2,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.MINI_5X5,
                            pieces = mapOf(Square(0, 2) to Piece(PieceColor.WHITE, PieceType.BISHOP)),
                            blockedSquares = setOf(Square(1, 1)),
                        ),
                        goal = QuestGoal.CollectAllStars(setOf(Square(2, 4), Square(4, 2))),
                        maxMoves = 3,
                        parMoves = 2,
                        hintText = "Slide right-up first, then bounce left-up to grab both stars!",
                    ),
                ),
            ),
            AcademyWorld(
                id = 4,
                title = "World 4: Jumping Horses",
                subtitle = "L-shape hops & jumping over fences",
                isFree = false,
                iconPiece = PieceType.KNIGHT,
                quests = listOf(
                    QuestDefinition(
                        id = "w4_l1",
                        title = "Hop Over the Fence!",
                        world = 4,
                        order = 1,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.MINI_5X5,
                            pieces = mapOf(Square(0, 0) to Piece(PieceColor.WHITE, PieceType.KNIGHT)),
                            blockedSquares = setOf(
                                Square(1, 0),
                                Square(1, 1),
                                Square(0, 1),
                            ),
                        ),
                        goal = QuestGoal.CollectAllStars(setOf(Square(2, 1), Square(4, 2))),
                        maxMoves = 3,
                        parMoves = 2,
                        hintText = "Only the Horse can jump right over fences! Move 2 steps + 1 turn.",
                    ),
                    QuestDefinition(
                        id = "w4_l2",
                        title = "Knight's Triple Jump",
                        world = 4,
                        order = 2,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.MINI_5X5,
                            pieces = mapOf(Square(0, 1) to Piece(PieceColor.WHITE, PieceType.KNIGHT)),
                        ),
                        goal = QuestGoal.CollectAllStars(setOf(Square(2, 2), Square(4, 1), Square(3, 3))),
                        maxMoves = 5,
                        parMoves = 3,
                        hintText = "Jump to the center star first, then hop to the top!",
                    ),
                ),
            ),
            AcademyWorld(
                id = 5,
                title = "World 5: Royal Family",
                subtitle = "Queen power, Check & Checkmate",
                isFree = false,
                iconPiece = PieceType.QUEEN,
                quests = listOf(
                    QuestDefinition(
                        id = "w5_l1",
                        title = "Empress Mega-Sweep",
                        world = 5,
                        order = 1,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.MINI_6X6,
                            pieces = mapOf(Square(0, 0) to Piece(PieceColor.WHITE, PieceType.QUEEN)),
                        ),
                        goal = QuestGoal.CollectAllStars(setOf(Square(5, 5), Square(5, 0), Square(0, 5))),
                        maxMoves = 4,
                        parMoves = 3,
                        hintText = "The Empress combines Elephant + Wizard powers—straight or diagonal!",
                    ),
                    QuestDefinition(
                        id = "w5_l2",
                        title = "First Checkmate!",
                        world = 5,
                        order = 2,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.MINI_6X6,
                            pieces = mapOf(
                                Square(5, 5) to Piece(PieceColor.BLACK, PieceType.KING),
                                Square(3, 4) to Piece(PieceColor.WHITE, PieceType.KING),
                                Square(0, 3) to Piece(PieceColor.WHITE, PieceType.QUEEN),
                            ),
                        ),
                        goal = QuestGoal.CheckmateEnemy,
                        maxMoves = 1,
                        parMoves = 1,
                        hintText = "Move your Empress right in front of the Midnight King (or edge) to trap him!",
                    ),
                ),
            ),
            AcademyWorld(
                id = 6,
                title = "World 6: Secret Moves",
                subtitle = "Castling, En Passant & 8x8 Graduation",
                isFree = false,
                iconPiece = PieceType.KING,
                quests = listOf(
                    QuestDefinition(
                        id = "w6_l1",
                        title = "Cozy Swap (Castling)",
                        world = 6,
                        order = 1,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.STANDARD_8X8,
                            pieces = mapOf(
                                Square(0, 4) to Piece(PieceColor.WHITE, PieceType.KING),
                                Square(0, 7) to Piece(PieceColor.WHITE, PieceType.ROOK),
                                Square(7, 4) to Piece(PieceColor.BLACK, PieceType.KING),
                            ),
                            castlingRights = CastlingRights(
                                whiteKingside = true,
                                whiteQueenside = false,
                                blackKingside = false,
                                blackQueenside = false,
                            ),
                        ),
                        goal = QuestGoal.ReachSquare(Square(0, 6)),
                        maxMoves = 1,
                        parMoves = 1,
                        hintText = "Tap your Lion King on e1 and jump 2 squares right to g1—the Elephant hops over!",
                    ),
                    QuestDefinition(
                        id = "w6_l2",
                        title = "Sneaky Side-Step (En Passant)",
                        world = 6,
                        order = 2,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.STANDARD_8X8,
                            pieces = mapOf(
                                Square(4, 4) to Piece(PieceColor.WHITE, PieceType.PAWN),
                                Square(4, 3) to Piece(PieceColor.BLACK, PieceType.PAWN),
                                Square(0, 4) to Piece(PieceColor.WHITE, PieceType.KING),
                                Square(7, 4) to Piece(PieceColor.BLACK, PieceType.KING),
                            ),
                            enPassantTarget = Square(5, 3),
                        ),
                        goal = QuestGoal.ReachSquare(Square(5, 3)),
                        maxMoves = 1,
                        parMoves = 1,
                        hintText = "Midnight's Soldier just jumped 2 squares! Tap e5 and capture diagonally to d6!",
                    ),
                    QuestDefinition(
                        id = "w6_l3",
                        title = "Royal Graduation",
                        world = 6,
                        order = 3,
                        initialBoard = ChessBoard.fromFen("6k1/5ppp/8/8/8/8/8/R3K3 w - - 0 1"),
                        goal = QuestGoal.CheckmateEnemy,
                        maxMoves = 1,
                        parMoves = 1,
                        hintText = "Zoom your Elephant Rook all the way to the top rank (a8) for Checkmate!",
                    ),
                ),
            ),
        )
    }

    fun findQuestById(questId: String): QuestDefinition? =
        worlds.asSequence().flatMap { it.quests.asSequence() }.firstOrNull { it.id == questId }

    fun nextQuestAfter(questId: String): QuestDefinition? {
        val all = worlds.flatMap { it.quests }
        val idx = all.indexOfFirst { it.id == questId }
        return if (idx >= 0 && idx + 1 < all.size) all[idx + 1] else null
    }
}
