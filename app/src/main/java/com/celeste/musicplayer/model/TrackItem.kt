package com.celeste.musicplayer.model

import kotlinx.serialization.Serializable
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Ported directly from CelesteMusicPlayer Windows (`library_models.dart`).
 * Supports local MediaStore tracks, CUE split subtracks, multi-protocol network tracks,
 * strict JAS Hi-Res Audio classification, and all 18 desktop Library Hub dimensions.
 */
@Serializable
data class TrackItem(
    val id: String,
    val contentUri: String,
    val albumArtUri: String = "",
    val title: String,
    val artist: String,
    val album: String,
    val albumArtist: String = "",
    val durationMs: Long = 0L,
    val trackNumber: Int = 0,
    val discNumber: Int = 1,
    val year: Int = 0,
    val genre: String = "",
    val filePath: String = "",
    val folderPath: String = "",
    val codec: String = "",
    val bits: Int = 0,
    val sampleRate: Int = 0,
    val bitrate: Int = 0,
    val isFavorite: Boolean = false,
    val rating: Int = 0,
    val playCount: Int = 0,
    val lastPlayedMs: Long = 0L,
    val dateAddedSec: Long = 0L,
    val sizeBytes: Long = 0L,
    val sourceId: String = "local",
    val sourceName: String = "本地设备",
    val authHeader: String = "",
    val cueStartMs: Long = 0L,
    val cueEndMs: Long = 0L,
) {
    val isLocal: Boolean get() = sourceId == "local"
    val isCueSplit: Boolean get() = cueEndMs > cueStartMs
    val displayArtist: String get() = albumArtist.ifBlank { artist }

    val effectiveCodec: String
        get() {
            val trimmed = codec.trim().uppercase(Locale.ROOT)
            if (trimmed.isNotEmpty()) return trimmed
            val path = filePath.trim()
            val dot = path.lastIndexOf('.')
            if (dot < 0 || dot + 1 >= path.length) return ""
            val ext = path.substring(dot + 1).trim().uppercase(Locale.ROOT)
            if (ext.contains('/') || ext.contains('\\') || ext.length > 8) return ""
            return ext
        }

    val isDsd: Boolean
        get() {
            val upper = effectiveCodec
            return upper.contains("DSD") || upper.contains("DSF") || upper.contains("DFF") || sampleRate >= 2_822_400
        }

    val isLossless: Boolean
        get() = isDsd || effectiveCodec in LOSSLESS_CODECS

    /**
     * Strict JAS Hi-Res Audio standard: DSD, or lossless codec with >= 24-bit and >= 96 kHz.
     */
    val isHiRes: Boolean
        get() = isDsd || (isLossless && bits >= 24 && sampleRate >= 96_000)

    val qualityTier: String
        get() = when {
            isDsd -> "DSD 母带"
            isHiRes -> "Hi-Res 无损"
            isLossless && bits >= 24 -> "24-bit 无损"
            isLossless && bits in 1..16 -> "CD 无损"
            isLossless -> "无损音频"
            effectiveCodec.isNotEmpty() -> "有损音频 ($effectiveCodec)"
            else -> "待读取规格"
        }

    val formattedSampleRate: String
        get() {
            if (isDsd) return "DSD 2.8MHz+"
            if (sampleRate <= 0) return ""
            val khz = sampleRate / 1000.0
            return if (khz == khz.roundToInt().toDouble()) {
                "${khz.roundToInt()} kHz"
            } else {
                String.format(Locale.US, "%.1f kHz", khz)
            }
        }

    val audioSpecLine: String
        get() {
            val parts = mutableListOf<String>()
            if (effectiveCodec.isNotEmpty()) parts.add(effectiveCodec)
            if (isDsd) {
                parts.add("1 bit")
                parts.add("2.8 MHz")
            } else {
                if (bits > 0) parts.add("$bits bit")
                if (sampleRate > 0) parts.add(formattedSampleRate)
            }
            if (bitrate > 0) {
                val kbps = if (bitrate > 10_000) bitrate / 1000 else bitrate
                parts.add("$kbps kbps")
            }
            return parts.joinToString(" · ")
        }

    val compactQuality: String
        get() {
            val parts = mutableListOf<String>()
            if (effectiveCodec.isNotEmpty()) parts.add(effectiveCodec)
            if (bits > 0 && sampleRate > 0) {
                parts.add("${bits}-bit/$formattedSampleRate")
            } else if (sampleRate > 0) {
                parts.add(formattedSampleRate)
            } else if (bitrate > 0) {
                val kbps = if (bitrate > 10_000) bitrate / 1000 else bitrate
                parts.add("${kbps} kbps")
            }
            return parts.joinToString(" · ")
        }

    fun toTemplateVars(): Map<String, Any?> = mapOf(
        "title" to title,
        "artist" to artist,
        "album" to album,
        "albumartist" to displayArtist,
        "codec" to effectiveCodec,
        "format.codec" to effectiveCodec,
        "bits" to bits,
        "format.bits" to bits,
        "samplerate" to sampleRate,
        "format.samplerate" to sampleRate,
        "bitrate" to if (bitrate > 10_000) bitrate / 1000 else bitrate,
        "format.bitrate" to if (bitrate > 10_000) bitrate / 1000 else bitrate,
        "year" to if (year > 0) year else "",
        "genre" to genre,
        "tier" to qualityTier,
        "source" to sourceName,
    )

    companion object {
        private val LOSSLESS_CODECS = setOf(
            "FLAC", "WAV", "ALAC", "APE", "TTA", "WV", "WAVPACK", "AIFF", "AIF", "PCM"
        )
    }
}

