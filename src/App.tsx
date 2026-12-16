import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  AudioLines,
  Home,
  Library,
  ListMusic,
  Search,
  Settings,
  Sliders,
  Tag,
  X,
} from 'lucide-react';
import type {
  AlbumGroup,
  ArtistGroup,
  CustomImportedPreset,
  DspState,
  LibraryCategory,
  NetworkSourceConfig,
  NowPlayingStyle,
  PlaybackOrderMode,
  PlaylistItem,
  PrimaryRoute,
  TrackItem,
  UiProfile,
} from './types/celeste';
import {
  BUILT_IN_STYLE_PRESETS,
  DEFAULT_DSP_STATE,
  DEFAULT_UI_PROFILE,
  INITIAL_NETWORK_SOURCES,
  INITIAL_PLAYLISTS,
  SEED_TRACKS,
} from './data/presetsAndSeed';
import {
  buildAlbumGroups,
  buildArtistGroups,
  getAudioSpecLine,
  getQualityTier,
} from './utils/libraryTaxonomy';
import { WebAudioEngineAdapter } from './utils/audioAdapter';
import { HomeView } from './components/celeste/HomeView';
import { LibraryHubView } from './components/celeste/LibraryHubView';
import { SearchView } from './components/celeste/SearchView';
import { DspWorkbenchView } from './components/celeste/DspWorkbenchView';
import { TagEditorView } from './components/celeste/TagEditorView';
import { SettingsView } from './components/celeste/SettingsView';
import { FloatingPlayerBar } from './components/celeste/FloatingPlayerBar';
import { NowPlayingOverlay } from './components/celeste/NowPlayingOverlay';

const PROFILE_STORAGE_KEY = 'celeste_desktop_ui_profile_v3';
const CUSTOM_PRESETS_KEY = 'celeste_custom_presets_v1';
const DSP_STORAGE_KEY = 'celeste_desktop_dsp_state_v2';

function loadStored<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback;
    const parsed = JSON.parse(raw);
    if (Array.isArray(fallback)) return (Array.isArray(parsed) ? parsed : fallback) as T;
    return { ...fallback, ...parsed };
  } catch {
    return fallback;
  }
}

