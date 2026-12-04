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

    /** 交付通道;不做编辑器插入,文本交给宿主 */
    val results: Flow<VoiceResult>

    /** 前置检查;返回非 null 表示现在不能 start */
    fun canStart(): VoiceInputError?

    fun start()

    fun finish()

    fun cancel()

    /** 释放录音、模型句柄与协程;之后调用 [start] 会被忽略 */
    fun release()
}
