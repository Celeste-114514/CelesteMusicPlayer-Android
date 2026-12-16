package com.celeste.musicplayer.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celeste.musicplayer.model.NetworkProtocol
import com.celeste.musicplayer.model.NetworkSourceConfig
import com.celeste.musicplayer.ui.theme.LocalSymfoniumPalette

/**
 * Multi-protocol network library manager for WebDAV, Subsonic/Navidrome, and Jellyfin/Emby.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NetworkSourcesScreen(
    sources: List<NetworkSourceConfig>,
    isSyncing: Boolean,
    onBack: () -> Unit,
    onTestConnection: (NetworkSourceConfig, (Result<String>) -> Unit) -> Unit,
    onSaveAndSync: (NetworkSourceConfig) -> Unit,
    onDelete: (String) -> Unit,
    contentBottomPadding: Dp,
) {
    val palette = LocalSymfoniumPalette.current
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = contentBottomPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = palette.onBg,
                        )
                    }
                    Column {
                        Text(
                            text = "多协议网络曲库",
                            color = palette.onBg,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "WebDAV · Subsonic / Navidrome · Jellyfin",
                            color = palette.muted,
                            fontSize = 12.sp,
                        )
                    }
                }
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("添加源")
                }
            }
        }

        if (sources.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = palette.rail,
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cloud,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "尚未配置网络媒体源",
                            color = palette.onBg,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "添加你的 NAS WebDAV、Navidrome / Subsonic 或 Jellyfin 服务器，同步后即可在统一曲库中直接流式播放无损音乐。",
                            color = palette.muted,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }

        items(sources, key = { it.id }) { source ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                color = palette.rail,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = source.name,
                            color = palette.onBg,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${source.protocol.displayName} · ${source.trackCount} 首曲目",
                            color = palette.accent,
                            fontSize = 12.sp,
                        )
                        Text(
                            text = source.baseUrl,
                            color = palette.muted,
                            fontSize = 11.sp,
                        )
                    }
                    IconButton(
                        onClick = { onSaveAndSync(source) },
                        enabled = !isSyncing,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = "重新同步",
                            tint = palette.accent,
                        )
                    }
                    IconButton(onClick = { onDelete(source.id) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "删除来源",
                            tint = palette.muted,
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var protocol by remember { mutableStateOf(NetworkProtocol.WEBDAV) }
        var baseUrl by remember { mutableStateOf("https://") }
        var username by remember { mutableStateOf("") }
        var secret by remember { mutableStateOf("") }
        var rootPath by remember { mutableStateOf("/") }
        var testStatus by remember { mutableStateOf<String?>(null) }

        fun buildDraft(): NetworkSourceConfig = NetworkSourceConfig(
            id = "net_${System.currentTimeMillis()}",
            name = name.trim().ifBlank { protocol.displayName },
            protocol = protocol,
            baseUrl = baseUrl.trim(),
            username = username.trim(),
            passwordOrToken = secret,
            rootPath = rootPath.trim().ifBlank { "/" },
        )

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("添加网络曲库源") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NetworkProtocol.entries.forEach { proto ->
                            FilterChip(
                                selected = protocol == proto,
                                onClick = { protocol = proto },
                                label = { Text(proto.displayName, fontSize = 12.sp) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("名称") },
                        placeholder = { Text("例如：家庭 NAS 音乐") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("服务器地址") },
                        placeholder = { Text("https://nas.example.com:5006") },
                        singleLine = true,
                    )
                    if (protocol != NetworkProtocol.JELLYFIN) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("用户名") },
                            singleLine = true,
                        )
                    }
                    OutlinedTextField(
                        value = secret,
                        onValueChange = { secret = it },
                        label = { Text(if (protocol == NetworkProtocol.JELLYFIN) "API Key / Token" else "密码") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    if (protocol == NetworkProtocol.WEBDAV) {
                        OutlinedTextField(
                            value = rootPath,
                            onValueChange = { rootPath = it },
                            label = { Text("音乐根目录路径") },
                            singleLine = true,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            testStatus = "正在测试连通性..."
                            onTestConnection(buildDraft()) { res ->
                                testStatus = res.fold(
                                    onSuccess = { it },
                                    onFailure = { "连接失败：${it.message}" },
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("测试连接")
                    }
                    testStatus?.let {
                        Text(text = it, color = palette.accent, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveAndSync(buildDraft())
                        showAddDialog = false
                    },
                ) {
                    Text("保存并同步")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("取消")
                }
            },
        )
    }
}
