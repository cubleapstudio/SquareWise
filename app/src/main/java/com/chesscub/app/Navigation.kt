package com.chesscub.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
            LoadingSplashOverlay(onFinished = { showSplash = false })
        }
    }
}

@Composable
private fun LoadingSplashOverlay(
    onFinished: () -> Unit,
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
        )
        delay(120L)
        onFinished()
    }

    val p = progress.value
    val statusText = when {
        p < 0.40f -> "Loading... Preparing the Board"
        p < 0.85f -> "Waking up the Elephants & Horses..."
        else -> "Ready to Play!"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            ),
    ) {
        Image(
            painter = painterResource(id = R.drawable.loading_splash),
            contentDescription = "Chess Cub Loading Screen",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Real animated progress bar covering the bottom bar region
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xCC1E2C15), Color(0xEE182410)),
                    ),
                )
                .navigationBarsPadding()
                .padding(horizontal = 36.dp, vertical = 28.dp),
            color = Color.Transparent,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
                    val thumbDp = 32.dp
                    val thumbPx = with(LocalDensity.current) { thumbDp.toPx() }

                    // Track
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp),
                        shape = RoundedCornerShape(99.dp),
                        color = Color(0xFF3A2412),
                        border = BorderStroke(2.dp, Color(0xFF8B5E34)),
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(p.coerceIn(0.04f, 1f))
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF66BB33), Color(0xFF9BE14B)),
                                        ),
                                    ),
                            )
                        }
                    }

                    // Moving cute golden Cub Paw thumb (drawn on top of track)
                    Canvas(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = ((widthPx - thumbPx) * p).toInt(),
                                    y = 0,
                                )
                            }
                            .size(thumbDp),
                    ) {
                        val w = size.width
                        val h = size.height
                        val pawGold = Color(0xFFFFCA3A)
                        val pawPad = Color(0xFFD9822B)
                        val pawOutline = Color(0xFF5A3818)
                        val sw = 2.5f

                        // 4 cute little toe beans
                        val toes = listOf(
                            Offset(w * 0.24f, h * 0.36f) to Size(w * 0.16f, h * 0.20f),
                            Offset(w * 0.41f, h * 0.22f) to Size(w * 0.16f, h * 0.21f),
                            Offset(w * 0.59f, h * 0.22f) to Size(w * 0.16f, h * 0.21f),
                            Offset(w * 0.76f, h * 0.36f) to Size(w * 0.16f, h * 0.20f),
                        )
                        for ((center, sz) in toes) {
                            val topLeft = Offset(center.x - sz.width / 2f, center.y - sz.height / 2f)
                            drawOval(pawGold, topLeft, sz)
                            drawOval(pawOutline, topLeft, sz, style = Stroke(sw))
                            drawOval(
                                pawPad,
                                Offset(topLeft.x + sz.width * 0.25f, topLeft.y + sz.height * 0.28f),
                                Size(sz.width * 0.5f, sz.height * 0.48f),
                            )
                        }

                        // Main paw cushion
                        val mainTopLeft = Offset(w * 0.24f, h * 0.44f)
                        val mainSize = Size(w * 0.52f, h * 0.40f)
                        drawOval(pawGold, mainTopLeft, mainSize)
                        drawOval(pawOutline, mainTopLeft, mainSize, style = Stroke(sw))
                        drawOval(
                            pawPad,
                            Offset(w * 0.35f, h * 0.54f),
                            Size(w * 0.30f, h * 0.22f),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = statusText,
                    color = Color(0xFFFFF8E6),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
