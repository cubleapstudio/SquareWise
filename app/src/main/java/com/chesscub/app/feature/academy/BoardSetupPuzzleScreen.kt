package com.chesscub.app.feature.academy

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.chesscub.app.audio.BoardAudioFeedback
import com.chesscub.app.audio.SoundEffect
import com.chesscub.app.feature.board.ChessPieceArt
import com.chesscub.app.theme.MeadowGreen
import com.chesscub.app.theme.SafeEmerald
import com.chesscub.app.theme.StorybookWood
import com.chesscub.app.theme.SunnyGold
import com.chesscub.app.theme.WarmSand
import com.chesscub.data.AcademyProgressRepository
import com.chesscub.engine.Piece
import com.chesscub.engine.PieceColor
import com.chesscub.engine.PieceType
import com.chesscub.engine.Square

private val EXPECTED_BACK_RANK: Map<Int, PieceType> = mapOf(
    0 to PieceType.ROOK,
    1 to PieceType.KNIGHT,
    2 to PieceType.BISHOP,
    3 to PieceType.QUEEN,
    4 to PieceType.KING,
    5 to PieceType.BISHOP,
    6 to PieceType.KNIGHT,
    7 to PieceType.ROOK,
)

@Composable
fun BoardSetupPuzzleScreen(
    progressRepo: AcademyProgressRepository,
    audio: BoardAudioFeedback,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var placed by remember { mutableStateOf<Map<Int, PieceType>>(emptyMap()) }
    var selectedType by remember { mutableStateOf<PieceType?>(PieceType.ROOK) }
    var mistakes by remember { mutableIntStateOf(0) }
    var coachTip by remember {
        mutableStateOf("Place the Ivory Royal Team on Row 1! Hint: Elephants go in the corners, and Queen loves her own light square (d1)!")
    }

    val remainingCounts = remember(placed) {
        val placedValues = placed.values.groupingBy { it }.eachCount()
        mapOf(
            PieceType.ROOK to 2 - (placedValues[PieceType.ROOK] ?: 0),
            PieceType.KNIGHT to 2 - (placedValues[PieceType.KNIGHT] ?: 0),
            PieceType.BISHOP to 2 - (placedValues[PieceType.BISHOP] ?: 0),
            PieceType.QUEEN to 1 - (placedValues[PieceType.QUEEN] ?: 0),
            PieceType.KING to 1 - (placedValues[PieceType.KING] ?: 0),
        )
    }

    val isComplete = placed.size == 8

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        val isLandscape = maxWidth > maxHeight

        @Composable
        fun SetupBoardPane(paneModifier: Modifier) {
            BoxWithConstraints(
                modifier = paneModifier,
                contentAlignment = Alignment.Center,
            ) {
                val side = min(maxWidth, maxHeight)
                Surface(
                    modifier = Modifier.size(side).aspectRatio(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = StorybookWood,
                    shadowElevation = 6.dp,
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(6.dp).clip(RoundedCornerShape(10.dp)),
                    ) {
                        for (row in 7 downTo 0) {
                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                for (col in 0 until 8) {
                                    val isLight = (row + col) % 2 == 1
                                    val isTargetRow = row == 0
                                    val pieceOnSquare = when {
                                        row == 1 -> Piece(PieceColor.WHITE, PieceType.PAWN)
                                        row == 6 -> Piece(PieceColor.BLACK, PieceType.PAWN)
                                        row == 7 -> Piece(PieceColor.BLACK, EXPECTED_BACK_RANK.getValue(col))
                                        row == 0 -> placed[col]?.let { Piece(PieceColor.WHITE, it) }
                                        else -> null
                                    }
                                    val canPlaceHere = isTargetRow && pieceOnSquare == null && selectedType != null

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .background(
                                                when {
                                                    canPlaceHere -> SafeEmerald.copy(alpha = 0.35f)
                                                    isLight -> WarmSand
                                                    else -> MeadowGreen
                                                },
                                            )
                                            .clickable(enabled = canPlaceHere) {
                                                val chosen = selectedType ?: return@clickable
                                                if (EXPECTED_BACK_RANK[col] == chosen) {
                                                    audio.playSound(SoundEffect.MOVE)
                                                    val nextPlaced = placed + (col to chosen)
                                                    placed = nextPlaced
                                                    coachTip = "Spot on! ${chosen.kidName} belongs on ${Square(0, col).toAlgebraic()}!"
                                                    val nextRemaining = PieceType.entries.firstOrNull { t ->
                                                        t != PieceType.PAWN && (nextPlaced.values.count { it == t } < if (t == PieceType.QUEEN || t == PieceType.KING) 1 else 2)
                                                    }
                                                    selectedType = nextRemaining
                                                    if (nextPlaced.size == 8) {
                                                        audio.playSound(SoundEffect.VICTORY)
                                                        val stars = when {
                                                            mistakes <= 1 -> 3
                                                            mistakes <= 3 -> 2
                                                            else -> 1
                                                        }
                                                        progressRepo.recordBoardSetupStars(stars)
                                                    }
                                                } else {
                                                    mistakes++
                                                    audio.playSound(SoundEffect.OOPS)
                                                    coachTip = when (chosen) {
                                                        PieceType.QUEEN -> "Remember: Queen loves her own color (light square d1)!"
                                                        PieceType.KING -> "The Lion King stands right next to the Queen on e1!"
                                                        PieceType.ROOK -> "Elephants guard the far corners (a1 and h1)!"
                                                        PieceType.KNIGHT -> "Horses stand right next to the corner Elephants (b1 and g1)!"
                                                        PieceType.BISHOP -> "Wizards stand beside the Royal Couple (c1 and f1)!"
                                                        PieceType.PAWN -> ""
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (pieceOnSquare != null) {
                                            ChessPieceArt(piece = pieceOnSquare, modifier = Modifier.fillMaxSize(0.84f))
                                        }
                                        if (row == 0) {
                                            Text(
                                                text = "${'a' + col}1",
                                                fontSize = 8.sp,
                                                color = if (isLight) StorybookWood.copy(alpha = 0.55f) else WarmSand.copy(alpha = 0.7f),
                                                modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp),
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

        @Composable
        fun PieceTrayRow() {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN, PieceType.KING).forEach { type ->
                    val left = remainingCounts[type] ?: 0
                    val isSelected = selectedType == type && left > 0
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = left > 0) { selectedType = type },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (left > 0) MaterialTheme.colorScheme.surface else Color.Gray.copy(alpha = 0.15f),
                        ),
                        border = if (isSelected) BorderStroke(2.dp, SunnyGold) else null,
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            ChessPieceArt(piece = Piece(PieceColor.WHITE, type), modifier = Modifier.size(34.dp))
                            Text("${type.kidName} ($left)", fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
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
                SetupBoardPane(Modifier.weight(1f).fillMaxSize())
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
                        Text("Build the Kingdom Board!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(
                            onClick = {
                                placed = emptyMap()
                                mistakes = 0
                                selectedType = PieceType.ROOK
                                coachTip = "Fresh board! Hint: White square (h1) goes on the bottom-right!"
                            },
                        ) { Text("Reset", fontSize = 12.sp) }
                    }
                    PieceTrayRow()
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SunnyGold.copy(alpha = 0.5f)),
                    ) {
                        Text(text = coachTip, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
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
                        text = "Build the Kingdom Board!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    TextButton(
                        onClick = {
                            placed = emptyMap()
                            mistakes = 0
                            selectedType = PieceType.ROOK
                            coachTip = "Fresh board! Hint: White square (h1) goes on the bottom-right!"
                        },
                    ) {
                        Text("Reset", fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                SetupBoardPane(Modifier.weight(1f).fillMaxWidth())

                Spacer(modifier = Modifier.height(8.dp))

                PieceTrayRow()

                Spacer(modifier = Modifier.height(8.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SunnyGold.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = coachTip,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        }
    }

    if (isComplete) {
        val stars = when {
            mistakes <= 1 -> 3
            mistakes <= 3 -> 2
            else -> 1
        }
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Board Ready! ${"★".repeat(stars)}", fontWeight = FontWeight.Bold) },
            text = { Text("You set up the entire Royal Kingdom with only $mistakes oopsie(s)!") },
            confirmButton = {
                Button(onClick = onBackClick) {
                    Text("Back to Academy")
                }
            },
        )
    }
}
