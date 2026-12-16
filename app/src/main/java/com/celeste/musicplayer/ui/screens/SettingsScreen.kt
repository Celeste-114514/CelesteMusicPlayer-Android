package com.celeste.musicplayer.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celeste.musicplayer.audio.AndroidOutputMode
import com.celeste.musicplayer.audio.DsdOutputStrategy
import com.celeste.musicplayer.audio.OpraPresetCatalog
import com.celeste.musicplayer.lyrics.FloatingLyricsService
import com.celeste.musicplayer.model.ArtistAvatarShape
import com.celeste.musicplayer.model.ColorSourceChoice
import com.celeste.musicplayer.model.HomeSectionId
import com.celeste.musicplayer.model.HomeShortcutId
import com.celeste.musicplayer.model.LibraryTileStyleChoice
import com.celeste.musicplayer.model.MotionStyleChoice
import com.celeste.musicplayer.model.NowPlayingBgChoice
import com.celeste.musicplayer.model.NowPlayingStyle
import com.celeste.musicplayer.model.PaletteStyleChoice
import com.celeste.musicplayer.model.SeekBarStyleChoice
import com.celeste.musicplayer.model.SurfaceMaterialChoice
import com.celeste.musicplayer.model.SymfoniumParseResult
import com.celeste.musicplayer.model.SymfoniumStyleParser
import com.celeste.musicplayer.model.ThemeModeChoice
import com.celeste.musicplayer.model.TrackItem
import com.celeste.musicplayer.model.UiProfile
import com.celeste.musicplayer.ui.theme.LocalSymfoniumPalette

private enum class SettingsCategory(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val keywords: String,
) {
    INTERFACE(
        "外观与样式中心",
        "8 套内置预设 · Material 3 / BiliPai 液态玻璃 · Symfonium JSON",
        Icons.Rounded.Palette,
        "主题 材质 圆角 动态取色 预设 液态玻璃 动效 bilipai symfonium json 播放页 歌词外观 导航 双胶囊",
    ),
    PLAYBACK(
        "播放与音频输出",
        "音频信号链路 · Bit-Perfect / USB DAC / DSD 适配层",
        Icons.Rounded.Headphones,
        "信号链路 bitperfect usb dac dsd 输出 缓冲 dsp",
    ),
    LYRICS(
        "歌词与封面",
        "双语译文 · 罗马音 · 系统桌面悬浮歌词",
        Icons.Rounded.Lyrics,
        "悬浮歌词 双语 翻译 罗马音 lrc",
    ),
    SOURCES(
        "媒体源与曲库",
        "本地扫描 · CUE 分轨 · WebDAV / Subsonic / Jellyfin",
        Icons.Rounded.Folder,
        "本地文件夹 webdav subsonic jellyfin cue 同步",
    ),
    CACHE(
        "缓存与在线服务",
        "Coil 封面缓存 · Room SQLite 曲库持久化",
        Icons.Rounded.Storage,
        "缓存 清理 lastfm",
    ),
    SYSTEM(
        "常规与系统集成",
        "Media3 通知栏 · 耳机拔出暂停 · 桌面小组件",
        Icons.Rounded.Tune,
        "锁屏 通知栏 桌面小组件 耳机",
    ),
    ADVANCED(
        "备份、诊断与关于",
        "导入/导出外观配置 · 版本信息",
        Icons.Rounded.Backup,
        "json 导出 导入 恢复默认 关于 备份",
    ),
}

