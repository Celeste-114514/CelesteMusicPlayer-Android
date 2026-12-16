package com.celeste.musicplayer.lyrics

import java.io.File

/**
 * Ported from CelesteMusicPlayer Windows (`LyricsLoader.cs`).
 * Supports standard LRC timestamps, dual-line translations (duplicate timestamp),
 * word-by-word `<mm:ss.xx>` karaoke timing, and companion `.romaji.lrc` / `.romanized.lrc` files.
 */
data class LyricLine(
    val timeMs: Long,
    val text: String,
    val translation: String? = null,
    val romanization: String? = null,
)

object LyricsLoader {

    private val lineTimeRegex = Regex("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?]")
    private val inlineWordTagRegex = Regex("<\\d{1,2}:\\d{2}(?:\\.\\d{1,3})?>")

    fun loadForAudioPath(audioPath: String): List<LyricLine> {
        if (audioPath.isBlank()) return emptyList()
        val audioFile = File(audioPath)
        val parent = audioFile.parentFile ?: return emptyList()
        val baseName = audioFile.nameWithoutExtension

        val lrcFile = File(parent, "$baseName.lrc")
        if (!lrcFile.exists() || !lrcFile.canRead()) return emptyList()

        val rawText = runCatching { lrcFile.readText(Charsets.UTF_8) }.getOrNull() ?: return emptyList()
        val lines = parseLrc(rawText)
        if (lines.isEmpty()) return emptyList()

        // Optional companion romanization (.romaji.lrc / .romanized.lrc)
        val romajiFile = listOf("$baseName.romaji.lrc", "$baseName.romanized.lrc")
            .map { File(parent, it) }
            .firstOrNull { it.exists() && it.canRead() }

        return if (romajiFile != null) {
            val romajiLines = runCatching { parseLrc(romajiFile.readText(Charsets.UTF_8)) }
                .getOrDefault(emptyList())
            attachRomanization(lines, romajiLines)
        } else {
            lines
        }
    }

    fun parseLrc(content: String): List<LyricLine> {
        val rawEntries = mutableListOf<Pair<Long, String>>()
        for (rawLine in content.lineSequence()) {
            val matches = lineTimeRegex.findAll(rawLine).toList()
            if (matches.isEmpty()) continue
            val cleanText = rawLine
                .replace(lineTimeRegex, "")
                .replace(inlineWordTagRegex, "")
                .trim()
            if (cleanText.isEmpty()) continue

            for (match in matches) {
                val minutes = match.groupValues[1].toLongOrNull() ?: 0L
                val seconds = match.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = match.groupValues[3]
                val millis = when (fracRaw.length) {
                    3 -> fracRaw.toLongOrNull() ?: 0L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    else -> 0L
                }
                val totalMs = minutes * 60_000L + seconds * 1_000L + millis
                rawEntries.add(totalMs to cleanText)
            }
        }

        if (rawEntries.isEmpty()) return emptyList()

        // Merge same-timestamp bilingual lines into primary text + translation
        val grouped = LinkedHashMap<Long, MutableList<String>>()
        for ((timeMs, text) in rawEntries.sortedBy { it.first }) {
            grouped.getOrPut(timeMs) { mutableListOf() }.add(text)
        }

        return grouped.map { (timeMs, texts) ->
            LyricLine(
                timeMs = timeMs,
                text = texts.first(),
                translation = texts.getOrNull(1),
            )
        }.sortedBy { it.timeMs }
    }

    fun activeLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var active = -1
        for (i in lines.indices) {
            if (positionMs + 150L >= lines[i].timeMs) {
                active = i
            } else {
                break
            }
        }
        return active
    }

    private fun attachRomanization(
        base: List<LyricLine>,
        romaji: List<LyricLine>,
    ): List<LyricLine> {
        if (romaji.isEmpty()) return base
        val romajiByTime = romaji.associateBy { it.timeMs }
        return base.map { line ->
            val match = romajiByTime[line.timeMs]
                ?: romaji.firstOrNull { kotlin.math.abs(it.timeMs - line.timeMs) <= 350L }
            if (match != null) line.copy(romanization = match.text) else line
        }
    }
}
