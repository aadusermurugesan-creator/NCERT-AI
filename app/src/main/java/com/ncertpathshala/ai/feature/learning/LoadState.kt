package com.ncertpathshala.ai.feature.learning

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data object Failed : LoadState<Nothing>
    data class Ready<T>(val value: T) : LoadState<T>
}

/** Loads [source], and loads it again each time [retries] changes. */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> ViewModel.loadState(retries: Flow<Int>, source: () -> Flow<T>): StateFlow<LoadState<T>> =
    retries
        .flatMapLatest {
            source()
                .map<T, LoadState<T>> { LoadState.Ready(it) }
                .catch { emit(LoadState.Failed) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoadState.Loading)

/** Runs a change to stored data and raises [failed] if it cannot be saved. */
fun ViewModel.write(failed: MutableStateFlow<Boolean>, block: suspend () -> Unit) {
    viewModelScope.launch {
        try {
            block()
            failed.value = false
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            failed.value = true
        }
    }
}
