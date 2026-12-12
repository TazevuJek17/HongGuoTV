// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 「中性墨灰」色板 —— 对齐 UI Moments（github.com/guanmo-ai/ui-moments）的设计语言：
 * 纯中性黑灰打底、无彩色强调、9% 白的细描边、大圆角、克制的高光。
 *
 * token 名称沿用旧版（Ink/Rouge/Gold/Paper），只换色值，所有使用点自动跟随，
 * 避免在几百处调用里做易错的重命名。
 *
 * 关键约束：Rouge 现在是「近白」，它会作为选中态/主按钮的**背景**出现，
 * 这类位置的前景必须用 inkOnAccent（深色），否则就是白底白字。
 */
object Ink {
    val Abyss = Color(0xFF050505)
    val Deep = Color(0xFF0B0B0B)   // 页面底色
    val Base = Color(0xFF111111)   // 次级底
    val Surface = Color(0xFF161616) // 卡片
    val SurfaceHigh = Color(0xFF222222)
    val SurfaceTop = Color(0xFF2A2A2A)
    val Line = Color(0x17FFFFFF)   // 9% 白描边
    val LineSoft = Color(0x1FFFFFFF)
}

/** 强调色：UI Moments 用近白做 accent，--gallery-accent:#fafafa。 */
object Rouge {
    val Core = Color(0xFFFAFAFA)
    val Bright = Color(0xFFFAFAFA)
    val Deep = Color(0xFFC8C8C8)
    val Mist = Color(0x14FAFAFA)
    val Veil = Color(0x0FFAFAFA)
}

/** 次级强调：退成中性灰，不再有金色。 */
object Gold {
    val Core = Color(0xFFC8C8C8)
    val Bright = Color(0xFFFAFAFA)
    val Deep = Color(0xFF979797)
}

object Paper {
    val Pure = Color(0xFFFAFAFA)
    val Primary = Color(0xFFFAFAFA)
    val Secondary = Color(0xFFC8C8C8)
    val Tertiary = Color(0xFF979797)
    val Disabled = Color(0xFF5A5A5A)
}

/** 状态使用灰阶，配合文字和勾选标识。 */
object Signal {
    val Jade = Paper.Primary
    val Amber = Paper.Primary
    val Sky = Paper.Secondary
    val Rose = Color(0xFFFAFAFA)
}

/** 强调色（近白）之上的前景色。 */
val inkOnAccent: Color = Color(0xFF0B0B0B)

/** 半透明遮罩，用于图片上的文字与播放器控制层。 */
object Veil {
    val Scrim = Color(0xB3000000)
    val ScrimSoft = Color(0x66000000)
    val Glass = Color(0xCC101010)
    val GlassLight = Color(0x99FFFFFF)
}
