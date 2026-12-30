// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hongguotv.core.PlaybackSpeed

/** 一次手势只借用当前播放器。选档或松手确认锁定时才记住本剧的速度。 */
internal class PlaybackRates(
    initialId: String,
    val default: Float,
    private val read: (String) -> Float?,
    private val write: (String, Float?) -> Unit,
    private val applyRate: (Float) -> Unit,
) {
    data class Hold(val speed: Float, val lockOnRelease: Boolean = false)
    class Locked(val previous: Float?)

    private var id = initialId
    private var saved by mutableStateOf(read(initialId))
    var hold by mutableStateOf<Hold?>(null)
        private set
    var locked by mutableStateOf<Locked?>(null)
        private set
    val followsDefault get() = saved == null
    val fixed get() = saved ?: default
    val effective get() = hold?.speed ?: fixed

    fun enterSeries(newId: String) {
        if (newId == id) return
        id = newId
        hold = null
        locked = null
        saved = read(id)
        applyRate(fixed)
    }

    /** null 表示取消本剧的单独设置。 */
    fun select(value: Float?) {
        if (value != null && value !in PlaybackSpeed.options) return
        hold = null
        locked = null
        saved = value
        write(id, value)
        applyRate(fixed)
    }

    fun beginHold() {
        locked = null
        // 已经在 3× 观看时，按住屏幕不应降速。
        hold = Hold(maxOf(fixed, 2f))
        applyRate(effective)
    }

    fun updateHold(triple: Boolean, lock: Boolean) {
        val active = hold ?: return
        val next = Hold(if (triple) 3f else active.speed, lock)
        if (next != active) {
            hold = next
            if (active.speed != next.speed) applyRate(next.speed)
        }
    }

    fun finishHold(releasedNormally: Boolean) {
        val active = hold ?: return
        hold = null
        if (releasedNormally && active.lockOnRelease) {
            val before = saved
            select(active.speed)
            locked = Locked(before)
        } else {
            applyRate(fixed)
        }
    }

    fun cancelHold() = finishHold(releasedNormally = false)

    fun clearNotice() { locked = null }

    fun undoLock(notice: Locked) {
        if (locked === notice) select(notice.previous)
    }
}
