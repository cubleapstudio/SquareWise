package com.chesscub.app.feature.board

import com.chesscub.app.audio.BoardAudioFeedback
import com.chesscub.app.audio.SoundEffect
import com.chesscub.engine.GameStatus
import com.chesscub.engine.PieceColor
import com.chesscub.engine.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class RecordingAudioFeedback : BoardAudioFeedback {
    val played = mutableListOf<SoundEffect>()
    val spoken = mutableListOf<String>()

    override fun playSound(effect: SoundEffect): Int {
        played.add(effect)
        return played.size
    }

    override fun stopStream(streamId: Int) = Unit

    override fun speakHint(text: String) {
        spoken.add(text)
    }

    override fun release() = Unit
}

class ChessBoardViewModelTest {

    @Test
    fun `tap to select and move updates board, plays sound, and supports undo`() {
        val audio = RecordingAudioFeedback()
        val vm = ChessBoardViewModel(audio)

        // Tap White pawn at e2
        vm.onSquareTapped(Square.fromAlgebraic("e2"))
        assertEquals(Square.fromAlgebraic("e2"), vm.uiState.value.selectedSquare)
        assertTrue(Square.fromAlgebraic("e4") in vm.uiState.value.legalMovesForSelected)

        // Tap destination e4
        vm.onSquareTapped(Square.fromAlgebraic("e4"))
        assertNull(vm.uiState.value.selectedSquare)
        assertEquals(PieceColor.BLACK, vm.uiState.value.board.sideToMove)
        assertEquals(1, vm.uiState.value.moveCount)
        assertTrue(vm.uiState.value.canUndo)
        assertEquals(listOf(SoundEffect.MOVE), audio.played)

        // Undo restores initial state
        vm.onUndo()
        assertEquals(PieceColor.WHITE, vm.uiState.value.board.sideToMove)
        assertEquals(0, vm.uiState.value.moveCount)
        assertFalse(vm.uiState.value.canUndo)
    }

    @Test
    fun `fools mate triggers checkmate status and victory sound`() {
        val audio = RecordingAudioFeedback()
        val vm = ChessBoardViewModel(audio)

        vm.onDragMove(Square.fromAlgebraic("f2"), Square.fromAlgebraic("f3"))
        vm.onDragMove(Square.fromAlgebraic("e7"), Square.fromAlgebraic("e5"))
        vm.onDragMove(Square.fromAlgebraic("g2"), Square.fromAlgebraic("g4"))
        vm.onDragMove(Square.fromAlgebraic("d8"), Square.fromAlgebraic("h4"))

        assertEquals(GameStatus.Checkmate(PieceColor.BLACK), vm.uiState.value.status)
        assertEquals(SoundEffect.VICTORY, audio.played.last())
    }

    @Test
    fun `hint highlights a move and toggles training wheels independently`() {
        val vm = ChessBoardViewModel()
        vm.onToggleTrainingWheels(PieceColor.BLACK)
        assertTrue(vm.uiState.value.whiteTrainingWheels)
        assertFalse(vm.uiState.value.blackTrainingWheels)

        vm.onHintRequested()
        assertNotNull(vm.uiState.value.hintedMove)
        assertNotNull(vm.uiState.value.selectedSquare)
    }
}
