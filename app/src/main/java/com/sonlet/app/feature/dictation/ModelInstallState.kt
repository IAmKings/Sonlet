package com.sonlet.app.feature.dictation

/** managed 变体的模型安装进度;bundled 始终 Idle */
sealed interface ModelInstallState {
    data object Idle : ModelInstallState

    data class Downloading(val progress: Float) : ModelInstallState

    data class Failed(val reason: String) : ModelInstallState

    /** 还没决定模型放哪(ModelShelf beta.12 起 Auto 不再静默落到私有目录) */
    data object NeedsStorage : ModelInstallState
}
