package com.celeste.musicplayer.ui.screens

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.celeste.musicplayer.lyrics.LyricsLoader
import com.celeste.musicplayer.model.MotionStyleChoice
import com.celeste.musicplayer.model.NowPlayingBgChoice
import com.celeste.musicplayer.model.NowPlayingStyle
import com.celeste.musicplayer.model.PlaybackOrderMode
import com.celeste.musicplayer.model.SeekBarStyleChoice
import com.celeste.musicplayer.model.SymfoniumStringFormatter
import com.celeste.musicplayer.model.TrackItem
import com.celeste.musicplayer.model.UiProfile
import com.celeste.musicplayer.model.formatDurationMs
import com.celeste.musicplayer.ui.components.AlbumCoverArt
import com.celeste.musicplayer.viewmodel.PlaybackUiState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

/**
 * Full-screen viewport-locked Now Playing sheet faithfully adapting all 7 Symfonium JSON styles.
 * Never scrolls the main player screen (only Lyrics & Queue scroll); cover art dynamically adapts
 * to available viewport height and width via BoxWithConstraints; style switches via a single top icon button.
 */
@Composable
fun NowPlayingSheet(
    playback: PlaybackUiState,
    profile: UiProfile,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onCycleOrderMode: () -> Unit,
    onCycleSpeed: () -> Unit,
    onSetSleepTimer: (Int?, Boolean) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSetRating: (String, Int) -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onRemoveQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onClearQueue: () -> Unit,
    onSelectStyle: (NowPlayingStyle) -> Unit = {},
) {
    val track = playback.currentTrack ?: return
    var showLyrics by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }

    val style = profile.nowPlayingStyle
    val isApple = style == NowPlayingStyle.APPLE_MUSIC
    val isQobuz = style == NowPlayingStyle.QOBUZ
    val isSymphi = style == NowPlayingStyle.SYMPHI
    val isSamsung = style == NowPlayingStyle.SAMSUNG_MUSIC
    val isStellar = style == NowPlayingStyle.STELLAR_MATERIAL
    val isSpotie = style == NowPlayingStyle.SPOTIE
    val isTidal = style == NowPlayingStyle.TIDAL

    val coverSeed = playback.dynamicCoverSeed ?: Color(profile.seedColorValue)

    val accent = when (style) {
        NowPlayingStyle.SPOTIE -> Color(0xFF1ED760)
        NowPlayingStyle.TIDAL -> Color.White
        NowPlayingStyle.QOBUZ -> Color(0xFFE6E9F0)
        NowPlayingStyle.SYMPHI -> Color(0xFF268BD2)
        NowPlayingStyle.APPLE_MUSIC -> Color(0xFFFA2E47)
        NowPlayingStyle.STELLAR_MATERIAL -> lerp(coverSeed, Color(0xFFFF5436), 0.25f)
        NowPlayingStyle.SAMSUNG_MUSIC -> lerp(coverSeed, Color.White, 0.35f)
    }
    val onAccent = if (accent.luminance() > 0.42f) Color(0xFF0A0B0D) else Color.White

    val fgPrimary = if (isSymphi) Color(0xFFEEE8D5) else Color.White
    val fgMuted = if (isSymphi) Color(0xB0EEE8D5) else Color(0xB3FFFFFF)

    val bgBrush = when {
        isTidal || profile.nowPlayingBg == NowPlayingBgChoice.PURE_BLACK -> {
            Brush.verticalGradient(listOf(Color.Black, Color.Black))
        }
        isSamsung -> {
            Brush.radialGradient(
                colors = listOf(coverSeed.copy(alpha = 0.34f), Color(0xFF0A0A0C), Color.Black),
                radius = 900f,
            )
        }
        isSpotie -> {
            Brush.verticalGradient(
                listOf(
                    lerp(Color(0xFF121212), coverSeed, 0.52f),
                    Color(0xFF121212),
                    Color(0xFF0B0B0B),
                ),
            )
        }
        isQobuz -> {
            Brush.verticalGradient(
                listOf(
                    lerp(Color(0xFF18181A), coverSeed, 0.22f),
                    Color(0xFF121212),
                    Color(0xFF0D0D0F),
                ),
            )
        }
        isSymphi -> {
            val baseSea = profile.customBgArgb?.let { Color(it) } ?: Color(0xFF002B36)
            Brush.verticalGradient(
                listOf(
                    lerp(baseSea, Color(0xFF073642), 0.55f),
                    baseSea,
                    Color(0xFF001B22),
                ),
            )
        }
        isStellar -> {
            Brush.verticalGradient(
                listOf(
                    lerp(Color(0xFF161312), coverSeed, 0.36f),
                    lerp(Color(0xFF100E0D), coverSeed, 0.14f),
                    Color(0xFF0B0A09),
                ),
            )
        }
        else -> {
            Brush.verticalGradient(
                listOf(
                    lerp(Color(0xFF121014), coverSeed, 0.44f),
                    lerp(Color(0xFF0B0A0D), coverSeed, 0.22f),
                    Color(0xFF08080A),
                ),
            )
        }
    }

    val qualityLine = remember(track, profile.qualityStringTemplate) {
        SymfoniumStringFormatter.format(profile.qualityStringTemplate, track.toTemplateVars())
            .ifBlank { track.compactQuality }
    }

    val coverShape = if (profile.vinylDiscCover) {
        CircleShape
    } else {
        when (style) {
            NowPlayingStyle.TIDAL -> RoundedCornerShape(5.dp)
            NowPlayingStyle.QOBUZ -> RoundedCornerShape(6.dp)
            NowPlayingStyle.SPOTIE -> RoundedCornerShape(10.dp)
            NowPlayingStyle.APPLE_MUSIC -> RoundedCornerShape(14.dp)
            NowPlayingStyle.SYMPHI -> RoundedCornerShape(20.dp)
            NowPlayingStyle.SAMSUNG_MUSIC -> RoundedCornerShape(22.dp)
            NowPlayingStyle.STELLAR_MATERIAL -> RoundedCornerShape(28.dp)
        }
    }

    val centeredMeta = isSamsung || isQobuz
    val titleAlignment = if (centeredMeta) Alignment.CenterHorizontally else Alignment.Start
    val titleTextAlign = if (centeredMeta) TextAlign.Center else TextAlign.Start

    val effectiveSeekStyle = when (style) {
        NowPlayingStyle.QOBUZ, NowPlayingStyle.SAMSUNG_MUSIC -> SeekBarStyleChoice.CLASSIC
        NowPlayingStyle.APPLE_MUSIC, NowPlayingStyle.SPOTIE -> SeekBarStyleChoice.CAPSULE
        NowPlayingStyle.SYMPHI -> SeekBarStyleChoice.SQUIGGLY
        NowPlayingStyle.TIDAL, NowPlayingStyle.STELLAR_MATERIAL -> SeekBarStyleChoice.WAVE_BARS
    }

    val orderIcon = when (playback.orderMode) {
        PlaybackOrderMode.RANDOM -> Icons.Rounded.Shuffle
        PlaybackOrderMode.TRACK_LOOP -> Icons.Rounded.RepeatOne
        PlaybackOrderMode.TRACK_ONCE -> Icons.Rounded.StopCircle
        else -> Icons.Rounded.Repeat
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Clean Single-Row Top Bar: Dismiss + Quality/Album Context + Single Palette Icon Button
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (isApple) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp, bottom = 4.dp)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(fgPrimary.copy(alpha = 0.4f))
                            .clickable(onClick = onDismiss),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "收起正在播放",
                            tint = fgPrimary,
                            modifier = Modifier.size(26.dp),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        when {
                            isQobuz -> {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0x1FF5B846),
                                    border = BorderStroke(1.dp, Color(0x55F5B846)),
                                ) {
                                    Text(
                                        text = "${if (track.isHiRes) "Hi-Res AUDIO" else "CD LOSSLESS"} | $qualityLine",
                                        color = Color(0xFFFDE68A),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            isStellar -> {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.1f),
                                ) {
                                    Text(
                                        text = "${if (track.isLossless) "✦ LOSSLESS ✦" else "HI-FI"} · $qualityLine",
                                        color = accent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            else -> {
                                Text(
                                    text = if (isSpotie) "正在播放自专辑" else qualityLine,
                                    color = fgMuted,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = track.album,
                                    color = fgPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // Single unobtrusive icon button to cycle the 7 Now Playing styles
                    IconButton(
                        onClick = {
                            val entries = NowPlayingStyle.entries
                            val next = entries[(entries.indexOf(style) + 1) % entries.size]
                            onSelectStyle(next)
                        },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "切换播放页样式",
                            tint = fgPrimary.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Viewport-Adaptive Center Stage (Artwork dynamically fits remaining height; ONLY Lyrics scrolls)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (!showLyrics) {
                    val artSize = min(maxWidth * 0.86f, maxHeight * 0.94f).coerceAtLeast(140.dp)
                    val targetScale = if (playback.isPlaying) {
                        (profile.coverPlayingScale.coerceIn(96, 106) / 100f)
                    } else if (isApple) {
                        0.90f
                    } else {
                        0.95f
                    }
                    val animSpec: AnimationSpec<Float> = when (profile.motionStyle) {
                        MotionStyleChoice.BILI_SPRING -> spring(dampingRatio = 0.62f, stiffness = 360f)
                        MotionStyleChoice.REDUCED -> tween(durationMillis = 80)
                        MotionStyleChoice.MATERIAL -> tween(durationMillis = 260)
                    }
                    val coverScale by animateFloatAsState(
                        targetValue = targetScale,
                        animationSpec = animSpec,
                        label = "coverScale",
                    )

                    val coverBorderModifier = when {
                        isQobuz -> Modifier.border(1.dp, Color.White.copy(alpha = 0.16f), coverShape)
                        isSymphi -> Modifier.border(1.dp, Color(0x38EEE8D5), coverShape)
                        isTidal -> Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), coverShape)
                        else -> Modifier
                    }

                    Box(contentAlignment = Alignment.Center) {
                        if (isSamsung) {
                            Box(
                                modifier = Modifier
                                    .size(artSize * 1.12f)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(coverSeed.copy(alpha = 0.45f), Color.Transparent),
                                        ),
                                        CircleShape,
                                    ),
                            )
                        }
                        AlbumCoverArt(
                            artUri = track.albumArtUri,
                            contentDescription = track.title,
                            modifier = Modifier
                                .size(artSize)
                                .graphicsLayer(scaleX = coverScale, scaleY = coverScale)
                                .then(coverBorderModifier),
                            shape = coverShape,
                            iconSize = 56.dp,
                        )
                    }
                } else {
                    SyncedLyricsView(
                        playback = playback,
                        profile = profile,
                        accent = if (isTidal) Color(0xFF38E1D6) else accent,
                        fgPrimary = fgPrimary,
                        fgMuted = fgMuted,
                        forceCenter = isQobuz || isSamsung,
                        forceGlow = isTidal || isApple || isSymphi,
                        onSeekTo = onSeekTo,
                    )
                }
            }

            // Title, Artist, TIDAL MAX Badge, 5-Star Rating & Favorite
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = titleAlignment,
                    ) {
                        Text(
                            text = track.title,
                            color = fgPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = titleTextAlign,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isSpotie) track.artist else "${track.artist} · ${track.album}",
                            color = fgMuted,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = titleTextAlign,
                        )
                        if (isTidal) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0x20F5B846),
                                    border = BorderStroke(1.dp, Color(0xBBF5B846)),
                                ) {
                                    Text(
                                        text = if (track.isHiRes) "MAX" else "HIGH",
                                        color = Color(0xFFFCD34D),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                                Text(
                                    text = qualityLine,
                                    color = fgMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (!isSamsung) {
                        Surface(
                            onClick = { onToggleFavorite(track.id) },
                            shape = CircleShape,
                            color = if (isApple) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.08f),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = if (track.isFavorite) "取消收藏" else "收藏",
                                    tint = if (track.isFavorite) {
                                        when {
                                            isSpotie -> Color(0xFF1ED760)
                                            isApple -> Color(0xFFFA2E47)
                                            else -> Color(0xFFF43F5E)
                                        }
                                    } else {
                                        fgPrimary.copy(alpha = 0.85f)
                                    },
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }

                // Compact 5-Star Rating Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (centeredMeta) Arrangement.Center else Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (star in 1..5) {
                        val filled = star <= track.rating
                        IconButton(
                            onClick = { onSetRating(track.id, if (track.rating == star) 0 else star) },
                            modifier = Modifier.size(26.dp),
                        ) {
                            Icon(
                                imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "$star 星评分",
                                tint = if (filled) {
                                    if (isSpotie) Color(0xFF1ED760) else Color(0xFFF5B846)
                                } else {
                                    fgPrimary.copy(alpha = 0.30f)
                                },
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }

            // Samsung Music signature Action Strip ABOVE the Seek Bar
            if (isSamsung) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { onToggleFavorite(track.id) }, modifier = Modifier.size(38.dp)) {
                            Icon(
                                imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "收藏",
                                tint = if (track.isFavorite) Color(0xFFF43F5E) else fgPrimary.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = { showLyrics = !showLyrics }, modifier = Modifier.size(38.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Lyrics,
                                contentDescription = "歌词",
                                tint = if (showLyrics) accent else fgPrimary.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = onCycleSpeed, modifier = Modifier.size(38.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = "倍速",
                                tint = fgPrimary.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = { showQueueDialog = true }, modifier = Modifier.size(38.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = "队列",
                                tint = fgPrimary.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // Seek Bar + Transport (Symphi wraps them inside a BiliPai Liquid Glass Capsule)
            val safeDuration = playback.durationMs.coerceAtLeast(1L)
            val progressFraction = (playback.positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
            val seekAccent = if (isTidal || isQobuz || isApple) Color.White else accent

            val controlsContent: @Composable () -> Unit = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (effectiveSeekStyle == SeekBarStyleChoice.WAVE_BARS) {
                        WaveProgressPreview(
                            progress = progressFraction,
                            trackSeed = track.id.hashCode(),
                            accent = seekAccent,
                        )
                    }
                    Slider(
                        value = playback.positionMs.coerceIn(0L, safeDuration).toFloat(),
                        onValueChange = { onSeekTo(it.toLong()) },
                        valueRange = 0f..safeDuration.toFloat(),
                        modifier = Modifier.height(32.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = if (isSpotie) Color.White else seekAccent,
                            activeTrackColor = seekAccent,
                            inactiveTrackColor = fgPrimary.copy(alpha = 0.22f),
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = formatDurationMs(playback.positionMs),
                            color = fgMuted,
                            fontSize = 11.sp,
                        )
                        Text(
                            text = if (isApple) {
                                if (track.isHiRes) "Hi-Res 无损" else if (track.isLossless) "无损" else playback.orderMode.label
                            } else {
                                playback.orderMode.label
                            },
                            color = fgMuted.copy(alpha = 0.78f),
                            fontSize = 11.sp,
                        )
                        Text(
                            text = formatDurationMs(playback.durationMs),
                            color = fgMuted,
                            fontSize = 11.sp,
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    val orderActiveTint = when {
                        playback.orderMode == PlaybackOrderMode.SEQUENTIAL -> fgMuted
                        isSpotie -> Color(0xFF1ED760)
                        isTidal -> Color(0xFF38E1D6)
                        else -> accent
                    }

                    if (isStellar) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                onClick = onCycleOrderMode,
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.08f),
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(orderIcon, contentDescription = playback.orderMode.label, tint = orderActiveTint, modifier = Modifier.size(19.dp))
                                }
                            }
                            Surface(
                                onClick = onPrevious,
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White.copy(alpha = 0.13f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首", tint = Color.White, modifier = Modifier.size(26.dp))
                                }
                            }
                            Surface(
                                onClick = onTogglePlay,
                                shape = RoundedCornerShape(22.dp),
                                color = accent,
                                modifier = Modifier
                                    .weight(1.35f)
                                    .height(56.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (playback.isPlaying) "暂停" else "播放",
                                        tint = onAccent,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }
                            Surface(
                                onClick = onNext,
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White.copy(alpha = 0.13f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = "下一首", tint = Color.White, modifier = Modifier.size(26.dp))
                                }
                            }
                            Surface(
                                onClick = { showQueueDialog = true },
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.08f),
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "队列", tint = fgPrimary, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    } else if (isApple) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = onCycleOrderMode) {
                                Icon(orderIcon, contentDescription = playback.orderMode.label, tint = orderActiveTint)
                            }
                            IconButton(onClick = onPrevious, modifier = Modifier.size(50.dp)) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首", tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                            IconButton(onClick = onTogglePlay, modifier = Modifier.size(60.dp)) {
                                Icon(
                                    imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playback.isPlaying) "暂停" else "播放",
                                    tint = Color.White,
                                    modifier = Modifier.size(44.dp),
                                )
                            }
                            IconButton(onClick = onNext, modifier = Modifier.size(50.dp)) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "下一首", tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                            IconButton(onClick = { showQueueDialog = true }) {
                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "队列", tint = Color.White.copy(alpha = 0.85f))
                            }
                        }
                    } else {
                        val playBg = if (isSymphi) accent else Color.White
                        val playIconTint = if (isSymphi) onAccent else Color(0xFF0A0A0C)
                        val playShape = if (isSymphi) RoundedCornerShape(20.dp) else CircleShape
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = onCycleOrderMode) {
                                Icon(orderIcon, contentDescription = playback.orderMode.label, tint = orderActiveTint)
                            }
                            IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首", tint = fgPrimary, modifier = Modifier.size(32.dp))
                            }
                            Surface(
                                onClick = onTogglePlay,
                                shape = playShape,
                                color = playBg,
                                modifier = Modifier.size(58.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (playback.isPlaying) "暂停" else "播放",
                                        tint = playIconTint,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }
                            IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "下一首", tint = fgPrimary, modifier = Modifier.size(32.dp))
                            }
                            IconButton(onClick = { showQueueDialog = true }) {
                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "队列", tint = fgPrimary.copy(alpha = 0.85f))
                            }
                        }
                    }
                }
            }

            if (isSymphi) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color(0xC2073642),
                    border = BorderStroke(1.dp, Color(0x33EEE8D5)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                ) {
                    Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        controlsContent()
                    }
                }
            } else {
                controlsContent()
            }

            // Compact Bottom Utility Dock (2nd Floating Capsule for Symphi)
            val utilityRow: @Composable () -> Unit = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { showLyrics = !showLyrics }) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = if (showLyrics) accent else fgPrimary.copy(alpha = 0.78f),
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showLyrics) "封面" else "歌词",
                            color = if (showLyrics) accent else fgPrimary.copy(alpha = 0.82f),
                            fontSize = 12.sp,
                        )
                    }
                    TextButton(onClick = onCycleSpeed) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = fgPrimary.copy(alpha = 0.8f),
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = String.format(Locale.US, "%.2gx", playback.playbackSpeed),
                            color = fgPrimary.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                        )
                    }
                    TextButton(onClick = { showSleepDialog = true }) {
                        val activeSleep = playback.sleepTimerRemainingSec != null || playback.stopAfterCurrentTrack
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = null,
                            tint = if (activeSleep) accent else fgPrimary.copy(alpha = 0.8f),
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when {
                                playback.stopAfterCurrentTrack -> "播完即停"
                                playback.sleepTimerRemainingSec != null -> formatDurationMs(playback.sleepTimerRemainingSec * 1000L)
                                else -> "定时"
                            },
                            color = if (activeSleep) accent else fgPrimary.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                        )
                    }
                }
            }

            if (isSymphi) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xC2073642),
                    border = BorderStroke(1.dp, Color(0x33EEE8D5)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    utilityRow()
                }
            } else {
                utilityRow()
            }
        }
    }

    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text("睡眠定时") },
            text = {
                Column {
                    listOf(
                        Triple("关闭定时", null, false),
                        Triple("播完当前曲目后暂停", null, true),
                        Triple("15 分钟后停止", 15, false),
                        Triple("30 分钟后停止", 30, false),
                        Triple("60 分钟后停止", 60, false),
                        Triple("90 分钟后停止", 90, false),
                    ).forEach { (label, mins, stopAfter) ->
                        TextButton(
                            onClick = {
                                onSetSleepTimer(mins, stopAfter)
                                showSleepDialog = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(label, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepDialog = false }) { Text("关闭") }
            },
        )
    }

    if (showQueueDialog) {
        AlertDialog(
            onDismissRequest = { showQueueDialog = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("播放队列 (${playback.queue.size})", fontSize = 17.sp)
                    if (playback.queue.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onClearQueue()
                                showQueueDialog = false
                                onDismiss()
                            },
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "清空队列")
                        }
                    }
                }
            },
            text = {
                LazyColumn(modifier = Modifier.height(360.dp)) {
                    itemsIndexed(playback.queue, key = { i, t -> "${i}_${t.id}" }) { index, item ->
                        EditableQueueRow(
                            track = item,
                            active = index == playback.currentIndex,
                            canMoveUp = index > 0,
                            canMoveDown = index < playback.queue.lastIndex,
                            onPlay = {
                                onPlayQueueIndex(index)
                                showQueueDialog = false
                            },
                            onMoveUp = { onMoveQueueItem(index, index - 1) },
                            onMoveDown = { onMoveQueueItem(index, index + 1) },
                            onRemove = { onRemoveQueueIndex(index) },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQueueDialog = false }) { Text("完成") }
            },
        )
    }
}

