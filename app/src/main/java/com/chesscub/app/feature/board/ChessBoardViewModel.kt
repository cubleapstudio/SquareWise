package com.chesscub.app.feature.board

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chesscub.app.audio.BoardAudioFeedback
import com.chesscub.app.audio.NoOpBoardAudioFeedback
import com.chesscub.app.audio.SoundEffect
import com.chesscub.app.feature.animations.CaptureEvent
import com.chesscub.data.AcademyProgressRepository
import com.chesscub.data.CaptureAnimationMode
import com.chesscub.data.SettingsRepository
import com.chesscub.engine.ChessBoard
import com.chesscub.engine.GameStatus
import com.chesscub.engine.GameSummary
import com.chesscub.engine.GameSummaryAnalyzer
import com.chesscub.engine.Move
import com.chesscub.engine.MoveCoachingInfo
import com.chesscub.engine.MoveRecord
import com.chesscub.engine.MoveSafety
import com.chesscub.engine.PieceColor
import com.chesscub.engine.PieceType
import com.chesscub.engine.SafetyCoach
import com.chesscub.engine.Square
import com.chesscub.engine.StandardChessEngine
import com.chesscub.engine.ai.BotProfile
import com.chesscub.engine.ai.ChessAiEngine
import com.chesscub.engine.ai.AnalysisLine
import com.chesscub.engine.ai.AnalysisStatus
import com.chesscub.engine.ai.PieceHandicap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val tabletopFlip: Boolean = false,
    val canUndo: Boolean = false,
    val moveCount: Int = 0,
    val botName: String? = null,
    val humanColor: PieceColor = PieceColor.WHITE,
    val isBotThinking: Boolean = false,
    val gameSummary: GameSummary? = null,
    val lastEloUpdate: com.chesscub.engine.EloCalculator.EloUpdateResult? = null,
    val analysisStatus: AnalysisStatus = AnalysisStatus.IDLE,
    val analysisLines: List<AnalysisLine> = emptyList(),
    val analysisDepth: Int = 3,
    val coachMessage: String = "Select a piece to review its legal moves and tactical risks.",
) {
    val activeTrainingWheels: Boolean
        get() = if (board.sideToMove == PieceColor.WHITE) whiteTrainingWheels else blackTrainingWheels

    val isHumanTurn: Boolean
        get() = botName == null || (board.sideToMove == humanColor && !isBotThinking)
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
    private val botProfile: BotProfile? = null,
    private val humanColor: PieceColor = PieceColor.WHITE,
    private val handicap: PieceHandicap = PieceHandicap.NONE,
    private val settingsRepository: SettingsRepository? = null,
    private val progressRepository: AcademyProgressRepository? = null,
    private val aiDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val initialBoard = if (botProfile != null) {
        handicap.applyToStandardBoard(humanColor)
    } else {
        ChessBoard.standard()
    }

    private val _uiState = MutableStateFlow(
        BoardUiState(
            board = initialBoard,
            botName = botProfile?.name,
            humanColor = humanColor,
            tabletopFlip = botProfile == null,
            coachMessage = if (botProfile != null && humanColor == PieceColor.BLACK) {
                "${botProfile.name} is making the first move..."
            } else {
                "Tap any piece to see where it can go!"
            },
        ),
    )
    val uiState: StateFlow<BoardUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<GameSnapshot>()
    private val moveHistory = mutableListOf<MoveRecord>()
    private var botJob: Job? = null
    private var analysisJob: Job? = null
    private var botGeneration: Long = 0L
    private var analysisGeneration: Long = 0L
    private var positionCounts = mutableMapOf<String, Int>().apply {
        put(initialBoard.toPositionKey(), 1)
    }

    init {
        if (settingsRepository != null) {
            viewModelScope.launch {
                val saved = settingsRepository.settings.first()
                _uiState.update {
                    it.copy(
                        soundEnabled = saved.soundEnabled,
                        voiceEnabled = saved.voiceEnabled,
                        captureAnimationMode = saved.captureAnimationMode,
                        whiteTrainingWheels = saved.whiteTrainingWheels,
                        blackTrainingWheels = saved.blackTrainingWheels,
                        tabletopFlip = if (botProfile == null) saved.tabletopFlipDefault else false,
                    )
                }
            }
        }
        maybeTriggerBotTurn()
    }

    fun onSquareTapped(square: Square) {
        val current = _uiState.value
        if (!current.isHumanTurn || current.pendingPromotion != null || isGameOver(current.status)) return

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
        if (!current.isHumanTurn || current.pendingPromotion != null || isGameOver(current.status)) return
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
        botGeneration++
        botJob?.cancel()
        analysisJob?.cancel()
        analysisGeneration++
        var prev = undoStack.removeLastOrNull() ?: return
        if (botProfile != null) {
            while (prev.board.sideToMove != humanColor && undoStack.isNotEmpty()) {
                if (moveHistory.isNotEmpty()) moveHistory.removeAt(moveHistory.lastIndex)
                prev = undoStack.removeLastOrNull() ?: break
            }
        }
        if (moveHistory.isNotEmpty()) moveHistory.removeAt(moveHistory.lastIndex)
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
                activeCaptureEvent = null,
                isBotThinking = false,
                gameSummary = null,
                lastEloUpdate = null,
                analysisStatus = AnalysisStatus.CANCELED,
                analysisLines = emptyList(),
                whiteCaptured = prev.whiteCaptured,
                blackCaptured = prev.blackCaptured,
                canUndo = undoStack.isNotEmpty(),
                moveCount = prev.moveCount,
                coachMessage = "Move undone. Reconsider the position and try a different line.",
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

        val pieceName = current.board[best.move.from]?.type?.displayName ?: "piece"
        val msg = "Try moving your $pieceName to ${best.move.to.toAlgebraic().uppercase()}! " +
            (best.reasons.firstOrNull()?.toCoachingText() ?: "")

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

    fun onAnalyzeRequested() {
        if (isGameOver(_uiState.value.status)) return
        analysisJob?.cancel()
        val generation = ++analysisGeneration
        val boardSnapshot = _uiState.value.board
        val positionKey = boardSnapshot.toPositionKey()
        val depth = _uiState.value.analysisDepth
        _uiState.update {
            it.copy(
                analysisStatus = AnalysisStatus.SEARCHING,
                analysisLines = emptyList(),
            )
        }
        analysisJob = viewModelScope.launch {
            val lines = withContext(aiDispatcher) {
                ChessAiEngine.analyzeCandidates(
                    board = boardSnapshot,
                    depth = depth,
                    lineCount = 3,
                    timeBudgetMs = 600L,
                    isCanceled = { generation != analysisGeneration || _uiState.value.board.toPositionKey() != positionKey },
                )
            }
            if (generation != analysisGeneration || _uiState.value.board.toPositionKey() != positionKey) {
                _uiState.update { it.copy(analysisStatus = AnalysisStatus.CANCELED) }
            } else {
                _uiState.update {
                    it.copy(
                        analysisStatus = AnalysisStatus.COMPLETE,
                        analysisLines = lines,
                    )
                }
            }
        }
    }

    fun onAnalysisDepthChanged(depth: Int) {
        val safeDepth = depth.coerceIn(1, 4)
        analysisJob?.cancel()
        analysisGeneration++
        _uiState.update {
            it.copy(
                analysisDepth = safeDepth,
                analysisStatus = AnalysisStatus.IDLE,
                analysisLines = emptyList(),
            )
        }
    }

    fun cancelAnalysis() {
        analysisJob?.cancel()
        analysisGeneration++
        _uiState.update {
            it.copy(
                analysisStatus = AnalysisStatus.CANCELED,
                analysisLines = emptyList(),
            )
        }
    }

    fun onToggleTrainingWheels(color: PieceColor) {
        val nextVal = if (color == PieceColor.WHITE) {
            !_uiState.value.whiteTrainingWheels
        } else {
            !_uiState.value.blackTrainingWheels
        }
        _uiState.update {
            if (color == PieceColor.WHITE) {
                it.copy(whiteTrainingWheels = nextVal)
            } else {
                it.copy(blackTrainingWheels = nextVal)
            }
        }
        settingsRepository?.let { repo ->
            viewModelScope.launch { repo.setTrainingWheels(color == PieceColor.WHITE, nextVal) }
        }
    }

    fun onToggleSound() {
        val nextVal = !_uiState.value.soundEnabled
        _uiState.update { it.copy(soundEnabled = nextVal) }
        settingsRepository?.let { repo ->
            viewModelScope.launch { repo.setSoundEnabled(nextVal) }
        }
    }

    fun onToggleVoice() {
        val nextVal = !_uiState.value.voiceEnabled
        _uiState.update { it.copy(voiceEnabled = nextVal) }
        settingsRepository?.let { repo ->
            viewModelScope.launch { repo.setVoiceEnabled(nextVal) }
        }
    }

    fun onToggleTabletopFlip() {
        val nextVal = !_uiState.value.tabletopFlip
        _uiState.update { it.copy(tabletopFlip = nextVal) }
        if (botProfile == null) {
            settingsRepository?.let { repo ->
                viewModelScope.launch { repo.setTabletopFlipDefault(nextVal) }
            }
        }
    }

    fun onCycleCaptureAnimationMode() {
        val next = when (_uiState.value.captureAnimationMode) {
            CaptureAnimationMode.ALWAYS -> CaptureAnimationMode.MAJOR_PIECES_ONLY
            CaptureAnimationMode.MAJOR_PIECES_ONLY -> CaptureAnimationMode.OFF
            CaptureAnimationMode.OFF -> CaptureAnimationMode.ALWAYS
        }
        _uiState.update { it.copy(captureAnimationMode = next) }
        settingsRepository?.let { repo ->
            viewModelScope.launch { repo.setCaptureAnimationMode(next) }
        }
    }

    fun onCaptureAnimationFinished() {
        val active = _uiState.value.activeCaptureEvent ?: return
        audio.stopStream(active.soundStreamId)
        _uiState.update { it.copy(activeCaptureEvent = null) }
    }

    fun onNewGame() {
        botGeneration++
        botJob?.cancel()
        analysisJob?.cancel()
        analysisGeneration++
        undoStack.clear()
        moveHistory.clear()
        val start = if (botProfile != null) {
            handicap.applyToStandardBoard(humanColor)
        } else {
            ChessBoard.standard()
        }
        positionCounts = mutableMapOf(start.toPositionKey() to 1)
        _uiState.update {
            BoardUiState(
                board = start,
                captureAnimationMode = it.captureAnimationMode,
                whiteTrainingWheels = it.whiteTrainingWheels,
                blackTrainingWheels = it.blackTrainingWheels,
                soundEnabled = it.soundEnabled,
                voiceEnabled = it.voiceEnabled,
                tabletopFlip = it.tabletopFlip,
                botName = botProfile?.name,
                humanColor = humanColor,
                analysisStatus = AnalysisStatus.CANCELED,
                analysisLines = emptyList(),
            )
        }
        maybeTriggerBotTurn()
    }

    private fun selectSquare(square: Square) {
        val current = _uiState.value
        val coached = SafetyCoach.analyzeMovesFrom(current.board, square)
        val byDest = coached.associateBy { it.move.to }
        val piece = current.board[square]
        val msg = if (byDest.isEmpty()) {
            "The ${piece?.type?.displayName ?: "piece"} has no legal moves in this position."
        } else if (current.activeTrainingWheels) {
            "Green dots are safe! Watch out for amber triangles."
        } else {
            "${piece?.type?.displayName ?: "Piece"} selected. Review the highlighted moves."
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
        analysisJob?.cancel()
        analysisGeneration++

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
        moveHistory.add(
            MoveRecord(
                plyIndex = moveHistory.size,
                side = current.board.sideToMove,
                move = move,
                boardBefore = current.board,
                capturedPiece = capturedPiece,
            ),
        )

        val nextBoard = StandardChessEngine.applyMove(current.board, move)
        val key = nextBoard.toPositionKey()
        positionCounts[key] = (positionCounts[key] ?: 0) + 1

        val nextStatus = StandardChessEngine.evaluateStatus(nextBoard, positionCounts)
        val summary = if (isGameOver(nextStatus)) {
            if (botProfile != null && settingsRepository != null) {
                val actualScore = when (nextStatus) {
                    is GameStatus.Checkmate -> if (nextStatus.winner == humanColor) 1.0 else 0.0
                    else -> 0.5
                }
                viewModelScope.launch {
                    val eloResult = settingsRepository.recordRatedGameResult(
                        opponentElo = botProfile.approxElo,
                        actualScore = actualScore,
                    )
                    _uiState.update { it.copy(lastEloUpdate = eloResult) }
                }
            }
            GameSummaryAnalyzer.analyze(moveHistory).also { analyzed ->
                progressRepository?.saveCompletedGame(
                    modeLabel = botProfile?.name ?: "Pass & Play",
                    botId = botProfile?.id,
                    outcomeLabel = nextStatus.toString(),
                    totalPlies = analyzed.totalPlies,
                    turningPointHeadline = analyzed.turningPoint?.headline,
                    pgnMoves = moveHistory.joinToString(" ") { it.move.toUci() },
                )
            }
        } else {
            null
        }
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

        val shouldShowCaptureTheatre = capturedPiece != null && attackingPiece != null && when (current.captureAnimationMode) {
            CaptureAnimationMode.ALWAYS -> true
            CaptureAnimationMode.MAJOR_PIECES_ONLY -> attackingPiece.type != PieceType.PAWN
            CaptureAnimationMode.OFF -> false
        }

        val soundStreamId = if (current.soundEnabled) {
            when {
                nextStatus is GameStatus.Checkmate -> audio.playSound(SoundEffect.VICTORY)
                nextStatus is GameStatus.Check -> audio.playSound(SoundEffect.CHECK)
                capturedPiece != null && shouldShowCaptureTheatre ->
                    audio.playSound(SoundEffect.forCaptureBy(requireNotNull(attackingPiece).type))
                capturedPiece != null -> audio.playSound(SoundEffect.CAPTURE)
                move.isCastleKingside || move.isCastleQueenside -> audio.playSound(SoundEffect.CASTLE)
                else -> audio.playSound(SoundEffect.MOVE)
            }
        } else {
            0
        }

        val captureEvent = if (shouldShowCaptureTheatre) {
            CaptureEvent(
                id = System.nanoTime(),
                attacker = attackingPiece,
                victim = capturedPiece,
                soundStreamId = soundStreamId,
            )
        } else {
            null
        }

        val turnLabel = if (nextBoard.sideToMove == PieceColor.WHITE) "White's" else "Black's"
        val coachMsg = when (nextStatus) {
            is GameStatus.Checkmate -> {
                val winner = if (nextStatus.winner == PieceColor.WHITE) "White" else "Black"
                "Checkmate. $winner wins."
            }
            GameStatus.Stalemate -> "Stalemate. No legal moves remain."
            GameStatus.DrawFiftyMove,
            GameStatus.DrawInsufficientMaterial,
            GameStatus.DrawThreefoldRepetition -> "Draw by repetition."
            is GameStatus.Check -> "$turnLabel king is in check."
            GameStatus.InProgress -> {
                if (coachInfo.safety == MoveSafety.RISKY_UNDEFENDED && current.activeTrainingWheels) {
                    coachInfo.reasons.firstOrNull()?.toCoachingText() ?: "$turnLabel turn."
                } else {
                    "$turnLabel turn. Select a piece to continue."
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
                gameSummary = summary,
                analysisStatus = AnalysisStatus.CANCELED,
                analysisLines = emptyList(),
                coachMessage = coachMsg,
            )
        }
        maybeTriggerBotTurn()
    }

    private fun maybeTriggerBotTurn() {
        val bot = botProfile ?: return
        val current = _uiState.value
        if (current.board.sideToMove == humanColor || isGameOver(current.status)) return

        val myGen = ++botGeneration
        val expectedKey = current.board.toPositionKey()
        botJob?.cancel()
        botJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBotThinking = true,
                    coachMessage = "${bot.name} is thinking...",
                )
            }
            if (bot.thinkDelayMs > 0L) {
                delay(bot.thinkDelayMs)
            }
            val boardSnapshot = _uiState.value.board
            if (myGen != botGeneration || boardSnapshot.toPositionKey() != expectedKey) return@launch

            val botMove = withContext(aiDispatcher) {
                ChessAiEngine.chooseMove(boardSnapshot, bot)
            }
            // Wait politely if player's capture animation is still playing
            while (_uiState.value.activeCaptureEvent != null && myGen == botGeneration) {
                delay(80L)
            }
            if (myGen != botGeneration || _uiState.value.board.toPositionKey() != expectedKey) return@launch

            _uiState.update { it.copy(isBotThinking = false) }
            if (botMove != null && !isGameOver(_uiState.value.status)) {
                executeMove(botMove)
            }
        }
    }

    private fun isGameOver(status: GameStatus): Boolean = when (status) {
        GameStatus.InProgress, is GameStatus.Check -> false
        else -> true
    }

    override fun onCleared() {
        super.onCleared()
        botGeneration++
        botJob?.cancel()
        analysisJob?.cancel()
        analysisGeneration++
    }
}
