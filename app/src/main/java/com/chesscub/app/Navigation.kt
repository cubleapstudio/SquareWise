package com.chesscub.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.chesscub.app.feature.academy.AcademyMapScreen
import com.chesscub.app.feature.academy.AcademyQuestScreen
import com.chesscub.app.feature.academy.BoardSetupPuzzleScreen
import com.chesscub.app.feature.board.ChessBoardRoute
import com.chesscub.app.feature.board.ChessBoardViewModel
import com.chesscub.app.feature.bots.BotSetupScreen
import com.chesscub.app.feature.review.ReviewHistoryScreen
import com.chesscub.app.feature.review.GameReviewScreen
import com.chesscub.app.ui.main.MainScreen
import com.chesscub.data.AppSettings
import com.chesscub.engine.PieceColor
import com.chesscub.engine.ai.BotPlayStyle
import com.chesscub.engine.ai.BotRoster
import com.chesscub.engine.ai.PieceHandicap
import kotlinx.coroutines.delay
import com.chesscub.app.accessibility.rememberReducedMotion

@Composable
fun MainNavigation() {
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext as ChessLabApplication }
    val settings by app.settingsRepository.settings.collectAsState(initial = AppSettings())
    val backStack = rememberNavBackStack(Main)
    var showSplash by rememberSaveable { mutableStateOf(true) }

    Box(modifier = Modifier.fillMaxSize()) {
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            entryProvider = entryProvider {
                entry<Main> {
                    MainScreen(
                        onItemClick = { navKey -> backStack.add(navKey) },
                        modifier = Modifier.safeDrawingPadding().padding(16.dp),
                        playerElo = settings.playerElo,
                        ratedGamesPlayed = settings.ratedGamesPlayed,
                        ratedWins = settings.ratedWins,
                        ratedDraws = settings.ratedDraws,
                        ratedLosses = settings.ratedLosses,
                    )
                }
                entry<PassAndPlay> {
                    val boardViewModel: ChessBoardViewModel = viewModel(key = "pass_and_play") {
                        ChessBoardViewModel(
                            audio = app.audioManager,
                            settingsRepository = app.settingsRepository,
                            progressRepository = app.progressRepository,
                        )
                    }
                    ChessBoardRoute(
                        viewModel = boardViewModel,
                        onBackClick = { backStack.removeLastOrNull() },
                    )
                }
                entry<BotSetup> {
                    BotSetupScreen(
                        onBackClick = { backStack.removeLastOrNull() },
                        playerElo = settings.playerElo,
                        onStartMatch = { botId, humanColor, handicap, useCustom, customElo, depth, blunder, style ->
                            backStack.add(
                                PlayVsBot(
                                    botId = botId,
                                    humanColorName = humanColor.name,
                                    handicapName = handicap.name,
                                    useCustomLab = useCustom,
                                    customElo = customElo,
                                    customDepth = depth,
                                    customBlunder = blunder,
                                    customStyleName = style.name,
                                ),
                            )
                        },
                    )
                }
                entry<PlayVsBot> { key ->
                    val baseBot = BotRoster.ALL_BOTS.firstOrNull { it.id == key.botId } ?: BotRoster.SLEEPY_TURTLE
                    val effectiveBot = if (key.useCustomLab) {
                            baseBot.copy(
                                name = "Custom (${key.customElo} ELO)",
                                approxElo = key.customElo,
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
                        val vmKey = "${key.botId}_${key.humanColorName}_${key.handicapName}_${key.useCustomLab}_${key.customElo}_${key.customDepth}_${key.customBlunder}_${key.customStyleName}"
                        val boardViewModel: ChessBoardViewModel = viewModel(key = vmKey) {
                            ChessBoardViewModel(
                                audio = app.audioManager,
                                botProfile = effectiveBot,
                                humanColor = humanColor,
                                handicap = handicap,
                                settingsRepository = app.settingsRepository,
                                progressRepository = app.progressRepository,
                            )
                        }
                    ChessBoardRoute(
                        viewModel = boardViewModel,
                        onBackClick = { backStack.removeLastOrNull() },
                    )
                }
                entry<AcademyMap> {
                    AcademyMapScreen(
                        progressRepo = app.progressRepository,
                        onBackClick = { backStack.removeLastOrNull() },
                        onOpenBoardSetup = { backStack.add(BoardSetupPuzzle) },
                        onOpenQuest = { qId -> backStack.add(AcademyQuest(qId)) },
                    )
                }
                entry<AcademyQuest> { key ->
                    AcademyQuestScreen(
                            questId = key.questId,
                            progressRepo = app.progressRepository,
                            audio = app.audioManager,
                            onBackClick = { backStack.removeLastOrNull() },
                            onOpenQuest = { nextId ->
                                backStack.removeLastOrNull()
                                backStack.add(AcademyQuest(nextId))
                            },
                        )
                }
                entry<BoardSetupPuzzle> {
                    BoardSetupPuzzleScreen(
                        progressRepo = app.progressRepository,
                        audio = app.audioManager,
                        onBackClick = { backStack.removeLastOrNull() },
                    )
                }
                entry<ReviewHistory> {
                    ReviewHistoryScreen(
                        progressRepo = app.progressRepository,
                        onBackClick = { backStack.removeLastOrNull() },
                        onOpenGame = { gameId -> backStack.add(GameReview(gameId)) },
                    )
                }
                entry<GameReview> { key ->
                    GameReviewScreen(
                        progressRepo = app.progressRepository,
                        gameId = key.gameId,
                        onBackClick = { backStack.removeLastOrNull() },
                    )
                }
            },
        )

        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(animationSpec = tween(350)),
        ) {
            LoadingSplashOverlay(onFinished = { showSplash = false })
        }
    }
}

@Composable
private fun LoadingSplashOverlay(
    onFinished: () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    val reducedMotion = rememberReducedMotion()

    LaunchedEffect(Unit) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
            )
            delay(120L)
        }
        onFinished()
    }

    val p = progress.value
    val statusText = when {
        p < 0.40f -> "Preparing board..."
        p < 0.85f -> "Loading analysis tools..."
        else -> "Ready"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF10151B))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            ),
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "SQUAREWISE",
                color = Color(0xFFE6EDF3),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "CHESS LABORATORY",
                color = Color(0xFF9FB0C3),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.sp,
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 48.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xFF1B232D)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(p.coerceIn(0.03f, 1f))
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF245B8C), Color(0xFF4C88B9)),
                            ),
                        ),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = statusText,
                color = Color(0xFF9FB0C3),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.4.sp,
            )
        }
    }
}
