// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.screens

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.hongguotv.core.SeriesSpeed
import com.hongguotv.nativeapp.ui.player.PlaybackRates
import kotlin.math.abs
import kotlin.math.min

/**
 * 长按成立前不消费按下或移动。先滑动就继续交给原来的拖进度、切集和双击识别器。
 * 成立后抢在 Main 阶段前消费移动和抬起，直到这一轮触摸结束。
 */
internal fun Modifier.speedHoldGesture(
    enabled: Boolean,
    playbackKey: Any,
    rates: PlaybackRates,
    fullWidthUnlock: Boolean = false,
    canStart: () -> Boolean,
): Modifier = pointerInput(enabled, playbackKey, rates, fullWidthUnlock) {
    if (!enabled) return@pointerInput
    val pass = PointerEventPass.Initial
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = pass)
        if (down.isConsumed) return@awaitEachGesture
        val edge = min(size.width * 0.25f, 144.dp.toPx())
        val onSide = down.position.x <= edge || down.position.x >= size.width - edge
        val locked = rates.locked
        if (locked != null) {
            // 竖屏中间仍可上下切集。已锁定时直接上滑即可解锁，暂停也能操作。
            if (onSide || fullWidthUnlock) awaitSpeedUnlock(down, rates, locked)
            return@awaitEachGesture
        }
        if (!onSide || !canStart()) return@awaitEachGesture

        val slop = viewConfiguration.touchSlop
        val interrupted = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            while (true) {
                val event = awaitPointerEvent(pass)
                val change = event.changes.singleOrNull() ?: break
                if (change.id != down.id || !change.pressed || change.isConsumed ||
                    (change.position - down.position).getDistance() > slop
                ) break
            }
            true
        } ?: false
        if (interrupted || !canStart() || rates.locked != null) return@awaitEachGesture

        val distance = min(44.dp.toPx(), size.height * 0.15f).coerceAtLeast(slop * 2f)
        val origin = down.position.y
        var highest = origin
        var triple = false
        var normalUp = false
        rates.beginHold()
        try {
            while (true) {
                val event = awaitPointerEvent(pass)
                val change = event.changes.singleOrNull()
                if (change == null || change.id != down.id || change.isConsumed) {
                    // 第二根手指或系统取消都不能误锁定，也不让剩余的手指触发切集。
                    rates.cancelHold()
                    event.changes.forEach { it.consume() }
                    if (event.changes.none { it.pressed }) break
                    continue
                }
                normalUp = change.changedToUp()
                change.consume()
                if (!change.pressed) break
                val y = change.position.y
                if (origin - y >= distance) triple = true
                // 先上滑到 3× 再下滑也能锁定。松手前滑回可撤销锁定。
                if (triple) highest = min(highest, y)
                rates.updateHold(triple, lock = y - highest >= distance)
            }
        } finally {
            rates.finishHold(normalUp)
        }
    }
}

/** 只接管方向明确的上滑。抬手才解锁，滑回原处、多指、切集和系统取消均保留原锁。 */
private suspend fun AwaitPointerEventScope.awaitSpeedUnlock(
    down: PointerInputChange,
    rates: PlaybackRates,
    lock: SeriesSpeed,
) {
    val slop = viewConfiguration.touchSlop
    val distance = min(44.dp.toPx(), size.height * 0.15f).coerceAtLeast(slop * 2f)
    var claimed = false
    try {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.singleOrNull()
            if (change == null || change.id != down.id || change.isConsumed || rates.locked !== lock) {
                if (claimed) event.changes.forEach { it.consume() }
                return
            }
            val up = down.position.y - change.position.y
            if (!claimed) {
                val horizontal = abs(change.position.x - down.position.x)
                if (abs(up) <= slop && horizontal <= slop) {
                    if (!change.pressed) return
                    continue
                }
                if (up <= horizontal) return
                claimed = true
            }
            val released = change.changedToUp()
            change.consume()
            if (!change.pressed) {
                if (released && up >= distance) rates.undoLock(lock)
                return
            }
            rates.previewUnlock(lock, up >= distance)
        }
    } finally {
        rates.previewUnlock(lock, false)
    }
}
