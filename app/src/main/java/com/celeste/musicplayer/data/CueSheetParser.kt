package com.celeste.musicplayer.data

import com.celeste.musicplayer.model.TrackItem
import java.io.File

/**
 * Ported from CelesteMusicPlayer Windows (`CueSheetParser.cs`).
 * Expands `.cue` sheet images (FLAC/WAV/APE/WV) into virtual split tracks with exact
 * `cueStartMs` and `cueEndMs` offsets for gapless Media3 ClippingConfiguration playback.
 */
object CueSheetParser {

    private val titleRegex = Regex("TITLE\\s+\"([^\"]+)\"", RegexOption.IGNORE_CASE)
    private val performerRegex = Regex("PERFORMER\\s+\"([^\"]+)\"", RegexOption.IGNORE_CASE)
    private val fileRegex = Regex("FILE\\s+\"([^\"]+)\"", RegexOption.IGNORE_CASE)
    private val remGenreRegex = Regex("REM\\s+GENRE\\s+(.+)", RegexOption.IGNORE_CASE)
    private val remDateRegex = Regex("REM\\s+DATE\\s+(\\d{4})", RegexOption.IGNORE_CASE)
    private val trackRegex = Regex("TRACK\\s+(\\d+)\\s+AUDIO", RegexOption.IGNORE_CASE)
    private val index01Regex = Regex("INDEX\\s+01\\s+(\\d{1,3}):(\\d{2}):(\\d{2})", RegexOption.IGNORE_CASE)

    private data class RawCueEntry(
        val trackNumber: Int,
        val title: String,
        val performer: String,
        val fileName: String,
        val startMs: Long,
    )

    fun expandCueFile(cueFile: File, parentImageTrack: TrackItem): List<TrackItem> {
        if (!cueFile.exists() || !cueFile.canRead()) return emptyList()
        val text = runCatching { cueFile.readText(Charsets.UTF_8) }.getOrNull() ?: return emptyList()

        var albumTitle = parentImageTrack.album.ifBlank { cueFile.nameWithoutExtension }
        var albumPerformer = parentImageTrack.displayArtist
        var genre = parentImageTrack.genre
        var year = parentImageTrack.year
        var currentFile = File(parentImageTrack.filePath).name

        var inTrack = false
        var currentTrackNum = 0
        var currentTrackTitle = ""
        var currentTrackPerformer = ""
        var currentStartMs = -1L

        val entries = mutableListOf<RawCueEntry>()

        fun flushTrack() {
            if (inTrack && currentStartMs >= 0L) {
                entries.add(
                    RawCueEntry(
                        trackNumber = currentTrackNum,
                        title = currentTrackTitle.ifBlank { "Track $currentTrackNum" },
                        performer = currentTrackPerformer.ifBlank { albumPerformer.ifBlank { "未知艺术家" } },
                        fileName = currentFile,
                        startMs = currentStartMs,
                    )
                )
            }
        }

        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            fileRegex.find(line)?.let {
                flushTrack()
                inTrack = false
                currentFile = it.groupValues[1]
                continue
            }

            trackRegex.find(line)?.let {
                flushTrack()
                inTrack = true
                currentTrackNum = it.groupValues[1].toIntOrNull() ?: (entries.size + 1)
                currentTrackTitle = ""
                currentTrackPerformer = ""
                currentStartMs = -1L
                continue
            }

            if (!inTrack) {
                titleRegex.find(line)?.let { albumTitle = it.groupValues[1] }
                performerRegex.find(line)?.let { albumPerformer = it.groupValues[1] }
                remGenreRegex.find(line)?.let { genre = it.groupValues[1].trim().trim('"') }
                remDateRegex.find(line)?.let { year = it.groupValues[1].toIntOrNull() ?: year }
            } else {
                titleRegex.find(line)?.let { currentTrackTitle = it.groupValues[1] }
                performerRegex.find(line)?.let { currentTrackPerformer = it.groupValues[1] }
                index01Regex.find(line)?.let { m ->
                    val mins = m.groupValues[1].toLongOrNull() ?: 0L
                    val secs = m.groupValues[2].toLongOrNull() ?: 0L
                    val frames = m.groupValues[3].toLongOrNull() ?: 0L // 75 CD frames per second
                    currentStartMs = mins * 60_000L + secs * 1_000L + (frames * 1_000L) / 75L
                }
            }
        }
        flushTrack()

        if (entries.isEmpty()) return emptyList()

        return entries.mapIndexed { idx, entry ->
            val next = entries.getOrNull(idx + 1)
            val endMs = if (next != null && next.fileName.equals(entry.fileName, ignoreCase = true)) {
                next.startMs
            } else {
                parentImageTrack.durationMs
            }
            val duration = (endMs - entry.startMs).coerceAtLeast(0L)
            parentImageTrack.copy(
                id = "${parentImageTrack.id}_cue_${entry.trackNumber}",
                title = entry.title,
                artist = entry.performer,
                album = albumTitle,
                albumArtist = albumPerformer,
                trackNumber = entry.trackNumber,
                genre = genre,
                year = year,
                durationMs = duration,
                cueStartMs = entry.startMs,
                cueEndMs = if (endMs > entry.startMs) endMs else 0L,
            )
        }
    }
}
