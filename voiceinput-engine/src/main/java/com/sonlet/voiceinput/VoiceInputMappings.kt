package com.sonlet.voiceinput

import com.sonlet.app.asr.model.ModelLocation
import com.sonlet.app.asr.model.ModelLocationResult
import com.sonlet.app.dictation.core.DictationErrorCode
import com.sonlet.app.dictation.core.DictationEvent
import com.sonlet.app.dictation.core.DictationPhase
import com.sonlet.app.dictation.core.DictationStyle
import com.sonlet.app.dictation.core.DictationUiState

// 内部域 -> 公开类型的映射:只在 engine 内部使用,不进 api 的 ABI。

internal fun DictationPhase.toVoiceInputPhase(): VoiceInputPhase = when (this) {
    DictationPhase.PREPARING -> VoiceInputPhase.PREPARING
    DictationPhase.READY -> VoiceInputPhase.READY
    DictationPhase.STARTING -> VoiceInputPhase.STARTING
    DictationPhase.RECORDING -> VoiceInputPhase.RECORDING
    DictationPhase.TRANSCRIBING -> VoiceInputPhase.TRANSCRIBING
    DictationPhase.CANCELLING -> VoiceInputPhase.CANCELLING
    DictationPhase.ERROR -> VoiceInputPhase.ERROR
}

internal fun DictationUiState.toVoiceInputState(): VoiceInputState = VoiceInputState(
    phase = phase.toVoiceInputPhase(),
    sessionId = sessionId,
    durationMs = durationMs,
    capped = durationCapped,
    level = volumeLevel,
    error = errorCode?.toVoiceInputError(),
)

internal fun DictationErrorCode.toVoiceInputError(): VoiceInputError = when (this) {
    DictationErrorCode.MODEL_NOT_FOUND,
    DictationErrorCode.MODEL_CORRUPTED,
    DictationErrorCode.MODEL_LOAD_FAILED,
    -> VoiceInputError.ModelUnavailable(name)

    DictationErrorCode.MIC_PERMISSION_DENIED,
    DictationErrorCode.MIC_PERMISSION_REVOKED,
    -> VoiceInputError.RecordingPermissionMissing

    DictationErrorCode.AUDIO_READ_FAILED,
    DictationErrorCode.AUDIO_INIT_FAILED,
    -> VoiceInputError.AudioReadFailed(null)

    DictationErrorCode.MIC_BUSY -> VoiceInputError.Internal("recorder busy")

    DictationErrorCode.ASR_DECODE_FAILED,
    DictationErrorCode.UNSUPPORTED_AUDIO_FORMAT,
    -> VoiceInputError.Internal(name)
}

internal fun DictationEvent.toVoiceInputEvent(): VoiceInputEvent? = when (this) {
    is DictationEvent.TranscriptEmpty -> VoiceInputEvent.TranscriptEmpty(original)
    DictationEvent.TooShort -> VoiceInputEvent.TooShort
    DictationEvent.DurationCapped -> VoiceInputEvent.DurationCapped
    DictationEvent.RouteChanged -> VoiceInputEvent.RouteChanged
    is DictationEvent.TranscriptReady -> null
}


internal fun VoiceInputStyle.toDictationStyle(): DictationStyle = when (this) {
    VoiceInputStyle.VERBATIM -> DictationStyle.VERBATIM
    VoiceInputStyle.NATURAL -> DictationStyle.NATURAL
    VoiceInputStyle.CONCISE -> DictationStyle.CONCISE
    VoiceInputStyle.NOTES -> DictationStyle.NOTES
}

/** 宿主给的模型位置 -> 引擎内部位置;拿不到时返回需要下载 */
internal fun VoiceInputModel.toLocationResult(): ModelLocationResult = when (this) {
    is VoiceInputModel.Bundled -> ModelLocationResult.Ready(ModelLocation.Bundled(modelAsset, tokensAsset))
    is VoiceInputModel.Files -> ModelLocationResult.Ready(ModelLocation.OnDisk(modelPath, tokensPath, null))
    is VoiceInputModel.Unavailable -> ModelLocationResult.NeedsDownload
}
