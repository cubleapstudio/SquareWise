package com.chesscub.app.feature.board

import androidx.lifecycle.ViewModel
import com.chesscub.app.audio.BoardAudioFeedback
import com.chesscub.app.audio.NoOpBoardAudioFeedback
import com.chesscub.app.audio.SoundEffect
import com.chesscub.app.feature.animations.CaptureEvent
import com.chesscub.data.CaptureAnimationMode
import com.chesscub.engine.ChessBoard
import com.chesscub.engine.GameStatus
import com.chesscub.engine.Move
import com.chesscub.engine.MoveCoachingInfo
import com.chesscub.engine.MoveSafety
import com.chesscub.engine.PieceColor
import com.chesscub.engine.PieceType
import com.chesscub.engine.SafetyCoach
import com.chesscub.engine.Square
import com.chesscub.engine.StandardChessEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class BoardUiState(
    val board: ChessBoard = ChessBoard.standard(),
    val status: GameStatus = GameStatus.InProgress,
    val selectedSquare: Square? = null,
    val legalMovesForSelected: Map<Square, MoveCoachingInfo> = emptyMap(),
    val hintedMove: Move? = null,
    val lastMove: Move? = null,
    val pendingPromotion: Pair<Square, Square>? = null,
    val activeCaptureEvent: CaptureEvent? = null,
    val captureAnimationMode: CaptureAnimationMode = CaptureAnimationMode.ALWAYS,
    val whiteCaptured: List<PieceType> = emptyList(),
    val blackCaptured: List<PieceType> = emptyList(),
    val whiteTrainingWheels: Boolean = true,
    val blackTrainingWheels: Boolean = true,
    val soundEnabled: Boolean = true,
    val voiceEnabled: Boolean = false,
    val canUndo: Boolean = false,
    val moveCount: Int = 0,
    val coachMessage: String = "Tap any Ivory piece to see where it can go!",
) {
    val activeTrainingWheels: Boolean
        get() = if (board.sideToMove == PieceColor.WHITE) whiteTrainingWheels else blackTrainingWheels
}

private data class GameSnapshot(
    val board: ChessBoard,
    val status: GameStatus,
    val lastMove: Move?,
    val whiteCaptured: List<PieceType>,
    val blackCaptured: List<PieceType>,
    val positionCounts: Map<String, Int>,
    val moveCount: Int,
)

