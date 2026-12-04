package com.sonlet.voiceinput

import com.sonlet.app.dictation.core.DictationEvent

/**
 * 非交付类事件:轻提示用。允许丢弃(宿主来不及消费时直接忽略),
 * 与 [VoiceInputSession.results] 的可交付结果走不同通道。
 */
sealed interface VoiceInputEvent {
    /** 识别到了内容但归一化后为空;original 为过滤前的原串 */
    data class TranscriptEmpty(val original: String?) : VoiceInputEvent

    /** 录音太短,未进入转写 */
    data object TooShort : VoiceInputEvent

    /** 到达时长上限自动收尾 */
    data object DurationCapped : VoiceInputEvent

    /** 录音中途音频设备切换,本次会话已取消 */
    data object RouteChanged : VoiceInputEvent
}

fun DictationEvent.toVoiceInputEvent(): VoiceInputEvent? = when (this) {
    is DictationEvent.TranscriptEmpty -> VoiceInputEvent.TranscriptEmpty(original)
    DictationEvent.TooShort -> VoiceInputEvent.TooShort
    DictationEvent.DurationCapped -> VoiceInputEvent.DurationCapped
    DictationEvent.RouteChanged -> VoiceInputEvent.RouteChanged
    is DictationEvent.TranscriptReady -> null
}
