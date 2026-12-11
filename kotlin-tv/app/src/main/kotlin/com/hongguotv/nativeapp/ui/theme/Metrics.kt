// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 电视、盒子、手机的屏幕密度差异很大：同一份 dp 在 960dp 宽的面板和 1920dp 宽的面板上
 * 观感完全不同。这里以 1280×720dp 为设计基准，按较短边等比缩放，
 * 让字号、圆角、留白在所有设备上保持同样的视觉比例。
 *
 * [phone] 是手机竖屏形态（宽度 < 600dp）。手机不再按 1280 基准缩放——那会把字号压到
 * 0.28 倍、被下限钳在 0.62，字小得像蚂蚁；手机改以 411dp（主流旗舰逻辑宽度）为基准，
 * 缩放系数稳定在 1 附近，同时把留白、列数换成手机习惯的量级。
 */
data class UiMetrics(val scale: Float, val compact: Boolean, val phone: Boolean = false) {
    val gutter: Dp get() = (when {
        phone -> 16.dp
        compact -> 28.dp
        else -> 44.dp
    }) * scale
    val railGap: Dp get() = (if (phone) 12.dp else 24.dp) * scale
    // 圆角对齐 UI Moments 的 --r-sm:10 / --r-md:16 / --r-lg:24。
    val cardRadius: Dp get() = (if (phone) 12.dp else 14.dp) * scale
    val heroRadius: Dp get() = (if (phone) 24.dp else 26.dp) * scale

    /**
     * 海报网格列数。手机竖屏 3 列（红果/B 站手机版的一致量级）；
     * 其余沿用原来的 compact / 大屏两档。
     */
    fun gridColumns(compactValue: Int = 5, wideValue: Int = 6): Int = when {
        phone -> 2
        compact -> compactValue
        else -> wideValue
    }

    fun dp(value: Float): Dp = (value * scale).dp
    fun dp(value: Int): Dp = (value * scale).dp
    fun sp(value: Float): TextUnit = (value * scale).sp
}

val LocalUiMetrics = compositionLocalOf { UiMetrics(1f, false) }

val ui: UiMetrics
    @Composable @ReadOnlyComposable get() = LocalUiMetrics.current

/** 设计稿数值 → 当前屏幕尺寸。 */
@Composable
@ReadOnlyComposable
fun d(value: Number): Dp = ui.dp(value.toFloat())
