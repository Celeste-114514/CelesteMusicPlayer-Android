import React, { useId, useMemo, useRef } from 'react';
import type { SeekBarStyle } from '../../types/celeste';

interface CelesteSeekBarProps {
  progress: number; // 0..1
  styleVariant: SeekBarStyle;
  accentColor: string;
  trackSeed: string;
  onSeekRatio: (ratio: number) => void;
  compact?: boolean;
  abLoop?: { a: number | null; b: number | null; duration: number };
}

function seededHeights(seed: string, count: number): number[] {
  let h = 2166136261;
  for (let i = 0; i < seed.length; i++) {
    h ^= seed.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  const out: number[] = [];
  for (let i = 0; i < count; i++) {
    h ^= h << 13;
    h ^= h >>> 17;
    h ^= h << 5;
    const norm = ((h >>> 0) % 1000) / 1000;
    const envelope = Math.sin(((i + 1) / (count + 1)) * Math.PI);
    out.push(0.2 + (0.35 + norm * 0.65) * (0.45 + envelope * 0.55));
  }
  return out;
}

const WAVE_PATH = (() => {
  const pts: string[] = [];
  const w = 320;
  const mid = 12;
  for (let x = 0; x <= w; x += 4) {
    const y = mid + Math.sin(x * 0.16) * 4.5;
    pts.push(`${x === 0 ? 'M' : 'L'} ${x} ${y.toFixed(1)}`);
  }
  return pts.join(' ');
})();

export const CelesteSeekBar: React.FC<CelesteSeekBarProps> = ({
  progress,
  styleVariant,
  accentColor,
  trackSeed,
  onSeekRatio,
  compact = false,
  abLoop,
}) => {
  const containerRef = useRef<HTMLDivElement>(null);
  const clipUid = useId().replace(/[^a-zA-Z0-9]/g, '');
  const clamped = Math.max(0, Math.min(1, Number.isFinite(progress) ? progress : 0));
  const bars = useMemo(() => seededHeights(trackSeed || 'celeste', compact ? 52 : 68), [trackSeed, compact]);

  const computeRatio = (clientX: number) => {
    const rect = containerRef.current?.getBoundingClientRect();
    if (!rect || rect.width <= 0) return clamped;
    return Math.max(0, Math.min(1, (clientX - rect.left) / rect.width));
  };

  const handlePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    e.currentTarget.setPointerCapture(e.pointerId);
    onSeekRatio(computeRatio(e.clientX));
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (e.buttons !== 1) return;
    onSeekRatio(computeRatio(e.clientX));
  };

  const renderAbOverlay = () => {
    if (!abLoop || abLoop.duration <= 0 || (abLoop.a === null && abLoop.b === null)) return null;
    const aPct = abLoop.a !== null ? (abLoop.a / abLoop.duration) * 100 : null;
    const bPct = abLoop.b !== null ? (abLoop.b / abLoop.duration) * 100 : null;
    return (
      <>
        {aPct !== null && bPct !== null && bPct > aPct && (
          <div
            className="pointer-events-none absolute top-0 bottom-0 rounded-sm opacity-25"
            style={{
              left: `${aPct}%`,
              width: `${bPct - aPct}%`,
              backgroundColor: accentColor,
            }}
          />
        )}
        {aPct !== null && (
          <div
            className="pointer-events-none absolute top-0 bottom-0 w-0.5"
            style={{ left: `${aPct}%`, backgroundColor: accentColor }}
          />
        )}
        {bPct !== null && (
          <div
            className="pointer-events-none absolute top-0 bottom-0 w-0.5"
            style={{ left: `${bPct}%`, backgroundColor: '#f59e0b' }}
          />
        )}
      </>
    );
  };

  if (styleVariant === 'waveform') {
    return (
      <div
        ref={containerRef}
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        role="slider"
        aria-label="播放进度"
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={Math.round(clamped * 100)}
        tabIndex={0}
        className={`relative flex w-full cursor-pointer select-none items-center gap-[2px] ${
          compact ? 'h-5' : 'h-8'
        }`}
      >
        {renderAbOverlay()}
        {bars.map((heightRatio, idx) => {
          const barPos = (idx + 0.5) / bars.length;
          const active = barPos <= clamped;
          return (
            <div
              key={idx}
              className="flex-1 rounded-full transition-colors duration-100"
              style={{
                height: `${Math.round(heightRatio * 100)}%`,
                backgroundColor: active ? accentColor : 'rgba(148, 163, 184, 0.34)',
              }}
            />
          );
        })}
      </div>
    );
  }

  if (styleVariant === 'wave') {
    const clipId = `wave-clip-${clipUid}`;
    return (
      <div
        ref={containerRef}
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        role="slider"
        aria-label="播放进度"
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={Math.round(clamped * 100)}
        tabIndex={0}
        className={`relative flex w-full cursor-pointer select-none items-center ${
          compact ? 'h-5' : 'h-7'
        }`}
      >
        {renderAbOverlay()}
        <svg viewBox="0 0 320 24" preserveAspectRatio="none" className="h-full w-full overflow-visible">
          <path
            d={WAVE_PATH}
            fill="none"
            stroke="rgba(148, 163, 184, 0.3)"
            strokeWidth="2.4"
            strokeLinecap="round"
          />
          <clipPath id={clipId}>
            <rect x="0" y="0" width={320 * clamped} height="24" />
          </clipPath>
          <path
            d={WAVE_PATH}
            fill="none"
            stroke={accentColor}
            strokeWidth="2.8"
            strokeLinecap="round"
            clipPath={`url(#${clipId})`}
          />
        </svg>
        <div
          className="pointer-events-none absolute top-1/2 h-3.5 w-3.5 -translate-x-1/2 -translate-y-1/2 rounded-full shadow"
          style={{ left: `${clamped * 100}%`, backgroundColor: accentColor }}
        />
      </div>
    );
  }

  const heightCls = styleVariant === 'thickCapsule' ? (compact ? 'h-2.5' : 'h-3') : 'h-1.5';

  return (
    <div
      ref={containerRef}
      onPointerDown={handlePointerDown}
      onPointerMove={handlePointerMove}
      role="slider"
      aria-label="播放进度"
      aria-valuemin={0}
      aria-valuemax={100}
      aria-valuenow={Math.round(clamped * 100)}
      tabIndex={0}
      className="relative flex h-6 w-full cursor-pointer select-none items-center"
    >
      {renderAbOverlay()}
      <div className={`relative w-full overflow-hidden rounded-full bg-slate-500/30 ${heightCls}`}>
        <div
          className="h-full rounded-full transition-[width] duration-75"
          style={{ width: `${clamped * 100}%`, backgroundColor: accentColor }}
        />
      </div>
      {styleVariant === 'basic' && (
        <div
          className="pointer-events-none absolute top-1/2 h-3.5 w-3.5 -translate-x-1/2 -translate-y-1/2 rounded-full shadow"
          style={{ left: `${clamped * 100}%`, backgroundColor: accentColor }}
        />
      )}
    </div>
  );
};
