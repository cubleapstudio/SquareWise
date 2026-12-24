package com.chesscub.app.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import com.chesscub.app.AcademyMap
import com.chesscub.app.BotSetup
import com.chesscub.app.PassAndPlay
import com.chesscub.app.ReviewHistory
import com.chesscub.app.data.DefaultDataRepository
import com.chesscub.app.feature.board.ChessPieceArt
import com.chesscub.app.theme.ChessLabTheme
import com.chesscub.engine.EloCalculator
import com.chesscub.engine.Piece
import com.chesscub.engine.PieceColor
import com.chesscub.engine.PieceType

@Composable
fun MainScreen(
    onItemClick: (NavKey) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MainScreenViewModel = viewModel { MainScreenViewModel(DefaultDataRepository()) },
    playerElo: Int = EloCalculator.DEFAULT_PLAYER_ELO,
    ratedGamesPlayed: Int = 0,
    ratedWins: Int = 0,
    ratedDraws: Int = 0,
    ratedLosses: Int = 0,
) {
    ChessLabHomeContent(
        onPlayPassAndPlay = { onItemClick(PassAndPlay) },
        onPlayVsBot = { onItemClick(BotSetup) },
        onOpenAcademy = { onItemClick(AcademyMap) },
        onOpenReview = { onItemClick(ReviewHistory) },
        modifier = modifier,
        playerElo = playerElo,
        ratedGamesPlayed = ratedGamesPlayed,
        ratedWins = ratedWins,
        ratedDraws = ratedDraws,
        ratedLosses = ratedLosses,
    )
}

@Composable
internal fun ChessLabHomeContent(
    onPlayPassAndPlay: () -> Unit,
    onPlayVsBot: () -> Unit = {},
    onOpenAcademy: () -> Unit = {},
    onOpenReview: () -> Unit = {},
    modifier: Modifier = Modifier,
    playerElo: Int = EloCalculator.DEFAULT_PLAYER_ELO,
    ratedGamesPlayed: Int = 0,
    ratedWins: Int = 0,
    ratedDraws: Int = 0,
    ratedLosses: Int = 0,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 520.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    ChessPieceArt(
                        piece = Piece(PieceColor.WHITE, PieceType.KNIGHT),
                        modifier = Modifier.size(38.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SquareWise",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Chess Laboratory • Tactics & Analysis",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Rating: $playerElo ELO",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    val recordText = if (ratedGamesPlayed == 0) {
                        "Unrated (0 games)"
                    } else {
                        "${ratedWins}W · ${ratedDraws}D · ${ratedLosses}L"
                    }
                    Text(
                        text = recordText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "TRAINING MODES",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(12.dp))

            PrimaryModeCard(
                title = "Learning Path",
                subtitle = "Structured lessons, tactical motifs & spaced repetition",
                piece = Piece(PieceColor.WHITE, PieceType.KNIGHT),
                onClick = onOpenAcademy,
                modifier = Modifier.testTag("btn_learning_path"),
            )

            Spacer(modifier = Modifier.height(12.dp))

            SecondaryModeCard(
                title = "Practice vs. Engine",
                subtitle = "Test ideas against adjustable bot strength",
                piece = Piece(PieceColor.WHITE, PieceType.ROOK),
                onClick = onPlayVsBot,
                modifier = Modifier.testTag("btn_practice_engine"),
            )

            Spacer(modifier = Modifier.height(12.dp))

            SecondaryModeCard(
                title = "Play a Match",
                subtitle = "Over-the-board pass & play with move safety",
                piece = Piece(PieceColor.WHITE, PieceType.KING),
                onClick = onPlayPassAndPlay,
                modifier = Modifier.testTag("btn_play_match"),
            )

            Spacer(modifier = Modifier.height(12.dp))

            SecondaryModeCard(
                title = "Review Decisions",
                subtitle = "Inspect turning points, blunders & saved games",
                piece = Piece(PieceColor.WHITE, PieceType.QUEEN),
                onClick = onOpenReview,
                modifier = Modifier.testTag("btn_review_history"),
            )
        }
    }
}

@Composable
private fun PrimaryModeCard(
    title: String,
    subtitle: String,
    piece: Piece,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                ChessPieceArt(piece = piece, modifier = Modifier.size(30.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "→",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun SecondaryModeCard(
    title: String,
    subtitle: String,
    piece: Piece,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                ChessPieceArt(piece = piece, modifier = Modifier.size(28.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "›",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MainScreenPreview() {
    ChessLabTheme { ChessLabHomeContent(onPlayPassAndPlay = {}) }
}
