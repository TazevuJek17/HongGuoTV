// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.screens

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.ui.text.style.TextOverflow

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.Canvas
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.AudioManager
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.hongguotv.core.PlaybackSpeed
import com.hongguotv.nativeapp.R
import com.hongguotv.nativeapp.ui.player.PlayerSession
import com.hongguotv.nativeapp.ui.theme.Ink
import com.hongguotv.nativeapp.ui.theme.Paper
import com.hongguotv.nativeapp.ui.theme.Rouge
import com.hongguotv.nativeapp.ui.theme.d
import com.hongguotv.nativeapp.ui.theme.inkOnAccent
import com.hongguotv.nativeapp.ui.theme.ui
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/** 手势类型：横向拖进度、左侧竖拖亮度、右侧竖拖音量。 */
private enum class GestureMode { SEEK, BRIGHTNESS, VOLUME }

/** 手势过程中的浮层提示内容。 */
private data class PlayerHud(val text: String, val progress: Float?)

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

private fun formatMs(ms: Long): String {
    val total = (ms.coerceAtLeast(0L)) / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

/**
 * 手机竖屏播放页：上半屏画面 + 下半屏剧集信息，交互对齐手机版哔哩哔哩。
 *
 * - 单击画面：控制层显示 / 收起（可反复切换）
 * - 双击画面：播放 / 暂停
 * - 左右拖：拖进度（松手才 seek，拖动中只更新预览）
 * - 左半屏上下拖：亮度；右半屏上下拖：音量
 * - 右下角全屏键：切横屏，交给电视版播放器（含旋转、清晰度、倍速等完整能力）
 *
 * 竖屏不复用横屏那套遥控器焦点链：这里的控件全部走 clickable，手指点得到就够。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortraitPlayerScreen(
    session: PlayerSession,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** 进入横屏全屏。由上层负责切状态 + 转屏幕方向，本页只管发意图。 */
    onEnterFullscreen: () -> Unit = {},
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    // 手势识别块里不能直接 launch（awaitEachGesture 不是 CoroutineScope），
    // 单击延迟判定需要外部 scope 来挂起 260ms。
    val gestureScope = androidx.compose.runtime.rememberCoroutineScope()
    val audio = remember(context) {
        runCatching { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()
    }
    val uiMetrics = ui
    // PlayerSession exposes Compose state, but ExoPlayer position itself must be sampled.
    // Keep this loop in the portrait branch as well as the TV fullscreen branch.
    LaunchedEffect(session) {
        while (true) {
            session.refreshPosition()
            delay(250)
        }
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var interaction by remember { mutableIntStateOf(0) }
    var locked by remember { mutableStateOf(false) }
    var episodesOpen by remember { mutableStateOf(false) }
    var danmakuSettingsOpen by remember { mutableStateOf(false) }
    var speedOpen by remember(session.series.id) { mutableStateOf(false) }
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val openSpeed: () -> Unit = {
        session.rates.cancelHold()
        session.rates.clearNotice()
        speedOpen = true
    }

    // 手势浮层（亮度/音量/进度）：hudToken 让同样的文本也能重新触发动画。
    var hud by remember { mutableStateOf<PlayerHud?>(null) }
    var hudToken by remember { mutableIntStateOf(0) }

    // 拖动中的进度预览：非空时进度条与时间码显示预览值，松手才真正 seek。
    var seekPreviewMs by remember { mutableStateOf<Long?>(null) }
    var seekAnchorMs by remember { mutableLongStateOf(0L) }

    // 亮度：-1 表示跟随系统。首次拖动时读取当前窗口值作为起点。
    var brightness by remember { mutableFloatStateOf(-1f) }

    // 上下滑切集的跟手位移：拖动中读 dragY（普通状态，手势作用域里可以直接写），
    // 松手后交给 swipeOffset 做滑出/回弹动画。
    var dragY by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val swipeOffset = remember { androidx.compose.animation.core.Animatable(0f) }
    // 切集过渡黑屏：新集首帧还没出来时盖住画面，避免露出上一集的残留画面。
    var switchingEpisode by remember { mutableStateOf(false) }
    // 动画互斥：竖屏铺满全屏时很容易连着滑，多个动画协程叠在一起会看起来「重复/抖」。
    var swipeAnimating by remember { mutableStateOf(false) }
    LaunchedEffect(switchingEpisode) {
        if (!switchingEpisode) return@LaunchedEffect
        val deadline = System.currentTimeMillis() + 5000L
        while (System.currentTimeMillis() < deadline) {
            if (session.firstFrameReady) break
            delay(50)
        }
        switchingEpisode = false
    }

    fun poke() {
        interaction++
        controlsVisible = true
    }

    fun showHud(text: String, progress: Float? = null) {
        hud = PlayerHud(text, progress)
        hudToken++
    }

    fun commitSeek() {
        val target = seekPreviewMs ?: return
        session.seekTo(target)
        seekPreviewMs = null
        poke()
    }

    // 控制层 3.5 秒无操作自动收起；暂停/缓冲/选集面板打开时保持。
    LaunchedEffect(interaction, controlsVisible, session.playing, session.buffering, episodesOpen, danmakuSettingsOpen, speedOpen, seekPreviewMs) {
        if (!controlsVisible || locked || speedOpen || seekPreviewMs != null) return@LaunchedEffect
        delay(3500)
        if (session.playing && !session.buffering && !episodesOpen && !danmakuSettingsOpen) controlsVisible = false
    }

    // 手势浮层 900ms 后自动消失。
    LaunchedEffect(hudToken) {
        if (hud == null) return@LaunchedEffect
        delay(900)
        hud = null
    }

    // 离开竖屏播放器时只还原亮度。
    // 注意：这里**不能**把屏幕方向设回竖屏——点「全屏」会切横屏，那会让本页被销毁，
    // 若在此处复位方向，等于立刻把用户刚点的全屏打回竖屏（表现为「全屏没反应」）。
    // 真正「离开播放页复位竖屏」由 PlayerScreen 分发器统一负责。
    DisposableEffect(Unit) {
        onDispose {
            activity?.window?.attributes = activity.window.attributes.apply { screenBrightness = -1f }
        }
    }

    BackHandler {
        when {
            speedOpen -> speedOpen = false
            danmakuSettingsOpen -> danmakuSettingsOpen = false
            locked -> locked = false
            episodesOpen -> episodesOpen = false
            else -> onBack()
        }
    }

    val config = LocalConfiguration.current
    val screenHeightDp = config.screenHeightDp.dp
    val screenWidthDp = config.screenWidthDp.dp
    // 竖屏源（9:16 短剧）与横屏源分开处理：竖屏源铺满整个屏幕，横屏源按宽度显示、下方接信息。
    val isVerticalVideo = session.videoWidth > 0 && session.videoHeight > session.videoWidth
    val videoRatio = if (session.videoWidth > 0 && session.videoHeight > 0) {
        session.videoWidth.toFloat() / session.videoHeight
    } else 16f / 9f
    // 横屏源：按宽度铺满，最高占 60% 屏高（再高就是竖屏源了）。
    val videoAreaHeight = (screenWidthDp / videoRatio).coerceAtMost(screenHeightDp * 0.6f)



    Column(
        modifier
            .fillMaxSize()
            .background(Ink.Deep)
            .graphicsLayer {
                // 拖动中跟手，松手后由动画值接管
                translationY = if (dragging) dragY else swipeOffset.value
            },
    ) {
        if (!isVerticalVideo) {
            PortraitTopControls(
                session.index + 1, session.rates.fixed, onBack, onEnterFullscreen, { episodesOpen = true }, openSpeed,
            )
        }
        // 视频区统一吃满 TopBar 以下的全部空间。
        // 这样手势层才能覆盖整块区域——上下黑边也能滑动切集，
        // 而不是只能在画面那一小块横条上滑。
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black),
        ) {
            // 只使用实际布局高度定位，不混用系统配置高度；字号/行数不推动画面。
            val wideDanmakuHeight = widePortraitTopSpace(maxHeight, videoAreaHeight)
            val wideInfoHeight = (maxHeight - wideDanmakuHeight - videoAreaHeight - 64.dp).coerceAtLeast(0.dp)
            val overlayVideoTop = if (isVerticalVideo) 0.dp else wideDanmakuHeight
            val overlayVideoHeight = if (isVerticalVideo) (maxWidth / videoRatio).coerceAtMost(maxHeight) else videoAreaHeight

            if (isVerticalVideo) {
                PortraitVideoLayer(
                    session = session,
                    // 按视频比例顶对齐，完整显示；余下空间留给底部控件。
                    modifier = Modifier.fillMaxWidth().aspectRatio(videoRatio).align(Alignment.TopCenter),
                    forceResizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT,
                )
                // 弹幕层：与电视版同一套 DanmakuView，挂在画面之上
                PortraitDanmakuLayer(session, Modifier.fillMaxWidth().aspectRatio(videoRatio).align(Alignment.TopCenter))
            } else {
                WidePortraitMedia(
                    videoHeight = videoAreaHeight,
                    danmakuHeight = wideDanmakuHeight,
                    danmaku = { PortraitDanmakuLayer(session, Modifier.fillMaxSize()) },
                    video = { PortraitVideoLayer(session, Modifier.fillMaxSize(), forceResizeMode = null) },
                )
            }

            // 切集过渡：新集首帧未就绪时用纯黑盖住，绝不把上一集的残影留在屏上。
            // 揭开时用 240ms 淡出，比硬切自然；盖上要瞬时，避免残影漏出来。
            androidx.compose.animation.AnimatedVisibility(
                visible = switchingEpisode,
                enter = androidx.compose.animation.fadeIn(
                    androidx.compose.animation.core.tween(0),
                ),
                exit = androidx.compose.animation.fadeOut(
                    androidx.compose.animation.core.tween(240),
                ),
            ) {
                Box(Modifier.fillMaxSize().background(Color.Black))
            }

            Box(
                Modifier
                    .fillMaxSize()
                    .speedHoldGesture(
                        enabled = !locked && !episodesOpen && !danmakuSettingsOpen && !speedOpen &&
                            !swipeAnimating && !switchingEpisode &&
                            session.error == null && session.seasonReservePrompt == null,
                        playbackKey = Triple(session, session.series.id, session.index),
                        rates = session.rates,
                    ) { session.playing }
                    .then(
                        if (locked) Modifier else Modifier.pointerInput(Unit) {
                            var lastTapAt = 0L
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val widthPx = size.width.toFloat().coerceAtLeast(1f)
                                var totalX = 0f
                                var totalY = 0f
                                // 三种手势互斥：横拖＝进度，竖滑＝切集（抖音/红果式），原地抬起＝点击。
                                var seeking = false
                                var verticalSwipe = false
                                val slop = viewConfiguration.touchSlop
                                seekAnchorMs = session.position
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (change.isConsumed || event.changes.size != 1) {
                                        seekPreviewMs = null
                                        dragging = false
                                        dragY = 0f
                                        lastTapAt = 0L
                                        break
                                    }
                                    if (change.pressed) {
                                        val dx = change.positionChange().x
                                        val dy = change.positionChange().y
                                        totalX += dx
                                        totalY += dy
                                        if (!seeking && !verticalSwipe &&
                                            (abs(totalX) > slop || abs(totalY) > slop)
                                        ) {
                                            if (abs(totalX) >= abs(totalY)) seeking = true
                                            else verticalSwipe = true
                                        }
                                        if (seeking) {
                                            // 整屏宽对应整片时长；拖动中只更新预览，不打断播放。
                                            val dur = session.duration.coerceAtLeast(1L)
                                            val delta = (totalX / widthPx) * dur
                                            val target = (seekAnchorMs + delta.toLong())
                                                .coerceIn(0L, dur)
                                            seekPreviewMs = target
                                            change.consume()
                                        }
                                        // 竖滑不消费事件：整页跟手位移，抬手时再看要不要切集。
                                        // 动画进行中不再跟手，否则位移会和动画抢同一个值。
                                        if (verticalSwipe && !swipeAnimating) {
                                            dragging = true
                                            dragY = totalY
                                        }
                                    } else {
                                        if (seeking) {
                                            commitSeek()
                                        } else if (verticalSwipe) {
                                            val h = size.height.toFloat()
                                            val threshold = h * 0.12f
                                            val startY = totalY
                                            gestureScope.launch {
                                                // 上一段切集动画还没跑完就不再接新的，否则动画会叠加成"重复滑动"
                                                if (swipeAnimating) return@launch
                                                swipeAnimating = true
                                                // 先把动画值对齐到手指抬起的位置，再切换控制权，避免闪一下。
                                                swipeOffset.snapTo(startY)
                                                dragging = false
                                                when {
                                                    // 上滑：当前集推出屏幕 → 切下一集 → 新一集从下方滑入
                                                    startY <= -threshold -> {
                                                        swipeOffset.animateTo(
                                                            -h,
                                                            androidx.compose.animation.core.tween(
                                                                durationMillis = 190,
                                                                easing = androidx.compose.animation.core.FastOutSlowInEasing,
                                                            ),
                                                        )
                                                        session.next()
                                                        // 只做一趟滑出：切集后立刻归位并盖黑。
                                                        // 之前是「滑出 + 从另一侧滑入」，新集已预热时看起来
                                                        // 就是同一画面来回滚了两遍。
                                                        switchingEpisode = true
                                                        swipeOffset.snapTo(0f)
                                                    }
                                                    // 下滑：反向同理
                                                    startY >= threshold -> {
                                                        swipeOffset.animateTo(
                                                            h,
                                                            androidx.compose.animation.core.tween(
                                                                durationMillis = 190,
                                                                easing = androidx.compose.animation.core.FastOutSlowInEasing,
                                                            ),
                                                        )
                                                        session.previous()
                                                        switchingEpisode = true
                                                        swipeOffset.snapTo(0f)
                                                    }
                                                    // 没滑够：弹回原位
                                                    else -> swipeOffset.animateTo(
                                                        0f,
                                                        androidx.compose.animation.core.spring(
                                                            dampingRatio = 0.85f,
                                                            stiffness = 520f,
                                                        ),
                                                    )
                                                }
                                                swipeAnimating = false
                                            }
                                        } else if (abs(totalX) < slop && abs(totalY) < slop) {
                                            // 点击判定：300ms 内第二次算双击，否则延迟执行单击，避免两者打架。
                                            val now = change.uptimeMillis
                                            if (now - lastTapAt < 300L) {
                                                lastTapAt = 0L
                                                session.togglePlay()
                                                seekPreviewMs = null
                                            } else {
                                                lastTapAt = now
                                                gestureScope.launch {
                                                    delay(260)
                                                    if (lastTapAt == now) {
                                                        lastTapAt = 0L
                                                        controlsVisible = !controlsVisible
                                                        if (controlsVisible) interaction++
                                                    }
                                                }
                                            }
                                        }
                                        break
                                    }
                                }
                            }
                        }
                    ),
            )

            // ---- 中央播放键 / 缓冲指示 ----
            if (!locked) {
                PortraitVideoOverlay(overlayVideoTop, overlayVideoHeight) {
                    when {
                        session.error != null -> Column(
                            Modifier.padding(16.dp).background(Color(0xCC000000)).padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(session.error.orEmpty(), color = Paper.Primary,
                                style = MaterialTheme.typography.bodySmall, maxLines = 3)
                            TextButton(onClick = { session.prepare(session.index, session.position); poke() }) { Text("重试") }
                        }
                        session.buffering -> CircularBuffering()
                        !session.playing -> PlayPauseBadge(
                            playing = false,
                            onClick = {
                                session.play()
                                poke()
                            },
                        )
                    }
                }
            }

            // ---- 控制层 ----
            // 用全限定名：此处外层是 Column，隐式 receiver 会把重载解析到 ColumnScope 版本。
            androidx.compose.animation.AnimatedVisibility(
                visible = controlsVisible && !locked,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Box(Modifier.fillMaxSize()) {
                    if (isVerticalVideo) {
                        PortraitTopControls(
                            session.index + 1, session.rates.fixed, onBack, onEnterFullscreen,
                            { episodesOpen = true }, openSpeed,
                            Modifier.align(Alignment.TopCenter)
                                .onSizeChanged { headerHeightPx = it.height }
                                .background(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent))),
                        )
                    }
                    if (!isVerticalVideo) {
                        WidePortraitFullscreenAction(wideDanmakuHeight + videoAreaHeight,
                            Modifier.align(Alignment.TopCenter), onEnterFullscreen)
                    }
                    // 按视频自身比例选底栏，横版视频继续使用完整控制区。
                    if (isVerticalVideo) {
                        // 底部仅保留弹幕开关与进度；剧名、简介在播放前的详情页查看。
                        // 一层短渐变保证控件可读，不再覆盖大块画面。
                        Row(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        1f to Color(0xB3000000),
                                    ),
                                )
                                .padding(start = 4.dp, end = 12.dp, top = 16.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .toggleable(
                                        value = session.danmakuEnabled,
                                        role = Role.Switch,
                                        onValueChange = { session.toggleDanmaku(); poke() },
                                    )
                                    .semantics { contentDescription = "弹幕" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "弹",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (session.danmakuEnabled) Paper.Pure else Paper.Secondary,
                                    textDecoration = if (session.danmakuEnabled) TextDecoration.None else TextDecoration.LineThrough,
                                )
                            }
                            IconAction(Icons.Rounded.Settings, "弹幕设置", 20.dp) { danmakuSettingsOpen = true; poke() }
                            val dur = session.duration.coerceAtLeast(1L)
                            val shown = seekPreviewMs ?: session.position
                            Text(formatMs(shown), style = MaterialTheme.typography.labelSmall, color = Paper.Pure)
                            val progress = (shown.toFloat() / dur).coerceIn(0f, 1f)
                            Slider(
                                value = progress,
                                onValueChange = { seekPreviewMs = (it * dur).toLong() },
                                onValueChangeFinished = { commitSeek() },
                                thumb = {
                                    Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                                        Box(Modifier.size(6.dp).clip(CircleShape).background(Rouge.Core))
                                    }
                                },
                                track = {
                                    Canvas(Modifier.fillMaxWidth().height(2.dp)) {
                                        val y = size.height / 2f
                                        val stroke = 2.dp.toPx()
                                        drawLine(Color(0x55FFFFFF), Offset(0f, y), Offset(size.width, y), stroke, StrokeCap.Round)
                                        if (progress > 0f) drawLine(Rouge.Core, Offset(0f, y), Offset(size.width * progress, y), stroke, StrokeCap.Round)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 10.dp)
                                    .height(48.dp)
                                    .semantics { contentDescription = "播放进度" },
                            )
                            Text(formatMs(dur), style = MaterialTheme.typography.labelSmall, color = Paper.Secondary)
                        }
                    } else {
                        // 页面顶部已经有返回/集数栏，控制层这里不再重复放返回与剧名，只保留底部进度与操作。
                        // 底部：进度条 + 操作行
                        Column(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .heightIn(max = wideInfoHeight)
                                .clipToBounds()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        1f to Color(0xCC000000),
                                    ),
                                )
                                .padding(vertical = 8.dp),
                        ) {
                            Column(
                                Modifier
                                    .weight(1f, fill = false)
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            0f to Color.Transparent,
                                            0.3f to Color(0x99000000),
                                            1f to Color(0xE6000000),
                                        ),
                                    ),
                            ) {
                                WideVideoInfoPanel(
                                    session = session,
                                    onDanmakuSettings = { danmakuSettingsOpen = true },
                                    // 浮层没有父级高度约束，必须自己封顶，否则顶出屏幕。
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = screenHeightDp * 0.42f),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            val dur = session.duration.coerceAtLeast(1L)
                            val shown = seekPreviewMs ?: session.position
                            // Metadata, the seek row, and transport buttons share one measured flow.
                            // A thin track keeps the visual small; a 48dp row keeps dragging usable.
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(formatMs(shown), style = MaterialTheme.typography.labelSmall, color = Paper.Pure)
                                val progress = (shown.toFloat() / dur).coerceIn(0f, 1f)
                                Slider(
                                    value = progress,
                                    onValueChange = { seekPreviewMs = (it * dur).toLong() },
                                    onValueChangeFinished = { commitSeek() },
                                    thumb = {
                                        Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                                            Box(Modifier.size(6.dp).clip(CircleShape).background(Rouge.Core))
                                        }
                                    },
                                    track = {
                                        Canvas(Modifier.fillMaxWidth().height(2.dp)) {
                                            val y = size.height / 2f
                                            val stroke = 2.dp.toPx()
                                            drawLine(Color(0x55FFFFFF), Offset(0f, y), Offset(size.width, y), stroke, StrokeCap.Round)
                                            if (progress > 0f) drawLine(Rouge.Core, Offset(0f, y), Offset(size.width * progress, y), stroke, StrokeCap.Round)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 10.dp)
                                        .height(48.dp)
                                        .semantics { contentDescription = "播放进度" },
                                )
                                Text(formatMs(dur), style = MaterialTheme.typography.labelSmall, color = Paper.Secondary)
                            }
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // 上一集
                                IconAction(Icons.Rounded.SkipPrevious, "上一集", d(17)) {
                                    session.previous(); poke()
                                }
                                Spacer(Modifier.width(d(10)))
                                // 播放/暂停
                                IconAction(
                                    if (session.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    if (session.playing) "暂停" else "播放",
                                    d(22),
                                ) {
                                    session.togglePlay(); poke()
                                }
                                Spacer(Modifier.width(d(10)))
                                // 下一集
                                IconAction(Icons.Rounded.SkipNext, "下一集", d(17)) {
                                    session.next(); poke()
                                }
                                Spacer(Modifier.weight(1f))
                                // 全屏：切横屏，进入电视版（旋转/清晰度/倍速齐全）
                                IconAction(Icons.Rounded.Fullscreen, "全屏", d(20)) {
                                    onEnterFullscreen()
                                }
                            }
                        }
                    }
                }
            }

            // ---- 手势浮层 ----
            val visibleHud = seekPreviewMs?.let { target ->
                val duration = session.duration.coerceAtLeast(1L)
                PlayerHud("${formatMs(target)} / ${formatMs(duration)}", (target.toFloat() / duration).coerceIn(0f, 1f))
            } ?: hud
            visibleHud?.let { current ->
                PortraitVideoOverlay(overlayVideoTop, overlayVideoHeight) {
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(d(10)))
                            .background(Color(0xCC000000))
                            .padding(horizontal = d(18), vertical = d(12)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            current.text,
                            style = MaterialTheme.typography.titleSmall,
                            color = Paper.Pure,
                        )
                        current.progress?.let { p ->
                            Spacer(Modifier.height(d(8)))
                            Box(
                                Modifier
                                    .width(d(110))
                                    .height(d(4))
                                    .clip(RoundedCornerShape(d(2)))
                                    .background(Color(0x33FFFFFF)),
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth(p.coerceIn(0f, 1f))
                                        .height(d(4))
                                        .background(Rouge.Core),
                                )
                            }
                        }
                    }
                }
            }

            val feedbackTop = if (isVerticalVideo && controlsVisible) {
                with(LocalDensity.current) { headerHeightPx.toDp() }
            } else 0.dp
            SpeedFeedback(session.rates, Modifier.align(Alignment.TopCenter).padding(top = feedbackTop))

            if (danmakuSettingsOpen) {
                PhoneDanmakuSettings(session) { danmakuSettingsOpen = false; poke() }
            }

            // ---- 锁定时只留一个小解锁入口 ----
            if (locked) {
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = d(10))
                        .clip(CircleShape)
                        .background(Color(0x66000000))
                        .clickable { locked = false; poke() }
                        .padding(horizontal = d(10), vertical = d(6)),
                ) {
                    Text("解锁", style = MaterialTheme.typography.labelSmall, color = Paper.Pure)
                }
            }

            // 竖屏源的选集面板：从底部弹出、覆盖画面下半，替掉原来那行常驻把手。
            if (episodesOpen) {
                Box(Modifier.fillMaxSize().pointerInput(Unit) {
                    detectTapGestures(onTap = { episodesOpen = false; poke() })
                })
                val selection = rememberEpisodeSelection(session.series.id, session.episodes.size, session.index)
                val grid = rememberEpisodeGrid(selection, session.index)
                val playSelected: (Int) -> Unit = { index ->
                    session.selectEpisode(index)
                    episodesOpen = false
                    poke()
                }
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.62f)
                        .clip(RoundedCornerShape(topStart = d(18), topEnd = d(18)))
                        .background(Ink.Base)
                        .pointerInput(Unit) { detectTapGestures(onTap = {}) }
                        .padding(horizontal = d(16), vertical = d(12)),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "选集",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Paper.Primary,
                        )
                        Spacer(Modifier.width(d(6)))
                        Text(
                            "· 共 ${session.episodes.size} 集",
                            style = MaterialTheme.typography.labelSmall,
                            color = Paper.Secondary,
                        )
                        Spacer(Modifier.weight(1f))
                        EpisodeJump(selection.ranges, playSelected)
                        Text(
                            "收起",
                            style = MaterialTheme.typography.labelMedium,
                            color = Paper.Secondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(d(999)))
                                .clickable { episodesOpen = false }
                                .padding(horizontal = d(10), vertical = d(4)),
                        )
                    }
                    EpisodeRangeTabs(selection) { grid.requestScrollToItem(it) }
                    Spacer(Modifier.height(if (selection.ranges.count > 1) 4.dp else d(10)))
                    LazyVerticalGrid(
                        state = grid,
                        columns = GridCells.Fixed(6),
                        horizontalArrangement = Arrangement.spacedBy(d(6)),
                        verticalArrangement = Arrangement.spacedBy(d(6)),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                    ) {
                        items(selection.ranges.total) { i ->
                            val active = i == session.index
                            Box(
                                Modifier
                                    .aspectRatio(1.35f)
                                    .clip(RoundedCornerShape(d(10)))
                                    .background(if (active) Rouge.Core else Ink.Surface)
                                    .border(
                                        d(1),
                                        if (active) Color.Transparent else Ink.Line,
                                        RoundedCornerShape(d(10)),
                                    )
                                    .clickable { playSelected(i) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "${i + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) inkOnAccent else Paper.Secondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (speedOpen) {
        PlaybackSpeedDialog(
            phone = true,
            selected = session.rates.fixed,
            onSelect = session.rates::select,
            onDismiss = { speedOpen = false; poke() },
            rates = session.rates,
        )
    }
}

@Composable
internal fun PortraitTopControls(
    episodeNumber: Int,
    speed: Float,
    onBack: () -> Unit,
    onEnterFullscreen: () -> Unit,
    onEpisodes: () -> Unit,
    onSpeed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
        val title = "第 $episodeNumber 集"
        val speedText = PlaybackSpeed.label(speed)
        val measurer = rememberTextMeasurer()
        val titleStyle = MaterialTheme.typography.titleSmall
        val normal = MaterialTheme.typography.labelMedium
        val compact = normal.copy(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp)
        // 用户界面缩放和系统字号可以同时放大。按钮无法并排时只取消额外的界面缩放，
        // 保留系统字体缩放和 48dp 触控范围，集数不够放时只显示数字。
        val density = LocalDensity.current
        val remaining = with(density) {
            val action = 48.dp.roundToPx()
            val speedWidth = measurer.measure(speedText, normal).size.width + 2 * 6.dp.roundToPx()
            val episodesWidth = measurer.measure("选集", normal).size.width + 2 * 4.dp.roundToPx()
            constraints.maxWidth - action * 2 - maxOf(action, speedWidth) - maxOf(action, episodesWidth)
        }
        val labelStyle = if (measurer.measure(episodeNumber.toString(), normal).size.width > remaining) {
            compact
        } else normal
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconAction(Icons.Rounded.ArrowBackIosNew, "返回", 18.dp, onBack)
            BoxWithConstraints(Modifier.weight(1f)) {
                val full = measurer.measure(title, titleStyle).size.width <= constraints.maxWidth
                Text(
                    if (full) title else episodeNumber.toString(),
                    modifier = Modifier.semantics { contentDescription = title },
                    style = if (full) titleStyle else labelStyle,
                    color = Paper.Primary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            val target = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clip(RoundedCornerShape(24.dp))
            Box(
                target.clickable(role = Role.Button, onClickLabel = "选择播放倍速", onClick = onSpeed)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(speedText, style = labelStyle, color = Paper.Secondary, maxLines = 1, softWrap = false)
            }
            IconAction(Icons.Rounded.Fullscreen, "全屏观看", 22.dp, onEnterFullscreen)
            Box(
                target.clickable(role = Role.Button, onClick = onEpisodes).padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("选集", style = labelStyle, color = Paper.Secondary, maxLines = 1, softWrap = false)
            }
        }
    }
}

/** 弹幕层：复用电视版的 DanmakuView，跟随 session 的弹幕播放器。 */
@Composable
private fun PortraitDanmakuLayer(session: PlayerSession, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val danmakuView = remember { com.hongguotv.nativeapp.DanmakuView(context) }
    val renderer = danmakuView as com.hongguotv.nativeapp.DanmakuRenderer
    AndroidView(factory = { danmakuView }, modifier = modifier)
    DisposableEffect(renderer) {
        session.attachDanmaku(renderer)
        onDispose { session.detachDanmaku(renderer) }
    }
}

/** 竖屏播放页的视频层：与电视版同一套双播放器无缝连播，只是不做旋转。 */
@Composable
private fun PortraitVideoLayer(
    session: PlayerSession,
    modifier: Modifier = Modifier,
    /** 强制缩放模式：竖屏源铺满屏幕用 ZOOM，横屏源保持用户的全局设置。 */
    forceResizeMode: Int? = null,
) {
    // 竖屏页强制走 TextureView：上下滑切集要整页位移，
    // SurfaceView 参与 View 变换会在部分机型上黑屏/不同步。
    val needsTexture = true
    key(needsTexture) {
        AndroidView(
            factory = { ctx -> buildPortraitLayer(ctx, session, needsTexture, 0) },
            update = { view ->
                view.resizeMode = forceResizeMode ?: session.frameResizeMode
                session.reapplyVideoLayerOrder()
            },
            onRelease = { view -> session.detachPlayerView(view, 0) },
            modifier = modifier,
        )
        if (session.dualVideoLayers) {            AndroidView(
                factory = { ctx -> buildPortraitLayer(ctx, session, needsTexture, 1) },
                update = { view ->
                    view.resizeMode = forceResizeMode ?: session.frameResizeMode
                    session.reapplyVideoLayerOrder()
                },
                onRelease = { view -> session.detachPlayerView(view, 1) },
                modifier = modifier,
            )
        }
    }
}

private fun buildPortraitLayer(
    ctx: Context,
    session: PlayerSession,
    needsTexture: Boolean,
    slot: Int,
): PlayerView {
    val layout = if (needsTexture) R.layout.player_view_texture else R.layout.player_view_surface
    val view = View.inflate(ctx, layout, null) as PlayerView
    return view.apply {
        useController = false
        isFocusable = false
        isFocusableInTouchMode = false
        descendantFocusability = android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
        // 短剧源是 9:16：先按竖屏比例占位，首帧不会先铺满再缩回去。
        findViewById<AspectRatioFrameLayout>(androidx.media3.ui.R.id.exo_content_frame)
            ?.setAspectRatio(9f / 16f)
        session.attachPlayerView(this, slot)
        post {
            if (isAttachedToWindow) {
                resizeMode = session.frameResizeMode
                requestLayout()
            }
        }
    }
}

@Composable
private fun IconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    sizeDp: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = Paper.Pure, modifier = Modifier.size(sizeDp))
    }
}

