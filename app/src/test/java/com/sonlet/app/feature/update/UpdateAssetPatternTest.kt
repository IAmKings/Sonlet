package com.sonlet.app.feature.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateAssetPatternTest {

    private val bundled = "Sonlet-0.1.14-bundled-arm64-v8a.apk"
    private val managed = "Sonlet-0.1.14-managed-arm64-v8a.apk"

    @Test
    fun bundledPatternMatchesOnlyBundledAsset() {
        val pattern = apkAssetPatternFor("bundled")
        assertTrue(pattern.containsMatchIn(bundled))
        assertFalse("managed 用户不该拿到 bundled 包", pattern.containsMatchIn(managed))
    }

    @Test
    fun managedPatternMatchesOnlyManagedAsset() {
        val pattern = apkAssetPatternFor("managed")
        assertTrue(pattern.containsMatchIn(managed))
        assertFalse("bundled 用户不该拿到 managed 包", pattern.containsMatchIn(bundled))
    }

    @Test
    fun patternIgnoresCaseOfAssetName() {
        val pattern = apkAssetPatternFor("managed")
        assertTrue(pattern.containsMatchIn("Sonlet-0.1.14-MANAGED-arm64-v8a.APK"))
    }

    @Test
    fun patternDoesNotMatchOtherArchitectures() {
        assertFalse(apkAssetPatternFor("managed").containsMatchIn("Sonlet-0.1.14-managed-x86_64.apk"))
    }
}
