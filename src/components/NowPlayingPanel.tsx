import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ChevronDown,
  Heart,
  ListMusic,
  Moon,
  Pause,
  Play,
  Repeat,
  Repeat1,
  Shuffle,
  SkipBack,
  SkipForward,
  Volume2,
  VolumeX,
  Music2,
} from 'lucide-react';
import type { RepeatMode, Track } from '../types/music';
import { formatTime, getActiveLyricIndex, parseLrc } from '../utils/lrcParser';
import { SpectrumVisualizer } from './SpectrumVisualizer';

interface NowPlayingPanelProps {
  track: Track | null;
  isPlaying: boolean;
  currentTime: number;
  duration: number;
  volume: number;
  isMuted: boolean;
  playbackRate: number;
  shuffle: boolean;
  repeatMode: RepeatMode;
  sleepTimerMinutes: number | null;
  sleepSecondsLeft: number | null;
  audioError: string | null;
  analyserRef: React.RefObject<AnalyserNode | null>;
  isDark: boolean;
  isSheet?: boolean;
  onCloseSheet?: () => void;
  onTogglePlay: () => void;
  onSeek: (time: number) => void;
  onNext: () => void;
  onPrevious: () => void;
  onToggleShuffle: () => void;
  onCycleRepeat: () => void;
  onVolumeChange: (val: number) => void;
  onToggleMute: () => void;
  onCyclePlaybackRate: () => void;
  onConfigureSleepTimer: (minutes: number | null) => void;
  onToggleFavorite: (trackId: string) => void;
}

const SLEEP_OPTIONS: Array<{ label: string; value: number | null }> = [
  { label: '关闭', value: null },
  { label: '15 分钟', value: 15 },
  { label: '30 分钟', value: 30 },
  { label: '60 分钟', value: 60 },
];

