package com.ncertpathshala.ai.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.domain.model.Curriculum

@Composable
fun HomeRoute(
    onOpenLearn: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(uiState = uiState, onOpenLearn = onOpenLearn)
}

/** Stateless dashboard foundation. */
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onOpenLearn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        HomeUiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        is HomeUiState.Ready -> Dashboard(uiState.curriculum, onOpenLearn, modifier)
    }
}

@Composable
private fun Dashboard(
    curriculum: Curriculum,
    onOpenLearn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("screen_home"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.home_welcome), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.tagline), style = MaterialTheme.typography.titleMedium)

        InfoCard(title = stringResource(R.string.home_classes_title)) {
            Text(curriculum.classLevels.joinToString(separator = "  •  "))
        }

        InfoCard(title = stringResource(R.string.home_subjects_title)) {
            curriculum.subjectsByArea.forEach { (area, subjects) ->
                Text(stringResource(area.labelRes), style = MaterialTheme.typography.titleSmall)
                val names = subjects.map { stringResource(it.labelRes) }
                Text(names.joinToString())
            }
        }

        Text(stringResource(R.string.home_foundation_notice))

        Button(onClick = onOpenLearn, modifier = Modifier.testTag("home_open_learn")) {
            Text(stringResource(R.string.home_open_learn))
        }
    }
}

/** A read-only card; it is intentionally not clickable. */
@Composable
private fun InfoCard(title: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}
