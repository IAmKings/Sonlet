package com.sonlet.app.asr.model

import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.util.Log
import com.modelshelf.core.EnsureResult
import com.modelshelf.core.StorageSelection
import com.modelshelf.core.TransferPolicy
import com.modelshelf.sdk.LibraryOpen
import com.modelshelf.sdk.ModelLibrarySdk

/**
 * 共享库分发:模型由 ModelShelf 管理,读取时拿可直接交给原生加载器的路径,
 * 不复制 239 MB。模型包内含 `model.int8.onnx` 与 `tokens.txt`,两个文件都从包里取,
 * 客户端不再自己拷词表(早期版本曾因此导致 managed 包装完模型起不来)。
 *
 * `nativePath()` 由 SDK 保证从 0 偏移可读;在不可重开的存储上它会抛错而不是返回坏路径。
 */
class ShelfModelLocator(
    private val context: Context,
    private val storageStore: ModelStorageStore = SharedPreferencesModelStorageStore(context),
) : ModelLocator {

    override suspend fun locate(): ModelLocationResult {
        val library = openLibrary() ?: return failureResult()
        return try {
            val model = library.openModel(ShelfModelCatalog.ref)
            val tokens = library.openFile(ShelfModelCatalog.ref, TOKENS_ENTRY)
            val (modelPath, tokensPath) = materialize(model, tokens)
            Log.i(
                TAG,
                "model ready path=$modelPath size=${model.sizeBytes} tokens=$tokensPath",
            )
            ModelLocationResult.Ready(
                ModelLocation.OnDisk(
                    modelPath,
                    tokensPath,
                    ModelSession(library, model, tokens),
                ),
            )
        } catch (error: Exception) {
            // 包里没有模型时 openModel 会抛库异常;先问状态,别把它报成"加载失败"
            val state = runCatching { library.query(ShelfModelCatalog.ref) }.getOrNull()
            Log.w(TAG, "open model failed state=$state", error)
            runCatching { library.close() }
            when (state) {
                is com.modelshelf.core.PackageState.Missing,
                is com.modelshelf.core.PackageState.Partial,
                -> ModelLocationResult.NeedsDownload
                else -> ModelLocationResult.Failed(error.message ?: "open failed")
            }
        }
    }

    /**
     * 拿到能交给 native 加载器的两个路径。
     *
     * 共享目录(SAF tree)上 `nativePath()` 会抛 EACCES:文件确实在,但 Android 10+
     * 的沙箱不允许应用按 /storage/emulated/0/... 直接打开别人写的文件,连
     * `/proc/self/fd/N` 重开也会被拦(库自己会提示"该存储不允许重开")。
     * 唯一稳的路子是把字节读出来落到自己的私有目录,再用私有路径加载。
     * 代价是一次性 240 MB 拷贝,换来"共享下载 + 可靠加载"两者都要。
     */
    private suspend fun materialize(
        model: com.modelshelf.core.ModelHandle,
        tokens: com.modelshelf.core.ModelHandle,
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val direct = runCatching { model.nativePath() to tokens.nativePath() }
        direct.getOrElse { error ->
            Log.w(TAG, "nativePath unavailable, materializing private copy", error)
            val dir = File(context.filesDir, "model").apply { mkdirs() }
            val modelTarget = File(dir, "model.int8.onnx")
            val tokensTarget = File(dir, "tokens.txt")
            if (!modelTarget.isUsable(model.sizeBytes)) {
                model.nativeStream().use { input ->
                    modelTarget.outputStream().use { output -> input.copyTo(output) }
                }
            }
            if (!tokensTarget.isUsable(tokens.sizeBytes)) {
                tokens.nativeStream().use { input ->
                    tokensTarget.outputStream().use { output -> input.copyTo(output) }
                }
            }
            Log.i(TAG, "private copy ready size=${modelTarget.length()}")
            modelTarget.absolutePath to tokensTarget.absolutePath
        }
    }

    private fun File.isUsable(expected: Long): Boolean =
        isFile && length() == expected

    /** 句柄存活期间路径才有效;先关文件句柄,再关库 */
    private class ModelSession(
        private var library: com.modelshelf.sdk.ModelLibrary?,
        private var model: com.modelshelf.core.ModelHandle?,
        private var tokens: com.modelshelf.core.ModelHandle?,
    ) : AutoCloseable {
        override fun close() {
            runCatching { tokens?.close() }
            runCatching { model?.close() }
            runCatching { library?.close() }
            tokens = null
            model = null
            library = null
        }
    }

    /** 触发一次下载/校验;返回可用的位置或需要继续下载 */
    suspend fun ensureModel(
        onProgress: (Float) -> Unit = {},
        allowMeteredNetwork: Boolean = false,
    ): ModelLocationResult {
        if (!ShelfModelCatalog.isConfigured) {
            return ModelLocationResult.Failed("模型包尚未发布")
        }
        val library = openLibrary() ?: return failureResult()
        onProgress(0f)
        return try {
            val result = library.ensure(
                ShelfModelCatalog.ref,
                com.modelshelf.core.ModelSource(
                    ShelfModelCatalog.MANIFEST_URL,
                    ShelfModelCatalog.PACKAGE_DIGEST,
                ),
                TransferPolicy(allowMeteredNetwork = allowMeteredNetwork),
                com.modelshelf.sdk.TransferControl(),
                { progress -> onProgress(progress.fraction) },
            )
            when (result) {
                is EnsureResult.Ready -> {
                    onProgress(1f)
                    Log.i(TAG, "model ready bytes=${result.bytes} network=${result.networkBytes}")
                    locate()
                }
                is EnsureResult.Paused -> ModelLocationResult.NeedsDownload
                is EnsureResult.Failed -> {
                    Log.w(TAG, "ensure failed code=${result.error.code} message=${result.error.message}")
                    ModelLocationResult.Failed(result.error.code.name)
                }
                else -> ModelLocationResult.NeedsDownload
            }
        } catch (error: Exception) {
            Log.w(TAG, "ensure threw", error)
            ModelLocationResult.Failed(error.message ?: "ensure failed")
        } finally {
            library.close()
        }
    }

    /** 上次打开库的结果,决定这次该报"需要选择存储"还是普通失败 */
    @Volatile
    private var openFailure: ModelLocationResult? = null

    private fun failureResult(): ModelLocationResult = openFailure ?: ModelLocationResult.NeedsDownload

    private fun openLibrary(): com.modelshelf.sdk.ModelLibrary? {
        openFailure = null
        val storage = resolveStorageSelection(storageStore.mode(), storageStore.sharedTreeUri())
        if (storage == null) {
            openFailure = ModelLocationResult.NeedsStorage
            return null
        }
        return when (val open = ModelLibrarySdk.open(context, storage)) {
            is LibraryOpen.Ready -> open.library
            is LibraryOpen.RequiresIdentityConfirmation -> {
                // 目录里的库身份变了,不自动信任:按"需要重新选存储"处理
                Log.w(TAG, "library identity changed stored=${open.storedLibraryId} current=${open.currentLibraryId}")
                openFailure = ModelLocationResult.NeedsStorage
                null
            }
            is LibraryOpen.Rejected -> {
                Log.w(TAG, "library rejected code=${open.error.code}")
                // beta.12 起 Auto 没授权会明确报 AUTH_REQUIRED;清掉记下的选择,让界面重新问
                if (open.status == com.modelshelf.core.StorageStatus.AUTH_REQUIRED ||
                    open.error.code == com.modelshelf.core.ErrorCode.DIRECTORY_AUTH_REQUIRED
                ) {
                    storageStore.forget()
                }
                openFailure = when (open.status) {
                    com.modelshelf.core.StorageStatus.AUTH_REQUIRED,
                    com.modelshelf.core.StorageStatus.UNCONFIGURED,
                    -> ModelLocationResult.NeedsStorage
                    else -> ModelLocationResult.Failed(open.error.message)
                }
                null
            }
            is LibraryOpen.RequiresConfirmation -> {
                Log.w(TAG, "library needs confirmation entries=${open.foreignEntries.size}")
                openFailure = ModelLocationResult.NeedsStorage
                null
            }
        }
    }

    private companion object {
        const val TAG = "SonletShelf"
        const val TOKENS_ENTRY = "tokens.txt"
    }
}
