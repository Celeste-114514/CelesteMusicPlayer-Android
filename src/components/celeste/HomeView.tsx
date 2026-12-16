import React from 'react';
import {
  AudioWaveform,
  ChevronRight,
  Disc3,
  Folder,
  Heart,
  History,
  Library,
  ListMusic,
  Music2,
  Pause,
  Play,
  Search,
  Settings,
  Shuffle,
  Sliders,
  Users,
} from 'lucide-react';
import type {
  AlbumGroup,
  ArtistGroup,
  HomeSectionConfig,
  HomeShortcutId,
  LibraryCategory,
  TrackItem,
  UiProfile,
} from '../../types/celeste';
import { formatDuration, getAudioSpecLine, getQualityBadge } from '../../utils/libraryTaxonomy';

interface HomeViewProps {
  currentTrack: TrackItem;
  isPlaying: boolean;
  tracks: TrackItem[];
  albums: AlbumGroup[];
  artists: ArtistGroup[];
  folderCount: number;
  profile: UiProfile;
  onTogglePlay: () => void;
  onGenerateRandomQueue: () => void;
  onOpenCategory: (cat: LibraryCategory) => void;
  onOpenAlbum: (album: AlbumGroup) => void;
  onOpenArtist: (artist: ArtistGroup) => void;
  onPlayTrack: (track: TrackItem, queue: TrackItem[]) => void;
  onOpenNowPlaying: () => void;
  onOpenSearch: () => void;
  onOpenDsp: () => void;
  onOpenSettings: () => void;
  onOpenQueue: () => void;
}

