// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import com.hongguotv.nativeapp.ui.screens.ControlChip
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.hongguotv.core.PlaybackSpeed
import com.hongguotv.nativeapp.ui.player.PlaybackRates
import com.hongguotv.nativeapp.ui.screens.PhoneSpeedPanel
import com.hongguotv.nativeapp.ui.screens.PlaybackSpeedDialog
import com.hongguotv.nativeapp.ui.screens.PortraitTopControls
import com.hongguotv.nativeapp.ui.screens.SpeedFeedback
import com.hongguotv.nativeapp.ui.theme.HongguoTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 用扣除系统栏后的手机可用区域约束真实控件，独立检查字体放大、极窄窗口和横屏。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h1080dp-mdpi")
class PhoneSpeedLayoutTest {
    @get:Rule val compose = createAndroidComposeRule<PreviewActivity>()
    private val rates = PlaybackRates("one", 1.25f, { null }, { _, _ -> }, {})
    private data class Window(val width: Int, val height: Int, val font: Float = 1f, val scale: Float = 1f)
    private val phone = Window(385, 769)
    private val narrow = Window(320, 520, 2f)

    @Composable
    private fun Viewport(window: Window, content: @Composable () -> Unit) {
        val config = Configuration(LocalConfiguration.current).apply {
            screenWidthDp = window.width
            screenHeightDp = window.height
            fontScale = window.font
        }
        CompositionLocalProvider(
            LocalConfiguration provides config,
            LocalDensity provides Density(density = 1f, fontScale = window.font),
        ) {
            HongguoTheme(userScale = window.scale) {
                Box(Modifier.requiredSize(window.width.dp, window.height.dp).testTag("window")) {
                    content()
                }
            }
        }
    }

    private fun checkText(text: String) {
        val result = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(text, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(result) }
        val layout = result.single()
        val details = with(layout) {
            "$text ${layoutInput.density} $size line=${getLineRight(0)},${getLineBottom(0)} " +
                "w=${didOverflowWidth} h=${didOverflowHeight} box=${layoutInput.constraints}"
        }
        // softWrap=false 时段落以无限宽排版，didOverflowWidth 不能代表可见字形是否被裁掉。
        with(layout) {
            assertEquals(details, 1, lineCount)
            assertEquals(details, text.length, getLineEnd(0, visibleEnd = true))
            assertFalse(details, isLineEllipsized(0) || didOverflowHeight)
            assertTrue(details, getLineLeft(0) >= -0.5f && getLineRight(0) <= size.width + 0.5f)
            assertTrue(details, size.width <= layoutInput.constraints.maxWidth)
        }
    }

