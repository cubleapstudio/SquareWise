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
import com.chesscub.engine.LearningCurriculum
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
    modifier: Modifier = Modifier,
) {
    val progress by progressRepo.progress.collectAsStateWithLifecycle()
    val dueReviews by progressRepo.dueSpacedReviews.collectAsStateWithLifecycle()
    val maxStars = LearningCurriculum.worlds.sumOf { it.quests.size * 3 } + 3
    val recommendedQuest = LearningCurriculum.worlds
        .asSequence()
        .flatMap { it.quests.asSequence() }
        .firstOrNull { (progress.questStars[it.id] ?: 0) < 3 }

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
                text = "Learning Path",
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
            recommendedQuest?.let { quest ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenQuest(quest.id) }
                        .testTag("card_recommended_quest"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Recommended next",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = quest.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = quest.hintText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (dueReviews.isNotEmpty()) {
                Text(
                    text = "Spaced reviews",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp),
                )
                dueReviews.forEachIndexed { index, dueReview ->
                    val dueQuest = LearningCurriculum.findQuestById(dueReview.motifId)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                dueQuest?.let { onOpenQuest(it.id) }
                            }
                            .testTag("card_due_spaced_review_$index"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Ready to retrain",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = dueQuest?.title ?: "Missed lesson checkpoint",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Due checkpoint ${index + 1} of ${dueReviews.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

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
                            text = "Board fundamentals",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Set up the board correctly and reinforce piece placement",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                        )
                    }
                    StarBadge(stars = progress.boardSetupStars)
                }
            }

            LearningCurriculum.worlds.forEach { world ->
                WorldSectionCard(
                    world = world,
                    questStars = progress.questStars,
                    onQuestClick = onOpenQuest,
                )
            }
        }
    }
}

@Composable
private fun WorldSectionCard(
    world: AcademyWorld,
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
