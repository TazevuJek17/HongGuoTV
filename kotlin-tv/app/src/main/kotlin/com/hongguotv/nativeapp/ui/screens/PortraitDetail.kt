// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.screens

import com.hongguotv.nativeapp.ui.theme.inkOnAccent
import com.hongguotv.nativeapp.ui.theme.Rouge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.hongguotv.nativeapp.ui.data.DetailState
import com.hongguotv.nativeapp.ui.theme.Ink
import com.hongguotv.nativeapp.ui.theme.Paper
import com.hongguotv.nativeapp.ui.theme.d

/**
 * 手机竖屏详情页，版式对齐红果：
 * 上方黑底画面区（居中竖版海报）、下方白色圆角内容卡
 * （剧名/总集数、简介与选集切换、按 30 集分段的集数网格）、底部常驻收藏按钮。
 *
 * 电视端仍用原来的横向布局，入口在 [DetailScreen] 顶部按 `ui.phone` 分发。
 */
@Composable
fun PortraitDetailScreen(
    state: DetailState,
    onBack: () -> Unit,
    onPlay: (Int, Long) -> Unit,
    onFavorite: () -> Unit,
    onReserveToggle: () -> Unit,
    reserved: Boolean,
) {
    val series = state.series ?: return
    val episodes = state.detail?.episodes.orEmpty()
    var tab by remember { mutableIntStateOf(1) } // 0 简介，1 选集（默认选集，与红果一致）
    var segment by remember { mutableIntStateOf(0) }
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp

    // 每 30 集一段：1-30 / 31-60 / …
    val segments = remember(episodes.size) {
        if (episodes.isEmpty()) emptyList()
        else (0 until (episodes.size + 29) / 30).map { i ->
            val start = i * 30
            val end = minOf(start + 30, episodes.size) - 1
            if (start == end) "${start + 1}" else "${start + 1}-${end + 1}"
        }
    }
    val activeSegment = segment.coerceIn(0, (segments.size - 1).coerceAtLeast(0))
    val segStart = activeSegment * 30
    val segEnd = minOf(segStart + 30, episodes.size)
    val isUpcoming = episodes.size <= 1 && series.episodes.isEmpty()

    Box(Modifier.fillMaxSize().background(Ink.Deep)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            // ---- 顶部画面区 ----
            // 按 16:9 铺满宽度、紧贴状态栏，下面白卡片立刻接上（红果详情页的排法）。
            // 之前固定 42% 屏高再居中缩放，横版封面会在上下留出一大片纯黑。
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(screenWidth * 9f / 16f)
                    .background(Color.Black),
            ) {
                AsyncImage(
                    model = series.cover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(d(10))
                        .size(d(34))
                        .clip(CircleShape)
                        .background(Color(0x66000000))
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.ArrowBackIosNew,
                        contentDescription = "返回",
                        tint = Paper.Pure,
                        modifier = Modifier.size(d(17)),
                    )
                }
            }

            // ---- 白色内容卡 ----
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = d(20), topEnd = d(20)))
                    .background(Ink.Base)
                    .padding(horizontal = d(16), vertical = d(16)),
            ) {
                // 剧名行：小封面 + 标题 + 总集数
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = series.cover,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = d(46), height = d(62))
                            .clip(RoundedCornerShape(d(8))),
                    )
                    Spacer(Modifier.width(d(12)))
                    Column(Modifier.weight(1f)) {
                        Text(
                            series.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Paper.Primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(d(4)))
                        Text(
                            "全${if (episodes.isNotEmpty()) episodes.size else series.episodes.size}集",
                            style = MaterialTheme.typography.bodySmall,
                            color = Paper.Tertiary,
                        )
                    }
                }
                Spacer(Modifier.height(d(16)))

                // 简介 / 选集 切换
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DetailTab("简介", tab == 0) { tab = 0 }
                    Spacer(Modifier.width(d(20)))
                    DetailTab("选集", tab == 1) { tab = 1 }
                }
                Spacer(Modifier.height(d(12)))

                if (tab == 0) {
                    Text(
                        series.description.ifBlank { "暂无简介" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Paper.Secondary,
                    )
                } else {
                    // 分段（超过 30 集才出现）。1000 集会有 34 段，必须横向滚动，
                    // 直接排一行会被挤成竖排的乱码。
                    if (segments.size > 1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(d(18)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                        ) {
                            segments.forEachIndexed { i, label ->
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (i == activeSegment) Paper.Primary else Paper.Tertiary,
                                    fontWeight = if (i == activeSegment) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier
                                        .clickable { segment = i }
                                        .padding(vertical = d(4)),
                                )
                            }
                        }
                        Spacer(Modifier.height(d(10)))
                    }
                    // 集数网格：6 列，已看过的集标出进度点
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(d(8)),
                        verticalArrangement = Arrangement.spacedBy(d(8)),
                        modifier = Modifier.fillMaxWidth().height(d(240)),
                    ) {
                        items((segStart until segEnd).toList()) { idx ->
                            val active = idx == state.resumeIndex
                            Box(
                                Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(d(10)))
                                    .background(
                                        if (active) Rouge.Core else Ink.SurfaceHigh,
                                    )
                                    .clickable {
                                        onPlay(idx, if (idx == state.resumeIndex) state.resumePosition else 0L)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "${idx + 1}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (active) inkOnAccent else Paper.Primary,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                )
                                if (active) {
                                    // 正在看的那一集右上角一个播放小标
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = inkOnAccent,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(d(3))
                                            .size(d(11)),
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(d(72)))
            }
        }

        // ---- 底部常驻按钮 ----
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Ink.Base)
                .padding(horizontal = d(16), vertical = d(10)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 主按钮：可播 -> 播放/续播；待上线 -> 预约
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(d(999)))
                    .background(if (isUpcoming) Ink.SurfaceHigh else Rouge.Core)
                    .clickable {
                        if (isUpcoming) onReserveToggle()
                        else onPlay(state.resumeIndex, state.resumePosition)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isUpcoming) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = inkOnAccent,
                            modifier = Modifier.size(d(18)),
                        )
                        Spacer(Modifier.width(d(4)))
                    }
                    Text(
                        when {
                            isUpcoming -> if (reserved) "取消预约" else "立即预约"
                            state.resumeProgress != null -> "继续第 ${state.resumeIndex + 1} 集"
                            else -> "播放第 1 集"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isUpcoming) Paper.Primary else inkOnAccent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Spacer(Modifier.width(d(10)))
            Box(
                Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(d(999)))
                    .border(d(1), Ink.LineSoft, RoundedCornerShape(d(999)))
                    .clickable { onFavorite() }
                    .padding(horizontal = d(18)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (state.favorite) "已收藏" else "收藏",
                    style = MaterialTheme.typography.titleSmall,
                    color = Paper.Primary,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun DetailTab(label: String, active: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) Paper.Primary else Paper.Tertiary,
        )
        Spacer(Modifier.height(d(4)))
        Box(
            Modifier
                .width(d(18))
                .height(d(2))
                .clip(RoundedCornerShape(d(2)))
                .background(if (active) Paper.Primary else Color.Transparent),
        )
    }
}
