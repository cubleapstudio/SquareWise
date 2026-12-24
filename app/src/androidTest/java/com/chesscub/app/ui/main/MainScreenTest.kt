package com.chesscub.app.ui.main

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.chesscub.app.theme.ChessLabTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Instrumented UI tests for [ChessLabHomeContent]. */
class MainScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun homeButtons_areDisplayed_andClickable() {
        var academyClicked = false
        var botsClicked = false
        var passAndPlayClicked = false
        var reviewClicked = false

        composeTestRule.setContent {
            ChessLabTheme {
                ChessLabHomeContent(
                    onPlayPassAndPlay = { passAndPlayClicked = true },
                    onPlayVsBot = { botsClicked = true },
                    onOpenAcademy = { academyClicked = true },
                    onOpenReview = { reviewClicked = true },
                )
            }
        }

        composeTestRule.onNodeWithText("SquareWise").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_learning_path").performClick()
        composeTestRule.onNodeWithTag("btn_practice_engine").performClick()
        composeTestRule.onNodeWithTag("btn_play_match").performClick()
        composeTestRule.onNodeWithTag("btn_review_history").performClick()

        assertTrue(academyClicked)
        assertTrue(botsClicked)
        assertTrue(passAndPlayClicked)
        assertTrue(reviewClicked)
    }
}
