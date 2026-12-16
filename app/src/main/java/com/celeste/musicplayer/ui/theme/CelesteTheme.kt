package com.celeste.musicplayer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.celeste.musicplayer.model.ColorSourceChoice
import com.celeste.musicplayer.model.PaletteStyleChoice
import com.celeste.musicplayer.model.ThemeModeChoice
import com.celeste.musicplayer.model.UiProfile

/**
 * Dynamic Material 3 + Symfonium JSON palette resolver for CelesteMusicAndroid.
 * Honors custom scheme overrides from all 7 Symfonium JSON presets (OLED pure black,
 * Qobuz charcoal, Spotie carbon, Solarized Deep Sea teal, Apple charcoal, Stellar warm obsidian)
 * and never forces deep slate-blue on non-default presets.
 */
@Immutable
data class SymfoniumPalette(
    val isDark: Boolean,
    val bg: Color,
    val rail: Color,
    val surfaceHigh: Color,
    val tonal: Color,
    val tonalText: Color,
    val accent: Color,
    val onAccent: Color,
    val onBg: Color,
    val muted: Color,
    val barBg: Color,
    val barFg: Color,
    val border: Color,
) {
    companion object {
        val DarkDefault = SymfoniumPalette(
            isDark = true,
            bg = Color(0xFF10131A),
            rail = Color(0xFF161B25),
            surfaceHigh = Color(0xFF232938),
            tonal = Color(0xFF2B354B),
            tonalText = Color(0xFFDCE6FF),
            accent = Color(0xFF8FB2FF),
            onAccent = Color(0xFF0A1224),
            onBg = Color(0xFFEEF0F4),
            muted = Color(0xFF9AA0AA),
            barBg = Color(0xFF181D27),
            barFg = Color.White,
            border = Color(0x28FFFFFF),
        )

        val AmoledDefault = SymfoniumPalette(
            isDark = true,
            bg = Color(0xFF000000),
            rail = Color(0xFF0A0A0C),
            surfaceHigh = Color(0xFF17171A),
            tonal = Color(0xFF222226),
            tonalText = Color(0xFFF3F4F6),
            accent = Color(0xFFE5E7EB),
            onAccent = Color(0xFF09090B),
            onBg = Color(0xFFFAFAFA),
            muted = Color(0xFF9CA3AF),
            barBg = Color(0xFF0D0D0F),
            barFg = Color.White,
            border = Color(0x24FFFFFF),
        )

        val LightDefault = SymfoniumPalette(
            isDark = false,
            bg = Color(0xFFF6F7FA),
            rail = Color(0xFFEAEDF3),
            surfaceHigh = Color(0xFFDDE3EF),
            tonal = Color(0xFFD7E2FF),
            tonalText = Color(0xFF162B56),
            accent = Color(0xFF2F62D6),
            onAccent = Color.White,
            onBg = Color(0xFF16181D),
            muted = Color(0xFF5E6573),
            barBg = Color(0xFFECEEF2),
            barFg = Color(0xFF16181D),
            border = Color(0x260F172A),
        )

        fun fromProfile(
            profile: UiProfile,
            systemDark: Boolean,
            dynamicCoverSeed: Color?,
        ): SymfoniumPalette {
            val isDark = when (profile.themeMode) {
                ThemeModeChoice.LIGHT -> false
                ThemeModeChoice.DARK, ThemeModeChoice.AMOLED -> true
                ThemeModeChoice.SYSTEM -> systemDark
            }
            val isAmoled = profile.themeMode == ThemeModeChoice.AMOLED
            val isMonochrome = profile.paletteStyle == PaletteStyleChoice.MONOCHROME
            val isDefaultCeleste =
                profile.activePresetId == "celesteDefault" &&
                    profile.colorSource == ColorSourceChoice.SYMFONIUM_BLUE &&
                    profile.customBgArgb == null

            val rawSeed = when (profile.colorSource) {
                ColorSourceChoice.DYNAMIC_COVER -> dynamicCoverSeed ?: Color(profile.seedColorValue)
                ColorSourceChoice.CUSTOM_SEED -> Color(profile.seedColorValue)
                ColorSourceChoice.SYMFONIUM_BLUE -> if (isDark) DarkDefault.accent else LightDefault.accent
            }
            val accent = if (isDark) {
                if (rawSeed.luminance() < 0.14f) lerp(rawSeed, Color.White, 0.25f) else rawSeed
            } else {
                if (rawSeed.luminance() > 0.65f) lerp(rawSeed, Color.Black, 0.35f) else rawSeed
            }
            val onAccent = if (accent.luminance() > 0.42f) Color(0xFF0A0B0E) else Color.White

            val resolved: SymfoniumPalette = if (!isDark) {
                val bg = if (isMonochrome) Color(0xFFF5F5F6) else lerp(Color(0xFFF6F7FA), accent, 0.04f)
                val rail = lerp(bg, Color.Black, 0.04f)
                val high = lerp(bg, accent, 0.09f)
                val tonal = if (isMonochrome) Color(0xFFE5E6EA) else lerp(Color.White, accent, 0.18f)
                val tonalText = if (isMonochrome) Color(0xFF18181B) else lerp(accent, Color.Black, 0.58f)
                LightDefault.copy(
                    bg = bg,
                    rail = rail,
                    surfaceHigh = high,
                    tonal = tonal,
                    tonalText = tonalText,
                    accent = accent,
                    onAccent = onAccent,
                    barBg = rail,
                )
            } else if (profile.customBgArgb != null) {
                val bg = if (isAmoled) Color.Black else Color(profile.customBgArgb)
                val rail = profile.customRailArgb?.let { Color(it) }
                    ?: if (isAmoled) Color(0xFF080808) else lerp(bg, Color.White, 0.035f)
                val surface = profile.customSurfaceArgb?.let { Color(it) }
                    ?: if (isAmoled) Color(0xFF121212) else lerp(bg, Color.White, 0.065f)
                val surfaceHigh = lerp(surface, Color.White, 0.07f)
                val tonal = profile.customTonalArgb?.let { Color(it) }
                    ?: if (isMonochrome) lerp(surface, Color.White, 0.1f) else lerp(surface, accent, 0.28f)
                val onBg = profile.customOnBgArgb?.let { Color(it) } ?: Color(0xFFF2F3F5)
                val muted = lerp(onBg, bg, 0.44f)
                SymfoniumPalette(
                    isDark = true,
                    bg = bg,
                    rail = rail,
                    surfaceHigh = surfaceHigh,
                    tonal = tonal,
                    tonalText = if (isMonochrome) onBg else lerp(accent, Color.White, 0.72f),
                    accent = accent,
                    onAccent = onAccent,
                    onBg = onBg,
                    muted = muted,
                    barBg = surface,
                    barFg = onBg,
                    border = Color(0x22FFFFFF),
                )
            } else if (isAmoled) {
                val tint = if (isMonochrome) 0f else 0.07f
                val surface = lerp(Color(0xFF121213), accent, tint)
                val high = lerp(Color(0xFF1C1C1F), accent, tint * 1.2f)
                val tonal = if (isMonochrome) Color(0xFF242426) else lerp(Color(0xFF151518), accent, 0.28f)
                AmoledDefault.copy(
                    bg = Color.Black,
                    rail = Color(0xFF080808),
                    surfaceHigh = high,
                    tonal = tonal,
                    tonalText = if (isMonochrome) Color(0xFFF4F4F6) else lerp(accent, Color.White, 0.75f),
                    accent = accent,
                    onAccent = onAccent,
                    barBg = surface,
                )
            } else if (isDefaultCeleste) {
                DarkDefault
            } else {
                val tint = when (profile.paletteStyle) {
                    PaletteStyleChoice.MONOCHROME -> 0f
                    PaletteStyleChoice.VIBRANT -> 0.13f
                    PaletteStyleChoice.FIDELITY -> 0.09f
                    PaletteStyleChoice.TONAL_SPOT -> 0.06f
                }
                val bg = lerp(Color(0xFF121214), accent, tint * 0.7f)
                val rail = lerp(Color(0xFF18181B), accent, tint * 0.85f)
                val high = lerp(Color(0xFF25252A), accent, tint * 1.15f)
                val tonal = if (isMonochrome) Color(0xFF2B2B30) else lerp(rail, accent, 0.30f)
                DarkDefault.copy(
                    bg = bg,
                    rail = rail,
                    surfaceHigh = high,
                    tonal = tonal,
                    tonalText = if (isMonochrome) Color(0xFFF3F4F6) else lerp(accent, Color.White, 0.74f),
                    accent = accent,
                    onAccent = onAccent,
                    barBg = lerp(rail, Color.White, 0.03f),
                )
            }

            return if (profile.highContrast) {
                if (resolved.isDark) {
                    resolved.copy(
                        onBg = Color.White,
                        muted = Color(0xFFD4D8E0),
                        border = Color(0x70FFFFFF),
                    )
                } else {
                    resolved.copy(
                        onBg = Color.Black,
                        muted = Color(0xFF2B313C),
                        border = Color(0x66000000),
                    )
                }
            } else {
                resolved
            }
        }
    }
}

val LocalSymfoniumPalette = staticCompositionLocalOf { SymfoniumPalette.DarkDefault }

@Composable
fun CelesteMusicTheme(
    profile: UiProfile,
    dynamicCoverSeed: Color?,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val palette = SymfoniumPalette.fromProfile(profile, systemDark, dynamicCoverSeed)

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.tonal,
            onPrimaryContainer = palette.tonalText,
            background = palette.bg,
            onBackground = palette.onBg,
            surface = palette.rail,
            onSurface = palette.onBg,
            surfaceVariant = palette.surfaceHigh,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.tonal,
            onPrimaryContainer = palette.tonalText,
            background = palette.bg,
            onBackground = palette.onBg,
            surface = palette.rail,
            onSurface = palette.onBg,
            surfaceVariant = palette.surfaceHigh,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
        )
    }

    CompositionLocalProvider(LocalSymfoniumPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