/**
 * Exact 18 desktop Media Library Hub categories grouped into Core / Picks / HiFi Dimensions.
 */
enum class LibraryHubCategory(val label: String) {
    // 核心曲库 (7)
    ALBUMS("专辑"),
    ALBUM_ARTISTS("专辑艺术家"),
    ALL_ARTISTS("所有艺术家"),
    TRACKS("曲目"),
    GENRES("流派"),
    PLAYLISTS("播放列表"),
    FILES("文件"),
    // 精选与习惯 (5)
    FAVORITES("我喜欢的"),
    RECENTLY_PLAYED("最近播放"),
    MOST_PLAYED("最多播放"),
    HIGH_RATED("高分评分"),
    UNPLAYED("从未播放"),
    // HiFi 与维度 (6)
    HIRES_TIERS("音质分级"),
    FORMATS("音频格式"),
    SAMPLE_RATES("采样率"),
    YEARS("发行年份"),
    DECADES("年代"),
    SOURCES("媒体来源"),
}

data class BucketGroup(
    val id: String,
    val name: String,
    val subtitle: String,
    val albumArtUri: String,
    val tracks: List<TrackItem>,
)

data class AlbumGroup(
    val id: String,
    val name: String,
    val artist: String,
    val year: Int,
    val albumArtUri: String,
    val tracks: List<TrackItem>,
) {
    val totalDurationMs: Long get() = tracks.sumOf { it.durationMs }
    val primaryGenre: String get() = tracks.firstOrNull { it.genre.isNotBlank() }?.genre.orEmpty()
    val discCount: Int get() = tracks.map { it.discNumber.coerceAtLeast(1) }.distinct().size

    val metaSummary: String
        get() {
            val parts = mutableListOf<String>()
            parts.add("${tracks.size} 首")
            parts.add(formatDurationMs(totalDurationMs))
            if (year > 0) parts.add("$year")
            val quality = tracks.firstOrNull()?.compactQuality.orEmpty()
            if (quality.isNotEmpty()) parts.add(quality)
            return parts.joinToString(" · ")
        }
}

data class ArtistGroup(
    val name: String,
    val albumArtUri: String,
    val tracks: List<TrackItem>,
    val albums: List<AlbumGroup>,
) {
    val albumCount: Int get() = albums.size
}

data class GenreGroup(
    val name: String,
    val albumArtUri: String,
    val tracks: List<TrackItem>,
)

data class FolderGroup(
    val path: String,
    val displayName: String,
    val tracks: List<TrackItem>,
)

