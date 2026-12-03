package com.sonlet.app.asr.model

import android.content.res.AssetManager
import java.io.InputStream
import kotlin.system.measureTimeMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 随包分发:体积与摘要在 APK assets 里 */
class BundledModelInspector(
    private val assets: AssetManager,
    private val asset: String = AssetModelLocator.MODEL_ASSET,
) : ModelInspector {

    override suspend fun inspect(): ModelInspection = withContext(Dispatchers.IO) {
        val size = runCatching { assets.openFd(asset).use { it.length } }
            .getOrElse { runCatching { countBytes(assets.open(asset)) }.getOrDefault(0L) }
        ModelInspection.Installed(
            distribution = ModelDistribution.BUNDLED,
            sizeBytes = size,
            location = "APK 内置资源",
            digest = null,
        )
    }

    override suspend fun verify(): ModelVerification = withContext(Dispatchers.IO) {
        var actual: String? = null
        val millis = measureTimeMillis {
            actual = runCatching { assets.open(asset).use { digestOf(it) } }.getOrNull()
        }
        compare(actual, millis)
    }

    private fun countBytes(stream: InputStream): Long =
        stream.use { input ->
            var total = 0L
            val buffer = ByteArray(1 shl 16)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
            }
            total
        }
}
