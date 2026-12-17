package com.chesscub.app.feature.academy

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesscub.app.feature.board.ChessPieceArt
import com.chesscub.app.theme.SafeEmerald
import com.chesscub.app.theme.SunnyGold
import com.chesscub.data.AcademyProgressRepository
import com.chesscub.engine.AcademyWorld
import com.chesscub.engine.CubAcademyCurriculum
import com.chesscub.engine.Piece
import com.chesscub.engine.PieceColor
import com.chesscub.engine.PieceType
import com.chesscub.engine.QuestDefinition

@Composable
fun AcademyMapScreen(
    progressRepo: AcademyProgressRepository,
    onBackClick: () -> Unit,
    onOpenBoardSetup: () -> Unit,
    onOpenQuest: (String) -> Unit,
    onRequirePass: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val progress by progressRepo.progress.collectAsStateWithLifecycle()
    val maxStars = CubAcademyCurriculum.worlds.sumOf { it.quests.size * 3 } + 3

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
                text = "Cub Academy",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SunnyGold.copy(alpha = 0.25f),
            ) {
                Text(
                    text = "★ ${progress.totalStars} / $maxStars",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Board Setup Mini-Game Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenBoardSetup)
                    .testTag("card_board_setup"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, SunnyGold),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChessPieceArt(
                        piece = Piece(PieceColor.WHITE, PieceType.QUEEN),
                        modifier = Modifier.size(46.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Build the Kingdom Board!",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Learn how to set up every piece & \"Queen on her own color\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                        )
                    }
                    StarBadge(stars = progress.boardSetupStars)
                }
            }

            CubAcademyCurriculum.worlds.forEach { world ->
                val isUnlocked = world.isFree || progress.kingdomPassUnlocked
                WorldSectionCard(
                    world = world,
                    isUnlocked = isUnlocked,
                    questStars = progress.questStars,
                    onQuestClick = { qId ->
                        if (isUnlocked) onOpenQuest(qId) else onRequirePass()
                    },
                )
            }
        }
    }
}

@Composable
private fun WorldSectionCard(
    world: AcademyWorld,
    isUnlocked: Boolean,
    questStars: Map<String, Int>,
    onQuestClick: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.22f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ChessPieceArt(
                    piece = Piece(PieceColor.WHITE, world.iconPiece),
                    modifier = Modifier.size(38.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(world.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        world.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isUnlocked) SafeEmerald.copy(alpha = 0.18f) else SunnyGold.copy(alpha = 0.22f),
                ) {
                    Text(
                        text = when {
                            world.isFree -> "FREE"
                            isUnlocked -> "UNLOCKED"
                            else -> "LOCKED"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                world.quests.forEach { quest ->
                    QuestRowItem(
                        quest = quest,
                        stars = questStars[quest.id] ?: 0,
                        onClick = { onQuestClick(quest.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestRowItem(
    quest: QuestDefinition,
    stars: Int,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("quest_${quest.id}"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.2f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${quest.order}. ${quest.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${quest.initialBoard.dimensions.rows}x${quest.initialBoard.dimensions.cols} board",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                )
            }
            StarBadge(stars = stars)
        }
    }
}

@Composable
private fun StarBadge(stars: Int) {
    val text = buildString {
        repeat(stars) { append("★") }
        repeat(3 - stars) { append("☆") }
    }
    Text(
        text = text,
        color = if (stars > 0) SunnyGold else Color.Gray.copy(alpha = 0.55f),
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
    )
}
