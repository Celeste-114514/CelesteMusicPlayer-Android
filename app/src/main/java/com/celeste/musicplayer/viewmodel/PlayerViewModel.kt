package com.celeste.musicplayer.viewmodel

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.celeste.musicplayer.audio.CelesteDspController
import com.celeste.musicplayer.audio.CelestePlaybackService
import com.celeste.musicplayer.audio.DspUiState
import com.celeste.musicplayer.audio.FluidEqPreset
import com.celeste.musicplayer.data.MediaStoreScanner
import com.celeste.musicplayer.data.NetworkLibraryClient
import com.celeste.musicplayer.data.PreferencesRepository
import com.celeste.musicplayer.data.db.CelesteDatabase
import com.celeste.musicplayer.data.db.NetworkSourceEntity
import com.celeste.musicplayer.data.db.PlaylistEntity
import com.celeste.musicplayer.data.db.QueueSnapshotEntity
import com.celeste.musicplayer.data.db.TrackEntity
import com.celeste.musicplayer.lyrics.FloatingLyricsBus
import com.celeste.musicplayer.lyrics.LyricLine
import com.celeste.musicplayer.lyrics.LyricsLoader
import com.celeste.musicplayer.model.AlbumGroup
import com.celeste.musicplayer.model.AlbumSortField
import com.celeste.musicplayer.model.ArtistGroup
import com.celeste.musicplayer.model.ArtistSortField
import com.celeste.musicplayer.model.FolderGroup
import com.celeste.musicplayer.model.GenreGroup
import com.celeste.musicplayer.model.GenreSortField
import com.celeste.musicplayer.model.NetworkSourceConfig
import com.celeste.musicplayer.model.PlaybackOrderMode
import com.celeste.musicplayer.model.TrackItem
import com.celeste.musicplayer.model.TrackSortField
import com.celeste.musicplayer.model.UiProfile
import com.celeste.musicplayer.model.UserPlaylist
import com.celeste.musicplayer.model.buildAlbumGroups
import com.celeste.musicplayer.model.buildArtistGroups
import com.celeste.musicplayer.model.buildFolderGroups
import com.celeste.musicplayer.model.buildGenreGroups
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

data class PlaybackUiState(
    val currentTrack: TrackItem? = null,
    val queue: List<TrackItem> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val orderMode: PlaybackOrderMode = PlaybackOrderMode.LIST_LOOP,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerRemainingSec: Int? = null,
    val stopAfterCurrentTrack: Boolean = false,
    val lyrics: List<LyricLine> = emptyList(),
    val dynamicCoverSeed: Color? = null,
)

