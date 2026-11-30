package com.sonlet.app.asr.model

import android.content.Context
import android.content.res.AssetManager
import android.util.Log
import com.modelshelf.core.PackageState
import com.modelshelf.core.StorageSelection
import com.modelshelf.sdk.LibraryOpen
import com.modelshelf.sdk.ModelLibrarySdk
import java.io.InputStream
import java.security.MessageDigest
import kotlin.system.measureTimeMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
internal const val SENSEVOICE_MODEL_SHA256 =
    "c71f0ce00bec95b07744e116345e33d8cbbe08cef896382cf907bf4b51a2cd51"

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

/** 共享库分发:体积与摘要来自 ModelHandle,校验读 nativeStream */
class ShelfModelInspector(
    private val context: Context,
    private val storageStore: ModelStorageStore = SharedPreferencesModelStorageStore(context),
) : ModelInspector {

    override suspend fun inspect(): ModelInspection = withContext(Dispatchers.IO) {
        // 没选过存储位置时不要落到 Auto 上——Auto 会返回 DIRECTORY_AUTH_REQUIRED,
        // 对用户来说"没选"和"授权失效"是两回事,提示要分开
        if (storageStore.mode() == ModelStorageMode.UNSET ||
            resolveStorageSelection(storageStore.mode(), storageStore.sharedTreeUri()) == null
        ) {
            return@withContext absent("未选择模型存储位置")
        }
        val library = openLibrary() ?: return@withContext absent("共享库不可用")
        try {
            val state = runCatching { library.query(ShelfModelCatalog.ref) }.getOrNull()
            if (state?.isReady != true) return@withContext absent(stateLabel(state))
            val handle = library.openModel(ShelfModelCatalog.ref)
            handle.use {
                ModelInspection.Installed(
                    distribution = ModelDistribution.MANAGED,
                    sizeBytes = it.sizeBytes,
                    location = "ModelShelf 共享库",
                    digest = it.sha256,
                )
            }
        } catch (error: Exception) {
            Log.w(TAG, "inspect failed", error)
            absent(error.message ?: "读取失败")
        } finally {
            runCatching { library.close() }
        }
    }

    override suspend fun verify(): ModelVerification = withContext(Dispatchers.IO) {
        if (storageStore.mode() == ModelStorageMode.UNSET ||
            resolveStorageSelection(storageStore.mode(), storageStore.sharedTreeUri()) == null
        ) {
            return@withContext ModelVerification.Failed("未选择模型存储位置")
        }
        val library = openLibrary() ?: return@withContext ModelVerification.Failed("共享库不可用")
        var actual: String? = null
        val millis = measureTimeMillis {
            actual = runCatching {
                library.openModel(ShelfModelCatalog.ref).use { handle ->
                    handle.nativeStream().use { digestOf(it) }
                }
            }.onFailure { Log.w(TAG, "verify failed", it) }.getOrNull()
        }
        runCatching { library.close() }
        compare(actual, millis)
    }

    private fun absent(reason: String) = ModelInspection.Absent(ModelDistribution.MANAGED, reason)

    private fun stateLabel(state: PackageState?): String = when {
        state == null -> "未安装"
        state.isReady -> "已就绪"
        else -> "未安装完整"
    }

    private fun openLibrary(): com.modelshelf.sdk.ModelLibrary? {
        val storage = resolveStorageSelection(storageStore.mode(), storageStore.sharedTreeUri())
            ?: return null
        return when (val open = ModelLibrarySdk.open(context, storage)) {
            is LibraryOpen.Ready -> open.library
            is LibraryOpen.Rejected -> {
                Log.w(TAG, "library rejected code=${open.error.code}")
                null
            }
            is LibraryOpen.RequiresConfirmation -> {
                Log.w(TAG, "library needs confirmation entries=${open.foreignEntries.size}")
                null
            }
        }
    }

    private companion object {
        const val TAG = "SonletModel"
    }
}

internal fun compare(actual: String?, millis: Long): ModelVerification = when {
    actual == null -> ModelVerification.Failed("读取模型失败")
    actual.equals(SENSEVOICE_MODEL_SHA256, ignoreCase = true) -> ModelVerification.Ok(millis)
    else -> ModelVerification.Mismatch(SENSEVOICE_MODEL_SHA256, actual, millis)
}

internal fun digestOf(stream: InputStream): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(1 shl 16)
    while (true) {
        val read = stream.read(buffer)
        if (read < 0) break
        digest.update(buffer, 0, read)
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}
