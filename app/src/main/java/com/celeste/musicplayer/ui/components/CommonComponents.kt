package com.celeste.musicplayer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.celeste.musicplayer.model.ArtistAvatarShape
import com.celeste.musicplayer.model.TrackItem
import com.celeste.musicplayer.ui.theme.LocalSymfoniumPalette

fun ArtistAvatarShape.toComposeShape(): Shape = when (this) {
    ArtistAvatarShape.CIRCLE -> CircleShape
    ArtistAvatarShape.ROUNDED_SQUARE -> RoundedCornerShape(16.dp)
    ArtistAvatarShape.SQUIRCLE -> RoundedCornerShape(22.dp)
    ArtistAvatarShape.SQUARE -> RoundedCornerShape(4.dp)
}

@Composable
fun AlbumCoverArt(
    artUri: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    iconSize: Dp = 24.dp,
) {
    val palette = LocalSymfoniumPalette.current
    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.surfaceHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (artUri.isNotBlank()) {
            SubcomposeAsyncImage(
                model = artUri,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
                error = {
                    CoverFallback(iconSize = iconSize)
                },
            )
        } else {
            CoverFallback(iconSize = iconSize)
        }
    }
}

@Composable
private fun CoverFallback(iconSize: Dp) {
    val palette = LocalSymfoniumPalette.current
    Box(
        modifier = Modifier
            .background(
                Brush.linearGradient(
                    listOf(palette.surfaceHigh, palette.tonal.copy(alpha = 0.55f))
                )
            )
            .fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = palette.accent.copy(alpha = 0.85f),
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Adaptive mini-player supporting Material 3 solid, Studio Frosted, BiliPai Liquid Glass,
 * and Symphi floating double-capsule geometry.
 */
@Composable
fun LiquidGlassMiniPlayer(
    track: TrackItem,
    isPlaying: Boolean,
    progress: Float,
    liquidGlassEnabled: Boolean,
    onOpenNowPlaying: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    floatingCapsule: Boolean = false,
    surfaceMaterial: com.celeste.musicplayer.model.SurfaceMaterialChoice =
        if (liquidGlassEnabled) com.celeste.musicplayer.model.SurfaceMaterialChoice.LIQUID_GLASS
        else com.celeste.musicplayer.model.SurfaceMaterialChoice.SOLID_M3,
) {
    val palette = LocalSymfoniumPalette.current
    val isGlass = surfaceMaterial == com.celeste.musicplayer.model.SurfaceMaterialChoice.LIQUID_GLASS
    val isFrosted = surfaceMaterial == com.celeste.musicplayer.model.SurfaceMaterialChoice.FROSTED
    val bgAlpha = when {
        isGlass -> 0.80f
        isFrosted -> 0.90f
        else -> 0.99f
    }
    val borderColor = when {
        isGlass -> Color.White.copy(alpha = if (palette.isDark) 0.22f else 0.55f)
        isFrosted -> Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.30f)
        else -> palette.border
    }
    val containerShape = if (floatingCapsule) CircleShape else RoundedCornerShape(18.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (floatingCapsule) 16.dp else 12.dp,
                vertical = if (floatingCapsule) 4.dp else 6.dp,
            ),
        shape = containerShape,
        color = palette.barBg.copy(alpha = bgAlpha),
        border = BorderStroke(if (isGlass) 1.2.dp else 1.dp, borderColor),
        shadowElevation = when {
            isGlass -> 12.dp
            floatingCapsule -> 8.dp
            isFrosted -> 6.dp
            else -> 3.dp
        },
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenNowPlaying)
                    .padding(horizontal = if (floatingCapsule) 14.dp else 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlbumCoverArt(
                    artUri = track.albumArtUri,
                    contentDescription = track.title,
                    modifier = Modifier.size(40.dp),
                    shape = if (floatingCapsule) CircleShape else RoundedCornerShape(10.dp),
                    iconSize = 18.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = palette.barFg,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(track.artist)
                            if (track.qualityTier.isNotEmpty()) {
                                append(" · ")
                                append(track.qualityTier)
                            }
                        },
                        color = palette.barFg.copy(alpha = 0.72f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onTogglePlay) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "暂停" else "播放",
                        tint = palette.barFg,
                    )
                }
                IconButton(onClick = onNext) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "下一首",
                        tint = palette.barFg,
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = palette.accent,
                trackColor = palette.barFg.copy(alpha = 0.14f),
            )
        }
    }
}

/**
 * Symfonium-style SortBar with direct checkmark dropdown + independent Asc/Desc toggle.
 */
@Composable
fun <T> SymfoniumSortBar(
    countText: String,
    selectedLabel: String,
    ascending: Boolean,
    options: List<Pair<T, String>>,
    selectedOption: T,
    onSelectOption: (T) -> Unit,
    onToggleDirection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSymfoniumPalette.current
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = countText,
            color = palette.muted,
            fontSize = 12.sp,
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.rail,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.clickable { expanded = true },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sort,
                            contentDescription = "排序字段",
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = selectedLabel,
                            color = palette.onBg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    options.forEach { (option, label) ->
                        val isSelected = option == selectedOption
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = label,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) palette.accent else palette.onBg,
                                )
                            },
                            trailingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else null,
                            onClick = {
                                onSelectOption(option)
                                expanded = false
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            IconButton(
                onClick = onToggleDirection,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = if (ascending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                    contentDescription = if (ascending) "升序" else "降序",
                    tint = palette.onBg,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