export const HomeView: React.FC<HomeViewProps> = ({
  currentTrack,
  isPlaying,
  tracks,
  albums,
  artists,
  folderCount,
  profile,
  onTogglePlay,
  onGenerateRandomQueue,
  onOpenCategory,
  onOpenAlbum,
  onOpenArtist,
  onPlayTrack,
  onOpenNowPlaying,
  onOpenSearch,
  onOpenDsp,
  onOpenSettings,
  onOpenQueue,
}) => {
  const recentAlbums = [...albums].sort(
    (a, b) => (b.tracks[0]?.dateAdded ?? 0) - (a.tracks[0]?.dateAdded ?? 0)
  );
  const rediscoverAlbums = [...albums].reverse();
  const lastPlayedAlbums = [...albums].sort((a, b) => {
    const la = a.tracks.map((t) => t.lastPlayedUtc).sort().reverse()[0] ?? '';
    const lb = b.tracks.map((t) => t.lastPlayedUtc).sort().reverse()[0] ?? '';
    return lb.localeCompare(la);
  });
  const mostPlayedTracks = [...tracks].sort((a, b) => b.playCount - a.playCount).slice(0, 8);

  const avatarRadius =
    profile.artistAvatarShape === 'circle'
      ? '9999px'
      : profile.artistAvatarShape === 'squircle'
        ? '26%'
        : profile.artistAvatarShape === 'rounded'
          ? '14px'
          : '4px';

  const shortcutMeta: Record<
    HomeShortcutId,
    { label: string; icon: React.ComponentType<{ className?: string }>; action: () => void }
  > = {
    songmix: { label: '随机混音', icon: Shuffle, action: onGenerateRandomQueue },
    albummix: {
      label: '专辑漫游',
      icon: Disc3,
      action: () => {
        const pick = albums[Math.floor(Math.random() * albums.length)];
        if (pick) onOpenAlbum(pick);
      },
    },
    favorites: { label: '我喜欢的', icon: Heart, action: () => onOpenCategory('favorites') },
    recent: { label: '最近播放', icon: History, action: () => onOpenCategory('recentlyPlayed') },
    hiRes: { label: 'Hi-Res', icon: AudioWaveform, action: () => onOpenCategory('hiRes') },
    queue: { label: '播放队列', icon: ListMusic, action: onOpenQueue },
    dsp: { label: 'DSP 音效', icon: Sliders, action: onOpenDsp },
    search: { label: '全局搜索', icon: Search, action: onOpenSearch },
    library: { label: '媒体库', icon: Library, action: () => onOpenCategory('albums') },
    settings: { label: '外观设置', icon: Settings, action: onOpenSettings },
  };

  const renderAlbumSection = (section: HomeSectionConfig, list: AlbumGroup[]) => {
    if (section.layout === 'banner') {
      return (
        <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2 xl:grid-cols-3">
          {list.slice(0, 3).map((album) => (
            <button
              key={album.id}
              type="button"
              onClick={() => onOpenAlbum(album)}
              className="celeste-card celeste-card-interactive celeste-jelly group relative flex items-center gap-3 overflow-hidden p-2.5 text-left md:gap-4 md:p-3"
            >
              <img
                src={album.artworkUrl}
                alt={album.name}
                className="h-14 w-14 shrink-0 object-cover shadow-md transition-transform duration-200 group-hover:scale-105 md:h-20 md:w-20"
                style={{ borderRadius: `${Math.max(6, profile.cornerRadius - 2)}px` }}
              />
              <div className="min-w-0 flex-1">
                <div className="truncate text-sm font-semibold md:text-base" style={{ color: 'var(--c-fg)' }}>
                  {album.name}
                </div>
                <div className="mt-0.5 truncate text-xs" style={{ color: 'var(--c-muted)' }}>
                  {album.artist} {album.year > 0 ? `· ${album.year}` : ''}
                </div>
                <div className="font-mono-tabular mt-1 text-[11px]" style={{ color: 'var(--c-muted)' }}>
                  {album.tracks.length} 首 · {formatDuration(album.totalDuration)}
                </div>
              </div>
            </button>
          ))}
        </div>
      );
    }

    if (section.layout === 'strip') {
      return (
        <div className="grid grid-cols-2 gap-2 sm:grid-cols-2 lg:grid-cols-3 md:gap-2.5">
          {list.slice(0, 6).map((album) => (
            <button
              key={album.id}
              type="button"
              onClick={() => onOpenAlbum(album)}
              className="celeste-card celeste-card-interactive celeste-jelly flex items-center gap-2.5 p-2 text-left md:gap-3 md:p-2.5"
            >
              <img
                src={album.artworkUrl}
                alt={album.name}
                className="h-11 w-11 shrink-0 object-cover md:h-12 md:w-12"
                style={{ borderRadius: `${Math.max(6, profile.cornerRadius - 4)}px` }}
              />
              <div className="min-w-0 flex-1">
                <div className="truncate text-[13px] font-semibold md:text-sm">{album.name}</div>
                <div className="truncate text-[11px] md:text-xs" style={{ color: 'var(--c-muted)' }}>
                  {album.artist} · {album.tracks.length} 首
                </div>
              </div>
            </button>
          ))}
        </div>
      );
    }

    if (section.layout === 'compactDoubleRow') {
      return (
        <div className="no-scrollbar -mx-3 flex snap-x gap-2.5 overflow-x-auto px-3 pb-1 md:mx-0 md:grid md:grid-cols-2 md:overflow-visible md:px-0 lg:grid-cols-3">
          {Array.from({ length: Math.ceil(list.length / 2) }).map((_, colIdx) => {
            const pair = list.slice(colIdx * 2, colIdx * 2 + 2);
            return (
              <div
                key={colIdx}
                className="flex w-[78vw] max-w-[320px] shrink-0 snap-start flex-col gap-2 md:w-auto md:max-w-none"
              >
                {pair.map((album) => (
                  <button
                    key={album.id}
                    type="button"
                    onClick={() => onOpenAlbum(album)}
                    className="celeste-card celeste-card-interactive celeste-jelly flex items-center gap-2.5 p-2 text-left"
                  >
                    <img
                      src={album.artworkUrl}
                      alt={album.name}
                      className="h-11 w-11 shrink-0 object-cover"
                      style={{ borderRadius: `${Math.max(6, profile.cornerRadius - 4)}px` }}
                    />
                    <div className="min-w-0 flex-1">
                      <div className="truncate text-[13px] font-semibold" style={{ color: 'var(--c-fg)' }}>
                        {album.name}
                      </div>
                      <div className="truncate text-[11px]" style={{ color: 'var(--c-muted)' }}>
                        {album.artist} · {album.tracks.length} 首
                      </div>
                    </div>
                  </button>
                ))}
              </div>
            );
          })}
        </div>
      );
    }

    if (section.layout === 'list') {
      return (
        <div className="celeste-card divide-y" style={{ borderColor: 'var(--c-border)' }}>
          {list.slice(0, 5).map((album) => (
            <button
              key={album.id}
              type="button"
              onClick={() => onOpenAlbum(album)}
              className="flex w-full items-center gap-3 px-3 py-2 text-left transition-colors hover:bg-white/5 md:px-4 md:py-2.5"
            >
              <img
                src={album.artworkUrl}
                alt={album.name}
                className="h-10 w-10 shrink-0 rounded-md object-cover"
              />
              <div className="min-w-0 flex-1">
                <div className="truncate text-sm font-medium">{album.name}</div>
                <div className="truncate text-xs" style={{ color: 'var(--c-muted)' }}>
                  {album.artist}
                </div>
              </div>
              <span className="font-mono-tabular text-xs" style={{ color: 'var(--c-muted)' }}>
                {album.tracks.length} 首 · {formatDuration(album.totalDuration)}
              </span>
            </button>
          ))}
        </div>
      );
    }

    // Symfonium Portrait 3-Column Dense Album Wall (`grid3`) or Desktop 6-Column Wall (`bigCard`)
    const portraitCols = section.layout === 'bigCard' ? 'grid-cols-2' : 'grid-cols-3';
    return (
      <div className={`grid ${portraitCols} gap-2.5 sm:grid-cols-4 md:grid-cols-5 md:gap-4 lg:grid-cols-6`}>
        {list.map((album) => (
          <button
            key={album.id}
            type="button"
            onClick={() => onOpenAlbum(album)}
            className="celeste-jelly group flex flex-col text-left focus-visible:outline-none"
          >
            <div
              className="relative aspect-square w-full overflow-hidden shadow-md transition-transform duration-200 group-hover:scale-[1.02]"
              style={{
                borderRadius: `${Math.max(8, profile.cornerRadius - 2)}px`,
                backgroundColor: 'var(--c-surface)',
              }}
            >
              <img
                src={album.artworkUrl}
                alt={album.name}
                className="h-full w-full object-cover"
              />
              {section.id === 'continueAlbums' && (
                <div className="absolute bottom-1.5 left-1.5 flex h-8 w-8 items-center justify-center rounded-full bg-black/65 text-white backdrop-blur-md">
                  <Play className="ml-0.5 h-3.5 w-3.5 fill-current" />
                </div>
              )}
            </div>
            <div
              className="mt-1.5 truncate text-[12px] font-medium leading-tight md:mt-2 md:text-[13px]"
              style={{ color: 'var(--c-fg)' }}
            >
              {album.name}
            </div>
            <div className="truncate text-[11px] leading-tight md:text-xs" style={{ color: 'var(--c-muted)' }}>
              {album.artist}
            </div>
          </button>
        ))}
      </div>
    );
  };

  const renderMostPlayedTracks = (section: HomeSectionConfig) => {
    // Symfonium Style-4 Horizontal 2-Row Compact Track Carousel (Portrait High-Density Default)
    if (section.layout === 'compactDoubleRow') {
      const pairs: TrackItem[][] = [];
      for (let i = 0; i < mostPlayedTracks.length; i += 2) {
        pairs.push(mostPlayedTracks.slice(i, i + 2));
      }
      return (
        <div className="no-scrollbar -mx-3 flex snap-x gap-2.5 overflow-x-auto px-3 pb-1 md:mx-0 md:grid md:grid-cols-2 md:overflow-visible md:px-0">
          {pairs.map((pair, colIdx) => (
            <div
              key={colIdx}
              className="flex w-[82vw] max-w-[330px] shrink-0 snap-start flex-col gap-2 md:w-auto md:max-w-none"
            >
              {pair.map((t, rowOffset) => {
                const rank = colIdx * 2 + rowOffset + 1;
                return (
                  <button
                    key={t.id}
                    type="button"
                    onClick={() => onPlayTrack(t, mostPlayedTracks)}
                    className="celeste-card celeste-card-interactive celeste-jelly flex min-h-[54px] w-full items-center gap-2.5 px-2.5 py-2 text-left"
                  >
                    <span
                      className="font-mono-tabular w-4 shrink-0 text-center text-[11px] font-semibold"
                      style={{ color: 'var(--c-accent)' }}
                    >
                      {rank}
                    </span>
                    <img
                      src={t.artworkUrl}
                      alt={t.title}
                      className="h-10 w-10 shrink-0 object-cover"
                      style={{ borderRadius: `${Math.max(6, profile.cornerRadius - 5)}px` }}
                    />
                    <div className="min-w-0 flex-1">
                      <div className="truncate text-[13px] font-semibold leading-tight" style={{ color: 'var(--c-fg)' }}>
                        {t.title}
                      </div>
                      <div className="mt-0.5 truncate text-[11px] leading-tight" style={{ color: 'var(--c-muted)' }}>
                        {t.artist} · {getQualityBadge(t)}
                      </div>
                    </div>
                    <span className="font-mono-tabular shrink-0 text-[11px]" style={{ color: 'var(--c-muted)' }}>
                      {formatDuration(t.duration)}
                    </span>
                  </button>
                );
              })}
            </div>
          ))}
        </div>
      );
    }

    return (
      <div className="celeste-card divide-y" style={{ borderColor: 'var(--c-border)' }}>
        {mostPlayedTracks.slice(0, 6).map((t, idx) => (
          <button
            key={t.id}
            type="button"
            onClick={() => onPlayTrack(t, mostPlayedTracks)}
            className="flex min-h-[50px] w-full items-center gap-3 px-3 py-2 text-left transition-colors hover:bg-white/5 md:px-4 md:py-2.5"
          >
            <span className="font-mono-tabular w-5 text-xs" style={{ color: 'var(--c-muted)' }}>
              {String(idx + 1).padStart(2, '0')}
            </span>
            <img src={t.artworkUrl} alt={t.title} className="h-9 w-9 shrink-0 rounded-md object-cover md:h-10 md:w-10" />
            <div className="min-w-0 flex-1">
              <div className="truncate text-sm font-medium">{t.title}</div>
              <div className="truncate text-xs" style={{ color: 'var(--c-muted)' }}>
                {t.artist} · {t.album}
              </div>
            </div>
            <span className="font-mono-tabular hidden text-xs sm:inline" style={{ color: 'var(--c-muted)' }}>
              {t.playCount} 次播放
            </span>
            <span className="font-mono-tabular text-xs" style={{ color: 'var(--c-muted)' }}>
              {formatDuration(t.duration)}
            </span>
          </button>
        ))}
      </div>
    );
  };

  const statItems = [
    { label: '艺术家', count: artists.length, icon: Users, cat: 'allArtists' as LibraryCategory },
    { label: '专辑', count: albums.length, icon: Disc3, cat: 'albums' as LibraryCategory },
    { label: '曲目', count: tracks.length, icon: Music2, cat: 'tracks' as LibraryCategory },
    { label: '文件夹', count: folderCount, icon: Folder, cat: 'files' as LibraryCategory },
  ];

  return (
    <div className="flex w-full flex-col">
      {/* Mobile Compact Collapsing Sticky Top Bar (<= 52px, respects 15% mobile sticky budget) */}
      <header className="celeste-topbar sticky top-0 z-20 flex h-[52px] items-center justify-between px-3.5 md:hidden">
        <span className="font-display text-lg font-bold tracking-tight" style={{ color: 'var(--c-fg)' }}>
          Celeste
        </span>
        <div className="flex items-center gap-0.5">
          <button
            type="button"
            onClick={onOpenSearch}
            aria-label="搜索曲库"
            className="celeste-jelly flex h-11 w-11 items-center justify-center rounded-full hover:bg-white/10"
            style={{ color: 'var(--c-fg)' }}
          >
            <Search className="h-4.5 w-4.5" />
          </button>
          <button
            type="button"
            onClick={onGenerateRandomQueue}
            aria-label="随机混音"
            className="celeste-jelly flex h-11 w-11 items-center justify-center rounded-full hover:bg-white/10"
            style={{ color: 'var(--c-accent)' }}
          >
            <Shuffle className="h-4.5 w-4.5" />
          </button>
          <button
            type="button"
            onClick={onOpenSettings}
            aria-label="设置与外观"
            className="celeste-jelly flex h-11 w-11 items-center justify-center rounded-full hover:bg-white/10"
            style={{ color: 'var(--c-muted)' }}
          >
            <Settings className="h-4.5 w-4.5" />
          </button>
        </div>
      </header>

      <div className="mx-auto flex w-full max-w-[1440px] flex-col gap-4 px-3 pt-3 pb-40 md:gap-7 md:px-7 md:pt-7 md:pb-28">
        {/* MOBILE PORTRAIT: Ultra-Compact Continue Playing Strip (72px height instead of 280px stacked hero) */}
        <section className="celeste-card flex items-center gap-3 p-2.5 md:hidden">
          <button
            type="button"
            onClick={onOpenNowPlaying}
            className="celeste-jelly relative h-14 w-14 shrink-0 overflow-hidden shadow-md"
            style={{ borderRadius: `${Math.max(8, profile.cornerRadius - 2)}px` }}
            aria-label="打开正在播放"
          >
            <img src={currentTrack.artworkUrl} alt={currentTrack.title} className="h-full w-full object-cover" />
          </button>
          <button
            type="button"
            onClick={onOpenNowPlaying}
            className="min-w-0 flex-1 text-left"
          >
            <div className="font-display truncate text-sm font-bold leading-tight" style={{ color: 'var(--c-fg)' }}>
              {currentTrack.title}
            </div>
            <div className="mt-0.5 truncate text-xs leading-tight" style={{ color: 'var(--c-muted)' }}>
              {currentTrack.artist} · {currentTrack.album}
            </div>
            <div className="font-mono-tabular mt-1 truncate text-[10px]" style={{ color: 'var(--c-accent)' }}>
              {getAudioSpecLine(currentTrack)}
            </div>
          </button>
          <div className="flex shrink-0 items-center gap-1.5">
            <button
              type="button"
              onClick={onGenerateRandomQueue}
              aria-label="生成随机队列"
              className="celeste-jelly flex h-11 w-11 items-center justify-center rounded-full"
              style={{ backgroundColor: 'var(--c-tonal)', color: 'var(--c-tonal-fg)' }}
            >
              <Shuffle className="h-4 w-4" />
            </button>
            <button
              type="button"
              onClick={onTogglePlay}
              aria-label={isPlaying ? '暂停播放' : '继续播放'}
              className="celeste-jelly flex h-11 w-11 items-center justify-center rounded-full shadow-md"
              style={{ backgroundColor: 'var(--c-accent)', color: 'var(--c-accent-fg)' }}
            >
              {isPlaying ? <Pause className="h-4.5 w-4.5 fill-current" /> : <Play className="ml-0.5 h-4.5 w-4.5 fill-current" />}
            </button>
          </div>
        </section>

        {/* DESKTOP / LANDSCAPE: Full Desktop Screenshot 1 Hero Continue Playing Block */}
        <section className="hidden items-center gap-6 md:flex">
          <button
            type="button"
            onClick={onOpenNowPlaying}
            className="celeste-jelly group relative h-40 w-40 shrink-0 overflow-hidden shadow-xl transition-transform duration-200 hover:scale-[1.02]"
            style={{ borderRadius: `${Math.max(12, profile.cornerRadius + 2)}px` }}
            title="打开正在播放详情"
          >
            <img src={currentTrack.artworkUrl} alt={currentTrack.title} className="h-full w-full object-cover" />
          </button>

          <div className="flex min-w-0 flex-1 flex-col gap-2.5">
            <h1 className="font-display truncate text-3xl font-bold tracking-tight" style={{ color: 'var(--c-fg)' }}>
              {currentTrack.title}
            </h1>
            <p className="truncate text-base" style={{ color: 'var(--c-muted)' }}>
              {currentTrack.artist} · {currentTrack.album}
            </p>

            <div className="mt-1 flex flex-wrap items-center gap-3">
              <button
                type="button"
                onClick={onTogglePlay}
                className="celeste-jelly inline-flex h-10 items-center gap-2 rounded-full px-5 text-sm font-semibold whitespace-nowrap"
                style={{ backgroundColor: 'var(--c-accent)', color: 'var(--c-accent-fg)' }}
              >
                {isPlaying ? <Pause className="h-4 w-4 fill-current" /> : <Play className="h-4 w-4 fill-current" />}
                <span>{isPlaying ? '暂停播放' : '继续播放'}</span>
              </button>
              <button
                type="button"
                onClick={onGenerateRandomQueue}
                className="celeste-jelly inline-flex h-10 items-center gap-2 rounded-full px-5 text-sm font-medium whitespace-nowrap transition-colors hover:brightness-110"
                style={{ backgroundColor: 'var(--c-tonal)', color: 'var(--c-tonal-fg)' }}
              >
                <Shuffle className="h-4 w-4" />
                <span>生成随机队列</span>
              </button>
            </div>

            <div className="font-mono-tabular mt-1 text-xs" style={{ color: 'var(--c-muted)' }}>
              {getAudioSpecLine(currentTrack)}
            </div>
          </div>
        </section>

        {/* SINGLE-ROW 4-COLUMN COMPACT STATS ON PORTRAIT / 4-CARD STRIP ON DESKTOP */}
        <section className="grid grid-cols-4 gap-2 md:gap-3.5">
          {statItems.map((item) => {
            const Icon = item.icon;
            return (
              <button
                key={item.label}
                type="button"
                onClick={() => onOpenCategory(item.cat)}
                className="celeste-card celeste-card-interactive celeste-jelly flex flex-col items-center justify-center gap-0.5 px-1.5 py-2.5 text-center md:gap-1.5 md:py-5"
              >
                <Icon className="h-4 w-4 md:h-5 md:w-5" style={{ color: 'var(--c-accent)' }} />
                <span className="font-display tabular-nums text-base font-bold leading-tight md:text-2xl" style={{ color: 'var(--c-fg)' }}>
                  {item.count}
                </span>
                <span className="text-[11px] leading-tight md:text-xs" style={{ color: 'var(--c-muted)' }}>
                  {item.label}
                </span>
              </button>
            );
          })}
        </section>

        {/* SYMFONIUM HORIZONTAL SHORTCUT STRIP (High-utility thumb-friendly strip on portrait + desktop) */}
        {profile.homeShortcuts && profile.homeShortcuts.length > 0 && (
          <section className="no-scrollbar -mx-3 flex items-center gap-2 overflow-x-auto px-3 md:mx-0 md:flex-wrap md:overflow-visible md:px-0">
            {profile.homeShortcuts.map((scId) => {
              const meta = shortcutMeta[scId];
              if (!meta) return null;
              const Icon = meta.icon;
              return (
                <button
                  key={scId}
                  type="button"
                  onClick={meta.action}
                  className="celeste-card celeste-card-interactive celeste-jelly inline-flex h-10 shrink-0 items-center gap-2 px-3.5 text-xs font-medium whitespace-nowrap"
                  style={{ color: 'var(--c-fg)' }}
                >
                  <Icon className="h-3.5 w-3.5 shrink-0 text-[var(--c-accent)]" />
                  <span>{meta.label}</span>
                </button>
              );
            })}
          </section>
        )}

        {/* Layer-4 Configurable Symfonium Mixed Home Sections */}
        {profile.homeSections
          .filter((s) => s.enabled)
          .map((section) => (
            <section key={section.id} className="flex flex-col gap-2.5 md:gap-3.5">
              <div className="flex items-center justify-between">
                <h2 className="font-display text-[15px] font-semibold md:text-lg" style={{ color: 'var(--c-fg)' }}>
                  {section.title}
                </h2>
                <button
                  type="button"
                  onClick={() =>
                    onOpenCategory(
                      section.id === 'randomArtists'
                        ? 'allArtists'
                        : section.id === 'mostPlayedTracks'
                          ? 'mostPlayed'
                          : 'albums'
                    )
                  }
                  className="celeste-jelly flex h-9 w-9 items-center justify-center rounded-full transition-colors hover:bg-white/10"
                  style={{ color: 'var(--c-accent)' }}
                  aria-label={`查看更多${section.title}`}
                >
                  <ChevronRight className="h-4.5 w-4.5" />
                </button>
              </div>

              {section.id === 'recentAlbums' && renderAlbumSection(section, recentAlbums)}
              {section.id === 'rediscoverAlbums' && renderAlbumSection(section, rediscoverAlbums)}
              {section.id === 'lastPlayedAlbums' && renderAlbumSection(section, lastPlayedAlbums)}
              {section.id === 'randomAlbums' && renderAlbumSection(section, albums)}
              {section.id === 'continueAlbums' && renderAlbumSection(section, lastPlayedAlbums)}

              {section.id === 'randomArtists' && (
                <div className="no-scrollbar -mx-3 flex gap-3 overflow-x-auto px-3 pb-1 md:mx-0 md:grid md:grid-cols-6 md:gap-4 md:overflow-visible md:px-0">
                  {artists.map((artist) => (
                    <button
                      key={artist.id}
                      type="button"
                      onClick={() => onOpenArtist(artist)}
                      className="celeste-jelly group flex w-20 shrink-0 flex-col items-center gap-1.5 text-center md:w-auto"
                    >
                      <img
                        src={artist.artworkUrl}
                        alt={artist.name}
                        className="aspect-square w-full max-w-[116px] object-cover shadow-md transition-transform duration-200 group-hover:scale-105"
                        style={{ borderRadius: avatarRadius }}
                      />
                      <span className="w-full truncate text-[11px] font-medium md:text-xs" style={{ color: 'var(--c-fg)' }}>
                        {artist.name}
                      </span>
                    </button>
                  ))}
                </div>
              )}

              {section.id === 'mostPlayedTracks' && renderMostPlayedTracks(section)}
            </section>
          ))}
      </div>
    </div>
  );
};
