// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hongguotv.core.PlaybackSpeed
import com.hongguotv.nativeapp.ui.components.Choice
import com.hongguotv.nativeapp.ui.components.ChoiceDialog
import com.hongguotv.nativeapp.ui.player.PlaybackRates
import com.hongguotv.nativeapp.ui.theme.Ink
import com.hongguotv.nativeapp.ui.theme.Paper
import com.hongguotv.nativeapp.ui.theme.Veil
import com.hongguotv.nativeapp.ui.theme.inkOnAccent
import kotlinx.coroutines.delay

/** 播放页与默认倍速共用档位。电视保留可用方向键操作的列表。 */
@Composable
internal fun PlaybackSpeedDialog(
    phone: Boolean,
    selected: Float,
    onSelect: (Float) -> Unit,
    onDismiss: () -> Unit,
    rates: PlaybackRates? = null,
) {
    val title = if (rates == null) "默认倍速" else "播放倍速"
    if (!phone) {
        ChoiceDialog(
            title = title,
            choices = PlaybackSpeed.options.map { Choice(it.toString(), PlaybackSpeed.label(it)) },
            selected = selected.toString(),
            onSelect = { key -> key.toFloatOrNull()?.let(onSelect); onDismiss() },
            onDismiss = onDismiss,
        )
        return
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.matchParentSize().pointerInput(onDismiss) { detectTapGestures { onDismiss() } })
            PhoneSpeedPanel(
                title = title,
                selected = selected,
                onSelect = { onSelect(it); onDismiss() },
                onDismiss = onDismiss,
                rates = rates,
                modifier = Modifier.fillMaxSize(),
                insets = WindowInsets.safeDrawing,
            )
        }
    }
}

