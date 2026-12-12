// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hongguotv.core.DanmakuPrefs
import com.hongguotv.nativeapp.ui.player.PlayerSession
import com.hongguotv.nativeapp.ui.theme.Ink
import com.hongguotv.nativeapp.ui.theme.Paper
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhoneDanmakuSettings(session: PlayerSession, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Ink.Base,
        contentColor = Paper.Primary,
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = 480.dp).padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("弹幕设置", fontSize = 20.sp, lineHeight = 28.sp)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("完成", fontSize = 14.sp) }
            }
            Text("调整立即生效，自动保存", fontSize = 12.sp, lineHeight = 18.sp, color = Paper.Secondary)
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(12.dp))
                PhoneDanmakuFontControl(session.danmakuFont, session.danmakuOpacity, session::changeDanmakuFont)
                DanmakuSettingSlider("不透明度", "${session.danmakuOpacity}%", session.danmakuOpacity.toFloat(), 21f..100f) {
                    session.changeDanmakuOpacity(it.roundToInt())
                }
                DanmakuSettingSlider("移动速度", DanmakuPrefs.speedLabel(session.danmakuSpeed), session.danmakuSpeed.toFloat(), 0f..4f, 3) {
                    session.changeDanmakuSpeed(it.roundToInt())
                }
                DanmakuSettingSlider("显示行数", "${session.danmakuRows} 行", session.danmakuRows.toFloat(), 1f..10f, 8) {
                    session.changeDanmakuRows(it.roundToInt())
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("合并重复弹幕", Modifier.weight(1f), fontSize = 14.sp)
                    Switch(checked = session.danmakuMergeRepeat, onCheckedChange = session::changeDanmakuMergeRepeat)
                }
                TextButton(onClick = session::resetDanmakuStyle, modifier = Modifier.align(Alignment.End)) { Text("恢复默认", fontSize = 14.sp) }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
internal fun PhoneDanmakuFontControl(font: Int, opacity: Int, onFont: (Int) -> Unit) {
    Box(Modifier.fillMaxWidth().height(64.dp).background(Color.Black), contentAlignment = Alignment.Center) {
        Text("弹幕预览 · 红果Go", fontSize = (20f * DanmakuPrefs.fontScale(font)).sp,
            lineHeight = (24f * DanmakuPrefs.fontScale(font)).sp,
            color = Color.White.copy(alpha = opacity / 100f))
    }
    DanmakuSettingSlider("弹幕字号", DanmakuPrefs.fontLabel(font), font.toFloat(), 0f..4f, 3) { onFont(it.roundToInt()) }
}

@Composable
private fun DanmakuSettingSlider(title: String, label: String, value: Float, range: ClosedFloatingPointRange<Float>, steps: Int = 0, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, fontSize = 14.sp, lineHeight = 20.sp)
            Text(label, fontSize = 12.sp, lineHeight = 18.sp, color = Paper.Secondary)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range, steps = steps,
            modifier = Modifier.fillMaxWidth().height(48.dp).semantics { contentDescription = title })
    }
}
