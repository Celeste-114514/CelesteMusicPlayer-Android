import React, { useMemo, useState } from 'react';
import {
  ArrowDown,
  ArrowLeft,
  ArrowUp,
  AudioWaveform,
  Ban,
  Calendar,
  CalendarRange,
  ChevronDown,
  ChevronRight,
  Clock,
  Disc3,
  FileAudio,
  Folder,
  HardDrive,
  Heart,
  History,
  LayoutGrid,
  List,
  ListMusic,
  Music2,
  Play,
  Plus,
  Sparkles,
  Star,
  Tag,
  Tags,
  Trash2,
  TrendingUp,
  Upload,
  UserCheck,
  Users,
} from 'lucide-react';
import type {
  AlbumGroup,
  ArtistGroup,
  BucketGroup,
  LibraryCategory,
  LibraryTileStyle,
  PlaylistItem,
  TrackItem,
  UiProfile,
} from '../../types/celeste';
import {
  buildBuckets,
  effectiveCodec,
  formatDuration,
  getQualityBadge,
  getQualityTier,
  getSampleRateLabel,
  sortAlbums,
  sortArtists,
  sortTracks,
} from '../../utils/libraryTaxonomy';

interface LibraryHubViewProps {
  tracks: TrackItem[];
  albums: AlbumGroup[];
  albumArtists: ArtistGroup[];
  allArtists: ArtistGroup[];
  playlists: PlaylistItem[];
  profile: UiProfile;
  activeCategory: LibraryCategory | null;
  selectedAlbum: AlbumGroup | null;
  selectedArtist: ArtistGroup | null;
  onSelectCategory: (cat: LibraryCategory | null) => void;
  onSelectAlbum: (album: AlbumGroup | null) => void;
  onSelectArtist: (artist: ArtistGroup | null) => void;
  onPlayTrack: (track: TrackItem, queue: TrackItem[]) => void;
  onEnqueueTrack: (track: TrackItem) => void;
  onToggleFavorite: (trackId: string) => void;
  onSetRating: (trackId: string, rating: number) => void;
  onOpenTagEditor: (trackIds?: string[]) => void;
  onCreatePlaylist: (name: string) => void;
  onDeletePlaylist: (id: string) => void;
  onImportLocalFiles: (files: FileList) => void;
  onUpdateSort: (pageKey: string, field: string, ascending: boolean) => void;
  onQuickUpdateLibraryLayout?: (patch: {
    libraryPortraitCols?: 2 | 3;
    libraryTileStyle?: LibraryTileStyle;
  }) => void;
}

const ALBUM_SORTS = [
  { id: 'name', label: '专辑名称' },
  { id: 'artist', label: '专辑艺术家' },
  { id: 'year', label: '发行年份' },
  { id: 'trackCount', label: '曲目数量' },
  { id: 'duration', label: '总时长' },
  { id: 'quality', label: '音质规格' },
];

const ARTIST_SORTS = [
  { id: 'name', label: '艺术家名称' },
  { id: 'albumCount', label: '专辑数量' },
  { id: 'trackCount', label: '曲目数量' },
  { id: 'duration', label: '总时长' },
];

const TRACK_SORTS = [
  { id: 'title', label: '曲目标题' },
  { id: 'artist', label: '艺术家' },
  { id: 'album', label: '专辑' },
  { id: 'trackNumber', label: '曲目号' },
  { id: 'year', label: '发行年份' },
  { id: 'duration', label: '时长' },
  { id: 'quality', label: '音质规格' },
  { id: 'codec', label: '音频格式' },
  { id: 'favorite', label: '喜欢优先' },
];

