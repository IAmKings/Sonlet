package com.sonlet.voiceinput

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * 一次接入会话。生命周期由宿主掌控:创建 → start/finish 循环 → release。
 *
 * 线程契约:`state` 只在主线程更新;`results` 在 SDK 内部串行交付。
 */
interface VoiceInputSession {
    val state: StateFlow<VoiceInputState>

    /** 交付通道;不做编辑器插入,文本交给宿主。只允许收集一次 */
    val results: Flow<VoiceResult>

    /** 轻提示类事件;允许丢弃 */
    val events: Flow<VoiceInputEvent>

    /** 前置检查;返回非 null 表示现在不能 start */
    fun canStart(): VoiceInputError?

    fun start()

    fun finish()

    fun cancel()

    /** 切换后续交付使用的风格;只影响之后的会话结果,不改已交付的内容 */
    fun setStyle(style: com.sonlet.app.dictation.core.DictationStyle)

    /** 模型装好后重试装载(宿主调用安装器之后) */
    fun retryModel()

    /** 关掉错误态,回到待机 */
    fun dismissError()

    /** 宿主进入后台:撤销队列里尚未交付的结果 */
    fun onAppBackgrounded()

    /** 音频路由变化(耳机拔出等);采集阶段取消,转写阶段继续 */
    fun onAudioRouteInterrupted()

    /** 释放录音、模型句柄与协程;之后调用 [start] 会被忽略 */
    fun release()
}
