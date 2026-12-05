package com.sonlet.voiceinput

/**
 * 宿主提供给 SDK 的模型位置。SDK 不解析清单、不下载,只负责按这里给的东西装载。
 */
sealed interface VoiceInputModel {
    /** 模型在宿主 APK 的 assets 里 */
    data class Bundled(val modelAsset: String, val tokensAsset: String) : VoiceInputModel

    /** 模型在文件系统里(私有目录、已下载的副本、或宿主自己解包的结果) */
    data class Files(val modelPath: String, val tokensPath: String) : VoiceInputModel

    /** 现在拿不到(未下载/未授权/校验失败);[reason] 只用于宿主自己展示 */
    data class Unavailable(val reason: String) : VoiceInputModel
}
