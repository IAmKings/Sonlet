package com.sonlet.app.feature.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePrefsTest {
    private val hour = 60L * 60 * 1000

    @Test
    fun neverCheckedCountsAsDue() {
        assertTrue(shouldAutoCheck(nowMs = 10 * hour, lastCheckMs = 0L, intervalMs = 6 * hour))
    }

    @Test
    fun checkInsideWindowIsSkipped() {
        assertFalse(shouldAutoCheck(nowMs = 10 * hour, lastCheckMs = 8 * hour, intervalMs = 6 * hour))
    }

    @Test
    fun checkAfterWindowIsDue() {
        assertTrue(shouldAutoCheck(nowMs = 15 * hour, lastCheckMs = 8 * hour, intervalMs = 6 * hour))
    }

    @Test
    fun clockGoingBackwardsDoesNotBlockForever() {
        assertTrue(shouldAutoCheck(nowMs = 2 * hour, lastCheckMs = 9 * hour, intervalMs = 6 * hour))
    }
}
