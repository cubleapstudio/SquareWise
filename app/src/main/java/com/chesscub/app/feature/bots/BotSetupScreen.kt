package com.chesscub.app.feature.bots

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesscub.app.feature.board.ChessPieceArt
import com.chesscub.app.theme.ChessLabTheme
import com.chesscub.app.theme.SunnyGold
import com.chesscub.engine.EloCalculator
import com.chesscub.engine.Piece
import com.chesscub.engine.PieceColor
import com.chesscub.engine.ai.BotPlayStyle
import com.chesscub.engine.ai.BotProfile
import com.chesscub.engine.ai.BotRoster
import com.chesscub.engine.ai.PieceHandicap
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BotSetupScreen(
    onBackClick: () -> Unit,
    onStartMatch: (
        botId: String,
        humanColor: PieceColor,
        handicap: PieceHandicap,
        useCustomLab: Boolean,
        customElo: Int,
        customDepth: Int,
        customBlunder: Float,
        customStyle: BotPlayStyle,
    ) -> Unit,
    modifier: Modifier = Modifier,
    playerElo: Int = EloCalculator.DEFAULT_PLAYER_ELO,
) {
    var selectedBot by remember { mutableStateOf(BotRoster.SLEEPY_TURTLE) }
    var humanColor by remember { mutableStateOf(PieceColor.WHITE) }
    var handicap by remember { mutableStateOf(PieceHandicap.NONE) }
    var useCustomLab by remember { mutableStateOf(false) }
    var customElo by remember { mutableIntStateOf(selectedBot.approxElo) }
    var customDepth by remember { mutableIntStateOf(selectedBot.searchDepth) }
    var customBlunder by remember { mutableFloatStateOf(selectedBot.blunderChance) }
    var customStyle by remember { mutableStateOf(selectedBot.playStyle) }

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
                text = "Choose Opponent",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = "$playerElo ELO",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BotRoster.ALL_BOTS.forEach { bot ->
                BotPersonaCard(
                    bot = bot,
                    isSelected = selectedBot.id == bot.id,
                    onClick = {
                        selectedBot = bot
                        customElo = bot.approxElo
                        customDepth = bot.searchDepth
                        customBlunder = bot.blunderChance
                        customStyle = bot.playStyle
                    },
                )
            }

            // Piece Handicaps
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Piece Handicap (Level the Field)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PieceHandicap.entries.forEach { item ->
                            FilterChip(
                                selected = handicap == item,
                                onClick = { handicap = item },
                                label = { Text(item.label, fontSize = 12.sp) },
                            )
                        }
                    }
                }
            }

            // Play As Color
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = humanColor == PieceColor.WHITE,
                    onClick = { humanColor = PieceColor.WHITE },
                    label = { Text("Play White (First)") },
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = humanColor == PieceColor.BLACK,
                    onClick = { humanColor = PieceColor.BLACK },
                    label = { Text("Play Black (Second)") },
                    modifier = Modifier.weight(1f),
                )
            }

            // Custom Bot Lab
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = if (useCustomLab) BorderStroke(1.5.dp, SunnyGold) else null,
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Custom Engine",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Tune search depth, error rate, and playing style",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            )
                        }
                        Switch(
                            checked = useCustomLab,
                            onCheckedChange = { wantCustom ->
                                useCustomLab = wantCustom
                            },
                            modifier = Modifier.testTag("switch_custom_lab"),
                        )
                    }

                    if (useCustomLab) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Target ELO: $customElo",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Slider(
                            value = customElo.toFloat(),
                            onValueChange = { raw ->
                                val stepped = ((raw / 50f).roundToInt() * 50).coerceIn(200, 2200)
                                customElo = stepped
                                val preset = EloCalculator.presetForTargetElo(stepped)
                                customDepth = preset.searchDepth
                                customBlunder = preset.blunderChance
                            },
                            valueRange = 200f..2200f,
                            steps = 39,
                            modifier = Modifier.testTag("slider_custom_elo"),
                        )

                        Text("Skill Depth: $customDepth", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Slider(
                            value = customDepth.toFloat(),
                            onValueChange = { customDepth = it.roundToInt().coerceIn(1, 4) },
                            valueRange = 1f..4f,
                            steps = 2,
                        )

                        Text(
                            text = "Error Rate: ${(customBlunder * 100).roundToInt()}%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Slider(
                            value = customBlunder,
                            onValueChange = { customBlunder = it },
                            valueRange = 0f..0.60f,
                        )

                        Text("Play Style", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BotPlayStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = customStyle == style,
                                    onClick = { customStyle = style },
                                    label = { Text(style.label, fontSize = 12.sp) },
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                onStartMatch(
                    selectedBot.id,
                    humanColor,
                    handicap,
                    useCustomLab,
                    customElo,
                    customDepth,
                    customBlunder,
                    customStyle,
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .testTag("btn_start_bot_match"),
            shape = RoundedCornerShape(18.dp),
        ) {
            val buttonLabel = if (useCustomLab) {
                "Start Match vs. Custom ($customElo ELO)"
            } else {
                "Start Match vs. ${selectedBot.name}"
            }
            Text(
                text = buttonLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun BotPersonaCard(
    bot: BotProfile,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("bot_card_${bot.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isSelected) 2.5.dp else 1.dp,
            color = if (isSelected) SunnyGold else Color.Gray.copy(alpha = 0.25f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChessPieceArt(
                piece = Piece(PieceColor.BLACK, bot.avatarPiece),
                modifier = Modifier.size(46.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = bot.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "~${bot.approxElo} ELO",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = bot.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BotSetupScreenPreview() {
    ChessLabTheme {
        BotSetupScreen(
            onBackClick = {},
            onStartMatch = { _, _, _, _, _, _, _, _ -> },
        )
    }
}
