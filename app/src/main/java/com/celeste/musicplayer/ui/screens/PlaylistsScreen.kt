package com.celeste.musicplayer.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celeste.musicplayer.model.TrackItem
import com.celeste.musicplayer.model.UserPlaylist
import com.celeste.musicplayer.ui.components.AlbumCoverArt
import com.celeste.musicplayer.ui.theme.LocalSymfoniumPalette

@Composable
fun PlaylistsScreen(
    playlists: List<UserPlaylist>,
    allTracks: List<TrackItem>,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onToggleTrackInPlaylist: (String, String) -> Unit,
    onPlayTracks: (List<TrackItem>, Int) -> Unit,
    contentBottomPadding: Dp,
) {
    val palette = LocalSymfoniumPalette.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var editingPlaylistId by remember { mutableStateOf<String?>(null) }

    val trackById = remember(allTracks) { allTracks.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 16.dp, bottom = contentBottomPadding + 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "播放列表",
                        color = palette.onBg,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${playlists.size} 个本地歌单",
                        color = palette.muted,
                        fontSize = 13.sp,
                    )
                }

                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("新建歌单")
                }
            }
        }

        if (playlists.isEmpty()) {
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
                        Text(
                            text = "尚未创建播放列表",
                            color = palette.onBg,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "点击右上角「新建歌单」整理你的本地无损收藏。",
                            color = palette.muted,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }

        items(playlists, key = { it.id }) { playlist ->
            val itemsInPlaylist = playlist.trackIds.mapNotNull { trackById[it] }
            val coverUri = itemsInPlaylist.firstOrNull()?.albumArtUri.orEmpty()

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
                        .clickable {
                            if (itemsInPlaylist.isNotEmpty()) {
                                onPlayTracks(itemsInPlaylist, 0)
                            }
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AlbumCoverArt(
                        artUri = coverUri,
                        contentDescription = playlist.name,
                        modifier = Modifier.size(56.dp),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playlist.name,
                            color = palette.onBg,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${itemsInPlaylist.size} 首曲目",
                            color = palette.muted,
                            fontSize = 12.sp,
                        )
                    }
                    if (itemsInPlaylist.isNotEmpty()) {
                        IconButton(onClick = { onPlayTracks(itemsInPlaylist, 0) }) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "播放歌单",
                                tint = palette.accent,
                            )
                        }
                    }
                    IconButton(onClick = { editingPlaylistId = playlist.id }) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "管理曲目",
                            tint = palette.onBg,
                        )
                    }
                    IconButton(onClick = { onDeletePlaylist(playlist.id) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "删除歌单",
                            tint = palette.muted,
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("新建本地歌单") },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text("例如：深夜古典 / 车载无损") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreatePlaylist(newPlaylistName)
                        newPlaylistName = ""
                        showCreateDialog = false
                    },
                ) {
                    Text("创建")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("取消")
                }
            },
        )
    }

    val editingPlaylist = playlists.firstOrNull { it.id == editingPlaylistId }
    if (editingPlaylist != null) {
        AlertDialog(
            onDismissRequest = { editingPlaylistId = null },
            title = { Text("管理「${editingPlaylist.name}」曲目") },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(allTracks, key = { it.id }) { track ->
                        val selected = track.id in editingPlaylist.trackIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleTrackInPlaylist(editingPlaylist.id, track.id) }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = track.artist,
                                    fontSize = 12.sp,
                                    color = palette.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "已加入",
                                    tint = palette.accent,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingPlaylistId = null }) {
                    Text("完成")
                }
            },
        )
    }
}
