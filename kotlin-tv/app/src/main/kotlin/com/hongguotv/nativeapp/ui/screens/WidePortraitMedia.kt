// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hongguotv.nativeapp.ui.theme.Paper

/** 根据实际视频容器分配留白，上方约占剩余空白的三分之一。 */
internal fun widePortraitTopSpace(viewportHeight: Dp, videoHeight: Dp): Dp =
    ((viewportHeight - videoHeight).coerceAtLeast(0.dp) / 3)
        .coerceAtMost((viewportHeight - videoHeight - 184.dp).coerceAtLeast(0.dp))

/** 视频和全屏入口按同一列排布，入口始终位于画面外。 */
@Composable
internal fun WidePortraitMedia(
    videoHeight: Dp,
    danmakuHeight: Dp,
    danmaku: @Composable () -> Unit,
    video: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(danmakuHeight)) { danmaku() }
        Box(Modifier.fillMaxWidth().height(videoHeight)) { video() }
    }
}

/** 独立放在控制层上，避免被整屏手势层截走点击。 */
@Composable
internal fun WidePortraitFullscreenAction(videoBottom: Dp, modifier: Modifier = Modifier, onFullscreen: () -> Unit) {
    Box(modifier.fillMaxWidth().padding(top = videoBottom)) {
            Row(Modifier.fillMaxWidth().height(64.dp), horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.height(48.dp).clickable(onClick = onFullscreen), contentAlignment = Alignment.Center) {
                    Row(Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0x1FFFFFFF))
                        .height(28.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Fullscreen, null, tint = Paper.Primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("全屏观看", fontSize = 12.sp, lineHeight = 16.sp, color = Paper.Primary)
                    }
                }
            }
    }
}
