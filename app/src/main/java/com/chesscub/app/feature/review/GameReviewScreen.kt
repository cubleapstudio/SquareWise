package com.chesscub.app.feature.review

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesscub.app.feature.board.ChessPieceArt
import com.chesscub.app.theme.LabAccent
import com.chesscub.app.theme.MeadowGreen
import com.chesscub.app.theme.WarmSand
import com.chesscub.data.AcademyProgressRepository
import com.chesscub.data.SavedGameEntity
import com.chesscub.engine.ChessBoard
import com.chesscub.engine.GameSummary
import com.chesscub.engine.GameSummaryAnalyzer
import com.chesscub.engine.Move
import com.chesscub.engine.MoveRecord
import com.chesscub.engine.PgnCodec
import com.chesscub.engine.StandardChessEngine
import com.chesscub.engine.TurningPoint

@Composable
fun GameReviewScreen(
    progressRepo: AcademyProgressRepository,
    gameId: Long,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val games by progressRepo.recentGames.collectAsStateWithLifecycle(initialValue = emptyList())
    val game = games.firstOrNull { it.id == gameId }

    if (game == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(16.dp),
        ) {
            TextButton(onClick = onBackClick) { Text("Back") }
            Text("This game is no longer available.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    GameReviewContent(game = game, onBackClick = onBackClick, modifier = modifier)
}

@Composable
private fun GameReviewContent(
    game: SavedGameEntity,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val replay = remember(game.id, game.pgnMoves) { buildReplay(game.pgnMoves) }
    var moveIndex by rememberSaveable(game.id) { mutableIntStateOf(0) }
    var copied by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val safeIndex = moveIndex.coerceIn(0, replay.positions.lastIndex)
    val board = replay.positions[safeIndex]

    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(onClick = onBackClick) { Text("Reviews", fontWeight = FontWeight.SemiBold) }
            Text("Game Review", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.size(64.dp))
        }

        Text(
            text = game.modeLabel,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))

        val lastMove = if (safeIndex == 0) null else replay.moveRecords[safeIndex - 1].move
        ReviewBoard(
            board = board,
            lastMove = lastMove,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = if (safeIndex == 0) "Starting position" else "Move ${safeIndex}: ${replay.moves[safeIndex - 1]}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = { moveIndex = (safeIndex - 1).coerceAtLeast(0) },
                enabled = safeIndex > 0,
                modifier = Modifier.weight(1f),
            ) { Text("Previous") }
            Button(
                onClick = { moveIndex = (safeIndex + 1).coerceAtMost(replay.positions.lastIndex) },
                enabled = safeIndex < replay.positions.lastIndex,
                modifier = Modifier.weight(1f),
            ) { Text("Next") }
        }

        TextButton(
            onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val pgnResult = pgnResult(game.outcomeLabel)
                val pgn = PgnCodec.export(
                    moves = replay.moveRecords.map { it.move },
                    tags = mapOf(
                        "Event" to game.modeLabel,
                        "Result" to pgnResult,
                        "Date" to java.text.SimpleDateFormat("yyyy.MM.dd", java.util.Locale.US)
                            .format(java.util.Date(game.createdAtEpochMs)),
                        "Site" to "SquareWise",
                    ),
                    result = pgnResult,
                )
                clipboard.setPrimaryClip(ClipData.newPlainText("SquareWise PGN", pgn))
                copied = true
            },
        ) {
            Text(if (copied) "PGN copied" else "Copy PGN")
        }

        val turningPoints = replay.summary.turningPoints
        if (turningPoints.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Turning points",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                turningPoints.forEach { point ->
                    TurningPointCard(
                        point = point,
                        selected = safeIndex == point.plyIndex + 1,
                        onClick = { moveIndex = point.plyIndex + 1 },
                    )
                }
            }
        } else {
            game.turningPointHeadline?.takeIf { it.isNotBlank() }?.let { headline ->
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Turning point", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(headline, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun TurningPointCard(
    point: TurningPoint,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = point.headline,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = point.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReviewBoard(board: ChessBoard, lastMove: Move? = null, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp)),
        color = LabAccent,
        shadowElevation = 6.dp,
    ) {
        Column(modifier = Modifier.padding(5.dp)) {
            for (row in 7 downTo 0) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (col in 0..7) {
                        val piece = board[row, col]
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(
                                    when {
                                        lastMove != null && (row == lastMove.from.row && col == lastMove.from.col ||
                                            row == lastMove.to.row && col == lastMove.to.col) ->
                                            LabAccent
                                        (row + col) % 2 == 1 -> WarmSand
                                        else -> MeadowGreen
                                    },
                                )
                                .semantics {
                                    contentDescription = "${('a' + col)}${row + 1}, " +
                                        (piece?.let { "${it.color.name.lowercase()} ${it.type.displayName}" } ?: "empty")
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (piece != null) {
                                ChessPieceArt(piece = piece, modifier = Modifier.fillMaxSize(0.82f))
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class Replay(
    val positions: List<ChessBoard>,
    val moves: List<String>,
    val moveRecords: List<MoveRecord>,
    val summary: GameSummary,
)

private fun buildReplay(rawMoves: String): Replay {
    var board = ChessBoard.standard()
    val positions = mutableListOf(board)
    val moveRecords = mutableListOf<MoveRecord>()
    val moves = rawMoves.split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .mapNotNull { uci ->
            val legalMove = StandardChessEngine.generateLegalMoves(board)
                .firstOrNull { it.toUci() == uci }
                ?: return@mapNotNull null
            val boardBefore = board
            val capturedPiece = boardBefore[legalMove.to]
            moveRecords += MoveRecord(
                plyIndex = moveRecords.size,
                side = boardBefore.sideToMove,
                move = legalMove,
                boardBefore = boardBefore,
                capturedPiece = capturedPiece,
            )
            board = StandardChessEngine.applyMove(board, legalMove)
            positions += board
            uci
        }
    return Replay(
        positions = positions,
        moves = moves,
        moveRecords = moveRecords,
        summary = GameSummaryAnalyzer.analyze(moveRecords),
    )
}

private fun pgnResult(outcome: String): String = when {
    outcome.contains("Checkmate(winner=WHITE)", ignoreCase = true) -> "1-0"
    outcome.contains("Checkmate(winner=BLACK)", ignoreCase = true) -> "0-1"
    outcome.contains("Stalemate", ignoreCase = true) ||
        outcome.contains("Draw", ignoreCase = true) ||
        outcome.contains("Insufficient", ignoreCase = true) ||
        outcome.contains("Threefold", ignoreCase = true) ||
        outcome.contains("Fifty", ignoreCase = true) -> "1/2-1/2"
    else -> "*"
}
