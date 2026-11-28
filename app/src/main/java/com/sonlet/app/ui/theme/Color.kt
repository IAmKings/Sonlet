package com.sonlet.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 语义扩展色。Amber Roundel 没有成功/错误色板——成功用琥珀圆盘表示,
 * 错误用白色正文 + 琥珀色操作链接表示。这里保留结构只为兼容既有调用点,
 * 取值一律落在令牌上,不再引入第二强调色。
 */
data class SonletExtendedColors(
    val success: Color,
    val warning: Color,
)

val SonletExtended = SonletExtendedColors(
    success = AmberColors.Amber,
    warning = AmberColors.Grey,
)