@Composable
private fun PlayPauseBadge(playing: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(d(56))
            .clip(CircleShape)
            .background(Color(0x66000000))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (playing) "暂停" else "播放",
            tint = Paper.Pure,
            modifier = Modifier.size(d(30)),
        )
    }
}

@Composable
private fun CircularBuffering() {
    androidx.compose.material3.CircularProgressIndicator(
        color = Rouge.Core,
        strokeWidth = d(2),
        modifier = Modifier.size(d(30)),
    )
}

/** 横版视频的弹幕开关、剧名和简介；竖版播放时不显示。 */
@Composable
private fun WideVideoInfoPanel(
    session: PlayerSession,
    onDanmakuSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val series = session.series
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = d(16), vertical = d(8)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 标题上方的「弹」字标签：弹幕开关，红果信息区的标志性元素
            Box(
                Modifier
                    .clip(RoundedCornerShape(d(6)))
                    .background(if (session.danmakuEnabled) Color(0xFF343434) else Color(0x14FFFFFF))
                    .clickable { session.toggleDanmaku() }
                    .padding(horizontal = d(8), vertical = d(3)),
            ) {
                Text(
                    "弹",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (session.danmakuEnabled) Paper.Pure else Paper.Tertiary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.width(8.dp))
            Row(
                Modifier
                    .clip(RoundedCornerShape(d(6)))
                    .background(Color(0x14FFFFFF))
                    .clickable(onClick = onDanmakuSettings)
                    .padding(horizontal = d(8), vertical = d(3)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Settings, "弹幕设置", tint = Paper.Secondary, modifier = Modifier.size(d(12)))
                Spacer(Modifier.width(d(4)))
                Text("设置", style = MaterialTheme.typography.labelSmall, color = Paper.Secondary)
            }
        }
        Spacer(Modifier.height(d(8)))
        Text(
            series.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Paper.Primary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(d(8)))
        if (series.description.isNotBlank()) {
            Text(
                series.description,
                style = MaterialTheme.typography.bodySmall,
                color = Paper.Tertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
