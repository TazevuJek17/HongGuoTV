// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import com.hongguotv.nativeapp.ui.components.PosterCard
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hongguotv.core.Series
import com.hongguotv.core.SyncMode
import com.hongguotv.nativeapp.ui.data.AccountState
import com.hongguotv.nativeapp.ui.data.LibraryState
import com.hongguotv.nativeapp.ui.data.LoginMode
import com.hongguotv.nativeapp.ui.theme.*

@Composable
internal fun PhoneAccountPanel(
    state: AccountState, library: LibraryState,
    onSettings: () -> Unit, onLogin: () -> Unit, onSignOut: () -> Unit,
    onSwitchMode: (LoginMode) -> Unit, onPhone: (String) -> Unit, onCode: (String) -> Unit,
    onSendCode: () -> Unit, onVerify: () -> Unit, onResetPhone: () -> Unit,
    onCountryCode: (String) -> Unit, onOpenLibrary: (LibraryTab) -> Unit,
    onDetail: (Series) -> Unit, onResume: (Series) -> Unit,
    onToggleSync: (Boolean, SyncMode) -> Unit, onSyncNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var syncMode by remember { mutableStateOf(SyncMode.MERGE) }
    var chooseMode by remember { mutableStateOf(false) }
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 72.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("我的", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(if (state.signedIn) state.nickname.ifBlank { "红果用户" } else "收藏好剧，下次接着看", color = Paper.Tertiary, style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(onClick = onSettings) { Icon(Icons.Outlined.Settings, "设置") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Triple("观看历史", library.history.size, LibraryTab.HISTORY), Triple("我的收藏", library.favorites.size, LibraryTab.FAVORITES), Triple("我的预约", library.reservations.size, LibraryTab.RESERVATIONS)).forEach { (label, count, tab) ->
                Card(onClick = { onOpenLibrary(tab) }, modifier = Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Ink.Surface)) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(count.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(label, style = MaterialTheme.typography.labelMedium, color = Paper.Secondary, maxLines = 1)
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(Ink.Surface, RoundedCornerShape(16.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (state.signedIn) {
                Text("账号与同步", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (!state.syncEnabled) Box {
                    TextButton(onClick = { chooseMode = true }) {
                        Text("首次同步：" + when (syncMode) { SyncMode.CLOUD_WINS -> "云端覆盖本机"; SyncMode.LOCAL_WINS -> "本机覆盖云端"; else -> "双向合并" })
                    }
                    DropdownMenu(chooseMode, { chooseMode = false }) {
                        listOf(SyncMode.MERGE to "双向合并", SyncMode.CLOUD_WINS to "云端覆盖本机", SyncMode.LOCAL_WINS to "本机覆盖云端").forEach { (mode, text) ->
                            DropdownMenuItem(text = { Text(text) }, onClick = { syncMode = mode; chooseMode = false })
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("同步收藏和观看进度", modifier = Modifier.weight(1f))
                    Switch(checked = state.syncEnabled, onCheckedChange = { onToggleSync(it, syncMode) }, enabled = !state.syncBusy,
                        colors = SwitchDefaults.colors(checkedThumbColor = Ink.Deep, checkedTrackColor = Rouge.Core))
                }
                if (state.syncStatus.isNotBlank()) Text(state.syncStatus, color = Paper.Secondary)
                OutlinedButton(shape = RoundedCornerShape(12.dp), onClick = onSyncNow, enabled = state.syncEnabled && !state.syncBusy, modifier = Modifier.fillMaxWidth()) { Text(if (state.syncBusy) "正在同步…" else "立即同步") }
                TextButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) { Text("退出登录") }
            } else {
                Text(if (state.mode == LoginMode.PHONE) "手机验证登录" else "扫码登录", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (state.mode == LoginMode.PHONE) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(shape = RoundedCornerShape(12.dp), value = state.countryCode, onValueChange = onCountryCode, label = { Text("区号") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.width(82.dp))
                        OutlinedTextField(shape = RoundedCornerShape(12.dp), value = state.phone, onValueChange = onPhone, label = { Text("手机号") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.weight(1f), enabled = !state.verifying)
                    }
                    OutlinedTextField(shape = RoundedCornerShape(12.dp), value = state.code, onValueChange = onCode, label = { Text("验证码") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !state.verifying)
                    state.phoneError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    OutlinedButton(shape = RoundedCornerShape(12.dp), onClick = onSendCode, enabled = state.phoneValid && !state.sending && state.countdown == 0, modifier = Modifier.fillMaxWidth()) {
                        Text(when { state.sending -> "正在发送…"; state.countdown > 0 -> "${state.countdown} 秒后重新获取"; else -> "获取验证码" })
                    }
                    Button(shape = RoundedCornerShape(12.dp), onClick = onVerify, enabled = state.phoneValid && state.codeValid && !state.verifying, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text(if (state.verifying) "正在验证…" else "登录") }
                    TextButton(onClick = { onSwitchMode(LoginMode.QR); onLogin() }, modifier = Modifier.fillMaxWidth()) { Text("改用扫码登录", color = Paper.Secondary) }
                } else {
                    val bitmap = remember(state.qrBitmap) { state.qrBitmap?.let { BitmapFactory.decodeByteArray(it, 0, it.size) } }
                    if (bitmap != null) Image(bitmap.asImageBitmap(), "登录二维码", Modifier.size(200.dp).align(Alignment.CenterHorizontally).background(Paper.Pure))
                    else if (state.qrLoading) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                    Text(state.qrHint, color = Paper.Secondary, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(shape = RoundedCornerShape(12.dp), onClick = onLogin, modifier = Modifier.fillMaxWidth()) { Text("刷新二维码") }
                    TextButton(onClick = { onResetPhone(); onSwitchMode(LoginMode.PHONE) }, modifier = Modifier.fillMaxWidth()) { Text("改用手机验证") }
                }
                state.message?.let { Text(it, color = Paper.Secondary, style = MaterialTheme.typography.bodySmall) }
            }
        }
        if (state.signedIn && !state.syncEnabled) {
            val cloudRows = listOf(
                Triple("云端收藏", state.cloudCacheFavorites, onDetail),
                Triple("云端观看历史", state.cloudCacheHistory.map { it.series }, onResume),
                Triple("云端预约", state.cloudCacheReservations.map { it.series }, onDetail),
            )
            cloudRows.forEach { (title, series, open) ->
                if (series.isNotEmpty()) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = Paper.Primary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(series, key = { it.id }) { item -> PosterCard(item, { open(item) }, width = 124.dp) }
                    }
                }
            }
        }
    }
}
