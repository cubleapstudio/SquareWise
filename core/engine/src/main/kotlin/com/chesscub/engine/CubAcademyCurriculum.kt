package com.chesscub.engine

data class AcademyWorld(
    val id: Int,
    val title: String,
    val subtitle: String,
    val iconPiece: PieceType,
    val quests: List<QuestDefinition>,
)

object LearningCurriculum {

    val worlds: List<AcademyWorld> by lazy {
        listOf(
            AcademyWorld(
                id = 1,
                title = "Module 1: Board and Pawn Fundamentals",
                subtitle = "Coordinates, movement, captures, and promotion",
                iconPiece = PieceType.PAWN,
                quests = listOf(
                    QuestDefinition(
                        id = "w1_l1",
                        title = "Pawn Movement",
                        world = 1,
                        order = 1,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.MINI_4X4,
                            pieces = mapOf(Square(1, 1) to Piece(PieceColor.WHITE, PieceType.PAWN)),
                        ),
                        goal = QuestGoal.ReachSquare(Square(3, 1)),
                        maxMoves = 3,
                        parMoves = 2,
                        hintText = "Move the pawn forward and compare the legal one- and two-square advances.",
                    ),
                    QuestDefinition(
                        id = "w1_l2",
                        title = "Pawn Captures",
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
                        hintText = "Pawns advance straight but capture diagonally. Find the available capture.",
                    ),
                    QuestDefinition(
                        id = "w1_l3",
                        title = "Promotion Choices",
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
                        hintText = "Capture on b3, then calculate the promotion that best supports the position.",
                    ),
                ),
            ),
            AcademyWorld(
                id = 2,
                title = "Module 2: Rook Technique",
                subtitle = "Open files, rank control, and tactical safety",
                iconPiece = PieceType.ROOK,
                quests = listOf(
                    QuestDefinition(
                        id = "w2_l1",
                        title = "Rook Lines",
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
                        hintText = "Blocked squares interrupt rook lines. Find the route that preserves access to the target.",
                    ),
                    QuestDefinition(
                        id = "w2_l2",
                        title = "Rook Mobility",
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
                        hintText = "Use the rook's rank and file mobility to reach each target efficiently.",
                    ),
                    QuestDefinition(
                        id = "w2_l3",
                        title = "Rook Captures",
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
                        hintText = "Sequence the captures while keeping the rook protected.",
                    ),
                ),
            ),
            AcademyWorld(
                id = 3,
                title = "Module 3: Bishop Geometry",
                subtitle = "Diagonals, color complexes, and long-range pressure",
                iconPiece = PieceType.BISHOP,
                quests = listOf(
                    QuestDefinition(
                        id = "w3_l1",
                        title = "Diagonal Control",
                        world = 3,
                        order = 1,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.MINI_5X5,
                            pieces = mapOf(Square(0, 0) to Piece(PieceColor.WHITE, PieceType.BISHOP)),
                        ),
                        goal = QuestGoal.CollectAllStars(setOf(Square(4, 4), Square(2, 2))),
                        maxMoves = 3,
                        parMoves = 2,
                        hintText = "Trace the bishop's diagonal route and identify the squares it controls.",
                    ),
                    QuestDefinition(
                        id = "w3_l2",
                        title = "Changing Diagonals",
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
                        hintText = "Change diagonals deliberately to reach both targets without losing tempo.",
                    ),
                ),
            ),
            AcademyWorld(
                id = 4,
                title = "Module 4: Knight Calculation",
                subtitle = "L-moves, outposts, forks, and route planning",
                iconPiece = PieceType.KNIGHT,
                quests = listOf(
                    QuestDefinition(
                        id = "w4_l1",
                        title = "Knight Movement",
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
                        hintText = "The knight ignores intervening pieces. Enumerate its L-shaped destinations.",
                    ),
                    QuestDefinition(
                        id = "w4_l2",
                        title = "Knight Routes",
                        world = 4,
                        order = 2,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.MINI_5X5,
                            pieces = mapOf(Square(0, 1) to Piece(PieceColor.WHITE, PieceType.KNIGHT)),
                        ),
                        goal = QuestGoal.CollectAllStars(setOf(Square(2, 2), Square(4, 1), Square(3, 3))),
                        maxMoves = 5,
                        parMoves = 3,
                        hintText = "Compare the available knight routes and choose the shortest safe sequence.",
                    ),
                ),
            ),
            AcademyWorld(
                id = 5,
                title = "Module 5: Tactical Calculation",
                subtitle = "Queen geometry, check, and checkmate",
                iconPiece = PieceType.QUEEN,
                quests = listOf(
                    QuestDefinition(
                        id = "w5_l1",
                        title = "Queen Geometry",
                        world = 5,
                        order = 1,
                        initialBoard = ChessBoard.fromPieces(
                            dimensions = BoardDimensions.MINI_6X6,
                            pieces = mapOf(Square(0, 0) to Piece(PieceColor.WHITE, PieceType.QUEEN)),
                        ),
                        goal = QuestGoal.CollectAllStars(setOf(Square(5, 5), Square(5, 0), Square(0, 5))),
                        maxMoves = 4,
                        parMoves = 3,
                        hintText = "The queen combines rook and bishop movement. Compare both axes before moving.",
                    ),
                    QuestDefinition(
                        id = "w5_l2",
                        title = "Mate in One",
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
                        hintText = "Search all checks first, then verify every escape square is covered.",
                    ),
                ),
            ),
            AcademyWorld(
                id = 6,
                title = "Module 6: Special Rules",
                subtitle = "Castling, en passant, and full-board conversion",
                iconPiece = PieceType.KING,
                quests = listOf(
                    QuestDefinition(
                        id = "w6_l1",
                        title = "Castling",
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
                        hintText = "Castle only when the king and rook qualify and the king does not cross attacked squares.",
                    ),
                    QuestDefinition(
                        id = "w6_l2",
                        title = "En Passant",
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
                        hintText = "En passant is available only immediately after the opposing pawn advances two squares.",
                    ),
                    QuestDefinition(
                        id = "w6_l3",
                        title = "Full-Board Checkmate",
                        world = 6,
                        order = 3,
                        initialBoard = ChessBoard.fromFen("6k1/5ppp/8/8/8/8/8/R3K3 w - - 0 1"),
                        goal = QuestGoal.CheckmateEnemy,
                        maxMoves = 1,
                        parMoves = 1,
                        hintText = "Use the rook's file control to deliver checkmate on the eighth rank.",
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
