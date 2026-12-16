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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celeste.musicplayer.model.AlbumGroup
import com.celeste.musicplayer.model.AlbumSortField
import com.celeste.musicplayer.model.ArtistGroup
import com.celeste.musicplayer.model.ArtistSortField
import com.celeste.musicplayer.model.BucketGroup
import com.celeste.musicplayer.model.FolderGroup
import com.celeste.musicplayer.model.GenreGroup
import com.celeste.musicplayer.model.GenreSortField
import com.celeste.musicplayer.model.LibraryHubCategory
import com.celeste.musicplayer.model.LibraryTileStyleChoice
import com.celeste.musicplayer.model.TrackItem
import com.celeste.musicplayer.model.TrackSortField
import com.celeste.musicplayer.model.UiProfile
import com.celeste.musicplayer.model.UserPlaylist
import com.celeste.musicplayer.model.buildArtistGroups
import com.celeste.musicplayer.model.buildGenericBuckets
import com.celeste.musicplayer.model.formatDurationMs
import com.celeste.musicplayer.ui.components.AlbumCoverArt
import com.celeste.musicplayer.ui.components.SymfoniumSortBar
import com.celeste.musicplayer.ui.components.toComposeShape
import com.celeste.musicplayer.ui.theme.LocalSymfoniumPalette

private data class HubTileSpec(
    val category: LibraryHubCategory,
    val label: String,
    val count: String,
    val icon: ImageVector,
)

/**
 * Adaptive Media Library Hub:
 * - Portrait (< 700dp): Compact header with quick CompactRow / Tile toggle, collapsible 3 groups
 *   fitting all 18 entries cleanly with minimal scroll, and configurable 2/3-col album grid on secondary pages.
 * - WideScreen (>= 700dp): Desktop 3-group card hub (核心曲库 / 精选与习惯 / HiFi 与维度).
 */
