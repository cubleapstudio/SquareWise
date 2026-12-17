package com.chesscub.app.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.chesscub.app.theme.ChessCubTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Instrumented UI tests for [ChessCubHomeContent]. */
class MainScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun homeButtons_areDisplayed_andClickable() {
        var academyClicked = false
        var botsClicked = false
        var passAndPlayClicked = false

        composeTestRule.setContent {
            ChessCubTheme {
                ChessCubHomeContent(
                    onPlayPassAndPlay = { passAndPlayClicked = true },
                    onPlayVsBot = { botsClicked = true },
                    onOpenAcademy = { academyClicked = true },
                    onOpenParents = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Chess Cub").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_cub_academy").performClick()
        composeTestRule.onNodeWithTag("btn_play_vs_bot").performClick()
        composeTestRule.onNodeWithTag("btn_pass_and_play").performClick()

        assertTrue(academyClicked)
        assertTrue(botsClicked)
        assertTrue(passAndPlayClicked)
    }
}
