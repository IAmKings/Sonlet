package com.sonlet.voiceinput

import com.sonlet.app.dictation.core.DictationStyle

/** 一次识别交付。[resultId] 可用于宿主侧去重。 */
data class VoiceResult(
    val sessionId: Long,
    val resultId: String,
    val text: String,
    /** 未经过风格处理的原文;为空表示没有可回退的原文 */
    val original: String?,
    val style: DictationStyle,
    val durationMs: Long,
)
