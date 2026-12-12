// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.screens

import com.hongguotv.nativeapp.ui.theme.inkOnAccent
import com.hongguotv.nativeapp.ui.theme.Rouge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
 * 海报与详情共用一个滚动区，播放和收藏按钮固定在底部。
 *
 * 电视端仍用原来的横向布局，入口在 [DetailScreen] 顶部按 `ui.phone` 分发。
 */
@OptIn(ExperimentalFoundationApi::class)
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
    var tab by remember(series.id) { mutableIntStateOf(1) }
    val selection = rememberEpisodeSelection(series.id, episodes.size, state.resumeIndex)
    val range = selection.indices
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val playEpisode: (Int) -> Unit = { index ->
        onPlay(index, if (index == state.resumeIndex) state.resumePosition else 0L)
    }
    val isUpcoming = episodes.size <= 1 && series.episodes.isEmpty()

    // 让短简介下方的留白、选集和操作栏共用同一底色。
    Column(Modifier.fillMaxSize().background(Ink.Deep)) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val gap = d(8)
            val gutter = d(16)
            val columns = ((maxWidth - gutter * 2 + gap) / (48.dp + gap)).toInt().coerceAtLeast(1)
            val list = rememberLazyListState()
            // 长剧续播时把当前集放到置顶分段栏下方，普通短剧保留完整封面。
            LaunchedEffect(selection, columns) {
                val row = (state.resumeIndex - range.first) / columns
                if (row >= 5 && tab == 1 && state.resumeIndex in range) list.scrollToItem(row - 1)
            }
            LazyColumn(Modifier.fillMaxSize(), state = list) {
                item {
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

                    Column(
                        Modifier
                            .fillMaxWidth()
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
                    }
                }
                stickyHeader {
                    Column(Modifier.fillMaxWidth().background(Ink.Deep).padding(horizontal = gutter)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DetailTab("简介", tab == 0) { tab = 0 }
                            Spacer(Modifier.width(d(20)))
                            DetailTab("选集", tab == 1) { tab = 1 }
                            Spacer(Modifier.weight(1f))
                            if (tab == 1) EpisodeJump(selection.ranges, playEpisode)
                        }
                        if (tab == 1) EpisodeRangeTabs(selection) {
                            if (list.firstVisibleItemIndex > 0) list.requestScrollToItem(1)
                        }
                        Spacer(Modifier.height(gap))
                    }
                }
                if (tab == 0) {
                    item {
                        Text(
                            series.description.ifBlank { "暂无简介" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Paper.Secondary,
                            modifier = Modifier.padding(horizontal = gutter, vertical = gap),
                        )
                    }
                } else {
                    items((range.count() + columns - 1) / columns) { row ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = gutter).padding(bottom = gap),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            repeat(columns) { offset ->
                                val index = range.first + row * columns + offset
                                if (index !in range) Spacer(Modifier.weight(1f))
                                else EpisodeButton(
                                    index = index,
                                    active = index == state.resumeIndex,
                                    modifier = Modifier.weight(1f),
                                    onClick = { playEpisode(index) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---- 底部常驻按钮 ----
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = d(16), vertical = d(10)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 主按钮：可播 -> 播放/续播；待上线 -> 预约
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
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
                    .clip(RoundedCornerShape(12.dp))
                    .border(d(1), Ink.LineSoft, RoundedCornerShape(12.dp))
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
private fun EpisodeButton(index: Int, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(d(10)))
            .background(if (active) Rouge.Core else Ink.SurfaceHigh)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "${index + 1}",
            style = MaterialTheme.typography.bodyMedium,
            color = if (active) inkOnAccent else Paper.Primary,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
        )
        if (active) {
            Icon(
                Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = inkOnAccent,
                modifier = Modifier.align(Alignment.TopEnd).padding(d(3)).size(d(11)),
            )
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
