package com.chesscub.app.feature.academy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.chesscub.app.audio.BoardAudioFeedback
import com.chesscub.app.audio.SoundEffect
import com.chesscub.app.feature.animations.CaptureEvent
import com.chesscub.app.feature.animations.CaptureTheatreOverlay
import com.chesscub.app.feature.board.ChessPieceArt
import com.chesscub.app.theme.MeadowGreen
import com.chesscub.app.theme.SafeEmerald
import com.chesscub.app.theme.LabAccent
import com.chesscub.app.theme.SunnyGold
import com.chesscub.app.theme.WarmSand
import com.chesscub.data.AcademyProgressRepository
import com.chesscub.engine.LearningCurriculum
import com.chesscub.engine.Move
import com.chesscub.engine.Piece
import com.chesscub.engine.PieceColor
import com.chesscub.engine.PieceType
import com.chesscub.engine.QuestGoal
import com.chesscub.engine.QuestOutcome
import com.chesscub.engine.QuestSession
import com.chesscub.engine.Square

@Composable
fun AcademyQuestScreen(
    questId: String,
    progressRepo: AcademyProgressRepository,
    audio: BoardAudioFeedback,
    onBackClick: () -> Unit,
    onOpenQuest: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val definition = remember(questId) {
        LearningCurriculum.findQuestById(questId) ?: LearningCurriculum.worlds.first().quests.first()
    }
    var resetCounter by remember(questId) { mutableIntStateOf(0) }
    val session = remember(questId, resetCounter) { QuestSession(definition) }
    var questState by remember(questId, resetCounter) { mutableStateOf(session.state) }
    var selectedSquare by remember(questId, resetCounter) { mutableStateOf<Square?>(null) }
    var legalMoves by remember(questId, resetCounter) { mutableStateOf<Map<Square, Move>>(emptyMap()) }
    var activeCapture by remember(questId, resetCounter) { mutableStateOf<CaptureEvent?>(null) }
    var coachText by remember(questId, resetCounter) { mutableStateOf(definition.hintText) }

    val uncollectedStars = remember(questState.collectedStars, definition.goal) {
        when (val g = definition.goal) {
            is QuestGoal.CollectAllStars -> g.stars - questState.collectedStars
            is QuestGoal.ReachSquare -> setOf(g.target)
            else -> emptySet()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        val isLandscape = maxWidth > maxHeight
        val maxMovesText = definition.maxMoves?.let { " / $it" } ?: ""

        @Composable
        fun QuestBoardPane(paneModifier: Modifier) {
            BoxWithConstraints(
                modifier = paneModifier,
                contentAlignment = Alignment.Center,
            ) {
                val side = min(maxWidth, maxHeight)
                val dims = questState.board.dimensions
                Surface(
                    modifier = Modifier
                        .size(side)
                        .aspectRatio(dims.cols.toFloat() / dims.rows.toFloat()),
                    shape = RoundedCornerShape(16.dp),
                    color = LabAccent,
                    shadowElevation = 6.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    ) {
                        for (row in dims.rows - 1 downTo 0) {
                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                for (col in 0 until dims.cols) {
                                    val sq = Square(row, col)
                                    val isLight = (row + col) % 2 == 1
                                    val isBlocked = questState.board.isBlocked(sq)
                                    val piece = questState.board[sq]
                                    val isSelected = selectedSquare == sq
                                    val moveToHere = legalMoves[sq]
                                    val hasStar = sq in uncollectedStars

                                    val bgColor = when {
                                        isBlocked -> Color(0xFF8C6239)
                                        isSelected -> SunnyGold.copy(alpha = 0.6f)
                                        isLight -> WarmSand
                                        else -> MeadowGreen
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .background(bgColor)
                                            .clickable(enabled = !isBlocked && questState.outcome == QuestOutcome.IN_PROGRESS) {
                                                if (selectedSquare != null && moveToHere != null) {
                                                    val attacker = questState.board[moveToHere.from]
                                                    val victim = if (moveToHere.isEnPassant) {
                                                        questState.board[moveToHere.from.row, moveToHere.to.col]
                                                    } else {
                                                        questState.board[moveToHere.to]
                                                    }
                                                    val next = session.makePlayerMove(moveToHere)
                                                    questState = next
                                                    selectedSquare = null
                                                    legalMoves = emptyMap()

                                                    val streamId = if (victim != null && attacker != null) {
                                                        audio.playSound(SoundEffect.forCaptureBy(attacker.type))
                                                    } else if (victim != null) {
                                                        audio.playSound(SoundEffect.CAPTURE)
                                                    } else if (moveToHere.isCastleKingside || moveToHere.isCastleQueenside) {
                                                        audio.playSound(SoundEffect.CASTLE)
                                                    } else if (next.outcome.name.startsWith("WON")) {
                                                        audio.playSound(SoundEffect.VICTORY)
                                                    } else {
                                                        audio.playSound(SoundEffect.MOVE)
                                                    }

                                                    if (victim != null && attacker != null) {
                                                        activeCapture = CaptureEvent(
                                                            id = System.nanoTime(),
                                                            attacker = attacker,
                                                            victim = victim,
                                                            soundStreamId = streamId,
                                                        )
                                                    }

                                                    val earned = when (next.outcome) {
                                                        QuestOutcome.WON_THREE_STARS -> 3
                                                        QuestOutcome.WON_TWO_STARS -> 2
                                                        QuestOutcome.WON_ONE_STAR -> 1
                                                        else -> 0
                                                    }
                                                    if (earned > 0) {
                                                        progressRepo.recordQuestStars(definition.id, earned)
                                                    }
                                                    progressRepo.recordQuestAttempt(definition.id, earned)
                                                } else if (piece != null && piece.color == questState.board.sideToMove) {
                                                    val moves = session.legalMovesFrom(sq)
                                                    val byDest = moves.associateBy { it.to }
                                                    selectedSquare = sq
                                                    legalMoves = byDest
                                                } else {
                                                    selectedSquare = null
                                                    legalMoves = emptyMap()
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isBlocked) FenceObstacleGraphic()
                                        if (hasStar) GoldStarGraphic()
                                        if (piece != null) {
                                            ChessPieceArt(piece = piece, modifier = Modifier.fillMaxSize(0.84f))
                                        }
                                        if (moveToHere != null) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                drawCircle(
                                                    color = SafeEmerald.copy(alpha = 0.85f),
                                                    radius = size.minDimension * 0.16f,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isLandscape) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuestBoardPane(Modifier.weight(1f).fillMaxSize())
                Column(
                    modifier = Modifier.weight(1f).fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(onClick = onBackClick) { Text("Map", fontWeight = FontWeight.SemiBold) }
                        Text(definition.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    questState = session.undo()
                                    selectedSquare = null
                                    legalMoves = emptyMap()
                                },
                                enabled = questState.movesTaken > 0,
                            ) { Text("Undo", fontSize = 11.sp) }
                            TextButton(onClick = { resetCounter++ }) { Text("Reset", fontSize = 11.sp) }
                        }
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                        Text(
                            text = "Moves: ${questState.movesTaken}$maxMovesText • Par: ${definition.parMoves ?: "-"}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SunnyGold.copy(alpha = 0.55f)),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            ChessPieceArt(piece = Piece(PieceColor.WHITE, PieceType.KING), modifier = Modifier.size(34.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(text = coachText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = onBackClick) {
                        Text("Map", fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = definition.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilledTonalButton(
                            onClick = {
                                questState = session.undo()
                                selectedSquare = null
                                legalMoves = emptyMap()
                            },
                            enabled = questState.movesTaken > 0,
                        ) { Text("Undo", fontSize = 11.sp) }
                        TextButton(onClick = { resetCounter++ }) {
                            Text("Reset", fontSize = 11.sp)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Text(
                        text = "Moves: ${questState.movesTaken}$maxMovesText • Par: ${definition.parMoves ?: "-"}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                QuestBoardPane(Modifier.weight(1f).fillMaxWidth())

                Spacer(modifier = Modifier.height(10.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SunnyGold.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ChessPieceArt(
                            piece = Piece(PieceColor.WHITE, PieceType.KING),
                            modifier = Modifier.size(34.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(text = coachText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        val capture = activeCapture
        if (capture != null) {
            CaptureTheatreOverlay(
                event = capture,
                onFinished = {
                    audio.stopStream(capture.soundStreamId)
                    activeCapture = null
                },
            )
        }
    }

    if (activeCapture == null && questState.outcome != QuestOutcome.IN_PROGRESS) {
        val nextQuest = LearningCurriculum.nextQuestAfter(definition.id)
        val wonStars = when (questState.outcome) {
            QuestOutcome.WON_THREE_STARS -> 3
            QuestOutcome.WON_TWO_STARS -> 2
            QuestOutcome.WON_ONE_STAR -> 1
            else -> 0
        }
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text(
                    text = if (wonStars > 0) "Quest Complete! ${"★".repeat(wonStars)}" else "Nice Try!",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    if (wonStars > 0) {
                        "Awesome job! You finished ${definition.title} in ${questState.movesTaken} move(s)!"
                    } else {
                        "You ran out of moves! Tap Retry to give it another shot."
                    },
                )
            },
            confirmButton = {
                if (wonStars > 0 && nextQuest != null) {
                    Button(onClick = { onOpenQuest(nextQuest.id) }) {
                        Text("Next Quest")
                    }
                } else {
                    Button(onClick = { resetCounter++ }) {
                        Text("Retry")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onBackClick) {
                    Text("Academy Map")
                }
            },
        )
    }
}

@Composable
private fun GoldStarGraphic() {
    Canvas(modifier = Modifier.fillMaxSize(0.56f)) {
        val r = size.minDimension * 0.45f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val path = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r * 0.30f, cy - r * 0.30f)
            lineTo(cx + r, cy)
            lineTo(cx + r * 0.30f, cy + r * 0.30f)
            lineTo(cx, cy + r)
            lineTo(cx - r * 0.30f, cy + r * 0.30f)
            lineTo(cx - r, cy)
            lineTo(cx - r * 0.30f, cy - r * 0.30f)
            close()
        }
        drawPath(path, SunnyGold)
        drawPath(path, Color(0xFF8C6200), style = Stroke(width = 3f))
    }
}

@Composable
private fun FenceObstacleGraphic() {
    Canvas(modifier = Modifier.fillMaxSize(0.75f)) {
        val w = size.width
        val h = size.height
        // Crossed wooden fence rails
        drawLine(Color(0xFF4A2E14), Offset(w * 0.1f, h * 0.35f), Offset(w * 0.9f, h * 0.35f), strokeWidth = 10f)
        drawLine(Color(0xFF4A2E14), Offset(w * 0.1f, h * 0.65f), Offset(w * 0.9f, h * 0.65f), strokeWidth = 10f)
        drawLine(Color(0xFF361F0C), Offset(w * 0.3f, h * 0.15f), Offset(w * 0.3f, h * 0.85f), strokeWidth = 10f)
        drawLine(Color(0xFF361F0C), Offset(w * 0.7f, h * 0.15f), Offset(w * 0.7f, h * 0.85f), strokeWidth = 10f)
    }
}
