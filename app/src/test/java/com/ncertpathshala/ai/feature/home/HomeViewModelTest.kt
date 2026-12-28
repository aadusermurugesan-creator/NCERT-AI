package com.ncertpathshala.ai.feature.home

import com.ncertpathshala.ai.domain.model.Curriculum
import com.ncertpathshala.ai.domain.repository.CurriculumRepository
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val curriculum = Curriculum(classLevels = listOf(6), subjectsByArea = emptyMap())

    private val repository = object : CurriculumRepository {
        override fun observeCurriculum() = flowOf(curriculum)
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun startsLoadingThenShowsRepositoryData() = runTest {
        val viewModel = HomeViewModel(repository)
        assertEquals(HomeUiState.Loading, viewModel.uiState.value)

        val ready = viewModel.uiState.first { it is HomeUiState.Ready }

        assertEquals(HomeUiState.Ready(curriculum), ready)
    }

    @Test
    fun showsErrorThenRecoversOnRetry() = runTest {
        var calls = 0
        val failingOnce = object : CurriculumRepository {
            override fun observeCurriculum() = flow {
                if (++calls == 1) throw IOException("unreadable")
                emit(curriculum)
            }
        }
        val viewModel = HomeViewModel(failingOnce)
        // Keep one subscriber so the retried flow is observed.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        assertEquals(HomeUiState.Error, viewModel.uiState.first { it != HomeUiState.Loading })

        viewModel.retry()

        val ready = viewModel.uiState.first { it is HomeUiState.Ready }
        assertEquals(HomeUiState.Ready(curriculum), ready)
    }
}
