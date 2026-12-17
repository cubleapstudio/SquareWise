package com.chesscub.app.feature.board

import com.chesscub.app.audio.BoardAudioFeedback
import com.chesscub.app.audio.SoundEffect
import com.chesscub.data.CaptureAnimationMode
import com.chesscub.engine.GameStatus
import com.chesscub.engine.PieceColor
import com.chesscub.engine.PieceType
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

    @Test
    fun `capturing a pawn triggers capture theatre event and supports mode toggling and skip`() {
        val audio = RecordingAudioFeedback()
        val vm = ChessBoardViewModel(audio)

        // 1. e4 d5 2. exd5 (Pawn captures Pawn)
        vm.onDragMove(Square.fromAlgebraic("e2"), Square.fromAlgebraic("e4"))
        vm.onDragMove(Square.fromAlgebraic("d7"), Square.fromAlgebraic("d5"))
        vm.onDragMove(Square.fromAlgebraic("e4"), Square.fromAlgebraic("d5"))

        val event = vm.uiState.value.activeCaptureEvent
        assertNotNull(event)
        assertEquals(PieceType.PAWN, event?.attacker?.type)
        assertEquals(PieceType.PAWN, event?.victim?.type)

        vm.onCaptureAnimationFinished()
        assertNull(vm.uiState.value.activeCaptureEvent)

        // Cycle to MAJOR_PIECES_ONLY -> Pawn capture should NOT trigger Capture Theatre
        vm.onCycleCaptureAnimationMode()
        assertEquals(CaptureAnimationMode.MAJOR_PIECES_ONLY, vm.uiState.value.captureAnimationMode)
        vm.onNewGame()
        vm.onDragMove(Square.fromAlgebraic("e2"), Square.fromAlgebraic("e4"))
        vm.onDragMove(Square.fromAlgebraic("d7"), Square.fromAlgebraic("d5"))
        vm.onDragMove(Square.fromAlgebraic("e4"), Square.fromAlgebraic("d5"))
        assertNull(vm.uiState.value.activeCaptureEvent)
    }
}
