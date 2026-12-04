package com.sonlet.app.asr.model

import com.modelshelf.core.ModelRef

/**
 * 共享模型库里的 SenseVoice 包描述。
 *
 * [manifestUrl] 指向模型包清单;清单与 payload 由 `.github/workflows/models.yml`
 * 发布到 Release 资产。清单内容变了必须改 [packageDigest] 并走 PR —— 这是
 * 「共享目录里的那份模型到底是不是我们要的」的唯一依据。
 */
object ShelfModelCatalog {
    const val MODEL_ID = "sensevoice-int8"
    const val COMPAT_VERSION = 1

    /**
     * 包内容指纹:`files[]` 按路径排序后规范化 JSON 的 SHA-256(见 ModelShelf `PackageContentId`)。
     * 包内文件有任何变化都必须同步更新这里,否则库里旧包会被当成新包。
     */
    const val PACKAGE_DIGEST = "414332c02decae90da032dbc5fcbfcb4c81a9ba7eab61c9a6ba55938bbd55723"

    const val MANIFEST_URL = "https://github.com/IAmKings/Sonlet/releases/download/models-v1/manifest.json"

    val ref: ModelRef
        get() = ModelRef(MODEL_ID, COMPAT_VERSION, PACKAGE_DIGEST)

    val isConfigured: Boolean
        get() = PACKAGE_DIGEST.isNotBlank() && MANIFEST_URL.isNotBlank()
}
