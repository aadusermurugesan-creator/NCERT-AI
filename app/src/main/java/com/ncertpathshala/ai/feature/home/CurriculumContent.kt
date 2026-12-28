package com.ncertpathshala.ai.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ErrorState
import com.ncertpathshala.ai.core.common.LoadingState
import com.ncertpathshala.ai.domain.model.Curriculum

/** Shows loading or error states until the curriculum is available. */
@Composable
fun CurriculumContent(
    viewModel: HomeViewModel = hiltViewModel(),
    content: @Composable (Curriculum) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CurriculumStateContent(uiState, onRetry = viewModel::retry, content = content)
}

/** Stateless half of [CurriculumContent]. */
@Composable
fun CurriculumStateContent(
    uiState: HomeUiState,
    onRetry: () -> Unit,
    content: @Composable (Curriculum) -> Unit,
) {
    when (uiState) {
        HomeUiState.Loading -> LoadingState()
        HomeUiState.Error -> ErrorState(
            message = stringResource(R.string.error_load),
            actionLabel = stringResource(R.string.action_retry),
            onAction = onRetry,
        )

        is HomeUiState.Ready -> content(uiState.curriculum)
    }
}
