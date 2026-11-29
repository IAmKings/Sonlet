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

    /** 模型包(SHA-256 of manifest);未发布前为空,此时 managed 变体只提示「模型未安装」 */
    const val PACKAGE_DIGEST = "319459fde368a541df07db10069707408cd38fa1680a43c534835f8224f2f955"

    const val MANIFEST_URL = "https://github.com/IAmKings/Sonlet/releases/download/models-v1/manifest.json"

    val ref: ModelRef
        get() = ModelRef(MODEL_ID, COMPAT_VERSION, PACKAGE_DIGEST)

    val isConfigured: Boolean
        get() = PACKAGE_DIGEST.isNotBlank() && MANIFEST_URL.isNotBlank()
}
