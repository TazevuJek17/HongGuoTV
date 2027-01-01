// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui

import com.hongguotv.core.SeriesSpeed
import android.os.Looper
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.robolectric.Shadows.shadowOf
import com.hongguotv.nativeapp.Library
import com.hongguotv.nativeapp.ui.player.PlaybackRates
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 经正式写入队列提交后重新打开，检查跨进程使用的 SharedPreferences 数据。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlaybackSpeedStorageTest {
    @get:Rule val compose = createAndroidComposeRule<PreviewActivity>()

    @Before fun attachRoot() { compose.setContent {} }

    private fun reopen(block: (Library) -> Unit) {
        val library = Library(compose.activity)
        var failure: Throwable? = null
        try {
            compose.runOnIdle { library.loadAsync(onFailure = { failure = it }, onReady = {}) }
            compose.waitUntil(timeoutMillis = 6000) {
                // 后台读取结果通过 Handler 交给主线程，Robolectric 的主队列在测试中默认暂停。
                shadowOf(Looper.getMainLooper()).idle()
                library.isLoaded || failure != null
            }
            failure?.let { throw it }
            compose.runOnIdle { block(library) }
        } finally {
            assertTrue(library.closeAndAwait(6))
        }
    }

    @Test fun persistedSelectionSurvivesReopeningButTemporarySpeedDoesNot() {
        reopen { library ->
            library.playbackSpeed = 1.25f
            val rates = PlaybackRates("A", library.playbackSpeed,
                library::seriesSpeed, library::setSeriesSpeed, {})
            rates.select(1.5f)
            rates.select(1.75f)
            rates.beginHold()
            rates.updateHold(triple = true, lock = false)
            rates.finishHold(true)
            rates.enterSeries("B")
            rates.beginHold()
            rates.updateHold(triple = false, lock = true)
            rates.finishHold(true)
        }
        reopen { library ->
            assertEquals(1.75f, library.seriesSpeed("A")?.speed)
            assertEquals(2f, library.seriesSpeed("B")?.speed)
            assertEquals(1.25f, library.playbackSpeed)
            library.removeHistory("A")
        }
        reopen { library ->
            assertNull(library.seriesSpeed("A"))
            assertEquals(2f, library.seriesSpeed("B")?.speed)
            library.resetPlaybackPreferences()
        }
        reopen { library ->
            assertEquals(1f, library.playbackSpeed)
            assertNull(library.seriesSpeed("B"))
        }
    }

    @Test fun lockRoundTripsAndUnlockRestoresPreviousFixedRateOnDisk() {
        fun controller(library: Library) = PlaybackRates("A", library.playbackSpeed,
            library::seriesSpeed, library::setSeriesSpeed, {})
        reopen { library ->
            controller(library).apply {
                select(1.75f)
                beginHold()
                updateHold(triple = true, lock = true)
                finishHold(true)
                clearNotice()
            }
        }
        reopen { library ->
            val rates = controller(library)
            assertEquals(3f, rates.effective)
            assertEquals(1.75f, rates.restoreSpeed)
            rates.undoLock(requireNotNull(rates.locked))
        }
        reopen { library ->
            val rates = controller(library)
            assertEquals(1.75f, rates.fixed)
            assertNull(rates.locked)
        }
    }

    @Test fun restoringDefaultAndClearingHistoryRemoveOverridesFromDisk() {
        reopen { library ->
            library.setSeriesSpeed("A", SeriesSpeed(3f))
            library.setSeriesSpeed("B", SeriesSpeed(.5f))
            library.setSeriesSpeed("A", null)
        }
        reopen { library ->
            assertNull(library.seriesSpeed("A"))
            assertEquals(.5f, library.seriesSpeed("B")?.speed)
            library.clearHistory()
        }
        reopen { library -> assertNull(library.seriesSpeed("B")) }
    }
}