    @Test fun portraitBarKeepsEpisodeAndSpeedReadableAndActionsSeparate() {
        var size by mutableStateOf(phone)
        var clicks = 0
        compose.setContent {
            Viewport(size) {
                PortraitTopControls(1000, 1.75f, {}, {}, {}, { clicks++ })
            }
        }
        for (width in listOf(phone, Window(360, 692), Window(430, 870), Window(360, 668, 1.5f), narrow, narrow.copy(scale = 2f))) {
            compose.runOnIdle { size = width }
            val bounds = compose.onNodeWithTag("window").getUnclippedBoundsInRoot()
            val speed = compose.onNodeWithText("1.75×")
            val back = compose.onNodeWithContentDescription("返回")
            val full = compose.onNodeWithContentDescription("全屏观看")
            val episodes = compose.onNodeWithText("选集")
            val title = compose.onNodeWithContentDescription("第 1000 集")
            val actions = listOf(back, speed, full, episodes)
            actions.forEach { it.assertIsDisplayed().assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp) }
            val rects = listOf(back, title, speed, full, episodes).map { it.getUnclippedBoundsInRoot() }
            assertTrue("按钮越界 $width $rects", rects.first().left >= bounds.left && rects.last().right <= bounds.right)
            assertTrue("按钮重叠 $width $rects", rects.zipWithNext().all { (a, b) -> a.right <= b.left })
            checkText("1.75×")
            checkText("选集")
            if (compose.onAllNodesWithText("1000").fetchSemanticsNodes().isEmpty()) {
                checkText("第 1000 集")
            } else checkText("1000")
            speed.performClick()
        }
        assertEquals(6, clicks)
    }

    @Test fun optionsFitPhoneAndWideConstraintsWithoutReducingTouchAreas() {
        var size by mutableStateOf(phone)
        compose.setContent {
            Viewport(size) {
                PhoneSpeedPanel("播放倍速", rates.fixed, rates::select, {}, rates, Modifier.fillMaxSize())
            }
        }
        for (w in listOf(phone, Window(320, 530), Window(360, 715), Window(430, 869),
            Window(769, 385), Window(568, 268), Window(700, 303, 1.4f), narrow, Window(500, 245, 2f))) {
            compose.runOnIdle { size = w }
            val bounds = compose.onNodeWithTag("window").getUnclippedBoundsInRoot()
            val close = compose.onNodeWithContentDescription("关闭倍速面板")
            close.assertIsDisplayed()
            checkText("播放倍速")
            val header = close.getUnclippedBoundsInRoot()
            val buttons = PlaybackSpeed.options.map { compose.onNodeWithText(PlaybackSpeed.label(it)) }
            val columns = buttons.map { it.getUnclippedBoundsInRoot().left }.distinct().size
            if (w.font == 1f) assertEquals("正常字号 $w", 4, columns)
            if (w == narrow) assertTrue("大字号应减少列数", columns < 4)
            if (w == phone || w == Window(769, 385)) {
                buttons.forEach { it.assertIsDisplayed() }
                val first = buttons.first().getUnclippedBoundsInRoot()
                if (w == phone) assertTrue("竖屏面板占用过多空间", first.top > bounds.top + 500.dp)
                else assertTrue("横屏面板应靠右", first.left > bounds.left + 320.dp)
            }
            buttons.forEachIndexed { i, node ->
                node.performScrollTo().assertIsDisplayed().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
                val rect = node.getUnclippedBoundsInRoot()
                assertTrue("横向溢出 $w $rect", rect.left >= bounds.left && rect.right <= bounds.right)
                assertTrue("上下裁切 $w $rect", rect.top >= header.bottom && rect.bottom <= bounds.bottom)
                checkText(PlaybackSpeed.label(PlaybackSpeed.options[i]))
            }
            compose.onNodeWithText("1.25×").assertIsSelected()
        }
    }

    @Test fun fullscreenSpeedEntryKeepsNativeSizeInTheTvControlRow() {
        var opened = false
        compose.setContent {
            Viewport(Window(700, 320, scale = .62f)) {
                ControlChip("1.75×", Icons.Rounded.Speed, phone = true) { opened = true }
            }
        }
        val entry = compose.onNodeWithText("1.75×")
        entry.assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        val layouts = mutableListOf<TextLayoutResult>()
        entry.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertTrue(layouts.single().layoutInput.style.fontSize.value >= 12f)
        entry.performClick()
        assertTrue(opened)
    }

    @Test fun panelCanSelectAndReturnToDefaultOnAShortLandscapeWindow() {
        var closed = 0
        compose.setContent {
            Viewport(Window(580, 260, 1.7f)) {
                PhoneSpeedPanel("播放倍速", rates.fixed, rates::select, { closed++ }, rates, Modifier.fillMaxSize())
            }
        }
        compose.onNodeWithText("3×").performScrollTo().performClick()
        compose.onNodeWithText("3×").assertIsSelected()
        compose.onNodeWithText("本剧恢复默认倍速", substring = true).performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle {
            assertTrue(rates.followsDefault)
            assertEquals(1.25f, rates.fixed)
            assertEquals(1, closed)
        }
    }

    @Test fun dialogDismissesOnChoiceAndDoesNotWriteWhenClosed() {
        var visible by mutableStateOf(true)
        val selections = mutableListOf<Float>()
        compose.setContent {
            HongguoTheme {
                if (visible) PlaybackSpeedDialog(true, 1f, { selections += it }, { visible = false })
            }
        }
        compose.onNodeWithText("默认倍速").assertIsDisplayed()
        compose.onNodeWithContentDescription("关闭倍速面板").performClick()
        compose.onNodeWithText("默认倍速").assertDoesNotExist()
        compose.runOnIdle { assertTrue(selections.isEmpty()); visible = true }
        compose.onNodeWithText("1.75×").performClick()
        compose.onNodeWithText("默认倍速").assertDoesNotExist()
        assertEquals(listOf(1.75f), selections)
    }

    @Test fun lockedPanelRestoresPreviousManualRateEvenAfterNoticeExpires() {
        rates.select(1.75f)
        rates.beginHold()
        rates.updateHold(triple = true, lock = true)
        rates.finishHold(true)
        rates.clearNotice()
        var closed = 0
        compose.setContent {
            Viewport(Window(580, 260, 1.7f)) {
                PhoneSpeedPanel("播放倍速", rates.fixed, rates::select, { closed++ }, rates, Modifier.fillMaxSize())
            }
        }
        compose.onNodeWithText("倍速已锁定", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("解锁并恢复  1.75×").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        compose.runOnIdle {
            assertEquals(1, closed)
            assertNull(rates.locked)
            assertEquals(1.75f, rates.effective)
        }
    }

    @Test fun notificationUsesSingleActionAndNeverBlocksAfterUndo() {
        compose.setContent { Viewport(narrow) { SpeedFeedback(rates) } }
        compose.runOnIdle { rates.beginHold() }
        compose.onNodeWithText("2× 加速中").assertIsDisplayed()
        compose.runOnIdle { rates.updateHold(true, true) }
        compose.onNodeWithText("松手锁定 3×").assertIsDisplayed()
        compose.runOnIdle { rates.finishHold(true) }
        checkText("3× · 两侧上滑解锁")
        compose.onNodeWithText("3× · 两侧上滑解锁").assertHeightIsAtLeast(48.dp).performClick()
        compose.onNodeWithText("3× · 两侧上滑解锁").assertDoesNotExist()
        assertEquals(1.25f, rates.effective)
    }
}
