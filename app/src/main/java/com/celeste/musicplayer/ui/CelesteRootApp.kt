package com.celeste.musicplayer.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.celeste.musicplayer.model.AlbumGroup
import com.celeste.musicplayer.model.ArtistGroup
import com.celeste.musicplayer.model.LibraryHubCategory
import com.celeste.musicplayer.model.TrackItem
import com.celeste.musicplayer.ui.components.LiquidGlassMiniPlayer
import com.celeste.musicplayer.ui.screens.AlbumDetailScreen
import com.celeste.musicplayer.ui.screens.ArtistDetailScreen
import com.celeste.musicplayer.ui.screens.DspScreen
import com.celeste.musicplayer.ui.screens.HomeScreen
import com.celeste.musicplayer.ui.screens.LibraryScreen
import com.celeste.musicplayer.ui.screens.NetworkSourcesScreen
import com.celeste.musicplayer.ui.screens.NowPlayingSheet
import com.celeste.musicplayer.ui.screens.PlaylistsScreen
import com.celeste.musicplayer.ui.screens.SearchScreen
import com.celeste.musicplayer.ui.screens.SettingsScreen
import com.celeste.musicplayer.ui.screens.TagEditorScreen
import com.celeste.musicplayer.ui.theme.CelesteMusicTheme
import com.celeste.musicplayer.ui.theme.LocalSymfoniumPalette
import com.celeste.musicplayer.viewmodel.PlayerViewModel
import kotlinx.coroutines.delay

private data class NavDest(
    val tabIndex: Int,
    val label: String,
    val icon: ImageVector,
)

private sealed interface SubRoute {
    data object None : SubRoute
    data class AlbumDetail(val album: AlbumGroup) : SubRoute
    data class ArtistDetail(val artist: ArtistGroup) : SubRoute
    data object Playlists : SubRoute
    data object NetworkSources : SubRoute
    data class TagEditor(val tracks: List<TrackItem>) : SubRoute
}

/**
 * Adaptive responsive shell:
 * - Compact phones (< 700dp): Ergonomic bottom navigation bar + floating BiliPai liquid-glass mini player
 * - Tablets / Landscape (>= 700dp): Desktop-exact slim left (or right) NavigationRail (Home/Library/Search at top; DSP/TagEditor/Settings at bottom)
 */
