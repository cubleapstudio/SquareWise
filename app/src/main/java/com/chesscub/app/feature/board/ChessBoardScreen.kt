package com.chesscub.app.feature.board

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesscub.app.feature.animations.CaptureTheatreOverlay
import com.chesscub.app.theme.AmberAlert
import com.chesscub.app.theme.ChessLabTheme
import com.chesscub.app.theme.CoralCheck
import com.chesscub.app.theme.MeadowGreen
import com.chesscub.app.theme.SafeEmerald
import com.chesscub.app.theme.LabAccent
import com.chesscub.app.theme.SunnyGold
import com.chesscub.app.theme.WarmSand
import com.chesscub.data.CaptureAnimationMode
import com.chesscub.engine.GameStatus
import com.chesscub.engine.GameSummary
import com.chesscub.engine.MoveSafety
import com.chesscub.engine.Piece
import com.chesscub.engine.PieceColor
import com.chesscub.engine.PieceType
import com.chesscub.engine.Square
import com.chesscub.engine.ai.AnalysisStatus
import com.chesscub.engine.ai.AnalysisLine
import kotlin.math.roundToInt

@Composable
fun ChessBoardRoute(
    viewModel: ChessBoardViewModel,
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ChessBoardScreen(
        state = state,
        onSquareTapped = viewModel::onSquareTapped,
        onDragMove = viewModel::onDragMove,
        onPromotionChosen = viewModel::onPromotionChosen,
        onDismissPromotion = viewModel::onDismissPromotion,
        onUndo = viewModel::onUndo,
        onHint = viewModel::onHintRequested,
        onAnalyze = viewModel::onAnalyzeRequested,
        onCancelAnalysis = viewModel::cancelAnalysis,
        onAnalysisDepthChanged = viewModel::onAnalysisDepthChanged,
        onNewGame = viewModel::onNewGame,
        onToggleTrainingWheels = viewModel::onToggleTrainingWheels,
        onToggleSound = viewModel::onToggleSound,
        onToggleVoice = viewModel::onToggleVoice,
        onToggleTabletopFlip = viewModel::onToggleTabletopFlip,
        onCycleCaptureMode = viewModel::onCycleCaptureAnimationMode,
        onCaptureAnimationFinished = viewModel::onCaptureAnimationFinished,
        onBackClick = onBackClick,
        modifier = modifier,
    )
}

