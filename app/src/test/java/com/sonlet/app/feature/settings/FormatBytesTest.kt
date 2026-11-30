package com.sonlet.app.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatBytesTest {
    @Test
    fun zeroIsPlain() = assertEquals("0 B", formatBytes(0))

    @Test
    fun kilobytesKeepOneDecimal() = assertEquals("308.5 KB", formatBytes(315_894))

    @Test
    fun modelSizeRendersAsMegabytes() = assertEquals("228.2 MB", formatBytes(239_233_841))

    @Test
    fun bytesBelowOneKilobyteStayInteger() = assertEquals("512 B", formatBytes(512))
}
