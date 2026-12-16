import React, { useMemo, useState } from 'react';
import {
  ArrowDown,
  ArrowUp,
  Headphones,
  Plus,
  Power,
  RotateCcw,
  Search,
  Sliders,
  Trash2,
  Undo2,
} from 'lucide-react';
import type { DspState, FluidEqBand, OpraPreset } from '../../types/celeste';
import { OPRA_PRESETS } from '../../data/presetsAndSeed';
import { evaluateEqResponseDb } from '../../utils/libraryTaxonomy';

interface DspWorkbenchViewProps {
  dsp: DspState;
  onUpdateDsp: (next: DspState) => void;
}

const LOG_MIN = Math.log10(20);
const LOG_MAX = Math.log10(20000);
const FREQ_TICKS = [31, 63, 125, 250, 500, 1000, 2000, 4000, 8000, 16000];

function freqToX(freq: number, width: number): number {
  const clamped = Math.max(20, Math.min(20000, freq));
  return ((Math.log10(clamped) - LOG_MIN) / (LOG_MAX - LOG_MIN)) * width;
}

function gainToY(db: number, height: number): number {
  const clamped = Math.max(-18, Math.min(18, db));
  return ((18 - clamped) / 36) * height;
}

export const DspWorkbenchView: React.FC<DspWorkbenchViewProps> = ({ dsp, onUpdateDsp }) => {
  const [subTab, setSubTab] = useState<'eq' | 'opra' | 'rack'>('eq');
  const [selectedBandId, setSelectedBandId] = useState<string>(dsp.bandsA[0]?.id ?? '');
  const [opraQuery, setOpraQuery] = useState('');
  const [apoText, setApoText] = useState('');
  const [showApoImport, setShowApoImport] = useState(false);
  const [history, setHistory] = useState<DspState[]>([]);

  const activeBands = dsp.abSlot === 'A' ? dsp.bandsA : dsp.bandsB;
  const selectedBand = activeBands.find((b) => b.id === selectedBandId) ?? activeBands[0];

  const commit = (next: DspState) => {
    setHistory((prev) => [...prev.slice(-15), dsp]);
    onUpdateDsp(next);
  };

  const updateActiveBands = (bands: FluidEqBand[]) => {
    commit(dsp.abSlot === 'A' ? { ...dsp, bandsA: bands } : { ...dsp, bandsB: bands });
  };

  const updateBand = (id: string, patch: Partial<FluidEqBand>) => {
    updateActiveBands(activeBands.map((b) => (b.id === id ? { ...b, ...patch } : b)));
  };

  const addBand = () => {
    const newBand: FluidEqBand = {
      id: `b_${Date.now()}`,
      enabled: true,
      type: 'peaking',
      frequency: 1200,
      gainDb: 1.5,
      q: 1.4,
    };
    updateActiveBands([...activeBands, newBand]);
    setSelectedBandId(newBand.id);
  };

  const removeBand = (id: string) => {
    if (activeBands.length <= 1) return;
    const next = activeBands.filter((b) => b.id !== id);
    updateActiveBands(next);
    setSelectedBandId(next[0].id);
  };

  const applyOpraPreset = (preset: OpraPreset) => {
    const nextBands: FluidEqBand[] = preset.bands.map((b, i) => ({
      ...b,
      id: `opra_${preset.id}_${i}`,
    }));
    commit({
      ...dsp,
      masterEnabled: true,
      preampDb: preset.preampDb,
      activeOpraId: preset.id,
      bandsA: dsp.abSlot === 'A' ? nextBands : dsp.bandsA,
      bandsB: dsp.abSlot === 'B' ? nextBands : dsp.bandsB,
    });
    setSelectedBandId(nextBands[0]?.id ?? '');
  };

  const importApoText = () => {
    const parsedBands: FluidEqBand[] = [];
    let preamp = dsp.preampDb;
    for (const raw of apoText.split(/\r?\n/)) {
      const pMatch = raw.match(/Preamp:\s*(-?\d+(?:\.\d+)?)\s*dB/i);
      if (pMatch) preamp = parseFloat(pMatch[1]);
      const fMatch = raw.match(
        /Filter\s+\d+:\s*ON\s+(PK|LSC|HSC)\s+Fc\s+(\d+(?:\.\d+)?)\s*Hz\s+Gain\s+(-?\d+(?:\.\d+)?)\s*dB\s+Q\s+(\d+(?:\.\d+)?)/i
      );
      if (fMatch) {
        const t = fMatch[1].toUpperCase();
        parsedBands.push({
          id: `apo_${parsedBands.length}_${Date.now()}`,
          enabled: true,
          type: t === 'LSC' ? 'lowshelf' : t === 'HSC' ? 'highshelf' : 'peaking',
          frequency: Math.round(parseFloat(fMatch[2])),
          gainDb: parseFloat(fMatch[3]),
          q: parseFloat(fMatch[4]),
        });
      }
    }
    if (parsedBands.length > 0) {
      commit({
        ...dsp,
        masterEnabled: true,
        preampDb: preamp,
        activeOpraId: 'custom_apo',
        bandsA: dsp.abSlot === 'A' ? parsedBands : dsp.bandsA,
        bandsB: dsp.abSlot === 'B' ? parsedBands : dsp.bandsB,
      });
      setShowApoImport(false);
      setApoText('');
    }
  };

  const curvePath = useMemo(() => {
    const w = 720;
    const h = 220;
    const pts: string[] = [];
    for (let i = 0; i <= 140; i++) {
      const f = Math.pow(10, LOG_MIN + ((LOG_MAX - LOG_MIN) * i) / 140);
      const db = dsp.masterEnabled ? evaluateEqResponseDb(f, dsp.preampDb, activeBands) : 0;
      const x = (i / 140) * w;
      const y = gainToY(db, h);
      pts.push(`${i === 0 ? 'M' : 'L'} ${x.toFixed(1)} ${y.toFixed(1)}`);
    }
    return pts.join(' ');
  }, [dsp.masterEnabled, dsp.preampDb, activeBands]);

  const filteredOpra = useMemo(() => {
    const q = opraQuery.trim().toLowerCase();
    if (!q) return OPRA_PRESETS;
    return OPRA_PRESETS.filter(
      (p) => p.brand.toLowerCase().includes(q) || p.model.toLowerCase().includes(q)
    );
  }, [opraQuery]);

  return (
    <div className="mx-auto flex w-full max-w-[1440px] flex-col gap-6 px-4 pt-5 pb-36 md:px-7 md:pt-7 md:pb-28">
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="font-display text-2xl font-bold">FluidEQ 与 DSP 音效工作台</h1>
          <p className="mt-1 text-xs" style={{ color: 'var(--c-muted)' }}>
            桌面端参数 EQ 曲线、OPRA 耳机校正与 12 项机架前端已就绪 · 底层安卓 Bit-Perfect / 浮点直出管线将在下一阶段接入
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={() => commit({ ...dsp, masterEnabled: !dsp.masterEnabled })}
            className="inline-flex h-9 items-center gap-2 rounded-full px-4 text-xs font-semibold"
            style={{
              backgroundColor: dsp.masterEnabled ? 'var(--c-accent)' : 'var(--c-surface)',
              color: dsp.masterEnabled ? 'var(--c-accent-fg)' : 'var(--c-muted)',
              border: '1px solid var(--c-border)',
            }}
          >
            <Power className="h-3.5 w-3.5" />
            <span>{dsp.masterEnabled ? 'DSP 已开启' : 'DSP 旁路'}</span>
          </button>

          <button
            type="button"
            onClick={() => commit({ ...dsp, abSlot: dsp.abSlot === 'A' ? 'B' : 'A' })}
            className="celeste-card celeste-card-interactive h-9 px-3.5 text-xs font-semibold"
          >
            A/B 对比 · 槽位 {dsp.abSlot}
          </button>

          <button
            type="button"
            disabled={history.length === 0}
            onClick={() => {
              const prev = history[history.length - 1];
              if (!prev) return;
              setHistory((h) => h.slice(0, -1));
              onUpdateDsp(prev);
            }}
            className="celeste-card celeste-card-interactive inline-flex h-9 items-center gap-1.5 px-3 text-xs disabled:opacity-40"
          >
            <Undo2 className="h-3.5 w-3.5" />
            <span>撤销</span>
          </button>

          <button
            type="button"
            onClick={() =>
              commit({
                ...dsp,
                preampDb: 0,
                activeOpraId: null,
                bandsA: dsp.abSlot === 'A' ? activeBands.map((b) => ({ ...b, gainDb: 0 })) : dsp.bandsA,
                bandsB: dsp.abSlot === 'B' ? activeBands.map((b) => ({ ...b, gainDb: 0 })) : dsp.bandsB,
              })
            }
            className="celeste-card celeste-card-interactive inline-flex h-9 items-center gap-1.5 px-3 text-xs"
          >
            <RotateCcw className="h-3.5 w-3.5" />
            <span>复位平坦</span>
          </button>
        </div>
      </div>

      {/* Sub-tabs */}
      <div className="flex flex-wrap gap-2">
        {[
          { id: 'eq' as const, label: 'FluidEQ 参数均衡', icon: Sliders },
          { id: 'opra' as const, label: 'OPRA + AutoEQ 耳机校正', icon: Headphones },
          { id: 'rack' as const, label: '12 项 DSP 机架顺序', icon: Power },
        ].map((tab) => {
          const Icon = tab.icon;
          const active = subTab === tab.id;
          return (
            <button
              key={tab.id}
              type="button"
              onClick={() => setSubTab(tab.id)}
              className="inline-flex h-10 items-center gap-2 rounded-xl px-4 text-xs font-semibold transition-colors"
              style={{
                backgroundColor: active ? 'var(--c-tonal)' : 'var(--c-surface)',
                color: active ? 'var(--c-tonal-fg)' : 'var(--c-muted)',
                border: '1px solid var(--c-border)',
              }}
            >
              <Icon className="h-4 w-4" />
              <span>{tab.label}</span>
            </button>
          );
        })}
      </div>

      {subTab === 'eq' && (
        <div className="flex flex-col gap-5">
          {/* Interactive FluidEQ Frequency Response Canvas */}
          <div className="celeste-card p-4">
            <div className="mb-3 flex flex-wrap items-center justify-between gap-2 text-xs">
              <span className="font-mono-tabular" style={{ color: 'var(--c-muted)' }}>
                {activeBands.length} 段参数均衡 · 前置余量 {dsp.preampDb.toFixed(1)} dB
              </span>
              <button
                type="button"
                onClick={addBand}
                className="inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-xs font-medium"
                style={{ backgroundColor: 'var(--c-tonal)', color: 'var(--c-tonal-fg)' }}
              >
                <Plus className="h-3.5 w-3.5" />
                <span>新增频段</span>
              </button>
            </div>

            <div className="w-full overflow-x-auto">
              <svg viewBox="0 0 720 245" className="h-56 w-full min-w-[520px]">
                {/* Horizontal dB grid */}
                {[-12, -6, 0, 6, 12].map((db) => {
                  const y = gainToY(db, 220);
                  return (
                    <g key={db}>
                      <line
                        x1="0"
                        y1={y}
                        x2="720"
                        y2={y}
                        stroke={db === 0 ? 'rgba(255,255,255,0.22)' : 'rgba(255,255,255,0.07)'}
                        strokeDasharray={db === 0 ? undefined : '4 4'}
                      />
                      <text x="6" y={y - 4} fill="rgba(148,163,184,0.65)" fontSize="10">
                        {db > 0 ? `+${db}` : db} dB
                      </text>
                    </g>
                  );
                })}

                {/* Frequency vertical ticks */}
                {FREQ_TICKS.map((f) => {
                  const x = freqToX(f, 720);
                  return (
                    <g key={f}>
                      <line x1={x} y1="0" x2={x} y2="220" stroke="rgba(255,255,255,0.06)" />
                      <text x={x} y="238" textAnchor="middle" fill="rgba(148,163,184,0.7)" fontSize="10">
                        {f >= 1000 ? `${f / 1000}k` : f}
                      </text>
                    </g>
                  );
                })}

                {/* Filled area & main curve */}
                <path
                  d={`${curvePath} L 720 220 L 0 220 Z`}
                  fill="var(--c-accent)"
                  fillOpacity={dsp.masterEnabled ? 0.14 : 0.04}
                />
                <path
                  d={curvePath}
                  fill="none"
                  stroke="var(--c-accent)"
                  strokeWidth="2.5"
                  opacity={dsp.masterEnabled ? 1 : 0.35}
                />

                {/* Clickable band nodes */}
                {activeBands.map((b, idx) => {
                  const cx = freqToX(b.frequency, 720);
                  const cy = gainToY(b.gainDb, 220);
                  const isSel = selectedBand?.id === b.id;
                  return (
                    <g
                      key={b.id}
                      onClick={() => setSelectedBandId(b.id)}
                      className="cursor-pointer"
                    >
                      <circle
                        cx={cx}
                        cy={cy}
                        r={isSel ? 9 : 6.5}
                        fill={b.enabled ? 'var(--c-accent)' : '#64748b'}
                        stroke="#0f1218"
                        strokeWidth="2"
                      />
                      <text
                        x={cx}
                        y={cy + 3.5}
                        textAnchor="middle"
                        fill="#0b1018"
                        fontSize="9"
                        fontWeight="700"
                      >
                        {idx + 1}
                      </text>
                    </g>
                  );
                })}
              </svg>
            </div>
          </div>

          {/* Preamp + Selected Band Inspector */}
          <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
            <div className="celeste-card flex flex-col gap-4 p-4">
              <div className="flex items-center justify-between">
                <span className="text-sm font-semibold">前置增益 / 输入余量 (Headroom)</span>
                <span className="font-mono-tabular text-sm font-semibold" style={{ color: 'var(--c-accent)' }}>
                  {dsp.preampDb > 0 ? `+${dsp.preampDb.toFixed(1)}` : dsp.preampDb.toFixed(1)} dB
                </span>
              </div>
              <input
                type="range"
                min={-12}
                max={6}
                step={0.5}
                value={dsp.preampDb}
                onChange={(e) => commit({ ...dsp, preampDb: parseFloat(e.target.value) })}
                className="celeste-slider w-full"
              />
              <div className="flex flex-wrap gap-2 pt-1">
                {activeBands.map((b, idx) => (
                  <button
                    key={b.id}
                    type="button"
                    onClick={() => setSelectedBandId(b.id)}
                    className="font-mono-tabular rounded-lg border px-2.5 py-1.5 text-xs transition-colors"
                    style={{
                      borderColor: selectedBand?.id === b.id ? 'var(--c-accent)' : 'var(--c-border)',
                      backgroundColor: selectedBand?.id === b.id ? 'var(--c-tonal)' : 'transparent',
                    }}
                  >
                    #{idx + 1} {b.frequency >= 1000 ? `${(b.frequency / 1000).toFixed(1)}k` : b.frequency}Hz
                  </button>
                ))}
              </div>
            </div>

            {selectedBand && (
              <div className="celeste-card flex flex-col gap-3.5 p-4">
                <div className="flex items-center justify-between">
                  <span className="text-sm font-semibold">当前频段精调</span>
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => updateBand(selectedBand.id, { enabled: !selectedBand.enabled })}
                      className="rounded-lg border px-2.5 py-1 text-xs"
                      style={{ borderColor: 'var(--c-border)' }}
                    >
                      {selectedBand.enabled ? '已启用' : '已静音'}
                    </button>
                    <button
                      type="button"
                      onClick={() => removeBand(selectedBand.id)}
                      className="flex h-8 w-8 items-center justify-center rounded-lg hover:bg-white/10"
                      style={{ color: 'var(--c-muted)' }}
                      title="移除频段"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>

                <div className="grid grid-cols-3 gap-2">
                  {(['lowshelf', 'peaking', 'highshelf'] as const).map((tp) => (
                    <button
                      key={tp}
                      type="button"
                      onClick={() => updateBand(selectedBand.id, { type: tp })}
                      className="rounded-lg py-1.5 text-xs font-medium"
                      style={{
                        backgroundColor: selectedBand.type === tp ? 'var(--c-tonal)' : 'rgba(255,255,255,0.04)',
                        color: selectedBand.type === tp ? 'var(--c-tonal-fg)' : 'var(--c-muted)',
                      }}
                    >
                      {tp === 'lowshelf' ? '低架' : tp === 'highshelf' ? '高架' : '峰值 PK'}
                    </button>
                  ))}
                </div>

                <div className="flex flex-col gap-1">
                  <div className="flex justify-between text-xs">
                    <span style={{ color: 'var(--c-muted)' }}>中心频率 (Hz)</span>
                    <span className="font-mono-tabular">{selectedBand.frequency} Hz</span>
                  </div>
                  <input
                    type="range"
                    min={20}
                    max={18000}
                    step={10}
                    value={selectedBand.frequency}
                    onChange={(e) => updateBand(selectedBand.id, { frequency: parseInt(e.target.value, 10) })}
                    className="celeste-slider w-full"
                  />
                </div>

                <div className="flex flex-col gap-1">
                  <div className="flex justify-between text-xs">
                    <span style={{ color: 'var(--c-muted)' }}>增益 (dB)</span>
                    <span className="font-mono-tabular">
                      {selectedBand.gainDb > 0 ? `+${selectedBand.gainDb.toFixed(1)}` : selectedBand.gainDb.toFixed(1)} dB
                    </span>
                  </div>
                  <input
                    type="range"
                    min={-15}
                    max={15}
                    step={0.5}
                    value={selectedBand.gainDb}
                    onChange={(e) => updateBand(selectedBand.id, { gainDb: parseFloat(e.target.value) })}
                    className="celeste-slider w-full"
                  />
                </div>

                <div className="flex flex-col gap-1">
                  <div className="flex justify-between text-xs">
                    <span style={{ color: 'var(--c-muted)' }}>品质因数 (Q 值)</span>
                    <span className="font-mono-tabular">{selectedBand.q.toFixed(2)}</span>
                  </div>
                  <input
                    type="range"
                    min={0.3}
                    max={8}
                    step={0.1}
                    value={selectedBand.q}
                    onChange={(e) => updateBand(selectedBand.id, { q: parseFloat(e.target.value) })}
                    className="celeste-slider w-full"
                  />
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {subTab === 'opra' && (
        <div className="flex flex-col gap-4">
          <div className="flex flex-wrap items-center gap-3">
            <div className="celeste-card flex h-10 flex-1 items-center gap-2.5 px-3.5">
              <Search className="h-4 w-4" style={{ color: 'var(--c-muted)' }} />
              <input
                type="text"
                value={opraQuery}
                onChange={(e) => setOpraQuery(e.target.value)}
                placeholder="搜索耳机型号（如 HD 650 / Blessing 3 / IE 600 / Arya）..."
                className="flex-1 bg-transparent text-sm outline-none"
              />
            </div>
            <button
              type="button"
              onClick={() => setShowApoImport((v) => !v)}
              className="celeste-card celeste-card-interactive h-10 px-4 text-xs font-medium"
            >
              粘贴 AutoEQ / APO 文本
            </button>
          </div>

          {showApoImport && (
            <div className="celeste-card flex flex-col gap-3 p-4">
              <textarea
                rows={4}
                value={apoText}
                onChange={(e) => setApoText(e.target.value)}
                placeholder={'Preamp: -4.2 dB\nFilter 1: ON PK Fc 105 Hz Gain 3.2 dB Q 0.7'}
                className="font-mono-tabular w-full rounded-lg border bg-black/25 p-3 text-xs outline-none"
                style={{ borderColor: 'var(--c-border)' }}
              />
              <div className="flex justify-end gap-2">
                <button
                  type="button"
                  onClick={() => setShowApoImport(false)}
                  className="rounded-lg px-3 py-1.5 text-xs"
                  style={{ color: 'var(--c-muted)' }}
                >
                  取消
                </button>
                <button
                  type="button"
                  onClick={importApoText}
                  className="rounded-lg px-4 py-1.5 text-xs font-semibold"
                  style={{ backgroundColor: 'var(--c-accent)', color: 'var(--c-accent-fg)' }}
                >
                  解析并应用到均衡器
                </button>
              </div>
            </div>
          )}

          <div className="grid grid-cols-1 gap-3 md:grid-cols-2 lg:grid-cols-3">
            {filteredOpra.map((preset) => {
              const active = dsp.activeOpraId === preset.id;
              return (
                <div
                  key={preset.id}
                  className="celeste-card flex flex-col justify-between gap-3 p-4"
                  style={{ borderColor: active ? 'var(--c-accent)' : 'var(--c-border)' }}
                >
                  <div>
                    <div className="text-xs font-medium" style={{ color: 'var(--c-accent)' }}>
                      {preset.brand} · {preset.source}
                    </div>
                    <div className="mt-0.5 text-sm font-semibold">{preset.model}</div>
                    <div className="font-mono-tabular mt-1 text-xs" style={{ color: 'var(--c-muted)' }}>
                      前置 {preset.preampDb} dB · {preset.bands.length} 段滤波
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => applyOpraPreset(preset)}
                    className="h-9 w-full rounded-lg text-xs font-semibold"
                    style={{
                      backgroundColor: active ? 'var(--c-accent)' : 'var(--c-tonal)',
                      color: active ? 'var(--c-accent-fg)' : 'var(--c-tonal-fg)',
                    }}
                  >
                    {active ? '已应用当前校正' : '应用到均衡器'}
                  </button>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {subTab === 'rack' && (
        <div className="celeste-card divide-y" style={{ borderColor: 'var(--c-border)' }}>
          {dsp.rackModules.map((mod, idx) => (
            <div key={mod.id} className="flex items-center justify-between gap-3 px-4 py-3">
              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-2 text-sm font-medium">
                  <span className="font-mono-tabular text-xs" style={{ color: 'var(--c-muted)' }}>
                    {String(idx + 1).padStart(2, '0')}
                  </span>
                  <span className="truncate">{mod.name}</span>
                  {mod.backendPending && (
                    <span className="text-[11px]" style={{ color: 'var(--c-muted)' }}>
                      · 后端适配预留
                    </span>
                  )}
                </div>
                <div className="truncate text-xs" style={{ color: 'var(--c-muted)' }}>
                  {mod.subtitle}
                </div>
              </div>

              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  disabled={idx === 0}
                  onClick={() => {
                    const copy = [...dsp.rackModules];
                    [copy[idx - 1], copy[idx]] = [copy[idx], copy[idx - 1]];
                    commit({ ...dsp, rackModules: copy });
                  }}
                  className="flex h-8 w-8 items-center justify-center rounded-lg hover:bg-white/10 disabled:opacity-30"
                  title="上移"
                >
                  <ArrowUp className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  disabled={idx === dsp.rackModules.length - 1}
                  onClick={() => {
                    const copy = [...dsp.rackModules];
                    [copy[idx + 1], copy[idx]] = [copy[idx], copy[idx + 1]];
                    commit({ ...dsp, rackModules: copy });
                  }}
                  className="flex h-8 w-8 items-center justify-center rounded-lg hover:bg-white/10 disabled:opacity-30"
                  title="下移"
                >
                  <ArrowDown className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  onClick={() =>
                    commit({
                      ...dsp,
                      rackModules: dsp.rackModules.map((m) =>
                        m.id === mod.id ? { ...m, enabled: !m.enabled } : m
                      ),
                    })
                  }
                  className="h-7 w-12 rounded-full p-0.5 transition-colors"
                  style={{ backgroundColor: mod.enabled ? 'var(--c-accent)' : 'rgba(148,163,184,0.3)' }}
                  aria-label={`开关 ${mod.name}`}
                >
                  <div
                    className={`h-6 w-6 rounded-full bg-white shadow transition-transform ${
                      mod.enabled ? 'translate-x-5' : 'translate-x-0'
                    }`}
                  />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
