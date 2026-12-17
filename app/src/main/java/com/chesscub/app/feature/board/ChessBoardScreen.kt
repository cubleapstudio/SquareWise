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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.chesscub.app.theme.ChessCubTheme
import com.chesscub.app.theme.CoralCheck
import com.chesscub.app.theme.MeadowGreen
import com.chesscub.app.theme.SafeEmerald
import com.chesscub.app.theme.StorybookWood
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
        onNewGame = viewModel::onNewGame,
        onToggleTrainingWheels = viewModel::onToggleTrainingWheels,
        onToggleSound = viewModel::onToggleSound,
        onToggleVoice = viewModel::onToggleVoice,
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
    onNewGame: () -> Unit,
    onToggleTrainingWheels: (PieceColor) -> Unit,
    onToggleSound: () -> Unit,
    onToggleVoice: () -> Unit,
    onCycleCaptureMode: () -> Unit = {},
    onCaptureAnimationFinished: () -> Unit = {},
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TopActionBar(
                title = state.botName?.let { "Vs. $it" } ?: "Pass & Play",
                canUndo = state.canUndo,
                soundEnabled = state.soundEnabled,
                captureMode = state.captureAnimationMode,
                onBackClick = onBackClick,
                onUndo = onUndo,
                onHint = onHint,
                onCycleCaptureMode = onCycleCaptureMode,
                onToggleSound = onToggleSound,
                onNewGame = onNewGame,
            )

            Spacer(modifier = Modifier.height(6.dp))

            val blackLabel = when {
                state.botName != null && state.humanColor == PieceColor.WHITE -> state.botName
                state.botName != null && state.humanColor == PieceColor.BLACK -> "You (Midnight)"
                else -> "Midnight Team"
            }
            val whiteLabel = when {
                state.botName != null && state.humanColor == PieceColor.BLACK -> state.botName
                state.botName != null && state.humanColor == PieceColor.WHITE -> "You (Ivory)"
                else -> "Ivory Team"
            }

            PlayerBanner(
                label = blackLabel,
                color = PieceColor.BLACK,
                isActiveTurn = state.board.sideToMove == PieceColor.BLACK,
                capturedPieces = state.blackCaptured,
                trainingWheelsOn = state.blackTrainingWheels,
                onToggleTrainingWheels = { onToggleTrainingWheels(PieceColor.BLACK) },
            )

            Spacer(modifier = Modifier.height(6.dp))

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

            Spacer(modifier = Modifier.height(6.dp))

            PlayerBanner(
                label = whiteLabel,
                color = PieceColor.WHITE,
                isActiveTurn = state.board.sideToMove == PieceColor.WHITE,
                capturedPieces = state.whiteCaptured,
                trainingWheelsOn = state.whiteTrainingWheels,
                onToggleTrainingWheels = { onToggleTrainingWheels(PieceColor.WHITE) },
            )

            Spacer(modifier = Modifier.height(8.dp))

            CubbyCoachCard(message = state.coachMessage)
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
            onPlayAgain = onNewGame,
        )
    }
}

