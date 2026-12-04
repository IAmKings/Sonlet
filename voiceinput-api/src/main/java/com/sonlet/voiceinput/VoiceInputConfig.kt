package com.sonlet.voiceinput

import com.sonlet.app.dictation.core.DictationStyle

data class VoiceInputConfig(
    /** 单次录音上限,默认 30 秒;缓冲全程驻留内存,调大前先算内存(每秒 64 KB) */
    val maxDurationMs: Long = 30_000,
    /** 交付时使用的风格;运行中切换对当次交付生效由宿主自行重建会话 */
    val style: DictationStyle = DictationStyle.VERBATIM,
    /** 是否启用 VAD 分段。关闭后整段直送识别,短句更快、长句更慢 */
    val enableVad: Boolean = true,
    /** 识别线程数;0 表示用引擎默认值 */
    val numThreads: Int = 0,
)
