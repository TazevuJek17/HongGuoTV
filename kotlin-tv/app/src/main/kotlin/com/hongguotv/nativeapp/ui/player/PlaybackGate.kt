// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.player

/** 主线程使用。退后台后到达的取流结果只记录播放意图，不让播放器自动出声。 */
internal class PlaybackGate {
    private var background = false
    private var pending = false

    fun background(playRequested: Boolean) {
        if (!background) pending = playRequested
        background = true
    }

    fun requestPlay(): Boolean {
        if (background) pending = true
        return !background
    }

    fun pause() { pending = false }

    fun foreground(): Boolean {
        background = false
        return pending.also { pending = false }
    }
}
