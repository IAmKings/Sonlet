package com.sonlet.app.asr.model

import android.content.Context
import android.util.Log
import com.modelshelf.core.PackageState
import com.modelshelf.sdk.LibraryOpen
import com.modelshelf.sdk.ModelLibrarySdk
import kotlin.system.measureTimeMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
            // 0.1.x 新增:目录里的库身份与记下的不一致(换机、被别的应用重建过)。
            // 不自动信任,交给界面让用户重新选目录。
            is LibraryOpen.RequiresIdentityConfirmation -> {
                Log.w(TAG, "library identity changed stored=${open.storedLibraryId} current=${open.currentLibraryId}")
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