@Composable
fun LibraryScreen(
    tracks: List<TrackItem>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    genres: List<GenreGroup>,
    folders: List<FolderGroup>,
    playlists: List<UserPlaylist>,
    activeCategory: LibraryHubCategory?,
    currentTrackId: String?,
    profile: UiProfile,
    onSelectCategory: (LibraryHubCategory?) -> Unit,
    onTrackSortChange: (TrackSortField) -> Unit,
    onTrackSortToggleDir: () -> Unit,
    onAlbumSortChange: (AlbumSortField) -> Unit,
    onAlbumSortToggleDir: () -> Unit,
    onArtistSortChange: (ArtistSortField) -> Unit,
    onArtistSortToggleDir: () -> Unit,
    onGenreSortChange: (GenreSortField) -> Unit,
    onGenreSortToggleDir: () -> Unit,
    onOpenAlbum: (AlbumGroup) -> Unit,
    onOpenArtist: (ArtistGroup) -> Unit,
    onOpenPlaylists: () -> Unit,
    onEditTags: (List<TrackItem>) -> Unit,
    onAppendToQueue: (TrackItem) -> Unit,
    onPlayQueue: (List<TrackItem>, Int) -> Unit,
    onToggleFavorite: (String) -> Unit,
    contentBottomPadding: Dp,
    isWideScreen: Boolean = false,
    onToggleTileStyle: ((LibraryTileStyleChoice) -> Unit)? = null,
) {
    val palette = LocalSymfoniumPalette.current
    val cardRadius = profile.cardCornerRadiusDp.coerceIn(6, 24).dp
    var selectedBucket by remember(activeCategory) { mutableStateOf<BucketGroup?>(null) }
    val collapsedGroups = remember { mutableStateMapOf<String, Boolean>() }

    val albumArtists = remember(tracks) { buildArtistGroups(tracks, useAlbumArtist = true) }
    val favoriteTracks = remember(tracks) { tracks.filter { it.isFavorite } }
    val recentTracks = remember(tracks) { tracks.filter { it.lastPlayedMs > 0L }.sortedByDescending { it.lastPlayedMs } }
    val mostPlayedTracks = remember(tracks) { tracks.filter { it.playCount > 0 }.sortedByDescending { it.playCount } }
    val ratedTracks = remember(tracks) { tracks.filter { it.rating >= 4 }.sortedByDescending { it.rating } }
    val unplayedTracks = remember(tracks) { tracks.filter { it.playCount == 0 } }

    val hiResBuckets = remember(tracks) { buildGenericBuckets(tracks) { it.qualityTier } }
    val formatBuckets = remember(tracks) { buildGenericBuckets(tracks) { it.effectiveCodec.ifBlank { "未知格式" } } }
    val sampleRateBuckets = remember(tracks) { buildGenericBuckets(tracks) { it.formattedSampleRate.ifBlank { "未知采样率" } } }
    val yearBuckets = remember(tracks) { buildGenericBuckets(tracks) { if (it.year > 0) "${it.year} 年" else "未知年份" } }
    val decadeBuckets = remember(tracks) {
        buildGenericBuckets(tracks) { if (it.year > 0) "${(it.year / 10) * 10}s 年代" else "未知年代" }
    }
    val sourceBuckets = remember(tracks) { buildGenericBuckets(tracks) { it.sourceName.ifBlank { "本地设备" } } }

    // Drill-down: Bucket Detail
    selectedBucket?.let { bucket ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = contentBottomPadding + 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item {
                SecondaryHeader(
                    title = bucket.name,
                    subtitle = bucket.subtitle,
                    onBack = { selectedBucket = null },
                )
            }
            itemsIndexed(bucket.tracks, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                LibraryTrackRow(
                    track = track,
                    isCurrent = track.id == currentTrackId,
                    onPlay = { onPlayQueue(bucket.tracks, idx) },
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onAppendToQueue = { onAppendToQueue(track) },
                    onEditTag = { onEditTags(listOf(track)) },
                )
            }
        }
        return
    }

    // Secondary Category View
    if (activeCategory != null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = contentBottomPadding + 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                SecondaryHeader(
                    title = activeCategory.label,
                    subtitle = null,
                    onBack = { onSelectCategory(null) },
                )
            }

            when (activeCategory) {
                LibraryHubCategory.ALBUMS -> {
                    val cols = if (isWideScreen) 4 else profile.libraryPortraitCols.coerceIn(2, 3)
                    item {
                        SymfoniumSortBar(
                            countText = "${albums.size} 张专辑",
                            selectedLabel = profile.albumSortField.label,
                            ascending = profile.albumSortAscending,
                            options = AlbumSortField.entries.map { it to it.label },
                            selectedOption = profile.albumSortField,
                            onSelectOption = onAlbumSortChange,
                            onToggleDirection = onAlbumSortToggleDir,
                        )
                    }
                    items(albums.chunked(cols)) { rowAlbums ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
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
                                        iconSize = if (cols >= 3) 26.dp else 32.dp,
                                    )
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = album.name,
                                        color = palette.onBg,
                                        fontSize = if (cols >= 3) 12.sp else 13.sp,
                                        fontWeight = FontWeight.SemiBold,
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
                            repeat(cols - rowAlbums.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                LibraryHubCategory.ALBUM_ARTISTS, LibraryHubCategory.ALL_ARTISTS -> {
                    val targetArtists = if (activeCategory == LibraryHubCategory.ALBUM_ARTISTS) albumArtists else artists
                    item {
                        SymfoniumSortBar(
                            countText = "${targetArtists.size} 位艺术家",
                            selectedLabel = profile.artistSortField.label,
                            ascending = profile.artistSortAscending,
                            options = ArtistSortField.entries.map { it to it.label },
                            selectedOption = profile.artistSortField,
                            onSelectOption = onArtistSortChange,
                            onToggleDirection = onArtistSortToggleDir,
                        )
                    }
                    items(targetArtists, key = { it.name }) { artist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenArtist(artist) }
                                .padding(horizontal = 16.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AlbumCoverArt(
                                artUri = artist.albumArtUri,
                                contentDescription = artist.name,
                                modifier = Modifier.size(48.dp),
                                shape = profile.artistAvatarShape.toComposeShape(),
                                iconSize = 20.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(artist.name, color = palette.onBg, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    "${artist.albumCount} 张专辑 · ${artist.tracks.size} 首曲目",
                                    color = palette.muted,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }
                }

                LibraryHubCategory.TRACKS -> {
                    item {
                        SymfoniumSortBar(
                            countText = "${tracks.size} 首曲目",
                            selectedLabel = profile.trackSortField.label,
                            ascending = profile.trackSortAscending,
                            options = TrackSortField.entries.map { it to it.label },
                            selectedOption = profile.trackSortField,
                            onSelectOption = onTrackSortChange,
                            onToggleDirection = onTrackSortToggleDir,
                        )
                    }
                    itemsIndexed(tracks, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                        LibraryTrackRow(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            onPlay = { onPlayQueue(tracks, idx) },
                            onToggleFavorite = { onToggleFavorite(track.id) },
                            onAppendToQueue = { onAppendToQueue(track) },
                            onEditTag = { onEditTags(listOf(track)) },
                        )
                    }
                }

                LibraryHubCategory.FAVORITES,
                LibraryHubCategory.RECENTLY_PLAYED,
                LibraryHubCategory.MOST_PLAYED,
                LibraryHubCategory.HIGH_RATED,
                LibraryHubCategory.UNPLAYED -> {
                    val list = when (activeCategory) {
                        LibraryHubCategory.FAVORITES -> favoriteTracks
                        LibraryHubCategory.RECENTLY_PLAYED -> recentTracks
                        LibraryHubCategory.MOST_PLAYED -> mostPlayedTracks
                        LibraryHubCategory.HIGH_RATED -> ratedTracks
                        else -> unplayedTracks
                    }
                    itemsIndexed(list, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                        LibraryTrackRow(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            onPlay = { onPlayQueue(list, idx) },
                            onToggleFavorite = { onToggleFavorite(track.id) },
                            onAppendToQueue = { onAppendToQueue(track) },
                            onEditTag = { onEditTags(listOf(track)) },
                        )
                    }
                }

                LibraryHubCategory.GENRES -> {
                    item {
                        SymfoniumSortBar(
                            countText = "${genres.size} 种流派",
                            selectedLabel = profile.genreSortField.label,
                            ascending = profile.genreSortAscending,
                            options = GenreSortField.entries.map { it to it.label },
                            selectedOption = profile.genreSortField,
                            onSelectOption = onGenreSortChange,
                            onToggleDirection = onGenreSortToggleDir,
                        )
                    }
                    items(genres, key = { it.name }) { g ->
                        BucketListRow(
                            title = g.name,
                            subtitle = "${g.tracks.size} 首曲目",
                            artUri = g.albumArtUri,
                            radius = cardRadius,
                            onClick = {
                                selectedBucket = BucketGroup(g.name, g.name, "${g.tracks.size} 首曲目", g.albumArtUri, g.tracks)
                            },
                        )
                    }
                }

                LibraryHubCategory.FILES -> {
                    items(folders, key = { it.path }) { folder ->
                        BucketListRow(
                            title = folder.displayName,
                            subtitle = "${folder.tracks.size} 首 · ${folder.path}",
                            artUri = folder.tracks.firstOrNull()?.albumArtUri.orEmpty(),
                            radius = cardRadius,
                            onClick = {
                                selectedBucket = BucketGroup(
                                    folder.path,
                                    folder.displayName,
                                    folder.path,
                                    folder.tracks.firstOrNull()?.albumArtUri.orEmpty(),
                                    folder.tracks,
                                )
                            },
                        )
                    }
                }

                LibraryHubCategory.PLAYLISTS -> {
                    item {
                        TextButton(
                            onClick = onOpenPlaylists,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        ) {
                            Text("打开歌单管理工作台 →", color = palette.accent)
                        }
                    }
                }

                else -> {
                    val buckets = when (activeCategory) {
                        LibraryHubCategory.HIRES_TIERS -> hiResBuckets
                        LibraryHubCategory.FORMATS -> formatBuckets
                        LibraryHubCategory.SAMPLE_RATES -> sampleRateBuckets
                        LibraryHubCategory.YEARS -> yearBuckets
                        LibraryHubCategory.DECADES -> decadeBuckets
                        else -> sourceBuckets
                    }
                    items(buckets, key = { it.id }) { b ->
                        BucketListRow(
                            title = b.name,
                            subtitle = b.subtitle,
                            artUri = b.albumArtUri,
                            radius = cardRadius,
                            onClick = { selectedBucket = b },
                        )
                    }
                }
            }
        }
        return
    }

    val coreTiles = listOf(
        HubTileSpec(LibraryHubCategory.ALBUMS, "专辑", "${albums.size} 张", Icons.Rounded.Album),
        HubTileSpec(LibraryHubCategory.ALBUM_ARTISTS, "专辑艺术家", "${albumArtists.size} 位", Icons.Rounded.Person),
        HubTileSpec(LibraryHubCategory.ALL_ARTISTS, "所有艺术家", "${artists.size} 位", Icons.Rounded.People),
        HubTileSpec(LibraryHubCategory.TRACKS, "曲目", "${tracks.size} 首", Icons.Rounded.MusicNote),
        HubTileSpec(LibraryHubCategory.GENRES, "流派", "${genres.size} 类", Icons.Rounded.Category),
        HubTileSpec(LibraryHubCategory.PLAYLISTS, "播放列表", "${playlists.size} 个", Icons.AutoMirrored.Rounded.QueueMusic),
        HubTileSpec(LibraryHubCategory.FILES, "文件", "${folders.size} 个", Icons.Rounded.Folder),
    )

    val pickTiles = listOf(
        HubTileSpec(LibraryHubCategory.FAVORITES, "我喜欢的", "${favoriteTracks.size} 首", Icons.Rounded.Favorite),
        HubTileSpec(LibraryHubCategory.RECENTLY_PLAYED, "最近播放", "${recentTracks.size} 首", Icons.Rounded.History),
        HubTileSpec(LibraryHubCategory.MOST_PLAYED, "最多播放", "${mostPlayedTracks.size} 首", Icons.Rounded.TrendingUp),
        HubTileSpec(LibraryHubCategory.HIGH_RATED, "高分评分", "${ratedTracks.size} 首", Icons.Rounded.Star),
        HubTileSpec(LibraryHubCategory.UNPLAYED, "从未播放", "${unplayedTracks.size} 首", Icons.Rounded.Block),
    )

    val hifiTiles = listOf(
        HubTileSpec(LibraryHubCategory.HIRES_TIERS, "音质分级", "${hiResBuckets.size} 档", Icons.Rounded.HighQuality),
        HubTileSpec(LibraryHubCategory.FORMATS, "音频格式", "${formatBuckets.size} 种", Icons.Rounded.AudioFile),
        HubTileSpec(LibraryHubCategory.SAMPLE_RATES, "采样率", "${sampleRateBuckets.size} 档", Icons.Rounded.GraphicEq),
        HubTileSpec(LibraryHubCategory.YEARS, "发行年份", "${yearBuckets.size} 个", Icons.Rounded.CalendarMonth),
        HubTileSpec(LibraryHubCategory.DECADES, "年代", "${decadeBuckets.size} 个", Icons.Rounded.DateRange),
        HubTileSpec(LibraryHubCategory.SOURCES, "媒体来源", "${sourceBuckets.size} 个", Icons.Rounded.Cloud),
    )

    val useCompactRows = !isWideScreen && profile.libraryTileStyle == LibraryTileStyleChoice.COMPACT_ROW

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = if (isWideScreen) 14.dp else 8.dp, bottom = contentBottomPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(if (isWideScreen) 18.dp else 12.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                    Text(
                        text = "媒体库",
                        color = palette.onBg,
                        fontSize = if (isWideScreen) 22.sp else 19.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (!isWideScreen && onToggleTileStyle != null) {
                        IconButton(
                            onClick = {
                                val next = if (profile.libraryTileStyle == LibraryTileStyleChoice.COMPACT_ROW) {
                                    LibraryTileStyleChoice.TILE
                                } else {
                                    LibraryTileStyleChoice.COMPACT_ROW
                                }
                                onToggleTileStyle(next)
                            },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = if (useCompactRows) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                                contentDescription = "切换卡片密度",
                                tint = palette.muted,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.clickable(enabled = tracks.isNotEmpty()) { onEditTags(tracks.take(20)) },
                        shape = RoundedCornerShape(10.dp),
                        color = palette.tonal.copy(alpha = 0.55f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "标签编辑",
                                color = palette.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        item {
            HubGroupSection(
                title = "核心曲库",
                tiles = coreTiles,
                showCounts = profile.showItemCounts,
                radius = cardRadius,
                compactRowMode = useCompactRows,
                collapsed = collapsedGroups["core"] == true,
                onToggleCollapse = { collapsedGroups["core"] = !(collapsedGroups["core"] == true) },
                onSelect = { cat ->
                    if (cat == LibraryHubCategory.PLAYLISTS) onOpenPlaylists()
                    else onSelectCategory(cat)
                },
            )
        }

        item {
            HubGroupSection(
                title = "精选与习惯",
                tiles = pickTiles,
                showCounts = profile.showItemCounts,
                radius = cardRadius,
                compactRowMode = useCompactRows,
                collapsed = collapsedGroups["pick"] == true,
                onToggleCollapse = { collapsedGroups["pick"] = !(collapsedGroups["pick"] == true) },
                onSelect = onSelectCategory,
            )
        }

        item {
            HubGroupSection(
                title = "HiFi 与维度",
                tiles = hifiTiles,
                showCounts = profile.showItemCounts,
                radius = cardRadius,
                compactRowMode = useCompactRows,
                collapsed = collapsedGroups["hifi"] == true,
                onToggleCollapse = { collapsedGroups["hifi"] = !(collapsedGroups["hifi"] == true) },
                onSelect = onSelectCategory,
            )
        }
    }
}

@Composable
private fun HubGroupSection(
    title: String,
    tiles: List<HubTileSpec>,
    showCounts: Boolean,
    radius: Dp,
    compactRowMode: Boolean,
    collapsed: Boolean,
    onToggleCollapse: () -> Unit,
    onSelect: (LibraryHubCategory) -> Unit,
) {
    val palette = LocalSymfoniumPalette.current
    val columns = if (compactRowMode) 2 else 3

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleCollapse)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                color = palette.accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Icon(
                imageVector = if (collapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                contentDescription = if (collapsed) "展开" else "收起",
                tint = palette.muted,
                modifier = Modifier.size(18.dp),
            )
        }
        if (!collapsed) {
            tiles.chunked(columns).forEach { rowTiles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowTiles.forEach { tile ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelect(tile.category) },
                            shape = RoundedCornerShape(radius),
                            color = palette.rail,
                            border = BorderStroke(1.dp, palette.border),
                        ) {
                            if (compactRowMode) {
                                // Symfonium High-Density 2-Column Horizontal Entry Row (50dp height)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                ) {
                                    Icon(
                                        imageVector = tile.icon,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(19.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tile.label,
                                            color = palette.onBg,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (showCounts) {
                                            Text(
                                                text = tile.count,
                                                color = palette.muted,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.padding(vertical = 13.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = tile.icon,
                                        contentDescription = null,
                                        tint = palette.onBg,
                                        modifier = Modifier.size(21.dp),
                                    )
                                    Text(
                                        text = tile.label,
                                        color = palette.onBg,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (showCounts) {
                                        Text(
                                            text = tile.count,
                                            color = palette.muted,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    repeat(columns - rowTiles.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SecondaryHeader(
    title: String,
    subtitle: String?,
    onBack: () -> Unit,
) {
    val palette = LocalSymfoniumPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = palette.onBg)
        }
        Column {
            Text(title, color = palette.onBg, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            subtitle?.let {
                Text(it, color = palette.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun BucketListRow(
    title: String,
    subtitle: String,
    artUri: String,
    radius: Dp,
    onClick: () -> Unit,
) {
    val palette = LocalSymfoniumPalette.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(radius),
        color = palette.rail,
        border = BorderStroke(1.dp, palette.border),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AlbumCoverArt(
                artUri = artUri,
                contentDescription = title,
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(9.dp),
                iconSize = 18.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = palette.onBg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = palette.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.accent)
        }
    }
}

@Composable
private fun LibraryTrackRow(
    track: TrackItem,
    isCurrent: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAppendToQueue: () -> Unit,
    onEditTag: () -> Unit,
) {
    val palette = LocalSymfoniumPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AlbumCoverArt(
            artUri = track.albumArtUri,
            contentDescription = track.title,
            modifier = Modifier.size(42.dp),
            shape = RoundedCornerShape(9.dp),
            iconSize = 18.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (isCurrent) palette.accent else palette.onBg,
                fontSize = 14.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    append(track.artist)
                    if (track.compactQuality.isNotEmpty()) {
                        append(" · ")
                        append(track.compactQuality)
                    }
                },
                color = palette.muted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "喜欢",
                tint = if (track.isFavorite) palette.accent else palette.muted,
                modifier = Modifier.size(17.dp),
            )
        }
        IconButton(onClick = onAppendToQueue, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = Icons.Rounded.PlaylistAdd,
                contentDescription = "加入队列",
                tint = palette.muted,
                modifier = Modifier.size(17.dp),
            )
        }
        IconButton(onClick = onEditTag, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "编辑标签",
                tint = palette.muted,
                modifier = Modifier.size(15.dp),
            )
        }
        Text(
            text = formatDurationMs(track.durationMs),
            color = palette.muted,
            fontSize = 11.sp,
        )
    }
}
