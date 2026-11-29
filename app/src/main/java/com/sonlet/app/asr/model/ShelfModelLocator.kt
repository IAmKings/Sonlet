package com.sonlet.app.asr.model

import android.content.Context
import android.util.Log
import com.modelshelf.core.EnsureResult
import com.modelshelf.core.StorageSelection
import com.modelshelf.core.TransferPolicy
import com.modelshelf.sdk.LibraryOpen
import com.modelshelf.sdk.ModelLibrarySdk
import java.io.File
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 共享库分发:模型由 ModelShelf 下载到用户授权的共享目录,读的时候拿 fd,
 * 不复制 239 MB。tokens.txt 只有 316 KB,随 APK 打包后首次启动拷到私有目录,
 * 避免为了第二个文件引入整包缓存。
 */
class ShelfModelLocator(
    private val context: Context,
    private val storage: StorageSelection = StorageSelection.Auto,
) : ModelLocator {

    override suspend fun locate(): ModelLocationResult {
        val library = openLibrary() ?: return ModelLocationResult.NeedsDownload
        val tokens = ensureTokensFile()
        if (tokens == null) {
            runCatching { library.close() }
            return ModelLocationResult.Failed("tokens 拷贝失败")
        }
        return try {
            val handle = library.openModel(ShelfModelCatalog.ref)
            // 打开 /proc/self/fd/N 会复制同一份打开描述(共享文件偏移);
            // 库里若已顺序读过文件,偏移不在 0,native 会当成坏模型
            runCatching {
                android.system.Os.lseek(handle.fileDescriptor, 0L, android.system.OsConstants.SEEK_SET)
            }
            val duplicated = android.os.ParcelFileDescriptor.dup(handle.fileDescriptor)
            val path = "/proc/self/fd/${duplicated.fd}"
            Log.i(TAG, "model opened via $path entry=${handle.entry} size=${handle.sizeBytes}")
            // 库里一旦关掉,fd 随之失效;把"库 + 模型句柄"一起交给引擎,由它在替换/释放时关闭
            ModelLocationResult.Ready(
                ModelLocation.OnDisk(
                    path,
                    tokens.absolutePath,
                    ModelSession(library, handle, duplicated),
                ),
            )
        } catch (error: Exception) {
            Log.w(TAG, "openModel failed", error)
            runCatching { library.close() }
            ModelLocationResult.NeedsDownload
        }
    }

    /** 让 fd 与库的生命周期一致:先关模型句柄,再关库 */
    private class ModelSession(
        private val library: com.modelshelf.sdk.ModelLibrary,
        private val handle: com.modelshelf.core.ModelHandle,
        private val duplicated: android.os.ParcelFileDescriptor,
    ) : AutoCloseable {
        override fun close() {
            runCatching { duplicated.close() }
            runCatching { handle.close() }
            runCatching { library.close() }
        }
    }

    /** 触发一次下载/校验;返回可用的位置或需要继续下载 */
    suspend fun ensureModel(onProgress: (Float) -> Unit = {}): ModelLocationResult {
        if (!ShelfModelCatalog.isConfigured) {
            return ModelLocationResult.Failed("模型包尚未发布")
        }
        val library = openLibrary() ?: return ModelLocationResult.NeedsDownload
        onProgress(0f)
        return try {
            coroutineScope {
                // ensure() 只在结束时返回,进度靠轮询 library.progresses();
                // 不轮询的话 239 MB 下载期间界面会一直停在 0%。
                val monitor = launch {
                    while (isActive) {
                        library.progresses()
                            .firstOrNull { it.ref == ShelfModelCatalog.ref }
                            ?.let { onProgress(it.fraction) }
                        delay(PROGRESS_POLL_MS)
                    }
                }
                try {
                    val result = library.ensure(
                        ShelfModelCatalog.ref,
                        com.modelshelf.core.ModelSource(
                            ShelfModelCatalog.MANIFEST_URL,
                            ShelfModelCatalog.PACKAGE_DIGEST,
                        ),
                        TransferPolicy(allowMeteredNetwork = false),
                    )
                    when (result) {
                        is EnsureResult.Ready -> {
                            onProgress(1f)
                            Log.i(TAG, "model ready bytes=${result.bytes} network=${result.networkBytes}")
                            locate()
                        }
                        is EnsureResult.Paused -> {
                            ModelLocationResult.NeedsDownload
                        }
                        is EnsureResult.Failed -> {
                            Log.w(TAG, "ensure failed code=${result.error.code}")
                            ModelLocationResult.Failed(result.error.code.name)
                        }
                    }
                } finally {
                    monitor.cancel()
                }
            }
        } finally {
            library.close()
        }
    }

    private fun openLibrary() = when (val open = ModelLibrarySdk.open(context, storage)) {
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

    private fun ensureTokensFile(): File? = runCatching {
        val target = File(context.filesDir, "sensevoice/tokens.txt")
        if (target.length() > 0L) return@runCatching target
        target.parentFile?.mkdirs()
        context.assets.open(AssetModelLocator.TOKENS_ASSET).use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        Log.i(TAG, "tokens ready ${target.length()} bytes at ${target.absolutePath}")
        target
    }.onFailure { Log.w(TAG, "tokens copy failed", it) }.getOrNull()

    private companion object {
        const val TAG = "SonletShelf"
    }
}

private const val PROGRESS_POLL_MS = 500L
