package com.celeste.musicplayer.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Full Symfonium v14–v16 + BiliPai + Material 3 Appearance Profile for CelesteMusicAndroid.
 * Defaults to clean Material 3 (`SOLID_M3` + `MotionStyleChoice.MATERIAL`), with BiliPai Liquid Glass,
 * Spring Jelly Motion, Studio Frosted Blur, Symphi Floating Double Capsule, and all 7 Symfonium JSON
 * style presets selectable in one tap.
 */
@Serializable
enum class NowPlayingStyle(val key: String, val displayName: String) {
    APPLE_MUSIC("appleMusic", "Apple Music"),
    QOBUZ("qobuz", "Qobuz 磨砂"),
    SYMPHI("symphi", "Symphi 双胶囊"),
    SAMSUNG_MUSIC("samsungMusic", "Samsung Music"),
    STELLAR_MATERIAL("stellarMaterial", "Stellar M3"),
    SPOTIE("spotie", "Spotie"),
    TIDAL("tidal", "TIDAL HiFi"),
}

@Serializable
enum class NowPlayingBgChoice(val key: String, val displayName: String) {
    COVER_BLUR("coverBlur", "封面高斯模糊"),
    PURE_BLACK("pureBlack", "纯黑 AMOLED"),
    TOP_GRADIENT("topGradient", "顶部色晕渐变"),
    FLAT_ACCENT("flatAccent", "扁平主色"),
    GLOW("glow", "径向光晕"),
}

@Serializable
enum class ThemeModeChoice(val key: String, val displayName: String) {
    SYSTEM("system", "系统"),
    LIGHT("light", "亮色"),
    DARK("dark", "暗色"),
    AMOLED("amoled", "纯黑"),
}

@Serializable
enum class ColorSourceChoice(val key: String, val displayName: String) {
    DYNAMIC_COVER("dynamicCover", "封面动态取色"),
    SYMFONIUM_BLUE("symfoniumBlue", "Celeste 深蓝"),
    CUSTOM_SEED("customSeed", "自定义种子色"),
}

@Serializable
enum class SurfaceMaterialChoice(val key: String, val displayName: String) {
    SOLID_M3("solidM3", "Material 3 实色"),
    FROSTED("frosted", "录音室磨砂"),
    LIQUID_GLASS("liquidGlass", "BiliPai 液态玻璃"),
}

@Serializable
enum class MotionStyleChoice(val key: String, val displayName: String) {
    MATERIAL("material", "Material 3 标准缓动"),
    BILI_SPRING("biliSpring", "BiliPai 弹簧果冻"),
    REDUCED("reduced", "减弱动效"),
}

@Serializable
enum class PaletteStyleChoice(val key: String, val displayName: String) {
    TONAL_SPOT("tonalSpot", "Tonal Spot (M3 默认)"),
    VIBRANT("vibrant", "Vibrant 鲜活"),
    FIDELITY("fidelity", "Fidelity 忠实"),
    MONOCHROME("monochrome", "Monochrome 单色"),
}

@Serializable
enum class SeekBarStyleChoice(val key: String, val displayName: String) {
    WAVE_BARS("waveBars", "桌面波形柱"),
    CAPSULE("capsule", "厚胶囊"),
    SQUIGGLY("squiggly", "正弦波浪"),
    CLASSIC("classic", "极简细线"),
}

@Serializable
enum class ArtistAvatarShape(val key: String, val displayName: String) {
    CIRCLE("circle", "正圆"),
    SQUIRCLE("squircle", "超椭圆"),
    ROUNDED_SQUARE("roundedSquare", "圆角方形"),
    SQUARE("square", "方形"),
}

@Serializable
enum class LibraryTileStyleChoice(val key: String, val displayName: String) {
    COMPACT_ROW("compactRow", "紧凑双列横条"),
    TILE("tile", "图标磁贴"),
}

