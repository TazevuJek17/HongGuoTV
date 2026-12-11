package com.hongguotv.nativeapp.ui

import android.graphics.Paint
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.hongguotv.nativeapp.DanmakuView
import com.hongguotv.nativeapp.ui.screens.PhoneDanmakuFontControl
import com.hongguotv.nativeapp.ui.theme.HongguoTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-mdpi")
class PhoneDanmakuSettingsTest {
    @get:Rule val compose = createAndroidComposeRule<PreviewActivity>()

    @Test fun phoneSettingsLabelsRemainReadableInsideScaledTvTheme() {
        compose.setContent {
            HongguoTheme(userScale = .62f) { Column { PhoneDanmakuFontControl(2, 100) {} } }
        }
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        compose.onNodeWithText("弹幕字号").performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertTrue(layouts.single().layoutInput.style.fontSize.value >= 14f)
    }

    @Test fun changingFontUpdatesSelectionAndRendererImmediately() {
        var font by mutableIntStateOf(2)
        val view = DanmakuView(compose.activity)
        val field = DanmakuView::class.java.getDeclaredField("fill").apply { isAccessible = true }
        val paint = field.get(view) as Paint
        view.applyPrefs(100, font, 2, 2)
        val initial = paint.textSize
        compose.setContent {
            HongguoTheme { Column { PhoneDanmakuFontControl(font, 100) {
                font = it
                view.applyPrefs(100, it, 2, 2)
            } } }
        }
        compose.onNodeWithContentDescription("弹幕字号").performSemanticsAction(SemanticsActions.SetProgress) { it(4f) }
        compose.onNodeWithText("较大").assertIsDisplayed()
        compose.runOnIdle { assertEquals(4, font); assertTrue(paint.textSize > initial) }
        compose.onNodeWithContentDescription("弹幕字号").performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        compose.onNodeWithText("小").assertIsDisplayed()
        compose.runOnIdle { assertTrue(paint.textSize < initial) }
    }
}
