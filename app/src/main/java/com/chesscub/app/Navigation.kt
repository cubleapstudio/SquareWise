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
import com.chesscub.app.ui.main.MainScreen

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
                val boardViewModel: ChessBoardViewModel = viewModel {
                    ChessBoardViewModel(audio = audioManager)
                }
                ChessBoardRoute(
                    viewModel = boardViewModel,
                    onBackClick = { backStack.removeLastOrNull() },
                )
            }
        },
    )
}
