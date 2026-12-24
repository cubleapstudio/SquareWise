package com.chesscub.engine

data class PgnGame(
    val tags: Map<String, String>,
    val moves: List<Move>,
    val result: String,
)

data class PgnParseResult(
    val game: PgnGame?,
    val error: String?,
)

object PgnCodec {
    private val tagPattern = Regex("""^\s*\[([A-Za-z0-9_]+)\s+"([^"]*)"\]\s*$""")
    private val moveNumberPattern = Regex("""^\d+\.(\.\.)?""")
    private val nagPattern = Regex("""\$\d+""")

    fun parse(text: String): PgnParseResult {
        if (text.isBlank()) return PgnParseResult(null, "PGN is empty.")

        val tags = linkedMapOf<String, String>()
        val movetext = StringBuilder()
        text.lines().forEach { line ->
            val trimmed = line.trim()
            val tag = tagPattern.matchEntire(trimmed)
            if (tag != null) {
                tags[tag.groupValues[1]] = tag.groupValues[2]
            } else if (trimmed.isNotEmpty()) {
                movetext.append(' ').append(trimmed)
            }
        }

        var movetextClean = movetext.toString()
            .replace(Regex("""\{[^}]*\}"""), " ")
            .replace(Regex(""";.*$""", RegexOption.MULTILINE), " ")
            .replace(nagPattern, " ")

        val resultMarker = when {
            Regex("""\b1-0\b\s*$""").containsMatchIn(movetextClean) -> "1-0"
            Regex("""\b0-1\b\s*$""").containsMatchIn(movetextClean) -> "0-1"
            Regex("""\b1/2-1/2\b\s*$""").containsMatchIn(movetextClean) -> "1/2-1/2"
            else -> "*"
        }
        val result = if (resultMarker == "*" && tags["Result"] in setOf("1-0", "0-1", "1/2-1/2", "*")) {
            tags["Result"]!!
        } else {
            resultMarker
        }
        listOf("1-0", "0-1", "1/2-1/2", "*").forEach { marker ->
            movetextClean = Regex("""\b${Regex.escape(marker)}\b""").replace(movetextClean, " ")
        }

        var board = try {
            tags["FEN"]?.let { ChessBoard.fromFen(it) } ?: ChessBoard.standard()
        } catch (_: IllegalArgumentException) {
            return PgnParseResult(null, "Invalid FEN in PGN tags.")
        }
        val moves = mutableListOf<Move>()
        val tokens = movetextClean
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        for (rawToken in tokens) {
            var token = rawToken.trimEnd('.', ',', '!', '?')
            if (Regex("""^\d+$""").matches(token)) continue
            token = token.replace(Regex("""^\d+\.(\.\.)?"""), "")
            if (token.isBlank()) continue
            token = token.trimEnd('!', '?')

            val move = resolveSan(board, token)
                ?: return PgnParseResult(
                    null,
                    "Illegal or unsupported SAN move '$token' at move ${moves.size + 1}.",
                )
            moves += move
            board = StandardChessEngine.applyMove(board, move)
        }

        if (moves.isEmpty()) return PgnParseResult(null, "PGN contains no moves.")
        return PgnParseResult(
            PgnGame(tags = tags, moves = moves, result = result),
            null,
        )
    }

    fun export(
        moves: List<Move>,
        tags: Map<String, String> = emptyMap(),
        result: String = "*",
        startingBoard: ChessBoard = ChessBoard.standard(),
    ): String {
        val orderedTags = linkedMapOf<String, String>().apply {
            putAll(tags)
        }
        val header = orderedTags.entries.joinToString("\n") { (name, value) ->
            """[$name "${value.replace("\"", "\\\"")}"]"""
        }

        var board = startingBoard
        val movetext = buildString {
            moves.forEachIndexed { ply, move ->
                if (ply % 2 == 0) append("${ply / 2 + 1}. ")
                append(moveToSan(board, move))
                append(' ')
                board = StandardChessEngine.applyMove(board, move)
            }
            append(result)
        }.trim()

        return if (header.isBlank()) movetext else "$header\n\n$movetext"
    }

