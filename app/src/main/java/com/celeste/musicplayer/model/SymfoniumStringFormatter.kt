package com.celeste.musicplayer.model

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Kotlin port of CelesteMusicPlayer's Symfonium dynamic quality string & conditional template engine
 * (`symfonium_template.dart`). Zero external dependencies, safe fallback on malformed templates.
 *
 * Supports:
 * - `%var%` variable substitution
 * - `{%|condition% text}` conditional blocks (==, !=, >=, <=, >, <, +=, -=, &&, ||)
 * - `{optional %var% text}` optional blocks omitted when all referenced variables are empty
 */
object SymfoniumStringFormatter {

    private val aliases = mapOf(
        "album.title.raw" to "album",
        "cleantitle" to "title",
        "albumartist" to "artist",
        "player.position" to "position",
        "player.duration" to "duration",
        "player.remaining" to "remaining",
    )

    private val tokenPattern = Regex("%([^%{}]+)%")
    private val comparePattern = Regex("^(.+?)\\s*(==|!=|>=|<=|>|<|\\+=|-=)\\s*(.*)$")

    fun format(template: String, vars: Map<String, Any?>): String {
        val lookup = HashMap<String, String>(vars.size)
        for ((key, value) in vars) {
            val lower = key.lowercase(Locale.ROOT)
            lookup[lower] = stringify(lower, value)
        }
        return runCatching {
            cleanup(render(template, lookup))
        }.getOrElse {
            cleanup(template.replace("{", "").replace("}", ""))
        }
    }

    private fun stringify(key: String, value: Any?): String {
        if (value == null) return ""
        if (key.endsWith("samplerate")) {
            val rate = value.toString().toDoubleOrNull()
            if (rate != null) {
                if (rate <= 0.0) return ""
                val khz = if (rate >= 1000.0) rate / 1000.0 else rate
                return if (khz == khz.roundToInt().toDouble()) {
                    khz.roundToInt().toString()
                } else {
                    String.format(Locale.US, "%.1f", khz)
                }
            }
        }
        if (value is Number) {
            val d = value.toDouble()
            if (d == 0.0 && (key.endsWith("bits") || key.endsWith("bitrate"))) return ""
            return if (d == d.roundToInt().toDouble()) d.roundToInt().toString() else value.toString()
        }
        return value.toString()
    }

    private fun resolve(name: String, lookup: Map<String, String>): String {
        var key = name.trim().lowercase(Locale.ROOT)
        lookup[key]?.let { return it }
        key = aliases[key] ?: key
        lookup[key]?.let { return it }
        if (key.startsWith("format.")) {
            return lookup[key.removePrefix("format.")] ?: ""
        }
        return lookup["format.$key"] ?: ""
    }

    private fun matchingBrace(src: String, start: Int): Int {
        var depth = 0
        for (i in start until src.length) {
            when (src[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return i
                }
            }
        }
        return -1
    }

    private fun render(src: String, lookup: Map<String, String>): String {
        val out = StringBuilder()
        var index = 0
        while (index < src.length) {
            if (src[index] == '{') {
                val end = matchingBrace(src, index)
                if (end < 0) {
                    out.append(substitute(src.substring(index + 1), lookup))
                    break
                }
                out.append(renderBlock(src.substring(index + 1, end), lookup))
                index = end + 1
            } else {
                val next = src.indexOf('{', index)
                val chunk = if (next < 0) src.substring(index) else src.substring(index, next)
                out.append(substitute(chunk, lookup))
                index = if (next < 0) src.length else next
            }
        }
        return out.toString()
    }

    private fun renderBlock(content: String, lookup: Map<String, String>): String {
        if (content.startsWith("%|")) {
            val condEnd = content.indexOf('%', 2)
            if (condEnd < 0) return substitute(content, lookup)
            val condExpr = content.substring(2, condEnd)
            if (!evalCondition(condExpr, lookup)) return ""
            return render(content.substring(condEnd + 1), lookup)
        }

        val tokens = tokenPattern.findAll(content).toList()
        if (tokens.isNotEmpty()) {
            val hasAnyValue = tokens.any { resolve(it.groupValues[1], lookup).isNotBlank() }
            if (!hasAnyValue) return ""
        }
        return render(content, lookup)
    }

    private fun substitute(src: String, lookup: Map<String, String>): String {
        return tokenPattern.replace(src) { match ->
            resolve(match.groupValues[1], lookup)
        }
    }

    private fun evalCondition(expr: String, lookup: Map<String, String>): Boolean {
        if (expr.contains("||")) {
            return expr.split("||").any { evalCondition(it.trim(), lookup) }
        }
        if (expr.contains("&&")) {
            return expr.split("&&").all { evalCondition(it.trim(), lookup) }
        }
        val match = comparePattern.matchEntire(expr.trim())
        if (match == null) {
            return resolve(expr, lookup).isNotBlank()
        }
        val leftVal = resolve(match.groupValues[1], lookup)
        val op = match.groupValues[2]
        val rightVal = match.groupValues[3].trim().trim('"')
        val leftNum = leftVal.toDoubleOrNull()
        val rightNum = rightVal.toDoubleOrNull()

        return when (op) {
            "==" -> leftVal.equals(rightVal, ignoreCase = true)
            "!=" -> !leftVal.equals(rightVal, ignoreCase = true)
            "+=" -> leftVal.contains(rightVal, ignoreCase = true)
            "-=" -> !leftVal.contains(rightVal, ignoreCase = true)
            ">" -> leftNum != null && rightNum != null && leftNum > rightNum
            ">=" -> leftNum != null && rightNum != null && leftNum >= rightNum
            "<" -> leftNum != null && rightNum != null && leftNum < rightNum
            "<=" -> leftNum != null && rightNum != null && leftNum <= rightNum
            else -> false
        }
    }

    private fun cleanup(text: String): String {
        return text
            .replace(Regex("\\s+"), " ")
            .replace(Regex("^\\s*[·/|,-]+\\s*"), "")
            .replace(Regex("\\s*[·/|,-]+\\s*$"), "")
            .trim()
    }
}
