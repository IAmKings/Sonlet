package com.sonlet.app.asr.model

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
