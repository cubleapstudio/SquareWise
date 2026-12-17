package com.chesscub.app.ui.main

import com.chesscub.app.data.DataRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainScreenViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_emitsSuccessAfterRepositoryEmission() = runTest {
        val viewModel = MainScreenViewModel(FakeSuccessRepository())
        val state = viewModel.uiState.drop(0).first { it !is MainScreenUiState.Loading }
        assertTrue(state is MainScreenUiState.Success)
        assertEquals(listOf("Sample"), (state as MainScreenUiState.Success).data)
    }

    @Test
    fun uiState_emitsErrorWhenRepositoryThrows() = runTest {
        val viewModel = MainScreenViewModel(FakeErrorRepository())
        val state = viewModel.uiState.first { it !is MainScreenUiState.Loading }
        assertTrue(state is MainScreenUiState.Error)
        assertEquals("boom", (state as MainScreenUiState.Error).throwable.message)
    }
}

private class FakeSuccessRepository : DataRepository {
    override val data: Flow<List<String>> = flow { emit(listOf("Sample")) }
}

private class FakeErrorRepository : DataRepository {
    override val data: Flow<List<String>> = flow { throw IllegalStateException("boom") }
}
