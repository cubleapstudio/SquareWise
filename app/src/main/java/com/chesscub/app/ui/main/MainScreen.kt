package com.chesscub.app.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.chesscub.app.AcademyMap
import com.chesscub.app.BotSetup
import com.chesscub.app.KingdomPass
import com.chesscub.app.PassAndPlay
import com.chesscub.app.data.DefaultDataRepository
import com.chesscub.app.feature.board.ChessPieceArt
import com.chesscub.app.feature.settings.ParentalGateDialog
import com.chesscub.app.theme.ChessCubTheme
import com.chesscub.app.theme.SunnyGold
import com.chesscub.engine.Piece
import com.chesscub.engine.PieceColor
import com.chesscub.engine.PieceType

@Composable
fun MainScreen(
    onItemClick: (NavKey) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MainScreenViewModel = viewModel { MainScreenViewModel(DefaultDataRepository()) },
) {
    var showParentalGate by remember { mutableStateOf(false) }

    ChessCubHomeContent(
        onPlayPassAndPlay = { onItemClick(PassAndPlay) },
        onPlayVsBot = { onItemClick(BotSetup) },
        onOpenAcademy = { onItemClick(AcademyMap) },
        onOpenParents = { showParentalGate = true },
        modifier = modifier,
    )

    if (showParentalGate) {
        ParentalGateDialog(
            onPassed = {
                showParentalGate = false
                onItemClick(KingdomPass)
            },
            onDismiss = { showParentalGate = false },
        )
    }
}

@Composable
internal fun ChessCubHomeContent(
    onPlayPassAndPlay: () -> Unit,
    onPlayVsBot: () -> Unit = {},
    onOpenAcademy: () -> Unit = {},
    onOpenParents: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(8.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChessPieceArt(
                piece = Piece(PieceColor.WHITE, PieceType.ROOK),
                modifier = Modifier.size(56.dp),
            )
            ChessPieceArt(
                piece = Piece(PieceColor.WHITE, PieceType.KING),
                modifier = Modifier.size(64.dp),
            )
            ChessPieceArt(
                piece = Piece(PieceColor.BLACK, PieceType.KNIGHT),
                modifier = Modifier.size(56.dp),
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Chess Cub",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = "Animated Board",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
        )

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = onOpenAcademy,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .testTag("btn_cub_academy"),
            shape = RoundedCornerShape(18.dp),
        ) {
            Text(
                text = "Cub Academy (Learn & Quests)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        FilledTonalButton(
            onClick = onPlayVsBot,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("btn_play_vs_bot"),
            shape = RoundedCornerShape(18.dp),
        ) {
            Text(
                text = "Play vs. Animal Bots",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        FilledTonalButton(
            onClick = onPlayPassAndPlay,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("btn_pass_and_play"),
            shape = RoundedCornerShape(18.dp),
        ) {
            Text(
                text = "Pass & Play (2 Players)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        TextButton(
            onClick = onOpenParents,
            modifier = Modifier.testTag("btn_parents_kingdom_pass"),
        ) {
            Text("Parents & Kingdom Pass", fontWeight = FontWeight.SemiBold)
        }
        }
    }
}

@Composable
private fun ModePreviewCard(
    title: String,
    subtitle: String,
    piece: Piece,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SunnyGold.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChessPieceArt(piece = piece, modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MainScreenPreview() {
    ChessCubTheme { ChessCubHomeContent(onPlayPassAndPlay = {}) }
}
