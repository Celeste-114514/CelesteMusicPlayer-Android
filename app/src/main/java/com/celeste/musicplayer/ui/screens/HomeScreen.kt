package com.celeste.musicplayer.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celeste.musicplayer.model.AlbumGroup
import com.celeste.musicplayer.model.ArtistGroup
import com.celeste.musicplayer.model.HomeSectionId
import com.celeste.musicplayer.model.HomeShortcutId
import com.celeste.musicplayer.model.LibraryHubCategory
import com.celeste.musicplayer.model.TrackItem
import com.celeste.musicplayer.model.UiProfile
import com.celeste.musicplayer.model.formatDurationMs
import com.celeste.musicplayer.ui.components.AlbumCoverArt
import com.celeste.musicplayer.ui.components.toComposeShape
import com.celeste.musicplayer.ui.theme.LocalSymfoniumPalette

/**
 * Adaptive Home screen:
 * - Portrait (< 700dp): Symfonium high-density mixed layout (52dp compact top bar + 72dp single-row continue card +
 *   4-col compact stat strip + horizontal shortcut strip + 3-col compact album grid + horizontal 2-row track carousel)
 * - Landscape / Tablet (>= 700dp): Desktop-faithful hero banner + spacious 4-col stats + horizontal album strips
 */
@Composable
fun HomeScreen(
    currentTrack: TrackItem?,
    isPlaying: Boolean,
    tracks: List<TrackItem>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    folderCount: Int,
    networkSourceCount: Int,
    profile: UiProfile,
    isScanning: Boolean,
    hasAudioPermission: Boolean,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onTogglePlay: () -> Unit,
    onGenerateRandomQueue: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenCategory: (LibraryHubCategory) -> Unit,
    onOpenAlbum: (AlbumGroup) -> Unit,
    onOpenArtist: (ArtistGroup) -> Unit,
    onOpenNetworkSources: () -> Unit,
    onPlayTracks: (List<TrackItem>, Int) -> Unit,
    contentBottomPadding: Dp,
    isWideScreen: Boolean = false,
    onOpenSearch: () -> Unit = {},
    onOpenDsp: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenPlaylists: () -> Unit = {},
) {
    val palette = LocalSymfoniumPalette.current
    val heroTrack = currentTrack ?: tracks.firstOrNull()
    val cardRadius = profile.cardCornerRadiusDp.coerceIn(6, 24).dp

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = if (isWideScreen) 14.dp else 8.dp,
            bottom = contentBottomPadding + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(if (isWideScreen) 20.dp else 14.dp),
    ) {
        // Portrait Compact Top Bar (52dp)
        if (!isWideScreen) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "Celeste",
                            color = palette.onBg,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${tracks.size} 首曲目 · ${albums.size} 张专辑",
                            color = palette.muted,
                            fontSize = 11.sp,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onOpenSearch, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Search, contentDescription = "搜索", tint = palette.onBg, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onRescan, enabled = !isScanning, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "扫描", tint = palette.muted, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Settings, contentDescription = "设置", tint = palette.muted, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        if (!hasAudioPermission) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(cardRadius),
                    color = palette.rail,
                    border = BorderStroke(1.dp, palette.border),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "授权读取本地音频曲库",
                            color = palette.onBg,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "允许访问设备音频文件后，将自动扫描 FLAC / WAV / ALAC / DSD 与同目录 .cue 分轨和 .lrc 歌词。",
                            color = palette.muted,
                            fontSize = 12.sp,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onRequestPermission,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text("授予权限并扫描", fontSize = 12.sp)
                            }
                            FilledTonalButton(
                                onClick = onOpenNetworkSources,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Rounded.Cloud, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("网络源 ($networkSourceCount)", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Continue Playing Block: Compact 72dp single-row on Portrait, Spacious Desktop Hero on WideScreen
        item {
            if (!isWideScreen) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable(enabled = heroTrack != null) { onOpenNowPlaying() },
                    shape = RoundedCornerShape(cardRadius),
                    color = palette.rail,
                    border = BorderStroke(1.dp, palette.border),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AlbumCoverArt(
                            artUri = heroTrack?.albumArtUri.orEmpty(),
                            contentDescription = heroTrack?.title,
                            modifier = Modifier.size(52.dp),
                            shape = RoundedCornerShape((cardRadius - 2.dp).coerceAtLeast(6.dp)),
                            iconSize = 22.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = heroTrack?.title ?: "准备就绪 · 点击扫描曲库",
                                color = palette.onBg,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = heroTrack?.let {
                                    listOfNotNull(it.artist, it.compactQuality.takeIf { q -> q.isNotBlank() }).joinToString(" · ")
                                } ?: "支持本地高解析音频与多协议网络源",
                                color = palette.muted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            onClick = {
                                if (currentTrack != null) onTogglePlay()
                                else if (tracks.isNotEmpty()) onPlayTracks(tracks, 0)
                            },
                            enabled = tracks.isNotEmpty() || currentTrack != null,
                            shape = CircleShape,
                            color = palette.accent,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "暂停" else "播放",
                                tint = palette.bg,
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                        IconButton(
                            onClick = onGenerateRandomQueue,
                            enabled = tracks.isNotEmpty(),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "随机队列",
                                tint = palette.onBg,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    AlbumCoverArt(
                        artUri = heroTrack?.albumArtUri.orEmpty(),
                        contentDescription = heroTrack?.title,
                        modifier = Modifier
                            .size(116.dp)
                            .clickable(enabled = heroTrack != null) { onOpenNowPlaying() },
                        shape = RoundedCornerShape(cardRadius + 4.dp),
                        iconSize = 36.dp,
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = heroTrack?.title ?: "CelesteMusic",
                                color = palette.onBg,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = onRescan, enabled = !isScanning) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "扫描曲库",
                                    tint = palette.muted,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Text(
                            text = if (heroTrack != null) {
                                "${heroTrack.artist} · ${heroTrack.album}"
                            } else {
                                "点击扫描或添加网络曲库开始播放"
                            },
                            color = palette.muted,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (currentTrack != null) onTogglePlay()
                                    else if (tracks.isNotEmpty()) onPlayTracks(tracks, 0)
                                },
                                enabled = tracks.isNotEmpty() || currentTrack != null,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isPlaying) "暂停播放" else "继续播放", fontSize = 13.sp)
                            }
                            FilledTonalButton(
                                onClick = onGenerateRandomQueue,
                                enabled = tracks.isNotEmpty(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("随机队列", fontSize = 13.sp)
                            }
                        }
                        heroTrack?.audioSpecLine?.takeIf { it.isNotBlank() }?.let { spec ->
                            Text(
                                text = spec,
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

        // Symfonium Horizontal Shortcut Strip (Portrait Priority)
        if (!isWideScreen && profile.homeShortcuts.isNotEmpty()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(profile.homeShortcuts, key = { it.name }) { shortcut ->
                        val icon = shortcutIcon(shortcut)
                        Surface(
                            modifier = Modifier.clickable {
                                when (shortcut) {
                                    HomeShortcutId.FAVORITES -> onOpenCategory(LibraryHubCategory.FAVORITES)
                                    HomeShortcutId.RANDOM_QUEUE -> onGenerateRandomQueue()
                                    HomeShortcutId.RECENT_PLAYED -> onOpenCategory(LibraryHubCategory.RECENTLY_PLAYED)
                                    HomeShortcutId.MOST_PLAYED -> onOpenCategory(LibraryHubCategory.MOST_PLAYED)
                                    HomeShortcutId.HIRES -> onOpenCategory(LibraryHubCategory.HIRES_TIERS)
                                    HomeShortcutId.PLAYLISTS -> onOpenPlaylists()
                                    HomeShortcutId.DSP -> onOpenDsp()
                                    HomeShortcutId.SEARCH -> onOpenSearch()
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = palette.rail,
                            border = BorderStroke(1.dp, palette.border),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = shortcut.displayName,
                                    color = palette.onBg,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4-Column Library Stat Cards (Compact strip on portrait, spacious cards on landscape)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isWideScreen) 10.dp else 8.dp),
            ) {
                StatTile(
                    label = "艺术家",
                    count = artists.size,
                    icon = Icons.Rounded.Person,
                    radius = cardRadius,
                    compact = !isWideScreen,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenCategory(LibraryHubCategory.ALL_ARTISTS) },
                )
                StatTile(
                    label = "专辑",
                    count = albums.size,
                    icon = Icons.Rounded.Album,
                    radius = cardRadius,
                    compact = !isWideScreen,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenCategory(LibraryHubCategory.ALBUMS) },
                )
                StatTile(
                    label = "曲目",
                    count = tracks.size,
                    icon = Icons.Rounded.MusicNote,
                    radius = cardRadius,
                    compact = !isWideScreen,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenCategory(LibraryHubCategory.TRACKS) },
                )
                StatTile(
                    label = "文件夹",
                    count = folderCount,
                    icon = Icons.Rounded.Folder,
                    radius = cardRadius,
                    compact = !isWideScreen,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenCategory(LibraryHubCategory.FILES) },
                )
            }
        }

        // Layer-4 Configurable Home Sections (High-density 3-col Grid & 2-Row Carousel on Portrait)
        profile.homeSections.forEachIndexed { secIdx, section ->
            when (section) {
                HomeSectionId.RECENT_ALBUMS,
                HomeSectionId.REDISCOVER_ALBUMS,
                HomeSectionId.LAST_PLAYED_ALBUMS,
                HomeSectionId.RANDOM_ALBUMS,
                HomeSectionId.CONTINUE_ALBUMS -> {
                    val list = when (section) {
                        HomeSectionId.RECENT_ALBUMS -> albums.sortedByDescending { it.tracks.maxOfOrNull { t -> t.dateAddedSec } ?: 0L }
                        HomeSectionId.REDISCOVER_ALBUMS -> albums.reversed()
                        HomeSectionId.LAST_PLAYED_ALBUMS, HomeSectionId.CONTINUE_ALBUMS ->
                            albums.sortedByDescending { it.tracks.maxOfOrNull { t -> t.lastPlayedMs } ?: 0L }
                        else -> albums
                    }
                    if (list.isNotEmpty()) {
                        val useCompactGrid3 = !isWideScreen && secIdx == 0
                        item(key = section.name) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionHeaderRow(
                                    title = section.displayName,
                                    onMore = { onOpenCategory(LibraryHubCategory.ALBUMS) },
                                )
                                if (useCompactGrid3) {
                                    // Portrait 3-Column Dense Album Grid (6 albums visible above/near fold!)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        list.take(6).chunked(3).forEach { rowAlbums ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                rowAlbums.forEach { album ->
                                                    Column(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clickable { onOpenAlbum(album) },
                                                    ) {
                                                        AlbumCoverArt(
                                                            artUri = album.albumArtUri,
                                                            contentDescription = album.name,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .aspectRatio(1f),
                                                            shape = RoundedCornerShape(cardRadius),
                                                            iconSize = 26.dp,
                                                        )
                                                        Spacer(modifier = Modifier.height(5.dp))
                                                        Text(
                                                            text = album.name,
                                                            color = palette.onBg,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        Text(
                                                            text = album.artist,
                                                            color = palette.muted,
                                                            fontSize = 10.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                                repeat(3 - rowAlbums.size) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    val cardSize = if (isWideScreen) 136.dp else 108.dp
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(if (isWideScreen) 12.dp else 10.dp),
                                    ) {
                                        items(list.take(12), key = { "${section.name}_${it.id}" }) { album ->
                                            Column(
                                                modifier = Modifier
                                                    .width(cardSize)
                                                    .clickable { onOpenAlbum(album) },
                                            ) {
                                                AlbumCoverArt(
                                                    artUri = album.albumArtUri,
                                                    contentDescription = album.name,
                                                    modifier = Modifier.size(cardSize),
                                                    shape = RoundedCornerShape(cardRadius),
                                                    iconSize = 28.dp,
                                                )
                                                Spacer(modifier = Modifier.height(5.dp))
                                                Text(
                                                    text = album.name,
                                                    color = palette.onBg,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = album.artist,
                                                    color = palette.muted,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HomeSectionId.RANDOM_ARTISTS -> {
                    if (artists.isNotEmpty()) {
                        item(key = section.name) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionHeaderRow(
                                    title = section.displayName,
                                    onMore = { onOpenCategory(LibraryHubCategory.ALL_ARTISTS) },
                                )
                                val avatarSize = if (isWideScreen) 88.dp else 72.dp
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(artists.take(12), key = { it.name }) { artist ->
                                        Column(
                                            modifier = Modifier
                                                .width(avatarSize + 6.dp)
                                                .clickable { onOpenArtist(artist) },
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            AlbumCoverArt(
                                                artUri = artist.albumArtUri,
                                                contentDescription = artist.name,
                                                modifier = Modifier.size(avatarSize),
                                                shape = profile.artistAvatarShape.toComposeShape(),
                                                iconSize = 24.dp,
                                            )
                                            Spacer(modifier = Modifier.height(5.dp))
                                            Text(
                                                text = artist.name,
                                                color = palette.onBg,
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
                }

                HomeSectionId.MOST_PLAYED_TRACKS -> {
                    val topTracks = tracks.sortedByDescending { it.playCount }.take(8)
                    if (topTracks.isNotEmpty()) {
                        item(key = section.name) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionHeaderRow(
                                    title = section.displayName,
                                    onMore = { onOpenCategory(LibraryHubCategory.MOST_PLAYED) },
                                )
                                if (!isWideScreen) {
                                    // Symfonium Portrait Horizontal Double-Row Compact Track Carousel
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        items(topTracks.chunked(2)) { pair ->
                                            Column(
                                                modifier = Modifier.width(264.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                pair.forEach { track ->
                                                    val idx = topTracks.indexOf(track).coerceAtLeast(0)
                                                    Surface(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable { onPlayTracks(topTracks, idx) },
                                                        shape = RoundedCornerShape((cardRadius - 2.dp).coerceAtLeast(8.dp)),
                                                        color = palette.rail,
                                                        border = BorderStroke(1.dp, palette.border),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        ) {
                                                            AlbumCoverArt(
                                                                artUri = track.albumArtUri,
                                                                contentDescription = track.title,
                                                                modifier = Modifier.size(38.dp),
                                                                shape = RoundedCornerShape(7.dp),
                                                                iconSize = 16.dp,
                                                            )
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = track.title,
                                                                    color = palette.onBg,
                                                                    fontSize = 13.sp,
                                                                    fontWeight = FontWeight.Medium,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                )
                                                                Text(
                                                                    text = "${track.artist} · ${track.playCount} 次",
                                                                    color = palette.muted,
                                                                    fontSize = 11.sp,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                )
                                                            }
                                                            Text(
                                                                text = formatDurationMs(track.durationMs),
                                                                color = palette.muted,
                                                                fontSize = 10.sp,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        shape = RoundedCornerShape(cardRadius),
                                        color = palette.rail,
                                        border = BorderStroke(1.dp, palette.border),
                                    ) {
                                        Column {
                                            topTracks.take(6).forEachIndexed { idx, track ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { onPlayTracks(topTracks, idx) }
                                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    AlbumCoverArt(
                                                        artUri = track.albumArtUri,
                                                        contentDescription = track.title,
                                                        modifier = Modifier.size(40.dp),
                                                        shape = RoundedCornerShape(8.dp),
                                                        iconSize = 18.dp,
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = track.title,
                                                            color = palette.onBg,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        Text(
                                                            text = "${track.artist} · ${track.playCount} 次播放",
                                                            color = palette.muted,
                                                            fontSize = 11.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                    Text(
                                                        text = formatDurationMs(track.durationMs),
                                                        color = palette.muted,
                                                        fontSize = 11.sp,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun shortcutIcon(id: HomeShortcutId): ImageVector = when (id) {
    HomeShortcutId.FAVORITES -> Icons.Rounded.Favorite
    HomeShortcutId.RANDOM_QUEUE -> Icons.Rounded.Shuffle
    HomeShortcutId.RECENT_PLAYED -> Icons.Rounded.History
    HomeShortcutId.MOST_PLAYED -> Icons.Rounded.TrendingUp
    HomeShortcutId.HIRES -> Icons.Rounded.HighQuality
    HomeShortcutId.PLAYLISTS -> Icons.AutoMirrored.Rounded.QueueMusic
    HomeShortcutId.DSP -> Icons.Rounded.Equalizer
    HomeShortcutId.SEARCH -> Icons.Rounded.Search
}

@Composable
private fun StatTile(
    label: String,
    count: Int,
    icon: ImageVector,
    radius: Dp,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalSymfoniumPalette.current
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(radius),
        color = palette.rail,
        border = BorderStroke(1.dp, palette.border),
    ) {
        Column(
            modifier = Modifier.padding(
                vertical = if (compact) 8.dp else 12.dp,
                horizontal = 4.dp,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(if (compact) 15.dp else 18.dp),
            )
            Text(
                text = count.toString(),
                color = palette.onBg,
                fontSize = if (compact) 15.sp else 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                color = palette.muted,
                fontSize = if (compact) 10.sp else 11.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    onMore: () -> Unit,
) {
    val palette = LocalSymfoniumPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onMore)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = palette.onBg,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = "查看更多",
            tint = palette.accent,
            modifier = Modifier.size(19.dp),
        )
    }
}
