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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.key
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.hongguotv.core.SeasonEntry
import com.hongguotv.core.Series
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
    onRetry: () -> Unit,
    onPlay: (Int, Long) -> Unit,
    onFavorite: () -> Unit,
    onSeries: (Series) -> Unit,
    onReserve: (SeasonEntry) -> Unit,
    onReserveToggle: () -> Unit,
    reserved: Boolean,
) {
    val series = state.series ?: return
    val episodes = state.detail?.episodes.orEmpty()
    var tab by remember(series.id) { mutableIntStateOf(1) }
    val selection = rememberEpisodeSelection(series.id, episodes.size, state.resumeIndex)
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val playEpisode: (Int) -> Unit = { index ->
        onPlay(index, if (index == state.resumeIndex) state.resumePosition else 0L)
    }
    val isUpcoming = state.seasons.any { it.series.id == series.id && it.upcoming } ||
        episodes.singleOrNull() == series.id
    val failed = state.error != null || (!state.loading && episodes.isEmpty() && !isUpcoming)

    // 让短简介下方的留白、选集和操作栏共用同一底色。
    Column(Modifier.fillMaxSize().background(Ink.Deep)) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val gap = d(8)
            val gutter = d(16)
            val columns = ((maxWidth - gutter * 2 + gap) / (48.dp + gap)).toInt().coerceAtLeast(1)
            val list = key(series.id) { rememberLazyListState() }
            // 封面、置顶栏各占一项。根据置顶栏实测高度定位，避免遮住目标行。
            val firstRow = 2
            fun headerHeight() = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == 1 }?.size ?: 0
            LaunchedEffect(selection, columns) {
                val row = state.resumeIndex / columns
                if (row >= 5 && tab == 1 && state.resumeIndex in episodes.indices) {
                    list.scrollToItem(1)
                    list.scrollToItem(firstRow + row, -headerHeight())
                }
            }
            LaunchedEffect(selection, columns, tab) {
                if (tab != 1) return@LaunchedEffect
                snapshotFlow {
                    val header = headerHeight()
                    val row = list.layoutInfo.visibleItemsInfo.firstOrNull {
                        it.index >= firstRow && it.offset + it.size / 2 > header
                    }?.index ?: firstRow
                    selection.ranges.visiblePage((row - firstRow) * columns, columns,
                        list.canScrollBackward && !list.canScrollForward) to list.isScrollInProgress
                }.collect { (page, scrolling) -> selection.onViewport(page, scrolling) }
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
                                    when {
                                        state.loading -> "正在加载…"
                                        failed -> "剧集加载失败"
                                        isUpcoming -> "待上线"
                                        else -> "全${episodes.size}集"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Paper.Tertiary,
                                )
                            }
                        }
                    }
                }
                stickyHeader {
                    Column(Modifier.fillMaxWidth().background(Ink.Deep).padding(horizontal = gutter)) {
                        if (state.seasons.any { it.series.id != series.id }) {
                            PhoneSeasons(state.seasons, series.id, onSeries, onReserve)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DetailTab("简介", tab == 0) { tab = 0 }
                            Spacer(Modifier.width(d(20)))
                            DetailTab("选集", tab == 1) { tab = 1 }
                            Spacer(Modifier.weight(1f))
                            if (tab == 1) EpisodeJump(selection.ranges, playEpisode)
                        }
                        if (tab == 1) EpisodeRangeTabs(selection) {
                            list.requestScrollToItem(firstRow + it / columns, -headerHeight())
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
                } else if (failed || state.loading || isUpcoming) {
                    item {
                        Text(
                            when {
                                state.loading -> "正在加载选集…"
                                failed -> "暂时无法获取剧集，请重试"
                                else -> "本季暂未上线"
                            },
                            color = Paper.Secondary, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = gutter, vertical = gap),
                        )
                    }
                } else {
                    items((episodes.size + columns - 1) / columns) { row ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = gutter).padding(bottom = gap),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            repeat(columns) { offset ->
                                val index = row * columns + offset
                                if (index !in episodes.indices) Spacer(Modifier.weight(1f))
                                else EpisodeButton(
                                    index = index,
                                    active = index == state.resumeIndex,
                                    progress = state.episodeProgress[index] ?: 0f,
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
                    .clickable(enabled = !state.loading) {
                        when {
                            failed -> onRetry()
                            isUpcoming -> onReserveToggle()
                            else -> onPlay(state.resumeIndex, state.resumePosition)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isUpcoming && !failed && !state.loading) {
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
                            state.loading -> "加载中…"
                            failed -> "重新加载"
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
private fun EpisodeButton(index: Int, active: Boolean, progress: Float, modifier: Modifier, onClick: () -> Unit) {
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
        if (!active && progress > 0f) {
            Box(Modifier.align(Alignment.BottomCenter).padding(horizontal = 8.dp, vertical = 5.dp)
                .fillMaxWidth().height(2.dp).background(Ink.Line, CircleShape)) {
                Box(Modifier.fillMaxWidth(progress.coerceAtMost(1f)).height(2.dp).background(Paper.Secondary, CircleShape))
            }
        }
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

@Composable
private fun PhoneSeasons(
    seasons: List<SeasonEntry>,
    currentId: String,
    onSeries: (Series) -> Unit,
    onReserve: (SeasonEntry) -> Unit,
) {
    val active = seasons.indexOfFirst { it.series.id == currentId }
    val strip = key(currentId) { rememberLazyListState(active.coerceAtLeast(0)) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("系列", style = MaterialTheme.typography.labelLarge, color = Paper.Secondary)
        Spacer(Modifier.width(d(12)))
        LazyRow(state = strip, horizontalArrangement = Arrangement.spacedBy(d(8))) {
            items(seasons, key = { it.series.id }) { entry ->
                val current = entry.series.id == currentId
                val suffix = when {
                    entry.reservable && entry.subscribed -> " · 已预约"
                    entry.reservable -> " · 预约"
                    entry.upcoming -> " · 待上线"
                    else -> ""
                }
                Box(
                    Modifier.height(48.dp).semantics { selected = current }
                        .clickable(enabled = entry.reservable || (!current && !entry.upcoming)) {
                            if (entry.reservable) onReserve(entry) else onSeries(entry.series)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        entry.label + suffix,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (current) inkOnAccent else if (entry.upcoming && !entry.reservable) Paper.Tertiary else Paper.Primary,
                        fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.background(if (current) Rouge.Core else Ink.SurfaceHigh, RoundedCornerShape(d(10)))
                            .padding(horizontal = d(14), vertical = d(8)),
                    )
                }
            }
        }
    }
}
