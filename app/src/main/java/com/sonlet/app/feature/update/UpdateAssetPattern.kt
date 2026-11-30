package com.sonlet.app.feature.update

/**
 * 更新包的资产名必须和当前分发方式匹配。
 *
 * Release 里同时挂着 `Sonlet-<版本>-bundled-arm64-v8a.apk`(≈270MB) 和
 * `Sonlet-<版本>-managed-arm64-v8a.apk`(≈30MB)。之前用 `Sonlet-.*-arm64-v8a\.apk`
 * 一条正则通吃,两个资产都命中,库按名字排序取到 bundled —— managed 用户会被提示
 * 下载 270MB 的包,等于把"不带模型"的卖点又还回去了。
 */
internal fun apkAssetPatternFor(distribution: String): Regex =
    Regex(
        """Sonlet-.*-${Regex.escape(distribution)}-arm64-v8a\.apk$""",
        RegexOption.IGNORE_CASE,
    )
