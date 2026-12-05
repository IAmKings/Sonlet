package com.sonlet.voiceinput

/**
 * 模型来源由宿主提供:SDK 不自带权重,也不下载。
 *
 * 实现方负责在 [locate] 里返回可用的模型位置;SDK 在准备阶段调用一次,
 * 之后复用同一结果直到 [VoiceInputSession.release]。
 */
fun interface ModelProvider {
    suspend fun locate(): VoiceInputModel
}
