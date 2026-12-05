package com.sonlet.voiceinput

import android.Manifest
import android.media.AudioManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import com.sonlet.app.asr.model.ModelLocator
import com.sonlet.app.asr.model.ModelLocationResult
import com.sonlet.app.asr.sherpa.SherpaSenseVoiceEngine
import com.sonlet.app.audio.capture.AudioInterruptionObserver
import com.sonlet.app.audio.capture.CaptureOptions
import com.sonlet.app.audio.capture.PcmAudioRecorder
import com.sonlet.app.audio.vad.SileroVoiceSegmenter
import com.sonlet.app.dictation.core.DictationCommand
import com.sonlet.app.dictation.core.DictationController
import com.sonlet.app.dictation.core.DictationStyle
import com.sonlet.app.dictation.core.ModelVerificationResult
import com.sonlet.app.dictation.core.VerbatimTranscriptProcessor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** SDK 入口。一个进程内可以开多个会话,但同一时刻只应有一个在录音。 */
object VoiceInput {
    private const val TAG = "SonletVoiceInput"

    fun open(
        context: Context,
        config: VoiceInputConfig = VoiceInputConfig(),
        modelProvider: ModelProvider,
    ): VoiceInputSession = VoiceInputSessionImpl(context.applicationContext, config, modelProvider)
}

internal class ProviderModelLocator(private val provider: ModelProvider) : ModelLocator {
    override suspend fun locate(): ModelLocationResult = provider.locate()
}

internal class VoiceInputSessionImpl(
    private val context: Context,
    private val config: VoiceInputConfig,
    private val modelProvider: ModelProvider,
) : VoiceInputSession {

    private val tag = "SonletVoiceInput"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val teardown = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val locator = ProviderModelLocator(modelProvider)
    private val engine: SherpaSenseVoiceEngine =
        if (config.numThreads > 0) {
            SherpaSenseVoiceEngine(context.assets, locator, config.numThreads)
        } else {
            SherpaSenseVoiceEngine(context.assets, locator)
        }
    private val capture = PcmAudioRecorder(context)
    private val captureOptions = CaptureOptions(maxDurationMs = config.maxDurationMs)
    private val segmenter = if (config.enableVad) SileroVoiceSegmenter(context.assets) else null

    private val controller = DictationController(
        engine = engine,
        capture = capture,
        captureOptions = captureOptions,
        modelVerification = { ModelVerificationResult.Ok },
        processor = VerbatimTranscriptProcessor(),
        scope = scope,
        styleProvider = { style },
        speechSegmenter = segmenter,
        errorLogger = { throwable -> Log.w(tag, "会话异常", throwable) },
        nowMs = { SystemClock.elapsedRealtime() },
    )

    @Volatile
    private var released = false

    @Volatile
    private var style: DictationStyle = config.style

    override val state: StateFlow<VoiceInputState> = controller.state
        .map { it.toVoiceInputState() }
        .stateIn(scope, SharingStarted.Eagerly, controller.state.value.toVoiceInputState())

    override val results: Flow<VoiceResult> = flow {
        // 只允许宿主收集一次:底层是 Channel,多收集器会分走不同结果
        controller.results.collect { event ->
            emit(
                VoiceResult(
                    sessionId = event.sessionId,
                    resultId = event.resultId,
                    text = event.text,
                    original = event.original,
                    style = style,
                    durationMs = controller.state.value.durationMs,
                ),
            )
            // 交付即确认:不确认的话同一会话的后续结果会被判为已过期
            controller.confirmDelivered(event.sessionId, event.resultId)
        }
    }

    // AC-P0-015:设备被移除时主动终止会话,而不是等读取失败兜底
    private val routeObserver: AudioInterruptionObserver? =
        (context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)?.let { manager ->
            AudioInterruptionObserver(manager) { controller.dispatch(DictationCommand.AudioRouteInterrupted) }
        }

    init {
        routeObserver?.register()
        controller.start()
    }

    override val events: Flow<VoiceInputEvent> = flow {
        controller.events.collect { event ->
            event.toVoiceInputEvent()?.let { emit(it) }
        }
    }

    override fun setStyle(style: DictationStyle) {
        this.style = style
    }

    override fun canStart(): VoiceInputError? = checkStartable()

    private fun checkStartable(): VoiceInputError? =
        startBlockedReason(abiSupported(), hasRecordPermission(), released)

    override fun start() {
        if (released) return
        checkStartable()?.let { error ->
            Log.w(tag, "start 被拒绝: $error")
            return
        }
        controller.dispatch(DictationCommand.Start)
    }

    override fun finish() {
        if (released) return
        controller.dispatch(DictationCommand.Finish)
    }

    override fun cancel() {
        if (released) return
        controller.dispatch(DictationCommand.Cancel)
    }

    override fun retryModel() {
        if (!released) controller.dispatch(DictationCommand.RetryModel)
    }

    override fun dismissError() {
        if (!released) controller.dispatch(DictationCommand.DismissError)
    }

    override fun onAppBackgrounded() {
        if (!released) controller.dispatch(DictationCommand.AppBackgrounded)
    }

    override fun onAudioRouteInterrupted() {
        if (!released) controller.dispatch(DictationCommand.AudioRouteInterrupted)
    }

    override fun release() {
        if (released) return
        released = true
        teardown.launch {
            runCatching { routeObserver?.unregister() }
            runCatching { controller.shutdown() }
            runCatching { capture.dispose() }
            runCatching { segmenter?.close() }
            scope.cancel()
            teardown.cancel()
        }
    }

    private fun abiSupported(): Boolean =
        Build.SUPPORTED_ABIS.any { it.equals("arm64-v8a", ignoreCase = true) }

    private fun hasRecordPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
}