private enum class AppearanceSubPage(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val keywords: String,
) {
    THEME_COLOR("主题、配色与圆角", "亮暗/AMOLED、种子色、高对比度与全局圆角", Icons.Rounded.Palette, "主题 配色 种子色 圆角 amoled 暗色 亮色"),
    MATERIAL_MOTION("材质与 BiliPai 动效", "默认 Material 3 实色 / 录音室磨砂 / BiliPai 液态玻璃与果冻弹簧", Icons.Rounded.AutoAwesome, "材质 液态玻璃 磨砂 bilipai 弹簧 动效"),
    NAV_HOME("导航与主页密度", "悬浮双胶囊、紧凑底栏、主页快捷条与 7 区块排序", Icons.Rounded.Home, "导航 双胶囊 底栏 主页 快捷 区块 排序"),
    LIBRARY_DETAIL("媒体库与详情", "竖屏紧凑双列/磁贴切换、专辑列数与艺术家头像", Icons.Rounded.LibraryMusic, "媒体库 列数 头像 磁贴 紧凑"),
    PLAYER_BAR("播放页与进度条", "6 套播放页皮肤、5 种背景、4 种进度条与封面缩放", Icons.Rounded.PlayCircle, "播放页 皮肤 波形 进度条 黑胶 封面"),
    LYRICS_V16("歌词外观 v16", "字号字重、居中对齐、远行渐隐与活跃流光", Icons.Rounded.Lyrics, "歌词 字号 字重 居中 渐隐 流光"),
    SYMFONIUM_JSON("Symfonium JSON 导入导出", "完整兼容 Symfonium v14–v16 与 Celeste JSON 双向迁移", Icons.Rounded.Code, "symfonium json 导入 导出 备份 迁移"),
}

private data class QuickSearchHit(
    val title: String,
    val subtitle: String,
    val category: SettingsCategory,
    val appearanceSubPage: AppearanceSubPage? = null,
)

