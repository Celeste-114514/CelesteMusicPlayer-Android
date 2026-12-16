export type PrimaryRoute =
  | 'home'
  | 'library'
  | 'search'
  | 'dsp'
  | 'tagEditor'
  | 'settings';

export type LibraryCategory =
  | 'albums'
  | 'albumArtists'
  | 'allArtists'
  | 'tracks'
  | 'genres'
  | 'playlists'
  | 'files'
  | 'favorites'
  | 'recentlyPlayed'
  | 'mostPlayed'
  | 'rated'
  | 'unplayed'
  | 'hiRes'
  | 'formats'
  | 'sampleRates'
  | 'years'
  | 'decades'
  | 'sources';

export type ThemeMode = 'system' | 'light' | 'dark' | 'amoled';
export type SurfaceMaterial = 'solid' | 'frosted' | 'liquidGlass';
export type SurfaceEffectKind = 'SOLID' | 'BLUR' | 'GLASS';
export type MotionStyle = 'material' | 'biliSpring' | 'reduced';
export type ColorSource = 'default' | 'dynamicCover' | 'customSeed';
export type PaletteStyle = 'TonalSpot' | 'Fidelity' | 'Neutral' | 'Monochrome' | 'Vibrant';
export type ColorSpec = 'SPEC_2021' | 'SPEC_2025';
export type FontFamilyPref = 'outfit' | 'ibmPlex' | 'system';

export type HomeSectionLayout =
  | 'grid3'
  | 'compactDoubleRow'
  | 'bigCard'
  | 'banner'
  | 'strip'
  | 'list';

export type HomeShortcutId =
  | 'songmix'
  | 'albummix'
  | 'favorites'
  | 'recent'
  | 'hiRes'
  | 'queue'
  | 'dsp'
  | 'search'
  | 'library'
  | 'settings';

export type LibraryTileStyle = 'tile' | 'compactRow';

export type NowPlayingStyle =
  | 'appleMusic'
  | 'tidal'
  | 'samsungMusic'
  | 'stellarMaterial'
  | 'spotie'
  | 'qobuz'
  | 'symphi';

export type NowPlayingBg =
  | 'coverBlur'
  | 'pureBlack'
  | 'topGradient'
  | 'flatAccent'
  | 'glow';

export type SeekBarStyle = 'waveform' | 'thickCapsule' | 'wave' | 'basic';
export type ArtistAvatarShape = 'circle' | 'rounded' | 'squircle' | 'square';
export type LyricsFocusPosition = 'NEAR_TOP' | 'CENTER';

export type PlaybackOrderMode =
  | 'sequential'
  | 'repeatAll'
  | 'repeatOne'
  | 'shuffle'
  | 'trackOnce';

export interface SurfaceEffectConfig {
  kind: SurfaceEffectKind;
  blurRadiusDp: number;
  saturationPercent: number;
  grainPercent: number;
  tintOpacityPercent: number;
  refractionPercent: number;
  depthPercent: number;
  highlightsPercent: number;
  cornerRadiusDp: number;
}

export interface CustomSchemeOverrides {
  name?: string;
  primary?: string;
  background?: string;
  rail?: string;
  surface?: string;
  surfaceHigh?: string;
  tonal?: string;
  tonalFg?: string;
  onSurface?: string;
}

export interface HomeSectionConfig {
  id:
    | 'recentAlbums'
    | 'rediscoverAlbums'
    | 'lastPlayedAlbums'
    | 'randomArtists'
    | 'randomAlbums'
    | 'continueAlbums'
    | 'mostPlayedTracks';
  title: string;
  enabled: boolean;
  layout: HomeSectionLayout;
}

export interface PageSortPref {
  field: string;
  ascending: boolean;
}

export interface UiProfile {
  activePresetId: string;
  sourceAppName?: string;
  // Layer 1: Color, Theme & Typography (Symfonium `a`)
  themeMode: ThemeMode;
  colorSource: ColorSource;
  seedColor: string;
  paletteStyle: PaletteStyle;
  colorSpec: ColorSpec;
  highContrast: boolean;
  fontFamily: FontFamilyPref;
  customSchemeDark?: CustomSchemeOverrides;
  customSchemeLight?: CustomSchemeOverrides;
  // Layer 2: Surface Material & BiliPai Motion (Symfonium `d` effects)
  surfaceMaterial: SurfaceMaterial;
  motionStyle: MotionStyle;
  reducedMotion: boolean;
  navSurfaceEffect: SurfaceEffectConfig;
  topBarSurfaceEffect: SurfaceEffectConfig;
  // Layer 3: Shell Skeleton, Geometry & Navigation
  cornerRadius: number;
  navRailOnRight: boolean;
  bottomNavCompact: boolean;
  navIndicatorPill: boolean;
  floatingDoubleCapsule: boolean;
  hideBottomTabsOnHome: boolean;
  // Layer 4: Portrait-Dense Home & Library (Symfonium `i`)
  homeShortcuts: HomeShortcutId[];
  homeSections: HomeSectionConfig[];
  libraryPortraitCols: 2 | 3;
  libraryLandscapeCols: 4 | 5 | 6;
  libraryTileStyle: LibraryTileStyle;
  artistAvatarShape: ArtistAvatarShape;
  gridColumns: number;
  showItemCounts: boolean;
  // Layer 5: Now Playing & Lyrics (Symfonium NP v0/v1 & Lyrics v15/v16)
  nowPlayingStyle: NowPlayingStyle;
  nowPlayingBg: NowPlayingBg;
  seekBarStyle: SeekBarStyle;
  coverPlayingScale: number;
  vinylDiscCover: boolean;
  lyricsFontSize: number;
  lyricsFontWeight: 500 | 600 | 700 | 800;
  lyricsAlign: 'left' | 'center';
  lyricsFocusPosition: LyricsFocusPosition;
  lyricsInactiveScale: number;
  lyricsFadeDistant: boolean;
  lyricsGlowActive: boolean;
  showTranslation: boolean;
  showRomaji: boolean;
  floatingLyricsEnabled: boolean;
  qualityTemplate: string;
  sortByPage: Record<string, PageSortPref>;
}

