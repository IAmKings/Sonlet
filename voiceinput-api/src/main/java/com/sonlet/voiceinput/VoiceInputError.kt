package com.sonlet.voiceinput

import com.sonlet.app.dictation.core.DictationErrorCode

/**
 * 宿主能看到的错误。
 *
 * 刻意不暴露内部错误码:错误码会随实现演进,枚举项一旦公开就是 ABI 承诺。
 */
sealed interface VoiceInputError {
    /** 设备 ABI 不被模型或 native 库支持(目前只有 arm64-v8a)。 */
    data object UnsupportedAbi : VoiceInputError

    /** 没有录音权限。SDK 不申请权限,宿主负责申请后重试。 */
    data object RecordingPermissionMissing : VoiceInputError

    /** 宿主没有提供可用的模型。 */
    data object ModelNotProvided : VoiceInputError

    /** 模型不可用(未安装、损坏、加载失败)。[reason] 仅供日志。 */
    data class ModelUnavailable(val reason: String) : VoiceInputError

    /** 采集失败:读不到音频,或设备被其他应用占用。 */
    data class AudioReadFailed(val cause: Throwable?) : VoiceInputError

    data class Internal(val reason: String) : VoiceInputError
}

/** 内部错误码到公开错误的映射;新增错误码时必须在这里显式落位。 */
fun DictationErrorCode.toVoiceInputError(): VoiceInputError = when (this) {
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

/**
 * 现在能不能开始一次录音。
 *
 * 抽成纯函数是为了让"哪条前置条件先报"可测:真机上很难把 ABI 或权限造错,
 * 但把三个布尔量摆出来就能覆盖全部分支。
 */
fun startBlockedReason(
    abiSupported: Boolean,
    hasRecordPermission: Boolean,
    released: Boolean,
): VoiceInputError? = when {
    released -> VoiceInputError.Internal("released")
    !abiSupported -> VoiceInputError.UnsupportedAbi
    !hasRecordPermission -> VoiceInputError.RecordingPermissionMissing
    else -> null
}