@Serializable
enum class HomeShortcutId(val displayName: String) {
    FAVORITES("我喜欢的"),
    RANDOM_QUEUE("随机队列"),
    RECENT_PLAYED("最近播放"),
    MOST_PLAYED("最多播放"),
    HIRES("Hi-Res 曲库"),
    PLAYLISTS("播放列表"),
    DSP("DSP 音效"),
    SEARCH("全局搜索"),
}

@Serializable
enum class HomeSectionLayout(val displayName: String) {
    GRID_3("3 列紧凑专辑"),
    COMPACT_DOUBLE_ROW("横向双排曲目"),
    BIG_CARD("封面墙"),
    BANNER("沉浸横幅"),
    STRIP("紧凑横条"),
    LIST("列表"),
}

@Serializable
enum class HomeSectionId(val displayName: String) {
    RECENT_ALBUMS("最近添加的专辑"),
    REDISCOVER_ALBUMS("重新发现专辑"),
    LAST_PLAYED_ALBUMS("最后播放的专辑"),
    RANDOM_ARTISTS("随机艺术家"),
    RANDOM_ALBUMS("随机专辑"),
    CONTINUE_ALBUMS("继续播放专辑"),
    MOST_PLAYED_TRACKS("最常播放曲目"),
}

data class BuiltInStylePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val swatchArgb: Long,
    val badge: String,
    val apply: (UiProfile) -> UiProfile,
)

