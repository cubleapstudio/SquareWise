package com.chesscub.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.chesscub.app.audio.AndroidSoundAndVoiceManager
import com.chesscub.app.feature.academy.AcademyMapScreen
import com.chesscub.app.feature.academy.AcademyQuestScreen
import com.chesscub.app.feature.academy.BoardSetupPuzzleScreen
import com.chesscub.app.feature.board.ChessBoardRoute
import com.chesscub.app.feature.board.ChessBoardViewModel
import com.chesscub.app.feature.bots.BotSetupScreen
import com.chesscub.app.feature.settings.KingdomPassScreen
import com.chesscub.app.ui.main.MainScreen
import com.chesscub.data.AcademyProgressRepository
import com.chesscub.data.LocalPlayBillingPreview
import com.chesscub.engine.PieceColor
import com.chesscub.engine.ai.BotPlayStyle
import com.chesscub.engine.ai.BotRoster
import com.chesscub.engine.ai.PieceHandicap
import kotlinx.coroutines.delay

@Composable
fun MainNavigation() {
    val backStack = rememberNavBackStack(Main)
    var showSplash by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(showSplash) {
        if (showSplash) {
            delay(1650L)
            showSplash = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
                entry<AcademyMap> {
                    val context = LocalContext.current
                    val progressRepo = remember(context) { AcademyProgressRepository(context) }
                    AcademyMapScreen(
                        progressRepo = progressRepo,
                        onBackClick = { backStack.removeLastOrNull() },
                        onOpenBoardSetup = { backStack.add(BoardSetupPuzzle) },
                        onOpenQuest = { qId -> backStack.add(AcademyQuest(qId)) },
                    )
                }
                entry<AcademyQuest> { key ->
                    val context = LocalContext.current
                    val progressRepo = remember(context) { AcademyProgressRepository(context) }
                    val audioManager = remember(context) { AndroidSoundAndVoiceManager(context) }
                    AcademyQuestScreen(
                        questId = key.questId,
                        progressRepo = progressRepo,
                        audio = audioManager,
                        onBackClick = { backStack.removeLastOrNull() },
                        onOpenQuest = { nextId ->
                            backStack.removeLastOrNull()
                            backStack.add(AcademyQuest(nextId))
                        },
                    )
                }
                entry<BoardSetupPuzzle> {
                    val context = LocalContext.current
                    val progressRepo = remember(context) { AcademyProgressRepository(context) }
                    val audioManager = remember(context) { AndroidSoundAndVoiceManager(context) }
                    BoardSetupPuzzleScreen(
                        progressRepo = progressRepo,
                        audio = audioManager,
                        onBackClick = { backStack.removeLastOrNull() },
                    )
                }
                entry<KingdomPass> {
                    val context = LocalContext.current
                    val progressRepo = remember(context) { AcademyProgressRepository(context) }
                    val billing = remember(progressRepo) { LocalPlayBillingPreview(progressRepo) }
                    KingdomPassScreen(
                        progressRepo = progressRepo,
                        billingGateway = billing,
                        onBackClick = { backStack.removeLastOrNull() },
                    )
                }
            },
        )

        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(animationSpec = tween(350)),
        ) {
            Image(
                painter = painterResource(id = R.drawable.loading_splash),
                contentDescription = "Chess Cub Loading Screen",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { showSplash = false },
            )
        }
    }
}
