package com.sonlet.app.asr.model

import android.content.Context
import com.modelshelf.core.SdkContract
import com.modelshelf.core.StorageSelection

/**
 * 模型存放在哪里。
 *
 * ModelShelf v0.1.0-beta.12 起,`StorageSelection.Auto` 只恢复**已持久化**的共享目录授权,
 * 没有授权时直接返回 `DIRECTORY_AUTH_REQUIRED`,不再静默落到应用私有目录。
 * 所以客户端必须替用户做一次明确选择,并把选择记住。
 */
enum class ModelStorageMode {
    /** 还没选过:先让 SDK 尝试恢复历史授权,失败再问用户 */
    UNSET,
    SHARED,
    PRIVATE,
}

interface ModelStorageStore {
    fun mode(): ModelStorageMode
    fun sharedTreeUri(): String?
    fun chooseShared(treeUri: String)
    fun choosePrivate()

    /** 授权失效时清空选择,让下次重新问用户 */
    fun forget()
}

/**
 * 建议给用户选的共享目录:`Documents/<SdkContract.DEFAULT_BRAND_DIR>`。
 *
 * SDK 只给目录名常量(DEFAULT_BRAND_DIR),不给绝对路径——SAF 的 tree URI 由存储提供方决定,
 * 且 Android 10 起应用拿不到任意绝对路径的读写权。这里拼的 document URI 只用于
 * `ACTION_OPEN_DOCUMENT_TREE` 的 `EXTRA_INITIAL_URI`,让选择器一打开就停在那儿。
 */
internal object SuggestedModelDirectory {
    /** externalstorage 提供方的 authority,系统自带 */
    const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"

    /** 形如 `primary:Documents/ModelLibrary` */
    val documentId: String
        get() = "primary:Documents/${SdkContract.DEFAULT_BRAND_DIR}"

    fun documentUri(): android.net.Uri =
        android.provider.DocumentsContract.buildDocumentUri(EXTERNAL_STORAGE_AUTHORITY, documentId)
}

/** 选择解析:返回 null 表示必须先让用户选(共享授权丢了或从未选过) */
internal fun resolveStorageSelection(
    mode: ModelStorageMode,
    sharedTreeUri: String?,
): StorageSelection? = when (mode) {
    ModelStorageMode.PRIVATE -> StorageSelection.AppPrivate
    ModelStorageMode.SHARED ->
        sharedTreeUri?.takeIf { it.isNotBlank() }?.let { StorageSelection.SharedTree(it) }
    ModelStorageMode.UNSET -> StorageSelection.Auto
}

/** 提示文案用:当前选择的可读描述 */
internal fun ModelStorageMode.describe(hasSharedUri: Boolean): String = when (this) {
    ModelStorageMode.PRIVATE -> "仅本应用"
    ModelStorageMode.SHARED -> if (hasSharedUri) "共享目录" else "未选择"
    ModelStorageMode.UNSET -> "未选择"
}

class SharedPreferencesModelStorageStore(context: Context) : ModelStorageStore {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun mode(): ModelStorageMode = when (prefs.getString(KEY_MODE, null)) {
        MODE_SHARED -> ModelStorageMode.SHARED
        MODE_PRIVATE -> ModelStorageMode.PRIVATE
        else -> ModelStorageMode.UNSET
    }

    override fun sharedTreeUri(): String? =
        prefs.getString(KEY_TREE_URI, null)?.takeIf { it.isNotBlank() }

    override fun chooseShared(treeUri: String) {
        prefs.edit().putString(KEY_MODE, MODE_SHARED).putString(KEY_TREE_URI, treeUri).apply()
    }

    override fun choosePrivate() {
        prefs.edit().putString(KEY_MODE, MODE_PRIVATE).remove(KEY_TREE_URI).apply()
    }

    override fun forget() {
        prefs.edit().remove(KEY_MODE).remove(KEY_TREE_URI).apply()
    }

    private companion object {
        const val PREFS_NAME = "model_storage"
        const val KEY_MODE = "mode"
        const val KEY_TREE_URI = "tree_uri"
        const val MODE_SHARED = "shared"
        const val MODE_PRIVATE = "private"
    }
}
