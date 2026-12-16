import type {
  ColorSpec,
  CustomSchemeOverrides,
  FontFamilyPref,
  HomeSectionConfig,
  HomeShortcutId,
  LibraryTileStyle,
  LyricsFocusPosition,
  MotionStyle,
  NowPlayingBg,
  NowPlayingStyle,
  PaletteStyle,
  SeekBarStyle,
  SurfaceEffectConfig,
  SurfaceEffectKind,
  SurfaceMaterial,
  SymfoniumParseResult,
  ThemeMode,
  UiProfile,
} from '../types/celeste';

export interface BundledSymfoniumFile {
  id: string;
  name: string;
  version: string;
  url: string;
}

export const BUNDLED_SYMFONIUM_FILES: BundledSymfoniumFile[] = [
  {
    id: 'appleMusic',
    name: 'Apple Music for Symfonium',
    version: '2.5.0 · app v14.1.1',
    url: '/assets/aistudio/full_application_style_apple_music_for_symfonium_2.5.0_a95e6f8c.json',
  },
  {
    id: 'qobuz',
    name: 'Qobuz',
    version: '1.0.0 · app v16.0.0',
    url: '/assets/aistudio/full_application_style_qobuz_1.0.0_26478273.json',
  },
  {
    id: 'samsungMusic',
    name: 'Samsung Music',
    version: '3.3.0 · app v16.0.0',
    url: '/assets/aistudio/full_application_style_samsung_music_3.3.0_175bb413.json',
  },
  {
    id: 'spotie',
    name: 'Spotie',
    version: '0.9.0 · legacy',
    url: '/assets/aistudio/full_application_style_spotie_0.9.0_486ab0f7.json',
  },
  {
    id: 'stellarMaterial',
    name: 'Stellar Material',
    version: '4.1.0 · app v16.0.0',
    url: '/assets/aistudio/full_application_style_stellar_material_4.1.0_1cb6e17e.json',
  },
  {
    id: 'symphi',
    name: 'Symphi (Double Capsule)',
    version: '2.1.0 · app v15.1.0',
    url: '/assets/aistudio/full_application_style_symphi_formerly_called_double_capsule_2.1.0_aabb43ee.json',
  },
  {
    id: 'tidal',
    name: 'TIDAL For Symfonium',
    version: '4.2.0 · app v16.0.0',
    url: '/assets/aistudio/full_application_style_tidal_for_symfonium_4.2.0_6e3e0651.json',
  },
];

export const DEFAULT_SOLID_EFFECT: SurfaceEffectConfig = {
  kind: 'SOLID',
  blurRadiusDp: 0,
  saturationPercent: 100,
  grainPercent: 0,
  tintOpacityPercent: 98,
  refractionPercent: 0,
  depthPercent: 0,
  highlightsPercent: 0,
  cornerRadiusDp: 12,
};

export const DEFAULT_BLUR_EFFECT: SurfaceEffectConfig = {
  kind: 'BLUR',
  blurRadiusDp: 22,
  saturationPercent: 120,
  grainPercent: 12,
  tintOpacityPercent: 82,
  refractionPercent: 20,
  depthPercent: 30,
  highlightsPercent: 20,
  cornerRadiusDp: 14,
};

export const DEFAULT_GLASS_EFFECT: SurfaceEffectConfig = {
  kind: 'GLASS',
  blurRadiusDp: 26,
  saturationPercent: 155,
  grainPercent: 8,
  tintOpacityPercent: 68,
  refractionPercent: 72,
  depthPercent: 65,
  highlightsPercent: 52,
  cornerRadiusDp: 18,
};

/**
 * Decodes Symfonium signed 32-bit ARGB integers (e.g. -1956056), #AARRGGBB, #RRGGBB, or 0xAARRGGBB into #RRGGBB.
 */
