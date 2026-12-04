package com.sonlet.voiceinput

import com.sonlet.app.asr.model.ModelLocationResult

/**
 * 模型来源由宿主提供:SDK 不自带权重,也不下载。
 *
 * 实现方负责在 [locate] 里返回可用路径;SDK 只在需要时调用一次准备阶段,
 * 之后复用同一结果直到 [VoiceInputSession.release]。
 */
fun interface ModelProvider {
    suspend fun locate(): ModelLocationResult
}
