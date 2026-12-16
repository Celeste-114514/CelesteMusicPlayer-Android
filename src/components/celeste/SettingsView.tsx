import React, { useMemo, useState } from 'react';
import {
  ArrowDown,
  ArrowLeft,
  ArrowUp,
  Check,
  ChevronRight,
  Cloud,
  Database,
  Download,
  FileJson,
  Info,
  Keyboard,
  Layers,
  LayoutGrid,
  MessageSquareQuote,
  Palette,
  PlayCircle,
  Plus,
  Radio,
  RotateCcw,
  Search,
  Server,
  Sliders,
  Sparkles,
  Trash2,
  Upload,
} from 'lucide-react';
import type {
  AppearanceSubPageId,
  ArtistAvatarShape,
  ColorSpec,
  CustomImportedPreset,
  DspState,
  FontFamilyPref,
  HomeSectionLayout,
  HomeShortcutId,
  LibraryTileStyle,
  MotionStyle,
  NetworkSourceConfig,
  NowPlayingBg,
  NowPlayingStyle,
  PaletteStyle,
  SeekBarStyle,
  SettingsSectionMeta,
  SurfaceMaterial,
  SymfoniumParseResult,
  ThemeMode,
  TrackItem,
  UiProfile,
} from '../../types/celeste';
import {
  BUILT_IN_STYLE_PRESETS,
  COLOR_SWATCHES,
  SETTINGS_SECTIONS,
} from '../../data/presetsAndSeed';
import {
  BUNDLED_SYMFONIUM_FILES,
  DEFAULT_BLUR_EFFECT,
  DEFAULT_GLASS_EFFECT,
  DEFAULT_SOLID_EFFECT,
  exportToSymfoniumJson,
  parseAppearanceJson,
} from '../../utils/symfoniumParser';
import { getAudioSpecLine, getQualityTier } from '../../utils/libraryTaxonomy';

interface SettingsViewProps {
  profile: UiProfile;
  dsp: DspState;
  currentTrack: TrackItem;
  networkSources: NetworkSourceConfig[];
  customPresets: CustomImportedPreset[];
  onUpdateProfile: (patch: Partial<UiProfile>) => void;
  onResetProfile: () => void;
  onUpdateDsp: (next: DspState) => void;
  onAddNetworkSource: (src: NetworkSourceConfig) => void;
  onDeleteNetworkSource: (id: string) => void;
  onSaveCustomPreset: (preset: CustomImportedPreset) => void;
  onDeleteCustomPreset: (id: string) => void;
  onOpenDsp: () => void;
}

const SECTION_ICONS: Record<SettingsSectionMeta['id'], React.ComponentType<{ className?: string }>> = {
  interface: Palette,
  playback: Radio,
  lyrics: MessageSquareQuote,
  sources: Server,
  cache: Database,
  system: Keyboard,
  advanced: Info,
};

interface AppearanceSubMeta {
  id: AppearanceSubPageId;
  title: string;
  subtitle: string;
  keywords: string;
  icon: React.ComponentType<{ className?: string }>;
}

const APPEARANCE_SUBPAGES: AppearanceSubMeta[] = [
  {
    id: 'theme',
    title: '主题、配色与字体',
    subtitle: '明暗/纯黑、封面动态取色、调色板规范与字体族',
    keywords: '主题 配色 深色 浅色 AMOLED 纯黑 种子色 对比度 字体 Outfit IBM Plex',
    icon: Palette,
  },
  {
    id: 'materialMotion',
    title: '材质与 BiliPai 动效',
    subtitle: 'Material 3 实色、磨砂模糊、BiliPai 液态玻璃折射与弹簧手感',
    keywords: '材质 液态玻璃 磨砂 BiliPai 模糊 折射 高光 弹簧 果冻 动效 圆角',
    icon: Sparkles,
  },
  {
    id: 'navHome',
    title: '导航与首页编排',
    subtitle: '底栏形态、Symphi 悬浮双胶囊、快捷条与首页 7 区块',
    keywords: '导航 底栏 胶囊 双胶囊 首页 快捷 区块 3列 横向双排 导航轨',
    icon: Layers,
  },
  {
    id: 'libraryDetail',
    title: '媒体库与详情密度',
    subtitle: '竖屏 2/3 列网格、紧凑横条样式、头像形状与计数显示',
    keywords: '媒体库 竖屏 列数 磁贴 横条 头像 圆形 计数',
    icon: LayoutGrid,
  },
  {
    id: 'playerBar',
    title: '底栏与播放页样式',
    subtitle: '6 套播放页皮肤、5 种背景、4 种进度条与封面呼吸缩放',
    keywords: '播放页 进度条 波形 背景 封面 缩放 黑胶 Apple TIDAL Qobuz Samsung Spotie',
    icon: PlayCircle,
  },
  {
    id: 'lyrics',
    title: '歌词外观 (Symfonium v16)',
    subtitle: '字号字重、对齐与焦点位置、远行淡出、发光与翻译罗马音',
    keywords: '歌词 字号 字重 对齐 居中 发光 淡出 翻译 罗马音 悬浮',
    icon: MessageSquareQuote,
  },
  {
    id: 'jsonCenter',
    title: 'Symfonium JSON 导入导出中心',
    subtitle: '导入外部 .json、实时解析 7 份原配置并双向导出',
    keywords: 'JSON 导入 导出 Symfonium 配置 备份 预设 解析',
    icon: FileJson,
  },
];

const ALL_HOME_SHORTCUTS: { id: HomeShortcutId; label: string }[] = [
  { id: 'songmix', label: '随机混音' },
  { id: 'albummix', label: '专辑漫游' },
  { id: 'favorites', label: '我喜欢的' },
  { id: 'recent', label: '最近播放' },
  { id: 'hiRes', label: 'Hi-Res' },
  { id: 'queue', label: '播放队列' },
  { id: 'dsp', label: 'DSP 音效' },
  { id: 'search', label: '全局搜索' },
  { id: 'library', label: '媒体库' },
  { id: 'settings', label: '外观设置' },
];