@Composable
fun ChessBoardScreen(
    state: BoardUiState,
    onSquareTapped: (Square) -> Unit,
    onDragMove: (Square, Square) -> Unit,
    onPromotionChosen: (PieceType) -> Unit,
    onDismissPromotion: () -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onAnalyze: () -> Unit,
    onCancelAnalysis: () -> Unit,
    onAnalysisDepthChanged: (Int) -> Unit,
    onNewGame: () -> Unit,
    onToggleTrainingWheels: (PieceColor) -> Unit,
    onToggleSound: () -> Unit,
    onToggleVoice: () -> Unit,
    onToggleTabletopFlip: () -> Unit = {},
    onCycleCaptureMode: () -> Unit = {},
    onCaptureAnimationFinished: () -> Unit = {},
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val titleText = state.botName?.let { "Practice vs. $it" } ?: "Two-Player Match"
    val blackLabel = when {
        state.botName != null && state.humanColor == PieceColor.WHITE -> state.botName
        state.botName != null && state.humanColor == PieceColor.BLACK -> "You (Black)"
        else -> "Black"
    }
    val whiteLabel = when {
        state.botName != null && state.humanColor == PieceColor.BLACK -> state.botName
        state.botName != null && state.humanColor == PieceColor.WHITE -> "You (White)"
        else -> "White"
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BoxWithConstraints(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    val boardSide = min(maxWidth, maxHeight)
                    InteractiveChessBoard(
                        state = state,
                        onSquareTapped = onSquareTapped,
                        onDragMove = onDragMove,
                        modifier = Modifier.size(boardSide),
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TopActionBar(
                        title = titleText,
                        soundEnabled = state.soundEnabled,
                        captureMode = state.captureAnimationMode,
                        isPassAndPlay = state.botName == null,
                        tabletopFlip = state.tabletopFlip,
                        onBackClick = onBackClick,
                        onCycleCaptureMode = onCycleCaptureMode,
                        onToggleSound = onToggleSound,
                        onToggleTabletopFlip = onToggleTabletopFlip,
                        onNewGame = onNewGame,
                    )
                    PlayerBanner(
                        label = blackLabel,
                        color = PieceColor.BLACK,
                        isActiveTurn = state.board.sideToMove == PieceColor.BLACK,
                        capturedPieces = state.blackCaptured,
                        trainingWheelsOn = state.blackTrainingWheels,
                        flipped180 = state.tabletopFlip && state.botName == null,
                        onToggleTrainingWheels = { onToggleTrainingWheels(PieceColor.BLACK) },
                    )
                    PlayerBanner(
                        label = whiteLabel,
                        color = PieceColor.WHITE,
                        isActiveTurn = state.board.sideToMove == PieceColor.WHITE,
                        capturedPieces = state.whiteCaptured,
                        trainingWheelsOn = state.whiteTrainingWheels,
                        onToggleTrainingWheels = { onToggleTrainingWheels(PieceColor.WHITE) },
                    )
                    CoachCard(
                        message = state.coachMessage,
                        canUndo = state.canUndo,
                        onUndo = onUndo,
                        onHint = onHint,
                        onAnalyze = onAnalyze,
                        analysisStatus = state.analysisStatus,
                        onCancelAnalysis = onCancelAnalysis,
                    )
                    AnalysisCard(
                        status = state.analysisStatus,
                        lines = state.analysisLines,
                        depth = state.analysisDepth,
                        onDepthChanged = onAnalysisDepthChanged,
                        onCancel = onCancelAnalysis,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TopActionBar(
                    title = titleText,
                    soundEnabled = state.soundEnabled,
                    captureMode = state.captureAnimationMode,
                    isPassAndPlay = state.botName == null,
                    tabletopFlip = state.tabletopFlip,
                    onBackClick = onBackClick,
                    onCycleCaptureMode = onCycleCaptureMode,
                    onToggleSound = onToggleSound,
                    onToggleTabletopFlip = onToggleTabletopFlip,
                    onNewGame = onNewGame,
                )

                Spacer(modifier = Modifier.height(4.dp))

                PlayerBanner(
                    label = blackLabel,
                    color = PieceColor.BLACK,
                    isActiveTurn = state.board.sideToMove == PieceColor.BLACK,
                    capturedPieces = state.blackCaptured,
                    trainingWheelsOn = state.blackTrainingWheels,
                    flipped180 = state.tabletopFlip && state.botName == null,
                    onToggleTrainingWheels = { onToggleTrainingWheels(PieceColor.BLACK) },
                )

                Spacer(modifier = Modifier.height(4.dp))

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    val boardSide = min(maxWidth, maxHeight)
                    InteractiveChessBoard(
                        state = state,
                        onSquareTapped = onSquareTapped,
                        onDragMove = onDragMove,
                        modifier = Modifier.size(boardSide),
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                PlayerBanner(
                    label = whiteLabel,
                    color = PieceColor.WHITE,
                    isActiveTurn = state.board.sideToMove == PieceColor.WHITE,
                    capturedPieces = state.whiteCaptured,
                    trainingWheelsOn = state.whiteTrainingWheels,
                    onToggleTrainingWheels = { onToggleTrainingWheels(PieceColor.WHITE) },
                )

                Spacer(modifier = Modifier.height(6.dp))

                CoachCard(
                    message = state.coachMessage,
                    canUndo = state.canUndo,
                    onUndo = onUndo,
                    onHint = onHint,
                    onAnalyze = onAnalyze,
                    analysisStatus = state.analysisStatus,
                    onCancelAnalysis = onCancelAnalysis,
                )
                AnalysisCard(
                    status = state.analysisStatus,
                    lines = state.analysisLines,
                    depth = state.analysisDepth,
                    onDepthChanged = onAnalysisDepthChanged,
                    onCancel = onCancelAnalysis,
                )
            }
        }

        val captureEvent = state.activeCaptureEvent
        if (captureEvent != null) {
            CaptureTheatreOverlay(
                event = captureEvent,
                onFinished = onCaptureAnimationFinished,
            )
        }
    }

    if (state.pendingPromotion != null) {
        PromotionPickerDialog(
            color = state.board.sideToMove,
            onChoose = onPromotionChosen,
            onDismiss = onDismissPromotion,
        )
    }

    if (state.activeCaptureEvent == null &&
        state.status !is GameStatus.InProgress &&
        state.status !is GameStatus.Check
    ) {
        GameOverDialog(
            status = state.status,
            summary = state.gameSummary,
            eloUpdate = state.lastEloUpdate,
            onPlayAgain = onNewGame,
        )
    }
}

@Composable
private fun TopActionBar(
    title: String,
    soundEnabled: Boolean,
    captureMode: CaptureAnimationMode,
    isPassAndPlay: Boolean,
    tabletopFlip: Boolean,
    onBackClick: (() -> Unit)?,
    onCycleCaptureMode: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleTabletopFlip: () -> Unit,
    onNewGame: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val fxLabel = when (captureMode) {
        CaptureAnimationMode.ALWAYS -> "Capture FX: All"
        CaptureAnimationMode.MAJOR_PIECES_ONLY -> "Capture FX: Major"
        CaptureAnimationMode.OFF -> "Capture FX: Off"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            if (onBackClick != null) {
                TextButton(
                    onClick = onBackClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text("‹ Home", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box {
            FilledTonalButton(
                onClick = { menuExpanded = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.testTag("btn_board_menu"),
            ) {
                Text("Options ▾", fontSize = 12.sp, maxLines = 1)
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                if (isPassAndPlay) {
                    DropdownMenuItem(
                        text = { Text(if (tabletopFlip) "Tabletop 180° Flip: On" else "Tabletop 180° Flip: Off") },
                        onClick = { onToggleTabletopFlip() },
                        modifier = Modifier.testTag("btn_tabletop_flip"),
                    )
                }
                DropdownMenuItem(
                    text = { Text(fxLabel) },
                    onClick = { onCycleCaptureMode() },
                    modifier = Modifier.testTag("btn_fx_mode"),
                )
                DropdownMenuItem(
                    text = { Text(if (soundEnabled) "Sound: On" else "Sound: Muted") },
                    onClick = { onToggleSound() },
                )
                DropdownMenuItem(
                    text = { Text("New Game (Reset)") },
                    onClick = {
                        menuExpanded = false
                        onNewGame()
                    },
                    modifier = Modifier.testTag("btn_new_game"),
                )
            }
        }
    }
}

@Composable
private fun PlayerBanner(
    label: String,
    color: PieceColor,
    isActiveTurn: Boolean,
    capturedPieces: List<PieceType>,
    trainingWheelsOn: Boolean,
    flipped180: Boolean = false,
    onToggleTrainingWheels: () -> Unit,
) {
    val pillColor by animateColorAsState(
        targetValue = if (isActiveTurn) SunnyGold.copy(alpha = 0.22f) else Color.Transparent,
        label = "turnPill",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { if (flipped180) rotationZ = 180f }
            .clip(RoundedCornerShape(12.dp))
            .background(pillColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (color == PieceColor.WHITE) Color(0xFFFFFDF7) else Color(0xFF222D38))
                    .border(1.5.dp, Color(0xFF3B2B1C), CircleShape),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isActiveTurn) "$label • Turn" else label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isActiveTurn) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                capturedPieces.take(7).forEach { victimType ->
                    ChessPieceArt(
                        piece = Piece(color.opposite(), victimType),
                        modifier = Modifier.size(17.dp),
                    )
                }
                if (capturedPieces.size > 7) {
                    Text(
                        text = "+${capturedPieces.size - 7}",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }

        FilterChip(
            selected = trainingWheelsOn,
            onClick = onToggleTrainingWheels,
            label = { Text(if (trainingWheelsOn) "Coach ON" else "Coach OFF", fontSize = 11.sp) },
            modifier = Modifier.testTag("coach_toggle_${color.name.lowercase()}"),
        )
    }
}

@Composable
private fun InteractiveChessBoard(
    state: BoardUiState,
    onSquareTapped: (Square) -> Unit,
    onDragMove: (Square, Square) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = state.board.dimensions.rows
    val cols = state.board.dimensions.cols
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    var draggedFrom by remember { mutableStateOf<Square?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    val checkedKingSquare = remember(state.board, state.status) {
        val checkedColor = when (val s = state.status) {
            is GameStatus.Check -> s.checkedColor
            is GameStatus.Checkmate -> s.winner.opposite()
            else -> null
        }
        checkedColor?.let { color ->
            state.board.allPieces().firstOrNull { (_, p) ->
                p.color == color && p.type == PieceType.KING
            }?.first
        }
    }

    Surface(
        modifier = modifier.aspectRatio(cols.toFloat() / rows.toFloat()),
        shape = RoundedCornerShape(16.dp),
        color = LabAccent,
        shadowElevation = 6.dp,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
                .clip(RoundedCornerShape(10.dp)),
        ) {
            val cellSizePx = with(density) { (maxWidth / cols).toPx() }

            Column(modifier = Modifier.fillMaxSize()) {
                for (row in rows - 1 downTo 0) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (col in 0 until cols) {
                            val sq = Square(row, col)
                            val isLight = (row + col) % 2 == 1
                            val piece = state.board[sq]
                            val isSelected = state.selectedSquare == sq
                            val isLastMove = state.lastMove?.from == sq || state.lastMove?.to == sq
                            val isHint = state.hintedMove?.from == sq || state.hintedMove?.to == sq
                            val isCheckedKing = checkedKingSquare == sq
                            val coachingInfo = state.legalMovesForSelected[sq]

                            val bgColor = when {
                                isCheckedKing -> CoralCheck.copy(alpha = 0.78f)
                                isSelected -> SunnyGold.copy(alpha = 0.55f)
                                isHint -> SafeEmerald.copy(alpha = 0.45f)
                                isLastMove -> SunnyGold.copy(alpha = 0.30f)
                                isLight -> WarmSand
                                else -> MeadowGreen
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .background(bgColor)
                                    .testTag("square_${sq.toAlgebraic()}")
                                    .semantics {
                                        val pieceDesc = piece?.let { "${it.color.name.lowercase()} ${it.type.displayName}" }
                                            ?: "empty"
                                        val stateDesc = buildList {
                                            if (isSelected) add("selected")
                                            if (isCheckedKing) add("check")
                                            if (isHint) add("hint")
                                            if (isLastMove) add("last move")
                                            if (coachingInfo != null) add(coachingInfo.safety.name.lowercase().replace('_', ' '))
                                        }.joinToString(", ")
                                        contentDescription = "${sq.toAlgebraic()}, $pieceDesc" +
                                            if (stateDesc.isBlank()) "" else ", $stateDesc"
                                    }
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSquareTapped(sq)
                                    }
                                    .pointerInput(sq, state.board) {
                                        if (piece != null && piece.color == state.board.sideToMove) {
                                            detectDragGestures(
                                                onDragStart = {
                                                    draggedFrom = sq
                                                    dragOffset = Offset.Zero
                                                    onSquareTapped(sq)
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffset += dragAmount
                                                },
                                                onDragEnd = {
                                                    val from = draggedFrom
                                                    if (from != null) {
                                                        val dCol = (dragOffset.x / cellSizePx).roundToInt()
                                                        val dRow = -(dragOffset.y / cellSizePx).roundToInt()
                                                        val targetRow = from.row + dRow
                                                        val targetCol = from.col + dCol
                                                        if (state.board.isInBounds(targetRow, targetCol)) {
                                                            onDragMove(from, Square(targetRow, targetCol))
                                                        }
                                                    }
                                                    draggedFrom = null
                                                    dragOffset = Offset.Zero
                                                },
                                                onDragCancel = {
                                                    draggedFrom = null
                                                    dragOffset = Offset.Zero
                                                },
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                // Subtle edge coordinates for notation practice
                                if (col == 0) {
                                    Text(
                                        text = "${row + 1}",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isLight) LabAccent.copy(alpha = 0.6f) else WarmSand.copy(alpha = 0.8f),
                                        modifier = Modifier.align(Alignment.TopStart).padding(2.dp),
                                    )
                                }
                                if (row == 0) {
                                    Text(
                                        text = "${'a' + col}",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isLight) LabAccent.copy(alpha = 0.6f) else WarmSand.copy(alpha = 0.8f),
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp),
                                    )
                                }

                                if (piece != null && draggedFrom != sq) {
                                    val pieceScale by animateFloatAsState(
                                        targetValue = if (isSelected) 1.14f else 1.0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        ),
                                        label = "pieceSelectScale",
                                    )
                                    val shouldFlipPiece = state.tabletopFlip && state.botName == null && piece.color == PieceColor.BLACK
                                    ChessPieceArt(
                                        piece = piece,
                                        modifier = Modifier
                                            .fillMaxSize(0.84f)
                                            .scale(pieceScale)
                                            .graphicsLayer { if (shouldFlipPiece) rotationZ = 180f },
                                    )
                                }

                                if (coachingInfo != null) {
                                    SafetyCoachOverlay(
                                        safety = coachingInfo.safety,
                                        trainingWheelsOn = state.activeTrainingWheels,
                                        hasVictim = piece != null,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating dragged piece
            val activeDrag = draggedFrom
            val draggedPiece = activeDrag?.let { state.board[it] }
            if (activeDrag != null && draggedPiece != null) {
                val baseX = activeDrag.col * cellSizePx
                val baseY = (rows - 1 - activeDrag.row) * cellSizePx
                ChessPieceArt(
                    piece = draggedPiece,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (baseX + dragOffset.x).roundToInt(),
                                y = (baseY + dragOffset.y).roundToInt(),
                            )
                        }
                        .size(with(density) { (cellSizePx * 1.12f).toDp() }),
                )
            }
        }
    }
}

@Composable
private fun SafetyCoachOverlay(
    safety: MoveSafety,
    trainingWheelsOn: Boolean,
    hasVictim: Boolean,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = size.minDimension * 0.17f

        if (!trainingWheelsOn) {
            // Classic minimal legal move indicator
            if (hasVictim) {
                drawCircle(
                    color = Color.Black.copy(alpha = 0.25f),
                    radius = size.minDimension * 0.42f,
                    style = Stroke(width = size.minDimension * 0.08f),
                )
            } else {
                drawCircle(
                    color = Color.Black.copy(alpha = 0.22f),
                    radius = radius,
                    center = Offset(cx, cy),
                )
            }
            return@Canvas
        }

        when (safety) {
            MoveSafety.SAFE -> {
                drawCircle(
                    color = SafeEmerald.copy(alpha = 0.85f),
                    radius = radius,
                    center = Offset(cx, cy),
                )
            }
            MoveSafety.RISKY_UNDEFENDED -> {
                // Colorblind-safe Amber warning triangle
                val r = size.minDimension * 0.24f
                val tri = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r * 0.9f, cy + r * 0.75f)
                    lineTo(cx - r * 0.9f, cy + r * 0.75f)
                    close()
                }
                drawPath(tri, AmberAlert.copy(alpha = 0.90f))
                drawPath(tri, Color.White, style = Stroke(width = 2.5f))
            }
            MoveSafety.CAPTURE_FREE, MoveSafety.CHECK_MATE -> {
                drawCircle(
                    color = SunnyGold,
                    radius = size.minDimension * 0.43f,
                    style = Stroke(width = size.minDimension * 0.10f),
                )
            }
            MoveSafety.CAPTURE_TRADE -> {
                drawCircle(
                    color = AmberAlert,
                    radius = size.minDimension * 0.43f,
                    style = Stroke(width = size.minDimension * 0.09f),
                )
            }
        }
    }
}

@Composable
private fun AnalysisCard(
    status: AnalysisStatus,
    lines: List<AnalysisLine>,
    depth: Int,
    onDepthChanged: (Int) -> Unit,
    onCancel: () -> Unit,
) {
    if (status == AnalysisStatus.IDLE && lines.isEmpty()) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LabAccent.copy(alpha = 0.6f)),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Candidate lines",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..4).forEach { candidateDepth ->
                        FilterChip(
                            selected = depth == candidateDepth,
                            onClick = { onDepthChanged(candidateDepth) },
                            label = { Text("D$candidateDepth", fontSize = 10.sp) },
                        )
                    }
                }
            }

            when (status) {
                AnalysisStatus.SEARCHING -> {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Searching depth $depth...", style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = onCancel) { Text("Stop") }
                    }
                }
                AnalysisStatus.CANCELED -> Text(
                    "Analysis canceled.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AnalysisStatus.COMPLETE -> {
                    if (lines.isEmpty()) {
                        Text(
                            "No legal candidate lines.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                        lines.forEachIndexed { index, line ->
                            val scoreText = line.mateIn?.let { mate ->
                                if (mate > 0) "Mate in $mate" else "Mated in ${-mate}"
                            } ?: formatAnalysisScore(line.scoreCp)
                            val route = line.moves.joinToString(" ") { it.toUci() }
                            Text(
                                text = "${index + 1}. ${line.move.toUci()}  ·  $scoreText",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = route,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                AnalysisStatus.IDLE -> Unit
            }
        }
    }
}