@Serializable
data class UiProfile(
    val activePresetId: String = "celesteDefault",
    val sourceAppName: String = "Celeste 默认 · Material 3",
    // Layer 1: Color & Theme
    val themeMode: ThemeModeChoice = ThemeModeChoice.DARK,
    val colorSource: ColorSourceChoice = ColorSourceChoice.SYMFONIUM_BLUE,
    val paletteStyle: PaletteStyleChoice = PaletteStyleChoice.TONAL_SPOT,
    val seedColorValue: Long = 0xFF8FB2FF,
    val customBgArgb: Long? = null,
    val customRailArgb: Long? = null,
    val customSurfaceArgb: Long? = null,
    val customTonalArgb: Long? = null,
    val customOnBgArgb: Long? = null,
    val highContrast: Boolean = false,
    // Layer 2: Surface Material & BiliPai Motion (Default = Material 3)
    val surfaceMaterial: SurfaceMaterialChoice = SurfaceMaterialChoice.SOLID_M3,
    val motionStyle: MotionStyleChoice = MotionStyleChoice.MATERIAL,
    // Layer 3: Shell Skeleton & Geometry
    val cardCornerRadiusDp: Int = 12,
    val navRailOnRight: Boolean = false,
    val floatingDoubleCapsule: Boolean = false,
    val bottomNavCompact: Boolean = false,
    val navIndicatorPill: Boolean = true,
    val showItemCounts: Boolean = true,
    val artistAvatarShape: ArtistAvatarShape = ArtistAvatarShape.CIRCLE,
    val libraryPortraitCols: Int = 3,
    val libraryTileStyle: LibraryTileStyleChoice = LibraryTileStyleChoice.COMPACT_ROW,
    // Layer 4: Home Shortcuts & Sections (Symfonium portrait high-density defaults)
    val homeShortcuts: List<HomeShortcutId> = listOf(
        HomeShortcutId.FAVORITES,
        HomeShortcutId.RANDOM_QUEUE,
        HomeShortcutId.RECENT_PLAYED,
        HomeShortcutId.HIRES,
        HomeShortcutId.PLAYLISTS,
        HomeShortcutId.DSP,
    ),
    val homeSections: List<HomeSectionId> = listOf(
        HomeSectionId.RECENT_ALBUMS,
        HomeSectionId.MOST_PLAYED_TRACKS,
        HomeSectionId.REDISCOVER_ALBUMS,
        HomeSectionId.RANDOM_ARTISTS,
        HomeSectionId.LAST_PLAYED_ALBUMS,
        HomeSectionId.RANDOM_ALBUMS,
        HomeSectionId.CONTINUE_ALBUMS,
    ),
    val homeSectionLayout: HomeSectionLayout = HomeSectionLayout.GRID_3,
    // Layer 5: Now Playing & Lyrics v16
    val nowPlayingStyle: NowPlayingStyle = NowPlayingStyle.APPLE_MUSIC,
    val nowPlayingBg: NowPlayingBgChoice = NowPlayingBgChoice.COVER_BLUR,
    val seekBarStyle: SeekBarStyleChoice = SeekBarStyleChoice.WAVE_BARS,
    val vinylDiscCover: Boolean = false,
    val coverPlayingScale: Int = 103,
    val showLyricsTranslation: Boolean = true,
    val showLyricsRomanization: Boolean = true,
    val lyricsFontSizeSp: Int = 22,
    val lyricsFontWeight: Int = 700,
    val lyricsAlignCenter: Boolean = false,
    val lyricsFadeDistant: Boolean = true,
    val lyricsGlowActive: Boolean = false,
    val floatingLyricsEnabled: Boolean = false,
    val floatingLyricsFontSp: Int = 16,
    val qualityStringTemplate: String = "{%format.codec%}{ · %format.bits%bit}{ / %format.samplerate% kHz}",
    // Persistent 7-Page Sort Preferences
    val trackSortField: TrackSortField = TrackSortField.TITLE,
    val trackSortAscending: Boolean = true,
    val albumSortField: AlbumSortField = AlbumSortField.NAME,
    val albumSortAscending: Boolean = true,
    val artistSortField: ArtistSortField = ArtistSortField.NAME,
    val artistSortAscending: Boolean = true,
    val genreSortField: GenreSortField = GenreSortField.TRACK_COUNT,
    val genreSortAscending: Boolean = false,
    val albumDetailSortAscending: Boolean = true,
    val artistDetailSortField: TrackSortField = TrackSortField.ALBUM,
    val artistDetailSortAscending: Boolean = true,
) {
    val liquidGlassEnabled: Boolean get() = surfaceMaterial == SurfaceMaterialChoice.LIQUID_GLASS

    fun toJson(): String = jsonSerializer.encodeToString(this)

    companion object {
        private val jsonSerializer = Json {
            ignoreUnknownKeys = true
            prettyPrint = true
            encodeDefaults = true
        }

        val BUILT_IN_PRESETS: List<BuiltInStylePreset> = listOf(
            BuiltInStylePreset(
                id = "celesteDefault",
                name = "Celeste 默认 · Material 3",
                subtitle = "原生 M3 实色表面 · 标准缓动 · 竖屏高密度",
                swatchArgb = 0xFF7BA5FF,
                badge = "默认 M3",
            ) {
                UiProfile(
                    activePresetId = "celesteDefault",
                    sourceAppName = "Celeste 默认 · Material 3",
                )
            },
            BuiltInStylePreset(
                id = "qobuzStudio",
                name = "Qobuz · 录音室玻璃磨砂",
                subtitle = "中性炭黑 #121212 · 顶栏磨砂 + Hi-Res 居中歌词",
                swatchArgb = 0xFFE6E9F0,
                badge = "v16",
            ) {
                it.copy(
                    activePresetId = "qobuzStudio",
                    sourceAppName = "Qobuz (Symfonium 1.0.0)",
                    themeMode = ThemeModeChoice.DARK,
                    paletteStyle = PaletteStyleChoice.MONOCHROME,
                    surfaceMaterial = SurfaceMaterialChoice.FROSTED,
                    motionStyle = MotionStyleChoice.MATERIAL,
                    colorSource = ColorSourceChoice.CUSTOM_SEED,
                    seedColorValue = 0xFFE6E9F0,
                    customBgArgb = 0xFF121212,
                    customRailArgb = 0xFF18181A,
                    customSurfaceArgb = 0xFF1F1E24,
                    customTonalArgb = 0xFF2D2C33,
                    customOnBgArgb = 0xFFEEEEEE,
                    floatingDoubleCapsule = false,
                    bottomNavCompact = false,
                    navIndicatorPill = true,
                    libraryPortraitCols = 2,
                    nowPlayingStyle = NowPlayingStyle.QOBUZ,
                    nowPlayingBg = NowPlayingBgChoice.TOP_GRADIENT,
                    seekBarStyle = SeekBarStyleChoice.CLASSIC,
                    cardCornerRadiusDp = 10,
                    lyricsFontSizeSp = 24,
                    lyricsAlignCenter = true,
                    lyricsFadeDistant = true,
                    lyricsGlowActive = false,
                )
            },
            BuiltInStylePreset(
                id = "symphiCapsule",
                name = "Symphi · 深海青双胶囊 + 液态玻璃",
                subtitle = "Solarized 深海青 #002B36 · 反转悬浮双胶囊 + 果冻动效",
                swatchArgb = 0xFF268BD2,
                badge = "双胶囊",
            ) {
                it.copy(
                    activePresetId = "symphiCapsule",
                    sourceAppName = "Symphi Double Capsule (2.1.0)",
                    themeMode = ThemeModeChoice.DARK,
                    paletteStyle = PaletteStyleChoice.FIDELITY,
                    surfaceMaterial = SurfaceMaterialChoice.LIQUID_GLASS,
                    motionStyle = MotionStyleChoice.BILI_SPRING,
                    colorSource = ColorSourceChoice.CUSTOM_SEED,
                    seedColorValue = 0xFF268BD2,
                    customBgArgb = 0xFF002B36,
                    customRailArgb = 0xFF042E39,
                    customSurfaceArgb = 0xFF073642,
                    customTonalArgb = 0xFF0E4C61,
                    customOnBgArgb = 0xFFEEE8D5,
                    floatingDoubleCapsule = true,
                    bottomNavCompact = true,
                    navIndicatorPill = true,
                    libraryPortraitCols = 3,
                    nowPlayingStyle = NowPlayingStyle.SYMPHI,
                    nowPlayingBg = NowPlayingBgChoice.COVER_BLUR,
                    seekBarStyle = SeekBarStyleChoice.SQUIGGLY,
                    cardCornerRadiusDp = 18,
                    coverPlayingScale = 105,
                    lyricsFontSizeSp = 22,
                    lyricsAlignCenter = false,
                    lyricsFadeDistant = true,
                    lyricsGlowActive = true,
                )
            },
            BuiltInStylePreset(
                id = "appleMusic",
                name = "Apple Music · 绯红炭黑液态",
                subtitle = "iOS 炭黑 #0A0A0C · 绯红强调 + 液态玻璃与呼吸封面",
                swatchArgb = 0xFFFA2E47,
                badge = "v15",
            ) {
                it.copy(
                    activePresetId = "appleMusic",
                    sourceAppName = "Apple Music (Symfonium 2.5.0)",
                    themeMode = ThemeModeChoice.DARK,
                    paletteStyle = PaletteStyleChoice.FIDELITY,
                    surfaceMaterial = SurfaceMaterialChoice.LIQUID_GLASS,
                    motionStyle = MotionStyleChoice.BILI_SPRING,
                    colorSource = ColorSourceChoice.CUSTOM_SEED,
                    seedColorValue = 0xFFFA2E47,
                    customBgArgb = 0xFF0A0A0C,
                    customRailArgb = 0xFF121215,
                    customSurfaceArgb = 0xFF1A1A1E,
                    customTonalArgb = 0xFF3B161E,
                    customOnBgArgb = 0xFFF5F5F7,
                    floatingDoubleCapsule = false,
                    bottomNavCompact = false,
                    navIndicatorPill = false,
                    libraryPortraitCols = 2,
                    nowPlayingStyle = NowPlayingStyle.APPLE_MUSIC,
                    nowPlayingBg = NowPlayingBgChoice.COVER_BLUR,
                    seekBarStyle = SeekBarStyleChoice.CAPSULE,
                    cardCornerRadiusDp = 14,
                    coverPlayingScale = 106,
                    lyricsFontSizeSp = 25,
                    lyricsFontWeight = 800,
                    lyricsAlignCenter = false,
                    lyricsFadeDistant = true,
                    lyricsGlowActive = true,
                )
            },
            BuiltInStylePreset(
                id = "stellarMaterial",
                name = "Stellar Material · 星曜暖岩 M3",
                subtitle = "曜石暖黑 #0E0C0B · M3 表达型动态取色与波形柱",
                swatchArgb = 0xFFFF5436,
                badge = "v16",
            ) {
                it.copy(
                    activePresetId = "stellarMaterial",
                    sourceAppName = "Stellar Material (4.1.0)",
                    themeMode = ThemeModeChoice.DARK,
                    paletteStyle = PaletteStyleChoice.VIBRANT,
                    surfaceMaterial = SurfaceMaterialChoice.FROSTED,
                    motionStyle = MotionStyleChoice.MATERIAL,
                    colorSource = ColorSourceChoice.DYNAMIC_COVER,
                    seedColorValue = 0xFFFF5436,
                    customBgArgb = 0xFF0E0C0B,
                    customRailArgb = 0xFF151211,
                    customSurfaceArgb = 0xFF1D1816,
                    customTonalArgb = 0xFF3E221A,
                    customOnBgArgb = 0xFFF5F1EE,
                    floatingDoubleCapsule = false,
                    bottomNavCompact = false,
                    navIndicatorPill = true,
                    libraryPortraitCols = 3,
                    nowPlayingStyle = NowPlayingStyle.STELLAR_MATERIAL,
                    nowPlayingBg = NowPlayingBgChoice.FLAT_ACCENT,
                    seekBarStyle = SeekBarStyleChoice.WAVE_BARS,
                    cardCornerRadiusDp = 16,
                    coverPlayingScale = 104,
                    lyricsFontSizeSp = 23,
                    lyricsAlignCenter = false,
                    lyricsFadeDistant = true,
                    lyricsGlowActive = false,
                )
            },
            BuiltInStylePreset(
                id = "samsungMusic",
                name = "Samsung Music · 极黑径向光晕",
                subtitle = "OLED 纯黑 #000000 · 中性卡片 + 封面光晕与居中歌词",
                swatchArgb = 0xFFB8B8C4,
                badge = "v16",
            ) {
                it.copy(
                    activePresetId = "samsungMusic",
                    sourceAppName = "Samsung Music (3.3.0)",
                    themeMode = ThemeModeChoice.AMOLED,
                    paletteStyle = PaletteStyleChoice.MONOCHROME,
                    surfaceMaterial = SurfaceMaterialChoice.FROSTED,
                    motionStyle = MotionStyleChoice.MATERIAL,
                    colorSource = ColorSourceChoice.DYNAMIC_COVER,
                    seedColorValue = 0xFFD4D4DC,
                    customBgArgb = 0xFF000000,
                    customRailArgb = 0xFF080808,
                    customSurfaceArgb = 0xFF121212,
                    customTonalArgb = 0xFF242424,
                    customOnBgArgb = 0xFFFAFAFA,
                    floatingDoubleCapsule = false,
                    bottomNavCompact = false,
                    navIndicatorPill = true,
                    libraryPortraitCols = 3,
                    nowPlayingStyle = NowPlayingStyle.SAMSUNG_MUSIC,
                    nowPlayingBg = NowPlayingBgChoice.GLOW,
                    seekBarStyle = SeekBarStyleChoice.CLASSIC,
                    cardCornerRadiusDp = 18,
                    coverPlayingScale = 102,
                    lyricsFontSizeSp = 21,
                    lyricsAlignCenter = true,
                    lyricsFadeDistant = true,
                    lyricsGlowActive = false,
                )
            },
            BuiltInStylePreset(
                id = "spotieContrast",
                name = "Spotie · 炭黑翡翠高对比",
                subtitle = "Spotify 炭黑 #0F0F0F · 翡翠绿强调 + 白色圆形播放键",
                swatchArgb = 0xFF1ED760,
                badge = "v14",
            ) {
                it.copy(
                    activePresetId = "spotieContrast",
                    sourceAppName = "Spotie (Symfonium 0.9.0)",
                    themeMode = ThemeModeChoice.DARK,
                    paletteStyle = PaletteStyleChoice.FIDELITY,
                    surfaceMaterial = SurfaceMaterialChoice.SOLID_M3,
                    motionStyle = MotionStyleChoice.MATERIAL,
                    colorSource = ColorSourceChoice.CUSTOM_SEED,
                    seedColorValue = 0xFF1ED760,
                    customBgArgb = 0xFF0F0F0F,
                    customRailArgb = 0xFF080808,
                    customSurfaceArgb = 0xFF181818,
                    customTonalArgb = 0xFF143320,
                    customOnBgArgb = 0xFFFFFFFF,
                    floatingDoubleCapsule = false,
                    bottomNavCompact = true,
                    navIndicatorPill = false,
                    libraryPortraitCols = 2,
                    nowPlayingStyle = NowPlayingStyle.SPOTIE,
                    nowPlayingBg = NowPlayingBgChoice.TOP_GRADIENT,
                    seekBarStyle = SeekBarStyleChoice.CAPSULE,
                    cardCornerRadiusDp = 10,
                    coverPlayingScale = 100,
                    lyricsFontSizeSp = 22,
                    lyricsAlignCenter = false,
                    lyricsFadeDistant = false,
                    lyricsGlowActive = false,
                )
            },
            BuiltInStylePreset(
                id = "tidalHiFi",
                name = "TIDAL · 纯黑 HiFi 锐利极简",
                subtitle = "OLED 纯黑 #000000 · MAX 徽章 + 高对比波形与霓虹歌词",
                swatchArgb = 0xFFFA2E3D,
                badge = "v16",
            ) {
                it.copy(
                    activePresetId = "tidalHiFi",
                    sourceAppName = "TIDAL (Symfonium 4.2.0)",
                    themeMode = ThemeModeChoice.AMOLED,
                    paletteStyle = PaletteStyleChoice.FIDELITY,
                    surfaceMaterial = SurfaceMaterialChoice.SOLID_M3,
                    motionStyle = MotionStyleChoice.MATERIAL,
                    colorSource = ColorSourceChoice.CUSTOM_SEED,
                    seedColorValue = 0xFFFA2E3D,
                    customBgArgb = 0xFF000000,
                    customRailArgb = 0xFF0A0A0A,
                    customSurfaceArgb = 0xFF141414,
                    customTonalArgb = 0xFF2E1418,
                    customOnBgArgb = 0xFFFFFFFF,
                    floatingDoubleCapsule = false,
                    bottomNavCompact = false,
                    navIndicatorPill = true,
                    libraryPortraitCols = 2,
                    nowPlayingStyle = NowPlayingStyle.TIDAL,
                    nowPlayingBg = NowPlayingBgChoice.PURE_BLACK,
                    seekBarStyle = SeekBarStyleChoice.WAVE_BARS,
                    cardCornerRadiusDp = 8,
                    coverPlayingScale = 102,
                    lyricsFontSizeSp = 24,
                    lyricsFontWeight = 800,
                    lyricsAlignCenter = false,
                    lyricsFadeDistant = true,
                    lyricsGlowActive = true,
                )
            },
        )

        fun fromJsonOrDefault(raw: String): UiProfile {
            return runCatching { jsonSerializer.decodeFromString<UiProfile>(raw) }
                .getOrDefault(UiProfile())
        }
    }
}
