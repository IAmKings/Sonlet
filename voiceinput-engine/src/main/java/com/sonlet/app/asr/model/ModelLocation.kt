package com.sonlet.app.asr.model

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
        val handle: AutoCloseable?,
    ) : ModelLocation
}

/** 定位结果三态:可用 / 需要先下载 / 失败 */
sealed interface ModelLocationResult {
    data class Ready(val location: ModelLocation) : ModelLocationResult

    data object NeedsDownload : ModelLocationResult

    /** 还没决定模型放哪(或共享目录授权已失效),需要先让用户选一次 */
    data object NeedsStorage : ModelLocationResult

    data class Failed(val reason: String) : ModelLocationResult
}

/** 模型定位入口;实现按分发方式选择(bundled / managed) */
fun interface ModelLocator {
    suspend fun locate(): ModelLocationResult
}
