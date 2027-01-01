// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import com.hongguotv.nativeapp.ui.screens.SpeedFeedback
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
    private val rates = PlaybackRates("A", 1.25f, { null }, { _, speed -> writes.add(speed?.speed) }, {})
    private val video get() = compose.onNodeWithTag("video")
    private var taps = 0
    private var doubleTaps = 0
    private var seeks = 0
    private var playing = true

    private var swipes = 0
    private fun screen(enabled: Boolean = true, fullscreen: Boolean = false, feedback: Boolean = false) {
        compose.setContent {
            val key = episode.intValue
            Box(Modifier.size(400.dp, 300.dp).testTag("video")
                .speedHoldGesture(enabled, key, rates, fullWidthUnlock = fullscreen) { playing }
                .then(if (fullscreen) Modifier else Modifier.pointerInput(Unit) {
                    detectVerticalDragGestures(onDragEnd = { swipes++ }) { _, _ -> }
                })
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { taps++ }, onDoubleTap = { doubleTaps++ })
                }
                .fullscreenSeekGesture(
                    enabled = true, playbackKey = key, position = { 20_000L }, duration = { 60_000L },
                    onPreview = {}, onSeek = { seeks++ },
                )) {
                if (feedback) SpeedFeedback(rates, fullWidthUnlock = fullscreen)
            }
        }
    }

    private fun press(x: Float = 45f) {
        video.performTouchInput { down(Offset(x, 150f)) }
        compose.mainClock.advanceTimeBy(700L)
        video.performTouchInput { advanceEventTime(700L) }
    }

    private fun lock(triple: Boolean = false, x: Float = 45f) {
        press(x)
        video.performTouchInput {
            if (triple) moveTo(Offset(x, 70f))
            moveTo(Offset(x, 220f))
            up()
        }
        compose.runOnIdle {
            assertNotNull(rates.locked)
            assertEquals(if (triple) 3f else 2f, rates.effective)
        }
    }

    @Test fun swipeUpRestoresOriginalSpeedAfterLockHintHasDisappeared() {
        screen(feedback = true)
        compose.runOnIdle { rates.select(1.75f) }
        lock()
        compose.onNodeWithText("两侧上滑解锁", substring = true).assertIsDisplayed()
        compose.mainClock.advanceTimeBy(4500)
        compose.onNodeWithText("两侧上滑解锁", substring = true).assertDoesNotExist()
        compose.runOnIdle { assertNotNull(rates.locked); assertNull(rates.notice) }
        video.performTouchInput {
            down(Offset(355f, 220f))
            moveTo(Offset(355f, 110f))
        }
        compose.onNodeWithText("松手解锁 · 恢复 1.75×").assertIsDisplayed()
        compose.runOnIdle { assertEquals(2f, rates.effective) }
        video.performTouchInput { up() }
        compose.onNodeWithText("已解锁 · 1.75×").assertIsDisplayed()
        compose.mainClock.advanceTimeBy(1800)
        compose.onNodeWithText("已解锁", substring = true).assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(1.75f, rates.effective)
            assertNull(rates.locked)
            assertEquals(listOf(1.75f, 2f, 1.75f), writes)
            assertEquals(0, swipes + seeks + taps + doubleTaps)
        }
    }

    @Test fun portraitCentreChangesEpisodeButEdgeUnlocksTripleEvenWhenPaused() {
        screen()
        lock(triple = true, x = 355f)
        video.performTouchInput { swipe(Offset(200f, 200f), Offset(200f, 60f), 200) }
        compose.runOnIdle {
            assertEquals(1, swipes)
            assertEquals(3f, rates.effective)
            episode.intValue++
            playing = false
        }
        video.performTouchInput { swipe(Offset(40f, 200f), Offset(45f, 60f), 160) }
        compose.runOnIdle {
            assertEquals(1, swipes)
            assertEquals(1.25f, rates.effective)
            assertTrue(rates.followsDefault)
            assertEquals(listOf(3f, null), writes)
        }
    }

    @Test fun fullscreenAllowsCentreSwipeToUnlockAndHorizontalSeekStillWorks() {
        screen(fullscreen = true)
        lock(triple = true)
        video.performTouchInput { swipe(Offset(355f, 160f), Offset(90f, 120f), 190) }
        compose.runOnIdle { assertEquals(1, seeks); assertNotNull(rates.locked) }
        video.performTouchInput { swipe(Offset(200f, 200f), Offset(201f, 80f), 190) }
        compose.runOnIdle {
            assertNull(rates.locked)
            assertEquals(1.25f, rates.effective)
            assertEquals(1, seeks)
            assertEquals(0, taps + doubleTaps)
        }
    }

    @Test fun cancellationShortDragReversalAndSecondFingerKeepTheLock() {
        screen()
        lock()
        video.performTouchInput {
            down(Offset(50f, 180f))
            moveTo(Offset(50f, 60f))
            cancel()
        }
        video.performTouchInput { swipe(Offset(50f, 180f), Offset(50f, 156f), 130) }
        video.performTouchInput {
            down(Offset(50f, 180f))
            moveTo(Offset(50f, 60f))
            moveTo(Offset(50f, 179f))
            up()
        }
        video.performTouchInput {
            down(0, Offset(50f, 180f))
            moveTo(0, Offset(50f, 60f))
            down(1, Offset(100f, 160f))
            up(1)
            up(0)
        }
        compose.runOnIdle {
            assertFalse(rates.unlockReady)
            assertNotNull(rates.locked)
            assertEquals(2f, rates.effective)
            assertEquals(listOf(2f), writes)
            assertEquals(0, swipes + seeks)
        }
    }

    @Test fun swipeUpAfterHoldingAgainUnlocksInsteadOfChangingToTriple() {
        screen()
        lock()
        press(355f)
        video.performTouchInput { moveTo(Offset(355f, 60f)); up() }
        compose.runOnIdle {
            assertEquals(1.25f, rates.effective)
            assertEquals(listOf(2f, null), writes)
            assertEquals(0, swipes)
        }
    }

    @Test fun manualSpeedsAreNotTreatedAsLocks() {
        screen()
        for (chosen in listOf(2f, 3f)) {
            compose.runOnIdle { rates.select(chosen) }
            video.performTouchInput { swipe(Offset(45f, 200f), Offset(45f, 65f), 160) }
            compose.runOnIdle { assertEquals(chosen, rates.effective); assertNull(rates.locked) }
        }
        assertEquals(2, swipes)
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