@Composable
internal fun PhoneSpeedPanel(
    title: String,
    selected: Float,
    onSelect: (Float) -> Unit,
    onDismiss: () -> Unit,
    rates: PlaybackRates?,
    modifier: Modifier = Modifier,
    insets: WindowInsets = WindowInsets(0),
) {
    // 背景一直延伸到屏幕边缘，文字和点击区单独避开系统栏和挖孔。
    BoxWithConstraints(modifier) {
        val direction = LocalLayoutDirection.current
        val safe = insets.asPaddingValues()
        val end = safe.calculateEndPadding(direction)
        val width = maxWidth - safe.calculateStartPadding(direction) - end
        val height = maxHeight - safe.calculateTopPadding() - safe.calculateBottomPadding()
        val side = width > height && width >= 420.dp
        val shape = if (side) RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
            else RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        val panel = if (side) {
            Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                .width((width * 0.56f).coerceIn(300.dp, 336.dp) + end)
        } else {
            Modifier.align(Alignment.BottomCenter).widthIn(max = 560.dp).fillMaxWidth()
                .heightIn(max = (maxHeight - safe.calculateTopPadding()).coerceAtLeast(0.dp))
        }
        val edges = if (side) WindowInsetsSides.End + WindowInsetsSides.Vertical
            else WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
        Surface(
            modifier = panel.semantics { paneTitle = title },
            color = Ink.Base,
            contentColor = Paper.Primary,
            shape = shape,
        ) {
            Column(Modifier.windowInsetsPadding(insets.only(edges)).padding(horizontal = 16.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(title, Modifier.weight(1f).semantics { heading() },
                        fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold)
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(24.dp))
                            .clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "关闭倍速面板", modifier = Modifier.size(22.dp))
                    }
                }
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    SpeedChoices(selected, onSelect)
                    if (rates != null) {
                        val lock = rates.locked
                        Text(
                            if (lock == null) "长按左侧或右侧 2×，上滑 3×，下滑锁定"
                            else if (side) "倍速已锁定，在画面上向上滑动即可解锁"
                            else "倍速已锁定，在画面左侧或右侧上滑即可解锁",
                            Modifier.padding(top = 14.dp),
                            color = Paper.Secondary, fontSize = 13.sp, lineHeight = 19.sp,
                        )
                        if (rates.followsDefault) {
                            Text("当前跟随默认倍速，手动选择仅对本剧生效",
                                Modifier.padding(top = 6.dp, bottom = 18.dp),
                                color = Paper.Tertiary, fontSize = 13.sp, lineHeight = 19.sp)
                        } else {
                            val action = if (lock != null) "解锁并恢复  " + PlaybackSpeed.label(rates.restoreSpeed)
                                else "本剧恢复默认倍速  " + PlaybackSpeed.label(rates.default)
                            Text(action,
                                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    .clickable(role = Role.Button) {
                                        if (lock != null) rates.undoLock(lock) else rates.select(null)
                                        onDismiss()
                                    }
                                    .wrapContentHeight().padding(vertical = 8.dp),
                                color = Paper.Primary, fontSize = 14.sp, lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium)
                        }
                    } else {
                        Text("未单独设置倍速的剧将使用此速度。",
                            Modifier.padding(top = 14.dp, bottom = 18.dp),
                            color = Paper.Secondary, fontSize = 13.sp, lineHeight = 19.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedChoices(selected: Float, onSelect: (Float) -> Unit) {
    val style = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum")
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val minimum = remember(measurer, density) {
        val widest = PlaybackSpeed.options.maxOf { measurer.measure(PlaybackSpeed.label(it), style).size.width }
        with(density) { maxOf(48.dp, widest.toDp() + 14.dp) }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = 8.dp
        val columns = when {
            maxWidth >= minimum * 4 + gap * 3 -> 4
            maxWidth >= minimum * 2 + gap -> 2
            else -> 1
        }
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(gap)) {
            PlaybackSpeed.options.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { speed ->
                        val active = selected == speed
                        val label = PlaybackSpeed.label(speed)
                        Box(
                            Modifier.weight(1f).heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) Paper.Primary else Ink.SurfaceHigh)
                                .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(speed) })
                                .semantics { contentDescription = label.replace("×", " 倍速") }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, style = style, color = if (active) inkOnAccent else Paper.Primary,
                                maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SpeedFeedback(
    rates: PlaybackRates,
    modifier: Modifier = Modifier,
    fullWidthUnlock: Boolean = false,
) {
    val active = rates.hold
    val locked = rates.locked
    val notice = rates.notice
    val ready = rates.unlockReady
    if (active == null && notice == null && !ready) return
    LaunchedEffect(rates, notice, ready) {
        if (notice != null && !ready) {
            delay(if (notice == PlaybackRates.Notice.LOCKED) 3000L else 1200L)
            rates.clearNotice()
        }
    }
    val label = PlaybackSpeed.label(rates.effective)
    val hint = if (fullWidthUnlock) "上滑解锁" else "两侧上滑解锁"
    val message = when {
        ready -> "松手解锁 · 恢复 " + PlaybackSpeed.label(rates.restoreSpeed)
        locked != null -> if (LocalDensity.current.fontScale > 1.5f) "$label · $hint" else "$label 已锁定 · $hint"
        notice == PlaybackRates.Notice.RESTORED -> "已解锁 · $label"
        active?.lockOnRelease == true -> "松手锁定 $label"
        else -> "$label 加速中"
    }
    val action = if (locked != null) Modifier.heightIn(min = 48.dp)
        .speedHoldGesture(true, locked, rates, fullWidthUnlock = true) { false }
        .clickable(role = Role.Button, onClickLabel = "解锁并恢复原倍速") { rates.undoLock(locked) }
        else Modifier
    Box(modifier.padding(horizontal = 12.dp, vertical = 8.dp).then(action), contentAlignment = Alignment.Center) {
        Row(
            Modifier.clip(RoundedCornerShape(18.dp)).background(Veil.Glass)
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            val icon = when {
                ready || notice == PlaybackRates.Notice.RESTORED -> Icons.Rounded.LockOpen
                locked != null || active?.lockOnRelease == true -> Icons.Rounded.Lock
                else -> Icons.Rounded.FastForward
            }
            Icon(icon, null, tint = Paper.Pure, modifier = Modifier.size(16.dp))
            Text(message, color = Paper.Pure, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
        }
    }
}
