package com.sonlet.app.asr.model

import java.io.InputStream
import java.security.MessageDigest

/** 分发形态:随 APK 附带,或从 ModelShelf 共享库加载 */
enum class ModelDistribution { BUNDLED, MANAGED }

/** 设置页展示用的模型概况 */
sealed interface ModelInspection {
    val distribution: ModelDistribution

    data class Installed(
        override val distribution: ModelDistribution,
        val sizeBytes: Long,
        val location: String,
        val digest: String?,
    ) : ModelInspection

    data class Absent(
        override val distribution: ModelDistribution,
        val reason: String,
    ) : ModelInspection
}

/** 「重新校验」的结果;耗时按整份权重算 */
sealed interface ModelVerification {
    data class Ok(val millis: Long) : ModelVerification

    data class Mismatch(val expected: String, val actual: String, val millis: Long) : ModelVerification

    data class Failed(val reason: String) : ModelVerification
}

interface ModelInspector {
    suspend fun inspect(): ModelInspection

    suspend fun verify(): ModelVerification
}

/** 权重文件的期望摘要(与 models/manifest.json 一致,构建期固定) */
const val SENSEVOICE_MODEL_SHA256 =
    "c71f0ce00bec95b07744e116345e33d8cbbe08cef896382cf907bf4b51a2cd51"

fun compare(actual: String?, millis: Long): ModelVerification = when {
    actual == null -> ModelVerification.Failed("读取模型失败")
    actual.equals(SENSEVOICE_MODEL_SHA256, ignoreCase = true) -> ModelVerification.Ok(millis)
    else -> ModelVerification.Mismatch(SENSEVOICE_MODEL_SHA256, actual, millis)
}

fun digestOf(stream: InputStream): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(1 shl 16)
    while (true) {
        val read = stream.read(buffer)
        if (read < 0) break
        digest.update(buffer, 0, read)
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}