@Composable
private fun TopActionBar(
    title: String,
    canUndo: Boolean,
    soundEnabled: Boolean,
    captureMode: CaptureAnimationMode,
    onBackClick: (() -> Unit)?,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onCycleCaptureMode: () -> Unit,
    onToggleSound: () -> Unit,
    onNewGame: () -> Unit,
) {
    val fxLabel = when (captureMode) {
        CaptureAnimationMode.ALWAYS -> "FX: All"
        CaptureAnimationMode.MAJOR_PIECES_ONLY -> "FX: Major"
        CaptureAnimationMode.OFF -> "FX: Off"
    }
    Column(modifier = Modifier.fillMaxWidth()) {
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
                        Text("Home", fontWeight = FontWeight.SemiBold, maxLines = 1)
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

            TextButton(
                onClick = onNewGame,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.testTag("btn_new_game"),
            ) {
                Text("Reset", fontSize = 12.sp, maxLines = 1)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalButton(
                onClick = onUndo,
                enabled = canUndo,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f).testTag("btn_undo"),
            ) {
                Text("Undo", fontSize = 12.sp, maxLines = 1)
            }
            FilledTonalButton(
                onClick = onHint,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f).testTag("btn_hint"),
            ) {
                Text("Hint", fontSize = 12.sp, maxLines = 1)
            }
            FilledTonalButton(
                onClick = onCycleCaptureMode,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.weight(1.15f).testTag("btn_fx_mode"),
            ) {
                Text(fxLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            FilledTonalButton(
                onClick = onToggleSound,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.weight(0.95f),
            ) {
                Text(if (soundEnabled) "SFX On" else "Muted", fontSize = 11.sp, maxLines = 1)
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
    onToggleTrainingWheels: () -> Unit,
) {
    val borderColor by animateColorAsState(
        targetValue = if (isActiveTurn) SunnyGold else Color.Transparent,
        label = "turnBorder",
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isActiveTurn) 2.dp else 1.dp, if (isActiveTurn) borderColor else Color.Gray.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (color == PieceColor.WHITE) Color(0xFFFFFDF7) else Color(0xFF2B3A4A))
                        .border(1.5.dp, Color(0xFF4A3B2C), CircleShape),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isActiveTurn) "$label • Your Turn" else label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isActiveTurn) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(8.dp))
                // Resting Camp captured tray
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    capturedPieces.take(8).forEach { victimType ->
                        ChessPieceArt(
                            piece = Piece(color.opposite(), victimType),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    if (capturedPieces.size > 8) {
                        Text(
                            text = "+${capturedPieces.size - 8}",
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
        color = StorybookWood,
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
                                        val pieceDesc = piece?.let { "${it.color.name.lowercase()} ${it.type.kidName}" }
                                            ?: "empty"
                                        contentDescription = "${sq.toAlgebraic()}, $pieceDesc"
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
                                // Subtle edge coordinates for kids learning notation
                                if (col == 0) {
                                    Text(
                                        text = "${row + 1}",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isLight) StorybookWood.copy(alpha = 0.6f) else WarmSand.copy(alpha = 0.8f),
                                        modifier = Modifier.align(Alignment.TopStart).padding(2.dp),
                                    )
                                }
                                if (row == 0) {
                                    Text(
                                        text = "${'a' + col}",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isLight) StorybookWood.copy(alpha = 0.6f) else WarmSand.copy(alpha = 0.8f),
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
                                    ChessPieceArt(
                                        piece = piece,
                                        modifier = Modifier
                                            .fillMaxSize(0.84f)
                                            .scale(pieceScale),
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
private fun CubbyCoachCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SunnyGold.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChessPieceArt(
                piece = Piece(PieceColor.WHITE, PieceType.KING),
                modifier = Modifier.size(34.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Cubby the Coach",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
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
        title = { Text("Soldier Promoted!", fontWeight = FontWeight.Bold) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Choose who your Soldier transforms into:")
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
                                Text(type.kidName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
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
    onPlayAgain: () -> Unit,
) {
    val (title, body) = when (status) {
        is GameStatus.Checkmate -> {
            val winner = if (status.winner == PieceColor.WHITE) "Ivory Team" else "Midnight Team"
            "Checkmate!" to "Hooray! $winner won the royal crown!"
        }
        GameStatus.Stalemate -> "Friendly Draw!" to "The Lion King has no moves left — it's a Stalemate tie!"
        else -> "Friendly Draw!" to "Great game! Ready for another adventure?"
    }
    AlertDialog(
        onDismissRequest = {},
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(body)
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
    ChessCubTheme {
        ChessBoardScreen(
            state = BoardUiState(),
            onSquareTapped = {},
            onDragMove = { _, _ -> },
            onPromotionChosen = {},
            onDismissPromotion = {},
            onUndo = {},
            onHint = {},
            onNewGame = {},
            onToggleTrainingWheels = {},
            onToggleSound = {},
            onToggleVoice = {},
        )
    }
}
