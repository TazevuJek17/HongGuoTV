// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.hongguotv.core.PlaybackSpeed
import com.hongguotv.nativeapp.ui.player.PlaybackRates
import com.hongguotv.nativeapp.ui.screens.PhoneSpeedPanel
import com.hongguotv.nativeapp.ui.screens.PortraitTopControls
import com.hongguotv.nativeapp.ui.theme.HongguoTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w900dp-h960dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SpeedPhoneInsetsTest {
    @get:Rule val compose = createAndroidComposeRule<PreviewActivity>()

    @Test fun portraitRespectsStatusAndGestureInsets() = checkPhone(1156, 2510, 0, 142, 0, 60)
    @Test fun landscapeRespectsCutoutAndBottomGestureInsets() = checkPhone(2510, 1156, 0, 0, 142, 60)

    private fun checkPhone(width: Int, height: Int, left: Int, top: Int, right: Int, bottom: Int) {
        val rates = PlaybackRates("A", 1f, { 1.75f }, { _, _ -> }, {})
        val portrait = width < height
        compose.setContent {
            val density = LocalDensity.current
            val config = Configuration(LocalConfiguration.current).apply {
                screenWidthDp = (width / density.density).toInt()
                screenHeightDp = (height / density.density).toInt()
            }
            CompositionLocalProvider(LocalConfiguration provides config) {
                HongguoTheme {
                    val size = with(density) { Modifier.requiredSize(width.toDp(), height.toDp()) }
                    Box(size.background(Color.Black).testTag("phone")) {
                        val insets = WindowInsets(left, top, right, bottom)
                        if (portrait) {
                            Box(Modifier.fillMaxSize().windowInsetsPadding(insets)) { PortraitTopControls(1000, 1.75f, {}, {}, {}, {}) }
                        }
                        PhoneSpeedPanel("播放倍速", rates.fixed, rates::select, {}, rates, Modifier.fillMaxSize(), insets)
                    }
                }
            }
        }
        val frame = compose.onNodeWithTag("phone").fetchSemanticsNode().boundsInRoot
        assertEquals(width, frame.width.toInt())
        assertEquals(height, frame.height.toInt())
        val options = PlaybackSpeed.options.map {
            compose.onNode(hasText(PlaybackSpeed.label(it)) and hasClickAction() and
                (isSelected() or isNotSelected()))
        }
        val reset = compose.onNodeWithText("本剧恢复默认倍速", substring = true)
        val controls = options + reset + compose.onNodeWithContentDescription("关闭倍速面板")
        controls.forEach { node ->
            val rect = node.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("$rect 超出左右安全区", rect.left >= frame.left + left && rect.right <= frame.right - right)
            assertTrue("$rect 超出上下安全区", rect.top >= frame.top + top && rect.bottom <= frame.bottom - bottom)
            assertTrue("$rect 热区过小", rect.height >= 144 && rect.width >= 144)
        }
        val first = options.first().fetchSemanticsNode().boundsInRoot
        assertEquals(4, options.count { it.fetchSemanticsNode().boundsInRoot.top == first.top })
        if (portrait) {
            assertEquals((frame.left + left + 48), first.left, 1f)
            val episode = compose.onNodeWithContentDescription("第 1000 集").fetchSemanticsNode().boundsInRoot
            assertTrue(episode.top >= frame.top + top)
            assertTrue("竖屏面板盖住过多画面", first.top - frame.top > height * 0.65f)
        } else {
            assertTrue("横屏面板未靠右", first.left - frame.left > width * 0.5f)
        }

        // 可选的本地控件实绘，保留安全区，不使用视频素材。
        val folder = System.getenv("HONGGUOGO_SPEED_PREVIEW_DIR") ?: return
        compose.runOnIdle {
            val content = compose.activity.findViewById<View>(android.R.id.content)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.translate(-frame.left, -frame.top)
            content.draw(canvas)
            val output = File(folder, if (portrait) "speed-portrait.png" else "speed-landscape.png")
            output.parentFile?.mkdirs()
            output.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
    }
}
