package com.sonlet.app.asr.model

import com.modelshelf.core.StorageSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelStorageTest {

    @Test
    fun unsetFallsBackToAutoSoPersistedGrantIsRestored() {
        assertTrue(resolveStorageSelection(ModelStorageMode.UNSET, null) is StorageSelection.Auto)
    }

    @Test
    fun privateIsExplicitlyAppPrivate() {
        assertTrue(
            resolveStorageSelection(ModelStorageMode.PRIVATE, null) is StorageSelection.AppPrivate,
        )
    }

    @Test
    fun sharedUsesRememberedTreeUri() {
        val selection = resolveStorageSelection(ModelStorageMode.SHARED, "content://tree/x")
        assertEquals("content://tree/x", (selection as StorageSelection.SharedTree).treeUri)
    }

    @Test
    fun sharedWithoutUriNeedsTheUserToPickAgain() {
        assertNull(resolveStorageSelection(ModelStorageMode.SHARED, null))
        assertNull(resolveStorageSelection(ModelStorageMode.SHARED, "  "))
    }
}