/**
 * Hierarchical 3-Level Settings Center:
 * - Level 1: Category Directory + Cross-Level Instant Search
 * - Level 2: Category Detail (Appearance shows 8-Preset Gallery + 7 Sub-Page Directory)
 * - Level 3: Dedicated Appearance Sub-Page (including Symfonium v14–v16 JSON Engine)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profile: UiProfile,
    currentTrack: TrackItem?,
    dspEnabled: Boolean,
    dspPreampDb: Float,
    networkSourceCount: Int,
    onUpdateProfile: ((UiProfile) -> UiProfile) -> Unit,
    onImportJson: (String) -> Boolean,
    onOpenNetworkSources: () -> Unit,
    onOpenDsp: () -> Unit,
    contentBottomPadding: Dp,
    onImportJsonWithResult: ((String) -> SymfoniumParseResult)? = null,
) {
    val palette = LocalSymfoniumPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var searchQuery by remember { mutableStateOf("") }
    var activeCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var activeAppearanceSubPage by remember { mutableStateOf<AppearanceSubPage?>(null) }
    var outputMode by remember { mutableStateOf(AndroidOutputMode.SYSTEM_MEDIA3) }
    var dsdStrategy by remember { mutableStateOf(DsdOutputStrategy.PCM) }
    var importText by remember { mutableStateOf("") }
    var parseResult by remember { mutableStateOf<SymfoniumParseResult?>(null) }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = activeAppearanceSubPage != null || activeCategory != null) {
        if (activeAppearanceSubPage != null) {
            activeAppearanceSubPage = null
        } else {
            activeCategory = null
        }
    }

    val seedPresets = remember {
        listOf(
            "深海蓝" to 0xFF8FB2FF,
            "青瓷绿" to 0xFF63D5CE,
            "翡翠绿" to 0xFF1ED760,
            "琥珀金" to 0xFFEAB354,
            "绯红" to 0xFFFA2D48,
            "紫罗兰" to 0xFFA78BFA,
            "录音室灰" to 0xFFC5D0E6,
            "深海蓝2" to 0xFF268BD2,
        )
    }

    val searchHits = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) emptyList()
        else buildList {
            AppearanceSubPage.entries.forEach { sub ->
                if (sub.title.contains(q, true) || sub.subtitle.contains(q, true) || sub.keywords.contains(q, true)) {
                    add(QuickSearchHit(sub.title, "外观与样式中心 → ${sub.subtitle}", SettingsCategory.INTERFACE, sub))
                }
            }
            SettingsCategory.entries.forEach { cat ->
                if (cat.title.contains(q, true) || cat.subtitle.contains(q, true) || cat.keywords.contains(q, true)) {
                    add(QuickSearchHit(cat.title, cat.subtitle, cat, null))
                }
            }
        }
    }

    fun runImport(raw: String) {
        val res = onImportJsonWithResult?.invoke(raw) ?: run {
            val parsed = SymfoniumStyleParser.parse(raw, profile)
            if (parsed.ok) onImportJson(raw)
            parsed
        }
        parseResult = res
        feedbackMsg = if (res.ok) {
            "已导入「${res.name}」（${res.format.uppercase()} · 映射 ${res.mappedCount} 项）"
        } else {
            res.error ?: "JSON 解析失败"
        }
    }

    // ==================== LEVEL 3: APPEARANCE SUB-PAGES ====================
    val subPage = activeAppearanceSubPage
    if (activeCategory == SettingsCategory.INTERFACE && subPage != null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = contentBottomPadding + 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                DrillHeader(
                    title = subPage.title,
                    subtitle = "外观与样式中心",
                    onBack = { activeAppearanceSubPage = null },
                )
            }
            feedbackMsg?.let { msg ->
                item { FeedbackBanner(msg) }
            }

            when (subPage) {
                AppearanceSubPage.THEME_COLOR -> {
                    item {
                        SettingsCard(title = "明暗模式与对比度") {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeModeChoice.entries.forEach { mode ->
                                    FilterChip(
                                        selected = profile.themeMode == mode,
                                        onClick = { onUpdateProfile { it.copy(themeMode = mode) } },
                                        label = { Text(mode.displayName, fontSize = 12.sp) },
                                    )
                                }
                            }
                            ToggleRow(
                                title = "播放页封面动态取色",
                                checked = profile.colorSource == ColorSourceChoice.DYNAMIC_COVER,
                                onCheckedChange = { enabled ->
                                    onUpdateProfile {
                                        it.copy(colorSource = if (enabled) ColorSourceChoice.DYNAMIC_COVER else ColorSourceChoice.CUSTOM_SEED)
                                    }
                                },
                            )
                            ToggleRow(
                                title = "高对比度文字与描边",
                                checked = profile.highContrast,
                                onCheckedChange = { v -> onUpdateProfile { it.copy(highContrast = v) } },
                            )
                        }
                    }
                    item {
                        SettingsCard(title = "种子色与 Material 3 色板算法") {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                seedPresets.forEach { (_, argb) ->
                                    val selected = profile.seedColorValue == argb
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color(argb))
                                            .clickable {
                                                onUpdateProfile {
                                                    it.copy(colorSource = ColorSourceChoice.CUSTOM_SEED, seedColorValue = argb)
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PaletteStyleChoice.entries.forEach { ps ->
                                    FilterChip(
                                        selected = profile.paletteStyle == ps,
                                        onClick = { onUpdateProfile { it.copy(paletteStyle = ps) } },
                                        label = { Text(ps.displayName, fontSize = 12.sp) },
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("全局卡片圆角", color = palette.onBg, fontSize = 13.sp)
                                Text("${profile.cardCornerRadiusDp} dp", color = palette.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Slider(
                                value = profile.cardCornerRadiusDp.toFloat(),
                                onValueChange = { v -> onUpdateProfile { it.copy(cardCornerRadiusDp = v.toInt()) } },
                                valueRange = 4f..24f,
                            )
                        }
                    }
                }

                AppearanceSubPage.MATERIAL_MOTION -> {
                    item {
                        SettingsCard(title = "表面材质（默认 Material 3 实色）") {
                            Text(
                                text = "默认采用原生 Material 3 实色表面；可按需切换至录音室磨砂或借鉴 BiliPai 的高光液态玻璃。",
                                color = palette.muted,
                                fontSize = 12.sp,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SurfaceMaterialChoice.entries.forEach { mat ->
                                    FilterChip(
                                        selected = profile.surfaceMaterial == mat,
                                        onClick = { onUpdateProfile { it.copy(surfaceMaterial = mat) } },
                                        label = { Text(mat.displayName, fontSize = 12.sp) },
                                    )
                                }
                            }
                        }
                    }
                    item {
                        SettingsCard(title = "交互动效风格（BiliPai 弹簧可选）") {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MotionStyleChoice.entries.forEach { ms ->
                                    FilterChip(
                                        selected = profile.motionStyle == ms,
                                        onClick = { onUpdateProfile { it.copy(motionStyle = ms) } },
                                        label = { Text(ms.displayName, fontSize = 12.sp) },
                                    )
                                }
                            }
                        }
                    }
                }

                AppearanceSubPage.NAV_HOME -> {
                    item {
                        SettingsCard(title = "导航栏形态与双胶囊") {
                            ToggleRow(
                                title = "Symphi 悬浮双胶囊底栏（圆润独立悬浮）",
                                checked = profile.floatingDoubleCapsule,
                                onCheckedChange = { v -> onUpdateProfile { it.copy(floatingDoubleCapsule = v) } },
                            )
                            ToggleRow(
                                title = "紧凑型底部导航（隐藏文字标签）",
                                checked = profile.bottomNavCompact,
                                onCheckedChange = { v -> onUpdateProfile { it.copy(bottomNavCompact = v) } },
                            )
                            ToggleRow(
                                title = "显示胶囊选中指示器",
                                checked = profile.navIndicatorPill,
                                onCheckedChange = { v -> onUpdateProfile { it.copy(navIndicatorPill = v) } },
                            )
                            ToggleRow(
                                title = "平板横屏导航轨置于右侧",
                                checked = profile.navRailOnRight,
                                onCheckedChange = { v -> onUpdateProfile { it.copy(navRailOnRight = v) } },
                            )
                        }
                    }
                    item {
                        SettingsCard(title = "竖屏主页快捷条") {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HomeShortcutId.entries.forEach { sc ->
                                    val active = sc in profile.homeShortcuts
                                    FilterChip(
                                        selected = active,
                                        onClick = {
                                            onUpdateProfile { p ->
                                                val next = if (active) p.homeShortcuts - sc else p.homeShortcuts + sc
                                                p.copy(homeShortcuts = next)
                                            }
                                        },
                                        label = { Text(sc.displayName, fontSize = 12.sp) },
                                    )
                                }
                            }
                        }
                    }
                    item {
                        SettingsCard(title = "主页 7 区块显隐与排序") {
                            HomeSectionId.entries.forEach { sec ->
                                val enabled = sec in profile.homeSections
                                val idx = profile.homeSections.indexOf(sec)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(sec.displayName, color = palette.onBg, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    if (enabled && idx > 0) {
                                        IconButton(onClick = {
                                            onUpdateProfile { p ->
                                                val list = p.homeSections.toMutableList()
                                                val item = list.removeAt(idx)
                                                list.add(idx - 1, item)
                                                p.copy(homeSections = list)
                                            }
                                        }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "上移", tint = palette.muted, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    if (enabled && idx in 0 until profile.homeSections.lastIndex) {
                                        IconButton(onClick = {
                                            onUpdateProfile { p ->
                                                val list = p.homeSections.toMutableList()
                                                val item = list.removeAt(idx)
                                                list.add(idx + 1, item)
                                                p.copy(homeSections = list)
                                            }
                                        }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "下移", tint = palette.muted, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = { checked ->
                                            onUpdateProfile { p ->
                                                val next = if (checked) p.homeSections + sec else p.homeSections - sec
                                                p.copy(homeSections = next.ifEmpty { listOf(HomeSectionId.RECENT_ALBUMS) })
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                AppearanceSubPage.LIBRARY_DETAIL -> {
                    item {
                        SettingsCard(title = "竖屏媒体库卡片密度") {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LibraryTileStyleChoice.entries.forEach { st ->
                                    FilterChip(
                                        selected = profile.libraryTileStyle == st,
                                        onClick = { onUpdateProfile { it.copy(libraryTileStyle = st) } },
                                        label = { Text(st.displayName, fontSize = 12.sp) },
                                    )
                                }
                            }
                            Text("竖屏专辑网格列数", color = palette.muted, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(2, 3).forEach { cols ->
                                    FilterChip(
                                        selected = profile.libraryPortraitCols == cols,
                                        onClick = { onUpdateProfile { it.copy(libraryPortraitCols = cols) } },
                                        label = { Text("$cols 列网格", fontSize = 12.sp) },
                                    )
                                }
                            }
                            ToggleRow(
                                title = "在媒体库聚合入口显示条目数量",
                                checked = profile.showItemCounts,
                                onCheckedChange = { v -> onUpdateProfile { it.copy(showItemCounts = v) } },
                            )
                        }
                    }
                    item {
                        SettingsCard(title = "艺术家头像形状") {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ArtistAvatarShape.entries.forEach { shape ->
                                    FilterChip(
                                        selected = profile.artistAvatarShape == shape,
                                        onClick = { onUpdateProfile { it.copy(artistAvatarShape = shape) } },
                                        label = { Text(shape.displayName, fontSize = 12.sp) },
                                    )
                                }
                            }
                        }
                    }
                }

                AppearanceSubPage.PLAYER_BAR -> {
                    item {
                        SettingsCard(title = "正在播放页皮肤（6 套）") {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NowPlayingStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = profile.nowPlayingStyle == style,
                                        onClick = { onUpdateProfile { it.copy(nowPlayingStyle = style) } },
                                        label = { Text(style.displayName, fontSize = 12.sp) },
                                    )
                                }
                            }
                            Text("背景渲染模式", color = palette.muted, fontSize = 12.sp)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NowPlayingBgChoice.entries.forEach { bg ->
                                    FilterChip(
                                        selected = profile.nowPlayingBg == bg,
                                        onClick = { onUpdateProfile { it.copy(nowPlayingBg = bg) } },
                                        label = { Text(bg.displayName, fontSize = 12.sp) },
                                    )
                                }
                            }
                            Text("进度条样式", color = palette.muted, fontSize = 12.sp)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SeekBarStyleChoice.entries.forEach { sb ->
                                    FilterChip(
                                        selected = profile.seekBarStyle == sb,
                                        onClick = { onUpdateProfile { it.copy(seekBarStyle = sb) } },
                                        label = { Text(sb.displayName, fontSize = 12.sp) },
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("播放时封面缩放比例", color = palette.onBg, fontSize = 13.sp)
                                Text("${profile.coverPlayingScale}%", color = palette.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Slider(
                                value = profile.coverPlayingScale.toFloat(),
                                onValueChange = { v -> onUpdateProfile { it.copy(coverPlayingScale = v.toInt()) } },
                                valueRange = 95f..110f,
                            )
                            ToggleRow(
                                title = "黑胶唱片圆形封面",
                                checked = profile.vinylDiscCover,
                                onCheckedChange = { v -> onUpdateProfile { it.copy(vinylDiscCover = v) } },
                            )
                        }
                    }
                }

                AppearanceSubPage.LYRICS_V16 -> {
                    item {
                        SettingsCard(title = "Symfonium v16 歌词排版与特效") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("当前歌词字号", color = palette.onBg, fontSize = 13.sp)
                                Text("${profile.lyricsFontSizeSp} sp", color = palette.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Slider(
                                value = profile.lyricsFontSizeSp.toFloat(),
                                onValueChange = { v -> onUpdateProfile { it.copy(lyricsFontSizeSp = v.toInt()) } },
                                valueRange = 16f..30f,
                            )
                            ToggleRow(
                                title = "居中对齐歌词",
                                checked = profile.lyricsAlignCenter,
                                onCheckedChange = { v -> onUpdateProfile { it.copy(lyricsAlignCenter = v) } },
                            )
                            ToggleRow(
                                title = "远行渐隐景深",
                                checked = profile.lyricsFadeDistant,
                                onCheckedChange = { v -> onUpdateProfile { it.copy(lyricsFadeDistant = v) } },
                            )
                            ToggleRow(
                                title = "当前行柔光着色高亮",
                                checked = profile.lyricsGlowActive,
                                onCheckedChange = { v -> onUpdateProfile { it.copy(lyricsGlowActive = v) } },
                            )
                            ToggleRow(
                                title = "显示双语译文与罗马音",
                                checked = profile.showLyricsTranslation,
                                onCheckedChange = { v -> onUpdateProfile { it.copy(showLyricsTranslation = v, showLyricsRomanization = v) } },
                            )
                        }
                    }
                }

                AppearanceSubPage.SYMFONIUM_JSON -> {
                    item {
                        SettingsCard(title = "导出外观方案") {
                            Text(
                                text = "支持导出 Symfonium v16 兼容格式（含 style.d 映射）或 Celeste 原生全量配置 JSON。",
                                color = palette.muted,
                                fontSize = 12.sp,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(SymfoniumStyleParser.exportToSymfoniumJson(profile)))
                                        feedbackMsg = "已复制 Symfonium v16 兼容 JSON 到剪贴板"
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("导出 Symfonium JSON", fontSize = 12.sp)
                                }
                                OutlinedButton(onClick = {
                                    clipboard.setText(AnnotatedString(profile.toJson()))
                                    feedbackMsg = "已复制 Celeste 原生 JSON 到剪贴板"
                                }) {
                                    Text("导出 Celeste JSON", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    item {
                        SettingsCard(title = "导入 Symfonium / Celeste JSON") {
                            OutlinedTextField(
                                value = importText,
                                onValueChange = { importText = it },
                                placeholder = { Text("粘贴 Symfonium full_application_style JSON 或 Celeste JSON...", fontSize = 12.sp) },
                                minLines = 4,
                                maxLines = 8,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { runImport(importText) },
                                    enabled = importText.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("解析并应用", fontSize = 12.sp)
                                }
                                OutlinedButton(onClick = {
                                    val clip = clipboard.getText()?.text.orEmpty()
                                    if (clip.isNotBlank()) {
                                        importText = clip
                                        runImport(clip)
                                    } else {
                                        feedbackMsg = "剪贴板为空"
                                    }
                                }) {
                                    Text("从剪贴板一键导入", fontSize = 12.sp)
                                }
                            }
                            parseResult?.let { res ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.surfaceHigh,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = if (res.ok) "✓ 解析成功 · ${res.name} (${res.version})" else "✕ ${res.error}",
                                            color = if (res.ok) palette.accent else Color(0xFFFF6B6B),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        res.notes.forEach { note ->
                                            Text("• $note", color = palette.muted, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // ==================== LEVEL 2: CATEGORY DETAIL ====================
    val category = activeCategory
    if (category != null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = contentBottomPadding + 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                DrillHeader(
                    title = category.title,
                    subtitle = "设置",
                    onBack = { activeCategory = null },
                )
            }
            feedbackMsg?.let { msg ->
                item { FeedbackBanner(msg) }
            }

            when (category) {
                SettingsCategory.INTERFACE -> {
                    // 8 Built-In Presets (Material 3 Default + 7 Symfonium JSON Presets)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("内置风格预设（8 套）", color = palette.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "恢复默认",
                                    color = palette.muted,
                                    fontSize = 12.sp,
                                    modifier = Modifier.clickable {
                                        onUpdateProfile { UiProfile() }
                                        feedbackMsg = "已恢复默认 Material 3 外观"
                                    },
                                )
                            }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(UiProfile.BUILT_IN_PRESETS, key = { it.id }) { preset ->
                                    val selected = profile.activePresetId == preset.id
                                    Surface(
                                        modifier = Modifier
                                            .width(210.dp)
                                            .clickable {
                                                onUpdateProfile(preset.apply)
                                                feedbackMsg = "已应用「${preset.name}」"
                                            },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) palette.tonal.copy(alpha = 0.55f) else palette.rail,
                                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) palette.accent else palette.border),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(11.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(preset.swatchArgb)),
                                                )
                                                Text(
                                                    text = preset.badge,
                                                    color = palette.accent,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            }
                                            Text(
                                                text = preset.name,
                                                color = palette.onBg,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = preset.subtitle,
                                                color = palette.muted,
                                                fontSize = 11.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 7 Appearance Sub-Page Directory Entries
                    item {
                        Text(
                            text = "分层细粒度定制",
                            color = palette.accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    items(AppearanceSubPage.entries, key = { it.name }) { entry ->
                        val summary = when (entry) {
                            AppearanceSubPage.THEME_COLOR -> "${profile.themeMode.displayName} · ${profile.cardCornerRadiusDp}dp"
                            AppearanceSubPage.MATERIAL_MOTION -> "${profile.surfaceMaterial.displayName} · ${profile.motionStyle.displayName}"
                            AppearanceSubPage.NAV_HOME -> if (profile.floatingDoubleCapsule) "悬浮双胶囊" else "标准底栏"
                            AppearanceSubPage.LIBRARY_DETAIL -> "${profile.libraryTileStyle.displayName} · ${profile.libraryPortraitCols}列"
                            AppearanceSubPage.PLAYER_BAR -> "${profile.nowPlayingStyle.displayName} · ${profile.seekBarStyle.displayName}"
                            AppearanceSubPage.LYRICS_V16 -> "${profile.lyricsFontSizeSp}sp · ${if (profile.lyricsAlignCenter) "居中" else "左对齐"}"
                            AppearanceSubPage.SYMFONIUM_JSON -> "支持 v14–v16"
                        }
                        DirectoryRow(
                            title = entry.title,
                            subtitle = entry.subtitle,
                            valueHint = summary,
                            icon = entry.icon,
                            onClick = { activeAppearanceSubPage = entry },
                        )
                    }
                }

                SettingsCategory.PLAYBACK -> {
                    val chain = OpraPresetCatalog.buildSignalChain(
                        track = currentTrack,
                        dspEnabled = dspEnabled,
                        preampDb = dspPreampDb,
                        outputMode = outputMode,
                        dsdStrategy = dsdStrategy,
                    )
                    item {
                        SettingsCard(title = "实时音频信号链路") {
                            Text("1. 源文件：${chain.sourceSpec}", color = palette.onBg, fontSize = 13.sp)
                            Text("2. 音质分级：${chain.qualityTier}", color = palette.muted, fontSize = 12.sp)
                            Text("3. DSP 处理：${chain.dspSummary}", color = palette.muted, fontSize = 12.sp)
                            Text("4. 输出适配层：${chain.outputMode.label}", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    item {
                        SettingsCard(title = "输出模式与 DSD 策略（安卓底层直出适配层）") {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AndroidOutputMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = outputMode == mode,
                                        onClick = { outputMode = mode },
                                        label = { Text(mode.label, fontSize = 12.sp) },
                                    )
                                }
                            }
                            Text("DSD 解码策略", color = palette.muted, fontSize = 12.sp)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DsdOutputStrategy.entries.forEach { st ->
                                    FilterChip(
                                        selected = dsdStrategy == st,
                                        onClick = { dsdStrategy = st },
                                        label = { Text(st.label, fontSize = 12.sp) },
                                    )
                                }
                            }
                            Button(
                                onClick = onOpenDsp,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            ) {
                                Text("打开 DSP 机架 →")
                            }
                        }
                    }
                }

                SettingsCategory.LYRICS -> {
                    item {
                        SettingsCard(title = "歌词与系统悬浮窗") {
                            ToggleRow(
                                title = "显示双语译文歌词",
                                checked = profile.showLyricsTranslation,
                                onCheckedChange = { v -> onUpdateProfile { it.copy(showLyricsTranslation = v) } },
                            )
                            ToggleRow(
                                title = "显示罗马音歌词 (.romaji.lrc)",
                                checked = profile.showLyricsRomanization,
                                onCheckedChange = { v -> onUpdateProfile { it.copy(showLyricsRomanization = v) } },
                            )
                            ToggleRow(
                                title = "系统桌面悬浮歌词窗",
                                checked = profile.floatingLyricsEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && !Settings.canDrawOverlays(context)) {
                                        feedbackMsg = "请先在系统设置中允许 CelesteMusic 显示悬浮窗"
                                        val intent = Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}"),
                                        )
                                        runCatching { context.startActivity(intent) }
                                    } else {
                                        onUpdateProfile { it.copy(floatingLyricsEnabled = enabled) }
                                        if (enabled) FloatingLyricsService.start(context)
                                        else FloatingLyricsService.stop(context)
                                    }
                                },
                            )
                            OutlinedButton(onClick = {
                                activeCategory = SettingsCategory.INTERFACE
                                activeAppearanceSubPage = AppearanceSubPage.LYRICS_V16
                            }) {
                                Text("前往歌词外观 v16 细调 →")
                            }
                        }
                    }
                }

                SettingsCategory.SOURCES -> {
                    item {
                        SettingsCard(title = "媒体源与曲库管理") {
                            Text(
                                text = "支持本机 MediaStore + 同目录 .cue 自动分轨，以及 WebDAV / Subsonic / Jellyfin 多协议网络曲库（已配置 $networkSourceCount 个网络源）。",
                                color = palette.muted,
                                fontSize = 12.sp,
                            )
                            Button(
                                onClick = onOpenNetworkSources,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            ) {
                                Icon(Icons.Rounded.Cloud, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("管理多协议网络曲库")
                            }
                        }
                    }
                }

                SettingsCategory.CACHE -> {
                    item {
                        SettingsCard(title = "缓存与在线服务") {
                            Text("封面缓存由 Coil 自动管理，曲库与播放队列快照持久化于本地 Room SQLite。", color = palette.muted, fontSize = 12.sp)
                        }
                    }
                }

                SettingsCategory.SYSTEM -> {
                    item {
                        SettingsCard(title = "常规与系统集成") {
                            Text("• 已接入 Media3 MediaSessionService 锁屏与通知栏媒体控制", color = palette.onBg, fontSize = 13.sp)
                            Text("• 已启用蓝牙/有线耳机拔出自动暂停 (handleAudioBecomingNoisy)", color = palette.onBg, fontSize = 13.sp)
                            Text("• 已注册 4×1 桌面播控小组件 (CelesteWidgetProvider)", color = palette.onBg, fontSize = 13.sp)
                        }
                    }
                }

                SettingsCategory.ADVANCED -> {
                    item {
                        SettingsCard(title = "备份、诊断与关于") {
                            Text("CelesteMusicAndroid · 桌面外观引擎与竖屏高密度架构", color = palette.onBg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("当前生效方案：${profile.sourceAppName}", color = palette.muted, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        activeCategory = SettingsCategory.INTERFACE
                                        activeAppearanceSubPage = AppearanceSubPage.SYMFONIUM_JSON
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                ) {
                                    Text("打开 JSON 导入导出中心")
                                }
                                OutlinedButton(onClick = {
                                    onUpdateProfile { UiProfile() }
                                    feedbackMsg = "已重置为 Material 3 默认配置"
                                }) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("重置")
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // ==================== LEVEL 1: SETTINGS DIRECTORY + SEARCH ====================
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = contentBottomPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("设置", color = palette.onBg, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("搜索外观、Symfonium JSON、动效、输出...", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (searchQuery.isNotBlank()) {
            if (searchHits.isEmpty()) {
                item {
                    Text(
                        text = "未找到匹配「$searchQuery」的设置项",
                        color = palette.muted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            } else {
                items(searchHits) { hit ->
                    DirectoryRow(
                        title = hit.title,
                        subtitle = hit.subtitle,
                        valueHint = null,
                        icon = hit.appearanceSubPage?.icon ?: hit.category.icon,
                        onClick = {
                            activeCategory = hit.category
                            activeAppearanceSubPage = hit.appearanceSubPage
                            searchQuery = ""
                        },
                    )
                }
            }
        } else {
            items(SettingsCategory.entries, key = { it.name }) { cat ->
                val hint = when (cat) {
                    SettingsCategory.INTERFACE -> profile.surfaceMaterial.displayName
                    SettingsCategory.SOURCES -> "$networkSourceCount 个网络源"
                    SettingsCategory.PLAYBACK -> outputMode.label
                    else -> null
                }
                DirectoryRow(
                    title = cat.title,
                    subtitle = cat.subtitle,
                    valueHint = hint,
                    icon = cat.icon,
                    onClick = { activeCategory = cat },
                )
            }
        }
    }
}

@Composable
private fun DrillHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
) {
    val palette = LocalSymfoniumPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = palette.onBg)
        }
        Column {
            Text(subtitle, color = palette.muted, fontSize = 11.sp)
            Text(title, color = palette.onBg, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DirectoryRow(
    title: String,
    subtitle: String,
    valueHint: String?,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val palette = LocalSymfoniumPalette.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = palette.rail,
        border = BorderStroke(1.dp, palette.border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.tonal.copy(alpha = 0.55f),
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.padding(8.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = palette.onBg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = palette.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            valueHint?.let {
                Text(it, color = palette.accent, fontSize = 11.sp, maxLines = 1)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.muted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun FeedbackBanner(message: String) {
    val palette = LocalSymfoniumPalette.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        color = palette.tonal,
    ) {
        Text(
            text = message,
            color = palette.tonalText,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val palette = LocalSymfoniumPalette.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        color = palette.rail,
        border = BorderStroke(1.dp, palette.border),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, color = palette.onBg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = LocalSymfoniumPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = palette.onBg, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
