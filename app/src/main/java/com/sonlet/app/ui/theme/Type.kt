package com.sonlet.app.ui.theme

import androidx.compose.material3.Typography

/**
 * Material 排版槽位到 Amber Roundel 角色的映射。
 * 界面里优先直接用 [AmberType] 的角色样式;这里的映射只为 Material 组件兜底。
 */
val SonletTypography = Typography(
    headlineSmall = AmberType.pageTitle,
    titleLarge = AmberType.pageTitle,
    titleMedium = AmberType.rowTitle,
    bodyLarge = AmberType.body,
    bodyMedium = AmberType.rowOverline,
    labelLarge = AmberType.capsuleLabel,
    labelSmall = AmberType.capsCaption,
)
