// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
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
        modifier.fillMaxWidth().height(56.dp).background(Ink.Deep).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (current == Tab.SETTINGS || current == Tab.NEW_DRAMA) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回") }
        } else Spacer(Modifier.width(8.dp))
        Text(
            when (current) { Tab.SETTINGS -> "设置"; else -> "红果Go" },
            fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Paper.Primary,
            modifier = Modifier.weight(1f),
        )
        if (current != Tab.NEW_DRAMA) TextButton(onClick = onNew) { Text("新剧", color = Paper.Secondary) }
        IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, "搜索", tint = Paper.Primary) }
    }
}

@Composable
fun PhoneBottomNav(current: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val entries = listOf(
        Triple(Tab.HOME, "首页", Icons.Outlined.Home),
        Triple(Tab.THEATER, "剧场", Icons.Outlined.VideoLibrary),
        Triple(Tab.RANK, "排行", Icons.Outlined.BarChart),
        Triple(Tab.LIBRARY, "追剧", Icons.Outlined.Bookmark),
        Triple(Tab.ACCOUNT, "我的", Icons.Outlined.Person),
    )
    val selected = when (current) { Tab.SETTINGS -> Tab.ACCOUNT; Tab.NEW_DRAMA -> Tab.HOME; else -> current }
    NavigationBar(modifier.height(64.dp), containerColor = Ink.Deep, tonalElevation = 0.dp, windowInsets = WindowInsets(0)) {
        entries.forEach { (tab, label, icon) ->
            NavigationBarItem(
                selected = selected == tab, onClick = { onSelect(tab) },
                icon = { Icon(icon, null, Modifier.size(24.dp)) },
                label = { Text(label, fontSize = 12.sp, fontWeight = if (selected == tab) FontWeight.Bold else FontWeight.Normal, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Paper.Primary, selectedTextColor = Paper.Primary,
                    indicatorColor = Color.Transparent,
                    unselectedIconColor = Paper.Tertiary, unselectedTextColor = Paper.Tertiary,
                ),
            )
        }
    }
}

/** A compact content-first cover, with two actions and room for a two-line title. */
@Composable
fun PhoneHeroBanner(series: Series, meta: List<String>, resumeLabel: String?, onPlay: () -> Unit, onDetail: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(top = 56.dp).clickable(onClick = onDetail)) {
        AsyncImage(series.cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color.Black.copy(alpha = .23f), .45f to Color.Black.copy(alpha = .55f), 1f to Ink.Deep,
        )))
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 40.dp)) {
            Text(series.title, fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold,
                color = Paper.Primary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            Text(meta.joinToString(" · "), style = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp, fontFeatureSettings = "tnum"), color = Paper.Secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPlay, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Paper.Primary, contentColor = inkOnAccent), contentPadding = PaddingValues(horizontal = 16.dp), modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Rounded.PlayArrow, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (resumeLabel != null) "继续观看" else "立即播放")
                }
                Button(onClick = onDetail, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = .16f)), modifier = Modifier.height(48.dp)) { Text("详情", color = Paper.Primary) }
            }
        }
    }
}