export function App() {
  const [route, setRoute] = useState<PrimaryRoute>('home');
  const [libraryCategory, setLibraryCategory] = useState<LibraryCategory | null>(null);
  const [selectedAlbum, setSelectedAlbum] = useState<AlbumGroup | null>(null);
  const [selectedArtist, setSelectedArtist] = useState<ArtistGroup | null>(null);
  const [tagInitialIds, setTagInitialIds] = useState<string[] | undefined>(undefined);

  const [profile, setProfile] = useState<UiProfile>(() => {
    const stored = loadStored(PROFILE_STORAGE_KEY, DEFAULT_UI_PROFILE);
    const matched = BUILT_IN_STYLE_PRESETS.find((preset) => preset.id === stored.activePresetId);
    if (matched && !stored.customSchemeDark && matched.patch.customSchemeDark) {
      return {
        ...stored,
        customSchemeDark: matched.patch.customSchemeDark,
        customSchemeLight: matched.patch.customSchemeLight,
        paletteStyle: matched.patch.paletteStyle ?? stored.paletteStyle,
        nowPlayingStyle: matched.patch.nowPlayingStyle ?? stored.nowPlayingStyle,
      };
    }
    return stored;
  });
  const [customPresets, setCustomPresets] = useState<CustomImportedPreset[]>(() =>
    loadStored(CUSTOM_PRESETS_KEY, [])
  );
  const [dsp, setDsp] = useState<DspState>(() => loadStored(DSP_STORAGE_KEY, DEFAULT_DSP_STATE));
  const [tracks, setTracks] = useState<TrackItem[]>(SEED_TRACKS);
  const [playlists, setPlaylists] = useState<PlaylistItem[]>(INITIAL_PLAYLISTS);
  const [networkSources, setNetworkSources] = useState<NetworkSourceConfig[]>(INITIAL_NETWORK_SOURCES);

  const [queue, setQueue] = useState<TrackItem[]>(SEED_TRACKS);
  const [currentTrackId, setCurrentTrackId] = useState<string>(SEED_TRACKS[0].id);
  const [isPlaying, setIsPlaying] = useState<boolean>(false);
  const [currentTime, setCurrentTime] = useState<number>(1);
  const [volume, setVolume] = useState<number>(0.82);
  const [orderMode, setOrderMode] = useState<PlaybackOrderMode>('repeatAll');
  const [playbackRate, setPlaybackRate] = useState<number>(1.0);
  const [abLoop, setAbLoop] = useState<{ a: number | null; b: number | null }>({ a: null, b: null });
  const [sleepTimerLabel, setSleepTimerLabel] = useState<string | null>(null);
  const [stopAfterCurrent, setStopAfterCurrent] = useState<boolean>(false);

  const [nowPlayingOpen, setNowPlayingOpen] = useState<boolean>(false);
  const [nowPlayingTab, setNowPlayingTab] = useState<'player' | 'lyrics' | 'queue'>('player');
  const [showSignalChainModal, setShowSignalChainModal] = useState<boolean>(false);

  const engineRef = useRef<WebAudioEngineAdapter | null>(null);
  const sleepTimerRef = useRef<number | null>(null);

  const currentTrack = useMemo(
    () => tracks.find((t) => t.id === currentTrackId) ?? tracks[0],
    [tracks, currentTrackId]
  );

  const albums = useMemo(() => buildAlbumGroups(tracks), [tracks]);
  const albumArtists = useMemo(() => buildArtistGroups(tracks, true), [tracks]);
  const allArtists = useMemo(() => buildArtistGroups(tracks, false), [tracks]);
  const folderCount = useMemo(() => new Set(tracks.map((t) => t.folderPath)).size, [tracks]);

  // Apply Material 3 / Symfonium / BiliPai CSS custom properties dynamically
  const resolvedDark = useMemo(() => {
    if (profile.themeMode === 'light') return false;
    if (profile.themeMode === 'dark' || profile.themeMode === 'amoled') return true;
    return typeof window !== 'undefined'
      ? window.matchMedia('(prefers-color-scheme: dark)').matches
      : true;
  }, [profile.themeMode]);

  const activeAccent =
    profile.colorSource === 'dynamicCover'
      ? currentTrack.dominantColor
      : profile.colorSource === 'customSeed'
        ? profile.seedColor
        : resolvedDark
          ? '#8FB2FF'
          : '#2F62D6';

  useEffect(() => {
    const parseHex = (hex: string): [number, number, number] => {
      const clean = hex.replace('#', '').trim();
      const full = clean.length === 3 ? clean.split('').map((c) => c + c).join('') : clean.slice(0, 6);
      const n = parseInt(full || '10131a', 16);
      if (Number.isNaN(n)) return [16, 19, 26];
      return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
    };
    const mixHex = (a: string, b: string, ratioB: number): string => {
      const [r1, g1, b1] = parseHex(a);
      const [r2, g2, b2] = parseHex(b);
      const t = Math.max(0, Math.min(1, ratioB));
      const r = Math.round(r1 + (r2 - r1) * t);
      const g = Math.round(g1 + (g2 - g1) * t);
      const bl = Math.round(b1 + (b2 - b1) * t);
      return `#${((1 << 24) | (r << 16) | (g << 8) | bl).toString(16).slice(1)}`;
    };
    const hexToRgba = (hex: string, alpha: number): string => {
      const [r, g, b] = parseHex(hex);
      return `rgba(${r}, ${g}, ${b}, ${alpha})`;
    };
    const isLightHex = (hex: string): boolean => {
      const [r, g, b] = parseHex(hex);
      return (0.299 * r + 0.587 * g + 0.114 * b) / 255 > 0.58;
    };

    const root = document.documentElement;
    root.classList.toggle('dark', resolvedDark);
    root.dataset.material = profile.surfaceMaterial;
    root.dataset.motion = profile.reducedMotion ? 'reduced' : profile.motionStyle;

    const isAmoled = profile.themeMode === 'amoled';
    const customScheme = resolvedDark ? profile.customSchemeDark : profile.customSchemeLight;
    const isDefaultCeleste =
      profile.activePresetId === 'celesteDefault' && profile.colorSource === 'default' && !customScheme;
    const isNeutralPalette =
      profile.paletteStyle === 'Monochrome' || profile.paletteStyle === 'Neutral';
    const tintStrength =
      isNeutralPalette ? 0 : profile.paletteStyle === 'Vibrant' ? 0.14 : profile.paletteStyle === 'Fidelity' ? 0.1 : 0.06;

    // Derive authentic canvas background, rail, card surface, elevated surface & tonal container
    let bg: string;
    let rail: string;
    let surface: string;
    let surfaceHigh: string;
    let tonal: string;
    let tonalFg: string;

    if (!resolvedDark) {
      bg = customScheme?.background ?? (isNeutralPalette ? '#F5F5F6' : mixHex('#F6F7FA', activeAccent, tintStrength * 0.6));
      rail = customScheme?.rail ?? mixHex(bg, '#000000', 0.04);
      surface = customScheme?.surface ?? '#FFFFFF';
      surfaceHigh = customScheme?.surfaceHigh ?? mixHex(bg, activeAccent, 0.08);
      tonal = customScheme?.tonal ?? mixHex('#FFFFFF', activeAccent, 0.2);
      tonalFg = customScheme?.tonalFg ?? mixHex(activeAccent, '#000000', 0.55);
    } else if (customScheme?.background) {
      bg = isAmoled ? '#000000' : customScheme.background;
      rail = customScheme.rail ?? (isAmoled ? '#080808' : mixHex(bg, '#FFFFFF', 0.035));
      surface = customScheme.surface ?? (isAmoled ? '#121212' : mixHex(bg, '#FFFFFF', 0.06));
      surfaceHigh = customScheme.surfaceHigh ?? mixHex(surface, '#FFFFFF', 0.07);
      tonal =
        customScheme.tonal ??
        (isNeutralPalette ? mixHex(surface, '#FFFFFF', 0.1) : mixHex(surface, activeAccent, 0.28));
      tonalFg = customScheme.tonalFg ?? mixHex(activeAccent, '#FFFFFF', 0.72);
    } else if (isAmoled) {
      bg = '#000000';
      rail = '#080808';
      surface = isNeutralPalette ? '#121212' : mixHex('#111112', activeAccent, tintStrength);
      surfaceHigh = isNeutralPalette ? '#1D1D1F' : mixHex('#1B1B1D', activeAccent, tintStrength * 1.2);
      tonal = isNeutralPalette ? '#222225' : mixHex('#161618', activeAccent, 0.26);
      tonalFg = isNeutralPalette ? '#F4F4F6' : mixHex(activeAccent, '#FFFFFF', 0.75);
    } else if (isDefaultCeleste) {
      bg = '#10131A';
      rail = '#141821';
      surface = '#1B202B';
      surfaceHigh = '#252C3A';
      tonal = '#2B354B';
      tonalFg = '#E1E9FF';
    } else {
      bg = isNeutralPalette ? '#121213' : mixHex('#121214', activeAccent, tintStrength * 0.75);
      rail = isNeutralPalette ? '#171719' : mixHex('#18181B', activeAccent, tintStrength * 0.9);
      surface = isNeutralPalette ? '#1E1E21' : mixHex('#1E1E22', activeAccent, tintStrength * 1.15);
      surfaceHigh = isNeutralPalette ? '#29292D' : mixHex('#28282D', activeAccent, tintStrength * 1.35);
      tonal = isNeutralPalette ? '#2C2C31' : mixHex(surface, activeAccent, 0.28);
      tonalFg = isNeutralPalette ? '#F3F4F6' : mixHex(activeAccent, '#FFFFFF', 0.74);
    }

    const fg = customScheme?.onSurface ?? (!resolvedDark ? '#141820' : '#EEF1F7');
    const muted = !resolvedDark
      ? profile.highContrast
        ? '#334155'
        : '#5C6678'
      : profile.highContrast
        ? '#D4D8E0'
        : mixHex(fg, bg, 0.42);
    const border = !resolvedDark
      ? profile.highContrast
        ? 'rgba(15, 23, 42, 0.24)'
        : 'rgba(15, 23, 42, 0.08)'
      : profile.highContrast
        ? 'rgba(255, 255, 255, 0.22)'
        : profile.surfaceMaterial === 'liquidGlass'
          ? 'rgba(255, 255, 255, 0.14)'
          : 'rgba(255, 255, 255, 0.08)';

    const navEff = profile.navSurfaceEffect;
    const topEff = profile.topBarSurfaceEffect;
    const barAlpha =
      profile.surfaceMaterial === 'liquidGlass'
        ? Math.max(0.56, Math.min(0.84, (navEff?.tintOpacityPercent ?? 68) / 100))
        : profile.surfaceMaterial === 'frosted'
          ? 0.84
          : 0.97;
    const barBase = customScheme?.surface ?? rail;
    const barBg = hexToRgba(barBase, barAlpha);

    const topAlpha =
      topEff?.kind === 'GLASS'
        ? 0.66
        : topEff?.kind === 'BLUR'
          ? 0.82
          : 0.95;
    const topBg = hexToRgba(bg, topAlpha);

    root.style.setProperty('--c-bg', bg);
    root.style.setProperty('--c-rail', rail);
    root.style.setProperty('--c-surface', surface);
    root.style.setProperty('--c-surface-high', surfaceHigh);
    root.style.setProperty('--c-fg', fg);
    root.style.setProperty('--c-muted', muted);
    root.style.setProperty('--c-border', border);
    root.style.setProperty('--c-accent', activeAccent);
    root.style.setProperty('--c-accent-fg', isLightHex(activeAccent) ? '#0B0E14' : '#FFFFFF');
    root.style.setProperty('--c-tonal', tonal);
    root.style.setProperty('--c-tonal-fg', tonalFg);
    root.style.setProperty('--c-bar-bg', barBg);
    root.style.setProperty('--c-bar-fg', fg);
    root.style.setProperty('--c-top-bg', topBg);
    root.style.setProperty('--c-radius', `${profile.cornerRadius}px`);
    root.style.setProperty(
      '--c-blur',
      profile.surfaceMaterial === 'solid' ? '0px' : `${navEff?.blurRadiusDp ?? 22}px`
    );
    root.style.setProperty(
      '--c-top-blur',
      topEff?.kind === 'SOLID' && profile.surfaceMaterial === 'solid'
        ? '0px'
        : `${topEff?.blurRadiusDp ?? 20}px`
    );
    root.style.setProperty(
      '--c-sat',
      profile.surfaceMaterial === 'solid' ? '100%' : `${navEff?.saturationPercent ?? 145}%`
    );
    root.style.setProperty(
      '--c-top-sat',
      topEff?.kind === 'SOLID' && profile.surfaceMaterial === 'solid'
        ? '100%'
        : `${topEff?.saturationPercent ?? 145}%`
    );
    root.style.setProperty(
      '--c-glass-highlight',
      profile.surfaceMaterial === 'liquidGlass'
        ? String(Math.min(0.36, (navEff?.highlightsPercent ?? 52) / 180))
        : '0'
    );
    root.style.setProperty(
      '--c-glass-depth',
      profile.surfaceMaterial === 'liquidGlass'
        ? String(Math.min(0.6, (navEff?.depthPercent ?? 65) / 130))
        : '0.28'
    );

    // Font family override
    if (profile.fontFamily === 'ibmPlex') {
      root.style.setProperty('--font-display', "'IBM Plex Sans', 'Manrope', system-ui, sans-serif");
      root.style.setProperty('--font-sans', "'IBM Plex Sans', 'Manrope', system-ui, sans-serif");
    } else if (profile.fontFamily === 'system') {
      root.style.setProperty('--font-display', "system-ui, -apple-system, 'Microsoft YaHei UI', sans-serif");
      root.style.setProperty('--font-sans', "system-ui, -apple-system, 'Microsoft YaHei UI', sans-serif");
    } else {
      root.style.setProperty('--font-display', "'Outfit', system-ui, -apple-system, 'Microsoft YaHei UI', sans-serif");
      root.style.setProperty('--font-sans', "'Manrope', system-ui, -apple-system, 'Microsoft YaHei UI', sans-serif");
    }
  }, [profile, resolvedDark, activeAccent]);

  useEffect(() => {
    try {
      localStorage.setItem(PROFILE_STORAGE_KEY, JSON.stringify(profile));
    } catch {}
  }, [profile]);

  useEffect(() => {
    try {
      localStorage.setItem(CUSTOM_PRESETS_KEY, JSON.stringify(customPresets));
    } catch {}
  }, [customPresets]);

  useEffect(() => {
    try {
      localStorage.setItem(DSP_STORAGE_KEY, JSON.stringify(dsp));
    } catch {}
    engineRef.current?.applyDsp(dsp);
  }, [dsp]);

  // Audio adapter initialization
  const handleNextRef = useRef<() => void>(() => {});
  useEffect(() => {
    const adapter = new WebAudioEngineAdapter();
    engineRef.current = adapter;
    adapter.loadTrack(SEED_TRACKS[0], false);
    adapter.seek(1);
    adapter.onTimeUpdate = (t) => setCurrentTime(t);
    adapter.onEnded = () => handleNextRef.current();
    return () => adapter.dispose();
  }, []);

  // A-B Loop monitor
  useEffect(() => {
    if (abLoop.a !== null && abLoop.b !== null && abLoop.b > abLoop.a && currentTime >= abLoop.b) {
      engineRef.current?.seek(abLoop.a);
    }
  }, [currentTime, abLoop]);

  const playTrack = (track: TrackItem, nextQueue?: TrackItem[]) => {
    if (nextQueue && nextQueue.length > 0) {
      setQueue(nextQueue);
    }
    setCurrentTrackId(track.id);
    setAbLoop({ a: null, b: null });
    setIsPlaying(true);
    engineRef.current?.loadTrack(track, true);
    engineRef.current?.applyDsp(dsp);
    setTracks((prev) =>
      prev.map((t) =>
        t.id === track.id
          ? { ...t, playCount: t.playCount + 1, lastPlayedUtc: new Date().toISOString() }
          : t
      )
    );
  };

  const handleNext = () => {
    if (stopAfterCurrent || orderMode === 'trackOnce') {
      setIsPlaying(false);
      engineRef.current?.pause();
      setStopAfterCurrent(false);
      setSleepTimerLabel(null);
      return;
    }
    if (orderMode === 'repeatOne') {
      engineRef.current?.seek(0);
      engineRef.current?.play();
      setIsPlaying(true);
      return;
    }
    const list = queue.length > 0 ? queue : tracks;
    const idx = list.findIndex((t) => t.id === currentTrack.id);
    let nextIdx = idx + 1;
    if (orderMode === 'shuffle' && list.length > 1) {
      nextIdx = Math.floor(Math.random() * list.length);
    } else if (nextIdx >= list.length) {
      if (orderMode === 'sequential') {
        setIsPlaying(false);
        return;
      }
      nextIdx = 0;
    }
    playTrack(list[nextIdx]);
  };
  handleNextRef.current = handleNext;

  const handlePrev = () => {
    if (currentTime > 4) {
      engineRef.current?.seek(0);
      return;
    }
    const list = queue.length > 0 ? queue : tracks;
    const idx = list.findIndex((t) => t.id === currentTrack.id);
    const prevIdx = idx <= 0 ? list.length - 1 : idx - 1;
    playTrack(list[prevIdx]);
  };

  const togglePlay = () => {
    if (isPlaying) {
      engineRef.current?.pause();
      setIsPlaying(false);
    } else {
      engineRef.current?.play();
      setIsPlaying(true);
    }
  };

  const handleImportLocalFiles = (files: FileList) => {
    const imported: TrackItem[] = Array.from(files).map((file, i) => {
      const url = URL.createObjectURL(file);
      const ext = file.name.split('.').pop()?.toUpperCase() || 'AUDIO';
      const stem = file.name.replace(/\.[^.]+$/, '');
      const parts = stem.split(' - ');
      return {
        id: `local_${Date.now()}_${i}`,
        title: parts.length >= 2 ? parts.slice(1).join(' - ') : stem,
        artist: parts.length >= 2 ? parts[0] : '本地导入',
        album: '本地导入曲目',
        albumArtist: parts.length >= 2 ? parts[0] : '本地导入',
        duration: 210,
        trackNumber: i + 1,
        discNumber: 1,
        year: new Date().getFullYear(),
        genre: '本地文件',
        filePath: `/LocalImport/${file.name}`,
        folderPath: '/LocalImport',
        codec: ext,
        bits: ext === 'FLAC' || ext === 'WAV' ? 24 : 16,
        sampleRate: ext === 'FLAC' || ext === 'WAV' ? 96000 : 44100,
        bitrate: ext === 'FLAC' ? 2400 : 320,
        isFavorite: false,
        rating: 0,
        playCount: 0,
        lastPlayedUtc: '',
        dateAdded: Math.floor(Date.now() / 1000),
        sourceId: 'local',
        sourceName: '本地导入',
        artworkUrl: SEED_TRACKS[i % SEED_TRACKS.length].artworkUrl,
        dominantColor: SEED_TRACKS[i % SEED_TRACKS.length].dominantColor,
        audioUrl: url,
      };
    });
    setTracks((prev) => [...imported, ...prev]);
    if (imported[0]) playTrack(imported[0], imported);
  };

  const activeLyricText = useMemo(() => {
    const lines = currentTrack.lyrics;
    if (!lines || lines.length === 0) return `${currentTrack.title} — ${currentTrack.artist}`;
    let active = lines[0];
    for (const l of lines) {
      if (currentTime >= l.timeSec) active = l;
    }
    return active.translation ? `${active.text}  ·  ${active.translation}` : active.text;
  }, [currentTrack, currentTime]);

  const topRailItems: { id: PrimaryRoute; label: string; icon: React.ComponentType<{ className?: string }> }[] = [
    { id: 'home', label: '首页', icon: Home },
    { id: 'library', label: '媒体库', icon: Library },
    { id: 'search', label: '搜索', icon: Search },
  ];

  const bottomRailItems: { id: PrimaryRoute; label: string; icon: React.ComponentType<{ className?: string }> }[] = [
    { id: 'dsp', label: 'DSP 音效', icon: Sliders },
    { id: 'tagEditor', label: '标签编辑', icon: Tag },
    { id: 'settings', label: '设置', icon: Settings },
  ];

  const mobileNavItems = [
    { id: 'home' as PrimaryRoute, label: '首页', icon: Home },
    { id: 'library' as PrimaryRoute, label: '媒体库', icon: Library },
    { id: 'search' as PrimaryRoute, label: '搜索', icon: Search },
    { id: 'dsp' as PrimaryRoute, label: '音效', icon: Sliders },
    { id: 'settings' as PrimaryRoute, label: '设置', icon: Settings },
  ];

  return (
    <div
      className={`flex min-h-screen w-full ${profile.navRailOnRight ? 'md:flex-row-reverse' : 'md:flex-row'}`}
      style={{ backgroundColor: 'var(--c-bg)', color: 'var(--c-fg)' }}
    >
      {/* Desktop / Tablet Slim Left (or Right) Navigation Rail — Exact Desktop Screenshots 1-3 */}
      <aside
        className="sticky top-0 hidden h-screen w-[72px] shrink-0 flex-col items-center justify-between border-r py-5 md:flex"
        style={{
          backgroundColor: 'var(--c-rail)',
          borderColor: 'var(--c-border)',
        }}
      >
        <div className="flex flex-col items-center gap-3">
          {topRailItems.map((item) => {
            const Icon = item.icon;
            const active = route === item.id;
            return (
              <button
                key={item.id}
                type="button"
                title={item.label}
                onClick={() => {
                  setRoute(item.id);
                  if (item.id === 'library') {
                    setLibraryCategory(null);
                    setSelectedAlbum(null);
                    setSelectedArtist(null);
                  }
                }}
                className="flex h-11 w-11 items-center justify-center rounded-full transition-colors"
                style={{
                  backgroundColor: active ? 'var(--c-tonal)' : 'transparent',
                  color: active ? 'var(--c-tonal-fg)' : 'var(--c-muted)',
                }}
              >
                <Icon className="h-5 w-5" />
              </button>
            );
          })}
        </div>

        <div className="flex flex-col items-center gap-3">
          {bottomRailItems.map((item) => {
            const Icon = item.icon;
            const active = route === item.id;
            return (
              <button
                key={item.id}
                type="button"
                title={item.label}
                onClick={() => setRoute(item.id)}
                className="flex h-11 w-11 items-center justify-center rounded-full transition-colors"
                style={{
                  backgroundColor: active ? 'var(--c-tonal)' : 'transparent',
                  color: active ? 'var(--c-tonal-fg)' : 'var(--c-muted)',
                }}
              >
                <Icon className="h-5 w-5" />
              </button>
            );
          })}
        </div>
      </aside>

      {/* Main Content Area */}
      <main className="relative min-w-0 flex-1 overflow-x-hidden">
        {/* Optional Floating Desktop Lyrics Pill */}
        {profile.floatingLyricsEnabled && (
          <div className="pointer-events-none fixed top-3 right-4 left-4 z-40 flex justify-center">
            <div className="celeste-glass pointer-events-auto flex items-center gap-3 rounded-full px-5 py-2 text-xs font-medium shadow-xl">
              <span>{activeLyricText}</span>
              <button
                type="button"
                onClick={() => setProfile((p) => ({ ...p, floatingLyricsEnabled: false }))}
                className="opacity-60 hover:opacity-100"
                aria-label="关闭悬浮歌词"
              >
                <X className="h-3.5 w-3.5" />
              </button>
            </div>
          </div>
        )}

        {route === 'home' && (
          <HomeView
            currentTrack={currentTrack}
            isPlaying={isPlaying}
            tracks={tracks}
            albums={albums}
            artists={allArtists}
            folderCount={folderCount}
            profile={profile}
            onTogglePlay={togglePlay}
            onGenerateRandomQueue={() => {
              const shuffled = [...tracks].sort(() => Math.random() - 0.5);
              setOrderMode('shuffle');
              playTrack(shuffled[0], shuffled);
            }}
            onOpenCategory={(cat) => {
              setRoute('library');
              setSelectedAlbum(null);
              setSelectedArtist(null);
              setLibraryCategory(cat);
            }}
            onOpenAlbum={(alb) => {
              setRoute('library');
              setSelectedArtist(null);
              setSelectedAlbum(alb);
            }}
            onOpenArtist={(ar) => {
              setRoute('library');
              setSelectedAlbum(null);
              setSelectedArtist(ar);
            }}
            onPlayTrack={playTrack}
            onOpenNowPlaying={() => {
              setNowPlayingTab('player');
              setNowPlayingOpen(true);
            }}
            onOpenSearch={() => setRoute('search')}
            onOpenDsp={() => setRoute('dsp')}
            onOpenSettings={() => setRoute('settings')}
            onOpenQueue={() => {
              setNowPlayingTab('queue');
              setNowPlayingOpen(true);
            }}
          />
        )}

        {route === 'library' && (
          <LibraryHubView
            tracks={tracks}
            albums={albums}
            albumArtists={albumArtists}
            allArtists={allArtists}
            playlists={playlists}
            profile={profile}
            activeCategory={libraryCategory}
            selectedAlbum={selectedAlbum}
            selectedArtist={selectedArtist}
            onSelectCategory={setLibraryCategory}
            onSelectAlbum={setSelectedAlbum}
            onSelectArtist={setSelectedArtist}
            onPlayTrack={playTrack}
            onEnqueueTrack={(t) =>
              setQueue((prev) => (prev.some((x) => x.id === t.id) ? prev : [...prev, t]))
            }
            onToggleFavorite={(id) =>
              setTracks((prev) => prev.map((t) => (t.id === id ? { ...t, isFavorite: !t.isFavorite } : t)))
            }
            onSetRating={(id, r) =>
              setTracks((prev) => prev.map((t) => (t.id === id ? { ...t, rating: r } : t)))
            }
            onOpenTagEditor={(ids) => {
              setTagInitialIds(ids);
              setRoute('tagEditor');
            }}
            onCreatePlaylist={(name) =>
              setPlaylists((prev) => [
                {
                  id: `pl_${Date.now()}`,
                  name,
                  description: '自定义播放列表',
                  trackIds: [currentTrack.id],
                  updatedAt: Math.floor(Date.now() / 1000),
                },
                ...prev,
              ])
            }
            onDeletePlaylist={(id) => setPlaylists((prev) => prev.filter((p) => p.id !== id))}
            onImportLocalFiles={handleImportLocalFiles}
            onUpdateSort={(pageKey, field, ascending) =>
              setProfile((p) => ({
                ...p,
                sortByPage: { ...p.sortByPage, [pageKey]: { field, ascending } },
              }))
            }
            onQuickUpdateLibraryLayout={(patch) => setProfile((p) => ({ ...p, ...patch }))}
          />
        )}

        {route === 'search' && (
          <SearchView
            tracks={tracks}
            albums={albums}
            artists={allArtists}
            playlists={playlists}
            profile={profile}
            onPlayTrack={playTrack}
            onOpenAlbum={(alb) => {
              setRoute('library');
              setSelectedAlbum(alb);
            }}
            onOpenArtist={(ar) => {
              setRoute('library');
              setSelectedArtist(ar);
            }}
          />
        )}

        {route === 'dsp' && <DspWorkbenchView dsp={dsp} onUpdateDsp={setDsp} />}

        {route === 'tagEditor' && (
          <TagEditorView
            tracks={tracks}
            initialSelectedIds={tagInitialIds}
            onApplyChanges={(updates) => {
              setTracks((prev) =>
                prev.map((t) => {
                  const patch = updates.get(t.id);
                  return patch ? { ...t, ...patch } : t;
                })
              );
            }}
          />
        )}

        {route === 'settings' && (
          <SettingsView
            profile={profile}
            dsp={dsp}
            currentTrack={currentTrack}
            networkSources={networkSources}
            customPresets={customPresets}
            onUpdateProfile={(patch) => setProfile((p) => ({ ...p, ...patch }))}
            onResetProfile={() => setProfile(DEFAULT_UI_PROFILE)}
            onUpdateDsp={setDsp}
            onAddNetworkSource={(src) => setNetworkSources((prev) => [src, ...prev])}
            onDeleteNetworkSource={(id) =>
              setNetworkSources((prev) => prev.filter((s) => s.id !== id))
            }
            onSaveCustomPreset={(preset) =>
              setCustomPresets((prev) => [preset, ...prev.filter((p) => p.id !== preset.id)])
            }
            onDeleteCustomPreset={(id) =>
              setCustomPresets((prev) => prev.filter((p) => p.id !== id))
            }
            onOpenDsp={() => setRoute('dsp')}
          />
        )}
      </main>

      {/* Responsive Floating Player Bar */}
      <FloatingPlayerBar
        track={currentTrack}
        isPlaying={isPlaying}
        currentTime={currentTime}
        volume={volume}
        orderMode={orderMode}
        profile={profile}
        accentColor={activeAccent}
        onTogglePlay={togglePlay}
        onPrev={handlePrev}
        onNext={handleNext}
        onSeekRatio={(ratio) => engineRef.current?.seek(ratio * currentTrack.duration)}
        onVolumeChange={(v) => {
          setVolume(v);
          engineRef.current?.setVolume(v);
        }}
        onToggleFavorite={() =>
          setTracks((prev) =>
            prev.map((t) => (t.id === currentTrack.id ? { ...t, isFavorite: !t.isFavorite } : t))
          )
        }
        onCycleOrder={() => {
          const modes: PlaybackOrderMode[] = ['sequential', 'repeatAll', 'repeatOne', 'shuffle', 'trackOnce'];
          setOrderMode(modes[(modes.indexOf(orderMode) + 1) % modes.length]);
        }}
        onOpenNowPlaying={(tab = 'player') => {
          setNowPlayingTab(tab);
          setNowPlayingOpen(true);
        }}
        onOpenQueue={() => {
          setNowPlayingTab('queue');
          setNowPlayingOpen(true);
        }}
        onOpenDsp={() => setRoute('dsp')}
        onOpenSignalChain={() => setShowSignalChainModal(true)}
      />

      {/* Mobile Bottom Navigation Bar (< md): Supports Material 3 Sliding Capsule & Symphi Floating Double Capsule */}
      {(() => {
        const activeIdx = Math.max(
          0,
          mobileNavItems.findIndex((i) => i.id === route)
        );
        const isDoubleCapsule = profile.floatingDoubleCapsule;
        const isCompact = profile.bottomNavCompact;
        return (
          <div
            className={`fixed right-0 bottom-0 left-0 z-30 md:hidden ${
              isDoubleCapsule ? 'px-5 pb-2.5' : ''
            }`}
          >
            <nav
              className={`celeste-glass relative grid grid-cols-5 items-center ${
                isDoubleCapsule
                  ? 'h-[56px] rounded-full shadow-2xl shadow-black/45'
                  : isCompact
                    ? 'pb-safe h-[54px] border-t'
                    : 'pb-safe h-[60px] border-t'
              }`}
              style={{ borderColor: 'var(--c-border)' }}
            >
              {/* Animated GPU Sliding Spring Capsule Indicator */}
              {profile.navIndicatorPill && (
                <div
                  aria-hidden="true"
                  className="pointer-events-none absolute top-1.5 bottom-1.5 left-0 w-1/5 px-2"
                  style={{
                    transform: `translateX(${activeIdx * 100}%)`,
                    transition: 'transform var(--c-duration) var(--c-ease)',
                  }}
                >
                  <div
                    className="h-full w-full rounded-full"
                    style={{
                      backgroundColor: 'var(--c-tonal)',
                      opacity: 0.72,
                    }}
                  />
                </div>
              )}

              {mobileNavItems.map((item) => {
                const Icon = item.icon;
                const active = route === item.id;
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => {
                      setRoute(item.id);
                      if (item.id === 'library') {
                        setLibraryCategory(null);
                        setSelectedAlbum(null);
                        setSelectedArtist(null);
                      }
                    }}
                    className="celeste-jelly relative z-10 flex min-h-[44px] flex-col items-center justify-center gap-0.5"
                    style={{ color: active ? 'var(--c-accent)' : 'var(--c-muted)' }}
                  >
                    <Icon className="h-[19px] w-[19px]" />
                    {!isCompact && !isDoubleCapsule && (
                      <span className="text-[10px] font-medium leading-none">{item.label}</span>
                    )}
                  </button>
                );
              })}
            </nav>
          </div>
        );
      })()}

      {/* Fullscreen 6-Style Now Playing Overlay */}
      <NowPlayingOverlay
        open={nowPlayingOpen}
        initialTab={nowPlayingTab}
        track={currentTrack}
        queue={queue}
        isPlaying={isPlaying}
        currentTime={currentTime}
        orderMode={orderMode}
        playbackRate={playbackRate}
        abLoop={abLoop}
        sleepTimerLabel={sleepTimerLabel}
        profile={profile}
        accentColor={activeAccent}
        onClose={() => setNowPlayingOpen(false)}
        onTogglePlay={togglePlay}
        onPrev={handlePrev}
        onNext={handleNext}
        onSeekRatio={(ratio) => engineRef.current?.seek(ratio * currentTrack.duration)}
        onSeekSeconds={(sec) => engineRef.current?.seek(sec)}
        onToggleFavorite={() =>
          setTracks((prev) =>
            prev.map((t) => (t.id === currentTrack.id ? { ...t, isFavorite: !t.isFavorite } : t))
          )
        }
        onSetRating={(rating) =>
          setTracks((prev) => prev.map((t) => (t.id === currentTrack.id ? { ...t, rating } : t)))
        }
        onCycleOrder={() => {
          const modes: PlaybackOrderMode[] = ['sequential', 'repeatAll', 'repeatOne', 'shuffle', 'trackOnce'];
          setOrderMode(modes[(modes.indexOf(orderMode) + 1) % modes.length]);
        }}
        onPlaybackRateChange={(rate) => {
          setPlaybackRate(rate);
          engineRef.current?.setPlaybackRate(rate);
        }}
        onSetAbPoint={(pt) => {
          if (pt === 'a') setAbLoop({ a: currentTime, b: null });
          else if (pt === 'b') setAbLoop((prev) => ({ ...prev, b: currentTime }));
          else setAbLoop({ a: null, b: null });
        }}
        onSetSleepTimer={(mins, afterCurr) => {
          if (sleepTimerRef.current) window.clearTimeout(sleepTimerRef.current);
          if (afterCurr) {
            setStopAfterCurrent(true);
            setSleepTimerLabel('播完本首');
            return;
          }
          setStopAfterCurrent(false);
          if (!mins) {
            setSleepTimerLabel(null);
            return;
          }
          setSleepTimerLabel(`${mins}m`);
          sleepTimerRef.current = window.setTimeout(() => {
            engineRef.current?.pause();
            setIsPlaying(false);
            setSleepTimerLabel(null);
          }, mins * 60_000);
        }}
        onChangeStyle={(style: NowPlayingStyle) =>
          setProfile((p) => {
            const styleDefaults: Record<
              NowPlayingStyle,
              Pick<UiProfile, 'nowPlayingBg' | 'seekBarStyle'>
            > = {
              appleMusic: { nowPlayingBg: 'coverBlur', seekBarStyle: 'thickCapsule' },
              qobuz: { nowPlayingBg: 'topGradient', seekBarStyle: 'basic' },
              symphi: { nowPlayingBg: 'coverBlur', seekBarStyle: 'wave' },
              samsungMusic: { nowPlayingBg: 'glow', seekBarStyle: 'basic' },
              stellarMaterial: { nowPlayingBg: 'flatAccent', seekBarStyle: 'waveform' },
              spotie: { nowPlayingBg: 'topGradient', seekBarStyle: 'thickCapsule' },
              tidal: { nowPlayingBg: 'pureBlack', seekBarStyle: 'waveform' },
            };
            return { ...p, nowPlayingStyle: style, ...styleDefaults[style] };
          })
        }
        onPlayQueueTrack={(t) => playTrack(t)}
        onRemoveQueueTrack={(id) =>
          setQueue((prev) => (prev.length > 1 ? prev.filter((x) => x.id !== id) : prev))
        }
        onOpenDsp={() => setRoute('dsp')}
      />

      {/* Real-time Audio Signal Chain Dialog */}
      {showSignalChainModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/65 p-4 backdrop-blur-sm"
          onClick={() => setShowSignalChainModal(false)}
        >
          <div
            className="celeste-card w-full max-w-md p-5 shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2 text-base font-bold">
                <AudioLines className="h-5 w-5" style={{ color: 'var(--c-accent)' }} />
                <span>实时音频信号链路</span>
              </div>
              <button
                type="button"
                onClick={() => setShowSignalChainModal(false)}
                className="flex h-8 w-8 items-center justify-center rounded-full hover:bg-white/10"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="mt-4 flex flex-col gap-3 text-xs">
              <div className="rounded-xl bg-white/5 p-3">
                <div style={{ color: 'var(--c-muted)' }}>源文件规格</div>
                <div className="font-mono-tabular mt-1 text-sm font-semibold">
                  {getAudioSpecLine(currentTrack)} · {getQualityTier(currentTrack)}
                </div>
              </div>
              <div className="rounded-xl bg-white/5 p-3">
                <div style={{ color: 'var(--c-muted)' }}>DSP 机架状态</div>
                <div className="mt-1 text-sm font-medium">
                  {dsp.masterEnabled
                    ? `FluidEQ 参数均衡 (${dsp.bandsA.length} 段) · 前置 ${dsp.preampDb} dB`
                    : 'DSP 旁路直通'}
                </div>
              </div>
              <div className="rounded-xl bg-white/5 p-3">
                <div style={{ color: 'var(--c-muted)' }}>输出引擎适配层</div>
                <div className="mt-1 text-sm font-medium">
                  前端链路已就绪 · 下一阶段对接 Android USB DAC Bit-Perfect 直出与 DSD/多格式原生解码
                </div>
              </div>
            </div>
            <div className="mt-4 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => {
                  setShowSignalChainModal(false);
                  setRoute('settings');
                }}
                className="inline-flex items-center gap-1.5 rounded-full px-4 py-2 text-xs font-semibold"
                style={{ backgroundColor: 'var(--c-accent)', color: 'var(--c-accent-fg)' }}
              >
                <ListMusic className="h-3.5 w-3.5" />
                <span>前往输出设置</span>
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

export default App;
