import React from 'react';
import {
  AudioLines,
  Heart,
  ListMusic,
  MessageSquareQuote,
  Pause,
  Play,
  Repeat,
  Repeat1,
  Shuffle,
  SkipBack,
  SkipForward,
  Sliders,
  Volume2,
  VolumeX,
} from 'lucide-react';
import type { PlaybackOrderMode, TrackItem, UiProfile } from '../../types/celeste';
import { formatDuration, getQualityBadge, isHiResTrack } from '../../utils/libraryTaxonomy';
import { CelesteSeekBar } from './CelesteSeekBar';

interface FloatingPlayerBarProps {
  track: TrackItem;
  isPlaying: boolean;
  currentTime: number;
  volume: number;
  orderMode: PlaybackOrderMode;
  profile: UiProfile;
  accentColor: string;
  onTogglePlay: () => void;
  onPrev: () => void;
  onNext: () => void;
  onSeekRatio: (ratio: number) => void;
  onVolumeChange: (v: number) => void;
  onToggleFavorite: () => void;
  onCycleOrder: () => void;
  onOpenNowPlaying: (tab?: 'player' | 'lyrics') => void;
  onOpenQueue: () => void;
  onOpenDsp: () => void;
  onOpenSignalChain: () => void;
}

export const FloatingPlayerBar: React.FC<FloatingPlayerBarProps> = ({
  track,
  isPlaying,
  currentTime,
  volume,
  orderMode,
  profile,
  accentColor,
  onTogglePlay,
  onPrev,
  onNext,
  onSeekRatio,
  onVolumeChange,
  onToggleFavorite,
  onCycleOrder,
  onOpenNowPlaying,
  onOpenQueue,
  onOpenDsp,
  onOpenSignalChain,
}) => {
  const progress = track.duration > 0 ? currentTime / track.duration : 0;
  const hiRes = isHiResTrack(track);
  const playAccent = profile.colorSource === 'dynamicCover' ? track.dominantColor : accentColor;

  const isDoubleCapsule = profile.floatingDoubleCapsule;
  const mobileBottomOffset = isDoubleCapsule
    ? 'bottom-[74px] px-4'
    : profile.bottomNavCompact
      ? 'bottom-[60px] px-2.5'
      : 'bottom-[66px] px-2.5';

  return (
    <div
      className={`pointer-events-none fixed right-0 left-0 z-30 ${mobileBottomOffset} md:bottom-3 md:left-[72px] md:px-4`}
    >
      <div
        className="celeste-glass pointer-events-auto mx-auto max-w-[1440px] shadow-2xl shadow-black/35"
        style={{
          borderRadius: isDoubleCapsule
            ? '9999px'
            : `${Math.max(14, profile.cornerRadius + 4)}px`,
        }}
      >
        {/* Mobile compact bar (< md) */}
        <div
          className={`flex items-center gap-2.5 md:hidden ${
            isDoubleCapsule ? 'px-2.5 py-1.5' : 'px-3 py-2'
          }`}
        >
          <button
            type="button"
            onClick={() => onOpenNowPlaying('player')}
            className="celeste-jelly flex min-w-0 flex-1 items-center gap-2.5 text-left"
          >
            <img
              src={track.artworkUrl}
              alt={track.title}
              className={`shrink-0 object-cover shadow ${
                isDoubleCapsule ? 'h-9 w-9 rounded-full' : 'h-10 w-10 rounded-lg'
              }`}
            />
            <div className="min-w-0 flex-1">
              <div className="truncate text-[13px] font-semibold leading-tight" style={{ color: 'var(--c-bar-fg)' }}>
                {track.title}
              </div>
              <div className="truncate text-[11px] leading-tight" style={{ color: 'var(--c-muted)' }}>
                {track.artist} · {getQualityBadge(track)}
              </div>
            </div>
          </button>
          <button
            type="button"
            onClick={onToggleFavorite}
            aria-label="喜欢"
            className="celeste-jelly flex h-10 w-10 items-center justify-center rounded-full transition-colors hover:bg-white/10"
          >
            <Heart
              className="h-4 w-4"
              fill={track.isFavorite ? '#f43f5e' : 'none'}
              color={track.isFavorite ? '#f43f5e' : 'var(--c-muted)'}
            />
          </button>
          <button
            type="button"
            onClick={onTogglePlay}
            aria-label={isPlaying ? '暂停' : '播放'}
            className="celeste-jelly flex h-10 w-10 items-center justify-center rounded-full shadow-md"
            style={{ backgroundColor: playAccent, color: '#0b1018' }}
          >
            {isPlaying ? <Pause className="h-4.5 w-4.5 fill-current" /> : <Play className="ml-0.5 h-4.5 w-4.5 fill-current" />}
          </button>
          <button
            type="button"
            onClick={onNext}
            aria-label="下一首"
            className="celeste-jelly flex h-10 w-10 items-center justify-center rounded-full transition-colors hover:bg-white/10"
            style={{ color: 'var(--c-bar-fg)' }}
          >
            <SkipForward className="h-4.5 w-4.5" />
          </button>
        </div>
        {!isDoubleCapsule && (
          <div className="px-3 pb-1.5 md:hidden">
            <div className="h-0.5 w-full overflow-hidden rounded-full bg-white/10">
              <div
                className="h-full rounded-full transition-all duration-150"
                style={{ width: `${Math.min(100, progress * 100)}%`, backgroundColor: playAccent }}
              />
            </div>
          </div>
        )}

        {/* Desktop / Tablet full BiliPai waveform bar (>= md) */}
        <div className="hidden items-center gap-4 px-4 py-2.5 md:grid md:grid-cols-[minmax(190px,1.1fr)_minmax(340px,2fr)_minmax(230px,1.2fr)]">
          {/* Left: Cover + Title + Heart */}
          <div className="flex min-w-0 items-center gap-3">
            <button
              type="button"
              onClick={() => onOpenNowPlaying('player')}
              className="group relative shrink-0 overflow-hidden rounded-lg shadow-md"
              title="展开全屏正在播放"
            >
              <img
                src={track.artworkUrl}
                alt={track.title}
                className="h-12 w-12 object-cover transition-transform duration-200 group-hover:scale-105"
              />
            </button>
            <button
              type="button"
              onClick={() => onOpenNowPlaying('player')}
              className="min-w-0 flex-1 text-left"
            >
              <div className="truncate text-sm font-semibold" style={{ color: 'var(--c-bar-fg)' }}>
                {track.title}
              </div>
              <div className="truncate text-xs" style={{ color: 'var(--c-muted)' }}>
                {track.artist}
              </div>
            </button>
            <button
              type="button"
              onClick={onToggleFavorite}
              aria-label="喜欢此曲"
              className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full transition-colors hover:bg-white/10"
            >
              <Heart
                className="h-4 w-4"
                fill={track.isFavorite ? '#f43f5e' : 'none'}
                color={track.isFavorite ? '#f43f5e' : 'var(--c-muted)'}
              />
            </button>
          </div>

          {/* Center: Transport controls + Waveform SeekBar */}
          <div className="flex flex-col items-center gap-1">
            <div className="flex items-center gap-4">
              <button
                type="button"
                onClick={onCycleOrder}
                title={`播放顺序：${orderMode}`}
                className="flex h-8 w-8 items-center justify-center rounded-full transition-colors hover:bg-white/10"
                style={{ color: orderMode === 'shuffle' ? playAccent : 'var(--c-muted)' }}
              >
                <Shuffle className="h-4 w-4" />
              </button>
              <button
                type="button"
                onClick={onPrev}
                aria-label="上一首"
                className="flex h-8 w-8 items-center justify-center rounded-full transition-colors hover:bg-white/10"
                style={{ color: 'var(--c-bar-fg)' }}
              >
                <SkipBack className="h-4.5 w-4.5 fill-current" />
              </button>
              <button
                type="button"
                onClick={onTogglePlay}
                aria-label={isPlaying ? '暂停' : '播放'}
                className="flex h-10 w-10 items-center justify-center rounded-full shadow-lg transition-transform hover:scale-105 active:scale-95"
                style={{ backgroundColor: playAccent, color: '#091017' }}
              >
                {isPlaying ? <Pause className="h-5 w-5 fill-current" /> : <Play className="ml-0.5 h-5 w-5 fill-current" />}
              </button>
              <button
                type="button"
                onClick={onNext}
                aria-label="下一首"
                className="flex h-8 w-8 items-center justify-center rounded-full transition-colors hover:bg-white/10"
                style={{ color: 'var(--c-bar-fg)' }}
              >
                <SkipForward className="h-4.5 w-4.5 fill-current" />
              </button>
              <button
                type="button"
                onClick={onCycleOrder}
                title="切换循环模式"
                className="flex h-8 w-8 items-center justify-center rounded-full transition-colors hover:bg-white/10"
                style={{
                  color: orderMode === 'repeatOne' || orderMode === 'repeatAll' ? playAccent : 'var(--c-muted)',
                }}
              >
                {orderMode === 'repeatOne' ? <Repeat1 className="h-4 w-4" /> : <Repeat className="h-4 w-4" />}
              </button>
            </div>
            <div className="flex w-full items-center gap-2.5">
              <span className="font-mono-tabular w-10 text-right text-[11px]" style={{ color: 'var(--c-muted)' }}>
                {formatDuration(currentTime)}
              </span>
              <div className="flex-1">
                <CelesteSeekBar
                  progress={progress}
                  styleVariant={profile.seekBarStyle}
                  accentColor={playAccent}
                  trackSeed={track.id}
                  onSeekRatio={onSeekRatio}
                  compact
                />
              </div>
              <span className="font-mono-tabular w-10 text-[11px]" style={{ color: 'var(--c-muted)' }}>
                {formatDuration(track.duration)}
              </span>
            </div>
          </div>

          {/* Right: Quality trigger + Lyrics + DSP + Volume + Queue */}
          <div className="flex items-center justify-end gap-2">
            <button
              type="button"
              onClick={onOpenSignalChain}
              title="查看实时音频信号链路"
              className="hidden items-center gap-1.5 rounded-lg border px-2.5 py-1 text-[11px] font-medium whitespace-nowrap transition-colors hover:bg-white/10 lg:flex"
              style={{
                borderColor: hiRes ? 'rgba(245, 184, 70, 0.45)' : 'var(--c-border)',
                color: hiRes ? '#f5c768' : 'var(--c-bar-fg)',
                backgroundColor: 'rgba(255,255,255,0.04)',
              }}
            >
              <AudioLines className="h-3.5 w-3.5" />
              <span className="font-mono-tabular">{getQualityBadge(track)}</span>
            </button>
            <button
              type="button"
              onClick={() => onOpenNowPlaying('lyrics')}
              title="打开歌词视图"
              className="flex h-9 w-9 items-center justify-center rounded-full transition-colors hover:bg-white/10"
              style={{ color: 'var(--c-bar-fg)' }}
            >
              <MessageSquareQuote className="h-4 w-4" />
            </button>
            <button
              type="button"
              onClick={onOpenDsp}
              title="打开 FluidEQ / DSP 音效工作台"
              className="flex h-9 w-9 items-center justify-center rounded-full transition-colors hover:bg-white/10"
              style={{ color: 'var(--c-bar-fg)' }}
            >
              <Sliders className="h-4 w-4" />
            </button>
            <div className="hidden items-center gap-1.5 xl:flex">
              <button
                type="button"
                onClick={() => onVolumeChange(volume > 0 ? 0 : 0.8)}
                aria-label="静音切换"
                className="flex h-8 w-8 items-center justify-center rounded-full hover:bg-white/10"
                style={{ color: 'var(--c-bar-fg)' }}
              >
                {volume === 0 ? <VolumeX className="h-4 w-4" /> : <Volume2 className="h-4 w-4" />}
              </button>
              <input
                type="range"
                min={0}
                max={1}
                step={0.01}
                value={volume}
                onChange={(e) => onVolumeChange(parseFloat(e.target.value))}
                aria-label="音量"
                className="celeste-slider w-20"
              />
            </div>
            <button
              type="button"
              onClick={onOpenQueue}
              title="播放队列"
              className="flex h-9 w-9 items-center justify-center rounded-full transition-colors hover:bg-white/10"
              style={{ color: 'var(--c-bar-fg)' }}
            >
              <ListMusic className="h-4 w-4" />
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
