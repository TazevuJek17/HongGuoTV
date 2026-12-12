// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp

private val MidnightScheme = darkColorScheme(
    primary = Rouge.Core,
    // accent 是近白，压在上面的文字必须用深色，否则白底白字。
    onPrimary = Ink.Deep,
    primaryContainer = Rouge.Deep,
    onPrimaryContainer = Ink.Deep,
    secondary = Gold.Core,
    onSecondary = Ink.Deep,
    tertiary = Signal.Sky,
    onTertiary = Ink.Deep,
    secondaryContainer = Ink.SurfaceTop,
    onSecondaryContainer = Paper.Primary,
    tertiaryContainer = Ink.SurfaceHigh,
    onTertiaryContainer = Paper.Primary,
    surfaceContainerLowest = Ink.Abyss,
    surfaceContainerLow = Ink.Base,
    surfaceContainer = Ink.Surface,
    surfaceContainerHigh = Ink.SurfaceHigh,
    surfaceContainerHighest = Ink.SurfaceTop,
    surfaceTint = Paper.Primary,
    inverseSurface = Paper.Primary,
    inverseOnSurface = Ink.Deep,
    inversePrimary = Ink.SurfaceHigh,
    errorContainer = Ink.SurfaceTop,
    onErrorContainer = Paper.Primary,
    background = Ink.Deep,
    onBackground = Paper.Primary,
    surface = Ink.Base,
    onSurface = Paper.Primary,
    surfaceVariant = Ink.SurfaceHigh,
    onSurfaceVariant = Paper.Secondary,
    outline = Ink.Line,
    outlineVariant = Ink.SurfaceTop,
    error = Signal.Amber,
    onError = Ink.Deep,
    scrim = Color.Black,
)

/**
 * 全局主题。刻意只保留一套夜间配色：影视内容在暗底上才有影院感，
 * 浅色主题会让海报失去沉浸度，也会破坏焦点描边的层次。
 */
@Composable
fun HongguoTheme(
    /** 用户在设置里选的界面缩放（1f = 100%）。与屏幕/系统字体缩放相乘，等比放大字体、圆角与布局。 */
    userScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val configuration = LocalConfiguration.current
    val widthDp = configuration.screenWidthDp.toFloat()
    val heightDp = configuration.screenHeightDp.toFloat()
    // 系统字体缩放一并计入，避免大字号辅助模式下布局溢出。
    val fontScale = configuration.fontScale
    // 手机竖屏：宽度 < 600dp。缩放基准从 1280×720（TV 设计稿）换成 411dp（手机逻辑宽度），
    // 否则 360dp 屏算出的系数 0.28 会被下限钳到 0.62，字小、留白大，整屏都是电视的呼吸感。
    val phone = widthDp < 600f
    val rawScale = if (phone) {
        userScale // Native dp/sp on phones; Compose applies system font scaling once.
    } else {
        minOf(widthDp / 1280f, heightDp / 720f).coerceIn(0.62f, 2.6f) * fontScale.coerceIn(0.85f, 1.3f) * userScale
    }
    val metrics = remember(rawScale, widthDp, phone) {
        UiMetrics(scale = rawScale, compact = widthDp < 1000f, phone = phone)
    }
    val typography = remember(metrics.scale) { hongguoTypography(metrics.scale) }
    val shapes = remember(metrics.scale) {
        Shapes(
            extraSmall = RoundedCornerShape(8.dp * metrics.scale),
            small = RoundedCornerShape(10.dp * metrics.scale),
            medium = RoundedCornerShape(16.dp * metrics.scale),
            large = RoundedCornerShape(24.dp * metrics.scale),
            extraLarge = RoundedCornerShape(24.dp * metrics.scale),
        )
    }
    CompositionLocalProvider(
        LocalUiMetrics provides metrics,
        LocalContentColor provides Paper.Primary,
    ) {
        MaterialTheme(colorScheme = MidnightScheme, typography = typography, shapes = shapes, content = content)
    }
}
