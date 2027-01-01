// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.core

/** previous 为 null 表示解锁后跟随默认倍速。面板选档和手势锁定分别保存。 */
data class SeriesSpeed(val speed: Float, val locked: Boolean = false, val previous: Float? = null)

object PlaybackSpeed {
    val options = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 3f)
    fun normalize(value: Float) = value.takeIf { it in options } ?: 1f
    fun label(value: Float) = value.toString().removeSuffix(".0")+"×"
}
