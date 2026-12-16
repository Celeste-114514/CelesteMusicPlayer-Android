package com.celeste.musicplayer.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

data class SymfoniumParseResult(
    val ok: Boolean,
    val format: String, // "symfonium" | "celeste" | "invalid"
    val profile: UiProfile,
    val name: String,
    val version: String,
    val mappedCount: Int,
    val notes: List<String> = emptyList(),
    val error: String? = null,
)

/**
 * Bidirectional Symfonium v14–v16 & Celeste Native JSON appearance engine in pure Kotlin.
 * Supports:
 * - Signed 32-bit ARGB integers (e.g. -1956056), `#AARRGGBB`, and `0xAARRGGBB` hex colors
 * - Nested `style` JSON (`a`, `i`, `d` sections)
 * - `SOLID` / `BLUR` / `GLASS` surface effects, `navigation.inverted.position` (Symphi double capsule)
 * - `library.page.configuration`, `now.playing.page.configuration` (v0 & v1), and `lyrics.appearance` (v15 & v16)
 */
object SymfoniumStyleParser {

    private val lenientJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
        prettyPrint = true
    }

    fun decodeSymfoniumColor(element: JsonElement?, ignoreTransparent: Boolean = false): Long? {
        val prim = element as? JsonPrimitive ?: return null
        if (!prim.isString) {
            val signed = prim.longOrNull ?: return null
            val unsigned = signed and 0xFFFFFFFFL
            if (ignoreTransparent && (unsigned and 0xFF000000L) == 0L && unsigned != 0L) return null
            return if ((unsigned and 0xFF000000L) == 0L) (0xFF000000L or unsigned) else unsigned
        }
        val raw = prim.contentOrNull?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val cleaned = when {
            raw.startsWith("#") -> raw.substring(1)
            raw.startsWith("0x", ignoreCase = true) -> raw.substring(2)
            else -> raw
        }
        val parsed = cleaned.toLongOrNull(16) ?: return null
        if (cleaned.length == 8 && ignoreTransparent && (parsed and 0xFF000000L) == 0L) return null
        return if (cleaned.length <= 6) (0xFF000000L or parsed) else (parsed and 0xFFFFFFFFL)
    }

    private fun parseNestedObject(raw: String?): JsonObject? {
        if (raw.isNullOrBlank()) return null
        return runCatching { lenientJson.parseToJsonElement(raw).jsonObject }.getOrNull()
    }

    fun parse(rawText: String, baseProfile: UiProfile = UiProfile()): SymfoniumParseResult {
        val root = runCatching { lenientJson.parseToJsonElement(rawText).jsonObject }.getOrNull()
            ?: return SymfoniumParseResult(
                ok = false,
                format = "invalid",
                profile = baseProfile,
                name = "",
                version = "",
                mappedCount = 0,
                error = "无法解析 JSON，请确认文件内容完整",
            )

        // 1. Check Symfonium full_application_style schema (`style` string or object)
        val styleElement = root["style"]
        val styleObj: JsonObject? = when (styleElement) {
            is JsonObject -> styleElement
            is JsonPrimitive -> parseNestedObject(styleElement.contentOrNull)
            else -> null
        }

        if (styleObj != null && (styleObj.containsKey("a") || styleObj.containsKey("d") || styleObj.containsKey("i"))) {
            return parseSymfoniumObject(root, styleObj, baseProfile)
        }

        // 2. Fallback: Celeste Native UiProfile JSON
        val celesteProfile = runCatching { lenientJson.decodeFromString<UiProfile>(rawText) }.getOrNull()
        if (celesteProfile != null) {
            return SymfoniumParseResult(
                ok = true,
                format = "celeste",
                profile = celesteProfile,
                name = celesteProfile.sourceAppName.ifBlank { "Celeste 方案" },
                version = "Celeste Native",
                mappedCount = 12,
                notes = listOf("已识别为 Celeste 原生 JSON 配置并完整还原"),
            )
        }

        return SymfoniumParseResult(
            ok = false,
            format = "invalid",
            profile = baseProfile,
            name = "",
            version = "",
            mappedCount = 0,
            error = "未检测到 Symfonium (style) 或 Celeste 外观字段",
        )
    }

    private fun parseSymfoniumObject(
        root: JsonObject,
        styleObj: JsonObject,
        base: UiProfile,
    ): SymfoniumParseResult {
        val aMap = styleObj["a"] as? JsonObject ?: JsonObject(emptyMap())
        val dMap = styleObj["d"] as? JsonObject ?: JsonObject(emptyMap())
        val notes = mutableListOf<String>()
        var mapped = 0

        val name = root["name"]?.jsonPrimitive?.contentOrNull
            ?: root["id"]?.jsonPrimitive?.contentOrNull
            ?: "Symfonium 导入方案"
        val version = root["version"]?.jsonPrimitive?.contentOrNull ?: "v16"

        var themeMode = base.themeMode
        var colorSource = base.colorSource
        var seedColor = base.seedColorValue
        var material = base.surfaceMaterial
        var motion = base.motionStyle
        var floatingCapsule = false
        var bottomCompact = false
        var navPill = true
        var cornerRadius = base.cardCornerRadiusDp
        var portraitCols = base.libraryPortraitCols
        var npStyle = base.nowPlayingStyle
        var npBg = base.nowPlayingBg
        var seekBar = base.seekBarStyle
        var coverScale = base.coverPlayingScale
        var lyricsSizeSp = base.lyricsFontSizeSp
        var lyricsWeight = base.lyricsFontWeight
        var lyricsCenter = base.lyricsAlignCenter
        var lyricsFade = base.lyricsFadeDistant
        var lyricsGlow = base.lyricsGlowActive

        // Theme mode
        val appTheme = dMap["application.theme"]?.jsonPrimitive?.contentOrNull?.lowercase()
        if (appTheme != null) {
            mapped++
            themeMode = when {
                "black" in appTheme || "amoled" in appTheme -> ThemeModeChoice.AMOLED
                "light" in appTheme -> ThemeModeChoice.LIGHT
                "dark" in appTheme -> ThemeModeChoice.DARK
                else -> ThemeModeChoice.SYSTEM
            }
        }

        var customBgArgb: Long? = null
        var customRailArgb: Long? = null
        var customSurfaceArgb: Long? = null
        var customTonalArgb: Long? = null
        var customOnBgArgb: Long? = null

        // Custom Material Theme & Accent Color (supports schemes.dark/light & top-level)
        val customThemeObj = parseNestedObject(aMap["custom.material.theme"]?.jsonPrimitive?.contentOrNull)
            ?: parseNestedObject(dMap["custom.material.theme"]?.jsonPrimitive?.contentOrNull)
        val schemesObj = customThemeObj?.get("schemes") as? JsonObject
        val darkBucket = (schemesObj?.get("dark") as? JsonObject) ?: customThemeObj

        if (darkBucket != null) {
            val rawBg = decodeSymfoniumColor(darkBucket["background"], ignoreTransparent = true)
            val rawSurface = decodeSymfoniumColor(darkBucket["surface"], ignoreTransparent = true)
            val isDefaultM3Bg = rawBg == 0xFF141218L || rawBg == 0xFFFEF7FFL
            customBgArgb = if (rawSurface != null && (rawBg == null || isDefaultM3Bg)) rawSurface else (rawBg ?: rawSurface)
            customRailArgb = decodeSymfoniumColor(darkBucket["surfaceContainerLow"], ignoreTransparent = true)
                ?: decodeSymfoniumColor(darkBucket["surfaceContainerLowest"], ignoreTransparent = true)
            customSurfaceArgb = decodeSymfoniumColor(darkBucket["surfaceContainer"], ignoreTransparent = true)
                ?: decodeSymfoniumColor(darkBucket["surfaceContainerHigh"], ignoreTransparent = true)
            customTonalArgb = decodeSymfoniumColor(darkBucket["primaryContainer"], ignoreTransparent = true)
                ?: decodeSymfoniumColor(darkBucket["secondaryContainer"], ignoreTransparent = true)
            customOnBgArgb = decodeSymfoniumColor(darkBucket["onSurface"], ignoreTransparent = true)
                ?: decodeSymfoniumColor(darkBucket["onBackground"], ignoreTransparent = true)
            if (customBgArgb != null) {
                mapped++
                notes += "已提取 Symfonium schemes.dark 真实画布与表面色板"
            }
        }

        val primaryColor = decodeSymfoniumColor(darkBucket?.get("primary"), ignoreTransparent = true)
            ?: decodeSymfoniumColor(customThemeObj?.get("primary"), ignoreTransparent = true)
            ?: decodeSymfoniumColor(dMap["theme.primary.color"])
            ?: decodeSymfoniumColor(aMap["theme.primary.color"])
        if (primaryColor != null) {
            mapped++
            seedColor = primaryColor
            colorSource = ColorSourceChoice.CUSTOM_SEED
        }

        val dynamicEnabled = dMap["dynamic.theme"]?.jsonPrimitive?.booleanOrNull
            ?: dMap["now.playing.dynamic.theme"]?.jsonPrimitive?.booleanOrNull
        if (dynamicEnabled == true) {
            mapped++
            colorSource = ColorSourceChoice.DYNAMIC_COVER
        }

        // Surface Effects (SOLID / BLUR / GLASS)
        val navEffectRaw = dMap["navigation.background.effect"]?.jsonPrimitive?.contentOrNull
        val topEffectRaw = dMap["top.bar.background.effect"]?.jsonPrimitive?.contentOrNull
        val effectBlob = listOfNotNull(navEffectRaw, topEffectRaw).joinToString(" ").uppercase()
        when {
            "GLASS" in effectBlob -> {
                mapped++
                material = SurfaceMaterialChoice.LIQUID_GLASS
                motion = MotionStyleChoice.BILI_SPRING
                notes += "检测到 GLASS 效果 → 启用 BiliPai 液态玻璃与弹簧动效"
            }
            "BLUR" in effectBlob -> {
                mapped++
                material = SurfaceMaterialChoice.FROSTED
                notes += "检测到 BLUR 效果 → 启用录音室磨砂材质"
            }
            "SOLID" in effectBlob -> {
                mapped++
                material = SurfaceMaterialChoice.SOLID_M3
            }
        }

        // Navigation & Symphi Double Capsule
        if (dMap["navigation.inverted.position"]?.jsonPrimitive?.booleanOrNull == true) {
            mapped++
            floatingCapsule = true
            bottomCompact = true
            notes += "检测到 navigation.inverted.position → 启用悬浮双胶囊底栏"
        }
        dMap["navigation.indicator.pill"]?.jsonPrimitive?.booleanOrNull?.let {
            mapped++
            navPill = it
        }
        dMap["navigation.compact"]?.jsonPrimitive?.booleanOrNull?.let {
            mapped++
            bottomCompact = it
        }

        // Library Page Configuration
        val libCfg = parseNestedObject(dMap["library.page.configuration"]?.jsonPrimitive?.contentOrNull)
        val cols = libCfg?.get("portraitColumns")?.jsonPrimitive?.intOrNull
            ?: libCfg?.get("gridColumnsPortrait")?.jsonPrimitive?.intOrNull
        if (cols != null && cols in 2..4) {
            mapped++
            portraitCols = cols
        }

        // Now Playing Configuration (v0 & v1)
        val npCfg = parseNestedObject(dMap["now.playing.page.configuration"]?.jsonPrimitive?.contentOrNull)
        if (npCfg != null) {
            mapped++
            val portraitNode = (npCfg["portrait"] as? JsonObject)
                ?: (npCfg["portraitConfiguration"] as? JsonObject)
                ?: npCfg
            val bgMode = portraitNode["backgroundMode"]?.jsonPrimitive?.contentOrNull
                ?: npCfg["backgroundMode"]?.jsonPrimitive?.contentOrNull
                ?: ""
            npBg = when {
                "BLACK" in bgMode.uppercase() || "PURE" in bgMode.uppercase() -> NowPlayingBgChoice.PURE_BLACK
                "GLOW" in bgMode.uppercase() -> NowPlayingBgChoice.GLOW
                "GRADIENT" in bgMode.uppercase() -> NowPlayingBgChoice.TOP_GRADIENT
                "BLUR" in bgMode.uppercase() -> NowPlayingBgChoice.COVER_BLUR
                else -> npBg
            }
            val radius = portraitNode["coverCornerRadius"]?.jsonPrimitive?.intOrNull
                ?: portraitNode["cornerRadius"]?.jsonPrimitive?.intOrNull
            if (radius != null && radius in 4..24) {
                cornerRadius = radius
            }
            val scale = portraitNode["coverScaleWhenPlaying"]?.jsonPrimitive?.doubleOrNull
            if (scale != null && scale in 0.9..1.15) {
                coverScale = (scale * 100).toInt().coerceIn(95, 110)
            }
            val npBlob = npCfg.toString().uppercase()
            when {
                "WAVE" in npBlob -> seekBar = SeekBarStyleChoice.WAVE_BARS
                "SQUIGGL" in npBlob -> seekBar = SeekBarStyleChoice.SQUIGGLY
                "CAPSULE" in npBlob || "THICK" in npBlob -> seekBar = SeekBarStyleChoice.CAPSULE
            }
        }

        // Match Now Playing skin hint from style name
        val lowerName = name.lowercase()
        npStyle = when {
            "apple" in lowerName -> NowPlayingStyle.APPLE_MUSIC
            "tidal" in lowerName -> NowPlayingStyle.TIDAL
            "samsung" in lowerName -> NowPlayingStyle.SAMSUNG_MUSIC
            "spotie" in lowerName || "spotify" in lowerName -> NowPlayingStyle.SPOTIE
            "qobuz" in lowerName -> NowPlayingStyle.QOBUZ
            "symphi" in lowerName || "capsule" in lowerName -> NowPlayingStyle.SYMPHI
            "stellar" in lowerName -> NowPlayingStyle.STELLAR_MATERIAL
            else -> npStyle
        }

        // Lyrics v16 (`lyrics.appearance`) & v15 fallbacks
        val lyricsObj = parseNestedObject(dMap["lyrics.appearance"]?.jsonPrimitive?.contentOrNull)
        if (lyricsObj != null) {
            mapped++
            lyricsObj["fontSize"]?.jsonPrimitive?.intOrNull?.let { lyricsSizeSp = it.coerceIn(16, 32) }
            lyricsObj["fontWeight"]?.jsonPrimitive?.intOrNull?.let { lyricsWeight = it.coerceIn(400, 900) }
            lyricsObj["center"]?.jsonPrimitive?.booleanOrNull?.let { lyricsCenter = it }
            lyricsObj["centered"]?.jsonPrimitive?.booleanOrNull?.let { lyricsCenter = it }
            lyricsObj["fadeDistantLines"]?.jsonPrimitive?.booleanOrNull?.let { lyricsFade = it }
            lyricsObj["glowLongSyllables"]?.jsonPrimitive?.booleanOrNull?.let { lyricsGlow = it }
            lyricsObj["glowActiveLine"]?.jsonPrimitive?.booleanOrNull?.let { lyricsGlow = it }
            notes += "已映射 Symfonium v16 歌词外观配置"
        } else {
            dMap["lyrics.font.size"]?.jsonPrimitive?.intOrNull?.let {
                mapped++
                lyricsSizeSp = it.coerceIn(16, 32)
            }
            dMap["lyrics.center"]?.jsonPrimitive?.booleanOrNull?.let {
                mapped++
                lyricsCenter = it
            }
        }

        val nextProfile = base.copy(
            activePresetId = "imported_${name.hashCode()}",
            sourceAppName = "$name ($version)",
            themeMode = themeMode,
            colorSource = colorSource,
            seedColorValue = seedColor,
            customBgArgb = customBgArgb,
            customRailArgb = customRailArgb,
            customSurfaceArgb = customSurfaceArgb,
            customTonalArgb = customTonalArgb,
            customOnBgArgb = customOnBgArgb,
            surfaceMaterial = material,
            motionStyle = motion,
            cardCornerRadiusDp = cornerRadius,
            floatingDoubleCapsule = floatingCapsule,
            bottomNavCompact = bottomCompact,
            navIndicatorPill = navPill,
            libraryPortraitCols = portraitCols,
            nowPlayingStyle = npStyle,
            nowPlayingBg = npBg,
            seekBarStyle = seekBar,
            coverPlayingScale = coverScale,
            lyricsFontSizeSp = lyricsSizeSp,
            lyricsFontWeight = lyricsWeight,
            lyricsAlignCenter = lyricsCenter,
            lyricsFadeDistant = lyricsFade,
            lyricsGlowActive = lyricsGlow,
        )

        return SymfoniumParseResult(
            ok = true,
            format = "symfonium",
            profile = nextProfile,
            name = name,
            version = version,
            mappedCount = mapped.coerceAtLeast(1),
            notes = notes.ifEmpty { listOf("已解析 Symfonium 外观方案：$name") },
        )
    }

    fun exportToSymfoniumJson(profile: UiProfile): String {
        val effectType = when (profile.surfaceMaterial) {
            SurfaceMaterialChoice.LIQUID_GLASS -> "GLASS"
            SurfaceMaterialChoice.FROSTED -> "BLUR"
            SurfaceMaterialChoice.SOLID_M3 -> "SOLID"
        }
        val themeStr = when (profile.themeMode) {
            ThemeModeChoice.AMOLED -> "auto_black"
            ThemeModeChoice.LIGHT -> "light"
            ThemeModeChoice.DARK -> "dark"
            ThemeModeChoice.SYSTEM -> "auto"
        }
        val hexSeed = String.format("#%08X", profile.seedColorValue and 0xFFFFFFFFL)

        val innerD = buildJsonObject {
            put("application.theme", themeStr)
            put("dynamic.theme", profile.colorSource == ColorSourceChoice.DYNAMIC_COVER)
            put("custom.material.theme", buildJsonObject {
                put("primary", hexSeed)
            }.toString())
            put("navigation.background.effect", buildJsonObject {
                put("type", effectType)
            }.toString())
            put("top.bar.background.effect", buildJsonObject {
                put("type", effectType)
            }.toString())
            put("navigation.inverted.position", profile.floatingDoubleCapsule)
            put("navigation.compact", profile.bottomNavCompact)
            put("navigation.indicator.pill", profile.navIndicatorPill)
            put("library.page.configuration", buildJsonObject {
                put("portraitColumns", profile.libraryPortraitCols)
            }.toString())
            put("now.playing.page.configuration", buildJsonObject {
                put("schemaVersion", 1)
                put("portrait", buildJsonObject {
                    put("backgroundMode", profile.nowPlayingBg.key.uppercase())
                    put("coverCornerRadius", profile.cardCornerRadiusDp)
                    put("coverScaleWhenPlaying", profile.coverPlayingScale / 100.0)
                    put("seekBarStyle", profile.seekBarStyle.key)
                })
            }.toString())
            put("lyrics.appearance", buildJsonObject {
                put("fontSize", profile.lyricsFontSizeSp)
                put("fontWeight", profile.lyricsFontWeight)
                put("center", profile.lyricsAlignCenter)
                put("fadeDistantLines", profile.lyricsFadeDistant)
                put("glowLongSyllables", profile.lyricsGlowActive)
            }.toString())
        }

        val stylePayload = buildJsonObject {
            put("a", buildJsonObject {
                put("exporter", "CelesteMusicAndroid")
                put("motionStyle", profile.motionStyle.key)
            })
            put("i", buildJsonObject {
                put("version", 16)
            })
            put("d", innerD)
        }

        val root = buildJsonObject {
            put("name", profile.sourceAppName.ifBlank { "Celeste Exported Style" })
            put("version", "16.0.0")
            put("type", "full_application_style")
            put("style", stylePayload.toString())
        }

        return lenientJson.encodeToString(root)
    }
}
