package com.sonlet.app.feature.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePrefsTest {
    private val hour = 60L * 60 * 1000
    private val DAY = 24 * hour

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
    fun dismissedVersionIsQuietInsideReminderWindow() {
        assertTrue(
            shouldSuppressPrompt(
                dismissedVersion = "0.1.16",
                dismissedAtMs = 1 * DAY,
                currentVersion = "0.1.16",
                nowMs = 2 * DAY,
            ),
        )
    }

    @Test
    fun dismissedVersionComesBackAfterReminderWindow() {
        assertFalse(
            shouldSuppressPrompt(
                dismissedVersion = "0.1.16",
                dismissedAtMs = 1 * DAY,
                currentVersion = "0.1.16",
                nowMs = 5 * DAY,
            ),
        )
    }

    @Test
    fun newVersionIgnoresEarlierDismissal() {
        assertFalse(
            shouldSuppressPrompt(
                dismissedVersion = "0.1.16",
                dismissedAtMs = 1 * DAY,
                currentVersion = "0.1.17",
                nowMs = 2 * DAY,
            ),
        )
    }

    @Test
    fun clockGoingBackwardsDoesNotSuppress() {
        assertFalse(
            shouldSuppressPrompt(
                dismissedVersion = "0.1.16",
                dismissedAtMs = 5 * DAY,
                currentVersion = "0.1.16",
                nowMs = 1 * DAY,
            ),
        )
    }

    @Test
    fun clockGoingBackwardsDoesNotBlockForever() {
        assertTrue(shouldAutoCheck(nowMs = 2 * hour, lastCheckMs = 9 * hour, intervalMs = 6 * hour))
    }
}
