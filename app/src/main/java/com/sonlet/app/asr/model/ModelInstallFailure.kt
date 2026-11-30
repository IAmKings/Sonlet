package com.sonlet.app.asr.model

/**
 * 模型下载失败是否因为「当前网络被判定为计费网络」。
 *
 * 典型场景:手机连着 Wi-Fi,但默认网络是走蜂窝的 VPN,系统把 tun0 标成 metered,
 * SDK 的 `TransferPolicy(allowMeteredNetwork = false)` 就会拒下并返回
 * `NETWORK_DISALLOWED`。这不该当成"没网",而应该给用户一次显式选择。
 */
internal fun isMeteredDownloadBlocked(reason: String): Boolean =
    reason.contains("NETWORK_DISALLOWED", ignoreCase = true)
