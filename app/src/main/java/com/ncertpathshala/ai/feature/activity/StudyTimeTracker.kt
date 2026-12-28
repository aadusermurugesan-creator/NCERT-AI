package com.ncertpathshala.ai.feature.activity

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

private const val SAVE_EVERY_MILLIS = 15_000L

/** Counts time while [studying] and the app is in the foreground. */
@Composable
fun TrackStudyTime(studying: Boolean, onTime: (Int) -> Unit) {
    val owner = LocalLifecycleOwner.current
    val report by rememberUpdatedState(onTime)
    LaunchedEffect(studying, owner) {
        if (!studying) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = SystemClock.elapsedRealtime()
            fun flush() {
                val seconds = ((SystemClock.elapsedRealtime() - last) / 1000).toInt()
                if (seconds > 0) {
                    report(seconds)
                    last += seconds * 1000L
                }
            }
            try {
                while (true) {
                    delay(SAVE_EVERY_MILLIS)
                    flush()
                }
            } finally {
                flush()
            }
        }
    }
}
