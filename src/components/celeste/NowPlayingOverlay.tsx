import React, { useMemo, useState } from 'react';
import {
  AudioLines,
  ChevronDown,
  Clock,
  Disc3,
  Gauge,
  Heart,
  ListMusic,
  MessageSquareQuote,
  Palette,
  Pause,
  Play,
  Repeat,
  Repeat1,
  Shuffle,
  SkipBack,
  SkipForward,
  Sliders,
  Sparkles,
  Star,
  Trash2,
  X,
} from 'lucide-react';
import type {
  NowPlayingStyle,
  PlaybackOrderMode,
  TrackItem,
  UiProfile,
} from '../../types/celeste';
import { formatDuration, getAudioSpecLine, getQualityBadge } from '../../utils/libraryTaxonomy';
import { CelesteSeekBar } from './CelesteSeekBar';

interface NowPlayingOverlayProps {
  open: boolean;
  initialTab: 'player' | 'lyrics' | 'queue';
  track: TrackItem;
  queue: TrackItem[];
  isPlaying: boolean;
  currentTime: number;
  orderMode: PlaybackOrderMode;
  playbackRate: number;
  abLoop: { a: number | null; b: number | null };
  sleepTimerLabel: string | null;
  profile: UiProfile;
  accentColor: string;
  onClose: () => void;
  onTogglePlay: () => void;
  onPrev: () => void;
  onNext: () => void;
  onSeekRatio: (ratio: number) => void;
  onSeekSeconds: (sec: number) => void;
  onToggleFavorite: () => void;
  onSetRating: (rating: number) => void;
  onCycleOrder: () => void;
  onPlaybackRateChange: (rate: number) => void;
  onSetAbPoint: (point: 'a' | 'b' | 'clear') => void;
  onSetSleepTimer: (minutes: number | null, stopAfterCurrent?: boolean) => void;
  onChangeStyle: (style: NowPlayingStyle) => void;
  onPlayQueueTrack: (track: TrackItem) => void;
  onRemoveQueueTrack: (trackId: string) => void;
  onOpenDsp: () => void;
}

const STYLE_LABELS: { id: NowPlayingStyle; label: string }[] = [
  { id: 'appleMusic', label: 'Apple Music' },
  { id: 'qobuz', label: 'Qobuz 磨砂' },
  { id: 'symphi', label: 'Symphi 双胶囊' },
  { id: 'samsungMusic', label: 'Samsung Music' },
  { id: 'stellarMaterial', label: 'Stellar M3' },
  { id: 'spotie', label: 'Spotie' },
  { id: 'tidal', label: 'TIDAL HiFi' },
];

function parseHexRgb(hex: string): [number, number, number] {
  const clean = hex.replace('#', '').trim();
  const full = clean.length === 3 ? clean.split('').map((c) => c + c).join('') : clean.slice(0, 6);
  const n = parseInt(full || '141416', 16);
  if (Number.isNaN(n)) return [20, 20, 22];
  return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
}

function mixHexColor(a: string, b: string, ratioB: number): string {
  const [r1, g1, b1] = parseHexRgb(a);
  const [r2, g2, b2] = parseHexRgb(b);
  const t = Math.max(0, Math.min(1, ratioB));
  const r = Math.round(r1 + (r2 - r1) * t);
  const g = Math.round(g1 + (g2 - g1) * t);
  const bl = Math.round(b1 + (b2 - b1) * t);
  return `#${((1 << 24) | (r << 16) | (g << 8) | bl).toString(16).slice(1)}`;
}

function isBrightHex(hex: string): boolean {
  const [r, g, b] = parseHexRgb(hex);
  return (0.299 * r + 0.587 * g + 0.114 * b) / 255 > 0.58;
}