export const LibraryHubView: React.FC<LibraryHubViewProps> = ({
  tracks,
  albums,
  albumArtists,
  allArtists,
  playlists,
  profile,
  activeCategory,
  selectedAlbum,
  selectedArtist,
  onSelectCategory,
  onSelectAlbum,
  onSelectArtist,
  onPlayTrack,
  onEnqueueTrack,
  onToggleFavorite,
  onSetRating,
  onOpenTagEditor,
  onCreatePlaylist,
  onDeletePlaylist,
  onImportLocalFiles,
  onUpdateSort,
  onQuickUpdateLibraryLayout,
}) => {
  const [selectedBucket, setSelectedBucket] = useState<BucketGroup | null>(null);
  const [newPlaylistName, setNewPlaylistName] = useState('');
  const [collapsedGroups, setCollapsedGroups] = useState<Record<string, boolean>>({});

  const toggleGroup = (title: string) =>
    setCollapsedGroups((prev) => ({ ...prev, [title]: !prev[title] }));

  const genreBuckets = useMemo(
    () => buildBuckets(tracks, (t) => ({ id: t.genre || '未分类', name: t.genre || '未分类' })),
    [tracks]
  );
  const folderBuckets = useMemo(
    () =>
      buildBuckets(tracks, (t) => ({
        id: t.folderPath || '本地音乐',
        name: (t.folderPath || '本地音乐').split('/').pop() || '本地音乐',
        subtitle: t.folderPath,
      })),
    [tracks]
  );
  const hiResBuckets = useMemo(
    () => buildBuckets(tracks, (t) => ({ id: getQualityTier(t), name: getQualityTier(t) })),
    [tracks]
  );
  const formatBuckets = useMemo(
    () =>
      buildBuckets(tracks, (t) => {
        const c = effectiveCodec(t) || '未知';
        return { id: c, name: c };
      }),
    [tracks]
  );
  const sampleRateBuckets = useMemo(
    () => buildBuckets(tracks, (t) => ({ id: getSampleRateLabel(t), name: getSampleRateLabel(t) })),
    [tracks]
  );
  const yearBuckets = useMemo(
    () =>
      buildBuckets(tracks, (t) => ({
        id: String(t.year || 0),
        name: t.year > 0 ? `${t.year} 年` : '未知年份',
      })),
    [tracks]
  );
  const decadeBuckets = useMemo(
    () =>
      buildBuckets(tracks, (t) => {
        const dec = t.year > 0 ? Math.floor(t.year / 10) * 10 : 0;
        return { id: String(dec), name: dec > 0 ? `${dec}s 年代` : '未知年代' };
      }),
    [tracks]
  );
  const sourceBuckets = useMemo(
    () => buildBuckets(tracks, (t) => ({ id: t.sourceId || 'local', name: t.sourceName || '本地设备' })),
    [tracks]
  );

  const favoriteTracks = useMemo(() => tracks.filter((t) => t.isFavorite), [tracks]);
  const recentTracks = useMemo(
    () => [...tracks].filter((t) => t.lastPlayedUtc).sort((a, b) => b.lastPlayedUtc.localeCompare(a.lastPlayedUtc)),
    [tracks]
  );
  const mostPlayedTracks = useMemo(
    () => [...tracks].filter((t) => t.playCount > 0).sort((a, b) => b.playCount - a.playCount),
    [tracks]
  );
  const ratedTracks = useMemo(
    () => [...tracks].filter((t) => t.rating >= 4).sort((a, b) => b.rating - a.rating),
    [tracks]
  );
  const unplayedTracks = useMemo(() => tracks.filter((t) => t.playCount === 0), [tracks]);

  const avatarRadius =
    profile.artistAvatarShape === 'circle'
      ? '9999px'
      : profile.artistAvatarShape === 'squircle'
        ? '26%'
        : profile.artistAvatarShape === 'rounded'
          ? '16px'
          : '4px';

  const renderSortBar = (
    pageKey: string,
    countLabel: string,
    options: { id: string; label: string }[]
  ) => {
    const pref = profile.sortByPage[pageKey] ?? { field: options[0].id, ascending: true };
    return (
      <div className="flex flex-wrap items-center justify-between gap-2 pb-1">
        <span className="text-xs" style={{ color: 'var(--c-muted)' }}>
          {countLabel}
        </span>
        <div className="flex items-center gap-2">
          <select
            value={pref.field}
            onChange={(e) => onUpdateSort(pageKey, e.target.value, pref.ascending)}
            className="celeste-card h-9 px-3 text-xs font-medium outline-none"
            style={{ color: 'var(--c-fg)' }}
          >
            {options.map((o) => (
              <option key={o.id} value={o.id} style={{ backgroundColor: '#151922', color: '#eef1f7' }}>
                排序：{o.label}
              </option>
            ))}
          </select>
          <button
            type="button"
            onClick={() => onUpdateSort(pageKey, pref.field, !pref.ascending)}
            className="celeste-card celeste-card-interactive celeste-jelly flex h-9 w-9 items-center justify-center"
            title={pref.ascending ? '当前升序，点击切换降序' : '当前降序，点击切换升序'}
          >
            {pref.ascending ? <ArrowUp className="h-4 w-4" /> : <ArrowDown className="h-4 w-4" />}
          </button>
        </div>
      </div>
    );
  };

  const renderTrackList = (list: TrackItem[], showDiscSeparators = false) => {
    const hasMultiDisc = showDiscSeparators && new Set(list.map((t) => t.discNumber)).size > 1;
    let lastDisc = -1;

    if (list.length === 0) {
      return (
        <div className="celeste-card flex flex-col items-center justify-center gap-2 py-12 text-center">
          <Music2 className="h-8 w-8 opacity-40" />
          <p className="text-sm font-medium">暂无符合条件的曲目</p>
        </div>
      );
    }

    return (
      <div className="celeste-card divide-y" style={{ borderColor: 'var(--c-border)' }}>
        {list.map((track, idx) => {
          const discHeader = hasMultiDisc && track.discNumber !== lastDisc;
          if (discHeader) lastDisc = track.discNumber;
          return (
            <React.Fragment key={track.id}>
              {discHeader && (
                <div
                  className="px-3.5 py-1.5 text-xs font-semibold md:px-4 md:py-2"
                  style={{ color: 'var(--c-accent)', backgroundColor: 'rgba(255,255,255,0.02)' }}
                >
                  Disc {track.discNumber}
                </div>
              )}
              <div className="group flex min-h-[52px] items-center gap-2.5 px-3 py-1.5 transition-colors hover:bg-white/5 md:gap-3 md:px-4 md:py-2.5">
                <button
                  type="button"
                  onClick={() => onPlayTrack(track, list)}
                  className="flex min-w-0 flex-1 items-center gap-2.5 text-left md:gap-3"
                >
                  <span className="font-mono-tabular w-5 text-xs" style={{ color: 'var(--c-muted)' }}>
                    {String(track.trackNumber || idx + 1).padStart(2, '0')}
                  </span>
                  <img
                    src={track.artworkUrl}
                    alt={track.title}
                    className="h-9 w-9 shrink-0 rounded-md object-cover md:h-10 md:w-10"
                  />
                  <div className="min-w-0 flex-1">
                    <div className="truncate text-[13px] font-medium leading-tight md:text-sm" style={{ color: 'var(--c-fg)' }}>
                      {track.title}
                    </div>
                    <div className="mt-0.5 truncate text-[11px] leading-tight md:text-xs" style={{ color: 'var(--c-muted)' }}>
                      {track.artist} · {getQualityBadge(track)}
                    </div>
                  </div>
                </button>

                {/* 5-star quick rating (desktop) */}
                <div className="hidden items-center gap-0.5 md:flex">
                  {[1, 2, 3, 4, 5].map((star) => (
                    <button
                      key={star}
                      type="button"
                      onClick={() => onSetRating(track.id, track.rating === star ? 0 : star)}
                      className="p-0.5"
                      aria-label={`评分 ${star} 星`}
                    >
                      <Star
                        className="h-3.5 w-3.5"
                        fill={star <= track.rating ? '#f5b846' : 'none'}
                        color={star <= track.rating ? '#f5b846' : 'rgba(148,163,184,0.35)'}
                      />
                    </button>
                  ))}
                </div>

                <button
                  type="button"
                  onClick={() => onToggleFavorite(track.id)}
                  className="celeste-jelly flex h-9 w-9 items-center justify-center rounded-full hover:bg-white/10"
                  aria-label="喜欢"
                >
                  <Heart
                    className="h-4 w-4"
                    fill={track.isFavorite ? '#f43f5e' : 'none'}
                    color={track.isFavorite ? '#f43f5e' : 'var(--c-muted)'}
                  />
                </button>
                <button
                  type="button"
                  onClick={() => onEnqueueTrack(track)}
                  className="hidden h-8 w-8 items-center justify-center rounded-full hover:bg-white/10 sm:flex"
                  title="加入播放队列"
                >
                  <Plus className="h-4 w-4" style={{ color: 'var(--c-muted)' }} />
                </button>
                <button
                  type="button"
                  onClick={() => onOpenTagEditor([track.id])}
                  className="hidden h-8 w-8 items-center justify-center rounded-full hover:bg-white/10 sm:flex"
                  title="编辑标签"
                >
                  <Tag className="h-3.5 w-3.5" style={{ color: 'var(--c-muted)' }} />
                </button>
                <span className="font-mono-tabular w-10 text-right text-[11px] md:w-11 md:text-xs" style={{ color: 'var(--c-muted)' }}>
                  {formatDuration(track.duration)}
                </span>
              </div>
            </React.Fragment>
          );
        })}
      </div>
    );
  };

  // 1. Album Detail Screen
  if (selectedAlbum) {
    const pref = profile.sortByPage.albumDetail ?? { field: 'trackNumber', ascending: true };
    const sorted = sortTracks(selectedAlbum.tracks, pref.field, pref.ascending);
    return (
      <div className="celeste-drill-in mx-auto flex w-full max-w-[1440px] flex-col gap-5 px-3.5 pt-4 pb-40 md:gap-6 md:px-7 md:pt-5 md:pb-28">
        <button
          type="button"
          onClick={() => onSelectAlbum(null)}
          className="inline-flex h-10 w-fit items-center gap-2 text-sm font-medium transition-opacity hover:opacity-80"
          style={{ color: 'var(--c-accent)' }}
        >
          <ArrowLeft className="h-4 w-4" />
          <span>返回</span>
        </button>

        <div className="flex flex-row items-center gap-4 sm:items-end md:gap-5">
          <img
            src={selectedAlbum.artworkUrl}
            alt={selectedAlbum.name}
            className="h-28 w-28 shrink-0 object-cover shadow-xl sm:h-40 sm:w-40"
            style={{ borderRadius: `${profile.cornerRadius + 2}px` }}
          />
          <div className="flex min-w-0 flex-1 flex-col gap-1.5 md:gap-2">
            <span className="text-xs font-medium" style={{ color: 'var(--c-accent)' }}>
              专辑详情
            </span>
            <h1 className="font-display truncate text-xl font-bold sm:text-3xl">{selectedAlbum.name}</h1>
            <p className="text-xs sm:text-sm" style={{ color: 'var(--c-muted)' }}>
              {selectedAlbum.artist}
              {selectedAlbum.year > 0 ? ` · ${selectedAlbum.year}` : ''}
              {selectedAlbum.primaryGenre ? ` · ${selectedAlbum.primaryGenre}` : ''} ·{' '}
              {selectedAlbum.tracks.length} 首 · {formatDuration(selectedAlbum.totalDuration)}
            </p>
            <div className="mt-1 flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => sorted[0] && onPlayTrack(sorted[0], sorted)}
                className="celeste-jelly inline-flex h-9 items-center gap-1.5 rounded-full px-4 text-xs font-semibold sm:h-10 sm:px-5 sm:text-sm"
                style={{ backgroundColor: 'var(--c-accent)', color: 'var(--c-accent-fg)' }}
              >
                <Play className="h-3.5 w-3.5 fill-current" />
                <span>播放专辑</span>
              </button>
              <button
                type="button"
                onClick={() => onOpenTagEditor(selectedAlbum.tracks.map((t) => t.id))}
                className="celeste-jelly inline-flex h-9 items-center gap-1.5 rounded-full px-3.5 text-xs font-medium sm:h-10 sm:px-4 sm:text-sm"
                style={{ backgroundColor: 'var(--c-tonal)', color: 'var(--c-tonal-fg)' }}
              >
                <Tags className="h-3.5 w-3.5" />
                <span>批量标签</span>
              </button>
            </div>
          </div>
        </div>

        {renderSortBar('albumDetail', `共 ${sorted.length} 首曲目`, TRACK_SORTS)}
        {renderTrackList(sorted, pref.field === 'trackNumber')}
      </div>
    );
  }

  // 2. Artist Detail Screen
  if (selectedArtist) {
    return (
      <div className="celeste-drill-in mx-auto flex w-full max-w-[1440px] flex-col gap-5 px-3.5 pt-4 pb-40 md:gap-6 md:px-7 md:pt-5 md:pb-28">
        <button
          type="button"
          onClick={() => onSelectArtist(null)}
          className="inline-flex h-10 w-fit items-center gap-2 text-sm font-medium"
          style={{ color: 'var(--c-accent)' }}
        >
          <ArrowLeft className="h-4 w-4" />
          <span>返回</span>
        </button>

        <div className="flex items-center gap-4 md:gap-5">
          <img
            src={selectedArtist.artworkUrl}
            alt={selectedArtist.name}
            className="h-20 w-20 shrink-0 object-cover shadow-xl sm:h-28 sm:w-28"
            style={{ borderRadius: avatarRadius }}
          />
          <div className="flex min-w-0 flex-1 flex-col gap-1">
            <h1 className="font-display truncate text-xl font-bold sm:text-3xl">{selectedArtist.name}</h1>
            <p className="text-xs sm:text-sm" style={{ color: 'var(--c-muted)' }}>
              {selectedArtist.albums.length} 张专辑 · {selectedArtist.tracks.length} 首曲目 ·{' '}
              {formatDuration(selectedArtist.totalDuration)}
            </p>
            <button
              type="button"
              onClick={() => selectedArtist.tracks[0] && onPlayTrack(selectedArtist.tracks[0], selectedArtist.tracks)}
              className="celeste-jelly mt-1 inline-flex h-9 w-fit items-center gap-1.5 rounded-full px-4 text-xs font-semibold sm:text-sm"
              style={{ backgroundColor: 'var(--c-accent)', color: 'var(--c-accent-fg)' }}
            >
              <Play className="h-3.5 w-3.5 fill-current" />
              <span>播放全部</span>
            </button>
          </div>
        </div>

        <section className="flex flex-col gap-2.5">
          <h2 className="font-display text-sm font-semibold md:text-base">相关专辑</h2>
          <div className="grid grid-cols-3 gap-2.5 sm:grid-cols-4 md:grid-cols-5 md:gap-4">
            {selectedArtist.albums.map((alb) => (
              <button
                key={alb.id}
                type="button"
                onClick={() => onSelectAlbum(alb)}
                className="celeste-jelly group flex flex-col text-left"
              >
                <img
                  src={alb.artworkUrl}
                  alt={alb.name}
                  className="aspect-square w-full object-cover shadow transition-transform group-hover:scale-[1.02]"
                  style={{ borderRadius: `${Math.max(8, profile.cornerRadius - 2)}px` }}
                />
                <div className="mt-1.5 truncate text-xs font-medium md:text-sm">{alb.name}</div>
                <div className="text-[11px] md:text-xs" style={{ color: 'var(--c-muted)' }}>
                  {alb.year || '未知年份'} · {alb.tracks.length} 首
                </div>
              </button>
            ))}
          </div>
        </section>

        <section className="flex flex-col gap-2.5">
          <h2 className="font-display text-sm font-semibold md:text-base">曲目列表</h2>
          {renderTrackList(selectedArtist.tracks)}
        </section>
      </div>
    );
  }

  // 3. Bucket Detail Screen
  if (selectedBucket) {
    return (
      <div className="celeste-drill-in mx-auto flex w-full max-w-[1440px] flex-col gap-4 px-3.5 pt-4 pb-40 md:gap-5 md:px-7 md:pt-5 md:pb-28">
        <button
          type="button"
          onClick={() => setSelectedBucket(null)}
          className="inline-flex h-10 w-fit items-center gap-2 text-sm font-medium"
          style={{ color: 'var(--c-accent)' }}
        >
          <ArrowLeft className="h-4 w-4" />
          <span>返回分类</span>
        </button>
        <div className="flex items-center justify-between gap-4">
          <div className="min-w-0">
            <h1 className="font-display truncate text-xl font-bold md:text-2xl">{selectedBucket.name}</h1>
            <p className="truncate text-xs" style={{ color: 'var(--c-muted)' }}>
              {selectedBucket.subtitle}
            </p>
          </div>
          <button
            type="button"
            onClick={() => selectedBucket.tracks[0] && onPlayTrack(selectedBucket.tracks[0], selectedBucket.tracks)}
            className="celeste-jelly inline-flex h-9 shrink-0 items-center gap-1.5 rounded-full px-4 text-xs font-semibold sm:h-10 sm:px-5 sm:text-sm"
            style={{ backgroundColor: 'var(--c-accent)', color: 'var(--c-accent-fg)' }}
          >
            <Play className="h-3.5 w-3.5 fill-current" />
            <span>播放全部</span>
          </button>
        </div>
        {renderTrackList(selectedBucket.tracks)}
      </div>
    );
  }

  // 4. Secondary Category Page
  if (activeCategory) {
    const categoryTitles: Record<LibraryCategory, string> = {
      albums: '专辑',
      albumArtists: '专辑艺术家',
      allArtists: '所有艺术家',
      tracks: '全部曲目',
      genres: '流派',
      playlists: '播放列表',
      files: '文件与目录',
      favorites: '我喜欢的',
      recentlyPlayed: '最近播放',
      mostPlayed: '最多播放',
      rated: '高分评分',
      unplayed: '从未播放',
      hiRes: 'Hi-Res 与音质分级',
      formats: '音频格式',
      sampleRates: '采样率维度',
      years: '发行年份',
      decades: '音乐年代',
      sources: '媒体来源',
    };

    const renderBucketGrid = (buckets: BucketGroup[]) => (
      <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-3 lg:grid-cols-4 md:gap-3">
        {buckets.map((b) => (
          <button
            key={b.id}
            type="button"
            onClick={() => setSelectedBucket(b)}
            className="celeste-card celeste-card-interactive celeste-jelly flex items-center gap-2.5 p-2.5 text-left md:gap-3.5 md:p-3.5"
          >
            {b.artworkUrl ? (
              <img
                src={b.artworkUrl}
                alt={b.name}
                className="h-10 w-10 shrink-0 rounded-lg object-cover md:h-12 md:w-12"
              />
            ) : (
              <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-white/5 md:h-12 md:w-12">
                <Folder className="h-5 w-5" style={{ color: 'var(--c-accent)' }} />
              </div>
            )}
            <div className="min-w-0 flex-1">
              <div className="truncate text-[13px] font-semibold md:text-sm">{b.name}</div>
              <div className="truncate text-[11px] md:text-xs" style={{ color: 'var(--c-muted)' }}>
                {b.tracks.length} 首 · {b.albums.length} 专辑
              </div>
            </div>
          </button>
        ))}
      </div>
    );

    return (
      <div className="celeste-drill-in mx-auto flex w-full max-w-[1440px] flex-col gap-4 px-3.5 pt-4 pb-40 md:gap-5 md:px-7 md:pt-5 md:pb-28">
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <button
              type="button"
              onClick={() => onSelectCategory(null)}
              className="celeste-card celeste-card-interactive celeste-jelly flex h-10 w-10 items-center justify-center"
              aria-label="返回媒体库中心"
            >
              <ArrowLeft className="h-4 w-4" />
            </button>
            <h1 className="font-display text-xl font-bold md:text-2xl">{categoryTitles[activeCategory]}</h1>
          </div>
          {activeCategory === 'files' && (
            <label
              className="celeste-jelly inline-flex h-9 cursor-pointer items-center gap-1.5 rounded-full px-3.5 text-xs font-semibold"
              style={{ backgroundColor: 'var(--c-accent)', color: 'var(--c-accent-fg)' }}
            >
              <Upload className="h-3.5 w-3.5" />
              <span>导入音频</span>
              <input
                type="file"
                accept="audio/*"
                multiple
                className="hidden"
                onChange={(e) => {
                  if (e.target.files && e.target.files.length > 0) {
                    onImportLocalFiles(e.target.files);
                  }
                }}
              />
            </label>
          )}
        </div>

        {activeCategory === 'albums' &&
          (() => {
            const pref = profile.sortByPage.albums ?? { field: 'name', ascending: true };
            const sorted = sortAlbums(albums, pref.field, pref.ascending);
            return (
              <>
                {renderSortBar('albums', `共 ${sorted.length} 张专辑`, ALBUM_SORTS)}
                <div className="grid grid-cols-3 gap-2.5 sm:grid-cols-4 md:grid-cols-5 md:gap-4 lg:grid-cols-6">
                  {sorted.map((album) => (
                    <button
                      key={album.id}
                      type="button"
                      onClick={() => onSelectAlbum(album)}
                      className="celeste-jelly group flex flex-col text-left"
                    >
                      <img
                        src={album.artworkUrl}
                        alt={album.name}
                        className="aspect-square w-full object-cover shadow-md transition-transform group-hover:scale-[1.02]"
                        style={{ borderRadius: `${Math.max(8, profile.cornerRadius - 2)}px` }}
                      />
                      <div className="mt-1.5 truncate text-xs font-medium md:mt-2 md:text-sm">{album.name}</div>
                      <div className="truncate text-[11px] md:text-xs" style={{ color: 'var(--c-muted)' }}>
                        {album.artist}
                      </div>
                    </button>
                  ))}
                </div>
              </>
            );
          })()}

        {(activeCategory === 'albumArtists' || activeCategory === 'allArtists') &&
          (() => {
            const key = activeCategory;
            const pref = profile.sortByPage[key] ?? { field: 'name', ascending: true };
            const list = sortArtists(
              activeCategory === 'albumArtists' ? albumArtists : allArtists,
              pref.field,
              pref.ascending
            );
            return (
              <>
                {renderSortBar(key, `共 ${list.length} 位艺术家`, ARTIST_SORTS)}
                <div className="grid grid-cols-3 gap-3 sm:grid-cols-4 md:grid-cols-5 md:gap-4 lg:grid-cols-6">
                  {list.map((artist) => (
                    <button
                      key={artist.id}
                      type="button"
                      onClick={() => onSelectArtist(artist)}
                      className="celeste-jelly group flex flex-col items-center gap-1.5 text-center md:gap-2"
                    >
                      <img
                        src={artist.artworkUrl}
                        alt={artist.name}
                        className="aspect-square w-full max-w-[136px] object-cover shadow-md transition-transform group-hover:scale-105"
                        style={{ borderRadius: avatarRadius }}
                      />
                      <div className="w-full truncate text-xs font-medium md:text-sm">{artist.name}</div>
                      <div className="text-[11px] md:text-xs" style={{ color: 'var(--c-muted)' }}>
                        {artist.albums.length} 专 · {artist.tracks.length} 首
                      </div>
                    </button>
                  ))}
                </div>
              </>
            );
          })()}

        {activeCategory === 'tracks' &&
          (() => {
            const pref = profile.sortByPage.tracks ?? { field: 'title', ascending: true };
            const sorted = sortTracks(tracks, pref.field, pref.ascending);
            return (
              <>
                {renderSortBar('tracks', `共 ${sorted.length} 首曲目`, TRACK_SORTS)}
                {renderTrackList(sorted)}
              </>
            );
          })()}

        {activeCategory === 'playlists' && (
          <div className="flex flex-col gap-3.5">
            <div className="flex gap-2">
              <input
                type="text"
                value={newPlaylistName}
                onChange={(e) => setNewPlaylistName(e.target.value)}
                placeholder="输入新歌单名称..."
                className="celeste-card h-10 flex-1 px-3.5 text-sm outline-none"
              />
              <button
                type="button"
                onClick={() => {
                  if (!newPlaylistName.trim()) return;
                  onCreatePlaylist(newPlaylistName.trim());
                  setNewPlaylistName('');
                }}
                className="celeste-jelly inline-flex h-10 items-center gap-1.5 rounded-full px-4 text-xs font-semibold sm:px-5 sm:text-sm"
                style={{ backgroundColor: 'var(--c-accent)', color: 'var(--c-accent-fg)' }}
              >
                <Plus className="h-4 w-4" />
                <span>新建</span>
              </button>
            </div>
            <div className="grid grid-cols-1 gap-2.5 md:grid-cols-2 md:gap-3">
              {playlists.map((pl) => {
                const plTracks = pl.trackIds
                  .map((id) => tracks.find((t) => t.id === id))
                  .filter((x): x is TrackItem => Boolean(x));
                return (
                  <div key={pl.id} className="celeste-card flex items-center justify-between gap-3 p-3.5 md:p-4">
                    <div className="min-w-0 flex-1">
                      <div className="truncate text-sm font-semibold md:text-base">{pl.name}</div>
                      <div className="truncate text-xs" style={{ color: 'var(--c-muted)' }}>
                        {pl.description || `${plTracks.length} 首曲目`}
                      </div>
                    </div>
                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => plTracks[0] && onPlayTrack(plTracks[0], plTracks)}
                        className="celeste-jelly flex h-9 w-9 items-center justify-center rounded-full"
                        style={{ backgroundColor: 'var(--c-accent)', color: 'var(--c-accent-fg)' }}
                      >
                        <Play className="ml-0.5 h-4 w-4 fill-current" />
                      </button>
                      <button
                        type="button"
                        onClick={() => onDeletePlaylist(pl.id)}
                        className="flex h-9 w-9 items-center justify-center rounded-full hover:bg-white/10"
                        style={{ color: 'var(--c-muted)' }}
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        )}

        {activeCategory === 'favorites' && renderTrackList(favoriteTracks)}
        {activeCategory === 'recentlyPlayed' && renderTrackList(recentTracks)}
        {activeCategory === 'mostPlayed' && renderTrackList(mostPlayedTracks)}
        {activeCategory === 'rated' && renderTrackList(ratedTracks)}
        {activeCategory === 'unplayed' && renderTrackList(unplayedTracks)}

        {activeCategory === 'genres' && renderBucketGrid(genreBuckets)}
        {activeCategory === 'files' && renderBucketGrid(folderBuckets)}
        {activeCategory === 'hiRes' && renderBucketGrid(hiResBuckets)}
        {activeCategory === 'formats' && renderBucketGrid(formatBuckets)}
        {activeCategory === 'sampleRates' && renderBucketGrid(sampleRateBuckets)}
        {activeCategory === 'years' && renderBucketGrid(yearBuckets)}
        {activeCategory === 'decades' && renderBucketGrid(decadeBuckets)}
        {activeCategory === 'sources' && renderBucketGrid(sourceBuckets)}
      </div>
    );
  }

  // 5. Media Library Hub: Portrait High-Density Compact Hub + Landscape Desktop Screenshot 2 3-Group Hub
  const hubGroups: {
    title: string;
    tiles: { cat: LibraryCategory; label: string; count: string; icon: React.ComponentType<{ className?: string }> }[];
  }[] = [
    {
      title: '核心曲库',
      tiles: [
        { cat: 'albums', label: '专辑', count: `${albums.length} 张`, icon: Disc3 },
        { cat: 'albumArtists', label: '专辑艺术家', count: `${albumArtists.length} 位`, icon: UserCheck },
        { cat: 'allArtists', label: '所有艺术家', count: `${allArtists.length} 位`, icon: Users },
        { cat: 'tracks', label: '曲目', count: `${tracks.length} 首`, icon: Music2 },
        { cat: 'genres', label: '流派', count: `${genreBuckets.length} 类`, icon: Sparkles },
        { cat: 'playlists', label: '播放列表', count: `${playlists.length} 个`, icon: ListMusic },
        { cat: 'files', label: '文件', count: `${folderBuckets.length} 个`, icon: Folder },
      ],
    },
    {
      title: '精选与习惯',
      tiles: [
        { cat: 'favorites', label: '我喜欢的', count: `${favoriteTracks.length} 首`, icon: Heart },
        { cat: 'recentlyPlayed', label: '最近播放', count: `${recentTracks.length} 首`, icon: History },
        { cat: 'mostPlayed', label: '最多播放', count: `${mostPlayedTracks.length} 首`, icon: TrendingUp },
        { cat: 'rated', label: '高分评分', count: `${ratedTracks.length} 首`, icon: Star },
        { cat: 'unplayed', label: '从未播放', count: `${unplayedTracks.length} 首`, icon: Ban },
      ],
    },
    {
      title: 'HiFi 与维度',
      tiles: [
        { cat: 'hiRes', label: '音质分级', count: `${hiResBuckets.length} 档`, icon: AudioWaveform },
        { cat: 'formats', label: '音频格式', count: `${formatBuckets.length} 种`, icon: FileAudio },
        { cat: 'sampleRates', label: '采样率', count: `${sampleRateBuckets.length} 档`, icon: Clock },
        { cat: 'years', label: '发行年份', count: `${yearBuckets.length} 个`, icon: Calendar },
        { cat: 'decades', label: '年代', count: `${decadeBuckets.length} 个`, icon: CalendarRange },
        { cat: 'sources', label: '媒体来源', count: `${sourceBuckets.length} 个`, icon: HardDrive },
      ],
    },
  ];

  const isCompactRow = profile.libraryTileStyle === 'compactRow';
  const portraitGridClass = isCompactRow
    ? 'grid-cols-2'
    : profile.libraryPortraitCols === 3
      ? 'grid-cols-3'
      : 'grid-cols-2';
  const landscapeGridClass =
    profile.libraryLandscapeCols === 4
      ? 'lg:grid-cols-4'
      : profile.libraryLandscapeCols === 5
        ? 'lg:grid-cols-5'
        : 'lg:grid-cols-6';

  return (
    <div className="flex w-full flex-col">
      {/* Mobile Portrait Compact Sticky Header */}
      <header className="celeste-topbar sticky top-0 z-20 flex h-[52px] items-center justify-between px-3.5 md:hidden">
        <div className="flex items-center gap-2">
          <ListMusic className="h-4.5 w-4.5" style={{ color: 'var(--c-accent)' }} />
          <h1 className="font-display text-lg font-bold">媒体库</h1>
        </div>
        <div className="flex items-center gap-1">
          {onQuickUpdateLibraryLayout && (
            <button
              type="button"
              onClick={() =>
                onQuickUpdateLibraryLayout({
                  libraryTileStyle: isCompactRow ? 'tile' : 'compactRow',
                })
              }
              aria-label="切换网格或紧凑横条"
              className="celeste-jelly flex h-10 w-10 items-center justify-center rounded-full hover:bg-white/10"
              style={{ color: 'var(--c-muted)' }}
              title={isCompactRow ? '切换为多列磁贴' : '切换为紧凑双列横条'}
            >
              {isCompactRow ? <LayoutGrid className="h-4 w-4" /> : <List className="h-4 w-4" />}
            </button>
          )}
          <button
            type="button"
            onClick={() => onOpenTagEditor()}
            aria-label="标签编辑"
            className="celeste-jelly flex h-10 w-10 items-center justify-center rounded-full hover:bg-white/10"
            style={{ color: 'var(--c-accent)' }}
          >
            <Tag className="h-4 w-4" />
          </button>
          <label
            className="celeste-jelly flex h-10 w-10 cursor-pointer items-center justify-center rounded-full hover:bg-white/10"
            style={{ color: 'var(--c-fg)' }}
            aria-label="导入音频"
          >
            <Upload className="h-4 w-4" />
            <input
              type="file"
              accept="audio/*"
              multiple
              className="hidden"
              onChange={(e) => {
                if (e.target.files && e.target.files.length > 0) {
                  onImportLocalFiles(e.target.files);
                }
              }}
            />
          </label>
        </div>
      </header>

      <div className="mx-auto flex w-full max-w-[1440px] flex-col gap-4 px-3 pt-3 pb-40 md:gap-7 md:px-7 md:pt-7 md:pb-28">
        {/* Desktop Header */}
        <div className="hidden flex-wrap items-center justify-between gap-4 md:flex">
          <div className="flex flex-col gap-2">
            <div className="flex items-center gap-2.5">
              <ListMusic className="h-5 w-5" style={{ color: 'var(--c-accent)' }} />
              <h1 className="font-display text-2xl font-bold">媒体库</h1>
            </div>
            <div className="flex items-center gap-4">
              <button
                type="button"
                onClick={() => onOpenTagEditor()}
                className="inline-flex items-center gap-1.5 text-sm font-medium transition-opacity hover:opacity-80"
                style={{ color: 'var(--c-accent)' }}
              >
                <Tag className="h-4 w-4" />
                <span>标签编辑</span>
              </button>
              <label
                className="inline-flex cursor-pointer items-center gap-1.5 text-sm font-medium transition-opacity hover:opacity-80"
                style={{ color: 'var(--c-muted)' }}
              >
                <Upload className="h-4 w-4" />
                <span>导入本地音频文件</span>
                <input
                  type="file"
                  accept="audio/*"
                  multiple
                  className="hidden"
                  onChange={(e) => {
                    if (e.target.files && e.target.files.length > 0) {
                      onImportLocalFiles(e.target.files);
                    }
                  }}
                />
              </label>
            </div>
          </div>
        </div>

        {/* 3 Collapsible Category Groups — Ultra-Compact on Portrait, Desktop 6-Col Cards on Landscape */}
        {hubGroups.map((group) => {
          const isCollapsed = Boolean(collapsedGroups[group.title]);
          return (
            <section key={group.title} className="flex flex-col gap-2 md:gap-3.5">
              <button
                type="button"
                onClick={() => toggleGroup(group.title)}
                className="flex items-center justify-between py-0.5 text-left md:pointer-events-none"
              >
                <h2 className="font-display text-xs font-semibold md:text-sm" style={{ color: 'var(--c-accent)' }}>
                  {group.title}
                </h2>
                <span className="flex items-center gap-1 text-[11px] md:hidden" style={{ color: 'var(--c-muted)' }}>
                  <span>{group.tiles.length} 项</span>
                  {isCollapsed ? <ChevronRight className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
                </span>
              </button>

              {!isCollapsed && (
                <>
                  {/* Portrait High-Density View (< md) */}
                  <div className={`grid ${portraitGridClass} gap-2 md:hidden`}>
                    {group.tiles.map((tile) => {
                      const Icon = tile.icon;
                      if (isCompactRow) {
                        return (
                          <button
                            key={tile.cat}
                            type="button"
                            onClick={() => onSelectCategory(tile.cat)}
                            className="celeste-card celeste-card-interactive celeste-jelly flex min-h-[48px] items-center gap-2.5 px-3 py-2 text-left"
                          >
                            <Icon className="h-4 w-4 shrink-0 text-[var(--c-accent)]" />
                            <div className="min-w-0 flex-1">
                              <div className="truncate text-[13px] font-semibold leading-tight" style={{ color: 'var(--c-fg)' }}>
                                {tile.label}
                              </div>
                              {profile.showItemCounts && (
                                <div className="font-mono-tabular text-[10px] leading-tight" style={{ color: 'var(--c-muted)' }}>
                                  {tile.count}
                                </div>
                              )}
                            </div>
                          </button>
                        );
                      }

                      return (
                        <button
                          key={tile.cat}
                          type="button"
                          onClick={() => onSelectCategory(tile.cat)}
                          className="celeste-card celeste-card-interactive celeste-jelly flex min-h-[76px] flex-col items-center justify-center gap-1 px-2 py-2.5 text-center"
                        >
                          <Icon className="h-5 w-5 text-[var(--c-accent)]" />
                          <span className="truncate text-xs font-semibold leading-tight" style={{ color: 'var(--c-fg)' }}>
                            {tile.label}
                          </span>
                          {profile.showItemCounts && (
                            <span className="font-mono-tabular text-[10px] leading-tight" style={{ color: 'var(--c-muted)' }}>
                              {tile.count}
                            </span>
                          )}
                        </button>
                      );
                    })}
                  </div>

                  {/* Landscape / Desktop View (>= md): Exact Desktop Screenshot 2 Cards */}
                  <div className={`hidden gap-3.5 md:grid md:grid-cols-3 ${landscapeGridClass}`}>
                    {group.tiles.map((tile) => {
                      const Icon = tile.icon;
                      return (
                        <button
                          key={tile.cat}
                          type="button"
                          onClick={() => onSelectCategory(tile.cat)}
                          className="celeste-card celeste-card-interactive celeste-jelly flex flex-col items-center justify-center gap-2 px-3 py-6 text-center"
                        >
                          <Icon className="h-6 w-6" />
                          <span className="text-sm font-semibold" style={{ color: 'var(--c-fg)' }}>
                            {tile.label}
                          </span>
                          {profile.showItemCounts && (
                            <span className="font-mono-tabular text-xs" style={{ color: 'var(--c-muted)' }}>
                              {tile.count}
                            </span>
                          )}
                        </button>
                      );
                    })}
                  </div>
                </>
              )}
            </section>
          );
        })}
      </div>
    </div>
  );
};
