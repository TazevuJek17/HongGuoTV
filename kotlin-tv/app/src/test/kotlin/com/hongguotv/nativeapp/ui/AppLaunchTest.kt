package com.hongguotv.nativeapp.ui

import androidx.lifecycle.Lifecycle
import android.os.Looper
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer

/** 冒烟测试：真实入口 Activity 能走完 onResume 且不抛异常。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-mdpi")
class AppLaunchTest {

    @Test
    fun launchesWithoutCrash() = assertLaunch()

    @Test
    @Config(qualifiers = "w393dp-h852dp-port-xxhdpi")
    fun phoneLaunchesWithoutCrash() = assertLaunch()

    private fun assertLaunch() {
        // 只推进首屏需要的帧，避免无限加载动画让测试一直等不到空闲。
        ShadowChoreographer.setPaused(true)
        Robolectric.buildActivity(ComposeActivity::class.java).use { controller ->
            controller.create().start().resume().visible()
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(64))
            assertEquals(Lifecycle.State.RESUMED, controller.get().lifecycle.currentState)
        }
    }
}
