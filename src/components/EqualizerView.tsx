import React from 'react';
import { RotateCcw } from 'lucide-react';
import type { EqBand, EqPreset } from '../types/music';
import { EQ_PRESETS } from '../hooks/useAudioEngine';

interface EqualizerViewProps {
  bands: EqBand[];
  onBandChange: (index: number, gain: number) => void;
  onApplyPreset: (preset: EqPreset) => void;
}

export const EqualizerView: React.FC<EqualizerViewProps> = ({
  bands,
  onBandChange,
  onApplyPreset,
}) => {
  const activePresetId =
    EQ_PRESETS.find((preset) =>
      preset.gains.every((g, idx) => Math.abs(g - (bands[idx]?.gain ?? 0)) < 0.05)
    )?.id ?? null;

  return (
    <section className="space-y-8">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h2 className="font-display text-2xl font-semibold tracking-tight text-slate-900 dark:text-slate-100">
            5 段声学均衡器
          </h2>
          <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
            实时调节各频段增益，支持预设切换与本地配置保存。
          </p>
        </div>

        <button
          type="button"
          onClick={() => onApplyPreset(EQ_PRESETS[0])}
          className="inline-flex min-h-[44px] items-center gap-2 whitespace-nowrap shrink-0 rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-700 transition-colors hover:bg-slate-50 dark:border-slate-800 dark:bg-[#121722] dark:text-slate-200 dark:hover:bg-slate-800/70"
        >
          <RotateCcw className="h-4 w-4" aria-hidden="true" />
          <span>重置平直</span>
        </button>
      </div>

      {/* Interactive Preset Filter Bar */}
      <div
        role="group"
        aria-label="均衡器预设"
        className="flex flex-wrap items-center gap-1.5 rounded-2xl bg-slate-100 p-1.5 dark:bg-[#121722]"
      >
        {EQ_PRESETS.map((preset) => {
          const isActive = activePresetId === preset.id;
          return (
            <button
              key={preset.id}
              type="button"
              onClick={() => onApplyPreset(preset)}
              className={`min-h-[44px] flex-1 whitespace-nowrap rounded-xl px-4 py-2 text-sm font-medium transition-colors ${
                isActive
                  ? 'bg-white text-slate-900 shadow-xs dark:bg-sky-500 dark:text-slate-950'
                  : 'text-slate-600 hover:text-slate-900 dark:text-slate-400 dark:hover:text-slate-100'
              }`}
            >
              {preset.name}
            </button>
          );
        })}
      </div>

      {/* 5-Band Controls */}
      <div className="rounded-3xl border border-slate-200 bg-white p-6 dark:border-slate-800/80 dark:bg-[#121722]">
        <div className="space-y-6">
          {bands.map((band, index) => {
            const pct = ((band.gain + 12) / 24) * 100;
            return (
              <div key={band.freq} className="grid grid-cols-[64px_1fr_56px] items-center gap-4">
                <span className="font-mono-tabular text-xs font-medium text-slate-600 dark:text-slate-300">
                  {band.label}
                </span>

                <div className="relative flex min-h-[44px] items-center">
                  <div className="pointer-events-none absolute inset-x-0 h-1 rounded-full bg-slate-200 dark:bg-slate-800" />
                  <div
                    className="pointer-events-none absolute left-0 h-1 rounded-full bg-sky-500"
                    style={{ width: `${pct}%` }}
                  />
                  <input
                    type="range"
                    min={-12}
                    max={12}
                    step={0.5}
                    value={band.gain}
                    aria-label={`${band.label} 频段增益`}
                    onChange={(e) => onBandChange(index, Number(e.target.value))}
                    className="celeste-slider relative z-10 w-full"
                  />
                </div>

                <span className="font-mono-tabular text-right text-xs font-medium text-slate-900 dark:text-slate-100">
                  {band.gain > 0 ? `+${band.gain.toFixed(1)}` : band.gain.toFixed(1)} dB
                </span>
              </div>
            );
          })}
        </div>
      </div>
    </section>
  );
};
