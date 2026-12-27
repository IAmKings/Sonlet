package com.sonlet.app.feature.update

import io.github.releasekite.core.UpdateFailure
import io.github.releasekite.core.UpdateChannel
import io.github.releasekite.core.UpdateInfo
import io.github.releasekite.core.UpdatePhase
import io.github.releasekite.core.UpdateTrigger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateFeedbackTest {

    private val info = UpdateInfo(
        versionName = "0.1.21",
        tagName = "v0.1.21",
        title = "Sonlet 0.1.21",
        notes = "",
        publishedAt = null,
        htmlUrl = "https://example.invalid",
        apkUrl = "https://example.invalid/x.apk",
        apkSizeBytes = 1L,
        sha256 = null,
        sha256Url = null,
        channel = UpdateChannel.STABLE,
    )

    @Test
    fun manualUpToDateShowsConfirmation() {
        assertEquals(
            UpdateToast.UpToDate,
            UpdatePhase.UpToDate(UpdateTrigger.MANUAL, "0.1.20").toastOrNull(),
        )
    }

    @Test
    fun autoUpToDateStaysSilent() {
        assertNull(UpdatePhase.UpToDate(UpdateTrigger.AUTO, "0.1.20").toastOrNull())
    }

    @Test
    fun manualCheckFailureShowsToastButAutoFailureStaysSilent() {
        assertEquals(
            UpdateToast.CheckFailed,
            UpdatePhase.CheckFailed(UpdateTrigger.MANUAL, UpdateFailure.Network).toastOrNull(),
        )
        assertNull(UpdatePhase.CheckFailed(UpdateTrigger.AUTO, UpdateFailure.Network).toastOrNull())
    }

    @Test
    fun installInterruptedAlwaysShowsNextStep() {
        assertEquals(
            UpdateToast.InstallNotCompleted,
            UpdatePhase.InstallNotCompleted(info).toastOrNull(),
        )
    }

    @Test
    fun otherPhasesStaySilent() {
        assertNull(UpdatePhase.Idle.toastOrNull())
        assertNull(UpdatePhase.Checking(UpdateTrigger.MANUAL).toastOrNull())
        assertNull(UpdatePhase.RolloutPending(info, 10).toastOrNull())
    }
}