export interface BuiltInStylePreset {
  id: string;
  name: string;
  subtitle: string;
  badge: string;
  swatch: string;
  surfaceTag: string;
  sourceJsonUrl?: string;
  patch: Partial<UiProfile>;
}

export interface CustomImportedPreset {
  id: string;
  name: string;
  sourceFormat: 'symfonium' | 'celeste';
  appVersion?: string;
  swatch: string;
  importedAt: number;
  mappedCount: number;
  patch: Partial<UiProfile>;
}

export interface SymfoniumParseResult {
  ok: boolean;
  name: string;
  sourceFormat: 'symfonium' | 'celeste';
  appVersion?: string;
  swatch: string;
  patch: Partial<UiProfile>;
  mappedModules: string[];
  warnings: string[];
  error?: string;
}

export interface LyricLine {
  timeSec: number;
  text: string;
  translation?: string;
  romaji?: string;
}

export interface TrackItem {
  id: string;
  title: string;
  artist: string;
  album: string;
  albumArtist: string;
  duration: number;
  trackNumber: number;
  discNumber: number;
  year: number;
  genre: string;
  filePath: string;
  folderPath: string;
  codec: string;
  bits: number;
  sampleRate: number;
  bitrate: number;
  isFavorite: boolean;
  rating: number;
  playCount: number;
  lastPlayedUtc: string;
  dateAdded: number;
  sourceId: string;
  sourceName: string;
  artworkUrl: string;
  dominantColor: string;
  audioUrl?: string;
  lyrics?: LyricLine[];
  comment?: string;
  composer?: string;
}

export interface AlbumGroup {
  id: string;
  name: string;
  artist: string;
  year: number;
  artworkUrl: string;
  dominantColor: string;
  tracks: TrackItem[];
  totalDuration: number;
  primaryGenre: string;
}

export interface ArtistGroup {
  id: string;
  name: string;
  artworkUrl: string;
  dominantColor: string;
  albums: AlbumGroup[];
  tracks: TrackItem[];
  totalDuration: number;
}

export interface BucketGroup {
  id: string;
  name: string;
  subtitle: string;
  artworkUrl: string;
  tracks: TrackItem[];
  albums: AlbumGroup[];
}

export interface PlaylistItem {
  id: string;
  name: string;
  description: string;
  trackIds: string[];
  updatedAt: number;
}

export interface NetworkSourceConfig {
  id: string;
  name: string;
  protocol: 'WEBDAV' | 'SUBSONIC' | 'JELLYFIN';
  baseUrl: string;
  username: string;
  rootPath: string;
  trackCount: number;
  status: 'connected' | 'idle' | 'syncing';
}

export interface FluidEqBand {
  id: string;
  enabled: boolean;
  type: 'peaking' | 'lowshelf' | 'highshelf';
  frequency: number;
  gainDb: number;
  q: number;
}

export interface DspRackModule {
  id: string;
  name: string;
  subtitle: string;
  enabled: boolean;
  backendPending?: boolean;
}

export interface OpraPreset {
  id: string;
  brand: string;
  model: string;
  source: 'OPRA' | 'AutoEQ';
  preampDb: number;
  bands: Omit<FluidEqBand, 'id'>[];
}

export interface DspState {
  masterEnabled: boolean;
  preampDb: number;
  abSlot: 'A' | 'B';
  bandsA: FluidEqBand[];
  bandsB: FluidEqBand[];
  activeOpraId: string | null;
  rackModules: DspRackModule[];
  replayGainMode: 'off' | 'track' | 'album';
  crossfadeMs: number;
  outputMode: 'system' | 'androidBitPerfectPending' | 'usbDacPending';
  bufferMs: number;
  dsdMode: 'pcm' | 'dop' | 'native';
}

export interface TagDraftChange {
  trackId: string;
  fileName: string;
  field: keyof Pick<
    TrackItem,
    'title' | 'artist' | 'album' | 'albumArtist' | 'year' | 'genre' | 'comment'
  >;
  fieldLabel: string;
  oldValue: string;
  newValue: string;
}

export interface SettingsSectionMeta {
  id:
    | 'interface'
    | 'playback'
    | 'lyrics'
    | 'sources'
    | 'cache'
    | 'system'
    | 'advanced';
  title: string;
  description: string;
  keywords: string;
}

export type AppearanceSubPageId =
  | 'theme'
  | 'materialMotion'
  | 'navHome'
  | 'libraryDetail'
  | 'playerBar'
  | 'lyrics'
  | 'jsonCenter';
