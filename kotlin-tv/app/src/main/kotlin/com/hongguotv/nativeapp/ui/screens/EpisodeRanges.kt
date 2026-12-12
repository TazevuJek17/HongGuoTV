// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hongguotv.nativeapp.ui.theme.Ink
import com.hongguotv.nativeapp.ui.theme.Paper

/** 内部统一用从零开始的全剧索引，仅在显示与输入时换算成集号。 */
internal class EpisodeRanges(val total: Int) {
    val size = when {
        total <= 120 -> 30
        total <= 300 -> 50
        total <= 500 -> 100
        else -> 200
    }
    val count = (total + size - 1) / size
    fun pageOf(index: Int) = (index / size).coerceIn(0, (count - 1).coerceAtLeast(0))
    fun indices(page: Int): IntRange {
        val start = page * size
        return start until minOf(start + size, total)
    }
    fun label(page: Int): String {
        val range = indices(page)
        return if (range.first == range.last) (range.last + 1).toString()
            else "${range.first + 1}-${range.last + 1}"
    }
    fun parseEpisode(input: String): Int? = input.toIntOrNull()?.takeIf { it in 1..total }?.minus(1)
}

internal class EpisodeSelection(val ranges: EpisodeRanges, current: Int) {
    var page by mutableIntStateOf(ranges.pageOf(current))
    val indices get() = ranges.indices(page)
}

@Composable
internal fun rememberEpisodeSelection(id: String, total: Int, current: Int) =
    remember(id, total, current) { EpisodeSelection(EpisodeRanges(total), current) }

@Composable
internal fun EpisodeRangeTabs(selection: EpisodeSelection, onChange: () -> Unit = {}) {
    val ranges = selection.ranges
    if (ranges.count <= 1) return
    val list = rememberLazyListState()
    LaunchedEffect(selection, selection.page) {
        val info = list.layoutInfo
        val item = info.visibleItemsInfo.find { it.index == selection.page }
        if (item == null || item.offset < 0 || item.offset + item.size > info.viewportEndOffset) {
            list.scrollToItem(selection.page)
        }
    }
    LazyRow(
        state = list,
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(ranges.count) { page ->
            val active = selection.page == page
            Text(
                ranges.label(page),
                fontSize = 13.sp, lineHeight = 20.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                color = if (active) Paper.Primary else Paper.Tertiary,
                modifier = Modifier.semantics { selected = active }
                    .clickable {
                        if (selection.page != page) {
                            selection.page = page
                            onChange()
                        }
                    }
                    .padding(vertical = 10.dp),
            )
        }
    }
}

@Composable
internal fun EpisodeJump(ranges: EpisodeRanges, onPlay: (Int) -> Unit) {
    if (ranges.count <= 1) return
    var open by remember(ranges) { mutableStateOf(false) }
    Text(
        "跳集", color = Paper.Primary, fontSize = 14.sp,
        modifier = Modifier.clickable { open = true }.padding(horizontal = 8.dp, vertical = 8.dp),
    )
    if (!open) return
    var input by remember { mutableStateOf("") }
    val target = ranges.parseEpisode(input)
    val focus = remember { FocusRequester() }
    fun submit() {
        if (target != null) {
            open = false
            onPlay(target)
        }
    }
    AlertDialog(
        onDismissRequest = { open = false },
        containerColor = Ink.Surface,
        title = { Text("跳转到指定集") },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { value -> if (value.all { it in '0'..'9' }) input = value },
                label = { Text("集数（1–${ranges.total}）") },
                singleLine = true,
                isError = input.isNotEmpty() && target == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
            LaunchedEffect(Unit) { focus.requestFocus() }
        },
        confirmButton = { TextButton(enabled = target != null, onClick = { submit() }) { Text("播放") } },
        dismissButton = { TextButton(onClick = { open = false }) { Text("取消") } },
    )
}