export const NowPlayingPanel: React.FC<NowPlayingPanelProps> = ({
  track,
  isPlaying,
  currentTime,
  duration,
  volume,
  isMuted,
  playbackRate,
  shuffle,
  repeatMode,
  sleepTimerMinutes,
  sleepSecondsLeft,
  audioError,
  analyserRef,
  isDark,
  isSheet = false,
  onCloseSheet,
  onTogglePlay,
  onSeek,
  onNext,
  onPrevious,
  onToggleShuffle,
  onCycleRepeat,
  onVolumeChange,
  onToggleMute,
  onCyclePlaybackRate,
  onConfigureSleepTimer,
  onToggleFavorite,
}) => {
  const [showLyrics, setShowLyrics] = useState(false);
  const [showSleepMenu, setShowSleepMenu] = useState(false);
  const [imgFailed, setImgFailed] = useState(false);
  const activeLyricRef = useRef<HTMLButtonElement | null>(null);

  useEffect(() => {
    setImgFailed(false);
  }, [track?.id]);

  const lyrics = useMemo(() => parseLrc(track?.lrcText), [track?.lrcText]);
  const activeLyricIndex = useMemo(
    () => getActiveLyricIndex(lyrics, currentTime),
    [lyrics, currentTime]
  );

  useEffect(() => {
    if (showLyrics && activeLyricRef.current) {
      activeLyricRef.current.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }
  }, [activeLyricIndex, showLyrics]);

  const progressPct = duration > 0 ? Math.min(100, (currentTime / duration) * 100) : 0;

  if (!track) {
    return (
      <div className="flex h-full flex-col items-center justify-center p-8 text-center">
        <Music2 className="h-10 w-10 text-slate-400" aria-hidden="true" />
        <p className="mt-3 text-sm text-slate-500 dark:text-slate-400">从曲库选择一首歌曲开始播放</p>
      </div>
    );
  }

  return (
    <div className="flex h-full flex-col justify-between gap-5">
      {/* Header row for sheet or desktop deck */}
      <div className="flex items-center justify-between gap-3">
        {isSheet ? (
          <button
            type="button"
            onClick={onCloseSheet}
            aria-label="收起播放器"
            className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-slate-600 transition-colors hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800"
          >
            <ChevronDown className="h-6 w-6" />
          </button>
        ) : (
          <span className="text-xs font-medium text-slate-500 dark:text-slate-400">正在播放</span>
        )}

        <div className="flex items-center gap-1 rounded-xl bg-slate-100 p-1 dark:bg-slate-900">
          <button
            type="button"
            onClick={() => setShowLyrics(false)}
            className={`min-h-[36px] whitespace-nowrap rounded-lg px-3 text-xs font-medium transition-colors ${
              !showLyrics
                ? 'bg-white text-slate-900 shadow-xs dark:bg-slate-800 dark:text-slate-100'
                : 'text-slate-600 hover:text-slate-900 dark:text-slate-400 dark:hover:text-slate-200'
            }`}
          >
            封面
          </button>
          <button
            type="button"
            onClick={() => setShowLyrics(true)}
            className={`min-h-[36px] whitespace-nowrap rounded-lg px-3 text-xs font-medium transition-colors ${
              showLyrics
                ? 'bg-white text-slate-900 shadow-xs dark:bg-slate-800 dark:text-slate-100'
                : 'text-slate-600 hover:text-slate-900 dark:text-slate-400 dark:hover:text-slate-200'
            }`}
          >
            歌词
          </button>
        </div>

        <button
          type="button"
          onClick={() => onToggleFavorite(track.id)}
          aria-label={track.favorite ? '取消喜欢' : '添加到我喜欢'}
          className={`flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl transition-colors ${
            track.favorite
              ? 'text-sky-500 dark:text-sky-400'
              : 'text-slate-400 hover:bg-slate-100 hover:text-slate-700 dark:hover:bg-slate-800 dark:hover:text-slate-200'
          }`}
        >
          <Heart className={`h-5 w-5 ${track.favorite ? 'fill-current' : ''}`} />
        </button>
      </div>

      {/* Main Focal Surface: Cover Art OR Synced Lyrics */}
      <div className="relative mx-auto aspect-square w-full max-w-[320px] overflow-hidden rounded-3xl border border-slate-200 bg-slate-100 dark:border-slate-800/80 dark:bg-slate-900">
        {!showLyrics ? (
          <>
            {!imgFailed && track.coverUrl ? (
              <img
                src={track.coverUrl}
                alt={`${track.title} 专辑封面`}
                referrerPolicy="no-referrer"
                onError={() => setImgFailed(true)}
                className="h-full w-full object-cover"
              />
            ) : (
              <div className="flex h-full w-full flex-col items-center justify-center bg-gradient-to-br from-slate-800 via-slate-900 to-sky-950 p-6 text-center">
                <Music2 className="h-12 w-12 text-sky-400/80" aria-hidden="true" />
                <p className="mt-4 font-display text-base font-semibold text-slate-100">
                  {track.title}
                </p>
                <p className="mt-1 text-xs text-slate-400">{track.artist}</p>
              </div>
            )}
          </>
        ) : (
          <div className="flex h-full flex-col overflow-y-auto px-5 py-6">
            {lyrics.length > 0 ? (
              <div className="space-y-4">
                {lyrics.map((line, index) => {
                  const isActive = index === activeLyricIndex;
                  return (
                    <button
                      key={`${line.time}-${index}`}
                      ref={isActive ? activeLyricRef : null}
                      type="button"
                      onClick={() => onSeek(line.time)}
                      className={`block w-full text-left text-sm leading-relaxed transition-colors ${
                        isActive
                          ? 'font-semibold text-sky-600 dark:text-sky-400'
                          : 'text-slate-500 hover:text-slate-800 dark:text-slate-400 dark:hover:text-slate-200'
                      }`}
                    >
                      {line.text}
                    </button>
                  );
                })}
              </div>
            ) : (
              <div className="flex h-full flex-col items-center justify-center text-center">
                <ListMusic className="h-8 w-8 text-slate-400" aria-hidden="true" />
                <p className="mt-3 text-sm font-medium text-slate-700 dark:text-slate-300">
                  暂无同步歌词
                </p>
                <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">
                  在「导入」页选择同名 .lrc 文件即可自动匹配
                </p>
              </div>
            )}
          </div>
        )}
      </div>

      {/* Track Title + Clean Unboxed Metadata */}
      <div className="space-y-1 text-center">
        <h3 className="truncate font-display text-xl font-semibold tracking-tight text-slate-900 dark:text-slate-100">
          {track.title}
        </h3>
        <div className="flex items-center justify-center gap-2 text-xs text-slate-500 dark:text-slate-400">
          <span className="truncate">{track.artist}</span>
          <span aria-hidden="true">·</span>
          <span className="truncate">{track.album}</span>
          <span aria-hidden="true">·</span>
          <span className="font-mono-tabular shrink-0">{track.format}</span>
        </div>
      </div>

      {/* Live Spectrum Visualizer */}
      <div className="px-2">
        <SpectrumVisualizer analyserRef={analyserRef} isPlaying={isPlaying} isDark={isDark} />
      </div>

      {audioError && (
        <p role="alert" className="text-center text-xs text-rose-600 dark:text-rose-400">
          {audioError}
        </p>
      )}

      {/* Scrubbable Timeline */}
      <div className="space-y-1.5">
        <div className="relative flex min-h-[28px] items-center">
          <div className="pointer-events-none absolute inset-x-0 h-1 rounded-full bg-slate-200 dark:bg-slate-800" />
          <div
            className="pointer-events-none absolute left-0 h-1 rounded-full bg-sky-500"
            style={{ width: `${progressPct}%` }}
          />
          <input
            type="range"
            min={0}
            max={duration || 1}
            step={0.1}
            value={Math.min(currentTime, duration || 1)}
            aria-label="播放进度"
            onChange={(e) => onSeek(Number(e.target.value))}
            className="celeste-slider relative z-10 w-full"
          />
        </div>
        <div className="flex items-center justify-between font-mono-tabular text-xs text-slate-500 dark:text-slate-400">
          <span>{formatTime(currentTime)}</span>
          <span>{formatTime(duration)}</span>
        </div>
      </div>

      {/* Primary Transport Controls */}
      <div className="flex items-center justify-between gap-2">
        <button
          type="button"
          onClick={onToggleShuffle}
          aria-label="随机播放"
          aria-pressed={shuffle}
          className={`flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl transition-colors ${
            shuffle
              ? 'text-sky-600 dark:text-sky-400'
              : 'text-slate-500 hover:bg-slate-100 hover:text-slate-900 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-100'
          }`}
        >
          <Shuffle className="h-5 w-5" />
        </button>

        <button
          type="button"
          onClick={onPrevious}
          aria-label="上一首"
          className="flex min-h-[48px] min-w-[48px] items-center justify-center rounded-2xl text-slate-800 transition-colors hover:bg-slate-100 dark:text-slate-100 dark:hover:bg-slate-800"
        >
          <SkipBack className="h-6 w-6" />
        </button>

        <button
          type="button"
          onClick={onTogglePlay}
          aria-label={isPlaying ? '暂停' : '播放'}
          className="flex h-14 w-14 items-center justify-center rounded-full bg-sky-500 text-slate-950 shadow-sm transition-transform hover:bg-sky-400 active:scale-95 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-sky-400 focus-visible:ring-offset-2 focus-visible:ring-offset-white dark:focus-visible:ring-offset-[#121722]"
        >
          {isPlaying ? (
            <Pause className="h-6 w-6 fill-current" />
          ) : (
            <Play className="ml-0.5 h-6 w-6 fill-current" />
          )}
        </button>

        <button
          type="button"
          onClick={onNext}
          aria-label="下一首"
          className="flex min-h-[48px] min-w-[48px] items-center justify-center rounded-2xl text-slate-800 transition-colors hover:bg-slate-100 dark:text-slate-100 dark:hover:bg-slate-800"
        >
          <SkipForward className="h-6 w-6" />
        </button>

        <button
          type="button"
          onClick={onCycleRepeat}
          aria-label={
            repeatMode === 'one'
              ? '单曲循环'
              : repeatMode === 'all'
                ? '列表循环'
                : '顺序播放'
          }
          className={`flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl transition-colors ${
            repeatMode !== 'off'
              ? 'text-sky-600 dark:text-sky-400'
              : 'text-slate-500 hover:bg-slate-100 hover:text-slate-900 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-100'
          }`}
        >
          {repeatMode === 'one' ? (
            <Repeat1 className="h-5 w-5" />
          ) : (
            <Repeat className="h-5 w-5" />
          )}
        </button>
      </div>

      {/* Utility Row: Volume + Playback Rate + Sleep Timer */}
      <div className="flex items-center justify-between gap-3 border-t border-slate-200 pt-4 dark:border-slate-800">
        <div className="flex flex-1 items-center gap-2">
          <button
            type="button"
            onClick={onToggleMute}
            aria-label={isMuted ? '取消静音' : '静音'}
            className="flex min-h-[40px] min-w-[40px] items-center justify-center rounded-xl text-slate-600 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-slate-800"
          >
            {isMuted || volume === 0 ? (
              <VolumeX className="h-4 w-4" />
            ) : (
              <Volume2 className="h-4 w-4" />
            )}
          </button>
          <div className="relative flex flex-1 items-center">
            <div className="pointer-events-none absolute inset-x-0 h-1 rounded-full bg-slate-200 dark:bg-slate-800" />
            <div
              className="pointer-events-none absolute left-0 h-1 rounded-full bg-sky-500"
              style={{ width: `${(isMuted ? 0 : volume) * 100}%` }}
            />
            <input
              type="range"
              min={0}
              max={1}
              step={0.02}
              value={isMuted ? 0 : volume}
              aria-label="音量"
              onChange={(e) => onVolumeChange(Number(e.target.value))}
              className="celeste-slider relative z-10 w-full"
            />
          </div>
        </div>

        <button
          type="button"
          onClick={onCyclePlaybackRate}
          aria-label="切换倍速"
          className="min-h-[40px] whitespace-nowrap rounded-xl px-2.5 font-mono-tabular text-xs font-medium text-slate-600 transition-colors hover:bg-slate-100 hover:text-slate-900 dark:text-slate-300 dark:hover:bg-slate-800"
        >
          {playbackRate.toFixed(2).replace(/\.00$/, '.0')}×
        </button>

        <div className="relative">
          <button
            type="button"
            onClick={() => setShowSleepMenu((v) => !v)}
            aria-label="定时关闭"
            className={`inline-flex min-h-[40px] items-center gap-1.5 whitespace-nowrap rounded-xl px-2.5 text-xs font-medium transition-colors ${
              sleepSecondsLeft !== null
                ? 'text-sky-600 dark:text-sky-400'
                : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900 dark:text-slate-300 dark:hover:bg-slate-800'
            }`}
          >
            <Moon className="h-4 w-4" aria-hidden="true" />
            <span className="font-mono-tabular">
              {sleepSecondsLeft !== null ? formatTime(sleepSecondsLeft) : '定时'}
            </span>
          </button>

          {showSleepMenu && (
            <div className="absolute right-0 bottom-12 z-30 w-36 rounded-2xl border border-slate-200 bg-white p-1.5 shadow-lg dark:border-slate-800 dark:bg-[#161c29]">
              {SLEEP_OPTIONS.map((opt) => (
                <button
                  key={opt.label}
                  type="button"
                  onClick={() => {
                    onConfigureSleepTimer(opt.value);
                    setShowSleepMenu(false);
                  }}
                  className={`flex min-h-[40px] w-full items-center justify-between rounded-xl px-3 text-left text-xs font-medium transition-colors ${
                    sleepTimerMinutes === opt.value
                      ? 'bg-sky-500/15 text-sky-600 dark:text-sky-400'
                      : 'text-slate-700 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800'
                  }`}
                >
                  <span>{opt.label}</span>
                </button>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