export const NowPlayingOverlay: React.FC<NowPlayingOverlayProps> = ({
  open,
  initialTab,
  track,
  queue,
  isPlaying,
  currentTime,
  orderMode,
  playbackRate,
  abLoop,
  sleepTimerLabel,
  profile,
  accentColor,
  onClose,
  onTogglePlay,
  onPrev,
  onNext,
  onSeekRatio,
  onSeekSeconds,
  onToggleFavorite,
  onSetRating,
  onCycleOrder,
  onPlaybackRateChange,
  onSetAbPoint,
  onSetSleepTimer,
  onChangeStyle,
  onPlayQueueTrack,
  onRemoveQueueTrack,
  onOpenDsp,
}) => {
  const [activeTab, setActiveTab] = useState<'player' | 'lyrics' | 'queue'>(initialTab);
  const [showSleepMenu, setShowSleepMenu] = useState(false);

  React.useEffect(() => {
    if (open) {
      setActiveTab(initialTab);
      setShowSleepMenu(false);
    }
  }, [open, initialTab]);

  const activeLyricIndex = useMemo(() => {
    const list = track.lyrics ?? [];
    let idx = 0;
    for (let i = 0; i < list.length; i++) {
      if (currentTime >= list[i].timeSec) idx = i;
    }
    return idx;
  }, [track.lyrics, currentTime]);

  if (!open) return null;

  const style = profile.nowPlayingStyle;
  const progress = track.duration > 0 ? currentTime / track.duration : 0;
  const isHiRes = track.sampleRate >= 88200 || track.bits >= 24;
  const isLossless = ['FLAC', 'ALAC', 'WAV', 'DSD', 'APE'].includes(track.codec.toUpperCase());

  const isApple = style === 'appleMusic';
  const isQobuz = style === 'qobuz';
  const isSymphi = style === 'symphi';
  const isSamsung = style === 'samsungMusic';
  const isStellar = style === 'stellarMaterial';
  const isSpotie = style === 'spotie';
  const isTidal = style === 'tidal';

  const currentStyleMeta = STYLE_LABELS.find((s) => s.id === style) ?? STYLE_LABELS[0];
  const cycleStyle = () => {
    const idx = STYLE_LABELS.findIndex((s) => s.id === style);
    const next = STYLE_LABELS[(idx + 1) % STYLE_LABELS.length];
    onChangeStyle(next.id);
  };

  // Authentic per-style accent color from the 7 Symfonium JSON specs
  const playAccent = isSpotie
    ? '#1ED760'
    : isTidal
      ? '#FFFFFF'
      : isQobuz
        ? '#E6E9F0'
        : isSymphi
          ? '#268BD2'
          : isApple
            ? '#FA2E47'
            : isStellar
              ? track.dominantColor || '#FF5436'
              : isSamsung
                ? track.dominantColor || '#B9B9C8'
                : profile.colorSource === 'dynamicCover'
                  ? track.dominantColor
                  : accentColor;

  const accentFg = isBrightHex(playAccent) ? '#0B0B0D' : '#FFFFFF';

  // Authentic per-style backdrop (zero hardcoded deep-blue fallback)
  const baseCanvasHex = isTidal || isSamsung
    ? '#000000'
    : isQobuz
      ? '#121212'
      : isSpotie
        ? '#0F0F0F'
        : isSymphi
          ? profile.customSchemeDark?.background ?? '#002B36'
          : isApple
            ? '#0A0A0C'
            : isStellar
              ? mixHexColor('#110F0E', track.dominantColor || '#FF5436', 0.16)
              : profile.customSchemeDark?.background ?? '#121214';

  const bgStyle: React.CSSProperties = (() => {
    if (isTidal || profile.nowPlayingBg === 'pureBlack') {
      return { backgroundColor: '#000000' };
    }
    if (isSamsung) {
      return {
        background: `radial-gradient(circle at 50% 34%, ${track.dominantColor}42 0%, #09090B 52%, #000000 100%)`,
      };
    }
    if (isSpotie) {
      return {
        background: `linear-gradient(180deg, ${mixHexColor('#121212', track.dominantColor, 0.52)} 0%, #121212 46%, #0B0B0B 100%)`,
      };
    }
    if (isQobuz) {
      return {
        background: `linear-gradient(180deg, ${mixHexColor('#18181A', track.dominantColor, 0.22)} 0%, #121212 42%, #0D0D0F 100%)`,
      };
    }
    if (isStellar) {
      return {
        background: `linear-gradient(145deg, ${mixHexColor('#161312', track.dominantColor, 0.34)} 0%, ${mixHexColor('#100E0D', track.dominantColor, 0.14)} 56%, #0B0A09 100%)`,
      };
    }
    if (isSymphi) {
      return {
        background: `linear-gradient(165deg, ${mixHexColor(baseCanvasHex, '#073642', 0.55)} 0%, ${baseCanvasHex} 58%, #001B22 100%)`,
      };
    }
    if (profile.nowPlayingBg === 'topGradient') {
      return {
        background: `linear-gradient(180deg, ${track.dominantColor}3B 0%, ${baseCanvasHex} 52%, #09090B 100%)`,
      };
    }
    if (profile.nowPlayingBg === 'flatAccent') {
      return {
        background: `linear-gradient(135deg, ${mixHexColor(baseCanvasHex, track.dominantColor, 0.28)} 0%, ${baseCanvasHex} 100%)`,
      };
    }
    if (profile.nowPlayingBg === 'glow') {
      return {
        background: `radial-gradient(circle at 30% 30%, ${track.dominantColor}46 0%, ${baseCanvasHex} 56%, #050507 100%)`,
      };
    }
    return { backgroundColor: baseCanvasHex };
  })();

  const showBlurredCoverBackdrop =
    (isApple || isSymphi || profile.nowPlayingBg === 'coverBlur') && !isTidal && !isSamsung && !isSpotie;

  const reverseColumns = isSamsung;
  const centeredMeta = isQobuz || isSamsung;
  const symphiTextColor = isSymphi ? '#EEE8D5' : '#FFFFFF';
  const symphiMutedColor = isSymphi ? 'rgba(238, 232, 213, 0.68)' : 'rgba(255, 255, 255, 0.66)';

  const coverScaleRatio = isPlaying
    ? Math.min(1.06, Math.max(0.96, (profile.coverPlayingScale || (isApple ? 104 : 102)) / 100))
    : isApple
      ? 0.9
      : 0.95;

  const coverBorderRadius = profile.vinylDiscCover
    ? '9999px'
    : isTidal
      ? '5px'
      : isQobuz
        ? '6px'
        : isSpotie
          ? '10px'
          : isApple
            ? '14px'
            : isSymphi
              ? '20px'
              : isSamsung
                ? '22px'
                : isStellar
                  ? '28px'
                  : `${Math.max(12, profile.cornerRadius + 4)}px`;

  const effectiveSeekStyle: UiProfile['seekBarStyle'] =
    isQobuz || isSamsung
      ? 'basic'
      : isApple || isSpotie
        ? 'thickCapsule'
        : isSymphi
          ? 'wave'
          : isTidal || isStellar
            ? 'waveform'
            : profile.seekBarStyle;

  const seekAccent = isTidal || isQobuz || isApple ? '#FFFFFF' : playAccent;

  // Fluid, viewport-fitted artwork block — never causes vertical overflow on any screen height
  const renderArtwork = () => (
    <div className="flex h-full min-h-0 w-full flex-col items-center justify-center gap-2.5 overflow-hidden py-1">
      <div className="relative flex min-h-0 w-full flex-1 items-center justify-center">
        {/* Samsung centered ambient radial cover glow */}
        {isSamsung && (
          <div
            className="pointer-events-none absolute h-[75%] aspect-square max-h-[300px] rounded-full opacity-55 blur-[52px]"
            style={{ backgroundColor: track.dominantColor }}
          />
        )}
        {/* Symphi specular teal rim halo */}
        {isSymphi && (
          <div
            className="pointer-events-none absolute h-[72%] aspect-square max-h-[290px] rounded-[28px] opacity-35 blur-2xl"
            style={{ backgroundColor: '#268BD2' }}
          />
        )}
        <div
          className={`relative aspect-square overflow-hidden ${
            profile.vinylDiscCover ? 'border-8 border-zinc-900' : ''
          }`}
          style={{
            width: 'min(76vw, 36dvh, 340px)',
            maxWidth: '100%',
            maxHeight: '100%',
            borderRadius: coverBorderRadius,
            transform: `scale(${coverScaleRatio})`,
            transition: 'transform 420ms var(--c-ease)',
            border: isQobuz
              ? '1px solid rgba(255,255,255,0.16)'
              : isSymphi
                ? '1px solid rgba(238,232,213,0.22)'
                : isTidal
                  ? '1px solid rgba(255,255,255,0.12)'
                  : undefined,
            boxShadow: isApple
              ? isPlaying
                ? '0 24px 56px -12px rgba(0, 0, 0, 0.72)'
                : '0 12px 28px -8px rgba(0, 0, 0, 0.55)'
              : isSymphi
                ? '0 20px 44px -12px rgba(0, 12, 18, 0.75)'
                : '0 18px 42px -12px rgba(0, 0, 0, 0.65)',
          }}
        >
          <img
            src={track.artworkUrl}
            alt={track.title}
            className={`h-full w-full object-cover ${
              profile.vinylDiscCover && isPlaying ? 'animate-[spin_18s_linear_infinite]' : ''
            }`}
          />
          {profile.vinylDiscCover && (
            <div className="absolute inset-0 m-auto h-11 w-11 rounded-full border-4 border-zinc-700 bg-zinc-950" />
          )}
        </div>
      </div>

      {/* Compact quality badge + 5-star rating pinned tightly beneath artwork */}
      <div className="flex shrink-0 flex-col items-center gap-1 text-center">
        {isQobuz && (
          <div className="inline-flex items-center gap-1.5 rounded-md border border-amber-300/35 bg-amber-400/10 px-2 py-0.5 text-[10px] font-semibold tracking-wide text-amber-200">
            <span>{isHiRes ? 'Hi-Res AUDIO' : 'CD LOSSLESS'}</span>
            <span className="text-white/40">|</span>
            <span className="font-mono-tabular text-white/85">{getAudioSpecLine(track)}</span>
          </div>
        )}
        {isStellar && (
          <div
            className="inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[10px] font-semibold tracking-wider"
            style={{ backgroundColor: 'rgba(255,255,255,0.1)', color: playAccent }}
          >
            <Sparkles className="h-3 w-3" />
            <span>{isLossless ? '✦ LOSSLESS ✦' : getQualityBadge(track)}</span>
            <span className="text-white/60">· {track.bits}bit/{(track.sampleRate / 1000).toFixed(1)}kHz</span>
          </div>
        )}
        {!isQobuz && !isStellar && !isTidal && (
          <div className="font-mono-tabular text-[11px]" style={{ color: symphiMutedColor }}>
            {getAudioSpecLine(track)}
          </div>
        )}
        <div className="flex items-center gap-0.5">
          {[1, 2, 3, 4, 5].map((star) => (
            <button
              key={star}
              type="button"
              onClick={() => onSetRating(track.rating === star ? 0 : star)}
              className="celeste-jelly p-0.5"
              aria-label={`评分 ${star} 星`}
            >
              <Star
                className="h-3.5 w-3.5"
                fill={star <= track.rating ? (isSpotie ? '#1ED760' : '#f5b846') : 'none'}
                color={star <= track.rating ? (isSpotie ? '#1ED760' : '#f5b846') : 'rgba(255,255,255,0.32)'}
              />
            </button>
          ))}
        </div>
      </div>
    </div>
  );

  // Desktop artwork uses a larger responsive box since it has its own full-height column
  const renderDesktopArtwork = () => (
    <div className="flex h-full min-h-0 w-full flex-col items-center justify-center gap-4 overflow-hidden">
      <div className="relative flex items-center justify-center">
        {isSamsung && (
          <div
            className="pointer-events-none absolute -inset-10 rounded-full opacity-55 blur-[56px]"
            style={{ backgroundColor: track.dominantColor }}
          />
        )}
        {isSymphi && (
          <div
            className="pointer-events-none absolute -inset-4 rounded-[28px] opacity-35 blur-2xl"
            style={{ backgroundColor: '#268BD2' }}
          />
        )}
        <div
          className={`relative aspect-square overflow-hidden ${
            profile.vinylDiscCover ? 'border-8 border-zinc-900' : ''
          }`}
          style={{
            width: 'min(38vw, 50dvh, 380px)',
            borderRadius: coverBorderRadius,
            transform: `scale(${coverScaleRatio})`,
            transition: 'transform 420ms var(--c-ease)',
            border: isQobuz
              ? '1px solid rgba(255,255,255,0.16)'
              : isSymphi
                ? '1px solid rgba(238,232,213,0.22)'
                : isTidal
                  ? '1px solid rgba(255,255,255,0.12)'
                  : undefined,
            boxShadow: '0 22px 52px -12px rgba(0, 0, 0, 0.68)',
          }}
        >
          <img
            src={track.artworkUrl}
            alt={track.title}
            className={`h-full w-full object-cover ${
              profile.vinylDiscCover && isPlaying ? 'animate-[spin_18s_linear_infinite]' : ''
            }`}
          />
          {profile.vinylDiscCover && (
            <div className="absolute inset-0 m-auto h-12 w-12 rounded-full border-4 border-zinc-700 bg-zinc-950" />
          )}
        </div>
      </div>

      <div className="flex shrink-0 flex-col items-center gap-1.5 text-center">
        {isQobuz && (
          <div className="inline-flex items-center gap-2 rounded-md border border-amber-300/35 bg-amber-400/10 px-2.5 py-1 text-[11px] font-semibold tracking-wide text-amber-200">
            <span>{isHiRes ? 'Hi-Res AUDIO' : 'CD LOSSLESS'}</span>
            <span className="text-white/40">|</span>
            <span className="font-mono-tabular text-white/85">{getAudioSpecLine(track)}</span>
          </div>
        )}
        {isStellar && (
          <div
            className="inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-[11px] font-semibold tracking-wider"
            style={{ backgroundColor: 'rgba(255,255,255,0.1)', color: playAccent }}
          >
            <Sparkles className="h-3 w-3" />
            <span>{isLossless ? '✦ LOSSLESS ✦' : getQualityBadge(track)}</span>
            <span className="text-white/60">· {track.bits}bit/{(track.sampleRate / 1000).toFixed(1)}kHz</span>
          </div>
        )}
        {!isQobuz && !isStellar && !isTidal && (
          <div className="font-mono-tabular text-xs" style={{ color: symphiMutedColor }}>
            {getAudioSpecLine(track)}
          </div>
        )}
        <div className="flex items-center gap-1">
          {[1, 2, 3, 4, 5].map((star) => (
            <button
              key={star}
              type="button"
              onClick={() => onSetRating(track.rating === star ? 0 : star)}
              className="celeste-jelly p-1"
              aria-label={`评分 ${star} 星`}
            >
              <Star
                className="h-3.5 w-3.5"
                fill={star <= track.rating ? (isSpotie ? '#1ED760' : '#f5b846') : 'none'}
                color={star <= track.rating ? (isSpotie ? '#1ED760' : '#f5b846') : 'rgba(255,255,255,0.32)'}
              />
            </button>
          ))}
        </div>
      </div>
    </div>
  );

  // ONLY Lyrics (and Queue) is scrollable, filling its flex-1 viewport budget cleanly
  const renderLyrics = () => {
    const lines = track.lyrics ?? [];
    if (lines.length === 0) {
      return (
        <div className="flex h-full min-h-0 flex-col items-center justify-center gap-2 text-center text-white/60">
          <MessageSquareQuote className="h-8 w-8 opacity-50" />
          <p className="text-sm">当前曲目暂无同步 LRC 歌词</p>
          <p className="text-xs text-white/40">安卓端自动匹配同目录 .lrc / .romaji.lrc 与在线歌词源</p>
        </div>
      );
    }

    const centered = profile.lyricsAlign === 'center' || isQobuz || isSamsung;
    const effectiveFontSize = isQobuz
      ? Math.max(24, profile.lyricsFontSize)
      : isApple
        ? Math.max(23, profile.lyricsFontSize)
        : profile.lyricsFontSize;

    return (
      <div
        className={`flex h-full min-h-0 w-full flex-col gap-4 overflow-y-auto px-2 py-4 ${
          centered ? 'items-center text-center' : 'items-start text-left'
        }`}
      >
        {lines.map((line, i) => {
          const isActive = i === activeLyricIndex;
          const dist = Math.abs(i - activeLyricIndex);
          const inactiveOpacity = profile.lyricsFadeDistant
            ? Math.max(0.16, 0.52 - dist * 0.12)
            : 0.52;
          const inactiveScale = Math.max(0.64, Math.min(0.95, profile.lyricsInactiveScale || 0.84));
          const glowActive = profile.lyricsGlowActive || isTidal || isApple || isSymphi;

          return (
            <button
              key={`${line.timeSec}-${i}`}
              type="button"
              onClick={() => onSeekSeconds(line.timeSec)}
              className={`flex shrink-0 flex-col gap-1 transition-all duration-300 ${
                centered ? 'items-center origin-center' : 'items-start origin-left'
              }`}
              style={{
                opacity: isActive ? 1 : inactiveOpacity,
                transform: `scale(${isActive ? 1.03 : inactiveScale})`,
                transitionTimingFunction: 'var(--c-ease)',
              }}
            >
              <span
                className="font-display leading-snug"
                style={{
                  color: isActive && isSpotie ? '#1ED760' : symphiTextColor,
                  fontSize: `${effectiveFontSize}px`,
                  fontWeight: profile.lyricsFontWeight || (isApple || isQobuz ? 800 : 700),
                  textShadow:
                    isActive && glowActive
                      ? `0 0 22px ${isTidal ? '#38E1D699' : `${playAccent}99`}, 0 0 8px rgba(255,255,255,0.4)`
                      : undefined,
                }}
              >
                {line.text}
              </span>
              {profile.showTranslation && line.translation && (
                <span className="text-sm" style={{ color: symphiMutedColor }}>
                  {line.translation}
                </span>
              )}
              {profile.showRomaji && line.romaji && line.romaji !== line.text && (
                <span className="font-mono-tabular text-xs opacity-60" style={{ color: symphiTextColor }}>
                  {line.romaji}
                </span>
              )}
            </button>
          );
        })}
      </div>
    );
  };

  const renderQueue = () => (
    <div className="flex h-full min-h-0 w-full flex-col gap-1.5 overflow-y-auto pr-1">
      <div className="flex shrink-0 items-center justify-between pb-1 text-xs" style={{ color: symphiMutedColor }}>
        <span>播放队列 · 共 {queue.length} 首</span>
      </div>
      {queue.map((qItem, idx) => {
        const active = qItem.id === track.id;
        return (
          <div
            key={`${qItem.id}-${idx}`}
            className="flex shrink-0 items-center gap-3 rounded-xl px-3 py-2 transition-colors"
            style={{ backgroundColor: active ? 'rgba(255,255,255,0.12)' : 'rgba(255,255,255,0.03)' }}
          >
            <button
              type="button"
              onClick={() => onPlayQueueTrack(qItem)}
              className="flex min-w-0 flex-1 items-center gap-3 text-left"
            >
              <img src={qItem.artworkUrl} alt={qItem.title} className="h-9 w-9 shrink-0 rounded-md object-cover" />
              <div className="min-w-0 flex-1">
                <div
                  className="truncate text-sm font-medium"
                  style={{ color: active ? (isTidal ? '#38E1D6' : playAccent) : symphiTextColor }}
                >
                  {qItem.title}
                </div>
                <div className="truncate text-xs" style={{ color: symphiMutedColor }}>
                  {qItem.artist} · {getQualityBadge(qItem)}
                </div>
              </div>
            </button>
            <button
              type="button"
              onClick={() => onRemoveQueueTrack(qItem.id)}
              className="flex h-8 w-8 items-center justify-center rounded-full text-white/50 hover:bg-white/10 hover:text-white"
              aria-label="移出队列"
            >
              <Trash2 className="h-4 w-4" />
            </button>
          </div>
        );
      })}
    </div>
  );

  const renderMetaHeader = () => (
    <div
      className={`flex shrink-0 items-start gap-3 ${
        centeredMeta ? 'flex-col items-center text-center' : 'justify-between text-left'
      }`}
    >
      <div className={`min-w-0 ${centeredMeta ? 'w-full' : 'flex-1'}`}>
        <h2
          className="font-display truncate text-xl font-bold sm:text-2xl"
          style={{
            color: isSpotie ? '#FFFFFF' : symphiTextColor,
            letterSpacing: isTidal || isQobuz ? '-0.02em' : undefined,
          }}
        >
          {track.title}
        </h2>
        <p className="mt-0.5 truncate text-xs font-medium sm:text-sm" style={{ color: isSpotie ? '#B3B3B3' : symphiMutedColor }}>
          {track.artist}
          {!isSpotie && ` · ${track.album}`}
        </p>

        {isTidal && (
          <div className="mt-1.5 flex items-center gap-2">
            <span className="inline-flex items-center rounded border border-amber-400/70 bg-amber-400/12 px-1.5 py-0.5 text-[10px] font-extrabold tracking-widest text-amber-300">
              {isHiRes ? 'MAX' : 'HIGH'}
            </span>
            <span className="font-mono-tabular truncate text-[11px] text-white/60">
              {track.codec} · {track.bits}-BIT {(track.sampleRate / 1000).toFixed(1)} kHz
            </span>
          </div>
        )}
      </div>

      {!isSamsung && (
        <button
          type="button"
          onClick={onToggleFavorite}
          className={`celeste-jelly flex h-10 w-10 shrink-0 items-center justify-center rounded-full transition-colors ${
            isApple
              ? 'bg-white/14 hover:bg-white/22'
              : isSymphi
                ? 'border border-white/15 bg-white/10 backdrop-blur-md hover:bg-white/20'
                : 'bg-white/8 hover:bg-white/16'
          }`}
          aria-label={track.isFavorite ? '取消收藏' : '收藏'}
        >
          <Heart
            className="h-5 w-5"
            fill={
              track.isFavorite
                ? isSpotie
                  ? '#1ED760'
                  : isApple
                    ? '#FA2E47'
                    : '#f43f5e'
                : 'none'
            }
            color={
              track.isFavorite
                ? isSpotie
                  ? '#1ED760'
                  : isApple
                    ? '#FA2E47'
                    : '#f43f5e'
                : symphiTextColor
            }
          />
        </button>
      )}
    </div>
  );

  const renderSamsungActionStrip = () => (
    <div className="flex shrink-0 items-center justify-around rounded-2xl border border-white/8 bg-white/[0.04] px-2 py-1.5">
      <button
        type="button"
        onClick={onToggleFavorite}
        className="celeste-jelly flex items-center gap-1.5 px-2.5 py-1 text-xs"
        style={{ color: track.isFavorite ? '#f43f5e' : 'rgba(255,255,255,0.78)' }}
      >
        <Heart className="h-4 w-4" fill={track.isFavorite ? '#f43f5e' : 'none'} />
        <span>喜欢</span>
      </button>
      <button
        type="button"
        onClick={() => setActiveTab(activeTab === 'lyrics' ? 'player' : 'lyrics')}
        className="celeste-jelly flex items-center gap-1.5 px-2.5 py-1 text-xs"
        style={{ color: activeTab === 'lyrics' ? playAccent : 'rgba(255,255,255,0.78)' }}
      >
        <MessageSquareQuote className="h-4 w-4" />
        <span>歌词</span>
      </button>
      <button
        type="button"
        onClick={() => {
          onClose();
          onOpenDsp();
        }}
        className="celeste-jelly flex items-center gap-1.5 px-2.5 py-1 text-xs text-white/78"
      >
        <Sliders className="h-4 w-4" />
        <span>DSP</span>
      </button>
      <button
        type="button"
        onClick={() => setActiveTab(activeTab === 'queue' ? 'player' : 'queue')}
        className="celeste-jelly flex items-center gap-1.5 px-2.5 py-1 text-xs"
        style={{ color: activeTab === 'queue' ? playAccent : 'rgba(255,255,255,0.78)' }}
      >
        <ListMusic className="h-4 w-4" />
        <span>队列</span>
      </button>
    </div>
  );

  const renderSeekBarBlock = () => (
    <div className="flex shrink-0 flex-col gap-1">
      <CelesteSeekBar
        progress={progress}
        styleVariant={effectiveSeekStyle}
        accentColor={seekAccent}
        trackSeed={track.id}
        onSeekRatio={onSeekRatio}
        abLoop={{ a: abLoop.a, b: abLoop.b, duration: track.duration }}
      />
      <div className="font-mono-tabular flex items-center justify-between text-[11px]" style={{ color: symphiMutedColor }}>
        <span>{formatDuration(currentTime)}</span>
        {isApple && (
          <span className="rounded bg-white/10 px-1.5 py-0.5 text-[10px] font-semibold tracking-wider text-white/80">
            {isHiRes ? 'Hi-Res 无损' : isLossless ? '无损' : track.codec}
          </span>
        )}
        <span>{formatDuration(track.duration)}</span>
      </div>
    </div>
  );

  const renderTransport = () => {
    const shuffleColor =
      orderMode === 'shuffle'
        ? isSpotie
          ? '#1ED760'
          : isTidal
            ? '#38E1D6'
            : playAccent
        : symphiMutedColor;
    const repeatColor =
      orderMode === 'repeatOne' || orderMode === 'repeatAll'
        ? isSpotie
          ? '#1ED760'
          : isTidal
            ? '#38E1D6'
            : playAccent
        : symphiMutedColor;

    if (isStellar) {
      return (
        <div className="flex shrink-0 items-center justify-between gap-2">
          <button
            type="button"
            onClick={onCycleOrder}
            className="celeste-jelly flex h-10 w-10 items-center justify-center rounded-2xl bg-white/[0.07] hover:bg-white/15"
            style={{ color: shuffleColor }}
            aria-label="随机播放"
          >
            <Shuffle className="h-4 w-4" />
          </button>
          <button
            type="button"
            onClick={onPrev}
            className="celeste-jelly flex h-12 flex-1 max-w-[70px] items-center justify-center rounded-[18px] bg-white/[0.12] hover:bg-white/20"
            aria-label="上一首"
          >
            <SkipBack className="h-5 w-5 fill-current" />
          </button>
          <button
            type="button"
            onClick={onTogglePlay}
            className="celeste-jelly flex h-14 flex-1 max-w-[96px] items-center justify-center rounded-[22px] shadow-xl"
            style={{ backgroundColor: playAccent, color: accentFg }}
            aria-label={isPlaying ? '暂停' : '播放'}
          >
            {isPlaying ? <Pause className="h-6 w-6 fill-current" /> : <Play className="ml-0.5 h-6 w-6 fill-current" />}
          </button>
          <button
            type="button"
            onClick={onNext}
            className="celeste-jelly flex h-12 flex-1 max-w-[70px] items-center justify-center rounded-[18px] bg-white/[0.12] hover:bg-white/20"
            aria-label="下一首"
          >
            <SkipForward className="h-5 w-5 fill-current" />
          </button>
          <button
            type="button"
            onClick={onCycleOrder}
            className="celeste-jelly flex h-10 w-10 items-center justify-center rounded-2xl bg-white/[0.07] hover:bg-white/15"
            style={{ color: repeatColor }}
            aria-label="循环模式"
          >
            {orderMode === 'repeatOne' ? <Repeat1 className="h-4 w-4" /> : <Repeat className="h-4 w-4" />}
          </button>
        </div>
      );
    }

    if (isApple) {
      return (
        <div className="flex shrink-0 items-center justify-between gap-2 px-1">
          <button
            type="button"
            onClick={onCycleOrder}
            className="celeste-jelly flex h-10 w-10 items-center justify-center rounded-full hover:bg-white/10"
            style={{ color: shuffleColor }}
            aria-label="随机播放"
          >
            <Shuffle className="h-5 w-5" />
          </button>
          <button
            type="button"
            onClick={onPrev}
            className="celeste-jelly flex h-11 w-11 items-center justify-center rounded-full hover:bg-white/10"
            aria-label="上一首"
          >
            <SkipBack className="h-7 w-7 fill-current text-white" />
          </button>
          <button
            type="button"
            onClick={onTogglePlay}
            className="celeste-jelly flex h-14 w-14 items-center justify-center rounded-full text-white hover:bg-white/10"
            aria-label={isPlaying ? '暂停' : '播放'}
          >
            {isPlaying ? <Pause className="h-10 w-10 fill-current" /> : <Play className="ml-1 h-10 w-10 fill-current" />}
          </button>
          <button
            type="button"
            onClick={onNext}
            className="celeste-jelly flex h-11 w-11 items-center justify-center rounded-full hover:bg-white/10"
            aria-label="下一首"
          >
            <SkipForward className="h-7 w-7 fill-current text-white" />
          </button>
          <button
            type="button"
            onClick={onCycleOrder}
            className="celeste-jelly flex h-10 w-10 items-center justify-center rounded-full hover:bg-white/10"
            style={{ color: repeatColor }}
            aria-label="循环模式"
          >
            {orderMode === 'repeatOne' ? <Repeat1 className="h-5 w-5" /> : <Repeat className="h-5 w-5" />}
          </button>
        </div>
      );
    }

    const playBg = isSpotie || isTidal || isQobuz || isSamsung ? '#FFFFFF' : playAccent;
    const playFg = isBrightHex(playBg) ? '#09090B' : '#FFFFFF';

    return (
      <div className="flex shrink-0 items-center justify-between gap-2">
        <button
          type="button"
          onClick={onCycleOrder}
          className="celeste-jelly flex h-10 w-10 items-center justify-center rounded-full hover:bg-white/10"
          style={{ color: shuffleColor }}
          aria-label="随机播放"
        >
          <Shuffle className="h-5 w-5" />
        </button>
        <button
          type="button"
          onClick={onPrev}
          className="celeste-jelly flex h-11 w-11 items-center justify-center rounded-full hover:bg-white/10"
          style={{ color: symphiTextColor }}
          aria-label="上一首"
        >
          <SkipBack className="h-6 w-6 fill-current" />
        </button>
        <button
          type="button"
          onClick={onTogglePlay}
          className={`celeste-jelly flex h-14 w-14 items-center justify-center shadow-xl ${
            isSymphi ? 'rounded-[20px]' : 'rounded-full'
          }`}
          style={{
            backgroundColor: playBg,
            color: playFg,
            boxShadow: isSymphi ? '0 10px 24px -6px rgba(38,139,210,0.55)' : undefined,
          }}
          aria-label={isPlaying ? '暂停' : '播放'}
        >
          {isPlaying ? <Pause className="h-6 w-6 fill-current" /> : <Play className="ml-0.5 h-6 w-6 fill-current" />}
        </button>
        <button
          type="button"
          onClick={onNext}
          className="celeste-jelly flex h-11 w-11 items-center justify-center rounded-full hover:bg-white/10"
          style={{ color: symphiTextColor }}
          aria-label="下一首"
        >
          <SkipForward className="h-6 w-6 fill-current" />
        </button>
        <button
          type="button"
          onClick={onCycleOrder}
          className="celeste-jelly flex h-10 w-10 items-center justify-center rounded-full hover:bg-white/10"
          style={{ color: repeatColor }}
          aria-label="循环模式"
        >
          {orderMode === 'repeatOne' ? <Repeat1 className="h-5 w-5" /> : <Repeat className="h-5 w-5" />}
        </button>
      </div>
    );
  };

  // Compact single-row utility bar (never wraps onto 2 lines to protect 100dvh screen fit)
  const renderUtilityBar = () => (
    <div
      className={
        isSymphi
          ? 'flex shrink-0 items-center justify-between gap-1 rounded-full border border-white/16 bg-[#073642]/75 px-2.5 py-1.5 backdrop-blur-xl'
          : 'flex shrink-0 items-center justify-between gap-1 border-t border-white/10 pt-2'
      }
      style={
        isSymphi
          ? {
              boxShadow: 'inset 0 1px 0 rgba(238,232,213,0.18), 0 10px 24px -8px rgba(0,12,18,0.65)',
            }
          : undefined
      }
    >
      <button
        type="button"
        onClick={() => onSetAbPoint(abLoop.a === null ? 'a' : abLoop.b === null ? 'b' : 'clear')}
        className="rounded-full bg-white/10 px-2.5 py-1 text-[11px] font-medium whitespace-nowrap hover:bg-white/20"
      >
        {abLoop.a === null ? 'A-B' : abLoop.b === null ? '设B点' : '清A-B'}
      </button>
      <button
        type="button"
        onClick={() => {
          const rates = [0.75, 1.0, 1.25, 1.5];
          const next = rates[(rates.indexOf(playbackRate) + 1) % rates.length];
          onPlaybackRateChange(next);
        }}
        className="inline-flex items-center gap-1 rounded-full bg-white/10 px-2.5 py-1 text-[11px] font-medium whitespace-nowrap hover:bg-white/20"
      >
        <Gauge className="h-3.5 w-3.5" />
        <span className="font-mono-tabular">{playbackRate.toFixed(2)}×</span>
      </button>
      <button
        type="button"
        onClick={() => setShowSleepMenu((v) => !v)}
        className="inline-flex items-center gap-1 rounded-full bg-white/10 px-2.5 py-1 text-[11px] font-medium whitespace-nowrap hover:bg-white/20"
      >
        <Clock className="h-3.5 w-3.5" />
        <span>{sleepTimerLabel || '定时'}</span>
      </button>
      <button
        type="button"
        onClick={() => {
          onClose();
          onOpenDsp();
        }}
        className="inline-flex items-center gap-1 rounded-full bg-white/10 px-2.5 py-1 text-[11px] font-medium whitespace-nowrap hover:bg-white/20"
      >
        <Sliders className="h-3.5 w-3.5" />
        <span>DSP</span>
      </button>
      <button
        type="button"
        onClick={() => setActiveTab(activeTab === 'queue' ? 'lyrics' : 'queue')}
        className="inline-flex items-center gap-1 rounded-full bg-white/10 px-2.5 py-1 text-[11px] font-medium whitespace-nowrap hover:bg-white/20"
      >
        <ListMusic className="h-3.5 w-3.5" />
        <span>队列</span>
      </button>
    </div>
  );

  const renderControlStack = () => (
    <div className="flex shrink-0 flex-col gap-3">
      {renderMetaHeader()}
      {isSamsung && renderSamsungActionStrip()}
      {isSymphi ? (
        <div
          className="flex flex-col gap-3 rounded-[26px] border border-white/18 bg-[#073642]/70 p-3.5 backdrop-blur-2xl"
          style={{
            boxShadow: 'inset 0 1px 0 rgba(238,232,213,0.22), 0 16px 34px -10px rgba(0,12,18,0.72)',
          }}
        >
          {renderSeekBarBlock()}
          {renderTransport()}
        </div>
      ) : (
        <>
          {renderSeekBarBlock()}
          {renderTransport()}
        </>
      )}
      {renderUtilityBar()}
    </div>
  );

  return (
    <div
      className="fixed inset-0 z-50 flex h-[100dvh] w-full flex-col overflow-hidden"
      style={{ ...bgStyle, color: symphiTextColor }}
    >
      {/* Blurred Cover Backdrop for Apple Music / Symphi / Cover Blur mode */}
      {showBlurredCoverBackdrop && (
        <div className="pointer-events-none absolute inset-0 overflow-hidden">
          <img
            src={track.artworkUrl}
            alt=""
            aria-hidden="true"
            className={`h-full w-full scale-125 object-cover blur-[78px] ${
              isApple ? 'opacity-45' : isSymphi ? 'opacity-22' : 'opacity-34'
            }`}
          />
          <div
            className="absolute inset-0"
            style={{
              background: isSymphi
                ? 'linear-gradient(180deg, rgba(0,43,54,0.72) 0%, rgba(0,43,54,0.84) 55%, rgba(0,27,34,0.94) 100%)'
                : isApple
                  ? 'linear-gradient(180deg, rgba(10,10,12,0.34) 0%, rgba(10,10,12,0.58) 55%, rgba(8,8,10,0.86) 100%)'
                  : 'linear-gradient(180deg, rgba(0,0,0,0.42) 0%, rgba(0,0,0,0.62) 55%, rgba(0,0,0,0.86) 100%)',
            }}
          />
        </div>
      )}

      {/* Apple Music centered drag grabber pill */}
      {isApple && (
        <div className="relative z-10 flex shrink-0 justify-center pt-2">
          <button
            type="button"
            onClick={onClose}
            aria-label="下滑关闭正在播放"
            className="h-1 w-10 rounded-full bg-white/35 transition-colors hover:bg-white/55"
          />
        </div>
      )}

      {/* Clean Single-Row Top Bar: Close + Context + View Switcher + Single Palette Icon Button */}
      <div
        className={`relative z-10 flex shrink-0 items-center justify-between gap-2 px-4 py-2.5 md:px-8 ${
          isQobuz ? 'border-b border-white/10 bg-[#161618]/75 backdrop-blur-xl' : ''
        }`}
      >
        <div className="flex min-w-0 items-center gap-2.5">
          <button
            type="button"
            onClick={onClose}
            className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-white/10 transition-colors hover:bg-white/20"
            aria-label="收起正在播放"
          >
            <ChevronDown className="h-5 w-5" />
          </button>
          <div className="min-w-0">
            <div className="truncate text-[10px] tracking-wider uppercase" style={{ color: symphiMutedColor }}>
              {isSpotie ? '正在播放自专辑' : track.sourceName}
            </div>
            <div className="truncate text-xs font-semibold">{track.album}</div>
          </div>
        </div>

        <div className="flex shrink-0 items-center gap-1.5">
          <div className="flex items-center gap-0.5 rounded-full bg-white/10 p-0.5">
            {[
              { id: 'player' as const, label: '封面' },
              { id: 'lyrics' as const, label: '歌词' },
              { id: 'queue' as const, label: '队列' },
            ].map((tab) => (
              <button
                key={tab.id}
                type="button"
                onClick={() => setActiveTab(tab.id)}
                className="rounded-full px-2.5 py-1 text-xs font-medium whitespace-nowrap"
                style={{
                  backgroundColor: activeTab === tab.id ? 'rgba(255,255,255,0.22)' : 'transparent',
                  color: symphiTextColor,
                }}
              >
                {tab.label}
              </button>
            ))}
          </div>

          {/* Single unobtrusive icon button to cycle Now Playing style */}
          <button
            type="button"
            onClick={cycleStyle}
            title={`切换播放页样式（当前：${currentStyleMeta.label}）`}
            aria-label={`切换播放页样式，当前为 ${currentStyleMeta.label}`}
            className="celeste-jelly flex h-9 w-9 items-center justify-center rounded-full bg-white/10 transition-colors hover:bg-white/20"
          >
            <Palette className="h-4 w-4" />
          </button>
        </div>
      </div>

      {/* Viewport-Locked Body (NO scrolling on the outer canvas; ONLY Lyrics / Queue scrolls) */}
      <div className="relative z-10 mx-auto flex min-h-0 w-full max-w-6xl flex-1 flex-col overflow-hidden px-5 pb-4 pt-1 md:grid md:grid-cols-2 md:gap-10 md:px-10 md:pb-6">
        {/* Mobile Portrait Layout: flex-1 adaptive stage (Artwork / Scrollable Lyrics / Scrollable Queue) + locked Control Stack */}
        <div className="flex min-h-0 flex-1 flex-col justify-between gap-2.5 overflow-hidden md:hidden">
          <div className="min-h-0 flex-1 overflow-hidden">
            {activeTab === 'player' && renderArtwork()}
            {activeTab === 'lyrics' && renderLyrics()}
            {activeTab === 'queue' && renderQueue()}
          </div>
          {renderControlStack()}
        </div>

        {/* Desktop / Landscape Split Layout: Artwork column + Right Column (Scrollable Lyrics/Queue + Locked Control Stack) */}
        <div className={`hidden min-h-0 overflow-hidden md:flex md:items-center md:justify-center ${reverseColumns ? 'md:order-2' : 'md:order-1'}`}>
          {renderDesktopArtwork()}
        </div>
        <div className={`hidden min-h-0 flex-col justify-between gap-4 overflow-hidden py-1 md:flex ${reverseColumns ? 'md:order-1' : 'md:order-2'}`}>
          <div className="min-h-0 flex-1 overflow-hidden">
            {activeTab === 'queue' ? renderQueue() : renderLyrics()}
          </div>
          {renderControlStack()}
          <div className="flex shrink-0 items-center gap-2 text-[11px]" style={{ color: symphiMutedColor }}>
            <AudioLines className="h-3.5 w-3.5" />
            <span>{getQualityBadge(track)}</span>
            <span>·</span>
            <Disc3 className="h-3.5 w-3.5" />
            <span>{currentStyleMeta.label}</span>
          </div>
        </div>
      </div>

      {/* Floating Sleep Timer Overlay (does not push page height or cause scroll) */}
      {showSleepMenu && (
        <div
          className="fixed inset-0 z-50 flex items-end justify-center bg-black/50 p-4 backdrop-blur-sm sm:items-center"
          onClick={() => setShowSleepMenu(false)}
        >
          <div
            className="w-full max-w-sm rounded-3xl border border-white/14 bg-zinc-950/92 p-4 text-white shadow-2xl backdrop-blur-xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="mb-3 flex items-center justify-between">
              <span className="text-sm font-semibold">睡眠定时</span>
              <button
                type="button"
                onClick={() => setShowSleepMenu(false)}
                className="flex h-7 w-7 items-center justify-center rounded-full bg-white/10 hover:bg-white/20"
                aria-label="关闭定时弹窗"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="grid grid-cols-2 gap-2">
              {[15, 30, 45, 60].map((m) => (
                <button
                  key={m}
                  type="button"
                  onClick={() => {
                    onSetSleepTimer(m, false);
                    setShowSleepMenu(false);
                  }}
                  className="rounded-xl bg-white/10 px-3 py-2 text-xs font-medium hover:bg-white/20"
                >
                  {m} 分钟后停止
                </button>
              ))}
              <button
                type="button"
                onClick={() => {
                  onSetSleepTimer(null, true);
                  setShowSleepMenu(false);
                }}
                className="rounded-xl bg-white/10 px-3 py-2 text-xs font-medium hover:bg-white/20"
              >
                播完本首停止
              </button>
              <button
                type="button"
                onClick={() => {
                  onSetSleepTimer(null, false);
                  setShowSleepMenu(false);
                }}
                className="rounded-xl bg-rose-500/20 px-3 py-2 text-xs font-medium text-rose-200 hover:bg-rose-500/30"
              >
                关闭定时
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
