package com.sonlet.app.audio.vad

/** 语音分段结果 */
class SpeechSegments(val segments: List<FloatArray>) {
    val isEmpty: Boolean get() = segments.isEmpty()
    val totalSamples: Long get() = segments.sumOf { it.size.toLong() }
}

/**
 * 语音活动检测抽象(P1 FR-103)。
 * 实现负责:静音阈值、最短语音时长、长句切分([SpeechSegments] 内多段)。
 */
interface SpeechSegmenter {
    /**
     * 对完整 PCM 输入做离线分段;无语音时返回空列表(可提前跳过识别)。
     *
     * 实现必须在后台线程完成:30s 音频要跑约 937 次窗口推理,放在调用方线程
     * (通常是主线程)会直接卡住 UI。
     */
    suspend fun segment(samples: FloatArray, sampleRate: Int): SpeechSegments
}
