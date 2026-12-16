package com.celeste.musicplayer.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
 * Desktop-ported Global Grouped Search screen (`search_settings_pages.dart`).
 * Searches tracks, albums, and artists live with quick HiFi format chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    tracks: List<TrackItem>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    profile: UiProfile,
    onQueryChange: (String) -> Unit,
    onPlayTracks: (List<TrackItem>, Int) -> Unit,
    onOpenAlbum: (AlbumGroup) -> Unit,
    onOpenArtist: (ArtistGroup) -> Unit,
    contentBottomPadding: Dp,
) {
    val palette = LocalSymfoniumPalette.current
    val q = query.trim()

    val matchedTracks = remember(tracks, q) {
        if (q.isEmpty()) tracks.take(8)
        else tracks.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.album.contains(q, ignoreCase = true) ||
                it.genre.contains(q, ignoreCase = true) ||
                it.effectiveCodec.contains(q, ignoreCase = true)
        }
    }
    val matchedAlbums = remember(albums, q) {
        if (q.isEmpty()) albums.take(8)
        else albums.filter {
            it.name.contains(q, ignoreCase = true) || it.artist.contains(q, ignoreCase = true)
        }
    }
    val matchedArtists = remember(artists, q) {
        if (q.isEmpty()) artists.take(8)
        else artists.filter { it.name.contains(q, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 14.dp, bottom = contentBottomPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "全局搜索",
                    color = palette.onBg,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("搜索曲目、专辑、艺术家、流派或格式 (FLAC / DSD)...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "清空")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("FLAC", "ALAC", "WAV", "DSD", "MP3").forEach { chip ->
                        FilterChip(
                            selected = query.equals(chip, ignoreCase = true),
                            onClick = { onQueryChange(if (query.equals(chip, true)) "" else chip) },
                            label = { Text(chip, fontSize = 12.sp) },
                        )
                    }
                }
            }
        }

        if (matchedAlbums.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "专辑 (${matchedAlbums.size})",
                        color = palette.accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(matchedAlbums, key = { it.id }) { alb ->
                            Column(
                                modifier = Modifier
                                    .width(124.dp)
                                    .clickable { onOpenAlbum(alb) },
                            ) {
                                AlbumCoverArt(
                                    artUri = alb.albumArtUri,
                                    contentDescription = alb.name,
                                    modifier = Modifier.size(124.dp),
                                    shape = RoundedCornerShape(profile.cardCornerRadiusDp.dp),
                                    iconSize = 28.dp,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    alb.name,
                                    color = palette.onBg,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    alb.artist,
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
        }

        if (matchedArtists.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "艺术家 (${matchedArtists.size})",
                        color = palette.accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(matchedArtists, key = { it.name }) { artist ->
                            Column(
                                modifier = Modifier
                                    .width(88.dp)
                                    .clickable { onOpenArtist(artist) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                AlbumCoverArt(
                                    artUri = artist.albumArtUri,
                                    contentDescription = artist.name,
                                    modifier = Modifier.size(76.dp),
                                    shape = profile.artistAvatarShape.toComposeShape(),
                                    iconSize = 22.dp,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    artist.name,
                                    color = palette.onBg,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "曲目 (${matchedTracks.size})",
                color = palette.accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        itemsIndexed(matchedTracks.take(40), key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable { onPlayTracks(matchedTracks, idx) },
                shape = RoundedCornerShape(profile.cardCornerRadiusDp.dp),
                color = palette.rail,
                border = BorderStroke(1.dp, palette.border),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AlbumCoverArt(
                        artUri = track.albumArtUri,
                        contentDescription = track.title,
                        modifier = Modifier.size(44.dp),
                        shape = RoundedCornerShape(8.dp),
                        iconSize = 18.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            track.title,
                            color = palette.onBg,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${track.artist} · ${track.album}",
                            color = palette.muted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(formatDurationMs(track.durationMs), color = palette.muted, fontSize = 11.sp)
                }
            }
        }
    }
}