data class TagEditSnapshot(
    val tracksBefore: List<TrackItem>,
    val description: String,
)

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val db = CelesteDatabase.getInstance(application)
    private val trackDao = db.trackDao()
    private val playlistDao = db.playlistDao()
    private val networkSourceDao = db.networkSourceDao()
    private val queueSnapshotDao = db.queueSnapshotDao()

    private val scanner = MediaStoreScanner(application)
    private val networkClient = NetworkLibraryClient()
    private val prefs = PreferencesRepository(application)
    private val imageLoader = ImageLoader(application)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var lastRecordedPlayId: String? = null

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchOnlyFavorites = MutableStateFlow(false)
    val searchOnlyFavorites: StateFlow<Boolean> = _searchOnlyFavorites.asStateFlow()

    private val _playback = MutableStateFlow(PlaybackUiState())
    val playback: StateFlow<PlaybackUiState> = _playback.asStateFlow()

    private val _tagUndoStack = MutableStateFlow<List<TagEditSnapshot>>(emptyList())
    val canUndoTagEdit: StateFlow<Boolean> = _tagUndoStack
        .map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val dspState: StateFlow<DspUiState> = CelesteDspController.state

    val uiProfile: StateFlow<UiProfile> = prefs.uiProfileFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UiProfile(),
    )

    val allStoredTracks: StateFlow<List<TrackItem>> = trackDao.observeAll()
        .map { entities -> entities.map { it.toModel() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<UserPlaylist>> = playlistDao.observeAll()
        .map { entities -> entities.map { it.toModel() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val networkSources: StateFlow<List<NetworkSourceConfig>> = networkSourceDao.observeAll()
        .map { entities -> entities.map { it.toModel() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val tracks: StateFlow<List<TrackItem>> = combine(
        allStoredTracks,
        uiProfile,
        _searchQuery,
        _searchOnlyFavorites,
    ) { list, profile, query, onlyFav ->
        val favFiltered = if (onlyFav) list.filter { it.isFavorite } else list
        val filtered = if (query.isBlank()) {
            favFiltered
        } else {
            val q = query.trim().lowercase(Locale.ROOT)
            favFiltered.filter {
                it.title.lowercase(Locale.ROOT).contains(q) ||
                    it.artist.lowercase(Locale.ROOT).contains(q) ||
                    it.album.lowercase(Locale.ROOT).contains(q) ||
                    it.genre.lowercase(Locale.ROOT).contains(q)
            }
        }
        sortTracks(filtered, profile.trackSortField, profile.trackSortAscending)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val albums: StateFlow<List<AlbumGroup>> = combine(tracks, uiProfile) { list, profile ->
        sortAlbums(buildAlbumGroups(list), profile.albumSortField, profile.albumSortAscending)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val artists: StateFlow<List<ArtistGroup>> = combine(tracks, uiProfile) { list, profile ->
        sortArtists(buildArtistGroups(list), profile.artistSortField, profile.artistSortAscending)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val genres: StateFlow<List<GenreGroup>> = combine(tracks, uiProfile) { list, profile ->
        sortGenres(buildGenreGroups(list), profile.genreSortField, profile.genreSortAscending)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val folders: StateFlow<List<FolderGroup>> = tracks
        .map { buildFolderGroups(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        connectMediaController()
        viewModelScope.launch {
            val savedGains = prefs.eqGainsFlow.first()
            CelesteDspController.applyGains(savedGains)
        }
    }

    private fun connectMediaController() {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val token = SessionToken(context, ComponentName(context, CelestePlaybackService::class.java))
            val future = MediaController.Builder(context, token).buildAsync()
            controllerFuture = future
            runCatching {
                val controller = future.await()
                mediaController = controller
                controller.repeatMode = Player.REPEAT_MODE_ALL
                controller.addListener(playerListener)
                restoreQueueSnapshotIfIdle()
                syncFromController()
                startProgressLoop()
            }
        }
    }

    private suspend fun restoreQueueSnapshotIfIdle() {
        val controller = mediaController ?: return
        if (controller.mediaItemCount > 0) return
        val snapshot = withContext(Dispatchers.IO) { queueSnapshotDao.load() } ?: return
        val ids = runCatching { Json.decodeFromString<List<String>>(snapshot.trackIdsJson) }
            .getOrDefault(emptyList())
        if (ids.isEmpty()) return

        val storedMap = withContext(Dispatchers.IO) { trackDao.getAll().associateBy { it.id } }
        val restoredTracks = ids.mapNotNull { storedMap[it]?.toModel() }
        if (restoredTracks.isEmpty()) return

        val safeIdx = snapshot.currentIndex.coerceIn(0, restoredTracks.lastIndex)
        val mediaItems = restoredTracks.map { buildMediaItem(it) }
        _playback.update {
            it.copy(
                queue = restoredTracks,
                currentIndex = safeIdx,
                currentTrack = restoredTracks[safeIdx],
                positionMs = snapshot.positionMs,
                durationMs = restoredTracks[safeIdx].durationMs,
            )
        }
        controller.setMediaItems(mediaItems, safeIdx, snapshot.positionMs)
        controller.prepare()
        onCurrentTrackChanged(recordPlay = false)
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _playback.update { it.copy(isPlaying = isPlaying) }
            if (!isPlaying) persistQueueSnapshot()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val state = _playback.value
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
                (state.orderMode == PlaybackOrderMode.TRACK_ONCE || state.stopAfterCurrentTrack)
            ) {
                mediaController?.pause()
                _playback.update { it.copy(stopAfterCurrentTrack = false) }
            }
            syncFromController()
            onCurrentTrackChanged(recordPlay = true)
            persistQueueSnapshot()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncFromController()
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (isActive) {
                val c = mediaController
                if (c != null) {
                    val pos = c.currentPosition.coerceAtLeast(0L)
                    val dur = c.duration.takeIf { it > 0L } ?: _playback.value.currentTrack?.durationMs ?: 0L
                    _playback.update { it.copy(positionMs = pos, durationMs = dur) }
                    publishFloatingLyric(pos)
                }
                delay(250L)
            }
        }
    }

    private fun publishFloatingLyric(positionMs: Long) {
        val state = _playback.value
        val activeIdx = LyricsLoader.activeLineIndex(state.lyrics, positionMs)
        val line = state.lyrics.getOrNull(activeIdx)
        FloatingLyricsBus.update(
            primaryLine = line?.text ?: state.currentTrack?.title.orEmpty(),
            secondaryLine = line?.translation.orEmpty(),
            isPlaying = state.isPlaying,
        )
    }

    fun scanLibrary() {
        viewModelScope.launch {
            _isScanning.value = true
            val existing = withContext(Dispatchers.IO) {
                trackDao.getAll().associate { it.id to it.toModel() }
            }
            val scanned = scanner.scanDeviceAudio(existing)
            withContext(Dispatchers.IO) {
                trackDao.deleteBySource("local")
                trackDao.upsertAll(scanned.map(TrackEntity::fromModel))
            }
            _isScanning.value = false
            showBanner("已扫描并同步 ${scanned.size} 首本地曲目到 Room 曲库")
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleSearchOnlyFavorites() {
        _searchOnlyFavorites.update { !it }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    private fun showBanner(message: String) {
        _statusBanner.value = message
    }

    private fun buildMediaItem(track: TrackItem): MediaItem {
        if (track.authHeader.isNotBlank()) {
            CelestePlaybackService.registerAuthHeader(track.contentUri, track.authHeader)
        }
        val builder = MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(Uri.parse(track.contentUri))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setAlbumTitle(track.album)
                    .setArtworkUri(track.albumArtUri.takeIf { it.isNotEmpty() }?.let(Uri::parse))
                    .build()
            )
        if (track.isCueSplit) {
            builder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(track.cueStartMs)
                    .setEndPositionMs(track.cueEndMs)
                    .build()
            )
        }
        return builder.build()
    }

    fun playQueue(queueTracks: List<TrackItem>, startIndex: Int = 0) {
        if (queueTracks.isEmpty()) return
        val controller = mediaController ?: return
        val safeIndex = startIndex.coerceIn(0, queueTracks.lastIndex)
        val mediaItems = queueTracks.map { buildMediaItem(it) }

        _playback.update {
            it.copy(
                queue = queueTracks,
                currentIndex = safeIndex,
                currentTrack = queueTracks[safeIndex],
                durationMs = queueTracks[safeIndex].durationMs,
                positionMs = 0L,
            )
        }

        controller.setMediaItems(mediaItems, safeIndex, 0L)
        controller.prepare()
        controller.play()
        onCurrentTrackChanged(recordPlay = true)
        persistQueueSnapshot()
    }

    fun playQueueAtIndex(index: Int) {
        val controller = mediaController ?: return
        val queue = _playback.value.queue
        if (index !in queue.indices) return
        controller.seekToDefaultPosition(index)
        controller.play()
        syncFromController()
        onCurrentTrackChanged(recordPlay = true)
        persistQueueSnapshot()
    }

    fun removeFromQueue(index: Int) {
        val controller = mediaController ?: return
        val currentQueue = _playback.value.queue
        if (index !in currentQueue.indices) return
        controller.removeMediaItem(index)
        val nextQueue = currentQueue.toMutableList().apply { removeAt(index) }
        val nextIdx = controller.currentMediaItemIndex
        _playback.update {
            it.copy(
                queue = nextQueue,
                currentIndex = nextIdx,
                currentTrack = nextQueue.getOrNull(nextIdx),
            )
        }
        persistQueueSnapshot()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val controller = mediaController ?: return
        val currentQueue = _playback.value.queue
        if (fromIndex !in currentQueue.indices || toIndex !in currentQueue.indices || fromIndex == toIndex) return
        controller.moveMediaItem(fromIndex, toIndex)
        val nextQueue = currentQueue.toMutableList().apply {
            val moved = removeAt(fromIndex)
            add(toIndex, moved)
        }
        val nextIdx = controller.currentMediaItemIndex
        _playback.update {
            it.copy(
                queue = nextQueue,
                currentIndex = nextIdx,
                currentTrack = nextQueue.getOrNull(nextIdx),
            )
        }
        persistQueueSnapshot()
    }

    fun clearQueue() {
        val controller = mediaController ?: return
        controller.clearMediaItems()
        controller.stop()
        _playback.update {
            it.copy(
                queue = emptyList(),
                currentIndex = -1,
                currentTrack = null,
                isPlaying = false,
                positionMs = 0L,
                durationMs = 0L,
                lyrics = emptyList(),
            )
        }
        persistQueueSnapshot()
    }

    fun appendToQueue(track: TrackItem) {
        val controller = mediaController ?: return
        if (_playback.value.queue.isEmpty()) {
            playQueue(listOf(track), 0)
            return
        }
        controller.addMediaItem(buildMediaItem(track))
        _playback.update { it.copy(queue = it.queue + track) }
        persistQueueSnapshot()
        showBanner("已加入播放队列：${track.title}")
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.mediaItemCount == 0 && tracks.value.isNotEmpty()) {
                playQueue(tracks.value, 0)
            } else {
                controller.play()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        controller.seekTo(positionMs.coerceAtLeast(0L))
        _playback.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun skipNext() {
        mediaController?.seekToNextMediaItem()
    }

    fun skipPrevious() {
        val c = mediaController ?: return
        if (c.currentPosition > 3_000L) {
            c.seekTo(0L)
        } else {
            c.seekToPreviousMediaItem()
        }
    }

    /**
     * Cycles through all 5 Windows CelesteMusicPlayer playback order modes.
     */
    fun cyclePlaybackOrderMode() {
        val c = mediaController ?: return
        val modes = PlaybackOrderMode.entries
        val nextIdx = (modes.indexOf(_playback.value.orderMode) + 1) % modes.size
        val next = modes[nextIdx]
        applyPlaybackOrderMode(c, next)
    }

    fun setPlaybackOrderMode(mode: PlaybackOrderMode) {
        val c = mediaController ?: return
        applyPlaybackOrderMode(c, mode)
    }

    private fun applyPlaybackOrderMode(c: MediaController, mode: PlaybackOrderMode) {
        when (mode) {
            PlaybackOrderMode.SEQUENTIAL -> {
                c.shuffleModeEnabled = false
                c.repeatMode = Player.REPEAT_MODE_OFF
            }
            PlaybackOrderMode.LIST_LOOP -> {
                c.shuffleModeEnabled = false
                c.repeatMode = Player.REPEAT_MODE_ALL
            }
            PlaybackOrderMode.TRACK_LOOP -> {
                c.shuffleModeEnabled = false
                c.repeatMode = Player.REPEAT_MODE_ONE
            }
            PlaybackOrderMode.RANDOM -> {
                c.shuffleModeEnabled = true
                c.repeatMode = Player.REPEAT_MODE_ALL
            }
            PlaybackOrderMode.TRACK_ONCE -> {
                c.shuffleModeEnabled = false
                c.repeatMode = Player.REPEAT_MODE_OFF
            }
        }
        _playback.update { it.copy(orderMode = mode) }
    }

    fun cyclePlaybackSpeed() {
        val c = mediaController ?: return
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
        val idx = speeds.indexOfFirst { kotlin.math.abs(it - _playback.value.playbackSpeed) < 0.05f }
        val next = speeds[(idx + 1) % speeds.size]
        c.setPlaybackSpeed(next)
        _playback.update { it.copy(playbackSpeed = next) }
    }

    fun setSleepTimer(minutes: Int?, stopAfterCurrent: Boolean = false) {
        sleepTimerJob?.cancel()
        if (stopAfterCurrent) {
            _playback.update { it.copy(sleepTimerRemainingSec = null, stopAfterCurrentTrack = true) }
            showBanner("已设为播完当前曲目后自动暂停")
            return
        }
        if (minutes == null || minutes <= 0) {
            _playback.update { it.copy(sleepTimerRemainingSec = null, stopAfterCurrentTrack = false) }
            return
        }
        var remaining = minutes * 60
        _playback.update { it.copy(sleepTimerRemainingSec = remaining, stopAfterCurrentTrack = false) }
        sleepTimerJob = viewModelScope.launch {
            while (remaining > 0 && isActive) {
                delay(1_000L)
                remaining -= 1
                _playback.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            if (remaining <= 0) {
                mediaController?.pause()
                _playback.update { it.copy(sleepTimerRemainingSec = null) }
            }
        }
    }

    fun toggleFavorite(trackId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = trackDao.getById(trackId) ?: return@launch
            val nextFav = !existing.isFavorite
            trackDao.setFavorite(trackId, nextFav)
            _playback.update { current ->
                val active = current.currentTrack
                val updatedQueue = current.queue.map { if (it.id == trackId) it.copy(isFavorite = nextFav) else it }
                current.copy(
                    queue = updatedQueue,
                    currentTrack = if (active?.id == trackId) active.copy(isFavorite = nextFav) else active,
                )
            }
        }
    }

    fun setTrackRating(trackId: String, rating: Int) {
        val clamped = rating.coerceIn(0, 5)
        viewModelScope.launch(Dispatchers.IO) {
            trackDao.setRating(trackId, clamped)
            _playback.update { current ->
                val active = current.currentTrack
                current.copy(
                    currentTrack = if (active?.id == trackId) active.copy(rating = clamped) else active
                )
            }
        }
    }

    // Playlist CRUD backed by Room SQLite
    fun createPlaylist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val pl = UserPlaylist(id = "pl_${System.currentTimeMillis()}", name = trimmed)
            playlistDao.upsert(PlaylistEntity.fromModel(pl))
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            playlistDao.deleteById(playlistId)
        }
    }

    fun toggleTrackInPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val target = playlists.value.firstOrNull { it.id == playlistId } ?: return@launch
            val exists = trackId in target.trackIds
            val updated = target.copy(
                trackIds = if (exists) target.trackIds - trackId else target.trackIds + trackId
            )
            playlistDao.upsert(PlaylistEntity.fromModel(updated))
        }
    }

    // Mp3tag-style batch/single Tag Editor with undo snapshot
    fun applyTagEdits(updatedTracks: List<TrackItem>, description: String) {
        if (updatedTracks.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val before = updatedTracks.mapNotNull { trackDao.getById(it.id)?.toModel() }
            if (before.isNotEmpty()) {
                _tagUndoStack.update { (it + TagEditSnapshot(before, description)).takeLast(10) }
            }
            trackDao.upsertAll(updatedTracks.map(TrackEntity::fromModel))
            val byId = updatedTracks.associateBy { it.id }
            _playback.update { current ->
                val active = current.currentTrack
                current.copy(
                    queue = current.queue.map { byId[it.id] ?: it },
                    currentTrack = active?.let { byId[it.id] ?: it },
                )
            }
            showBanner("已保存 ${updatedTracks.size} 首曲目标签（支持一键回滚）")
        }
    }

    fun undoLastTagEdit() {
        val stack = _tagUndoStack.value
        val last = stack.lastOrNull() ?: return
        _tagUndoStack.value = stack.dropLast(1)
        viewModelScope.launch(Dispatchers.IO) {
            trackDao.upsertAll(last.tracksBefore.map(TrackEntity::fromModel))
            showBanner("已回滚标签修改：${last.description}")
        }
    }

    // Multi-Protocol Network Sources (WebDAV / Subsonic / Jellyfin)
    fun testNetworkSource(config: NetworkSourceConfig, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            onResult(networkClient.testConnection(config))
        }
    }

    fun saveAndSyncNetworkSource(config: NetworkSourceConfig) {
        viewModelScope.launch {
            _isScanning.value = true
            val result = networkClient.syncSourceTracks(config)
            result.onSuccess { remoteTracks ->
                val syncedConfig = config.copy(
                    lastSyncedMs = System.currentTimeMillis(),
                    trackCount = remoteTracks.size,
                )
                withContext(Dispatchers.IO) {
                    networkSourceDao.upsert(NetworkSourceEntity.fromModel(syncedConfig))
                    trackDao.deleteBySource(config.id)
                    trackDao.upsertAll(remoteTracks.map(TrackEntity::fromModel))
                }
                showBanner("「${config.name}」同步完成：新增 ${remoteTracks.size} 首曲目")
            }.onFailure { err ->
                withContext(Dispatchers.IO) {
                    networkSourceDao.upsert(NetworkSourceEntity.fromModel(config))
                }
                showBanner("同步失败：${err.message ?: "请检查地址与凭证"}")
            }
            _isScanning.value = false
        }
    }

    fun deleteNetworkSource(sourceId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            networkSourceDao.deleteById(sourceId)
            trackDao.deleteBySource(sourceId)
            showBanner("已移除网络曲库来源")
        }
    }

    fun updateUiProfile(transform: (UiProfile) -> UiProfile) {
        viewModelScope.launch {
            prefs.saveUiProfile(transform(uiProfile.value))
        }
    }

    fun importUiProfileWithResult(jsonText: String): com.celeste.musicplayer.model.SymfoniumParseResult {
        val result = com.celeste.musicplayer.model.SymfoniumStyleParser.parse(jsonText, uiProfile.value)
        if (result.ok) {
            viewModelScope.launch { prefs.saveUiProfile(result.profile) }
            showBanner("已导入「${result.name}」（映射 ${result.mappedCount} 项外观参数）")
        }
        return result
    }

    fun importUiProfileJson(jsonText: String): Boolean {
        return importUiProfileWithResult(jsonText).ok
    }

    // DSP pass-throughs kept untouched per user request
    fun setDspEnabled(enabled: Boolean) = CelesteDspController.setEnabled(enabled)
    fun setDspPreamp(db: Float) = CelesteDspController.setPreampDb(db)
    fun setDspLimiter(enabled: Boolean) = CelesteDspController.setLimiterEnabled(enabled)
    fun setEqBandGain(index: Int, gainDb: Float) {
        CelesteDspController.setBandGain(index, gainDb)
        viewModelScope.launch { prefs.saveEqGains(CelesteDspController.state.value.gainsDb) }
    }
    fun applyEqPreset(preset: FluidEqPreset) {
        CelesteDspController.applyPreset(preset)
        viewModelScope.launch { prefs.saveEqGains(preset.gainsDb) }
    }

    private fun persistQueueSnapshot() {
        val state = _playback.value
        val ids = state.queue.map { it.id }
        viewModelScope.launch(Dispatchers.IO) {
            queueSnapshotDao.save(
                QueueSnapshotEntity(
                    id = 1,
                    trackIdsJson = Json.encodeToString(ids),
                    currentIndex = state.currentIndex.coerceAtLeast(0),
                    positionMs = state.positionMs.coerceAtLeast(0L),
                )
            )
        }
    }

    private fun syncFromController() {
        val c = mediaController ?: return
        val idx = c.currentMediaItemIndex
        val currentQueue = _playback.value.queue
        val track = currentQueue.getOrNull(idx)
        _playback.update {
            it.copy(
                currentIndex = idx,
                currentTrack = track ?: it.currentTrack,
                isPlaying = c.isPlaying,
                positionMs = c.currentPosition.coerceAtLeast(0L),
                durationMs = c.duration.takeIf { d -> d > 0L } ?: track?.durationMs ?: it.durationMs,
            )
        }
    }

    private fun onCurrentTrackChanged(recordPlay: Boolean) {
        val track = _playback.value.currentTrack ?: return
        viewModelScope.launch {
            if (recordPlay && lastRecordedPlayId != track.id) {
                lastRecordedPlayId = track.id
                withContext(Dispatchers.IO) {
                    trackDao.incrementPlayCount(track.id, System.currentTimeMillis())
                }
            }

            val enriched = scanner.probeAudioDetails(track)
            if (enriched != track) {
                _playback.update { current ->
                    if (current.currentTrack?.id == track.id) current.copy(currentTrack = enriched) else current
                }
                withContext(Dispatchers.IO) {
                    trackDao.upsert(TrackEntity.fromModel(enriched))
                }
            }

            val lyrics = withContext(Dispatchers.IO) {
                if (track.isLocal) LyricsLoader.loadForAudioPath(track.filePath) else emptyList()
            }
            _playback.update { current ->
                if (current.currentTrack?.id == track.id) current.copy(lyrics = lyrics) else current
            }

            val seed = extractCoverSeed(track.albumArtUri)
            _playback.update { current ->
                if (current.currentTrack?.id == track.id) current.copy(dynamicCoverSeed = seed) else current
            }
        }
    }

    private suspend fun extractCoverSeed(artUri: String): Color? = withContext(Dispatchers.IO) {
        if (artUri.isBlank()) return@withContext null
        runCatching {
            val request = ImageRequest.Builder(getApplication())
                .data(artUri)
                .allowHardware(false)
                .size(160)
                .build()
            val result = imageLoader.execute(request) as? SuccessResult ?: return@withContext null
            val bitmap: Bitmap = (result.drawable as? BitmapDrawable)?.bitmap ?: return@withContext null
            val palette = Palette.from(bitmap).generate()
            val argb = palette.getVibrantColor(
                palette.getMutedColor(palette.getDominantColor(0xFF5B8CFF.toInt()))
            )
            Color(argb)
        }.getOrNull()
    }

    private fun sortTracks(
        list: List<TrackItem>,
        field: TrackSortField,
        ascending: Boolean,
    ): List<TrackItem> {
        val comparator = when (field) {
            TrackSortField.TITLE -> compareBy<TrackItem> { it.title.lowercase(Locale.ROOT) }
            TrackSortField.ARTIST -> compareBy<TrackItem> { it.displayArtist.lowercase(Locale.ROOT) }
            TrackSortField.ALBUM -> compareBy<TrackItem> { it.album.lowercase(Locale.ROOT) }
            TrackSortField.DATE_ADDED -> compareBy<TrackItem> { it.dateAddedSec }
            TrackSortField.DURATION -> compareBy<TrackItem> { it.durationMs }
            TrackSortField.YEAR -> compareBy<TrackItem> { it.year }
            TrackSortField.SAMPLE_RATE -> compareBy<TrackItem> { it.sampleRate }
            TrackSortField.CODEC -> compareBy<TrackItem> { it.effectiveCodec }
            TrackSortField.PLAY_COUNT -> compareBy<TrackItem> { it.playCount }
        }
        return if (ascending) list.sortedWith(comparator) else list.sortedWith(comparator.reversed())
    }

    private fun sortAlbums(
        list: List<AlbumGroup>,
        field: AlbumSortField,
        ascending: Boolean,
    ): List<AlbumGroup> {
        val comparator = when (field) {
            AlbumSortField.NAME -> compareBy<AlbumGroup> { it.name.lowercase(Locale.ROOT) }
            AlbumSortField.ARTIST -> compareBy<AlbumGroup> { it.artist.lowercase(Locale.ROOT) }
            AlbumSortField.YEAR -> compareBy<AlbumGroup> { it.year }
            AlbumSortField.TRACK_COUNT -> compareBy<AlbumGroup> { it.tracks.size }
            AlbumSortField.DURATION -> compareBy<AlbumGroup> { it.totalDurationMs }
            AlbumSortField.DATE_ADDED -> compareBy<AlbumGroup> { it.tracks.maxOfOrNull { t -> t.dateAddedSec } ?: 0L }
            AlbumSortField.GENRE -> compareBy<AlbumGroup> { it.primaryGenre.lowercase(Locale.ROOT) }
        }
        return if (ascending) list.sortedWith(comparator) else list.sortedWith(comparator.reversed())
    }

    private fun sortArtists(
        list: List<ArtistGroup>,
        field: ArtistSortField,
        ascending: Boolean,
    ): List<ArtistGroup> {
        val comparator = when (field) {
            ArtistSortField.NAME -> compareBy<ArtistGroup> { it.name.lowercase(Locale.ROOT) }
            ArtistSortField.TRACK_COUNT -> compareBy<ArtistGroup> { it.tracks.size }
            ArtistSortField.ALBUM_COUNT -> compareBy<ArtistGroup> { it.albumCount }
            ArtistSortField.DURATION -> compareBy<ArtistGroup> { it.tracks.sumOf { t -> t.durationMs } }
            ArtistSortField.PLAY_COUNT -> compareBy<ArtistGroup> { it.tracks.sumOf { t -> t.playCount } }
        }
        return if (ascending) list.sortedWith(comparator) else list.sortedWith(comparator.reversed())
    }

    private fun sortGenres(
        list: List<GenreGroup>,
        field: GenreSortField,
        ascending: Boolean,
    ): List<GenreGroup> {
        val comparator = when (field) {
            GenreSortField.NAME -> compareBy<GenreGroup> { it.name.lowercase(Locale.ROOT) }
            GenreSortField.TRACK_COUNT -> compareBy<GenreGroup> { it.tracks.size }
            GenreSortField.DURATION -> compareBy<GenreGroup> { it.tracks.sumOf { t -> t.durationMs } }
            GenreSortField.PLAY_COUNT -> compareBy<GenreGroup> { it.tracks.sumOf { t -> t.playCount } }
        }
        return if (ascending) list.sortedWith(comparator) else list.sortedWith(comparator.reversed())
    }

    override fun onCleared() {
        persistQueueSnapshot()
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
