// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hongguotv.core.Series
import com.hongguotv.nativeapp.ui.nav.Tab
import com.hongguotv.nativeapp.ui.theme.*

/** Native phone navigation. TV keeps its existing top rail and focus behavior. */
@Composable
fun PhoneHeader(current: Tab, onSearch: () -> Unit, onNew: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().height(64.dp).background(Ink.Deep).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (current == Tab.SETTINGS || current == Tab.NEW_DRAMA) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回") }
        } else Spacer(Modifier.width(8.dp))
        Text(
            when (current) { Tab.SETTINGS -> "设置"; else -> "红果 TV" },
            fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Paper.Primary,
            modifier = Modifier.weight(1f),
        )
        if (current != Tab.NEW_DRAMA) TextButton(onClick = onNew) { Text("新剧", color = Paper.Secondary) }
        IconButton(onClick = onSearch) { Icon(Icons.Rounded.Search, "搜索", tint = Paper.Primary) }
    }
}

@Composable
fun PhoneBottomNav(current: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val entries = listOf(
        Triple(Tab.HOME, "首页", Icons.Rounded.Home),
        Triple(Tab.THEATER, "剧场", Icons.Rounded.VideoLibrary),
        Triple(Tab.RANK, "排行", Icons.Rounded.BarChart),
        Triple(Tab.LIBRARY, "追剧", Icons.Rounded.Bookmark),
        Triple(Tab.ACCOUNT, "我的", Icons.Rounded.Person),
    )
    val selected = when (current) { Tab.SETTINGS -> Tab.ACCOUNT; Tab.NEW_DRAMA -> Tab.HOME; else -> current }
    NavigationBar(modifier.height(72.dp), containerColor = Ink.Base, tonalElevation = 0.dp, windowInsets = WindowInsets(0)) {
        entries.forEach { (tab, label, icon) ->
            NavigationBarItem(
                selected = selected == tab, onClick = { onSelect(tab) },
                icon = { Icon(icon, null, Modifier.size(23.dp)) },
                label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = inkOnAccent, selectedTextColor = Paper.Primary,
                    indicatorColor = Rouge.Core,
                    unselectedIconColor = Paper.Tertiary, unselectedTextColor = Paper.Tertiary,
                ),
            )
        }
    }
}

/** A compact content-first cover, with two actions and room for a two-line title. */
@Composable
fun PhoneHeroBanner(series: Series, meta: List<String>, resumeLabel: String?, onPlay: () -> Unit, onDetail: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().clickable(onClick = onDetail)) {
        AsyncImage(series.cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color.Black.copy(alpha = .15f), .45f to Color.Black.copy(alpha = .30f), 1f to Ink.Deep,
        )))
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 48.dp)) {
            Text(series.title, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold,
                color = Paper.Primary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            Text(meta.joinToString(" · "), fontSize = 13.sp, color = Paper.Secondary, maxLines = 1)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onPlay, colors = ButtonDefaults.buttonColors(containerColor = Rouge.Core, contentColor = inkOnAccent), contentPadding = PaddingValues(horizontal = 18.dp), modifier = Modifier.height(44.dp)) {
                    Icon(Icons.Rounded.PlayArrow, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (resumeLabel != null) "继续观看" else "立即播放")
                }
                OutlinedButton(onClick = onDetail, modifier = Modifier.height(44.dp)) { Text("查看详情", color = Paper.Primary) }
            }
        }
    }
}
