package com.sonlet.app.asr.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelInstallFailureTest {

    @Test
    fun recognisesMeteredBlock() {
        assertTrue(isMeteredDownloadBlocked("NETWORK_DISALLOWED"))
        assertTrue(isMeteredDownloadBlocked("Failed: network_disallowed"))
    }

    @Test
    fun otherFailuresAreNotMeteredBlocks() {
        assertFalse(isMeteredDownloadBlocked("TRANSFER_FAILED"))
        assertFalse(isMeteredDownloadBlocked("HASH_MISMATCH"))
    }
}
