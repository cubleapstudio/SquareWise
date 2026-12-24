package com.chesscub.app.ui.main

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.chesscub.app.feature.board.BoardUiState
import com.chesscub.app.feature.board.ChessBoardScreen
import com.chesscub.app.theme.ChessLabTheme
import com.chesscub.engine.ai.AnalysisLine
import com.chesscub.engine.ai.AnalysisStatus
import com.chesscub.engine.ChessBoard
import com.chesscub.engine.StandardChessEngine
import com.chesscub.engine.Square
import org.junit.Rule
import org.junit.Test

class BoardAnalysisTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun analyzeButtonAndCandidatePanelAreDisplayed() {
        val board = ChessBoard.standard()
        val move = StandardChessEngine.generateLegalMoves(board).first {
            it.to == Square.fromAlgebraic("e4")
        }
        var analyzed = false

        composeTestRule.setContent {
            ChessLabTheme {
                ChessBoardScreen(
                    state = BoardUiState(
                        analysisStatus = AnalysisStatus.COMPLETE,
                        analysisLines = listOf(
                            AnalysisLine(
                                move = move,
                                scoreCp = 25,
                                mateIn = null,
                                moves = listOf(move),
                            ),
                        ),
                        analysisDepth = 2,
                    ),
                    onSquareTapped = {},
                    onDragMove = { _, _ -> },
                    onPromotionChosen = {},
                    onDismissPromotion = {},
                    onUndo = {},
                    onHint = {},
                    onAnalyze = { analyzed = true },
                    onCancelAnalysis = {},
                    onAnalysisDepthChanged = {},
                    onNewGame = {},
                    onToggleTrainingWheels = {},
                    onToggleSound = {},
                    onToggleVoice = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("btn_analyze").performClick()
        composeTestRule.onNodeWithText("Candidate lines").assertIsDisplayed()
        composeTestRule.onNodeWithText("D2").assertIsDisplayed()
        assert(analyzed)
    }

    @Test
    fun searchingStateOffersStopControl() {
        composeTestRule.setContent {
            ChessLabTheme {
                ChessBoardScreen(
                    state = BoardUiState(analysisStatus = AnalysisStatus.SEARCHING),
                    onSquareTapped = {},
                    onDragMove = { _, _ -> },
                    onPromotionChosen = {},
                    onDismissPromotion = {},
                    onUndo = {},
                    onHint = {},
                    onAnalyze = {},
                    onCancelAnalysis = {},
                    onAnalysisDepthChanged = {},
                    onNewGame = {},
                    onToggleTrainingWheels = {},
                    onToggleSound = {},
                    onToggleVoice = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Searching depth 3...").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_analyze").assertTextContains("Stop")
    }
}
