package com.sonlet.app.feature.dictation

import android.app.Application
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sonlet.app.BuildConfig
import com.sonlet.app.asr.api.AsrEngine
import com.sonlet.app.asr.sherpa.ModelInstallStatus
import com.sonlet.app.asr.sherpa.ModelRepository
import com.sonlet.app.asr.sherpa.SharedPreferencesModelVerificationCache
import com.sonlet.app.asr.model.AssetModelLocator
import com.sonlet.app.asr.model.BundledModelInspector
import com.sonlet.app.asr.model.ModelInspection
import com.sonlet.app.asr.model.ModelInspector
import com.sonlet.app.asr.model.ModelLocation
import com.sonlet.app.asr.model.ModelLocationResult
import com.sonlet.app.asr.model.ModelLocator
import com.sonlet.app.asr.model.ModelVerification
import com.sonlet.app.asr.model.ShelfModelInspector
import com.sonlet.app.asr.model.ModelStorageMode
import com.sonlet.app.asr.model.ShelfModelLocator
import com.sonlet.app.asr.sherpa.SherpaEngineFactory
import com.sonlet.app.audio.capture.CaptureOptions
import com.sonlet.app.audio.capture.PcmAudioRecorder
import com.sonlet.app.audio.vad.SileroVoiceSegmenter
import com.sonlet.app.dictation.core.DictationCommand
import com.sonlet.app.dictation.core.DictationController
import com.sonlet.app.dictation.core.DraftKeeper
import com.sonlet.app.dictation.core.DraftStore
import com.sonlet.app.dictation.core.SharedPreferencesDraftStore
import com.sonlet.app.dictation.core.DictationErrorCode
import com.sonlet.app.dictation.core.DictationEvent
import com.sonlet.app.dictation.core.DictationStyle
import com.sonlet.app.dictation.core.DictationUiState
import com.sonlet.app.dictation.core.ModelVerificationResult
import com.sonlet.app.dictation.core.TextInsertionPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 听写页 ViewModel:持有编辑器状态(跨转写存活,交付时取最新 —— CC-04),
 * 将 Controller 事件接为文本插入与轻提示(PRD §5.3、DESIGN.md §6)。
 */
