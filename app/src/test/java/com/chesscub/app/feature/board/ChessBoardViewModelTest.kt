package com.chesscub.app.feature.board

import com.chesscub.app.audio.BoardAudioFeedback
import com.chesscub.app.audio.SoundEffect
import com.chesscub.data.CaptureAnimationMode
import com.chesscub.engine.GameStatus
import com.chesscub.engine.PieceColor
import com.chesscub.engine.PieceType
import com.chesscub.engine.Square
import com.chesscub.engine.ai.BotRoster
import com.chesscub.engine.ai.PieceHandicap
import com.chesscub.engine.ai.AnalysisStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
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

@OptIn(ExperimentalCoroutinesApi::class)
class ChessBoardViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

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
        val summary = vm.uiState.value.gameSummary
        assertNotNull(summary)
        assertEquals("d8h4", summary?.turningPoint?.move?.toUci())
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
        assertEquals(SoundEffect.PAWN_BONK, audio.played.last())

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

    @Test
    fun `playing against bot triggers automatic bot reply and undo reverts two plies`() {
        val instantTurtle = BotRoster.SLEEPY_TURTLE.copy(thinkDelayMs = 0L)
        val vm = ChessBoardViewModel(
            audio = RecordingAudioFeedback(),
            botProfile = instantTurtle,
            humanColor = PieceColor.WHITE,
            handicap = PieceHandicap.BOT_NO_QUEEN,
            aiDispatcher = testDispatcher,
        )

        // Verify handicap applied
        assertNull(vm.uiState.value.board[Square.fromAlgebraic("d8")])

        // Player plays e2 -> e4
        vm.onDragMove(Square.fromAlgebraic("e2"), Square.fromAlgebraic("e4"))
        // Bot should reply automatically, bringing moveCount to 2 and turn back to WHITE
        assertEquals(2, vm.uiState.value.moveCount)
        assertEquals(PieceColor.WHITE, vm.uiState.value.board.sideToMove)

        // Undo should revert both plies back to moveCount 0
        vm.onUndo()
        assertEquals(0, vm.uiState.value.moveCount)
        assertEquals(PieceColor.WHITE, vm.uiState.value.board.sideToMove)
    }

    @Test
    fun `castling plays castle sound effect`() {
        val audio = RecordingAudioFeedback()
        val vm = ChessBoardViewModel(audio)

        // 1. e4 e5 2. Nf3 Nc6 3. Bc4 Bc5 4. O-O
        val seq = listOf(
            "e2" to "e4",
            "e7" to "e5",
            "g1" to "f3",
            "b8" to "c6",
            "f1" to "c4",
            "f8" to "c5",
            "e1" to "g1",
        )
        for ((from, to) in seq) {
            vm.onDragMove(Square.fromAlgebraic(from), Square.fromAlgebraic(to))
        }
        assertEquals(SoundEffect.CASTLE, audio.played.last())
    }

    @Test
    fun `analysis completes and move change cancels stale state`() {
        val vm = ChessBoardViewModel(aiDispatcher = testDispatcher)

        vm.onAnalysisDepthChanged(2)
        vm.onAnalyzeRequested()

        assertEquals(AnalysisStatus.COMPLETE, vm.uiState.value.analysisStatus)
        assertTrue(vm.uiState.value.analysisLines.isNotEmpty())

        vm.onAnalyzeRequested()
        vm.onDragMove(Square.fromAlgebraic("e2"), Square.fromAlgebraic("e4"))

        assertTrue(
            vm.uiState.value.analysisStatus == AnalysisStatus.CANCELED ||
                vm.uiState.value.analysisLines.isEmpty(),
        )
    }

    @Test
    fun `analysis depth change resets and cancel marks state canceled`() {
        val vm = ChessBoardViewModel(aiDispatcher = testDispatcher)

        vm.onAnalysisDepthChanged(4)
        assertEquals(4, vm.uiState.value.analysisDepth)
        assertEquals(AnalysisStatus.IDLE, vm.uiState.value.analysisStatus)

        vm.onAnalyzeRequested()
        vm.cancelAnalysis()
        assertEquals(AnalysisStatus.CANCELED, vm.uiState.value.analysisStatus)
        assertTrue(vm.uiState.value.analysisLines.isEmpty())
    }
}
