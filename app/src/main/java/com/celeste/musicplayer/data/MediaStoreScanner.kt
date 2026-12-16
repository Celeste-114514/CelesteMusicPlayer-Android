package com.celeste.musicplayer.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.celeste.musicplayer.model.TrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Scans local Android device audio via MediaStore, automatically expands companion `.cue` sheets
 * into split tracks, and probes hardware sample rate / bit depth on demand.
 */
class MediaStoreScanner(private val context: Context) {

    suspend fun scanDeviceAudio(existingById: Map<String, TrackItem>): List<TrackItem> =
        withContext(Dispatchers.IO) {
            val rawTracks = mutableListOf<TrackItem>()
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }

            val projection = buildList {
                add(MediaStore.Audio.Media._ID)
                add(MediaStore.Audio.Media.TITLE)
                add(MediaStore.Audio.Media.ARTIST)
                add(MediaStore.Audio.Media.ALBUM)
                add(MediaStore.Audio.Media.ALBUM_ID)
                add(MediaStore.Audio.Media.DURATION)
                add(MediaStore.Audio.Media.TRACK)
                add(MediaStore.Audio.Media.YEAR)
                add(MediaStore.Audio.Media.DATE_ADDED)
                add(MediaStore.Audio.Media.SIZE)
                add(MediaStore.Audio.Media.MIME_TYPE)
                add(MediaStore.Audio.Media.DATA)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    add(MediaStore.Audio.Media.ALBUM_ARTIST)
                    add(MediaStore.Audio.Media.BITRATE)
                    add(MediaStore.Audio.Media.GENRE)
                }
            }.toTypedArray()

            val selection =
                "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 5000"
            val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val albumArtistCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ARTIST)
                } else -1
                val bitrateCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
                } else -1
                val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
                } else -1

                val artworkBaseUri = Uri.parse("content://media/external/audio/albumart")

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val idStr = id.toString()
                    val prev = existingById[idStr]
                    val contentUri = ContentUris.withAppendedId(collection, id).toString()
                    val albumId = cursor.getLong(albumIdCol)
                    val albumArtUri = if (albumId > 0) {
                        ContentUris.withAppendedId(artworkBaseUri, albumId).toString()
                    } else ""

                    val rawTrack = cursor.getInt(trackCol)
                    val discNumber = if (rawTrack >= 1000) rawTrack / 1000 else 1
                    val trackNumber = if (rawTrack >= 1000) rawTrack % 1000 else rawTrack

                    val filePath = cursor.getString(dataCol).orEmpty()
                    val folderPath = File(filePath).parent.orEmpty()
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val codec = inferCodec(mime, filePath)
                    val bitrate = if (bitrateCol >= 0) cursor.getInt(bitrateCol) else 0
                    val albumArtist = if (albumArtistCol >= 0) cursor.getString(albumArtistCol).orEmpty() else ""
                    val genre = if (genreCol >= 0) cursor.getString(genreCol).orEmpty() else ""

                    val baseTrack = TrackItem(
                        id = idStr,
                        contentUri = contentUri,
                        albumArtUri = albumArtUri,
                        title = cursor.getString(titleCol).orEmpty().ifBlank { "未知曲目" },
                        artist = cursor.getString(artistCol).orEmpty().ifBlank { "未知艺术家" },
                        album = cursor.getString(albumCol).orEmpty().ifBlank { "未知专辑" },
                        albumArtist = albumArtist,
                        durationMs = cursor.getLong(durationCol),
                        trackNumber = trackNumber,
                        discNumber = discNumber,
                        year = cursor.getInt(yearCol),
                        genre = genre,
                        filePath = filePath,
                        folderPath = folderPath,
                        codec = codec,
                        bits = prev?.bits ?: 0,
                        sampleRate = prev?.sampleRate ?: 0,
                        bitrate = if (bitrate > 0) bitrate else (prev?.bitrate ?: 0),
                        isFavorite = prev?.isFavorite ?: false,
                        rating = prev?.rating ?: 0,
                        playCount = prev?.playCount ?: 0,
                        lastPlayedMs = prev?.lastPlayedMs ?: 0L,
                        dateAddedSec = cursor.getLong(dateAddedCol),
                        sizeBytes = cursor.getLong(sizeCol),
                        sourceId = "local",
                        sourceName = "本地设备",
                    )

                    // Check for companion `.cue` sheet (same stem as audio image file)
                    val cueTracks = tryExpandCue(baseTrack, existingById)
                    if (cueTracks.isNotEmpty()) {
                        rawTracks.addAll(cueTracks)
                    } else {
                        rawTracks.add(baseTrack)
                    }
                }
            }

            rawTracks
        }

    private fun tryExpandCue(
        baseTrack: TrackItem,
        existingById: Map<String, TrackItem>,
    ): List<TrackItem> {
        if (baseTrack.filePath.isBlank()) return emptyList()
        val audioFile = File(baseTrack.filePath)
        val parent = audioFile.parentFile ?: return emptyList()
        val cueFile = File(parent, "${audioFile.nameWithoutExtension}.cue")
        if (!cueFile.exists() || !cueFile.canRead()) return emptyList()

        return CueSheetParser.expandCueFile(cueFile, baseTrack).map { split ->
            val prev = existingById[split.id]
            if (prev != null) {
                split.copy(
                    isFavorite = prev.isFavorite,
                    rating = prev.rating,
                    playCount = prev.playCount,
                    lastPlayedMs = prev.lastPlayedMs,
                )
            } else {
                split
            }
        }
    }

    suspend fun probeAudioDetails(track: TrackItem): TrackItem = withContext(Dispatchers.IO) {
        if (!track.isLocal) return@withContext track
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, Uri.parse(track.contentUri))
            val sampleRate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()
                    ?: track.sampleRate
            } else {
                track.sampleRate
            }
            val bits = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITS_PER_SAMPLE)?.toIntOrNull()
                    ?: track.bits
            } else {
                track.bits
            }
            val bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()
                ?: track.bitrate
            track.copy(
                sampleRate = sampleRate,
                bits = bits,
                bitrate = bitrate,
            )
        } catch (_: Throwable) {
            track
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun inferCodec(mimeType: String, filePath: String): String {
        val ext = filePath.substringAfterLast('.', "").uppercase()
        if (ext in setOf("FLAC", "WAV", "ALAC", "APE", "DSF", "DFF", "OPUS", "OGG", "MP3", "M4A", "AAC", "AIFF", "WV")) {
            return ext
        }
        return when {
            mimeType.contains("flac", ignoreCase = true) -> "FLAC"
            mimeType.contains("wav", ignoreCase = true) -> "WAV"
            mimeType.contains("opus", ignoreCase = true) -> "OPUS"
            mimeType.contains("ogg", ignoreCase = true) -> "OGG"
            mimeType.contains("mpeg", ignoreCase = true) -> "MP3"
            mimeType.contains("mp4", ignoreCase = true) || mimeType.contains("aac", ignoreCase = true) -> "AAC"
            else -> ext
        }
    }
}
