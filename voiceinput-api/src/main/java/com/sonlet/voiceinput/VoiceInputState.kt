package com.sonlet.voiceinput


/** 与内部阶段一一对应:SDK 门面不做状态压缩,宿主看到的时序和 App 自己用的时候一致。 */
enum class VoiceInputPhase {
    PREPARING, READY, STARTING, RECORDING, TRANSCRIBING, CANCELLING, ERROR,
}

data class VoiceInputState(
    val phase: VoiceInputPhase = VoiceInputPhase.PREPARING,
    val sessionId: Long? = null,
    /** 已录时长,毫秒 */
    val durationMs: Long = 0L,
    /** 是否因到达上限自动结束 */
    val capped: Boolean = false,
    /** 实时电平 0..1(真实采样 RMS),可直接驱动波形 */
    val level: Float = 0f,
    val error: VoiceInputError? = null,
) {
    val isRecording: Boolean get() = phase == VoiceInputPhase.RECORDING
}