@Composable
fun CelesteRootApp(viewModel: PlayerViewModel) {
    val context = LocalContext.current
    val profile by viewModel.uiProfile.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val allStoredTracks by viewModel.allStoredTracks.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val networkSources by viewModel.networkSources.collectAsStateWithLifecycle()
    val dspState by viewModel.dspState.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val canUndoTagEdit by viewModel.canUndoTagEdit.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[audioPermission] == true
        hasAudioPermission = granted
        if (granted) viewModel.scanLibrary()
    }

    LaunchedEffect(hasAudioPermission) {
        if (hasAudioPermission && allStoredTracks.isEmpty()) {
            viewModel.scanLibrary()
        }
    }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(3_200L)
            viewModel.clearBanner()
        }
    }

    // Tabs: 0=Home, 1=Library Hub, 2=Global Search, 3=DSP, 4=Settings
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeLibraryCategory by remember { mutableStateOf<LibraryHubCategory?>(null) }
    var subRoute by remember { mutableStateOf<SubRoute>(SubRoute.None) }
    var nowPlayingExpanded by remember { mutableStateOf(false) }

    BackHandler(enabled = nowPlayingExpanded || subRoute != SubRoute.None || activeLibraryCategory != null) {
        when {
            nowPlayingExpanded -> nowPlayingExpanded = false
            subRoute != SubRoute.None -> subRoute = SubRoute.None
            activeLibraryCategory != null -> activeLibraryCategory = null
        }
    }

    val mobileDestinations = remember {
        listOf(
            NavDest(0, "首页", Icons.Rounded.Home),
            NavDest(1, "媒体库", Icons.Rounded.LibraryMusic),
            NavDest(2, "搜索", Icons.Rounded.Search),
            NavDest(3, "音效", Icons.Rounded.Equalizer),
            NavDest(4, "设置", Icons.Rounded.Settings),
        )
    }

    CelesteMusicTheme(
        profile = profile,
        dynamicCoverSeed = playback.dynamicCoverSeed,
    ) {
        val palette = LocalSymfoniumPalette.current

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bg),
        ) {
            val isWideScreen = maxWidth >= 700.dp
            val bottomOverlayClearance = when {
                isWideScreen && playback.currentTrack != null -> 92.dp
                isWideScreen -> 24.dp
                playback.currentTrack != null -> 156.dp
                else -> 84.dp
            }

            val railComposable: @Composable () -> Unit = {
                NavigationRail(
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    containerColor = palette.rail,
                ) {
                    val railColors = NavigationRailItemDefaults.colors(
                        selectedIconColor = palette.tonalText,
                        selectedTextColor = palette.accent,
                        indicatorColor = palette.tonal,
                        unselectedIconColor = palette.muted,
                        unselectedTextColor = palette.muted,
                    )
                    // Top group: Home / Library / Search
                    listOf(
                        NavDest(0, "首页", Icons.Rounded.Home),
                        NavDest(1, "媒体库", Icons.Rounded.LibraryMusic),
                        NavDest(2, "搜索", Icons.Rounded.Search),
                    ).forEach { dest ->
                        NavigationRailItem(
                            selected = subRoute == SubRoute.None && selectedTab == dest.tabIndex,
                            onClick = {
                                subRoute = SubRoute.None
                                if (dest.tabIndex == 1) activeLibraryCategory = null
                                selectedTab = dest.tabIndex
                            },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            colors = railColors,
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    // Bottom group: DSP / Tag Editor / Settings
                    NavigationRailItem(
                        selected = subRoute == SubRoute.None && selectedTab == 3,
                        onClick = {
                            subRoute = SubRoute.None
                            selectedTab = 3
                        },
                        icon = { Icon(Icons.Rounded.Equalizer, contentDescription = "DSP 音效") },
                        colors = railColors,
                    )
                    NavigationRailItem(
                        selected = subRoute is SubRoute.TagEditor,
                        onClick = { subRoute = SubRoute.TagEditor(allStoredTracks.take(30)) },
                        icon = { Icon(Icons.Rounded.Edit, contentDescription = "标签编辑") },
                        colors = railColors,
                    )
                    NavigationRailItem(
                        selected = subRoute == SubRoute.None && selectedTab == 4,
                        onClick = {
                            subRoute = SubRoute.None
                            selectedTab = 4
                        },
                        icon = { Icon(Icons.Rounded.Settings, contentDescription = "设置") },
                        colors = railColors,
                    )
                }
            }

            Row(modifier = Modifier.fillMaxSize()) {
                if (isWideScreen && !profile.navRailOnRight) {
                    railComposable()
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding(),
                    ) {
                        when (val route = subRoute) {
                            is SubRoute.AlbumDetail -> {
                                val liveAlbum = albums.firstOrNull { it.id == route.album.id } ?: route.album
                                AlbumDetailScreen(
                                    album = liveAlbum,
                                    currentTrackId = playback.currentTrack?.id,
                                    onBack = { subRoute = SubRoute.None },
                                    onPlayTracks = viewModel::playQueue,
                                    onAppendToQueue = viewModel::appendToQueue,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onEditTags = { subRoute = SubRoute.TagEditor(it) },
                                    contentBottomPadding = bottomOverlayClearance,
                                )
                            }

                            is SubRoute.ArtistDetail -> {
                                val liveArtist = artists.firstOrNull { it.name == route.artist.name } ?: route.artist
                                ArtistDetailScreen(
                                    artist = liveArtist,
                                    profile = profile,
                                    currentTrackId = playback.currentTrack?.id,
                                    onBack = { subRoute = SubRoute.None },
                                    onOpenAlbum = { subRoute = SubRoute.AlbumDetail(it) },
                                    onPlayTracks = viewModel::playQueue,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    contentBottomPadding = bottomOverlayClearance,
                                )
                            }

                            SubRoute.Playlists -> {
                                PlaylistsScreen(
                                    playlists = playlists,
                                    allTracks = allStoredTracks,
                                    onCreatePlaylist = viewModel::createPlaylist,
                                    onDeletePlaylist = viewModel::deletePlaylist,
                                    onToggleTrackInPlaylist = viewModel::toggleTrackInPlaylist,
                                    onPlayTracks = viewModel::playQueue,
                                    contentBottomPadding = bottomOverlayClearance,
                                )
                            }

                            SubRoute.NetworkSources -> {
                                NetworkSourcesScreen(
                                    sources = networkSources,
                                    isSyncing = isScanning,
                                    onBack = { subRoute = SubRoute.None },
                                    onTestConnection = viewModel::testNetworkSource,
                                    onSaveAndSync = viewModel::saveAndSyncNetworkSource,
                                    onDelete = viewModel::deleteNetworkSource,
                                    contentBottomPadding = bottomOverlayClearance,
                                )
                            }

                            is SubRoute.TagEditor -> {
                                val ids = route.tracks.map { it.id }.toSet()
                                val liveTargets = allStoredTracks.filter { it.id in ids }.ifEmpty { route.tracks }
                                TagEditorScreen(
                                    targetTracks = liveTargets,
                                    canUndo = canUndoTagEdit,
                                    onBack = { subRoute = SubRoute.None },
                                    onSaveChanges = viewModel::applyTagEdits,
                                    onUndo = viewModel::undoLastTagEdit,
                                    contentBottomPadding = bottomOverlayClearance,
                                )
                            }

                            SubRoute.None -> when (selectedTab) {
                                0 -> HomeScreen(
                                    currentTrack = playback.currentTrack,
                                    isPlaying = playback.isPlaying,
                                    tracks = allStoredTracks,
                                    albums = albums,
                                    artists = artists,
                                    folderCount = folders.size,
                                    networkSourceCount = networkSources.size,
                                    profile = profile,
                                    isScanning = isScanning,
                                    hasAudioPermission = hasAudioPermission,
                                    onRequestPermission = {
                                        val perms = buildList {
                                            add(audioPermission)
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                add(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        }.toTypedArray()
                                        permissionLauncher.launch(perms)
                                    },
                                    onRescan = viewModel::scanLibrary,
                                    onTogglePlay = viewModel::togglePlayPause,
                                    onGenerateRandomQueue = {
                                        if (allStoredTracks.isNotEmpty()) {
                                            viewModel.playQueue(allStoredTracks.shuffled(), 0)
                                        }
                                    },
                                    onOpenNowPlaying = { nowPlayingExpanded = true },
                                    onOpenCategory = { cat ->
                                        activeLibraryCategory = cat
                                        selectedTab = 1
                                    },
                                    onOpenAlbum = { subRoute = SubRoute.AlbumDetail(it) },
                                    onOpenArtist = { subRoute = SubRoute.ArtistDetail(it) },
                                    onOpenNetworkSources = { subRoute = SubRoute.NetworkSources },
                                    onPlayTracks = viewModel::playQueue,
                                    contentBottomPadding = bottomOverlayClearance,
                                    isWideScreen = isWideScreen,
                                    onOpenSearch = { selectedTab = 2 },
                                    onOpenDsp = { selectedTab = 3 },
                                    onOpenSettings = { selectedTab = 4 },
                                    onOpenPlaylists = { subRoute = SubRoute.Playlists },
                                )

                                1 -> LibraryScreen(
                                    tracks = allStoredTracks,
                                    albums = albums,
                                    artists = artists,
                                    genres = genres,
                                    folders = folders,
                                    playlists = playlists,
                                    activeCategory = activeLibraryCategory,
                                    currentTrackId = playback.currentTrack?.id,
                                    profile = profile,
                                    onSelectCategory = { activeLibraryCategory = it },
                                    onTrackSortChange = { f -> viewModel.updateUiProfile { it.copy(trackSortField = f) } },
                                    onTrackSortToggleDir = { viewModel.updateUiProfile { it.copy(trackSortAscending = !it.trackSortAscending) } },
                                    onAlbumSortChange = { f -> viewModel.updateUiProfile { it.copy(albumSortField = f) } },
                                    onAlbumSortToggleDir = { viewModel.updateUiProfile { it.copy(albumSortAscending = !it.albumSortAscending) } },
                                    onArtistSortChange = { f -> viewModel.updateUiProfile { it.copy(artistSortField = f) } },
                                    onArtistSortToggleDir = { viewModel.updateUiProfile { it.copy(artistSortAscending = !it.artistSortAscending) } },
                                    onGenreSortChange = { f -> viewModel.updateUiProfile { it.copy(genreSortField = f) } },
                                    onGenreSortToggleDir = { viewModel.updateUiProfile { it.copy(genreSortAscending = !it.genreSortAscending) } },
                                    onOpenAlbum = { subRoute = SubRoute.AlbumDetail(it) },
                                    onOpenArtist = { subRoute = SubRoute.ArtistDetail(it) },
                                    onOpenPlaylists = { subRoute = SubRoute.Playlists },
                                    onEditTags = { subRoute = SubRoute.TagEditor(it) },
                                    onAppendToQueue = viewModel::appendToQueue,
                                    onPlayQueue = viewModel::playQueue,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    contentBottomPadding = bottomOverlayClearance,
                                    isWideScreen = isWideScreen,
                                    onToggleTileStyle = { st -> viewModel.updateUiProfile { it.copy(libraryTileStyle = st) } },
                                )

                                2 -> SearchScreen(
                                    query = searchQuery,
                                    tracks = allStoredTracks,
                                    albums = albums,
                                    artists = artists,
                                    profile = profile,
                                    onQueryChange = viewModel::updateSearchQuery,
                                    onPlayTracks = viewModel::playQueue,
                                    onOpenAlbum = { subRoute = SubRoute.AlbumDetail(it) },
                                    onOpenArtist = { subRoute = SubRoute.ArtistDetail(it) },
                                    contentBottomPadding = bottomOverlayClearance,
                                )

                                3 -> DspScreen(
                                    dspState = dspState,
                                    onToggleEnabled = viewModel::setDspEnabled,
                                    onPreampChange = viewModel::setDspPreamp,
                                    onToggleLimiter = viewModel::setDspLimiter,
                                    onBandGainChange = viewModel::setEqBandGain,
                                    onApplyPreset = viewModel::applyEqPreset,
                                    contentBottomPadding = bottomOverlayClearance,
                                )

                                else -> SettingsScreen(
                                    profile = profile,
                                    currentTrack = playback.currentTrack,
                                    dspEnabled = dspState.enabled,
                                    dspPreampDb = dspState.preampDb,
                                    networkSourceCount = networkSources.size,
                                    onUpdateProfile = viewModel::updateUiProfile,
                                    onImportJson = viewModel::importUiProfileJson,
                                    onOpenNetworkSources = { subRoute = SubRoute.NetworkSources },
                                    onOpenDsp = { selectedTab = 3 },
                                    contentBottomPadding = bottomOverlayClearance,
                                    onImportJsonWithResult = viewModel::importUiProfileWithResult,
                                )
                            }
                        }
                    }

                    // Status Toast Banner
                    statusBanner?.let { message ->
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.tonal,
                            shadowElevation = 6.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = message,
                                    color = palette.tonalText,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = viewModel::clearBanner) {
                                    Text("关闭", color = palette.tonalText, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // Bottom Overlay: Floating Liquid Glass Mini Player (+ Compact Phone Bottom Nav Bar)
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding(),
                    ) {
                        val activeTrack = playback.currentTrack
                        if (activeTrack != null) {
                            val progress = if (playback.durationMs > 0L) {
                                playback.positionMs.toFloat() / playback.durationMs.toFloat()
                            } else 0f
                            LiquidGlassMiniPlayer(
                                track = activeTrack,
                                isPlaying = playback.isPlaying,
                                progress = progress,
                                liquidGlassEnabled = profile.liquidGlassEnabled,
                                onOpenNowPlaying = { nowPlayingExpanded = true },
                                onTogglePlay = viewModel::togglePlayPause,
                                onNext = viewModel::skipNext,
                                floatingCapsule = profile.floatingDoubleCapsule,
                                surfaceMaterial = profile.surfaceMaterial,
                            )
                        }

                        if (!isWideScreen) {
                            val navSurfaceModifier = if (profile.floatingDoubleCapsule) {
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            } else {
                                Modifier.fillMaxWidth()
                            }
                            Surface(
                                modifier = navSurfaceModifier,
                                shape = if (profile.floatingDoubleCapsule) RoundedCornerShape(28.dp) else RoundedCornerShape(0.dp),
                                color = palette.rail.copy(alpha = if (profile.liquidGlassEnabled) 0.84f else 0.98f),
                                shadowElevation = if (profile.floatingDoubleCapsule) 10.dp else 0.dp,
                            ) {
                                NavigationBar(
                                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                                    tonalElevation = 0.dp,
                                ) {
                                    mobileDestinations.forEach { dest ->
                                        val selected = subRoute == SubRoute.None && selectedTab == dest.tabIndex
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                subRoute = SubRoute.None
                                                if (dest.tabIndex == 1) activeLibraryCategory = null
                                                selectedTab = dest.tabIndex
                                            },
                                            icon = { Icon(imageVector = dest.icon, contentDescription = dest.label) },
                                            label = if (!profile.bottomNavCompact) {
                                                { Text(text = dest.label, fontSize = 11.sp) }
                                            } else null,
                                            alwaysShowLabel = !profile.bottomNavCompact,
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = palette.tonalText,
                                                selectedTextColor = palette.accent,
                                                indicatorColor = if (profile.navIndicatorPill) palette.tonal else androidx.compose.ui.graphics.Color.Transparent,
                                                unselectedIconColor = palette.muted,
                                                unselectedTextColor = palette.muted,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isWideScreen && profile.navRailOnRight) {
                    railComposable()
                }
            }

            // Full-Screen Animated Now Playing Sheet
            AnimatedVisibility(
                visible = nowPlayingExpanded && playback.currentTrack != null,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
            ) {
                NowPlayingSheet(
                    playback = playback,
                    profile = profile,
                    onDismiss = { nowPlayingExpanded = false },
                    onTogglePlay = viewModel::togglePlayPause,
                    onSeekTo = viewModel::seekTo,
                    onNext = viewModel::skipNext,
                    onPrevious = viewModel::skipPrevious,
                    onCycleOrderMode = viewModel::cyclePlaybackOrderMode,
                    onCycleSpeed = viewModel::cyclePlaybackSpeed,
                    onSetSleepTimer = viewModel::setSleepTimer,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onSetRating = viewModel::setTrackRating,
                    onPlayQueueIndex = viewModel::playQueueAtIndex,
                    onRemoveQueueIndex = viewModel::removeFromQueue,
                    onMoveQueueItem = viewModel::moveQueueItem,
                    onClearQueue = viewModel::clearQueue,
                    onSelectStyle = { style ->
                        viewModel.updateUiProfile { it.copy(nowPlayingStyle = style) }
                    },
                )
            }
        }
    }
}
