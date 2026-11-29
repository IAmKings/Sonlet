package com.sonlet.app.asr.model

import java.io.Closeable

/**
 * 模型文件的位置。bundled 走 APK assets,managed 走 ModelShelf 共享库给出的文件路径。
 *
 * managed 的 [OnDisk.handle] 必须在新引擎装载期间保持打开:路径是
 * `/proc/self/fd/<fd>`,关闭 fd 后 native 就读不到了(见 ProcFdModelLoadSpikeTest)。
 */
sealed interface ModelLocation {
    data class Bundled(val modelAsset: String, val tokensAsset: String) : ModelLocation

    data class OnDisk(
        val modelPath: String,
        val tokensPath: String,
        val handle: Closeable?,
    ) : ModelLocation
}

/** 定位结果三态:可用 / 需要先下载 / 失败 */
sealed interface ModelLocationResult {
    data class Ready(val location: ModelLocation) : ModelLocationResult

    data object NeedsDownload : ModelLocationResult

    data class Failed(val reason: String) : ModelLocationResult
}

/** 模型定位入口;实现按分发方式选择(bundled / managed) */
fun interface ModelLocator {
    suspend fun locate(): ModelLocationResult
}

/** 随包分发:模型在 APK assets 里,直接给 assets 路径 */
class AssetModelLocator(
    private val modelAsset: String = MODEL_ASSET,
    private val tokensAsset: String = TOKENS_ASSET,
) : ModelLocator {
    override suspend fun locate(): ModelLocationResult =
        ModelLocationResult.Ready(ModelLocation.Bundled(modelAsset, tokensAsset))

    companion object {
        const val MODEL_ASSET = "sensevoice/model.int8.onnx"
        const val TOKENS_ASSET = "sensevoice/tokens.txt"
    }
}

/**
 * 共享库分发:由 ModelShelf 下载到共享目录后给出 fd。
 *
 * S1 阶段先返回 [ModelLocationResult.NeedsDownload];具体的 openModel 调用、
 * fd 生命周期与 tokens 查找在 S3 接入 ModelShelf 时补齐。
 */
class ShelfModelLocator : ModelLocator {
    override suspend fun locate(): ModelLocationResult = ModelLocationResult.NeedsDownload
}