private fun formatAnalysisScore(scoreCp: Int): String {
    val sign = if (scoreCp > 0) "+" else ""
    val pawns = scoreCp / 100.0
    return "$sign${"%.2f".format(pawns)}"
}

@Composable
private fun CoachCard(
    message: String,
    canUndo: Boolean,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onAnalyze: () -> Unit,
    analysisStatus: AnalysisStatus,
    onCancelAnalysis: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SunnyGold.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChessPieceArt(
                piece = Piece(PieceColor.WHITE, PieceType.KING),
                modifier = Modifier.size(30.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(6.dp))
            FilledTonalButton(
                onClick = onUndo,
                enabled = canUndo,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier.testTag("btn_undo"),
            ) {
                Text("Undo", fontSize = 11.sp, maxLines = 1)
            }
            Spacer(modifier = Modifier.width(4.dp))
            FilledTonalButton(
                onClick = onHint,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier.testTag("btn_hint"),
            ) {
                Text("Hint", fontSize = 11.sp, maxLines = 1)
            }
            Spacer(modifier = Modifier.width(4.dp))
            FilledTonalButton(
                onClick = if (analysisStatus == AnalysisStatus.SEARCHING) onCancelAnalysis else onAnalyze,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier.testTag("btn_analyze"),
            ) {
                Text(
                    if (analysisStatus == AnalysisStatus.SEARCHING) "Stop" else "Analyze",
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PromotionPickerDialog(
    color: PieceColor,
    onChoose: (PieceType) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pawn Promotion", fontWeight = FontWeight.Bold) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Choose the piece for your promotion:")
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach { type ->
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onChoose(type) }
                                .testTag("promo_${type.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                ChessPieceArt(
                                    piece = Piece(color, type),
                                    modifier = Modifier.size(44.dp),
                                )
                                Text(type.displayName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
    )
}

@Composable
private fun GameOverDialog(
    status: GameStatus,
    summary: GameSummary?,
    eloUpdate: com.chesscub.engine.EloCalculator.EloUpdateResult?,
    onPlayAgain: () -> Unit,
) {
    val (title, body) = when (status) {
        is GameStatus.Checkmate -> {
            val winner = if (status.winner == PieceColor.WHITE) "White" else "Black"
            "Checkmate" to "$winner wins."
        }
        GameStatus.Stalemate -> "Stalemate" to "No legal moves remain, and the side to move is not in check."
        else -> "Draw" to "The game is drawn. Review the turning points and try again."
    }
    AlertDialog(
        onDismissRequest = {},
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(body)
                if (eloUpdate != null) {
                    val deltaSign = if (eloUpdate.delta >= 0) "+" else ""
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Player Rating",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = "${eloUpdate.newElo} ELO ($deltaSign${eloUpdate.delta})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
                if (summary != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Moves: ${(summary.totalPlies + 1) / 2}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Captures: ${summary.whiteCaptures} - ${summary.blackCaptures}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    val tp = summary.turningPoint
                    if (tp != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SunnyGold.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, SunnyGold.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Key Turning Point",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = tp.headline,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = tp.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onPlayAgain) {
                Text("Play Again")
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun ChessBoardScreenPreview() {
    ChessLabTheme {
        ChessBoardScreen(
            state = BoardUiState(),
            onSquareTapped = {},
            onDragMove = { _, _ -> },
            onPromotionChosen = {},
            onDismissPromotion = {},
            onUndo = {},
            onHint = {},
            onAnalyze = {},
            onCancelAnalysis = {},
            onAnalysisDepthChanged = {},
            onNewGame = {},
            onToggleTrainingWheels = {},
            onToggleSound = {},
            onToggleVoice = {},
        )
    }
}
