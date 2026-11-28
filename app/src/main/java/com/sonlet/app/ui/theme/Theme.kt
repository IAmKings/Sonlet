package com.sonlet.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Amber Roundel 主题(DESIGN.md §1–§3)。
 *
 * 只提供深色:样式本身就是"打在近黑底上的琥珀圆盘",派生浅色会让同一套组件
 * 分叉出两种性格,和"严格按这套风格"的要求冲突,所以不跟随系统明暗。
 */
private val AmberScheme: ColorScheme = darkColorScheme(
    primary = AmberColors.Amber,
    onPrimary = AmberColors.OnAmber,
    primaryContainer = AmberColors.Amber,
    onPrimaryContainer = AmberColors.OnAmber,
    secondary = AmberColors.Grey,
    onSecondary = AmberColors.Stage,
    secondaryContainer = AmberColors.Pressed,
    onSecondaryContainer = AmberColors.Text,
    tertiary = AmberColors.Amber,
    onTertiary = AmberColors.OnAmber,
    background = AmberColors.Stage,
    onBackground = AmberColors.Text,
    surface = AmberColors.Stage,
    onSurface = AmberColors.Text,
    surfaceVariant = AmberColors.Pressed,
    onSurfaceVariant = AmberColors.Grey,
    surfaceContainer = AmberColors.Stage,
    surfaceContainerHigh = AmberColors.Stage,
    surfaceContainerHighest = AmberColors.Pressed,
    outline = AmberColors.Keyline,
    outlineVariant = AmberColors.Hairline,
    error = AmberColors.Text,
    onError = AmberColors.Stage,
    errorContainer = AmberColors.Pressed,
    onErrorContainer = AmberColors.Text,
    inverseSurface = AmberColors.Text,
    inverseOnSurface = AmberColors.Stage,
    scrim = AmberColors.Stage,
)

val LocalSonletExtendedColors = staticCompositionLocalOf { SonletExtended }

/** [darkTheme] 仅为兼容旧调用点保留:Amber Roundel 只有深色外观。 */
@Composable
fun SonletTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalSonletExtendedColors provides SonletExtended) {
        MaterialTheme(
            colorScheme = AmberScheme,
            typography = SonletTypography,
            content = content,
        )
    }
}

object SonletTheme {
    val extended: SonletExtendedColors
        @Composable get() = LocalSonletExtendedColors.current
}
