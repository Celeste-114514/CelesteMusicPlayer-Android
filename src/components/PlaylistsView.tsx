import React, { useState } from 'react';
import { ListPlus, Play, Plus, Trash2, Check } from 'lucide-react';
import type { Playlist, Track } from '../types/music';
import { formatTime } from '../utils/lrcParser';

interface PlaylistsViewProps {
  playlists: Playlist[];
  tracks: Track[];
  currentTrackId: string;
  isPlaying: boolean;
  onCreatePlaylist: (name: string) => void;
  onDeletePlaylist: (id: string) => void;
  onToggleTrackInPlaylist: (playlistId: string, trackId: string) => void;
  onSelectTrack: (trackId: string) => void;
}

export const PlaylistsView: React.FC<PlaylistsViewProps> = ({
  playlists,
  tracks,
  currentTrackId,
  isPlaying,
  onCreatePlaylist,
  onDeletePlaylist,
  onToggleTrackInPlaylist,
  onSelectTrack,
}) => {
  const [newName, setNewName] = useState('');
  const [selectedId, setSelectedId] = useState<string>(playlists[0]?.id ?? '');
  const [editingTracks, setEditingTracks] = useState(false);

  const activePlaylist = playlists.find((p) => p.id === selectedId) ?? playlists[0] ?? null;
  const playlistTracks = activePlaylist
    ? activePlaylist.trackIds
        .map((id) => tracks.find((t) => t.id === id))
        .filter((t): t is Track => Boolean(t))
    : [];

  const handleCreate = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = newName.trim();
    if (!trimmed) return;
    onCreatePlaylist(trimmed);
    setNewName('');
  };

  return (
    <section className="space-y-8">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h2 className="font-display text-2xl font-semibold tracking-tight text-slate-900 dark:text-slate-100">
            本地歌单
          </h2>
          <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
            自由组合本地与收藏曲目，离线持久保存在设备中。
          </p>
        </div>

        <form onSubmit={handleCreate} className="flex w-full max-w-sm items-center gap-2">
          <input
            type="text"
            value={newName}
            onChange={(e) => setNewName(e.target.value)}
            placeholder="输入新歌单名称"
            aria-label="新歌单名称"
            className="min-h-[44px] flex-1 rounded-xl border border-slate-200 bg-white px-4 text-sm text-slate-900 placeholder:text-slate-400 focus:border-sky-500 focus:outline-none dark:border-slate-800 dark:bg-[#121722] dark:text-slate-100"
          />
          <button
            type="submit"
            className="inline-flex min-h-[44px] items-center gap-1.5 whitespace-nowrap rounded-xl bg-sky-500 px-4 text-sm font-semibold text-slate-950 transition-colors hover:bg-sky-400"
          >
            <Plus className="h-4 w-4" aria-hidden="true" />
            <span>新建</span>
          </button>
        </form>
      </div>

      {/* Playlist Selector Strip */}
      {playlists.length > 0 ? (
        <div className="flex flex-wrap items-center gap-2">
          {playlists.map((pl) => {
            const isSelected = pl.id === activePlaylist?.id;
            return (
              <button
                key={pl.id}
                type="button"
                onClick={() => {
                  setSelectedId(pl.id);
                  setEditingTracks(false);
                }}
                className={`min-h-[44px] whitespace-nowrap rounded-xl px-4 text-sm font-medium transition-colors ${
                  isSelected
                    ? 'bg-slate-900 text-white dark:bg-sky-500 dark:text-slate-950'
                    : 'border border-slate-200 bg-white text-slate-700 hover:bg-slate-50 dark:border-slate-800 dark:bg-[#121722] dark:text-slate-300 dark:hover:bg-slate-800/70'
                }`}
              >
                {pl.name} ({pl.trackIds.length})
              </button>
            );
          })}
        </div>
      ) : (
        <div className="rounded-3xl border border-slate-200 bg-white p-10 text-center dark:border-slate-800 dark:bg-[#121722]">
          <ListPlus className="mx-auto h-8 w-8 text-slate-400" aria-hidden="true" />
          <p className="mt-3 text-sm text-slate-600 dark:text-slate-400">
            还没有自定义歌单，在上方输入名称即可创建。
          </p>
        </div>
      )}

      {/* Active Playlist Detail */}
      {activePlaylist && (
        <div className="rounded-3xl border border-slate-200 bg-white p-6 dark:border-slate-800/80 dark:bg-[#121722]">
          <div className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-200 pb-4 dark:border-slate-800">
            <div>
              <h3 className="font-display text-lg font-semibold text-slate-900 dark:text-slate-100">
                {activePlaylist.name}
              </h3>
              <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
                {playlistTracks.length} 首曲目
              </p>
            </div>

            <div className="flex items-center gap-2">
              {playlistTracks.length > 0 && (
                <button
                  type="button"
                  onClick={() => onSelectTrack(playlistTracks[0].id)}
                  className="inline-flex min-h-[44px] items-center gap-2 whitespace-nowrap rounded-xl bg-sky-500 px-4 text-sm font-semibold text-slate-950 transition-colors hover:bg-sky-400"
                >
                  <Play className="h-4 w-4 fill-current" aria-hidden="true" />
                  <span>播放全部</span>
                </button>
              )}

              <button
                type="button"
                onClick={() => setEditingTracks((v) => !v)}
                className="inline-flex min-h-[44px] items-center whitespace-nowrap rounded-xl border border-slate-200 px-4 text-sm font-medium text-slate-700 transition-colors hover:bg-slate-50 dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800"
              >
                {editingTracks ? '完成管理' : '管理曲目'}
              </button>

              <button
                type="button"
                onClick={() => onDeletePlaylist(activePlaylist.id)}
                aria-label={`删除歌单 ${activePlaylist.name}`}
                className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-slate-400 transition-colors hover:bg-rose-500/10 hover:text-rose-500"
              >
                <Trash2 className="h-4 w-4" />
              </button>
            </div>
          </div>

          {editingTracks ? (
            <div className="mt-4 divide-y divide-slate-100 dark:divide-slate-800/70">
              {tracks.map((track) => {
                const included = activePlaylist.trackIds.includes(track.id);
                return (
                  <button
                    key={track.id}
                    type="button"
                    onClick={() => onToggleTrackInPlaylist(activePlaylist.id, track.id)}
                    className="flex min-h-[56px] w-full items-center justify-between gap-4 py-3 text-left transition-colors hover:bg-slate-50 dark:hover:bg-slate-800/40"
                  >
                    <div className="min-w-0">
                      <p className="truncate text-sm font-medium text-slate-900 dark:text-slate-100">
                        {track.title}
                      </p>
                      <p className="truncate text-xs text-slate-500 dark:text-slate-400">
                        {track.artist} · {track.album}
                      </p>
                    </div>
                    <span
                      className={`flex h-6 w-6 shrink-0 items-center justify-center rounded-lg border ${
                        included
                          ? 'border-sky-500 bg-sky-500 text-slate-950'
                          : 'border-slate-300 dark:border-slate-700'
                      }`}
                    >
                      {included && <Check className="h-4 w-4" />}
                    </span>
                  </button>
                );
              })}
            </div>
          ) : playlistTracks.length > 0 ? (
            <div className="mt-2 divide-y divide-slate-100 dark:divide-slate-800/70">
              {playlistTracks.map((track) => {
                const active = track.id === currentTrackId;
                return (
                  <button
                    key={track.id}
                    type="button"
                    onClick={() => onSelectTrack(track.id)}
                    className="flex min-h-[60px] w-full items-center justify-between gap-4 py-3 text-left transition-colors hover:bg-slate-50 dark:hover:bg-slate-800/40"
                  >
                    <div className="min-w-0">
                      <p
                        className={`truncate text-sm font-medium ${
                          active
                            ? 'text-sky-600 dark:text-sky-400'
                            : 'text-slate-900 dark:text-slate-100'
                        }`}
                      >
                        {track.title}
                        {active && isPlaying ? ' · 播放中' : ''}
                      </p>
                      <p className="truncate text-xs text-slate-500 dark:text-slate-400">
                        {track.artist} · {track.album}
                      </p>
                    </div>
                    <span className="font-mono-tabular shrink-0 text-xs text-slate-500 dark:text-slate-400">
                      {formatTime(track.duration)}
                    </span>
                  </button>
                );
              })}
            </div>
          ) : (
            <p className="py-8 text-center text-sm text-slate-500 dark:text-slate-400">
              歌单暂无曲目，点击「管理曲目」添加歌曲。
            </p>
          )}
        </div>
      )}
    </section>
  );
};