export const SettingsView: React.FC<SettingsViewProps> = ({
  profile,
  dsp,
  currentTrack,
  networkSources,
  customPresets,
  onUpdateProfile,
  onResetProfile,
  onUpdateDsp,
  onAddNetworkSource,
  onDeleteNetworkSource,
  onSaveCustomPreset,
  onDeleteCustomPreset,
  onOpenDsp,
}) => {
  // Hierarchical navigation state:
  // Level 1: mobileCategory === null (desktop defaults right pane to desktopCategory)
  // Level 2: mobileCategory !== null, subPage === null
  // Level 3: mobileCategory === 'interface' && subPage !== null
  const [mobileCategory, setMobileCategory] = useState<SettingsSectionMeta['id'] | null>(null);
  const [desktopCategory, setDesktopCategory] = useState<SettingsSectionMeta['id']>('interface');
  const [subPage, setSubPage] = useState<AppearanceSubPageId | null>(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [toast, setToast] = useState('');

  // Symfonium JSON Import/Export Center state
  const [importJsonText, setImportJsonText] = useState('');
  const [parsePreview, setParsePreview] = useState<SymfoniumParseResult | null>(null);
  const [loadingBundledId, setLoadingBundledId] = useState<string | null>(null);

  // Network source form
  const [nsName, setNsName] = useState('');
  const [nsProto, setNsProto] = useState<'WEBDAV' | 'SUBSONIC' | 'JELLYFIN'>('WEBDAV');
  const [nsUrl, setNsUrl] = useState('https://');
  const [nsUser, setNsUser] = useState('');

  // System & Lyrics behavior toggles
  const [preferLocalLrc, setPreferLocalLrc] = useState(true);
  const [pauseOnUnplug, setPauseOnUnplug] = useState(true);
  const [lastFmEnabled, setLastFmEnabled] = useState(false);

  const showNotice = (msg: string) => {
    setToast(msg);
    window.setTimeout(() => setToast(''), 2800);
  };

  const openCategory = (cat: SettingsSectionMeta['id'], targetSub?: AppearanceSubPageId | null) => {
    setMobileCategory(cat);
    setDesktopCategory(cat);
    setSubPage(targetSub ?? null);
  };

  // Cross-level search results
  const searchHits = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return [];
    const hits: {
      key: string;
      title: string;
      breadcrumb: string;
      action: () => void;
    }[] = [];

    for (const sub of APPEARANCE_SUBPAGES) {
      if (`${sub.title} ${sub.subtitle} ${sub.keywords}`.toLowerCase().includes(q)) {
        hits.push({
          key: `sub_${sub.id}`,
          title: sub.title,
          breadcrumb: `自定义与外观 › ${sub.title}`,
          action: () => {
            openCategory('interface', sub.id);
            setSearchQuery('');
          },
        });
      }
    }
    for (const preset of BUILT_IN_STYLE_PRESETS) {
      if (`${preset.name} ${preset.subtitle} ${preset.surfaceTag}`.toLowerCase().includes(q)) {
        hits.push({
          key: `preset_${preset.id}`,
          title: `切换预设：${preset.name}`,
          breadcrumb: '自定义与外观 › 内置风格预设',
          action: () => {
            onUpdateProfile(preset.patch);
            showNotice(`已切换至「${preset.name}」`);
            openCategory('interface', null);
            setSearchQuery('');
          },
        });
      }
    }
    for (const sec of SETTINGS_SECTIONS) {
      if (`${sec.title} ${sec.description} ${sec.keywords}`.toLowerCase().includes(q)) {
        hits.push({
          key: `sec_${sec.id}`,
          title: sec.title,
          breadcrumb: `设置 › ${sec.title}`,
          action: () => {
            openCategory(sec.id, null);
            setSearchQuery('');
          },
        });
      }
    }
    return hits;
  }, [searchQuery, onUpdateProfile]);

  const downloadFile = (content: string, filename: string, notice: string) => {
    if (navigator.clipboard) {
      navigator.clipboard.writeText(content).catch(() => {});
    }
    const blob = new Blob([content], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    a.click();
    URL.revokeObjectURL(url);
    showNotice(notice);
  };

  const handleAnalyzeJson = (raw: string) => {
    setImportJsonText(raw);
    const res = parseAppearanceJson(raw);
    setParsePreview(res);
  };

  const handleApplyParsedJson = () => {
    if (!parsePreview || !parsePreview.ok) return;
    const customId = `custom_${Date.now()}`;
    onSaveCustomPreset({
      id: customId,
      name: parsePreview.name,
      sourceFormat: parsePreview.sourceFormat,
      appVersion: parsePreview.appVersion,
      swatch: parsePreview.swatch,
      importedAt: Date.now(),
      mappedCount: parsePreview.mappedModules.length,
      patch: { ...parsePreview.patch, activePresetId: customId },
    });
    onUpdateProfile({ ...parsePreview.patch, activePresetId: customId });
    showNotice(`已解析并应用「${parsePreview.name}」`);
  };

  const handleLoadBundledFile = async (id: string, url: string) => {
    setLoadingBundledId(id);
    try {
      const resp = await fetch(url);
      if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
      const text = await resp.text();
      handleAnalyzeJson(text);
    } catch {
      showNotice('读取内置 Symfonium JSON 文件失败');
    } finally {
      setLoadingBundledId(null);
    }
  };

  const handleMaterialChange = (mat: SurfaceMaterial) => {
    const eff =
      mat === 'liquidGlass'
        ? { ...DEFAULT_GLASS_EFFECT, cornerRadiusDp: profile.cornerRadius }
        : mat === 'frosted'
          ? { ...DEFAULT_BLUR_EFFECT, cornerRadiusDp: profile.cornerRadius }
          : { ...DEFAULT_SOLID_EFFECT, cornerRadiusDp: profile.cornerRadius };
    onUpdateProfile({
      surfaceMaterial: mat,
      navSurfaceEffect: eff,
      topBarSurfaceEffect: eff,
    });
  };

  const renderToggle = (label: string, checked: boolean, onChange: (v: boolean) => void, note?: string) => (
    <div className="flex min-h-[48px] items-center justify-between gap-4 py-1.5">
      <div className="min-w-0 flex-1">
        <div className="text-sm font-medium">{label}</div>
        {note && (
          <div className="text-xs leading-snug" style={{ color: 'var(--c-muted)' }}>
            {note}
          </div>
        )}
      </div>
      <button
        type="button"
        onClick={() => onChange(!checked)}
        className="celeste-jelly h-7 w-12 shrink-0 rounded-full p-0.5 transition-colors"
        style={{ backgroundColor: checked ? 'var(--c-accent)' : 'rgba(148,163,184,0.32)' }}
        aria-label={label}
      >
        <div
          className={`h-6 w-6 rounded-full bg-white shadow transition-transform ${
            checked ? 'translate-x-5' : 'translate-x-0'
          }`}
        />
      </button>
    </div>
  );

  // Render Level 3 Appearance Sub-Pages
  const renderAppearanceSubPage = (pageId: AppearanceSubPageId) => {
    if (pageId === 'theme') {
      return (
        <div className="celeste-drill-in flex flex-col gap-4">
          <div className="celeste-card flex flex-col gap-3.5 p-4">
            <div className="text-sm font-semibold">明暗模式与对比度</div>
            <div className="grid grid-cols-4 gap-2">
              {(
                [
                  { id: 'system', label: '系统' },
                  { id: 'light', label: '亮色' },
                  { id: 'dark', label: '暗色' },
                  { id: 'amoled', label: '纯黑' },
                ] as { id: ThemeMode; label: string }[]
              ).map((m) => {
                const active = profile.themeMode === m.id;
                return (
                  <button
                    key={m.id}
                    type="button"
                    onClick={() => onUpdateProfile({ themeMode: m.id })}
                    className="celeste-jelly flex h-10 items-center justify-center gap-1 rounded-xl border text-xs font-medium"
                    style={{
                      borderColor: active ? 'var(--c-accent)' : 'var(--c-border)',
                      backgroundColor: active ? 'var(--c-tonal)' : 'transparent',
                      color: active ? 'var(--c-tonal-fg)' : 'var(--c-fg)',
                    }}
                  >
                    {active && <Check className="h-3.5 w-3.5" />}
                    <span>{m.label}</span>
                  </button>
                );
              })}
            </div>

            {renderToggle(
              '播放页与全局封面动态取色',
              profile.colorSource === 'dynamicCover',
              (v) => onUpdateProfile({ colorSource: v ? 'dynamicCover' : 'customSeed' }),
              '映射 Symfonium theme.color.now.playing.style = dominant'
            )}
            {renderToggle('高对比度文字与边框', profile.highContrast, (v) =>
              onUpdateProfile({ highContrast: v })
            )}
          </div>

          <div className="celeste-card flex flex-col gap-3.5 p-4">
            <div className="text-sm font-semibold">主题种子色板</div>
            <div className="flex flex-wrap items-center gap-3">
              {COLOR_SWATCHES.map((sw) => {
                const active = profile.seedColor.toLowerCase() === sw.hex.toLowerCase();
                return (
                  <button
                    key={sw.hex}
                    type="button"
                    title={sw.name}
                    onClick={() =>
                      onUpdateProfile({
                        seedColor: sw.hex,
                        colorSource: 'customSeed',
                        customSchemeDark: undefined,
                      })
                    }
                    className="celeste-jelly flex h-9 w-9 items-center justify-center rounded-full"
                    style={{
                      backgroundColor: sw.hex,
                      boxShadow: active ? '0 0 0 3px var(--c-bg), 0 0 0 5px var(--c-accent)' : undefined,
                    }}
                  >
                    {active && <Check className="h-4 w-4 text-slate-950" />}
                  </button>
                );
              })}
            </div>

            <div className="pt-2">
              <div className="mb-2 text-xs" style={{ color: 'var(--c-muted)' }}>
                Material 3 调色板风格与规范
              </div>
              <div className="flex flex-wrap gap-2">
                {(['TonalSpot', 'Fidelity', 'Vibrant', 'Neutral', 'Monochrome'] as PaletteStyle[]).map((pal) => (
                  <button
                    key={pal}
                    type="button"
                    onClick={() => onUpdateProfile({ paletteStyle: pal })}
                    className="rounded-lg border px-3 py-1.5 text-xs font-medium"
                    style={{
                      borderColor: profile.paletteStyle === pal ? 'var(--c-accent)' : 'var(--c-border)',
                      backgroundColor: profile.paletteStyle === pal ? 'var(--c-tonal)' : 'transparent',
                    }}
                  >
                    {pal}
                  </button>
                ))}
                {(['SPEC_2025', 'SPEC_2021'] as ColorSpec[]).map((sp) => (
                  <button
                    key={sp}
                    type="button"
                    onClick={() => onUpdateProfile({ colorSpec: sp })}
                    className="font-mono-tabular rounded-lg border px-3 py-1.5 text-xs font-medium"
                    style={{
                      borderColor: profile.colorSpec === sp ? 'var(--c-accent)' : 'var(--c-border)',
                      backgroundColor: profile.colorSpec === sp ? 'var(--c-tonal)' : 'transparent',
                    }}
                  >
                    {sp}
                  </button>
                ))}
              </div>
            </div>

            <div className="pt-2">
              <div className="mb-2 text-xs" style={{ color: 'var(--c-muted)' }}>
                字体族偏好 (typography.custom)
              </div>
              <div className="flex flex-wrap gap-2">
                {(
                  [
                    { id: 'outfit', label: 'Outfit + Manrope (默认)' },
                    { id: 'ibmPlex', label: 'IBM Plex Sans (Stellar)' },
                    { id: 'system', label: '系统原生无衬线' },
                  ] as { id: FontFamilyPref; label: string }[]
                ).map((f) => (
                  <button
                    key={f.id}
                    type="button"
                    onClick={() => onUpdateProfile({ fontFamily: f.id })}
                    className="rounded-lg border px-3 py-1.5 text-xs font-medium"
                    style={{
                      borderColor: profile.fontFamily === f.id ? 'var(--c-accent)' : 'var(--c-border)',
                      backgroundColor: profile.fontFamily === f.id ? 'var(--c-tonal)' : 'transparent',
                    }}
                  >
                    {f.label}
                  </button>
                ))}
              </div>
            </div>
          </div>
        </div>
      );
    }

    if (pageId === 'materialMotion') {
      const eff = profile.navSurfaceEffect;
      const updateEff = (patch: Partial<typeof eff>) => {
        const next = { ...eff, ...patch };
        onUpdateProfile({ navSurfaceEffect: next, topBarSurfaceEffect: next });
      };
      return (
        <div className="celeste-drill-in flex flex-col gap-4">
          <div className="celeste-card flex flex-col gap-3.5 p-4">
            <div className="text-sm font-semibold">表面材质引擎（默认 Material 3，可切 BiliPai 液态玻璃）</div>
            <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
              {(
                [
                  { id: 'solid', title: 'Material 3 实色', desc: '默认清爽色调表面，清晰省电' },
                  { id: 'frosted', title: '录音室磨砂 BLUR', desc: 'Symfonium 模糊背板与柔和颗粒' },
                  { id: 'liquidGlass', title: 'BiliPai 液态玻璃', desc: '高饱和折射 + 菲涅尔顶部镜面高光' },
                ] as { id: SurfaceMaterial; title: string; desc: string }[]
              ).map((m) => {
                const active = profile.surfaceMaterial === m.id;
                return (
                  <button
                    key={m.id}
                    type="button"
                    onClick={() => handleMaterialChange(m.id)}
                    className="celeste-jelly flex flex-col gap-1 rounded-xl border p-3 text-left"
                    style={{
                      borderColor: active ? 'var(--c-accent)' : 'var(--c-border)',
                      backgroundColor: active ? 'var(--c-tonal)' : 'transparent',
                    }}
                  >
                    <span className="text-xs font-semibold">{m.title}</span>
                    <span className="text-[11px]" style={{ color: 'var(--c-muted)' }}>
                      {m.desc}
                    </span>
                  </button>
                );
              })}
            </div>

            {profile.surfaceMaterial !== 'solid' && (
              <div className="flex flex-col gap-3 border-t pt-3" style={{ borderColor: 'var(--c-border)' }}>
                <div className="flex items-center gap-3">
                  <span className="w-24 text-xs" style={{ color: 'var(--c-muted)' }}>
                    背板模糊半径
                  </span>
                  <span className="font-mono-tabular w-10 text-xs font-semibold">{eff.blurRadiusDp}px</span>
                  <input
                    type="range"
                    min={8}
                    max={40}
                    value={eff.blurRadiusDp}
                    onChange={(e) => updateEff({ blurRadiusDp: Number(e.target.value) })}
                    className="celeste-slider flex-1"
                  />
                </div>
                <div className="flex items-center gap-3">
                  <span className="w-24 text-xs" style={{ color: 'var(--c-muted)' }}>
                    玻璃折射饱和度
                  </span>
                  <span className="font-mono-tabular w-10 text-xs font-semibold">{eff.saturationPercent}%</span>
                  <input
                    type="range"
                    min={100}
                    max={200}
                    value={eff.saturationPercent}
                    onChange={(e) => updateEff({ saturationPercent: Number(e.target.value) })}
                    className="celeste-slider flex-1"
                  />
                </div>
                {profile.surfaceMaterial === 'liquidGlass' && (
                  <div className="flex items-center gap-3">
                    <span className="w-24 text-xs" style={{ color: 'var(--c-muted)' }}>
                      镜面边缘高光
                    </span>
                    <span className="font-mono-tabular w-10 text-xs font-semibold">{eff.highlightsPercent}%</span>
                    <input
                      type="range"
                      min={10}
                      max={90}
                      value={eff.highlightsPercent}
                      onChange={(e) => updateEff({ highlightsPercent: Number(e.target.value) })}
                      className="celeste-slider flex-1"
                    />
                  </div>
                )}
              </div>
            )}
          </div>

          <div className="celeste-card flex flex-col gap-3.5 p-4">
            <div className="text-sm font-semibold">动效物理曲线与全局圆角</div>
            <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
              {(
                [
                  { id: 'material', title: 'Material 3 缓动', desc: '默认克制顺滑的强调缓动' },
                  { id: 'biliSpring', title: 'BiliPai 弹簧果冻', desc: '回弹微超调 + 果冻按压与胶囊滑块' },
                  { id: 'reduced', title: '减弱动效', desc: '极简零弹性瞬时反馈' },
                ] as { id: MotionStyle; title: string; desc: string }[]
              ).map((mo) => {
                const active = profile.motionStyle === mo.id;
                return (
                  <button
                    key={mo.id}
                    type="button"
                    onClick={() =>
                      onUpdateProfile({
                        motionStyle: mo.id,
                        reducedMotion: mo.id === 'reduced',
                      })
                    }
                    className="celeste-jelly flex flex-col gap-1 rounded-xl border p-3 text-left"
                    style={{
                      borderColor: active ? 'var(--c-accent)' : 'var(--c-border)',
                      backgroundColor: active ? 'var(--c-tonal)' : 'transparent',
                    }}
                  >
                    <span className="text-xs font-semibold">{mo.title}</span>
                    <span className="text-[11px]" style={{ color: 'var(--c-muted)' }}>
                      {mo.desc}
                    </span>
                  </button>
                );
              })}
            </div>

            <div className="flex items-center gap-3 pt-1">
              <span className="w-24 text-xs" style={{ color: 'var(--c-muted)' }}>
                全局圆角半径
              </span>
              <span className="font-mono-tabular w-10 text-xs font-semibold">{profile.cornerRadius}dp</span>
              <input
                type="range"
                min={4}
                max={24}
                step={1}
                value={profile.cornerRadius}
                onChange={(e) => onUpdateProfile({ cornerRadius: Number(e.target.value) })}
                className="celeste-slider flex-1"
              />
            </div>
          </div>
        </div>
      );
    }

    if (pageId === 'navHome') {
      return (
        <div className="celeste-drill-in flex flex-col gap-4">
          <div className="celeste-card flex flex-col gap-1.5 p-4">
            <div className="mb-1 text-sm font-semibold">导航栏形态</div>
            {renderToggle(
              'Symphi 悬浮双胶囊模式',
              profile.floatingDoubleCapsule,
              (v) => onUpdateProfile({ floatingDoubleCapsule: v }),
              '竖屏底栏与迷你播控条变为悬浮双圆角胶囊（mapping: navigation.inverted.position）'
            )}
            {renderToggle(
              '滑动胶囊选中指示器',
              profile.navIndicatorPill,
              (v) => onUpdateProfile({ navIndicatorPill: v }),
              '底部导航激活项带 BiliPai / Material 3 滑动指示胶囊'
            )}
            {renderToggle(
              '紧凑高度底栏',
              profile.bottomNavCompact,
              (v) => onUpdateProfile({ bottomNavCompact: v }),
              '隐藏文字标签或压低底栏高度以留出更多竖屏内容区'
            )}
            {renderToggle(
              '宽屏导航轨置于右侧',
              profile.navRailOnRight,
              (v) => onUpdateProfile({ navRailOnRight: v })
            )}
          </div>

          <div className="celeste-card flex flex-col gap-3 p-4">
            <div className="text-sm font-semibold">首页横向快捷入口条</div>
            <div className="flex flex-wrap gap-2">
              {ALL_HOME_SHORTCUTS.map((sc) => {
                const active = profile.homeShortcuts.includes(sc.id);
                return (
                  <button
                    key={sc.id}
                    type="button"
                    onClick={() => {
                      const next = active
                        ? profile.homeShortcuts.filter((x) => x !== sc.id)
                        : [...profile.homeShortcuts, sc.id];
                      onUpdateProfile({ homeShortcuts: next });
                    }}
                    className="celeste-jelly inline-flex h-9 items-center gap-1.5 rounded-lg border px-3 text-xs font-medium"
                    style={{
                      borderColor: active ? 'var(--c-accent)' : 'var(--c-border)',
                      backgroundColor: active ? 'var(--c-tonal)' : 'transparent',
                    }}
                  >
                    {active && <Check className="h-3.5 w-3.5" />}
                    <span>{sc.label}</span>
                  </button>
                );
              })}
            </div>
          </div>

          <div className="celeste-card flex flex-col gap-3 p-4">
            <div className="text-sm font-semibold">首页 7 区块显隐、顺序与版式</div>
            <div className="divide-y" style={{ borderColor: 'var(--c-border)' }}>
              {profile.homeSections.map((sec, idx) => (
                <div key={sec.id} className="flex flex-wrap items-center justify-between gap-2.5 py-2.5">
                  <label className="flex cursor-pointer items-center gap-2.5">
                    <input
                      type="checkbox"
                      checked={sec.enabled}
                      onChange={(e) => {
                        const next = profile.homeSections.map((s) =>
                          s.id === sec.id ? { ...s, enabled: e.target.checked } : s
                        );
                        onUpdateProfile({ homeSections: next });
                      }}
                      className="h-4 w-4 accent-[var(--c-accent)]"
                    />
                    <span className="text-sm font-medium">{sec.title}</span>
                  </label>
                  <div className="flex items-center gap-1.5">
                    <select
                      value={sec.layout}
                      onChange={(e) => {
                        const next = profile.homeSections.map((s) =>
                          s.id === sec.id
                            ? { ...s, layout: e.target.value as HomeSectionLayout }
                            : s
                        );
                        onUpdateProfile({ homeSections: next });
                      }}
                      className="h-8 rounded-lg border bg-black/25 px-2 text-xs outline-none"
                      style={{ borderColor: 'var(--c-border)', color: 'var(--c-fg)' }}
                    >
                      <option value="grid3">竖屏 3 列紧凑墙</option>
                      <option value="compactDoubleRow">横向双排混排</option>
                      <option value="bigCard">2 列大封面墙</option>
                      <option value="banner">沉浸横幅</option>
                      <option value="strip">双列紧凑横条</option>
                      <option value="list">单列紧凑列表</option>
                    </select>
                    <button
                      type="button"
                      disabled={idx === 0}
                      onClick={() => {
                        const copy = [...profile.homeSections];
                        [copy[idx - 1], copy[idx]] = [copy[idx], copy[idx - 1]];
                        onUpdateProfile({ homeSections: copy });
                      }}
                      className="flex h-8 w-8 items-center justify-center rounded-lg hover:bg-white/10 disabled:opacity-30"
                      aria-label="上移"
                    >
                      <ArrowUp className="h-3.5 w-3.5" />
                    </button>
                    <button
                      type="button"
                      disabled={idx === profile.homeSections.length - 1}
                      onClick={() => {
                        const copy = [...profile.homeSections];
                        [copy[idx + 1], copy[idx]] = [copy[idx], copy[idx + 1]];
                        onUpdateProfile({ homeSections: copy });
                      }}
                      className="flex h-8 w-8 items-center justify-center rounded-lg hover:bg-white/10 disabled:opacity-30"
                      aria-label="下移"
                    >
                      <ArrowDown className="h-3.5 w-3.5" />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      );
    }

    if (pageId === 'libraryDetail') {
      return (
        <div className="celeste-drill-in celeste-card flex flex-col gap-4 p-4">
          <div className="flex flex-col gap-2">
            <span className="text-xs font-medium" style={{ color: 'var(--c-muted)' }}>
              竖屏媒体库分类呈现方式
            </span>
            <div className="flex flex-wrap gap-2">
              {(
                [
                  { id: 'compactRow', label: '双列紧凑横条（高密度推荐）' },
                  { id: 'tile', label: '多列图标磁贴网格' },
                ] as { id: LibraryTileStyle; label: string }[]
              ).map((st) => (
                <button
                  key={st.id}
                  type="button"
                  onClick={() => onUpdateProfile({ libraryTileStyle: st.id })}
                  className="rounded-lg border px-3 py-2 text-xs font-medium"
                  style={{
                    borderColor: profile.libraryTileStyle === st.id ? 'var(--c-accent)' : 'var(--c-border)',
                    backgroundColor: profile.libraryTileStyle === st.id ? 'var(--c-tonal)' : 'transparent',
                  }}
                >
                  {st.label}
                </button>
              ))}
            </div>
          </div>

          <div className="flex flex-wrap gap-6">
            <div className="flex flex-col gap-2">
              <span className="text-xs font-medium" style={{ color: 'var(--c-muted)' }}>
                竖屏磁贴列数
              </span>
              <div className="flex gap-2">
                {([2, 3] as const).map((cols) => (
                  <button
                    key={cols}
                    type="button"
                    onClick={() => onUpdateProfile({ libraryPortraitCols: cols })}
                    className="rounded-lg border px-3.5 py-1.5 text-xs font-medium"
                    style={{
                      borderColor: profile.libraryPortraitCols === cols ? 'var(--c-accent)' : 'var(--c-border)',
                      backgroundColor: profile.libraryPortraitCols === cols ? 'var(--c-tonal)' : 'transparent',
                    }}
                  >
                    {cols} 列
                  </button>
                ))}
              </div>
            </div>

            <div className="flex flex-col gap-2">
              <span className="text-xs font-medium" style={{ color: 'var(--c-muted)' }}>
                横屏/桌面列数
              </span>
              <div className="flex gap-2">
                {([4, 5, 6] as const).map((cols) => (
                  <button
                    key={cols}
                    type="button"
                    onClick={() => onUpdateProfile({ libraryLandscapeCols: cols })}
                    className="rounded-lg border px-3.5 py-1.5 text-xs font-medium"
                    style={{
                      borderColor: profile.libraryLandscapeCols === cols ? 'var(--c-accent)' : 'var(--c-border)',
                      backgroundColor: profile.libraryLandscapeCols === cols ? 'var(--c-tonal)' : 'transparent',
                    }}
                  >
                    {cols} 列
                  </button>
                ))}
              </div>
            </div>
          </div>

          <div className="flex flex-col gap-2">
            <span className="text-xs font-medium" style={{ color: 'var(--c-muted)' }}>
              艺术家头像形状
            </span>
            <div className="flex flex-wrap gap-2">
              {(
                [
                  { id: 'circle', label: '正圆' },
                  { id: 'squircle', label: '超椭圆' },
                  { id: 'rounded', label: '圆角方形' },
                  { id: 'square', label: '硬朗方形' },
                ] as { id: ArtistAvatarShape; label: string }[]
              ).map((sh) => (
                <button
                  key={sh.id}
                  type="button"
                  onClick={() => onUpdateProfile({ artistAvatarShape: sh.id })}
                  className="rounded-lg border px-3 py-1.5 text-xs font-medium"
                  style={{
                    borderColor: profile.artistAvatarShape === sh.id ? 'var(--c-accent)' : 'var(--c-border)',
                    backgroundColor: profile.artistAvatarShape === sh.id ? 'var(--c-tonal)' : 'transparent',
                  }}
                >
                  {sh.label}
                </button>
              ))}
            </div>
          </div>

          {renderToggle('在媒体库分类中显示项目数量', profile.showItemCounts, (v) =>
            onUpdateProfile({ showItemCounts: v })
          )}
        </div>
      );
    }

    if (pageId === 'playerBar') {
      return (
        <div className="celeste-drill-in celeste-card flex flex-col gap-4 p-4">
          <div className="flex flex-col gap-2">
            <span className="text-xs font-medium" style={{ color: 'var(--c-muted)' }}>
              正在播放页皮肤（7 套 Symfonium 风格）
            </span>
            <div className="flex flex-wrap gap-2">
              {(
                [
                  { id: 'appleMusic', label: 'Apple Music 沉浸' },
                  { id: 'qobuz', label: 'Qobuz 录音室' },
                  { id: 'symphi', label: 'Symphi 双胶囊' },
                  { id: 'samsungMusic', label: 'Samsung 光晕' },
                  { id: 'stellarMaterial', label: 'Stellar M3' },
                  { id: 'spotie', label: 'Spotie 翡翠' },
                  { id: 'tidal', label: 'TIDAL 纯黑 HiFi' },
                ] as { id: NowPlayingStyle; label: string }[]
              ).map((st) => (
                <button
                  key={st.id}
                  type="button"
                  onClick={() => onUpdateProfile({ nowPlayingStyle: st.id })}
                  className="rounded-lg border px-3 py-1.5 text-xs font-medium"
                  style={{
                    borderColor: profile.nowPlayingStyle === st.id ? 'var(--c-accent)' : 'var(--c-border)',
                    backgroundColor: profile.nowPlayingStyle === st.id ? 'var(--c-tonal)' : 'transparent',
                  }}
                >
                  {st.label}
                </button>
              ))}
            </div>
          </div>

          <div className="flex flex-col gap-2">
            <span className="text-xs font-medium" style={{ color: 'var(--c-muted)' }}>
              进度条样式（4 种）
            </span>
            <div className="flex flex-wrap gap-2">
              {(
                [
                  { id: 'waveform', label: '波形柱' },
                  { id: 'thickCapsule', label: '厚胶囊' },
                  { id: 'wave', label: '正弦波浪' },
                  { id: 'basic', label: '极简细线' },
                ] as { id: SeekBarStyle; label: string }[]
              ).map((sb) => (
                <button
                  key={sb.id}
                  type="button"
                  onClick={() => onUpdateProfile({ seekBarStyle: sb.id })}
                  className="rounded-lg border px-3 py-1.5 text-xs font-medium"
                  style={{
                    borderColor: profile.seekBarStyle === sb.id ? 'var(--c-accent)' : 'var(--c-border)',
                    backgroundColor: profile.seekBarStyle === sb.id ? 'var(--c-tonal)' : 'transparent',
                  }}
                >
                  {sb.label}
                </button>
              ))}
            </div>
          </div>

          <div className="flex flex-col gap-2">
            <span className="text-xs font-medium" style={{ color: 'var(--c-muted)' }}>
              背景渲染模式（5 种）
            </span>
            <div className="flex flex-wrap gap-2">
              {(
                [
                  { id: 'coverBlur', label: '封面高斯模糊' },
                  { id: 'pureBlack', label: '纯黑 AMOLED' },
                  { id: 'topGradient', label: '顶部色晕渐变' },
                  { id: 'flatAccent', label: '扁平主色' },
                  { id: 'glow', label: '径向光晕' },
                ] as { id: NowPlayingBg; label: string }[]
              ).map((bg) => (
                <button
                  key={bg.id}
                  type="button"
                  onClick={() => onUpdateProfile({ nowPlayingBg: bg.id })}
                  className="rounded-lg border px-3 py-1.5 text-xs font-medium"
                  style={{
                    borderColor: profile.nowPlayingBg === bg.id ? 'var(--c-accent)' : 'var(--c-border)',
                    backgroundColor: profile.nowPlayingBg === bg.id ? 'var(--c-tonal)' : 'transparent',
                  }}
                >
                  {bg.label}
                </button>
              ))}
            </div>
          </div>

          <div className="flex items-center gap-3">
            <span className="w-28 text-xs" style={{ color: 'var(--c-muted)' }}>
              播放封面呼吸缩放
            </span>
            <span className="font-mono-tabular w-11 text-xs font-semibold">{profile.coverPlayingScale}%</span>
            <input
              type="range"
              min={96}
              max={112}
              value={profile.coverPlayingScale}
              onChange={(e) => onUpdateProfile({ coverPlayingScale: Number(e.target.value) })}
              className="celeste-slider flex-1"
            />
          </div>

          {renderToggle('黑胶旋转唱片封面', profile.vinylDiscCover, (v) =>
            onUpdateProfile({ vinylDiscCover: v })
          )}
        </div>
      );
    }

    if (pageId === 'lyrics') {
      return (
        <div className="celeste-drill-in celeste-card flex flex-col gap-4 p-4">
          <div className="flex items-center gap-3">
            <span className="w-24 text-xs" style={{ color: 'var(--c-muted)' }}>
              主歌词字号
            </span>
            <span className="font-mono-tabular w-10 text-xs font-semibold">{profile.lyricsFontSize}px</span>
            <input
              type="range"
              min={16}
              max={34}
              value={profile.lyricsFontSize}
              onChange={(e) => onUpdateProfile({ lyricsFontSize: Number(e.target.value) })}
              className="celeste-slider flex-1"
            />
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <span className="mr-1 text-xs" style={{ color: 'var(--c-muted)' }}>
              字重：
            </span>
            {([500, 600, 700, 800] as const).map((wt) => (
              <button
                key={wt}
                type="button"
                onClick={() => onUpdateProfile({ lyricsFontWeight: wt })}
                className="font-mono-tabular rounded-lg border px-3 py-1.5 text-xs font-medium"
                style={{
                  borderColor: profile.lyricsFontWeight === wt ? 'var(--c-accent)' : 'var(--c-border)',
                  backgroundColor: profile.lyricsFontWeight === wt ? 'var(--c-tonal)' : 'transparent',
                }}
              >
                {wt}
              </button>
            ))}
          </div>

          <div className="flex flex-wrap gap-2">
            {(['left', 'center'] as const).map((al) => (
              <button
                key={al}
                type="button"
                onClick={() => onUpdateProfile({ lyricsAlign: al })}
                className="rounded-lg border px-3 py-1.5 text-xs font-medium"
                style={{
                  borderColor: profile.lyricsAlign === al ? 'var(--c-accent)' : 'var(--c-border)',
                  backgroundColor: profile.lyricsAlign === al ? 'var(--c-tonal)' : 'transparent',
                }}
              >
                {al === 'left' ? '左对齐 (Apple / TIDAL)' : '居中对齐 (Qobuz / Samsung)'}
              </button>
            ))}
          </div>

          {renderToggle('远行渐隐淡出 (fadeDistantLines)', profile.lyricsFadeDistant, (v) =>
            onUpdateProfile({ lyricsFadeDistant: v })
          )}
          {renderToggle('高亮长音节发光 (glowLongSyllables)', profile.lyricsGlowActive, (v) =>
            onUpdateProfile({ lyricsGlowActive: v })
          )}
          {renderToggle('显示双语翻译歌词', profile.showTranslation, (v) =>
            onUpdateProfile({ showTranslation: v })
          )}
          {renderToggle('显示日/韩文罗马音 (.romaji.lrc)', profile.showRomaji, (v) =>
            onUpdateProfile({ showRomaji: v })
          )}
          {renderToggle(
            '启用悬浮桌面歌词条',
            profile.floatingLyricsEnabled,
            (v) => onUpdateProfile({ floatingLyricsEnabled: v })
          )}
        </div>
      );
    }

    // jsonCenter: Full Symfonium v14-v16 + Celeste JSON Import & Export Engine
    return (
      <div className="celeste-drill-in flex flex-col gap-4">
        <div className="celeste-card flex flex-col gap-3 p-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <div className="text-sm font-semibold">导入 Symfonium 或 Celeste 外观 JSON</div>
              <div className="text-xs" style={{ color: 'var(--c-muted)' }}>
                完整支持 Symfonium v14–v16 嵌套 style (a / i / d)、ARGB 色彩、BLUR/GLASS 材质、NP v0/v1 与 Lyrics v15/v16
              </div>
            </div>
            <label
              className="celeste-jelly inline-flex h-9 cursor-pointer items-center gap-1.5 rounded-full px-4 text-xs font-semibold"
              style={{ backgroundColor: 'var(--c-accent)', color: 'var(--c-accent-fg)' }}
            >
              <Upload className="h-3.5 w-3.5" />
              <span>选择 .json 文件</span>
              <input
                type="file"
                accept=".json,application/json"
                className="hidden"
                onChange={(e) => {
                  const file = e.target.files?.[0];
                  if (!file) return;
                  const reader = new FileReader();
                  reader.onload = () => handleAnalyzeJson(String(reader.result ?? ''));
                  reader.readAsText(file);
                }}
              />
            </label>
          </div>

          <textarea
            rows={5}
            value={importJsonText}
            onChange={(e) => handleAnalyzeJson(e.target.value)}
            placeholder="在此粘贴 Symfonium full_application_style_*.json 或 Celeste 导出的 JSON..."
            className="font-mono-tabular w-full rounded-xl border bg-black/25 p-3 text-xs outline-none"
            style={{ borderColor: 'var(--c-border)' }}
          />

          {/* Parse Diagnostics Card */}
          {parsePreview && (
            <div
              className="rounded-xl border p-3.5 text-xs"
              style={{
                borderColor: parsePreview.ok ? 'var(--c-accent)' : '#f43f5e',
                backgroundColor: 'rgba(255,255,255,0.03)',
              }}
            >
              {parsePreview.ok ? (
                <div className="flex flex-col gap-2">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="flex items-center gap-2">
                      <span
                        className="h-3.5 w-3.5 rounded-full"
                        style={{ backgroundColor: parsePreview.swatch }}
                      />
                      <span className="font-semibold">{parsePreview.name}</span>
                      <span style={{ color: 'var(--c-muted)' }}>
                        {parsePreview.sourceFormat === 'symfonium'
                          ? `Symfonium${parsePreview.appVersion ? ` v${parsePreview.appVersion}` : ''}`
                          : 'Celeste 原生'}
                      </span>
                    </div>
                    <button
                      type="button"
                      onClick={handleApplyParsedJson}
                      className="celeste-jelly rounded-full px-4 py-1.5 text-xs font-semibold"
                      style={{ backgroundColor: 'var(--c-accent)', color: 'var(--c-accent-fg)' }}
                    >
                      保存并立即应用
                    </button>
                  </div>
                  <div style={{ color: 'var(--c-muted)' }}>
                    已解析模块：{parsePreview.mappedModules.join(' · ')}
                  </div>
                  {parsePreview.warnings.length > 0 && (
                    <div className="text-amber-300/90">{parsePreview.warnings.join('；')}</div>
                  )}
                </div>
              ) : (
                <div className="text-rose-400">{parsePreview.error}</div>
              )}
            </div>
          )}
        </div>

        {/* One-Click Load & Inspect the 7 Real Uploaded Symfonium JSON Files */}
        <div className="celeste-card flex flex-col gap-3 p-4">
          <div className="text-sm font-semibold">直接加载已上传的 7 份 Symfonium 原文件实时解析</div>
          <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
            {BUNDLED_SYMFONIUM_FILES.map((file) => (
              <button
                key={file.id}
                type="button"
                disabled={loadingBundledId === file.id}
                onClick={() => handleLoadBundledFile(file.id, file.url)}
                className="celeste-jelly flex items-center justify-between gap-2 rounded-xl border px-3.5 py-2.5 text-left transition-colors hover:bg-white/5"
                style={{ borderColor: 'var(--c-border)' }}
              >
                <div className="min-w-0">
                  <div className="truncate text-xs font-semibold">{file.name}</div>
                  <div className="font-mono-tabular truncate text-[11px]" style={{ color: 'var(--c-muted)' }}>
                    {file.version}
                  </div>
                </div>
                <span className="shrink-0 text-[11px] font-medium" style={{ color: 'var(--c-accent)' }}>
                  {loadingBundledId === file.id ? '解析中...' : '载入解析'}
                </span>
              </button>
            ))}
          </div>
        </div>

        {/* Bidirectional Export */}
        <div className="celeste-card flex flex-wrap items-center gap-2.5 p-4">
          <button
            type="button"
            onClick={() =>
              downloadFile(
                JSON.stringify(profile, null, 2),
                'celeste-appearance-profile.json',
                '已导出 Celeste 原生外观 JSON 并复制到剪贴板'
              )
            }
            className="celeste-jelly inline-flex h-10 items-center gap-2 rounded-full px-4 text-xs font-semibold"
            style={{ backgroundColor: 'var(--c-accent)', color: 'var(--c-accent-fg)' }}
          >
            <Download className="h-3.5 w-3.5" />
            <span>导出 Celeste JSON</span>
          </button>
          <button
            type="button"
            onClick={() =>
              downloadFile(
                exportToSymfoniumJson(profile),
                'celeste_symfonium_v16_style.json',
                '已导出 Symfonium v16 兼容全应用样式 JSON'
              )
            }
            className="celeste-jelly inline-flex h-10 items-center gap-2 rounded-full px-4 text-xs font-semibold"
            style={{ backgroundColor: 'var(--c-tonal)', color: 'var(--c-tonal-fg)' }}
          >
            <FileJson className="h-3.5 w-3.5" />
            <span>导出 Symfonium v16 兼容包</span>
          </button>
          <button
            type="button"
            onClick={() => {
              onResetProfile();
              showNotice('已恢复默认 Material 3 外观配置');
            }}
            className="celeste-jelly ml-auto inline-flex h-10 items-center gap-1.5 rounded-full border px-3.5 text-xs font-medium"
            style={{ borderColor: 'var(--c-border)', color: 'var(--c-muted)' }}
          >
            <RotateCcw className="h-3.5 w-3.5" />
            <span>恢复默认</span>
          </button>
        </div>
      </div>
    );
  };

  // Render Level 2 Detail Content for any category
  const renderCategoryContent = (cat: SettingsSectionMeta['id']) => {
    if (cat === 'interface') {
      if (subPage) {
        return renderAppearanceSubPage(subPage);
      }
      return (
        <div className="celeste-drill-in flex flex-col gap-5">
          {/* Quick Actions */}
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="text-xs font-semibold" style={{ color: 'var(--c-muted)' }}>
              内置风格预设（Material 3 默认 + 7 套 Symfonium 真实映射）
            </span>
            <button
              type="button"
              onClick={() => setSubPage('jsonCenter')}
              className="inline-flex items-center gap-1.5 text-xs font-semibold"
              style={{ color: 'var(--c-accent)' }}
            >
              <FileJson className="h-3.5 w-3.5" />
              <span>导入 / 导出 JSON</span>
            </button>
          </div>

          {/* 8 Built-in Style Presets Cards */}
          <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
            {BUILT_IN_STYLE_PRESETS.map((preset) => {
              const active = profile.activePresetId === preset.id;
              return (
                <button
                  key={preset.id}
                  type="button"
                  onClick={() => {
                    onUpdateProfile({
                      customSchemeDark: undefined,
                      customSchemeLight: undefined,
                      ...preset.patch,
                    });
                    showNotice(`已切换至「${preset.name}」`);
                  }}
                  className="celeste-card celeste-card-interactive celeste-jelly flex items-center gap-3 p-3.5 text-left"
                  style={{
                    borderColor: active ? 'var(--c-accent)' : 'var(--c-border)',
                  }}
                >
                  <span
                    className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full shadow"
                    style={{ backgroundColor: preset.swatch }}
                  >
                    {active && <Check className="h-4 w-4 text-slate-950" />}
                  </span>
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center justify-between gap-2">
                      <span className="truncate text-xs font-semibold">{preset.name}</span>
                      <span className="shrink-0 text-[10px]" style={{ color: 'var(--c-accent)' }}>
                        {preset.surfaceTag}
                      </span>
                    </div>
                    <div className="mt-0.5 truncate text-[11px]" style={{ color: 'var(--c-muted)' }}>
                      {preset.subtitle}
                    </div>
                  </div>
                </button>
              );
            })}
          </div>

          {/* Saved Custom Imported Presets */}
          {customPresets.length > 0 && (
            <div className="flex flex-col gap-2">
              <span className="text-xs font-semibold" style={{ color: 'var(--c-muted)' }}>
                已导入的自定义方案 ({customPresets.length})
              </span>
              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                {customPresets.map((cp) => {
                  const active = profile.activePresetId === cp.id;
                  return (
                    <div
                      key={cp.id}
                      className="celeste-card flex items-center gap-2.5 p-3"
                      style={{ borderColor: active ? 'var(--c-accent)' : 'var(--c-border)' }}
                    >
                      <button
                        type="button"
                        onClick={() => {
                          onUpdateProfile(cp.patch);
                          showNotice(`已应用导入方案「${cp.name}」`);
                        }}
                        className="flex min-w-0 flex-1 items-center gap-2.5 text-left"
                      >
                        <span
                          className="h-6 w-6 shrink-0 rounded-full"
                          style={{ backgroundColor: cp.swatch }}
                        />
                        <div className="min-w-0">
                          <div className="truncate text-xs font-semibold">{cp.name}</div>
                          <div className="truncate text-[10px]" style={{ color: 'var(--c-muted)' }}>
                            {cp.sourceFormat === 'symfonium' ? 'Symfonium JSON' : 'Celeste JSON'} · 映射 {cp.mappedCount} 项
                          </div>
                        </div>
                      </button>
                      <button
                        type="button"
                        onClick={() => onDeleteCustomPreset(cp.id)}
                        className="flex h-8 w-8 items-center justify-center rounded-full hover:bg-white/10"
                        style={{ color: 'var(--c-muted)' }}
                        aria-label="删除导入方案"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  );
                })}
              </div>
            </div>
          )}

          {/* Level-3 Hierarchical Appearance Drill-Down Directory */}
          <div className="flex flex-col gap-2">
            <span className="text-xs font-semibold" style={{ color: 'var(--c-muted)' }}>
              分项精细定制（点击进入下一级）
            </span>
            <div className="celeste-card divide-y overflow-hidden" style={{ borderColor: 'var(--c-border)' }}>
              {APPEARANCE_SUBPAGES.map((sub) => {
                const Icon = sub.icon;
                return (
                  <button
                    key={sub.id}
                    type="button"
                    onClick={() => setSubPage(sub.id)}
                    className="celeste-jelly flex min-h-[58px] w-full items-center gap-3.5 px-4 py-3 text-left transition-colors hover:bg-white/5"
                  >
                    <div
                      className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl"
                      style={{ backgroundColor: 'var(--c-tonal)', color: 'var(--c-tonal-fg)' }}
                    >
                      <Icon className="h-4.5 w-4.5" />
                    </div>
                    <div className="min-w-0 flex-1">
                      <div className="text-sm font-semibold">{sub.title}</div>
                      <div className="truncate text-xs" style={{ color: 'var(--c-muted)' }}>
                        {sub.subtitle}
                      </div>
                    </div>
                    <ChevronRight className="h-4 w-4 shrink-0" style={{ color: 'var(--c-muted)' }} />
                  </button>
                );
              })}
            </div>
          </div>
        </div>
      );
    }

    if (cat === 'playback') {
      return (
        <div className="celeste-drill-in flex flex-col gap-4">
          <div className="celeste-card flex flex-col gap-3 p-4">
            <div className="text-sm font-semibold">实时音频信号链路</div>
            <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-4">
              {[
                { step: '1. 音频源', val: getAudioSpecLine(currentTrack) },
                { step: '2. 音质分级', val: getQualityTier(currentTrack) },
                {
                  step: '3. DSP 处理',
                  val: dsp.masterEnabled ? `FluidEQ (${dsp.preampDb} dB)` : '直通旁路',
                },
                {
                  step: '4. 输出适配层',
                  val:
                    dsp.outputMode === 'system'
                      ? '系统标准输出'
                      : dsp.outputMode === 'usbDacPending'
                        ? 'USB DAC（待适配）'
                        : 'Bit-Perfect（待适配）',
                },
              ].map((node) => (
                <div key={node.step} className="rounded-xl bg-white/5 p-3">
                  <div className="text-[11px]" style={{ color: 'var(--c-muted)' }}>
                    {node.step}
                  </div>
                  <div className="font-mono-tabular mt-1 text-xs font-semibold">{node.val}</div>
                </div>
              ))}
            </div>
          </div>

          <div className="celeste-card flex flex-col gap-3 p-4">
            <div className="text-sm font-semibold">输出设备与直出模式（后端适配预留）</div>
            <div className="flex flex-wrap gap-2">
              {(
                [
                  { id: 'system', label: '系统标准输出' },
                  { id: 'androidBitPerfectPending', label: 'Android Bit-Perfect（预留）' },
                  { id: 'usbDacPending', label: 'USB DAC 独占（预留）' },
                ] as const
              ).map((mode) => (
                <button
                  key={mode.id}
                  type="button"
                  onClick={() => onUpdateDsp({ ...dsp, outputMode: mode.id })}
                  className="rounded-lg border px-3 py-2 text-xs font-medium"
                  style={{
                    borderColor: dsp.outputMode === mode.id ? 'var(--c-accent)' : 'var(--c-border)',
                    backgroundColor: dsp.outputMode === mode.id ? 'var(--c-tonal)' : 'transparent',
                  }}
                >
                  {mode.label}
                </button>
              ))}
            </div>
            <div className="flex flex-wrap items-center gap-2 pt-1">
              <span className="text-xs" style={{ color: 'var(--c-muted)' }}>
                DSD 解码策略：
              </span>
              {(['pcm', 'dop', 'native'] as const).map((m) => (
                <button
                  key={m}
                  type="button"
                  onClick={() => onUpdateDsp({ ...dsp, dsdMode: m })}
                  className="rounded-lg border px-3 py-1 text-xs font-medium uppercase"
                  style={{
                    borderColor: dsp.dsdMode === m ? 'var(--c-accent)' : 'var(--c-border)',
                    backgroundColor: dsp.dsdMode === m ? 'var(--c-tonal)' : 'transparent',
                  }}
                >
                  {m}
                </button>
              ))}
            </div>
            <button
              type="button"
              onClick={onOpenDsp}
              className="celeste-jelly mt-1 inline-flex w-fit items-center gap-2 rounded-full px-4 py-2 text-xs font-semibold"
              style={{ backgroundColor: 'var(--c-accent)', color: 'var(--c-accent-fg)' }}
            >
              <Sliders className="h-3.5 w-3.5" />
              <span>前往 DSP 与 FluidEQ 工作台</span>
            </button>
          </div>
        </div>
      );
    }

    if (cat === 'lyrics') {
      return (
        <div className="celeste-drill-in celeste-card flex flex-col gap-2 p-4">
          {renderToggle('优先加载同目录 .lrc / .romaji.lrc', preferLocalLrc, setPreferLocalLrc)}
          {renderToggle('显示双语翻译歌词', profile.showTranslation, (v) =>
            onUpdateProfile({ showTranslation: v })
          )}
          {renderToggle('显示罗马音歌词', profile.showRomaji, (v) =>
            onUpdateProfile({ showRomaji: v })
          )}
          {renderToggle('启用悬浮桌面歌词条', profile.floatingLyricsEnabled, (v) =>
            onUpdateProfile({ floatingLyricsEnabled: v })
          )}
          <button
            type="button"
            onClick={() => openCategory('interface', 'lyrics')}
            className="mt-2 inline-flex w-fit items-center gap-1.5 text-xs font-semibold"
            style={{ color: 'var(--c-accent)' }}
          >
            <span>前往歌词排印与 Symfonium v16 外观细调 →</span>
          </button>
        </div>
      );
    }

    if (cat === 'sources') {
      return (
        <div className="celeste-drill-in flex flex-col gap-4">
          <div className="celeste-card flex flex-col gap-3 p-4">
            <div className="text-sm font-semibold">添加网络媒体源</div>
            <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
              <select
                value={nsProto}
                onChange={(e) => setNsProto(e.target.value as 'WEBDAV' | 'SUBSONIC' | 'JELLYFIN')}
                className="h-9 rounded-lg border bg-black/25 px-3 text-xs outline-none"
                style={{ borderColor: 'var(--c-border)', color: 'var(--c-fg)' }}
              >
                <option value="WEBDAV">WebDAV (NAS / Alist)</option>
                <option value="SUBSONIC">Subsonic / Navidrome</option>
                <option value="JELLYFIN">Jellyfin / Emby</option>
              </select>
              <input
                type="text"
                value={nsName}
                onChange={(e) => setNsName(e.target.value)}
                placeholder="来源名称（如：客厅 NAS）"
                className="h-9 rounded-lg border bg-black/25 px-3 text-xs outline-none"
                style={{ borderColor: 'var(--c-border)' }}
              />
              <input
                type="text"
                value={nsUrl}
                onChange={(e) => setNsUrl(e.target.value)}
                placeholder="服务器地址"
                className="h-9 rounded-lg border bg-black/25 px-3 text-xs outline-none"
                style={{ borderColor: 'var(--c-border)' }}
              />
              <input
                type="text"
                value={nsUser}
                onChange={(e) => setNsUser(e.target.value)}
                placeholder="用户名 / Token"
                className="h-9 rounded-lg border bg-black/25 px-3 text-xs outline-none"
                style={{ borderColor: 'var(--c-border)' }}
              />
            </div>
            <button
              type="button"
              onClick={() => {
                if (!nsUrl.trim()) return;
                onAddNetworkSource({
                  id: `net_${Date.now()}`,
                  name: nsName.trim() || nsProto,
                  protocol: nsProto,
                  baseUrl: nsUrl.trim(),
                  username: nsUser.trim(),
                  rootPath: '/',
                  trackCount: 0,
                  status: 'connected',
                });
                setNsName('');
                showNotice('已添加网络媒体源');
              }}
              className="celeste-jelly inline-flex h-9 w-fit items-center gap-1.5 rounded-full px-4 text-xs font-semibold"
              style={{ backgroundColor: 'var(--c-accent)', color: 'var(--c-accent-fg)' }}
            >
              <Plus className="h-3.5 w-3.5" />
              <span>保存网络源</span>
            </button>
          </div>

          <div className="flex flex-col gap-2">
            {networkSources.map((src) => (
              <div key={src.id} className="celeste-card flex items-center justify-between gap-3 p-3.5">
                <div className="flex min-w-0 items-center gap-3">
                  <Cloud className="h-5 w-5 shrink-0" style={{ color: 'var(--c-accent)' }} />
                  <div className="min-w-0">
                    <div className="truncate text-sm font-semibold">{src.name}</div>
                    <div className="truncate text-xs" style={{ color: 'var(--c-muted)' }}>
                      {src.protocol} · {src.baseUrl} · {src.trackCount} 首
                    </div>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => onDeleteNetworkSource(src.id)}
                  className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full hover:bg-white/10"
                  style={{ color: 'var(--c-muted)' }}
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            ))}
          </div>
        </div>
      );
    }

    if (cat === 'cache') {
      return (
        <div className="celeste-drill-in celeste-card flex flex-col gap-3 p-4">
          {renderToggle('启用 Last.fm 听歌记录同步', lastFmEnabled, setLastFmEnabled)}
          <div className="flex flex-wrap gap-2 pt-2">
            <button
              type="button"
              onClick={() => showNotice('已清理专辑封面与临时缓存')}
              className="celeste-card celeste-card-interactive celeste-jelly h-9 px-4 text-xs font-medium"
            >
              清理封面缓存
            </button>
            <button
              type="button"
              onClick={() => showNotice('已重置在线歌词匹配缓存')}
              className="celeste-card celeste-card-interactive celeste-jelly h-9 px-4 text-xs font-medium"
            >
              清理歌词缓存
            </button>
          </div>
        </div>
      );
    }

    if (cat === 'system') {
      return (
        <div className="celeste-drill-in celeste-card flex flex-col gap-2 p-4">
          {renderToggle('耳机拔出或蓝牙断开时自动暂停', pauseOnUnplug, setPauseOnUnplug)}
          {renderToggle('减弱界面动画效果', profile.reducedMotion, (v) =>
            onUpdateProfile({ reducedMotion: v, motionStyle: v ? 'reduced' : 'material' })
          )}
        </div>
      );
    }

    return (
      <div className="celeste-drill-in celeste-card flex flex-col gap-3 p-4">
        <div className="text-sm font-semibold">Celeste Music Player</div>
        <div className="text-xs leading-relaxed" style={{ color: 'var(--c-muted)' }}>
          当前激活风格：{profile.sourceAppName || profile.activePresetId} · 材质：{profile.surfaceMaterial} · 动效：{profile.motionStyle}
        </div>
        <div className="flex flex-wrap gap-2 pt-1">
          <button
            type="button"
            onClick={() => openCategory('interface', 'jsonCenter')}
            className="celeste-jelly inline-flex h-9 items-center gap-1.5 rounded-full px-4 text-xs font-semibold"
            style={{ backgroundColor: 'var(--c-accent)', color: 'var(--c-accent-fg)' }}
          >
            <FileJson className="h-3.5 w-3.5" />
            <span>前往 JSON 导入导出中心</span>
          </button>
          <button
            type="button"
            onClick={() => {
              onResetProfile();
              showNotice('已恢复全部默认外观配置');
            }}
            className="celeste-card celeste-card-interactive celeste-jelly h-9 px-4 text-xs font-medium"
          >
            恢复出厂默认设置
          </button>
        </div>
      </div>
    );
  };

  const activeDesktopMeta = SETTINGS_SECTIONS.find((s) => s.id === desktopCategory)!;
  const activeMobileMeta = mobileCategory
    ? SETTINGS_SECTIONS.find((s) => s.id === mobileCategory)!
    : null;
  const activeSubMeta = subPage
    ? APPEARANCE_SUBPAGES.find((s) => s.id === subPage)!
    : null;

  return (
    <div className="flex w-full flex-col">
      {/* MOBILE PORTRAIT: Hierarchical Top Navigation Bar (L1 -> L2 -> L3) */}
      <header className="celeste-topbar sticky top-0 z-20 flex h-[52px] items-center gap-2 px-3 md:hidden">
        {(mobileCategory !== null || subPage !== null) && (
          <button
            type="button"
            onClick={() => {
              if (subPage !== null) setSubPage(null);
              else setMobileCategory(null);
            }}
            aria-label="返回上一级设置"
            className="celeste-jelly flex h-10 w-10 items-center justify-center rounded-full hover:bg-white/10"
            style={{ color: 'var(--c-accent)' }}
          >
            <ArrowLeft className="h-5 w-5" />
          </button>
        )}
        <h1 className="font-display truncate text-lg font-bold">
          {subPage
            ? activeSubMeta?.title
            : activeMobileMeta
              ? activeMobileMeta.title
              : '设置'}
        </h1>
      </header>

      <div className="mx-auto flex w-full max-w-[1440px] flex-col gap-4 px-3 pt-3 pb-40 md:px-7 md:pt-7 md:pb-28">
        {toast && (
          <div
            className="celeste-card flex items-center gap-2 px-4 py-2.5 text-xs font-medium"
            style={{ color: 'var(--c-accent)' }}
          >
            <Check className="h-4 w-4 shrink-0" />
            <span>{toast}</span>
          </div>
        )}

        {/* MOBILE PORTRAIT: Single-Pane Hierarchical Drill-Down */}
        <div className="flex flex-col gap-4 md:hidden">
          {mobileCategory === null ? (
            <>
              {/* Search Box */}
              <div className="celeste-card flex h-11 items-center gap-2.5 rounded-full px-4">
                <Search className="h-4 w-4 shrink-0" style={{ color: 'var(--c-muted)' }} />
                <input
                  type="text"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  placeholder="搜索外观、液态玻璃、JSON、歌词、DSD..."
                  className="w-full bg-transparent text-sm outline-none"
                />
              </div>

              {searchQuery.trim() ? (
                <div className="celeste-card divide-y overflow-hidden" style={{ borderColor: 'var(--c-border)' }}>
                  {searchHits.length === 0 ? (
                    <div className="p-6 text-center text-xs" style={{ color: 'var(--c-muted)' }}>
                      未找到匹配的设置项
                    </div>
                  ) : (
                    searchHits.map((hit) => (
                      <button
                        key={hit.key}
                        type="button"
                        onClick={hit.action}
                        className="flex min-h-[54px] w-full items-center justify-between gap-3 px-4 py-2.5 text-left hover:bg-white/5"
                      >
                        <div className="min-w-0">
                          <div className="truncate text-sm font-medium">{hit.title}</div>
                          <div className="truncate text-[11px]" style={{ color: 'var(--c-muted)' }}>
                            {hit.breadcrumb}
                          </div>
                        </div>
                        <ChevronRight className="h-4 w-4 shrink-0" style={{ color: 'var(--c-muted)' }} />
                      </button>
                    ))
                  )}
                </div>
              ) : (
                /* Level 1 Category Index List */
                <div className="celeste-card divide-y overflow-hidden" style={{ borderColor: 'var(--c-border)' }}>
                  {SETTINGS_SECTIONS.map((s) => {
                    const Icon = SECTION_ICONS[s.id];
                    return (
                      <button
                        key={s.id}
                        type="button"
                        onClick={() => openCategory(s.id, null)}
                        className="celeste-jelly flex min-h-[60px] w-full items-center gap-3.5 px-4 py-3 text-left transition-colors hover:bg-white/5"
                      >
                        <div
                          className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl"
                          style={{ backgroundColor: 'var(--c-tonal)', color: 'var(--c-tonal-fg)' }}
                        >
                          <Icon className="h-5 w-5" />
                        </div>
                        <div className="min-w-0 flex-1">
                          <div className="text-sm font-semibold">{s.title}</div>
                          <div className="truncate text-xs" style={{ color: 'var(--c-muted)' }}>
                            {s.description}
                          </div>
                        </div>
                        <ChevronRight className="h-4 w-4 shrink-0" style={{ color: 'var(--c-muted)' }} />
                      </button>
                    );
                  })}
                </div>
              )}
            </>
          ) : (
            renderCategoryContent(mobileCategory)
          )}
        </div>

        {/* DESKTOP / LANDSCAPE (>= md): Left Category Directory + Right Breadcrumb Drill-Down */}
        <div className="hidden gap-6 md:grid md:grid-cols-[280px_1fr]">
          <aside className="flex flex-col gap-3">
            <div className="celeste-card flex h-11 items-center gap-2.5 rounded-full px-4">
              <Search className="h-4 w-4 shrink-0" style={{ color: 'var(--c-muted)' }} />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="搜索设置项..."
                className="w-full bg-transparent text-sm outline-none"
              />
            </div>

            {searchQuery.trim() ? (
              <div className="celeste-card divide-y overflow-hidden" style={{ borderColor: 'var(--c-border)' }}>
                {searchHits.map((hit) => (
                  <button
                    key={hit.key}
                    type="button"
                    onClick={hit.action}
                    className="flex w-full flex-col gap-0.5 px-3.5 py-2.5 text-left hover:bg-white/5"
                  >
                    <span className="truncate text-xs font-semibold">{hit.title}</span>
                    <span className="truncate text-[10px]" style={{ color: 'var(--c-muted)' }}>
                      {hit.breadcrumb}
                    </span>
                  </button>
                ))}
              </div>
            ) : (
              <nav className="flex flex-col gap-1.5">
                {SETTINGS_SECTIONS.map((s) => {
                  const Icon = SECTION_ICONS[s.id];
                  const active = desktopCategory === s.id;
                  return (
                    <button
                      key={s.id}
                      type="button"
                      onClick={() => openCategory(s.id, null)}
                      className="celeste-jelly flex w-full items-center gap-3 rounded-2xl px-4 py-3 text-left transition-colors"
                      style={{
                        backgroundColor: active ? 'var(--c-surface-high)' : 'transparent',
                        color: active ? 'var(--c-fg)' : 'var(--c-muted)',
                      }}
                    >
                      <Icon className="h-4.5 w-4.5 shrink-0" />
                      <div className="min-w-0 flex-1">
                        <div className="truncate text-sm font-semibold">{s.title}</div>
                        <div className="truncate text-[11px] opacity-75">{s.description}</div>
                      </div>
                    </button>
                  );
                })}
              </nav>
            )}
          </aside>

          <div className="flex min-w-0 flex-col gap-4">
            {/* Desktop Breadcrumb Header */}
            <div className="flex items-center justify-between gap-3">
              <div className="flex flex-col gap-1">
                <div className="flex items-center gap-1.5 text-xs" style={{ color: 'var(--c-muted)' }}>
                  <button
                    type="button"
                    onClick={() => setSubPage(null)}
                    className="hover:underline"
                    style={{ color: subPage ? 'var(--c-accent)' : 'var(--c-muted)' }}
                  >
                    {activeDesktopMeta.title}
                  </button>
                  {activeSubMeta && (
                    <>
                      <span>/</span>
                      <span style={{ color: 'var(--c-fg)' }}>{activeSubMeta.title}</span>
                    </>
                  )}
                </div>
                <h1 className="font-display text-2xl font-bold">
                  {activeSubMeta ? activeSubMeta.title : activeDesktopMeta.title}
                </h1>
              </div>

              {subPage && (
                <button
                  type="button"
                  onClick={() => setSubPage(null)}
                  className="celeste-card celeste-card-interactive celeste-jelly inline-flex h-9 items-center gap-1.5 px-3.5 text-xs font-medium"
                >
                  <ArrowLeft className="h-3.5 w-3.5" />
                  <span>返回外观总览</span>
                </button>
              )}
            </div>

            {renderCategoryContent(desktopCategory)}
          </div>
        </div>
      </div>
    </div>
  );
};
