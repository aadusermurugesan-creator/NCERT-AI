package com.ncertpathshala.ai.domain.repository

import kotlinx.coroutines.flow.Flow

fun interface NetworkMonitor {
    /** Emits each time a network connection becomes available. */
    fun available(): Flow<Unit>
}