export function decodeSymfoniumColor(value: unknown): string | null {
  if (typeof value === 'number' && Number.isFinite(value)) {
    const rgb = (Math.trunc(value) >>> 0) & 0xffffff;
    return `#${rgb.toString(16).padStart(6, '0').toUpperCase()}`;
  }
  if (typeof value === 'string') {
    const cleaned = value.trim();
    if (!cleaned) return null;
    if (/^-?\d+$/.test(cleaned)) {
      const parsed = Number.parseInt(cleaned, 10);
      if (Number.isFinite(parsed)) {
        const rgb = (Math.trunc(parsed) >>> 0) & 0xffffff;
        return `#${rgb.toString(16).padStart(6, '0').toUpperCase()}`;
      }
    }
    const hexBody = cleaned.replace(/^(#|0x|0X)/, '');
    if (/^[0-9a-fA-F]{8}$/.test(hexBody)) {
      return `#${hexBody.slice(2).toUpperCase()}`;
    }
    if (/^[0-9a-fA-F]{6}$/.test(hexBody)) {
      return `#${hexBody.toUpperCase()}`;
    }
  }
  return null;
}

function safeJsonParse<T>(input: unknown): T | null {
  if (!input) return null;
  if (typeof input === 'object') return input as T;
  if (typeof input === 'string') {
    try {
      return JSON.parse(input) as T;
    } catch {
      return null;
    }
  }
  return null;
}

function parseSurfaceEffect(raw: unknown): SurfaceEffectConfig | null {
  const obj = safeJsonParse<Record<string, unknown>>(raw);
  if (!obj) return null;
  const rawKind = String(obj.kind ?? 'SOLID').toUpperCase();
  const kind: SurfaceEffectKind =
    rawKind === 'GLASS' ? 'GLASS' : rawKind === 'BLUR' ? 'BLUR' : 'SOLID';
  const settings = (obj.settings as Record<string, unknown>) ?? {};
  const blur = (settings.blur as Record<string, unknown>) ?? {};
  const glass = (settings.glass as Record<string, unknown>) ?? {};
  const activeAppearance =
    (kind === 'GLASS'
      ? (glass.appearance as Record<string, unknown>)
      : (blur.appearance as Record<string, unknown>)) ?? {};
  const tint = (activeAppearance.tint as Record<string, unknown>) ?? {};

  const fallback =
    kind === 'GLASS'
      ? DEFAULT_GLASS_EFFECT
      : kind === 'BLUR'
        ? DEFAULT_BLUR_EFFECT
        : DEFAULT_SOLID_EFFECT;

  return {
    kind,
    blurRadiusDp: Number(activeAppearance.blurRadiusDp ?? fallback.blurRadiusDp),
    saturationPercent: Number(activeAppearance.saturationPercent ?? fallback.saturationPercent),
    grainPercent: Number(blur.grainPercent ?? fallback.grainPercent),
    tintOpacityPercent:
      tint.opacityPercent !== undefined
        ? Math.max(45, Math.min(96, 100 - Number(tint.opacityPercent)))
        : fallback.tintOpacityPercent,
    refractionPercent: Number(glass.refractionPercent ?? fallback.refractionPercent),
    depthPercent: Number(glass.depthPercent ?? fallback.depthPercent),
    highlightsPercent: Number(glass.highlightsPercent ?? fallback.highlightsPercent),
    cornerRadiusDp: Number(settings.cornerRadiusDp ?? fallback.cornerRadiusDp),
  };
}

function mapShortcuts(raw: string): HomeShortcutId[] {
  const tokens = raw
    .split(/[;,]/)
    .map((s) => s.trim().toLowerCase())
    .filter(Boolean);
  const out: HomeShortcutId[] = [];
  const pushUnique = (id: HomeShortcutId) => {
    if (!out.includes(id)) out.push(id);
  };
  for (const tok of tokens) {
    if (tok.includes('songmix')) pushUnique('songmix');
    else if (tok.includes('albummix') || tok.includes('decademix')) pushUnique('albummix');
    else if (tok.includes('favorite') || tok.includes('5star')) pushUnique('favorites');
    else if (tok.includes('recent') || tok.includes('lastplayed')) pushUnique('recent');
    else if (tok.includes('mediaqueue') || tok.includes('queue')) pushUnique('queue');
    else if (tok.includes('search')) pushUnique('search');
    else if (tok.includes('library') || tok.includes('realalbums')) pushUnique('library');
    else if (tok.includes('setting')) pushUnique('settings');
    else if (tok.includes('filter') || tok.includes('sync')) pushUnique('hiRes');
  }
  if (out.length === 0) {
    return ['songmix', 'favorites', 'recent', 'hiRes', 'dsp'];
  }
  return out.slice(0, 6);
}

function mapHomeRows(rowsStr: string, hiddenStr: string): HomeSectionConfig[] | null {
  if (!rowsStr) return null;
  const hiddenSet = new Set(
    hiddenStr
      .split(';')
      .map((s) => s.trim().toLowerCase())
      .filter(Boolean)
  );
  const rowIds = rowsStr
    .split(';')
    .map((s) => s.trim().toLowerCase())
    .filter(Boolean);

  const sectionDefs: Record<
    HomeSectionConfig['id'],
    { title: string; layout: HomeSectionConfig['layout'] }
  > = {
    recentAlbums: { title: '最近添加的专辑', layout: 'grid3' },
    rediscoverAlbums: { title: '重新发现专辑', layout: 'grid3' },
    lastPlayedAlbums: { title: '最后播放的专辑', layout: 'strip' },
    randomArtists: { title: '随机艺术家', layout: 'strip' },
    randomAlbums: { title: '随机专辑', layout: 'grid3' },
    continueAlbums: { title: '继续播放专辑', layout: 'banner' },
    mostPlayedTracks: { title: '最常播放曲目', layout: 'compactDoubleRow' },
  };

  const ordered: HomeSectionConfig[] = [];
  const seen = new Set<HomeSectionConfig['id']>();
  const addSection = (id: HomeSectionConfig['id'], enabled: boolean) => {
    if (seen.has(id)) return;
    seen.add(id);
    ordered.push({ id, title: sectionDefs[id].title, enabled, layout: sectionDefs[id].layout });
  };

  for (const r of rowIds) {
    const enabled = !hiddenSet.has(r);
    if (r.includes('recentalbums')) addSection('recentAlbums', enabled);
    else if (r.includes('rediscover')) addSection('rediscoverAlbums', enabled);
    else if (r.includes('lastplayedalbums')) addSection('lastPlayedAlbums', enabled);
    else if (r.includes('randomartists') || r.includes('randomalbumartists')) addSection('randomArtists', enabled);
    else if (r.includes('randomalbums')) addSection('randomAlbums', enabled);
    else if (r.includes('resumealbums')) addSection('continueAlbums', enabled);
    else if (r.includes('mostplayedsongs') || r.includes('5starsongs') || r.includes('resumesongs')) {
      addSection('mostPlayedTracks', enabled);
    }
  }

  // Ensure all 7 configurable sections exist
  (Object.keys(sectionDefs) as HomeSectionConfig['id'][]).forEach((id) => {
    if (!seen.has(id)) addSection(id, false);
  });

  return ordered;
}

function inferNowPlayingStyleFromName(name: string): NowPlayingStyle {
  const lower = name.toLowerCase();
  if (lower.includes('qobuz')) return 'qobuz';
  if (lower.includes('samsung')) return 'samsungMusic';
  if (lower.includes('spotie') || lower.includes('spotify')) return 'spotie';
  if (lower.includes('tidal')) return 'tidal';
  if (lower.includes('symphi') || lower.includes('capsule')) return 'symphi';
  if (lower.includes('stellar')) return 'stellarMaterial';
  return 'appleMusic';
}

function isTransparentArgb(raw: unknown): boolean {
  if (typeof raw === 'string') {
    const clean = raw.trim().replace(/^#|^0x/i, '');
    if (clean.length === 8 && clean.slice(0, 2).toLowerCase() === '00') return true;
  }
  return false;
}

function extractCustomScheme(
  cm: Record<string, unknown>,
  mode: 'dark' | 'light'
): CustomSchemeOverrides | undefined {
  const schemes = (cm.schemes as Record<string, unknown>) ?? {};
  const bucket = (schemes[mode] as Record<string, unknown>) ?? {};
  if (!bucket || Object.keys(bucket).length === 0) return undefined;

  const primary = decodeSymfoniumColor(bucket.primary) ?? undefined;
  const rawBg = decodeSymfoniumColor(bucket.background) ?? undefined;
  const rawSurface = decodeSymfoniumColor(bucket.surface) ?? undefined;
  const rawLow = decodeSymfoniumColor(bucket.surfaceContainerLow) ?? undefined;
  const rawContainer = decodeSymfoniumColor(bucket.surfaceContainer) ?? undefined;
  const rawHigh = decodeSymfoniumColor(bucket.surfaceContainerHigh ?? bucket.surfaceContainerHighest) ?? undefined;
  const rawTonal = !isTransparentArgb(bucket.primaryContainer)
    ? decodeSymfoniumColor(bucket.primaryContainer) ?? undefined
    : undefined;
  const onSurface = decodeSymfoniumColor(bucket.onBackground ?? bucket.onSurface) ?? undefined;

  // In Symfonium Material 3 exports, `surface` is the true canvas color (e.g. #000000, #121212, #0F0F0F, #002B36)
  // while `background` is often left at the default M3 placeholder `#141218`.
  const background =
    rawSurface && (rawBg === '#141218' || rawBg === '#FEF7FF' || !rawBg)
      ? rawSurface
      : rawBg ?? rawSurface;

  const rail = rawLow ?? rawSurface ?? background;
  const surface =
    rawContainer && !isTransparentArgb(bucket.surfaceContainer)
      ? rawContainer
      : rawLow ?? rawHigh ?? rawSurface;
  const surfaceHigh = rawHigh ?? surface;

  if (!primary && !background && !surface) return undefined;
  return {
    name: typeof cm.name === 'string' ? cm.name : undefined,
    primary,
    background,
    rail,
    surface,
    surfaceHigh,
    tonal: rawTonal,
    onSurface,
  };
}

/**
 * Parses either a Symfonium Full Application Style JSON (`style` = stringified {a, i, d})
 * or a Celeste Native UiProfile JSON into a normalized UiProfile patch + diagnostic report.
 */
export function parseAppearanceJson(rawText: string): SymfoniumParseResult {
  const trimmed = rawText.trim();
  if (!trimmed) {
    return {
      ok: false,
      name: '',
      sourceFormat: 'celeste',
      swatch: '#8FB2FF',
      patch: {},
      mappedModules: [],
      warnings: [],
      error: '输入内容为空，请粘贴 JSON 或选择本地 .json 文件。',
    };
  }

  let root: Record<string, unknown>;
  try {
    root = JSON.parse(trimmed) as Record<string, unknown>;
  } catch (err) {
    return {
      ok: false,
      name: '',
      sourceFormat: 'celeste',
      swatch: '#8FB2FF',
      patch: {},
      mappedModules: [],
      warnings: [],
      error: `JSON 语法解析失败：${err instanceof Error ? err.message : '格式不正确'}`,
    };
  }

  // Case A: Symfonium Full Application Style JSON (contains `style` string or object with a/i/d)
  if ('style' in root || ('a' in root && ('i' in root || 'd' in root))) {
    const styleObj =
      'style' in root
        ? safeJsonParse<Record<string, unknown>>(root.style)
        : root;

    if (!styleObj) {
      return {
        ok: false,
        name: String(root.name ?? 'Symfonium 配置'),
        sourceFormat: 'symfonium',
        swatch: '#8FB2FF',
        patch: {},
        mappedModules: [],
        warnings: [],
        error: 'Symfonium JSON 中的 style 字段无法解析。',
      };
    }

    const name = String(root.name ?? 'Symfonium 导入方案');
    const appVersion = root.appVersion ? String(root.appVersion) : undefined;
    const a = (styleObj.a as Record<string, unknown>) ?? {};
    const i = (styleObj.i as Record<string, unknown>) ?? {};
    const d = (styleObj.d as Record<string, unknown>) ?? {};

    const mappedModules: string[] = [];
    const warnings: string[] = [];
    const patch: Partial<UiProfile> = {
      sourceAppName: name,
    };

    // 1. Parse `a` (Appearance / Theme / Typography / Corners)
    if (Object.keys(a).length > 0) {
      mappedModules.push('a · 主题配色与圆角字体');

      const dm = String(a['dark.mode'] ?? 'on').toLowerCase();
      let themeMode: ThemeMode = 'dark';
      if (dm === 'black' || dm === 'auto_black') themeMode = 'amoled';
      else if (dm === 'off' || dm === 'light') themeMode = 'light';
      else if (dm === 'auto') themeMode = 'system';
      patch.themeMode = themeMode;

      const seedHex = decodeSymfoniumColor(a['theme.color.seed']);
      if (seedHex && seedHex !== '#000000') {
        patch.seedColor = seedHex;
      }

      const pal = String(a['theme.color.palette'] ?? 'TonalSpot');
      if (['TonalSpot', 'Fidelity', 'Neutral', 'Monochrome', 'Vibrant'].includes(pal)) {
        patch.paletteStyle = pal as PaletteStyle;
      }

      const spec = String(a['theme.color.spec'] ?? 'SPEC_2025');
      if (spec === 'SPEC_2021' || spec === 'SPEC_2025') {
        patch.colorSpec = spec as ColorSpec;
      }

      const contrast = String(a['theme.color.contrast'] ?? 'normal');
      patch.highContrast = contrast === 'high' || contrast === 'very.high';

      const npColorStyle = String(a['theme.color.now.playing.style'] ?? 'disabled').toLowerCase();
      if (npColorStyle === 'dominant' || npColorStyle === 'vibrant') {
        patch.colorSource = 'dynamicCover';
      } else if (seedHex && seedHex !== '#000000') {
        patch.colorSource = 'customSeed';
      } else {
        patch.colorSource = 'default';
      }

      const customM3 = safeJsonParse<Record<string, unknown>>(a['custom.material.theme']);
      if (customM3) {
        patch.customSchemeDark = extractCustomScheme(customM3, 'dark');
        patch.customSchemeLight = extractCustomScheme(customM3, 'light');
        if (!patch.seedColor && patch.customSchemeDark?.primary) {
          patch.seedColor = patch.customSchemeDark.primary;
        }
      }

      const customCorner = a['theme.corner.size.custom'];
      const enumCorner = a['theme.corner.size'];
      if (typeof customCorner === 'number' && customCorner >= 2 && customCorner <= 28) {
        patch.cornerRadius = Math.round(customCorner);
      } else if (typeof enumCorner === 'number') {
        const mapCorner: Record<number, number> = { 0: 4, 1: 8, 2: 12, 3: 16, 4: 20 };
        patch.cornerRadius = mapCorner[enumCorner] ?? 12;
      }

      const fontRaw = `${String(a['typography'] ?? '')} ${String(a['typography.custom'] ?? '')}`.toLowerCase();
      let fontFamily: FontFamilyPref = 'outfit';
      if (fontRaw.includes('ibm')) fontFamily = 'ibmPlex';
      else if (fontRaw.includes('system') || fontRaw.includes('sans')) fontFamily = 'system';
      patch.fontFamily = fontFamily;
    }

    // 2. Parse `d` (Display / Surface Effects / Navigation / Lyrics)
    if (Object.keys(d).length > 0) {
      mappedModules.push('d · 导航材质与歌词外观');

      const navEff = parseSurfaceEffect(d['navigation.background.effect']);
      const topEff = parseSurfaceEffect(d['top.bar.background.effect']);
      if (navEff) patch.navSurfaceEffect = navEff;
      if (topEff) patch.topBarSurfaceEffect = topEff;

      const isInverted = Boolean(d['navigation.inverted.position']);
      patch.floatingDoubleCapsule = isInverted;
      patch.bottomNavCompact = Boolean(d['bottom.navigation.compact']);
      patch.navIndicatorPill = Boolean(d['navigation.indicator.pill']);

      // Infer unified surfaceMaterial & motionStyle
      let surfaceMaterial: SurfaceMaterial = 'solid';
      if (topEff?.kind === 'GLASS' || navEff?.kind === 'GLASS' || isInverted) {
        surfaceMaterial = 'liquidGlass';
      } else if (topEff?.kind === 'BLUR' || navEff?.kind === 'BLUR') {
        surfaceMaterial = 'frosted';
      }
      patch.surfaceMaterial = surfaceMaterial;

      const motionStyle: MotionStyle =
        surfaceMaterial === 'liquidGlass' || isInverted ? 'biliSpring' : 'material';
      patch.motionStyle = motionStyle;
      patch.reducedMotion = false;

      // Lyrics v16 (`lyrics.appearance`) or v15 (`lyrics.*`)
      const lyr16 = safeJsonParse<Record<string, unknown>>(d['lyrics.appearance']);
      if (lyr16) {
        mappedModules.push('d.lyrics · v16 高级歌词排印');
        const main = (lyr16.main as Record<string, unknown>) ?? {};
        const mainDef = (main.default as Record<string, unknown>) ?? {};
        const typo = (mainDef.typography as Record<string, unknown>) ?? {};
        const inactive = (main.inactive as Record<string, unknown>) ?? {};

        if (typeof typo.size === 'number') {
          patch.lyricsFontSize = Math.max(16, Math.min(34, Math.round(typo.size)));
        }
        if (typeof typo.weight === 'number') {
          const w = typo.weight;
          patch.lyricsFontWeight = w >= 780 ? 800 : w >= 650 ? 700 : w >= 550 ? 600 : 500;
        }
        const pos = String(lyr16.activeLinePosition ?? 'NEAR_TOP').toUpperCase();
        patch.lyricsFocusPosition = (pos === 'CENTER' ? 'CENTER' : 'NEAR_TOP') as LyricsFocusPosition;
        patch.lyricsAlign = pos === 'CENTER' ? 'center' : 'left';
        if (typeof inactive.emphasisScale === 'number') {
          patch.lyricsInactiveScale = Math.max(0.55, Math.min(0.95, inactive.emphasisScale));
        }
        if (typeof lyr16.fadeDistantLines === 'boolean') {
          patch.lyricsFadeDistant = lyr16.fadeDistantLines;
        }
        if (typeof lyr16.glowLongSyllables === 'boolean') {
          patch.lyricsGlowActive = lyr16.glowLongSyllables;
        }
      } else if (d['lyrics.font.size'] !== undefined || d['lyrics.center'] !== undefined) {
        mappedModules.push('d.lyrics · v15 经典歌词配置');
        if (typeof d['lyrics.font.size'] === 'number') {
          patch.lyricsFontSize = Math.max(16, Math.min(34, Math.round(d['lyrics.font.size'] as number)));
        }
        if (typeof d['lyrics.center'] === 'boolean') {
          patch.lyricsAlign = d['lyrics.center'] ? 'center' : 'left';
        }
        if (typeof d['lyrics.fade.distant'] === 'boolean') {
          patch.lyricsFadeDistant = Boolean(d['lyrics.fade.distant']);
        }
      }
    }

    // 3. Parse `i` (Interface / Home / Library / Now Playing v0 & v1)
    if (Object.keys(i).length > 0) {
      mappedModules.push('i · 首页快捷条、媒体库与播放页');

      const tabsStr = typeof i['main.tabs'] === 'string' ? i['main.tabs'].trim() : undefined;
      if (tabsStr !== undefined) {
        patch.hideBottomTabsOnHome = tabsStr.length === 0;
      }

      const combinedShortcuts = [i['home.shortcuts'], i['home.shortcuts2']]
        .filter((x): x is string => typeof x === 'string' && x.trim().length > 0)
        .join(';');
      if (combinedShortcuts) {
        patch.homeShortcuts = mapShortcuts(combinedShortcuts);
      }

      if (typeof i['home.rows'] === 'string') {
        const mappedRows = mapHomeRows(
          i['home.rows'] as string,
          typeof i['home.rows.hidden'] === 'string' ? (i['home.rows.hidden'] as string) : ''
        );
        if (mappedRows) patch.homeSections = mappedRows;
      }

      const libCfg = safeJsonParse<Record<string, unknown>>(i['library.page.configuration']);
      if (libCfg) {
        const pCols = Number(libCfg.gridColumns ?? 2);
        patch.libraryPortraitCols = pCols >= 3 ? 3 : 2;
        const lCols = Number(libCfg.gridLandscapeColumns ?? 5);
        patch.libraryLandscapeCols = lCols >= 6 ? 6 : lCols <= 4 ? 4 : 5;
        const btnStyle = Number(libCfg.buttonStyle ?? 1);
        patch.libraryTileStyle = (btnStyle === 3 ? 'compactRow' : 'tile') as LibraryTileStyle;
      }

      // Now Playing v0 & v1
      patch.nowPlayingStyle = inferNowPlayingStyleFromName(name);
      const npCfg = safeJsonParse<Record<string, unknown>>(i['now.playing.page.configuration']);
      if (npCfg) {
        if (npCfg.schemaVersion === 1) {
          mappedModules.push('i.nowPlaying · Schema v1 (v16)');
          const portrait = (npCfg.portrait as Record<string, unknown>) ?? {};
          const bg = (portrait.background as Record<string, unknown>) ?? {};
          const bgKind = String(bg.style ?? 'flat').toLowerCase();
          let npBg: NowPlayingBg = 'coverBlur';
          if (bgKind === 'glow') npBg = 'glow';
          else if (bgKind === 'gradient') npBg = 'topGradient';
          else if (bgKind === 'flat') {
            npBg = patch.themeMode === 'amoled' ? 'pureBlack' : 'flatAccent';
          }
          patch.nowPlayingBg = npBg;

          const seek = (portrait.seek as Record<string, unknown>) ?? {};
          const seekKind = String(seek.style ?? '').toLowerCase();
          if (seekKind.includes('waveform')) patch.seekBarStyle = 'waveform';
          else if (seekKind.includes('wave')) patch.seekBarStyle = 'wave';
          else if (seekKind.includes('basic')) patch.seekBarStyle = 'basic';

          const cover = (portrait.cover as Record<string, unknown>) ?? {};
          if (typeof cover.playingScalePercent === 'number') {
            patch.coverPlayingScale = Math.max(95, Math.min(122, Math.round(cover.playingScalePercent)));
          }

          if (npCfg.artworkAccentExtraction === 'dominant') {
            patch.colorSource = 'dynamicCover';
          }
        } else {
          mappedModules.push('i.nowPlaying · Schema v0 (v14/v15)');
          const pCfg = (npCfg.portraitConfiguration as Record<string, unknown>) ?? {};
          const bgCode = Number(pCfg.backgroundStyle ?? 12);
          patch.nowPlayingBg =
            bgCode === 11 ? 'topGradient' : bgCode === 12 ? 'coverBlur' : 'glow';
          const seekCode = String(pCfg.seekBarStyle ?? '').toLowerCase();
          let seekStyle: SeekBarStyle = 'thickCapsule';
          if (seekCode.includes('wave')) seekStyle = 'wave';
          else if (seekCode.includes('basic')) seekStyle = 'basic';
          patch.seekBarStyle = seekStyle;
        }
      }
    }

    if (!patch.navSurfaceEffect) {
      patch.navSurfaceEffect =
        patch.surfaceMaterial === 'liquidGlass'
          ? DEFAULT_GLASS_EFFECT
          : patch.surfaceMaterial === 'frosted'
            ? DEFAULT_BLUR_EFFECT
            : DEFAULT_SOLID_EFFECT;
    }
    if (!patch.topBarSurfaceEffect) {
      patch.topBarSurfaceEffect = patch.navSurfaceEffect;
    }

    const swatch =
      patch.seedColor ??
      patch.customSchemeDark?.primary ??
      '#8FB2FF';

    if (root.ci) {
      warnings.push('已跳过 Symfonium 专有内嵌应用图标位图字段 (ci)，保留 Celeste 应用图标。');
    }

    return {
      ok: true,
      name,
      sourceFormat: 'symfonium',
      appVersion,
      swatch,
      patch,
      mappedModules,
      warnings,
    };
  }

  // Case B: Celeste Native JSON Profile
  if ('themeMode' in root || 'surfaceMaterial' in root || 'nowPlayingStyle' in root) {
    const patch = root as Partial<UiProfile>;
    return {
      ok: true,
      name: String(patch.sourceAppName ?? patch.activePresetId ?? 'Celeste 自定义配置'),
      sourceFormat: 'celeste',
      swatch: patch.seedColor ?? '#8FB2FF',
      patch,
      mappedModules: ['Celeste 原生完整配置 (全部 5 层外观字段)'],
      warnings: [],
    };
  }

  return {
    ok: false,
    name: '',
    sourceFormat: 'celeste',
    swatch: '#8FB2FF',
    patch: {},
    mappedModules: [],
    warnings: [],
    error: '未识别到 Symfonium 样式结构 (style / a / i / d) 或 Celeste 配置字段。',
  };
}

function hexToSignedArgb(hex: string): number {
  const clean = hex.replace('#', '');
  const rgb = Number.parseInt(clean.slice(0, 6), 16);
  const argb = (0xff000000 | rgb) >> 0;
  return argb;
}

/**
 * Exports a Celeste UiProfile back into a Symfonium v16 compatible Full Application Style JSON package.
 */
export function exportToSymfoniumJson(profile: UiProfile, styleName?: string): string {
  const darkMode =
    profile.themeMode === 'amoled'
      ? 'black'
      : profile.themeMode === 'light'
        ? 'off'
        : profile.themeMode === 'system'
          ? 'auto'
          : 'on';

  const makeEffect = (eff: SurfaceEffectConfig) =>
    JSON.stringify({
      kind: eff.kind,
      settings: {
        blur: {
          appearance: {
            blurRadiusDp: eff.blurRadiusDp,
            tint: {
              colorSource: 'automatic',
              opacityPercent: Math.max(0, 100 - eff.tintOpacityPercent),
              opacityMode: 'FIXED',
            },
            transparencyPercent: 0,
            saturationPercent: eff.saturationPercent,
          },
          grainPercent: eff.grainPercent,
        },
        glass: {
          appearance: {
            blurRadiusDp: eff.blurRadiusDp,
            tint: { colorSource: 'automatic', opacityPercent: 0, opacityMode: 'FIXED' },
            transparencyPercent: 0,
            saturationPercent: eff.saturationPercent,
          },
          refractionPercent: eff.refractionPercent,
          depthPercent: eff.depthPercent,
          highlightsPercent: eff.highlightsPercent,
          edgeSoftnessDp: 1,
          dispersionPercent: 0,
          preset: 'REGULAR',
        },
        cornerRadiusDp: eff.cornerRadiusDp,
      },
      solidColor: { source: 'automatic' },
    });

  const innerStyle = {
    a: {
      'dark.mode': darkMode,
      'theme.color.source': profile.colorSource === 'default' ? 'system' : 'custom',
      'theme.color.seed': hexToSignedArgb(profile.seedColor),
      'theme.color.palette': profile.paletteStyle,
      'theme.color.spec': profile.colorSpec,
      'theme.color.contrast': profile.highContrast ? 'high' : 'normal',
      'theme.color.now.playing.style':
        profile.colorSource === 'dynamicCover' ? 'dominant' : 'disabled',
      'theme.corner.size.custom': profile.cornerRadius,
      typography: 'Custom',
      'typography.custom':
        profile.fontFamily === 'ibmPlex'
          ? 'IBM Plex Sans'
          : profile.fontFamily === 'system'
            ? 'System'
            : 'Outfit',
    },
    i: {
      'main.tabs': profile.hideBottomTabsOnHome ? '' : 'home;playlists;library;search',
      'home.shortcuts': profile.homeShortcuts.join(';'),
      'library.page.configuration': JSON.stringify({
        gridColumns: profile.libraryPortraitCols,
        gridLandscapeColumns: profile.libraryLandscapeCols,
        buttonStyle: profile.libraryTileStyle === 'compactRow' ? 3 : 1,
        showIcon: true,
        showLabel: true,
      }),
      'now.playing.page.configuration': JSON.stringify({
        schemaVersion: 1,
        artworkAccentExtraction:
          profile.colorSource === 'dynamicCover' ? 'dominant' : 'automatic',
        portrait: {
          background: {
            style:
              profile.nowPlayingBg === 'glow'
                ? 'glow'
                : profile.nowPlayingBg === 'topGradient'
                  ? 'gradient'
                  : 'flat',
          },
          seek: {
            style:
              profile.seekBarStyle === 'waveform'
                ? 'waveform-bar'
                : profile.seekBarStyle === 'wave'
                  ? 'wave'
                  : 'basic',
          },
          cover: {
            playingScalePercent: profile.coverPlayingScale,
          },
        },
      }),
    },
    d: {
      'bottom.navigation.compact': profile.bottomNavCompact,
      'navigation.indicator.pill': profile.navIndicatorPill,
      'navigation.inverted.position': profile.floatingDoubleCapsule,
      'navigation.background.effect': makeEffect(profile.navSurfaceEffect),
      'top.bar.background.effect': makeEffect(profile.topBarSurfaceEffect),
      'lyrics.appearance': JSON.stringify({
        main: {
          default: {
            typography: {
              size: profile.lyricsFontSize,
              weight: profile.lyricsFontWeight,
            },
          },
          inactive: {
            emphasisScale: profile.lyricsInactiveScale,
          },
        },
        activeLinePosition: profile.lyricsFocusPosition,
        fadeDistantLines: profile.lyricsFadeDistant,
        glowLongSyllables: profile.lyricsGlowActive,
      }),
    },
  };

  return JSON.stringify(
    {
      name: styleName || profile.sourceAppName || 'Celeste Custom Style',
      appVersion: '16.0.0',
      style: JSON.stringify(innerStyle),
    },
    null,
    2
  );
}
