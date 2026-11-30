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

    @Test
    fun describeReflectsState() {
        assertEquals("仅本应用", ModelStorageMode.PRIVATE.describe(hasSharedUri = false))
        assertEquals("共享目录", ModelStorageMode.SHARED.describe(hasSharedUri = true))
        assertEquals("未选择", ModelStorageMode.SHARED.describe(hasSharedUri = false))
        assertEquals("未选择", ModelStorageMode.UNSET.describe(hasSharedUri = false))
    }
}
