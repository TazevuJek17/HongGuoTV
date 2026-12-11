// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.screens

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/** 手机全屏的横向拖动：只预览，松手提交；取消或换集时丢弃预览。 */
internal fun Modifier.fullscreenSeekGesture(
    enabled: Boolean,
    playbackKey: Any,
    position: () -> Long,
    duration: () -> Long,
    onPreview: (Long?) -> Unit,
    onSeek: (Long) -> Unit,
): Modifier = pointerInput(enabled, playbackKey) {
    if (!enabled) return@pointerInput
    var anchor = 0L
    var total = 0f
    var length = 0L
    var target: Long? = null
    try {
        detectHorizontalDragGestures(
            onDragStart = {
                length = duration().coerceAtLeast(0L)
                anchor = position().coerceIn(0L, length)
                total = 0f
                target = null
            },
            onHorizontalDrag = { change, delta ->
                if (length > 0) {
                    change.consume()
                    total += delta
                    // 横划一屏最多调整两分钟，短视频按整集时长映射。
                    val span = minOf(length, 120_000L)
                    target = (anchor + (total / size.width.coerceAtLeast(1) * span).toLong())
                        .coerceIn(0L, length)
                    onPreview(target)
                }
            },
            onDragEnd = {
                target?.let(onSeek)
                target = null
                onPreview(null)
            },
            onDragCancel = {
                target = null
                onPreview(null)
            },
        )
    } finally {
        onPreview(null)
    }
}
