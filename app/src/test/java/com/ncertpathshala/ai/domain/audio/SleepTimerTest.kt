package com.ncertpathshala.ai.domain.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepTimerTest {
    private var now = 0L
    private val timer = SleepTimer { now }

    @Test
    fun expiresOnceAfterTheChosenTime() {
        assertFalse(timer.takeExpired())
        timer.start(5)
        now = 299_999
        assertFalse(timer.takeExpired())
        assertEquals(5, timer.minutes.value)
        now = 300_000
        assertTrue(timer.takeExpired())
        assertFalse(timer.takeExpired())
        assertNull(timer.minutes.value)
    }

    @Test
    fun cancellingStopsIt() {
        timer.start(5)
        timer.cancel()
        now = 1_000_000
        assertFalse(timer.takeExpired())
    }
}