@Serializable
data class UserPlaylist(
    val id: String,
    val name: String,
    val trackIds: List<String> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Serializable
enum class NetworkProtocol(val displayName: String) {
    WEBDAV("WebDAV"),
    SUBSONIC("Subsonic / Navidrome"),
    JELLYFIN("Jellyfin / Emby"),
}

@Serializable
data class NetworkSourceConfig(
    val id: String,
    val name: String,
    val protocol: NetworkProtocol,
    val baseUrl: String,
    val username: String = "",
    val passwordOrToken: String = "",
    val rootPath: String = "/",
    val lastSyncedMs: Long = 0L,
    val trackCount: Int = 0,
)

enum class TrackSortField(val label: String) {
    TITLE("曲目标题"),
    ARTIST("艺术家"),
    ALBUM("专辑"),
    DATE_ADDED("添加时间"),
    DURATION("时长"),
    YEAR("年份"),
    SAMPLE_RATE("采样率"),
    CODEC("音频格式"),
    PLAY_COUNT("播放次数"),
}

enum class AlbumSortField(val label: String) {
    NAME("专辑名"),
    ARTIST("专辑艺术家"),
    YEAR("发行年份"),
    TRACK_COUNT("曲目数"),
    DURATION("总时长"),
    DATE_ADDED("添加时间"),
    GENRE("流派"),
}

enum class ArtistSortField(val label: String) {
    NAME("艺术家名称"),
    TRACK_COUNT("曲目数量"),
    ALBUM_COUNT("专辑数量"),
    DURATION("总时长"),
    PLAY_COUNT("累计播放"),
}

enum class GenreSortField(val label: String) {
    NAME("流派名称"),
    TRACK_COUNT("曲目数"),
    DURATION("总时长"),
    PLAY_COUNT("播放次数"),
}

enum class PlaybackOrderMode(val label: String) {
    SEQUENTIAL("顺序播放"),
    LIST_LOOP("列表循环"),
    TRACK_LOOP("单曲循环"),
    RANDOM("随机播放"),
    TRACK_ONCE("单曲播完即停"),
}

fun compareAlbumTracks(a: TrackItem, b: TrackItem): Int {
    val disc = a.discNumber.compareTo(b.discNumber)
    if (disc != 0) return disc
    val track = a.trackNumber.compareTo(b.trackNumber)
    if (track != 0) return track
    return a.title.lowercase(Locale.ROOT).compareTo(b.title.lowercase(Locale.ROOT))
}

fun buildAlbumGroups(tracks: List<TrackItem>): List<AlbumGroup> {
    return tracks
        .groupBy {
            val albumKey = it.album.ifBlank { "未知专辑" }
            val artistKey = it.displayArtist.ifBlank { "未知艺术家" }
            "$albumKey||$artistKey"
        }
        .map { (_, albumTracks) ->
            val sorted = albumTracks.sortedWith(::compareAlbumTracks)
            val albumName = sorted.first().album.ifBlank { "未知专辑" }
            val dominantArtist = dominantName(sorted.map { it.displayArtist }).ifBlank { "未知艺术家" }
            val year = sorted.firstOrNull { it.year > 0 }?.year ?: 0
            val art = sorted.firstOrNull { it.albumArtUri.isNotEmpty() }?.albumArtUri.orEmpty()
            AlbumGroup(
                id = "${albumName}_${dominantArtist}".hashCode().toString(),
                name = albumName,
                artist = dominantArtist,
                year = year,
                albumArtUri = art,
                tracks = sorted,
            )
        }
}

fun buildArtistGroups(tracks: List<TrackItem>, useAlbumArtist: Boolean = false): List<ArtistGroup> {
    val allAlbums = buildAlbumGroups(tracks)
    return tracks
        .groupBy {
            if (useAlbumArtist) it.displayArtist.ifBlank { "未知艺术家" }
            else it.artist.ifBlank { it.displayArtist.ifBlank { "未知艺术家" } }
        }
        .map { (artistName, artistTracks) ->
            val art = artistTracks.firstOrNull { it.albumArtUri.isNotEmpty() }?.albumArtUri.orEmpty()
            val artistAlbums = allAlbums.filter { it.artist.equals(artistName, ignoreCase = true) }
            ArtistGroup(
                name = artistName,
                albumArtUri = art,
                tracks = artistTracks.sortedWith(::compareAlbumTracks),
                albums = artistAlbums,
            )
        }
}

fun buildGenreGroups(tracks: List<TrackItem>): List<GenreGroup> {
    return tracks
        .groupBy { it.genre.ifBlank { "未分类流派" } }
        .map { (genreName, genreTracks) ->
            val art = genreTracks.firstOrNull { it.albumArtUri.isNotEmpty() }?.albumArtUri.orEmpty()
            GenreGroup(
                name = genreName,
                albumArtUri = art,
                tracks = genreTracks,
            )
        }
}

fun buildFolderGroups(tracks: List<TrackItem>): List<FolderGroup> {
    return tracks
        .groupBy { it.folderPath.ifBlank { it.sourceName } }
        .map { (folder, folderTracks) ->
            val display = folder.trimEnd('/').substringAfterLast('/').ifBlank { folder }
            FolderGroup(
                path = folder,
                displayName = display,
                tracks = folderTracks,
            )
        }
        .sortedBy { it.displayName.lowercase(Locale.ROOT) }
}

fun buildGenericBuckets(
    tracks: List<TrackItem>,
    selector: (TrackItem) -> String,
): List<BucketGroup> {
    return tracks
        .groupBy(selector)
        .map { (key, list) ->
            BucketGroup(
                id = key,
                name = key,
                subtitle = "${list.size} 首曲目",
                albumArtUri = list.firstOrNull { it.albumArtUri.isNotEmpty() }?.albumArtUri.orEmpty(),
                tracks = list,
            )
        }
        .sortedByDescending { it.tracks.size }
}

private fun dominantName(values: Iterable<String>): String {
    val counts = LinkedHashMap<String, Int>()
    for (raw in values) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) continue
        counts[trimmed] = (counts[trimmed] ?: 0) + 1
    }
    return counts.maxByOrNull { it.value }?.key.orEmpty()
}

fun formatDurationMs(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L).toInt()
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}
