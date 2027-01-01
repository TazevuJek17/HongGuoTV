// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.setValue
import com.hongguotv.core.PlaybackSpeed
import com.hongguotv.core.SeriesSpeed

/** 手势锁定随本剧保存。屏幕上的提示到期不影响解锁。 */
internal class PlaybackRates(
    initialId: String,
    val default: Float,
    private val read: (String) -> SeriesSpeed?,
    private val write: (String, SeriesSpeed?) -> Unit,
    private val applyRate: (Float) -> Unit,
) {
    data class Hold(val speed: Float, val lockOnRelease: Boolean = false)
    enum class Notice { LOCKED, RESTORED }

    private var id = initialId
    // 重新进入同一部剧时刷新对象身份，旧提示或未结束的手势不能解开新锁。
    private var saved by mutableStateOf(read(initialId)?.copy(), referentialEqualityPolicy())
    var hold by mutableStateOf<Hold?>(null)
        private set
    var notice by mutableStateOf<Notice?>(null)
        private set
    var unlockReady by mutableStateOf(false)
        private set
    val locked get() = saved?.takeIf { it.locked }
    val restoreSpeed get() = locked?.previous ?: default
    val followsDefault get() = saved == null
    val fixed get() = saved?.speed ?: default
    val effective get() = hold?.speed ?: fixed

    fun enterSeries(newId: String) {
        if (newId == id) return
        id = newId
        update(read(id)?.copy(), persist = false)
    }

    /** null 表示取消本剧的单独设置。 */
    fun select(value: Float?) {
        if (value != null && value !in PlaybackSpeed.options) return
        update(value?.let { SeriesSpeed(it) })
    }

    private fun update(value: SeriesSpeed?, persist: Boolean = true) {
        hold = null
        unlockReady = false
        notice = null
        saved = value
        if (persist) write(id, value)
        applyRate(fixed)
    }

    fun beginHold() {
        if (locked != null) return
        notice = null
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
            update(SeriesSpeed(active.speed, locked = true, previous = saved?.speed))
            notice = Notice.LOCKED
        } else {
            applyRate(fixed)
        }
    }

    fun cancelHold() {
        unlockReady = false
        finishHold(releasedNormally = false)
    }

    fun clearNotice() { notice = null }

    fun previewUnlock(lock: SeriesSpeed, ready: Boolean) {
        if (locked === lock) unlockReady = ready
    }

    fun undoLock(lock: SeriesSpeed) {
        if (locked !== lock) return
        select(lock.previous)
        notice = Notice.RESTORED
    }
}