@Composable
private fun WaveProgressPreview(
    progress: Float,
    trackSeed: Int,
    accent: Color,
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(20.dp)
            .padding(horizontal = 4.dp),
    ) {
        val barCount = 36
        val gap = 4f
        val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(3f)
        for (i in 0 until barCount) {
            val phase = (trackSeed * 0.01f) + i * 0.55f
            val hNorm = 0.25f + 0.72f * abs(sin(phase))
            val barH = size.height * hNorm
            val x = i * (barWidth + gap)
            val y = (size.height - barH) / 2f
            val filled = (i.toFloat() / barCount) <= progress
            drawRoundRect(
                color = if (filled) accent else Color.White.copy(alpha = 0.24f),
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
private fun EditableQueueRow(
    track: TrackItem,
    active: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onPlay: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist,
                fontSize = 11.sp,
                color = Color.Gray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.ArrowUpward, contentDescription = "上移", modifier = Modifier.size(16.dp))
        }
        IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.ArrowDownward, contentDescription = "下移", modifier = Modifier.size(16.dp))
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "移除", modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun SyncedLyricsView(
    playback: PlaybackUiState,
    profile: UiProfile,
    accent: Color,
    fgPrimary: Color,
    fgMuted: Color,
    forceCenter: Boolean,
    forceGlow: Boolean,
    onSeekTo: (Long) -> Unit,
) {
    val lines = playback.lyrics
    if (lines.isEmpty()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "未找到同目录 .lrc 歌词文件",
                color = fgPrimary.copy(alpha = 0.85f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "将同名 .lrc（以及可选 .romaji.lrc）与音频放在同一文件夹即可自动加载",
                color = fgMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    val activeIdx = LyricsLoader.activeLineIndex(lines, playback.positionMs)
    val listState = rememberLazyListState()

    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) {
            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }

    val centered = profile.lyricsAlignCenter || forceCenter
    val lyricAlign = if (centered) TextAlign.Center else TextAlign.Start
    val activeFontWeight = FontWeight(profile.lyricsFontWeight.coerceIn(400, 900))
    val activeSizeSp = profile.lyricsFontSizeSp.coerceIn(18, 30)
    val glow = profile.lyricsGlowActive || forceGlow

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        itemsIndexed(lines) { index, line ->
            val isActive = index == activeIdx
            val dist = abs(index - activeIdx)
            val lineAlpha = when {
                isActive -> 1f
                profile.lyricsFadeDistant -> (0.58f - (dist - 1) * 0.11f).coerceIn(0.18f, 0.58f)
                else -> 0.48f
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSeekTo(line.timeMs) }
                    .padding(vertical = 2.dp),
                horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
            ) {
                Text(
                    text = line.text,
                    color = if (isActive && glow) {
                        lerp(fgPrimary, accent, 0.25f)
                    } else {
                        fgPrimary.copy(alpha = lineAlpha)
                    },
                    fontSize = if (isActive) activeSizeSp.sp else (activeSizeSp - 4).coerceAtLeast(14).sp,
                    fontWeight = if (isActive) activeFontWeight else FontWeight.Normal,
                    lineHeight = (activeSizeSp + 8).sp,
                    textAlign = lyricAlign,
                )
                if (profile.showLyricsTranslation && !line.translation.isNullOrBlank()) {
                    Text(
                        text = line.translation,
                        color = if (isActive) accent else fgPrimary.copy(alpha = (lineAlpha * 0.85f).coerceIn(0.15f, 0.5f)),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        textAlign = lyricAlign,
                    )
                }
                if (profile.showLyricsRomanization && !line.romanization.isNullOrBlank()) {
                    Text(
                        text = line.romanization,
                        color = fgPrimary.copy(alpha = if (isActive) 0.72f else (lineAlpha * 0.65f).coerceIn(0.12f, 0.4f)),
                        fontSize = 12.sp,
                        textAlign = lyricAlign,
                    )
                }
            }
        }
    }
}