    private fun resolveSan(board: ChessBoard, rawSan: String): Move? {
        var san = rawSan.trim()
        if (san.endsWith("e.p.", true)) san = san.dropLast(3).trim()
        san = san.replace(Regex("""[+#]+$"""), "")
        if (san.isBlank()) return null

        val legal = StandardChessEngine.generateLegalMoves(board)
        if (san == "O-O" || san == "0-0") {
            return legal.firstOrNull { it.isCastleKingside }
        }
        if (san == "O-O-O" || san == "0-0-0") {
            return legal.firstOrNull { it.isCastleQueenside }
        }

        val promotion = when (san.takeLast(2).lowercase()) {
            "=q" -> PieceType.QUEEN
            "=r" -> PieceType.ROOK
            "=b" -> PieceType.BISHOP
            "=n" -> PieceType.KNIGHT
            else -> null
        }
        san = san.substringBefore('=')
        val capture = 'x' in san
        san = san.replace("x", "")

        val pieceType = when (san.firstOrNull()) {
            'K' -> PieceType.KING
            'Q' -> PieceType.QUEEN
            'R' -> PieceType.ROOK
            'B' -> PieceType.BISHOP
            'N' -> PieceType.KNIGHT
            else -> PieceType.PAWN
        }
        if (pieceType != PieceType.PAWN) san = san.drop(1)

        val targetText = Regex("""([a-h][1-8])$""").find(san)?.groupValues?.get(1)
            ?: return null
        val target = Square.fromAlgebraic(targetText)
        val disambiguation = san.removeSuffix(targetText)

        if (pieceType == PieceType.PAWN) {
            val fromFile = disambiguation.takeIf { it.length == 1 }?.first()
            return legal.firstOrNull { move ->
                val piece = board[move.from]
                piece?.type == PieceType.PAWN &&
                    move.to == target &&
                    (promotion == null || move.promotion == promotion) &&
                    (!capture || board[move.to] != null || move.isEnPassant) &&
                    (fromFile == null || move.from.toAlgebraic().first() == fromFile)
            }
        }

        return legal.firstOrNull { move ->
            val piece = board[move.from]
            piece?.type == pieceType &&
                move.to == target &&
                (promotion == null || move.promotion == promotion) &&
                (!capture || board[move.to] != null || move.isEnPassant) &&
                (disambiguation.isEmpty() ||
                    disambiguation == move.from.toAlgebraic().substring(0, 1) ||
                    disambiguation == move.from.toAlgebraic().substring(1)) &&
                (pieceType != PieceType.PAWN || disambiguation.length != 1 ||
                    !capture ||
                    move.from.toAlgebraic().startsWith(disambiguation))
        }
    }

    fun moveToSan(board: ChessBoard, move: Move): String {
        val piece = board[move.from] ?: return move.toUci()
        val targetOccupied = board[move.to] != null || move.isEnPassant
        val prefix = if (piece.type == PieceType.PAWN) "" else when (piece.type) {
            PieceType.KING -> "K"
            PieceType.QUEEN -> "Q"
            PieceType.ROOK -> "R"
            PieceType.BISHOP -> "B"
            PieceType.KNIGHT -> "N"
            PieceType.PAWN -> ""
        }

        val disambiguation = if (piece.type == PieceType.PAWN) {
            if (targetOccupied) move.from.toAlgebraic().substring(0, 1) else ""
        } else {
            val alternatives = StandardChessEngine.generateLegalMoves(board)
                .filter { candidate ->
                    val candidatePiece = board[candidate.from]
                    candidatePiece?.type == piece.type &&
                        candidate.to == move.to &&
                        candidate.from != move.from
                }
            if (alternatives.isEmpty()) {
                ""
            } else if (alternatives.none { it.from.col == move.from.col }) {
                move.from.toAlgebraic().substring(0, 1)
            } else if (alternatives.none { it.from.row == move.from.row }) {
                move.from.toAlgebraic().substring(1)
            } else {
                move.from.toAlgebraic()
            }
        }

        val capture = if (targetOccupied) "x" else ""
        val base = if (move.isCastleKingside) {
            "O-O"
        } else if (move.isCastleQueenside) {
            "O-O-O"
        } else {
            "$prefix$disambiguation$capture${move.to.toAlgebraic()}"
        }
        val promotion = move.promotion?.let { "=" + it.fenChar.uppercase() }.orEmpty()
        val afterBoard = StandardChessEngine.applyMove(board, move)
        val status = StandardChessEngine.evaluateStatus(afterBoard)
        val suffix = when (status) {
            is GameStatus.Checkmate -> "#"
            is GameStatus.Check -> "+"
            else -> ""
        }
        return "$base$promotion$suffix"
    }
}