class DictationViewModel @JvmOverloads constructor(
    application: Application,
    private val draftStore: DraftStore = SharedPreferencesDraftStore(application),
) : AndroidViewModel(application) {

    private val repository = ModelRepository(
        assets = application.assets,
        verificationCache = SharedPreferencesModelVerificationCache(application),
        verificationKey = ModelRepository.verificationKeyFor(application),
    )
    private val modelStorageStore = com.sonlet.app.asr.model.SharedPreferencesModelStorageStore(
        application,
    )
    private val modelLocator: ModelLocator =
        if (BuildConfig.MODEL_DISTRIBUTION == "managed") {
            ShelfModelLocator(application, modelStorageStore)
        } else {
            AssetModelLocator()
        }
    private val engine: AsrEngine = SherpaEngineFactory.create(application.assets, modelLocator)
    private val modelInspector: ModelInspector =
        if (BuildConfig.MODEL_DISTRIBUTION == "managed") {
            ShelfModelInspector(application, modelStorageStore)
        } else {
            BundledModelInspector(application.assets)
        }

    private val _modelInstall = MutableStateFlow<ModelInstallState>(ModelInstallState.Idle)
    val modelInstall: StateFlow<ModelInstallState> = _modelInstall.asStateFlow()

    /** 设置面展示的模型概况;只在打开设置时拉取一次 */
    data class ModelSettingsUi(
        val inspection: ModelInspection? = null,
        val verifying: Boolean = false,
        val verification: ModelVerification? = null,
        /** managed 下的存储选择;bundled 恒为 null */
        val storage: ModelStorageMode? = null,
        val hasSharedTree: Boolean = false,
    )

    private val _modelSettings = MutableStateFlow(ModelSettingsUi())
    val modelSettings: StateFlow<ModelSettingsUi> = _modelSettings.asStateFlow()
    private var modelSettingsJob: Job? = null
    private val capture = PcmAudioRecorder(application)
    private val segmenter = SileroVoiceSegmenter(application.assets)

    /**
     * 采集参数:同时是计时器上限的唯一来源,UI 不再硬编码 30s。
     */
    val captureOptions = CaptureOptions()

    /** P1 风格选择(§12.2):交付时读取;UI 通过 [styleFlow] 单向订阅,避免出现副本 */
    private val styleState = MutableStateFlow(DictationStyle.VERBATIM)
    val styleFlow: StateFlow<DictationStyle> = styleState.asStateFlow()
    private val originalState = MutableStateFlow<String?>(null)
    val latestOriginal: StateFlow<String?> = originalState.asStateFlow()

    private val controller = DictationController(
        engine = engine,
        capture = capture,
        captureOptions = captureOptions,
        modelVerification = { verifyModel() },
        scope = viewModelScope,
        styleProvider = { styleState.value },
        // P1 FR-103:Silero VAD 分段;无语音段跳过识别,长句切分转写
        speechSegmenter = segmenter,
        // 会话异常仅记结构化诊断(脱敏:不含音频与正文,G09)
        errorLogger = { error -> android.util.Log.e("SonletDictation", "session error", error) },
    )

    fun setStyle(style: DictationStyle) {
        styleState.value = style
    }

    val uiState: StateFlow<DictationUiState> = controller.state

    /** 编辑器状态:所有语音阶段保持可编辑(AC-P0-021) */
    var editorValue: TextFieldValue = TextFieldValue("")
        private set

    /** 编辑器状态更新回调(Compose 侧通过双向绑定写回) */
    var onEditorChanged: ((TextFieldValue) -> Unit)? = null

    /**
     * 把结果写入编辑器,位置取**交付当刻**的 [editorValue] 与选区(PRD §5.3 决定性约束)。
     *
     * 调用方必须已经通过 [DictationController.confirmDelivered] 拿到交付权,并持有 deliveryMutex;
     * 这里不再做任何"这一轮该不该交付"的判断。
     */
    internal fun applyDeliveredText(text: String, original: String?) {
        val updated = TextInsertionPolicy.insert(editorValue, text)
        originalState.value = original
        editorValue = updated
        onEditorChanged?.invoke(updated)
        draftKeeper.onChange(updated, immediate = true)
    }

    fun updateEditor(value: TextFieldValue) {
        editorValue = value
        draftKeeper.onChange(value)
    }

    /** 轻提示队列(一次性事件,Snackbar 消费) */
    sealed interface Toast {
        data class Res(val id: Int) : Toast
    }

    /** 草稿持久化:防抖写盘,退出时补一次同步写 */
    private val draftKeeper = DraftKeeper(draftStore, viewModelScope)

    private val toasts = Channel<Toast>(Channel.BUFFERED)

    /** 结果写入的串行边界:确认交付、插入正文、落草稿在同一临界区 */
    private val deliveryMutex = Mutex()
    val toastFlow = toasts.receiveAsFlow()

    init {
        // 进程被杀后恢复上次的正文与光标;空草稿视为没有
        draftKeeper.restore()?.let { editorValue = it }
        // 正文走独立通道:插入成功后才确认交付,不再与提示共享背压
        viewModelScope.launch {
            controller.results.collect { result ->
                // 校验、去重与写入必须同一串行边界:先取得交付权,再落正文(复审 P1-2)。
                // confirmDelivered 返回 false 说明会话已结束/被撤销,此时一个字符都不能写。
                deliveryMutex.withLock {
                    if (!controller.confirmDelivered(result.sessionId, result.resultId)) {
                        return@withLock
                    }
                    applyDeliveredText(result.text, result.original)
                    toasts.trySend(Toast.Res(com.sonlet.app.R.string.msg_inserted))
                }
            }
        }
        // 轻提示:允许丢弃,trySend 不阻塞调用方
        viewModelScope.launch {
            controller.events.collect { event ->
                when (event) {
                    is DictationEvent.TranscriptEmpty -> {
                        originalState.value = event.original
                        val message = if (event.original == null) {
                            com.sonlet.app.R.string.msg_empty
                        } else {
                            com.sonlet.app.R.string.msg_filtered
                        }
                        toasts.trySend(Toast.Res(message))
                    }
                    DictationEvent.TooShort ->
                        toasts.trySend(Toast.Res(com.sonlet.app.R.string.msg_too_short))
                    DictationEvent.DurationCapped ->
                        toasts.trySend(Toast.Res(com.sonlet.app.R.string.msg_duration_capped))
                    DictationEvent.RouteChanged ->
                        toasts.trySend(Toast.Res(com.sonlet.app.R.string.msg_route_changed))
                    is DictationEvent.TranscriptReady -> Unit
                }
            }
        }
        controller.start()
    }

    // ---- 用户命令 ----

    fun startDictation() = controller.dispatch(DictationCommand.Start)

    fun finishDictation() = controller.dispatch(DictationCommand.Finish)

    fun cancelDictation() = controller.dispatch(DictationCommand.Cancel)

    fun retryModel() = controller.dispatch(DictationCommand.RetryModel)

    /** managed 变体:用户点了「下载模型」,把模型拉进共享库再重试装载 */
    fun installModel(allowMeteredNetwork: Boolean = false) {
        val locator = modelLocator as? ShelfModelLocator ?: return
        if (_modelInstall.value is ModelInstallState.Downloading) return
        viewModelScope.launch {
            _modelInstall.value = ModelInstallState.Downloading(0f)
            val result = runCatching {
                locator.ensureModel(
                    onProgress = { percent ->
                        _modelInstall.value = ModelInstallState.Downloading(percent)
                    },
                    allowMeteredNetwork = allowMeteredNetwork,
                )
            }.getOrElse { ModelLocationResult.Failed(it.message ?: "download failed") }
            when (result) {
                is ModelLocationResult.Ready -> {
                    _modelInstall.value = ModelInstallState.Idle
                    controller.dispatch(DictationCommand.RetryModel)
                }
                is ModelLocationResult.Failed -> {
                    _modelInstall.value = ModelInstallState.Failed(result.reason)
                }
                ModelLocationResult.NeedsDownload ->
                    _modelInstall.value = ModelInstallState.Failed("download paused")
                ModelLocationResult.NeedsStorage ->
                    _modelInstall.value = ModelInstallState.NeedsStorage
            }
        }
    }

    /** 用户选了共享目录:持久授权由界面拿,这里只记选择并重试下载 */
    fun chooseSharedStorage(treeUri: String) {
        modelStorageStore.chooseShared(treeUri)
        installModel()
    }

    /** 用户选了"仅本应用":模型落在应用私有目录,不与其他 App 共享 */
    fun choosePrivateStorage() {
        modelStorageStore.choosePrivate()
        installModel()
    }

    /** 用户关掉存储选择框:把安装态退回 Idle,下次点「下载模型」会重新问 */
    fun dismissStorageChoice() {
        if (_modelInstall.value is ModelInstallState.NeedsStorage) {
            _modelInstall.value = ModelInstallState.Idle
        }
    }

    fun dismissError() = controller.dispatch(DictationCommand.DismissError)

    fun onAppBackgrounded() = controller.dispatch(DictationCommand.AppBackgrounded)

    fun onAudioRouteInterrupted() = controller.dispatch(DictationCommand.AudioRouteInterrupted)

    private suspend fun verifyModel(): ModelVerificationResult {
        // managed 分发下模型不在 assets 里,查资产会永远判"未安装";
        // 用 locator 回答"现在能不能装载"
        if (modelLocator is ShelfModelLocator) {
            return when (val checked = modelLocator.locate()) {
                // 校验只是问"能不能装";真正的句柄由引擎持有,这里必须立刻还回去
                is ModelLocationResult.Ready -> {
                    (checked.location as? ModelLocation.OnDisk)?.handle?.let { runCatching { it.close() } }
                    ModelVerificationResult.Ok
                }
                ModelLocationResult.NeedsDownload ->
                    ModelVerificationResult.Failed(DictationErrorCode.MODEL_NOT_FOUND)
                is ModelLocationResult.Failed ->
                    ModelVerificationResult.Failed(DictationErrorCode.MODEL_LOAD_FAILED)
                ModelLocationResult.NeedsStorage ->
                    ModelVerificationResult.Failed(DictationErrorCode.MODEL_NOT_FOUND)
            }
        }
        return when (val status = repository.verify()) {
            is ModelInstallStatus.Ready -> ModelVerificationResult.Ok
            is ModelInstallStatus.NotInstalled ->
                ModelVerificationResult.Failed(DictationErrorCode.MODEL_NOT_FOUND)
            is ModelInstallStatus.Corrupted ->
                ModelVerificationResult.Failed(DictationErrorCode.MODEL_CORRUPTED)
            is ModelInstallStatus.Failed ->
                ModelVerificationResult.Failed(DictationErrorCode.MODEL_LOAD_FAILED)
            is ModelInstallStatus.Verifying -> ModelVerificationResult.Ok // 不会出现于 verify() 返回
        }
    }

    /**
     * 销毁期资源收敛作用域:onCleared 时 viewModelScope 已被取消,
     * 停 AudioRecord 与释放 239MB native 模型必须落在独立于它的协程里。
     */
    private val teardownJob = SupervisorJob()
    private val teardownScope = CoroutineScope(teardownJob + Dispatchers.IO)

    override fun onCleared() {
        // 先撤销队列里尚未写入的结果,再落草稿:离开页面后旧正文不该再被补进来
        runCatching { controller.revokePending() }
        // 退出前把尚未防抖落盘的草稿写下来
        runCatching { draftKeeper.flush(editorValue) }
        // 页面销毁:停止采集、失效交付、释放 native 资源(PRD §5.3、AC-P0-014)
        teardownScope.launch {
            try {
                // 顺序:先停会话(join 在途转写)→ 停采集 → 释放 VAD → 释放引擎
                // (引擎释放收敛在 controller.shutdown 内,避免漏掉 decode 互斥)
                runCatching { controller.shutdown() }
                runCatching { capture.dispose() }
                runCatching { segmenter.close() }
            } finally {
                teardownJob.complete()
            }
        }
        super.onCleared()
    }

    /** 打开设置面时读取一次概况;失败不阻塞界面 */
    fun loadModelSettings() {
        modelSettingsJob?.cancel()
        modelSettingsJob = viewModelScope.launch {
            val inspection = runCatching { modelInspector.inspect() }.getOrNull()
            val managed = BuildConfig.MODEL_DISTRIBUTION == "managed"
            _modelSettings.value = ModelSettingsUi(
                inspection = inspection,
                storage = if (managed) modelStorageStore.mode() else null,
                hasSharedTree = managed && !modelStorageStore.sharedTreeUri().isNullOrBlank(),
            )
        }
    }

    /** 重算整份权重摘要;运行中重复点击直接忽略 */
    fun verifyModelFiles() {
        if (_modelSettings.value.verifying) return
        modelSettingsJob?.cancel()
        modelSettingsJob = viewModelScope.launch {
            _modelSettings.update { it.copy(verifying = true, verification = null) }
            val result = runCatching { modelInspector.verify() }
                .getOrElse { ModelVerification.Failed(it.message ?: "校验失败") }
            _modelSettings.update { it.copy(verifying = false, verification = result) }
        }
    }

}
