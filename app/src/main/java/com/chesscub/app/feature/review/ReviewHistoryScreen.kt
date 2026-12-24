package com.chesscub.app.feature.review

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesscub.data.AcademyProgressRepository
import com.chesscub.data.SavedGameEntity
import com.chesscub.engine.PgnCodec
import com.chesscub.engine.ChessBoard
import com.chesscub.engine.StandardChessEngine
import java.text.DateFormat
import java.util.Date

@Composable
fun ReviewHistoryScreen(
    progressRepo: AcademyProgressRepository,
    onBackClick: () -> Unit,
    onOpenGame: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val games by progressRepo.recentGames.collectAsStateWithLifecycle(initialValue = emptyList())
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var newestFirst by remember { mutableStateOf(true) }
    var showImport by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var importMessage by remember { mutableStateOf<String?>(null) }
    val filteredGames = remember(games, query, newestFirst) {
        games
            .filter { game ->
                query.isBlank() ||
                    game.modeLabel.contains(query, ignoreCase = true) ||
                    game.outcomeLabel.contains(query, ignoreCase = true) ||
                    game.turningPointHeadline.orEmpty().contains(query, ignoreCase = true) ||
                    game.botId.orEmpty().contains(query, ignoreCase = true) ||
                    game.pgnMoves.contains(query, ignoreCase = true) ||
                    formatDate(game.createdAtEpochMs).contains(query, ignoreCase = true)
            }
            .let { matches ->
                if (newestFirst) matches.sortedByDescending { it.createdAtEpochMs }
                else matches.sortedBy { it.createdAtEpochMs }
            }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(onClick = onBackClick) {
                Text("Home", fontWeight = FontWeight.SemiBold)
            }
            Text(
                text = "Review Decisions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.padding(horizontal = 24.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (games.isEmpty()) {
            EmptyReviewState(modifier = Modifier.fillMaxSize())
        } else {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search reviews") },
                placeholder = { Text("Mode, result, or turning point") },
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { showImport = true }) {
                    Text("Import PGN")
                }
                TextButton(
                    onClick = {
                        copyPgnToClipboard(context, filteredGames)
                    },
                    modifier = Modifier.testTag("btn_export_filtered_pgn"),
                ) {
                    Text("Export filtered")
                }
                TextButton(onClick = { newestFirst = !newestFirst }) {
                    Text(if (newestFirst) "Newest first" else "Oldest first")
                }
            }
            Text(
                text = if (query.isBlank()) "Recent games" else "${filteredGames.size} matching games",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            if (filteredGames.isEmpty()) {
                Text(
                    text = "No reviews match that search.",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filteredGames, key = { it.id }) { game ->
                        SavedGameCard(game, onClick = { onOpenGame(game.id) })
                    }
                }
            }
        }

        if (showImport) {
            AlertDialog(
                onDismissRequest = { showImport = false },
                title = { Text("Import PGN") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = importText,
                            onValueChange = {
                                importText = it
                                importMessage = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("PGN text") },
                            minLines = 5,
                        )
                        importMessage?.let { message ->
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val parsed = PgnCodec.parse(importText)
                            if (parsed.error != null || parsed.game == null) {
                                importMessage = parsed.error ?: "PGN could not be imported."
                            } else {
                                val game = parsed.game!!
                                val importedMoves = game.moves.joinToString(" ") { it.toUci() }
                                val duplicate = games.any { saved ->
                                    saved.pgnMoves == importedMoves &&
                                        saved.modeLabel == (game.tags["Event"] ?: "Imported PGN")
                                }
                                if (duplicate) {
                                    importMessage = "This game is already in your review library."
                                    return@TextButton
                                }
                                progressRepo.saveCompletedGame(
                                    modeLabel = game.tags["Event"] ?: "Imported PGN",
                                    botId = null,
                                    outcomeLabel = game.result,
                                    totalPlies = game.moves.size,
                                    turningPointHeadline = null,
                                    pgnMoves = importedMoves,
                                )
                                importText = ""
                                importMessage = null
                                showImport = false
                            }
                        },
                    ) { Text("Import") }
                },
                dismissButton = {
                    TextButton(onClick = { showImport = false }) { Text("Cancel") }
                },
            )
        }
    }
}

@Composable
private fun EmptyReviewState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Your review library is ready",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Complete a match to see its move count, turning point, and result here.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SavedGameCard(game: SavedGameEntity, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("saved_game_${game.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = game.modeLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = outcomeLabel(game.outcomeLabel),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${game.totalPlies} half-moves  ·  ${formatDate(game.createdAtEpochMs)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            game.turningPointHeadline?.takeIf { it.isNotBlank() }?.let { headline ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Turning point",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = headline,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

private fun outcomeLabel(raw: String): String = when {
    raw.contains("Checkmate") -> "Checkmate"
    raw.contains("Stalemate") -> "Stalemate"
    raw.contains("Fifty") -> "50-move draw"
    raw.contains("Insufficient") -> "Draw"
    raw.contains("Threefold") -> "Threefold draw"
    else -> raw.substringBefore('(').ifBlank { "Complete" }
}

private fun formatDate(epochMs: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(epochMs))

private fun copyPgnToClipboard(context: Context, games: List<SavedGameEntity>) {
    if (games.isEmpty()) return
    val pgn = games.joinToString("\n\n") { game ->
        var board = ChessBoard.standard()
        val moves = game.pgnMoves
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .mapNotNull { uci ->
                val move = StandardChessEngine.generateLegalMoves(board)
                    .firstOrNull { it.toUci() == uci }
                    ?: return@mapNotNull null
                board = StandardChessEngine.applyMove(board, move)
                move
            }
        PgnCodec.export(
            moves = moves,
            tags = mapOf(
                "Event" to game.modeLabel,
                "Result" to pgnResult(game.outcomeLabel),
                "Date" to DateFormat
                    .getDateInstance(DateFormat.MEDIUM)
                    .format(Date(game.createdAtEpochMs)),
                "Site" to "SquareWise",
            ),
            result = pgnResult(game.outcomeLabel),
        )
    }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("SquareWise PGN", pgn))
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
