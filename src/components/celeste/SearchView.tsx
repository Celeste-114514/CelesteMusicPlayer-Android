import React, { useMemo, useState } from 'react';
import { Disc3, ListMusic, Music2, Play, Search, Users, X } from 'lucide-react';
import type { AlbumGroup, ArtistGroup, PlaylistItem, TrackItem, UiProfile } from '../../types/celeste';
import { formatDuration, getQualityBadge } from '../../utils/libraryTaxonomy';

interface SearchViewProps {
  tracks: TrackItem[];
  albums: AlbumGroup[];
  artists: ArtistGroup[];
  playlists: PlaylistItem[];
  profile: UiProfile;
  onPlayTrack: (track: TrackItem, queue: TrackItem[]) => void;
  onOpenAlbum: (album: AlbumGroup) => void;
  onOpenArtist: (artist: ArtistGroup) => void;
}

export const SearchView: React.FC<SearchViewProps> = ({
  tracks,
  albums,
  artists,
  playlists,
  profile,
  onPlayTrack,
  onOpenAlbum,
  onOpenArtist,
}) => {
  const [query, setQuery] = useState('');
  const q = query.trim().toLowerCase();

  const matchedTracks = useMemo(
    () =>
      !q
        ? tracks.slice(0, 6)
        : tracks.filter(
            (t) =>
              t.title.toLowerCase().includes(q) ||
              t.artist.toLowerCase().includes(q) ||
              t.album.toLowerCase().includes(q) ||
              t.genre.toLowerCase().includes(q) ||
              t.codec.toLowerCase().includes(q)
          ),
    [tracks, q]
  );

  const matchedAlbums = useMemo(
    () =>
      !q
        ? albums
        : albums.filter((a) => a.name.toLowerCase().includes(q) || a.artist.toLowerCase().includes(q)),
    [albums, q]
  );

  const matchedArtists = useMemo(
    () => (!q ? artists : artists.filter((a) => a.name.toLowerCase().includes(q))),
    [artists, q]
  );

  const matchedPlaylists = useMemo(
    () =>
      !q
        ? playlists
        : playlists.filter(
            (p) => p.name.toLowerCase().includes(q) || p.description.toLowerCase().includes(q)
          ),
    [playlists, q]
  );

  const quickChips = ['FLAC', 'DSD', 'ALAC', '菅野洋子', 'Periphery', '爵士'];

  return (
    <div className="mx-auto flex w-full max-w-[1440px] flex-col gap-6 px-4 pt-5 pb-36 md:px-7 md:pt-7 md:pb-28">
      <div className="flex flex-col gap-3">
        <h1 className="font-display text-2xl font-bold">全局搜索</h1>
        <div className="celeste-card flex h-12 items-center gap-3 px-4">
          <Search className="h-4.5 w-4.5 shrink-0" style={{ color: 'var(--c-muted)' }} />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="搜索曲目、专辑、艺术家、流派、音频格式（如 DSD / FLAC）..."
            className="h-full flex-1 bg-transparent text-sm outline-none"
            style={{ color: 'var(--c-fg)' }}
          />
          {query && (
            <button
              type="button"
              onClick={() => setQuery('')}
              className="flex h-7 w-7 items-center justify-center rounded-full hover:bg-white/10"
              aria-label="清除搜索"
            >
              <X className="h-4 w-4" />
            </button>
          )}
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <span className="text-xs" style={{ color: 'var(--c-muted)' }}>
            快速检索：
          </span>
          {quickChips.map((chip) => (
            <button
              key={chip}
              type="button"
              onClick={() => setQuery(chip)}
              className="rounded-lg border px-2.5 py-1 text-xs font-medium transition-colors hover:bg-white/10"
              style={{ borderColor: 'var(--c-border)', color: 'var(--c-fg)' }}
            >
              {chip}
            </button>
          ))}
        </div>
      </div>

      {/* Tracks Group */}
      <section className="flex flex-col gap-3">
        <div className="flex items-center gap-2 text-sm font-semibold" style={{ color: 'var(--c-accent)' }}>
          <Music2 className="h-4 w-4" />
          <span>曲目 ({matchedTracks.length})</span>
        </div>
        {matchedTracks.length === 0 ? (
          <p className="text-xs" style={{ color: 'var(--c-muted)' }}>
            未找到匹配曲目
          </p>
        ) : (
          <div className="celeste-card divide-y" style={{ borderColor: 'var(--c-border)' }}>
            {matchedTracks.map((t) => (
              <button
                key={t.id}
                type="button"
                onClick={() => onPlayTrack(t, matchedTracks)}
                className="flex w-full items-center gap-3.5 px-4 py-2.5 text-left transition-colors hover:bg-white/5"
              >
                <img src={t.artworkUrl} alt={t.title} className="h-10 w-10 shrink-0 rounded-md object-cover" />
                <div className="min-w-0 flex-1">
                  <div className="truncate text-sm font-medium">{t.title}</div>
                  <div className="truncate text-xs" style={{ color: 'var(--c-muted)' }}>
                    {t.artist} · {t.album} · {getQualityBadge(t)}
                  </div>
                </div>
                <span className="font-mono-tabular text-xs" style={{ color: 'var(--c-muted)' }}>
                  {formatDuration(t.duration)}
                </span>
              </button>
            ))}
          </div>
        )}
      </section>

      {/* Albums Group */}
      {matchedAlbums.length > 0 && (
        <section className="flex flex-col gap-3">
          <div className="flex items-center gap-2 text-sm font-semibold" style={{ color: 'var(--c-accent)' }}>
            <Disc3 className="h-4 w-4" />
            <span>专辑 ({matchedAlbums.length})</span>
          </div>
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-5 lg:grid-cols-6">
            {matchedAlbums.map((alb) => (
              <button
                key={alb.id}
                type="button"
                onClick={() => onOpenAlbum(alb)}
                className="group flex flex-col text-left"
              >
                <img
                  src={alb.artworkUrl}
                  alt={alb.name}
                  className="aspect-square w-full object-cover shadow transition-transform group-hover:scale-[1.02]"
                  style={{ borderRadius: `${profile.cornerRadius}px` }}
                />
                <div className="mt-2 truncate text-sm font-medium">{alb.name}</div>
                <div className="truncate text-xs" style={{ color: 'var(--c-muted)' }}>
                  {alb.artist}
                </div>
              </button>
            ))}
          </div>
        </section>
      )}

      {/* Artists & Playlists */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {matchedArtists.length > 0 && (
          <section className="flex flex-col gap-3">
            <div className="flex items-center gap-2 text-sm font-semibold" style={{ color: 'var(--c-accent)' }}>
              <Users className="h-4 w-4" />
              <span>艺术家 ({matchedArtists.length})</span>
            </div>
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
              {matchedArtists.map((ar) => (
                <button
                  key={ar.id}
                  type="button"
                  onClick={() => onOpenArtist(ar)}
                  className="celeste-card celeste-card-interactive flex items-center gap-3 p-3 text-left"
                >
                  <img src={ar.artworkUrl} alt={ar.name} className="h-10 w-10 shrink-0 rounded-full object-cover" />
                  <div className="min-w-0 flex-1">
                    <div className="truncate text-sm font-medium">{ar.name}</div>
                    <div className="text-xs" style={{ color: 'var(--c-muted)' }}>
                      {ar.tracks.length} 首
                    </div>
                  </div>
                </button>
              ))}
            </div>
          </section>
        )}

        {matchedPlaylists.length > 0 && (
          <section className="flex flex-col gap-3">
            <div className="flex items-center gap-2 text-sm font-semibold" style={{ color: 'var(--c-accent)' }}>
              <ListMusic className="h-4 w-4" />
              <span>播放列表 ({matchedPlaylists.length})</span>
            </div>
            <div className="flex flex-col gap-2.5">
              {matchedPlaylists.map((pl) => {
                const plTracks = pl.trackIds
                  .map((id) => tracks.find((t) => t.id === id))
                  .filter((x): x is TrackItem => Boolean(x));
                return (
                  <button
                    key={pl.id}
                    type="button"
                    onClick={() => plTracks[0] && onPlayTrack(plTracks[0], plTracks)}
                    className="celeste-card celeste-card-interactive flex items-center justify-between gap-3 p-3.5 text-left"
                  >
                    <div className="min-w-0 flex-1">
                      <div className="truncate text-sm font-semibold">{pl.name}</div>
                      <div className="truncate text-xs" style={{ color: 'var(--c-muted)' }}>
                        {pl.description}
                      </div>
                    </div>
                    <Play className="h-4 w-4 shrink-0" style={{ color: 'var(--c-accent)' }} />
                  </button>
                );
              })}
            </div>
          </section>
        )}
      </div>
    </div>
  );
};
