package com.hongguotv.nativeapp.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.hongguotv.nativeapp.ui.screens.WidePortraitFullscreenAction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.hongguotv.nativeapp.ui.screens.WidePortraitMedia
import com.hongguotv.nativeapp.ui.screens.widePortraitTopSpace
import com.hongguotv.nativeapp.ui.theme.HongguoTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w375dp-h667dp-mdpi")
class WidePortraitMediaTest {
    @get:Rule val compose = createAndroidComposeRule<PreviewActivity>()

    @Test fun suppliedScreenshotGeometryMatchesReference() {
        // 用户同尺寸截图：容器从322到2450，视频高648；参考顶边约817。
        val top = 322f + widePortraitTopSpace(2128.dp, 648.dp).value
        assertEquals(817f, top, 16f)
    }

    @Test fun fullscreenActionIsBelowVideoAndStillWorks() {
        var called = false
        compose.setContent { HongguoTheme {
            Box(Modifier.fillMaxSize()) {
                WidePortraitMedia(211.dp, 70.dp,
                    danmaku = { Box(Modifier.fillMaxSize().testTag("comments")) },
                    video = { Box(Modifier.fillMaxSize().testTag("video")) })
                Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { error("Fullscreen tap leaked to video") } })
                WidePortraitFullscreenAction(281.dp) { called = true }
            }
        } }
        val video = compose.onNodeWithTag("video").getUnclippedBoundsInRoot()
        val action = compose.onNodeWithText("全屏观看").getUnclippedBoundsInRoot()
        assertTrue("Action overlaps video", action.top >= video.bottom)
        assertEquals(70.dp, video.top)
        compose.onNodeWithText("全屏观看").performTouchInput { click() }
        compose.runOnIdle { assertTrue(called) }
    }

    @Test fun hidingControlsDoesNotMoveTheVideo() {
        var visible by mutableStateOf(true)
        compose.setContent { HongguoTheme {
            Box(Modifier.fillMaxSize()) {
                WidePortraitMedia(211.dp, 70.dp, danmaku = {},
                    video = { Box(Modifier.fillMaxSize().testTag("video")) })
                AnimatedVisibility(visible) { WidePortraitFullscreenAction(281.dp) {} }
            }
        } }
        val initial = compose.onNodeWithTag("video").getUnclippedBoundsInRoot()
        compose.runOnIdle { visible = false }
        compose.waitForIdle()
        compose.onNodeWithText("全屏观看").assertDoesNotExist()
        assertEquals(initial, compose.onNodeWithTag("video").getUnclippedBoundsInRoot())
    }
}
