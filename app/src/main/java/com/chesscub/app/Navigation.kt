package com.chesscub.app

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.chesscub.app.audio.AndroidSoundAndVoiceManager
import com.chesscub.app.feature.board.ChessBoardRoute
import com.chesscub.app.feature.board.ChessBoardViewModel
import com.chesscub.app.feature.bots.BotSetupScreen
import com.chesscub.app.ui.main.MainScreen
import com.chesscub.engine.PieceColor
import com.chesscub.engine.ai.BotPlayStyle
import com.chesscub.engine.ai.BotRoster
import com.chesscub.engine.ai.PieceHandicap

@Composable
fun MainNavigation() {
    val backStack = rememberNavBackStack(Main)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<Main> {
                MainScreen(
                    onItemClick = { navKey -> backStack.add(navKey) },
                    modifier = Modifier.safeDrawingPadding().padding(16.dp),
                )
            }
            entry<PassAndPlay> {
                val context = LocalContext.current
                val audioManager = remember(context) { AndroidSoundAndVoiceManager(context) }
                val boardViewModel: ChessBoardViewModel = viewModel(key = "pass_and_play") {
                    ChessBoardViewModel(audio = audioManager)
                }
                ChessBoardRoute(
                    viewModel = boardViewModel,
                    onBackClick = { backStack.removeLastOrNull() },
                )
            }
            entry<BotSetup> {
                BotSetupScreen(
                    onBackClick = { backStack.removeLastOrNull() },
                    onStartMatch = { botId, humanColor, handicap, useCustom, depth, blunder, style ->
                        backStack.add(
                            PlayVsBot(
                                botId = botId,
                                humanColorName = humanColor.name,
                                handicapName = handicap.name,
                                useCustomLab = useCustom,
                                customDepth = depth,
                                customBlunder = blunder,
                                customStyleName = style.name,
                            ),
                        )
                    },
                )
            }
            entry<PlayVsBot> { key ->
                val context = LocalContext.current
                val audioManager = remember(context) { AndroidSoundAndVoiceManager(context) }
                val baseBot = BotRoster.ALL_BOTS.firstOrNull { it.id == key.botId } ?: BotRoster.SLEEPY_TURTLE
                val effectiveBot = if (key.useCustomLab) {
                    baseBot.copy(
                        name = "${baseBot.name} (Custom)",
                        searchDepth = key.customDepth,
                        blunderChance = key.customBlunder,
                        playStyle = BotPlayStyle.valueOf(key.customStyleName),
                        mercyFilter = key.customDepth == 1 && key.customBlunder >= 0.4f,
                    )
                } else {
                    baseBot
                }
                val humanColor = PieceColor.valueOf(key.humanColorName)
                val handicap = PieceHandicap.valueOf(key.handicapName)
                val vmKey = "${key.botId}_${key.humanColorName}_${key.handicapName}_${key.useCustomLab}_${key.customDepth}_${key.customBlunder}_${key.customStyleName}"
                val boardViewModel: ChessBoardViewModel = viewModel(key = vmKey) {
                    ChessBoardViewModel(
                        audio = audioManager,
                        botProfile = effectiveBot,
                        humanColor = humanColor,
                        handicap = handicap,
                    )
                }
                ChessBoardRoute(
                    viewModel = boardViewModel,
                    onBackClick = { backStack.removeLastOrNull() },
                )
            }
        },
    )
}
