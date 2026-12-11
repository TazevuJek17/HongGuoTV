package com.hongguotv.nativeapp.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.hongguotv.nativeapp.ui.screens.PortraitVideoOverlay
import com.hongguotv.nativeapp.ui.screens.WidePortraitMedia
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w375dp-h812dp-mdpi")
class PortraitVideoOverlayTest {
    @get:Rule val compose = createAndroidComposeRule<PreviewActivity>()

    @Test fun wideVideoPauseOverlayUsesPictureCenterAndReceivesTap() {
        var played = false
        compose.setContent {
            Box(Modifier.fillMaxSize()) {
                WidePortraitMedia(211.dp, 164.dp, danmaku = {},
                    video = { Box(Modifier.fillMaxSize().testTag("picture")) })
                PortraitVideoOverlay(164.dp, 211.dp) {
                    Box(Modifier.size(56.dp).testTag("resume").clickable { played = true })
                }
            }
        }
        val picture = compose.onNodeWithTag("picture").getUnclippedBoundsInRoot()
        val resume = compose.onNodeWithTag("resume").getUnclippedBoundsInRoot()
        assertEquals((picture.left.value + picture.right.value) / 2, (resume.left.value + resume.right.value) / 2, .5f)
        assertEquals((picture.top.value + picture.bottom.value) / 2, (resume.top.value + resume.bottom.value) / 2, .5f)
        compose.onNodeWithTag("resume").performTouchInput { click() }
        compose.runOnIdle { assertTrue(played) }
    }

    @Test fun verticalVideoOverlayDoesNotCenterInBottomBlackSpace() {
        compose.setContent {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().height(666.dp).testTag("picture"))
                PortraitVideoOverlay(0.dp, 666.dp) { Box(Modifier.size(30.dp).testTag("indicator")) }
            }
        }
        val picture = compose.onNodeWithTag("picture").getUnclippedBoundsInRoot()
        val indicator = compose.onNodeWithTag("indicator").getUnclippedBoundsInRoot()
        assertEquals((picture.top.value + picture.bottom.value) / 2, (indicator.top.value + indicator.bottom.value) / 2, .5f)
    }
}
