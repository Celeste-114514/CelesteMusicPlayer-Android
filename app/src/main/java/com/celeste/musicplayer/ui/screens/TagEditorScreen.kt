package com.celeste.musicplayer.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.celeste.musicplayer.ui.theme.LocalSymfoniumPalette
import java.io.File

/**
 * Mp3tag-style batch & single Tag Workbench ported from CelesteMusicPlayer Windows (`tag_editor_page.dart`).
 * Supports bulk metadata updates, filename-to-tag extraction, regex title replace, and snapshot undo.
 */
@Composable
fun TagEditorScreen(
    targetTracks: List<TrackItem>,
    canUndo: Boolean,
    onBack: () -> Unit,
    onSaveChanges: (List<TrackItem>, String) -> Unit,
    onUndo: () -> Unit,
    contentBottomPadding: Dp,
) {
    val palette = LocalSymfoniumPalette.current
    val isSingle = targetTracks.size == 1

    var title by remember(targetTracks) { mutableStateOf(if (isSingle) targetTracks.first().title else "") }
    var artist by remember(targetTracks) {
        mutableStateOf(
            targetTracks.map { it.artist }.distinct().singleOrNull().orEmpty()
        )
    }
    var album by remember(targetTracks) {
        mutableStateOf(
            targetTracks.map { it.album }.distinct().singleOrNull().orEmpty()
        )
    }
    var albumArtist by remember(targetTracks) {
        mutableStateOf(
            targetTracks.map { it.albumArtist }.distinct().singleOrNull().orEmpty()
        )
    }
    var genre by remember(targetTracks) {
        mutableStateOf(
            targetTracks.map { it.genre }.distinct().singleOrNull().orEmpty()
        )
    }
    var yearText by remember(targetTracks) {
        mutableStateOf(
            targetTracks.map { it.year }.distinct().singleOrNull()?.takeIf { it > 0 }?.toString().orEmpty()
        )
    }
    var regexFind by remember { mutableStateOf("") }
    var regexReplace by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = contentBottomPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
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
                            text = "标签编辑工作台",
                            color = palette.onBg,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "已选中 ${targetTracks.size} 首曲目 · 留空字段在批量编辑时保持原值",
                            color = palette.muted,
                            fontSize = 12.sp,
                        )
                    }
                }
                if (canUndo) {
                    IconButton(onClick = onUndo) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "撤销上次标签修改",
                            tint = palette.accent,
                        )
                    }
                }
            }
        }

        // Metadata Form Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                color = palette.rail,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (isSingle) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("曲目标题") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    OutlinedTextField(
                        value = artist,
                        onValueChange = { artist = it },
                        label = { Text("艺术家") },
                        placeholder = { Text(if (isSingle) "" else "<保持多值不变>") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = album,
                        onValueChange = { album = it },
                        label = { Text("专辑") },
                        placeholder = { Text(if (isSingle) "" else "<保持多值不变>") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = albumArtist,
                        onValueChange = { albumArtist = it },
                        label = { Text("专辑艺术家（用于规范专辑与艺术家聚合）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = genre,
                            onValueChange = { genre = it },
                            label = { Text("流派") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = yearText,
                            onValueChange = { yearText = it.filter(Char::isDigit).take(4) },
                            label = { Text("年份") },
                            singleLine = true,
                            modifier = Modifier.width(104.dp),
                        )
                    }

                    Button(
                        onClick = {
                            val parsedYear = yearText.toIntOrNull()
                            val edited = targetTracks.map { t ->
                                t.copy(
                                    title = if (isSingle && title.isNotBlank()) title.trim() else t.title,
                                    artist = artist.trim().ifBlank { t.artist },
                                    album = album.trim().ifBlank { t.album },
                                    albumArtist = albumArtist.trim().ifBlank { t.albumArtist },
                                    genre = genre.trim().ifBlank { t.genre },
                                    year = parsedYear ?: t.year,
                                )
                            }
                            onSaveChanges(edited, "编辑 ${edited.size} 首曲目元数据")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("保存元数据更改")
                    }
                }
            }
        }

        // Batch Tools: Filename -> Tag & Regex Title Replace
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                color = palette.rail,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "批量工具（文件名提取 / 正则替换）",
                        color = palette.onBg,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )

                    OutlinedButton(
                        onClick = {
                            val extracted = targetTracks.map { t ->
                                val stem = File(t.filePath).nameWithoutExtension.ifBlank { t.title }
                                val parts = stem.split(" - ", limit = 2)
                                if (parts.size == 2) {
                                    t.copy(artist = parts[0].trim(), title = parts[1].trim())
                                } else {
                                    t.copy(title = stem)
                                }
                            }
                            onSaveChanges(extracted, "文件名「歌手 - 歌名」自动提取")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("从文件名「歌手 - 歌名」自动填充标签")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = regexFind,
                            onValueChange = { regexFind = it },
                            label = { Text("正则查找标题") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = regexReplace,
                            onValueChange = { regexReplace = it },
                            label = { Text("替换为") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    OutlinedButton(
                        enabled = regexFind.isNotBlank(),
                        onClick = {
                            runCatching {
                                val rx = Regex(regexFind)
                                val replaced = targetTracks.map { t ->
                                    t.copy(title = rx.replace(t.title, regexReplace).trim())
                                }
                                onSaveChanges(replaced, "正则替换标题")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("执行批量正则替换")
                    }
                }
            }
        }

        // Selected Track Preview List
        item {
            Text(
                text = "待处理曲目列表 (${targetTracks.size})",
                color = palette.onBg,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        items(targetTracks, key = { it.id }) { track ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = palette.onBg,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${track.artist} · ${track.album}",
                        color = palette.muted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
