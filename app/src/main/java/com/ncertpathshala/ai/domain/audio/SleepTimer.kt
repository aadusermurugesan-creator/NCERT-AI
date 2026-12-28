package com.ncertpathshala.ai.domain.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

val SLEEP_MINUTES = listOf(5, 15, 30, 60)

/**
 * When playback should stop. The playback service checks it, so it keeps working
 * with the app closed. [clock] must be monotonic and count time asleep.
 */
class SleepTimer(private val clock: () -> Long) {
    private val _minutes = MutableStateFlow<Int?>(null)

    /** The chosen duration, or null when the timer is off. */
    val minutes: StateFlow<Int?> = _minutes.asStateFlow()
    private var deadline = 0L

    fun start(minutes: Int) {
        deadline = clock() + minutes * 60_000L
        _minutes.value = minutes
    }

    fun cancel() {
        _minutes.value = null
    }

    /** True once, when the time has passed. */
    fun takeExpired(): Boolean {
        if (_minutes.value == null || clock() < deadline) return false
        cancel()
        return true
    }
}
