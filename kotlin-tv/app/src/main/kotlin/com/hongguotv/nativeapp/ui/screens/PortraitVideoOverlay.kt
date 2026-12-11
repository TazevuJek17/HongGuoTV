// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

/** 播放、缓冲和手势反馈统一以实际视频矩形居中，不能按整页居中。 */
@Composable
internal fun PortraitVideoOverlay(
    videoTop: Dp,
    videoHeight: Dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(Modifier.fillMaxWidth().offset(y = videoTop).height(videoHeight),
        contentAlignment = Alignment.Center, content = content)
}
