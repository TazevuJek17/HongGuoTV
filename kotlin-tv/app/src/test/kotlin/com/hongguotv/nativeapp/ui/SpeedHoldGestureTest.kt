// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.hongguotv.nativeapp.ui.player.PlaybackRates
import com.hongguotv.nativeapp.ui.screens.fullscreenSeekGesture
import com.hongguotv.nativeapp.ui.screens.speedHoldGesture
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-mdpi")
class SpeedHoldGestureTest {
    @get:Rule val compose = createAndroidComposeRule<PreviewActivity>()
    private val episode = mutableIntStateOf(1)
    private val writes = mutableListOf<Float?>()
    private val rates = PlaybackRates("A", 1.25f, { null }, { _, speed -> writes.add(speed) }, {})
    private val video get() = compose.onNodeWithTag("video")
    private var taps = 0
    private var doubleTaps = 0
    private var seeks = 0
    private var playing = true

    private fun screen(enabled: Boolean = true) {
        compose.setContent {
            val key = episode.intValue
            Box(Modifier.size(400.dp, 300.dp).testTag("video")
                .speedHoldGesture(enabled, key, rates) { playing }
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { taps++ }, onDoubleTap = { doubleTaps++ })
                }
                .fullscreenSeekGesture(
                    enabled = true, playbackKey = key, position = { 20_000L }, duration = { 60_000L },
                    onPreview = {}, onSeek = { seeks++ },
                ))
        }
    }

    private fun press(x: Float = 45f) {
        video.performTouchInput { down(Offset(x, 150f)) }
        compose.mainClock.advanceTimeBy(700L)
        video.performTouchInput { advanceEventTime(700L) }
    }

    @Test fun bothEdgesTemporarilyBoostWithoutSeekingOrTapping() {
        screen()
        for (x in listOf(45f, 355f)) {
            press(x)
            compose.runOnIdle { assertEquals(2f, rates.effective) }
            video.performTouchInput { moveTo(Offset(200f, 80f)) }
            compose.runOnIdle { assertEquals(3f, rates.effective) }
            video.performTouchInput { up() }
            compose.mainClock.advanceTimeBy(500)
            compose.runOnIdle {
                assertEquals(1.25f, rates.effective)
                assertTrue(writes.isEmpty())
                assertEquals(0, taps + doubleTaps + seeks)
            }
        }
    }

    @Test fun slideBackDownCanLockTripleSpeedAndUndo() {
        screen()
        press()
        video.performTouchInput {
            moveTo(Offset(45f, 80f))
            moveTo(Offset(45f, 155f))
        }
        compose.runOnIdle {
            assertTrue(rates.hold!!.lockOnRelease)
            assertTrue(writes.isEmpty())
        }
        video.performTouchInput { up() }
        compose.runOnIdle {
            assertEquals(listOf(3f), writes)
            rates.undoLock(requireNotNull(rates.locked))
            assertEquals(1.25f, rates.effective)
        }
    }

    @Test fun returningBeforeReleaseOrCancellingNeverPersistsLock() {
        screen()
        press()
        video.performTouchInput { moveTo(Offset(45f, 230f)) }
        compose.runOnIdle { assertTrue(rates.hold!!.lockOnRelease) }
        video.performTouchInput { moveTo(Offset(45f, 155f)); up() }
        press()
        video.performTouchInput { moveTo(Offset(45f, 230f)); cancel() }
        compose.runOnIdle {
            assertEquals(1.25f, rates.effective)
            assertTrue(writes.isEmpty())
        }
    }

    @Test fun changeOfEpisodeCancelsLockAndReleasesSpeed() {
        screen()
        press()
        video.performTouchInput { moveTo(Offset(45f, 240f)) }
        compose.runOnIdle { assertTrue(rates.hold!!.lockOnRelease); episode.intValue++ }
        compose.runOnIdle { assertNull(rates.hold) }
        video.performTouchInput { up() }
        compose.runOnIdle { assertEquals(1.25f, rates.effective); assertTrue(writes.isEmpty()) }
    }

    @Test fun fastSwipeAndDoubleTapStillReachOriginalHandlers() {
        screen()
        video.performTouchInput { swipe(Offset(42f, 150f), Offset(280f, 150f), 250) }
        video.performTouchInput { doubleClick(Offset(340f, 150f)) }
        compose.mainClock.advanceTimeBy(600)
        compose.runOnIdle {
            assertEquals(1, seeks)
            assertEquals(1, doubleTaps)
            assertNull(rates.hold)
        }
    }

    @Test fun centreAndPausedPlaybackNeverBoost() {
        screen()
        press(200f)
        compose.runOnIdle { assertNull(rates.hold) }
        video.performTouchInput { up() }
        playing = false
        press()
        compose.runOnIdle { assertNull(rates.hold) }
        video.performTouchInput { up() }
    }

    @Test fun gestureCannotStartBehindAnOpenPanel() {
        screen(enabled = false)
        press()
        compose.runOnIdle { assertNull(rates.hold) }
        video.performTouchInput { up() }
    }
}
