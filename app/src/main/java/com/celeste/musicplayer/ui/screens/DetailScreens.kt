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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celeste.musicplayer.model.AlbumGroup
import com.celeste.musicplayer.model.ArtistGroup
import com.celeste.musicplayer.model.TrackItem
import com.celeste.musicplayer.model.UiProfile
import com.celeste.musicplayer.model.formatDurationMs
import com.celeste.musicplayer.ui.components.AlbumCoverArt
import com.celeste.musicplayer.ui.components.toComposeShape
import com.celeste.musicplayer.ui.theme.LocalSymfoniumPalette

/**
 * Full-width single-column Album Detail screen with multi-disc separators matching Windows CelesteMusicPlayer.
 */
@Composable
fun AlbumDetailScreen(
    album: AlbumGroup,
    currentTrackId: String?,
    onBack: () -> Unit,
    onPlayTracks: (List<TrackItem>, Int) -> Unit,
    onAppendToQueue: (TrackItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onEditTags: (List<TrackItem>) -> Unit,
    contentBottomPadding: Dp,
) {
    val palette = LocalSymfoniumPalette.current
    val tracksByDisc = album.tracks.groupBy { it.discNumber.coerceAtLeast(1) }.toSortedMap()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = contentBottomPadding + 24.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        tint = palette.onBg,
                    )
                }
                IconButton(onClick = { onEditTags(album.tracks) }) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "批量编辑专辑标签",
                        tint = palette.onBg,
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlbumCoverArt(
                    artUri = album.albumArtUri,
                    contentDescription = album.name,
                    modifier = Modifier.size(124.dp),
                    shape = RoundedCornerShape(18.dp),
                    iconSize = 42.dp,
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = album.name,
                        color = palette.onBg,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = album.artist,
                        color = palette.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = album.metaSummary,
                        color = palette.muted,
                        fontSize = 12.sp,
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { onPlayTracks(album.tracks, 0) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("顺序播放")
                }
                OutlinedButton(
                    onClick = { onPlayTracks(album.tracks.shuffled(), 0) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("随机播放")
                }
            }
        }

        tracksByDisc.forEach { (discNum, discTracks) ->
            if (tracksByDisc.size > 1) {
                item(key = "disc_$discNum") {
                    Text(
                        text = "Disc $discNum",
                        color = palette.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }

            itemsIndexed(discTracks, key = { _, t -> t.id }) { _, track ->
                val globalIdx = album.tracks.indexOf(track).coerceAtLeast(0)
                val active = track.id == currentTrackId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayTracks(album.tracks, globalIdx) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (track.trackNumber > 0) track.trackNumber.toString().padStart(2, '0') else "--",
                        color = if (active) palette.accent else palette.muted,
                        fontSize = 13.sp,
                        modifier = Modifier.width(28.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = if (active) palette.accent else palette.onBg,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = listOfNotNull(
                                track.artist.takeIf { it != album.artist },
                                track.compactQuality.takeIf { it.isNotEmpty() },
                                if (track.isCueSplit) "CUE 分轨" else null,
                            ).joinToString(" · ").ifBlank { formatDurationMs(track.durationMs) },
                            color = palette.muted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = formatDurationMs(track.durationMs),
                        color = palette.muted,
                        fontSize = 12.sp,
                    )
                    IconButton(onClick = { onAppendToQueue(track) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = "加入队列",
                            tint = palette.muted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = { onToggleFavorite(track.id) }) {
                        Icon(
                            imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "收藏",
                            tint = if (track.isFavorite) palette.accent else palette.muted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Artist Detail screen with customizable avatar shape, album strip, and full artist track list.
 */
@Composable
fun ArtistDetailScreen(
    artist: ArtistGroup,
    profile: UiProfile,
    currentTrackId: String?,
    onBack: () -> Unit,
    onOpenAlbum: (AlbumGroup) -> Unit,
    onPlayTracks: (List<TrackItem>, Int) -> Unit,
    onToggleFavorite: (String) -> Unit,
    contentBottomPadding: Dp,
) {
    val palette = LocalSymfoniumPalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = contentBottomPadding + 24.dp),
    ) {
        item {
            IconButton(
                onClick = onBack,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = palette.onBg,
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AlbumCoverArt(
                    artUri = artist.albumArtUri,
                    contentDescription = artist.name,
                    modifier = Modifier.size(110.dp),
                    shape = profile.artistAvatarShape.toComposeShape(),
                    iconSize = 40.dp,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = artist.name,
                    color = palette.onBg,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${artist.albumCount} 张专辑 · ${artist.tracks.size} 首曲目",
                    color = palette.muted,
                    fontSize = 13.sp,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { onPlayTracks(artist.tracks, 0) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("播放全部曲目")
                }
            }
        }

        if (artist.albums.isNotEmpty()) {
            item {
                Text(
                    text = "专辑 (${artist.albums.size})",
                    color = palette.onBg,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(artist.albums, key = { it.id }) { album ->
                        Column(
                            modifier = Modifier
                                .width(136.dp)
                                .clickable { onOpenAlbum(album) },
                        ) {
                            AlbumCoverArt(
                                artUri = album.albumArtUri,
                                contentDescription = album.name,
                                modifier = Modifier.size(136.dp),
                                shape = RoundedCornerShape(14.dp),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = album.name,
                                color = palette.onBg,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (album.year > 0) "${album.year} · ${album.tracks.size} 首" else "${album.tracks.size} 首",
                                color = palette.muted,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "全部曲目 (${artist.tracks.size})",
                color = palette.onBg,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }

        itemsIndexed(artist.tracks, key = { _, t -> t.id }) { idx, track ->
            val active = track.id == currentTrackId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPlayTracks(artist.tracks, idx) }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlbumCoverArt(
                    artUri = track.albumArtUri,
                    contentDescription = track.title,
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(10.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = if (active) palette.accent else palette.onBg,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${track.album} · ${formatDurationMs(track.durationMs)}",
                        color = palette.muted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = { onToggleFavorite(track.id) }) {
                    Icon(
                        imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "收藏",
                        tint = if (track.isFavorite) palette.accent else palette.muted,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}
