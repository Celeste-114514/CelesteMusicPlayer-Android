package com.celeste.musicplayer.data

import android.util.Base64
import com.celeste.musicplayer.model.NetworkProtocol
import com.celeste.musicplayer.model.NetworkSourceConfig
import com.celeste.musicplayer.model.TrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Multi-protocol network library client supporting WebDAV (PROPFIND), Subsonic/Navidrome REST API,
 * and Jellyfin/Emby HTTP API — matching CelesteMusicPlayer Windows' NetworkLibraryService.
 */
class NetworkLibraryClient {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun testConnection(config: NetworkSourceConfig): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            when (config.protocol) {
                NetworkProtocol.WEBDAV -> testWebDav(config)
                NetworkProtocol.SUBSONIC -> testSubsonic(config)
                NetworkProtocol.JELLYFIN -> testJellyfin(config)
            }
        }
    }

    suspend fun syncSourceTracks(config: NetworkSourceConfig): Result<List<TrackItem>> = withContext(Dispatchers.IO) {
        runCatching {
            when (config.protocol) {
                NetworkProtocol.WEBDAV -> scanWebDavRecursive(config, config.rootPath, depth = 0)
                NetworkProtocol.SUBSONIC -> fetchSubsonicTracks(config)
                NetworkProtocol.JELLYFIN -> fetchJellyfinTracks(config)
            }
        }
    }

    private fun basicAuthHeader(user: String, pass: String): String {
        val raw = "$user:$pass".toByteArray(Charsets.UTF_8)
        return "Basic " + Base64.encodeToString(raw, Base64.NO_WRAP)
    }

    private fun testWebDav(config: NetworkSourceConfig): String {
        val url = joinUrl(config.baseUrl, config.rootPath)
        val req = Request.Builder()
            .url(url)
            .method("PROPFIND", "".toRequestBody("application/xml".toMediaType()))
            .header("Depth", "0")
            .apply {
                if (config.username.isNotBlank()) {
                    header("Authorization", basicAuthHeader(config.username, config.passwordOrToken))
                }
            }
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful && resp.code != 207) {
                error("WebDAV 响应错误：HTTP ${resp.code}")
            }
            return "WebDAV 连接成功 (HTTP ${resp.code})"
        }
    }

    private fun scanWebDavRecursive(
        config: NetworkSourceConfig,
        relativePath: String,
        depth: Int,
    ): List<TrackItem> {
        if (depth > 3) return emptyList()
        val url = joinUrl(config.baseUrl, relativePath)
        val auth = if (config.username.isNotBlank()) basicAuthHeader(config.username, config.passwordOrToken) else ""
        val req = Request.Builder()
            .url(url)
            .method("PROPFIND", "".toRequestBody("application/xml".toMediaType()))
            .header("Depth", "1")
            .apply { if (auth.isNotEmpty()) header("Authorization", auth) }
            .build()

        val xml = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful && resp.code != 207) {
                error("WebDAV 列表读取失败：HTTP ${resp.code}")
            }
            resp.body?.string().orEmpty()
        }

        val hrefRegex = Regex("""<[^:>]*:?href[^>]*>([^<]+)</[^:>]*:?href>""", RegexOption.IGNORE_CASE)
        val found = mutableListOf<TrackItem>()
        val subDirs = mutableListOf<String>()

        val baseOrigin = config.baseUrl.trimEnd('/')
        val currentNormalized = url.trimEnd('/')

        for (match in hrefRegex.findAll(xml)) {
            val href = match.groupValues[1].trim()
            val fullUrl = when {
                href.startsWith("http://", true) || href.startsWith("https://", true) -> href
                href.startsWith("/") -> {
                    val schemeEnd = baseOrigin.indexOf("://")
                    val hostEnd = baseOrigin.indexOf('/', schemeEnd + 3)
                    val origin = if (hostEnd > 0) baseOrigin.substring(0, hostEnd) else baseOrigin
                    origin + href
                }
                else -> joinUrl(url, href)
            }

            if (fullUrl.trimEnd('/').equals(currentNormalized, ignoreCase = true)) continue

            if (href.endsWith("/")) {
                subDirs.add(fullUrl.removePrefix(baseOrigin))
                continue
            }

            val decodedName = runCatching {
                URLDecoder.decode(fullUrl.substringAfterLast('/'), "UTF-8")
            }.getOrElse { fullUrl.substringAfterLast('/') }

            val ext = decodedName.substringAfterLast('.', "").uppercase()
            if (ext !in AUDIO_EXTENSIONS) continue

            val stem = decodedName.substringBeforeLast('.')
            val parts = stem.split(" - ", limit = 2)
            val artist = if (parts.size == 2) parts[0].trim() else config.name
            val title = if (parts.size == 2) parts[1].trim() else stem
            val folderName = runCatching {
                URLDecoder.decode(fullUrl.substringBeforeLast('/').substringAfterLast('/'), "UTF-8")
            }.getOrDefault(config.name)

            found.add(
                TrackItem(
                    id = "webdav_${config.id}_${fullUrl.hashCode()}",
                    contentUri = fullUrl,
                    title = title,
                    artist = artist,
                    album = folderName.ifBlank { config.name },
                    codec = ext,
                    filePath = fullUrl,
                    folderPath = "${config.name}/$folderName",
                    sourceId = config.id,
                    sourceName = config.name,
                    authHeader = auth,
                    dateAddedSec = System.currentTimeMillis() / 1000L,
                )
            )
        }

        for (sub in subDirs.take(12)) {
            found.addAll(runCatching { scanWebDavRecursive(config, sub, depth + 1) }.getOrDefault(emptyList()))
        }
        return found
    }

    private fun testSubsonic(config: NetworkSourceConfig): String {
        val url = subsonicUrl(config, "ping")
        val req = Request.Builder().url(url).get().build()
        httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful || !body.contains("\"status\":\"ok\"")) {
                error("Subsonic 鉴权失败或服务不可达")
            }
            return "Subsonic / Navidrome 连接成功"
        }
    }

    private fun fetchSubsonicTracks(config: NetworkSourceConfig): List<TrackItem> {
        val url = subsonicUrl(config, "search3", "&query=&songCount=500&albumCount=0&artistCount=0")
        val req = Request.Builder().url(url).get().build()
        val body = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Subsonic 拉取曲目失败：HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }

        val root = JSONObject(body).optJSONObject("subsonic-response")
            ?.optJSONObject("searchResult3") ?: return emptyList()
        val songs = root.optJSONArray("song") ?: return emptyList()
        val results = mutableListOf<TrackItem>()

        for (i in 0 until songs.length()) {
            val s = songs.getJSONObject(i)
            val songId = s.optString("id")
            val coverId = s.optString("coverArt")
            val streamUri = subsonicUrl(config, "stream", "&id=${enc(songId)}")
            val artUri = if (coverId.isNotBlank()) subsonicUrl(config, "getCoverArt", "&id=${enc(coverId)}&size=512") else ""
            results.add(
                TrackItem(
                    id = "subsonic_${config.id}_$songId",
                    contentUri = streamUri,
                    albumArtUri = artUri,
                    title = s.optString("title", "未知曲目"),
                    artist = s.optString("artist", "未知艺术家"),
                    album = s.optString("album", "未知专辑"),
                    albumArtist = s.optString("artist", ""),
                    durationMs = s.optLong("duration", 0L) * 1000L,
                    trackNumber = s.optInt("track", 0),
                    discNumber = s.optInt("discNumber", 1),
                    year = s.optInt("year", 0),
                    genre = s.optString("genre", ""),
                    codec = s.optString("suffix", "").uppercase(),
                    bitrate = s.optInt("bitRate", 0),
                    sampleRate = s.optInt("samplingRate", 0),
                    bits = s.optInt("bitDepth", 0),
                    sizeBytes = s.optLong("size", 0L),
                    sourceId = config.id,
                    sourceName = config.name,
                    folderPath = config.name,
                    dateAddedSec = System.currentTimeMillis() / 1000L,
                )
            )
        }
        return results
    }

    private fun testJellyfin(config: NetworkSourceConfig): String {
        val url = "${config.baseUrl.trimEnd('/')}/System/Info/Public"
        val req = Request.Builder()
            .url(url)
            .header("X-Emby-Token", config.passwordOrToken)
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Jellyfin 连接失败：HTTP ${resp.code}")
            val name = runCatching { JSONObject(resp.body?.string().orEmpty()).optString("ServerName") }.getOrDefault("")
            return "Jellyfin 连接成功${if (name.isNotBlank()) " ($name)" else ""}"
        }
    }

    private fun fetchJellyfinTracks(config: NetworkSourceConfig): List<TrackItem> {
        val base = config.baseUrl.trimEnd('/')
        val url = "$base/Items?IncludeItemTypes=Audio&Recursive=true&Limit=500&Fields=Genres,MediaSources"
        val req = Request.Builder()
            .url(url)
            .header("X-Emby-Token", config.passwordOrToken)
            .get()
            .build()

        val body = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Jellyfin 拉取曲目失败：HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }

        val items = JSONObject(body).optJSONArray("Items") ?: return emptyList()
        val results = mutableListOf<TrackItem>()

        for (i in 0 until items.length()) {
            val item = items.getJSONObject(i)
            val id = item.optString("Id")
            val streamUri = "$base/Audio/$id/universal?api_key=${enc(config.passwordOrToken)}&Container=flac,mp3,aac,wav,opus"
            val artUri = "$base/Items/$id/Images/Primary?maxWidth=512"
            val artistsArr = item.optJSONArray("Artists")
            val artist = if (artistsArr != null && artistsArr.length() > 0) artistsArr.optString(0) else "未知艺术家"
            val genresArr = item.optJSONArray("Genres")
            val genre = if (genresArr != null && genresArr.length() > 0) genresArr.optString(0) else ""
            val runTimeTicks = item.optLong("RunTimeTicks", 0L)

            results.add(
                TrackItem(
                    id = "jellyfin_${config.id}_$id",
                    contentUri = streamUri,
                    albumArtUri = artUri,
                    title = item.optString("Name", "未知曲目"),
                    artist = artist,
                    album = item.optString("Album", "未知专辑"),
                    albumArtist = item.optString("AlbumArtist", artist),
                    durationMs = runTimeTicks / 10_000L,
                    trackNumber = item.optInt("IndexNumber", 0),
                    discNumber = item.optInt("ParentIndexNumber", 1),
                    year = item.optInt("ProductionYear", 0),
                    genre = genre,
                    sourceId = config.id,
                    sourceName = config.name,
                    folderPath = config.name,
                    dateAddedSec = System.currentTimeMillis() / 1000L,
                )
            )
        }
        return results
    }

    private fun subsonicUrl(config: NetworkSourceConfig, endpoint: String, extra: String = ""): String {
        val base = config.baseUrl.trimEnd('/')
        return "$base/rest/$endpoint.view?u=${enc(config.username)}&p=${enc(config.passwordOrToken)}&v=1.16.1&c=CelesteMusicAndroid&f=json$extra"
    }

    private fun joinUrl(base: String, path: String): String {
        val b = base.trimEnd('/')
        val p = path.trimStart('/')
        return if (p.isEmpty()) "$b/" else "$b/$p"
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    companion object {
        private val AUDIO_EXTENSIONS = setOf(
            "FLAC", "WAV", "ALAC", "APE", "WV", "TTA", "MP3", "AAC", "M4A", "OGG", "OPUS", "DSF", "DFF"
        )
    }
}