class ChessBoardViewModel(
    private val audio: BoardAudioFeedback = NoOpBoardAudioFeedback,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BoardUiState())
    val uiState: StateFlow<BoardUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<GameSnapshot>()
    private var positionCounts = mutableMapOf<String, Int>().apply {
        val startKey = ChessBoard.standard().toPositionKey()
        put(startKey, 1)
    }

    fun onSquareTapped(square: Square) {
        val current = _uiState.value
        if (current.pendingPromotion != null || isGameOver(current.status)) return

        val selected = current.selectedSquare
        val hintInfo = current.legalMovesForSelected[square]

        if (selected != null && hintInfo != null) {
            attemptMove(selected, square)
            return
        }

        val tappedPiece = current.board[square]
        if (tappedPiece != null && tappedPiece.color == current.board.sideToMove) {
            if (selected == square) {
                clearSelection()
            } else {
                selectSquare(square)
            }
        } else {
            if (selected != null) {
                audio.playSound(SoundEffect.OOPS)
            }
            clearSelection()
        }
    }

    fun onDragMove(from: Square, to: Square) {
        val current = _uiState.value
        if (current.pendingPromotion != null || isGameOver(current.status)) return
        val piece = current.board[from] ?: return
        if (piece.color != current.board.sideToMove) return

        val legalFrom = StandardChessEngine.generateLegalMovesFrom(current.board, from)
        if (legalFrom.any { it.to == to }) {
            attemptMove(from, to)
        } else {
            audio.playSound(SoundEffect.OOPS)
            clearSelection()
        }
    }

    fun onPromotionChosen(pieceType: PieceType) {
        val pending = _uiState.value.pendingPromotion ?: return
        val current = _uiState.value
        val matching = StandardChessEngine.generateLegalMovesFrom(current.board, pending.first)
            .firstOrNull { it.to == pending.second && it.promotion == pieceType }
            ?: return
        executeMove(matching)
    }

    fun onDismissPromotion() {
        _uiState.update { it.copy(pendingPromotion = null) }
    }

    fun onUndo() {
        val prev = undoStack.removeLastOrNull() ?: return
        positionCounts = prev.positionCounts.toMutableMap()
        _uiState.update {
            it.copy(
                board = prev.board,
                status = prev.status,
                selectedSquare = null,
                legalMovesForSelected = emptyMap(),
                hintedMove = null,
                lastMove = prev.lastMove,
                pendingPromotion = null,
                whiteCaptured = prev.whiteCaptured,
                blackCaptured = prev.blackCaptured,
                canUndo = undoStack.isNotEmpty(),
                moveCount = prev.moveCount,
                coachMessage = "Oopsie! Let's try a different move.",
            )
        }
    }

    fun onHintRequested() {
        val current = _uiState.value
        if (isGameOver(current.status)) return
        val allMoves = StandardChessEngine.generateLegalMoves(current.board)
        if (allMoves.isEmpty()) return

        val coached = allMoves.map { SafetyCoach.classifyMoveSafety(current.board, it) }
        val priorityOrder = listOf(
            MoveSafety.CHECK_MATE,
            MoveSafety.CAPTURE_FREE,
            MoveSafety.SAFE,
            MoveSafety.CAPTURE_TRADE,
            MoveSafety.RISKY_UNDEFENDED,
        )
        val best = priorityOrder.firstNotNullOfOrNull { tier ->
            coached.firstOrNull { it.safety == tier }
        } ?: coached.first()

        val pieceName = current.board[best.move.from]?.type?.kidName ?: "piece"
        val msg = "Try moving your $pieceName to ${best.move.to.toAlgebraic().uppercase()}! " +
            (best.reasons.firstOrNull()?.toKidFriendlyText() ?: "")

        val fromMoves = SafetyCoach.analyzeMovesFrom(current.board, best.move.from)
            .associateBy { it.move.to }

        _uiState.update {
            it.copy(
                selectedSquare = best.move.from,
                legalMovesForSelected = fromMoves,
                hintedMove = best.move,
                coachMessage = msg,
            )
        }
        if (current.voiceEnabled) audio.speakHint(msg)
    }

    fun onToggleTrainingWheels(color: PieceColor) {
        _uiState.update {
            if (color == PieceColor.WHITE) {
                it.copy(whiteTrainingWheels = !it.whiteTrainingWheels)
            } else {
                it.copy(blackTrainingWheels = !it.blackTrainingWheels)
            }
        }
    }

    fun onToggleSound() {
        _uiState.update { it.copy(soundEnabled = !it.soundEnabled) }
    }

    fun onToggleVoice() {
        _uiState.update { it.copy(voiceEnabled = !it.voiceEnabled) }
    }

    fun onCycleCaptureAnimationMode() {
        _uiState.update {
            val next = when (it.captureAnimationMode) {
                CaptureAnimationMode.ALWAYS -> CaptureAnimationMode.MAJOR_PIECES_ONLY
                CaptureAnimationMode.MAJOR_PIECES_ONLY -> CaptureAnimationMode.OFF
                CaptureAnimationMode.OFF -> CaptureAnimationMode.ALWAYS
            }
            it.copy(captureAnimationMode = next)
        }
    }

    fun onCaptureAnimationFinished() {
        val active = _uiState.value.activeCaptureEvent ?: return
        audio.stopStream(active.soundStreamId)
        _uiState.update { it.copy(activeCaptureEvent = null) }
    }

    fun onNewGame() {
        undoStack.clear()
        val start = ChessBoard.standard()
        positionCounts = mutableMapOf(start.toPositionKey() to 1)
        _uiState.update {
            BoardUiState(
                board = start,
                captureAnimationMode = it.captureAnimationMode,
                whiteTrainingWheels = it.whiteTrainingWheels,
                blackTrainingWheels = it.blackTrainingWheels,
                soundEnabled = it.soundEnabled,
                voiceEnabled = it.voiceEnabled,
            )
        }
    }

    private fun selectSquare(square: Square) {
        val current = _uiState.value
        val coached = SafetyCoach.analyzeMovesFrom(current.board, square)
        val byDest = coached.associateBy { it.move.to }
        val piece = current.board[square]
        val msg = if (byDest.isEmpty()) {
            "This ${piece?.type?.kidName ?: "piece"} has no safe path right now. Try another!"
        } else if (current.activeTrainingWheels) {
            "Green dots are safe! Watch out for amber triangles."
        } else {
            "${piece?.type?.kidName ?: "Piece"} selected."
        }
        _uiState.update {
            it.copy(
                selectedSquare = square,
                legalMovesForSelected = byDest,
                hintedMove = null,
                coachMessage = msg,
            )
        }
    }

    private fun clearSelection() {
        _uiState.update {
            it.copy(
                selectedSquare = null,
                legalMovesForSelected = emptyMap(),
                hintedMove = null,
            )
        }
    }

    private fun attemptMove(from: Square, to: Square) {
        val current = _uiState.value
        val matchingMoves = StandardChessEngine.generateLegalMovesFrom(current.board, from)
            .filter { it.to == to }
        if (matchingMoves.isEmpty()) return

        if (matchingMoves.any { it.promotion != null }) {
            _uiState.update { it.copy(pendingPromotion = from to to) }
            return
        }
        executeMove(matchingMoves.first())
    }

    private fun executeMove(move: Move) {
        val current = _uiState.value
        val coachInfo = SafetyCoach.classifyMoveSafety(current.board, move)

        undoStack.addLast(
            GameSnapshot(
                board = current.board,
                status = current.status,
                lastMove = current.lastMove,
                whiteCaptured = current.whiteCaptured,
                blackCaptured = current.blackCaptured,
                positionCounts = positionCounts.toMap(),
                moveCount = current.moveCount,
            ),
        )

        val capturedPiece = if (move.isEnPassant) {
            current.board[move.from.row, move.to.col]
        } else {
            current.board[move.to]
        }
        val attackingPiece = current.board[move.from]

        val nextBoard = StandardChessEngine.applyMove(current.board, move)
        val key = nextBoard.toPositionKey()
        positionCounts[key] = (positionCounts[key] ?: 0) + 1

        val nextStatus = StandardChessEngine.evaluateStatus(nextBoard, positionCounts)
        val nextWhiteCaptured = if (capturedPiece != null && capturedPiece.color == PieceColor.BLACK) {
            current.whiteCaptured + capturedPiece.type
        } else {
            current.whiteCaptured
        }
        val nextBlackCaptured = if (capturedPiece != null && capturedPiece.color == PieceColor.WHITE) {
            current.blackCaptured + capturedPiece.type
        } else {
            current.blackCaptured
        }

        val soundStreamId = if (current.soundEnabled) {
            when {
                nextStatus is GameStatus.Checkmate -> audio.playSound(SoundEffect.VICTORY)
                nextStatus is GameStatus.Check -> audio.playSound(SoundEffect.CHECK)
                capturedPiece != null -> audio.playSound(SoundEffect.CAPTURE)
                else -> audio.playSound(SoundEffect.MOVE)
            }
        } else {
            0
        }

        val shouldShowCaptureTheatre = capturedPiece != null && attackingPiece != null && when (current.captureAnimationMode) {
            CaptureAnimationMode.ALWAYS -> true
            CaptureAnimationMode.MAJOR_PIECES_ONLY -> attackingPiece.type != PieceType.PAWN
            CaptureAnimationMode.OFF -> false
        }
        val captureEvent = if (shouldShowCaptureTheatre) {
            CaptureEvent(
                id = System.nanoTime(),
                attacker = attackingPiece!!,
                victim = capturedPiece!!,
                soundStreamId = soundStreamId,
            )
        } else {
            null
        }

        val turnLabel = if (nextBoard.sideToMove == PieceColor.WHITE) "White's" else "Black's"
        val coachMsg = when (nextStatus) {
            is GameStatus.Checkmate -> {
                val winner = if (nextStatus.winner == PieceColor.WHITE) "White" else "Black"
                "Checkmate! $winner wins the royal crown!"
            }
            GameStatus.Stalemate -> "It's a friendly Stalemate draw!"
            GameStatus.DrawFiftyMove,
            GameStatus.DrawInsufficientMaterial,
            GameStatus.DrawThreefoldRepetition -> "It's a friendly Draw!"
            is GameStatus.Check -> "Roar! $turnLabel Lion King is in Check!"
            GameStatus.InProgress -> {
                if (coachInfo.safety == MoveSafety.RISKY_UNDEFENDED && current.activeTrainingWheels) {
                    coachInfo.reasons.firstOrNull()?.toKidFriendlyText() ?: "$turnLabel turn!"
                } else {
                    "$turnLabel turn! Tap any piece to move."
                }
            }
        }

        if (current.voiceEnabled) {
            audio.speakHint(coachMsg)
        }

        _uiState.update {
            it.copy(
                board = nextBoard,
                status = nextStatus,
                selectedSquare = null,
                legalMovesForSelected = emptyMap(),
                hintedMove = null,
                lastMove = move,
                pendingPromotion = null,
                activeCaptureEvent = captureEvent,
                whiteCaptured = nextWhiteCaptured,
                blackCaptured = nextBlackCaptured,
                canUndo = true,
                moveCount = current.moveCount + 1,
                coachMessage = coachMsg,
            )
        }
    }

    private fun isGameOver(status: GameStatus): Boolean = when (status) {
        GameStatus.InProgress, is GameStatus.Check -> false
        else -> true
    }

    override fun onCleared() {
        super.onCleared()
        audio.release()
    }
}
