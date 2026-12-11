package com.hongguotv.nativeapp.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import com.hongguotv.nativeapp.ui.screens.fullscreenSeekGesture
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-mdpi")
class FullscreenSeekGestureTest {
    @get:Rule val compose = createAndroidComposeRule<PreviewActivity>()
    private var preview: Long? = null
    private val seeks = mutableListOf<Long>()

    private fun screen(start: Long = 30_000, enabled: Boolean = true) {
        compose.setContent {
            Box(Modifier.size(400.dp, 200.dp).testTag("video").fullscreenSeekGesture(
                enabled = enabled, playbackKey = "episode",
                position = { start }, duration = { 60_000 },
                onPreview = { preview = it }, onSeek = { seeks += it },
            ))
        }
    }

    @Test fun dragPreviewsAndSeeksOnlyAfterRelease() {
        screen()
        compose.onNodeWithTag("video").performTouchInput {
            down(Offset(100f, 100f))
            moveTo(Offset(240f, 100f), delayMillis = 100)
        }
        compose.runOnIdle {
            assertNotNull(preview)
            assertTrue(preview!! > 30_000)
            assertTrue(seeks.isEmpty())
        }
        compose.onNodeWithTag("video").performTouchInput { up() }
        compose.runOnIdle {
            assertEquals(1, seeks.size)
            assertTrue(seeks.single() > 30_000)
            assertNull(preview)
        }
    }

    @Test fun rightDragClampsToEnd() {
        screen(start = 59_000)
        compose.onNodeWithTag("video").performTouchInput {
            swipe(Offset(40f, 100f), Offset(360f, 100f), 300)
        }
        compose.runOnIdle { assertEquals(listOf(60_000L), seeks) }
    }

    @Test fun leftDragClampsToBeginning() {
        screen(start = 1_000)
        compose.onNodeWithTag("video").performTouchInput {
            swipe(Offset(360f, 100f), Offset(40f, 100f), 300)
        }
        compose.runOnIdle { assertEquals(listOf(0L), seeks) }
    }

    @Test fun cancelledDragDoesNotSeek() {
        screen()
        compose.onNodeWithTag("video").performTouchInput {
            down(Offset(80f, 100f))
            moveTo(Offset(300f, 100f), delayMillis = 100)
            cancel()
        }
        compose.runOnIdle { assertTrue(seeks.isEmpty()); assertNull(preview) }
    }

    @Test fun disabledGestureDoesNotSeek() {
        screen(enabled = false)
        compose.onNodeWithTag("video").performTouchInput {
            swipe(Offset(40f, 100f), Offset(360f, 100f), 300)
        }
        compose.runOnIdle { assertTrue(seeks.isEmpty()); assertNull(preview) }
    }
}
