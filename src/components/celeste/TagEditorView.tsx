import React, { useMemo, useState } from 'react';
import { Check, CheckSquare, RotateCcw, Save, Square, Undo2, Wand2 } from 'lucide-react';
import type { TagDraftChange, TrackItem } from '../../types/celeste';

interface TagEditorViewProps {
  tracks: TrackItem[];
  initialSelectedIds?: string[];
  onApplyChanges: (updates: Map<string, Partial<TrackItem>>) => void;
}

export const TagEditorView: React.FC<TagEditorViewProps> = ({
  tracks,
  initialSelectedIds,
  onApplyChanges,
}) => {
  const [selectedIds, setSelectedIds] = useState<string[]>(
    initialSelectedIds && initialSelectedIds.length > 0 ? initialSelectedIds : [tracks[0]?.id].filter(Boolean)
  );
  const [drafts, setDrafts] = useState<TagDraftChange[]>([]);

  const [titleInput, setTitleInput] = useState('');
  const [artistInput, setArtistInput] = useState('');
  const [albumInput, setAlbumInput] = useState('');
  const [albumArtistInput, setAlbumArtistInput] = useState('');
  const [yearInput, setYearInput] = useState('');
  const [genreInput, setGenreInput] = useState('');
  const [regexFind, setRegexFind] = useState('');
  const [regexReplace, setRegexReplace] = useState('');
  const [statusMsg, setStatusMsg] = useState('');

  const selectedTracks = useMemo(
    () => tracks.filter((t) => selectedIds.includes(t.id)),
    [tracks, selectedIds]
  );

  const firstSelected = selectedTracks[0];

  const syncFormFromTrack = (t: TrackItem | undefined) => {
    if (!t) return;
    setTitleInput(t.title);
    setArtistInput(t.artist);
    setAlbumInput(t.album);
    setAlbumArtistInput(t.albumArtist);
    setYearInput(t.year ? String(t.year) : '');
    setGenreInput(t.genre);
  };

  React.useEffect(() => {
    if (selectedTracks.length === 1) {
      syncFormFromTrack(selectedTracks[0]);
    } else if (selectedTracks.length > 1) {
      setTitleInput('');
      setArtistInput(selectedTracks[0].artist);
      setAlbumInput(selectedTracks[0].album);
      setAlbumArtistInput(selectedTracks[0].albumArtist);
      setYearInput(selectedTracks[0].year ? String(selectedTracks[0].year) : '');
      setGenreInput(selectedTracks[0].genre);
    }
  }, [selectedIds.join(',')]);

  const toggleSelect = (id: string) => {
    setSelectedIds((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

  const stageFormDrafts = () => {
    if (selectedTracks.length === 0) return;
    const nextChanges: TagDraftChange[] = [...drafts];
    const pushDraft = (
      t: TrackItem,
      field: TagDraftChange['field'],
      fieldLabel: string,
      newVal: string
    ) => {
      const oldVal = String(t[field] ?? '');
      if (newVal === '' || newVal === oldVal) return;
      const idx = nextChanges.findIndex((c) => c.trackId === t.id && c.field === field);
      const item: TagDraftChange = {
        trackId: t.id,
        fileName: t.filePath.split('/').pop() || t.title,
        field,
        fieldLabel,
        oldValue: oldVal || '（空）',
        newValue: newVal,
      };
      if (idx >= 0) nextChanges[idx] = item;
      else nextChanges.push(item);
    };

    for (const t of selectedTracks) {
      if (selectedTracks.length === 1) pushDraft(t, 'title', '标题', titleInput.trim());
      pushDraft(t, 'artist', '艺术家', artistInput.trim());
      pushDraft(t, 'album', '专辑', albumInput.trim());
      pushDraft(t, 'albumArtist', '专辑艺术家', albumArtistInput.trim());
      pushDraft(t, 'year', '年份', yearInput.trim());
      pushDraft(t, 'genre', '流派', genreInput.trim());
    }
    setDrafts(nextChanges);
    setStatusMsg(`已生成 ${nextChanges.length} 条待写入变更草稿`);
  };

  const extractFromFilename = () => {
    const nextChanges = [...drafts];
    for (const t of selectedTracks) {
      const file = (t.filePath.split('/').pop() || '').replace(/\.[^.]+$/, '');
      const clean = file.replace(/^\d+[\s._-]+/, '');
      const parts = clean.split(' - ');
      if (parts.length >= 2) {
        nextChanges.push({
          trackId: t.id,
          fileName: t.filePath.split('/').pop() || t.title,
          field: 'artist',
          fieldLabel: '艺术家',
          oldValue: t.artist,
          newValue: parts[0].trim(),
        });
        nextChanges.push({
          trackId: t.id,
          fileName: t.filePath.split('/').pop() || t.title,
          field: 'title',
          fieldLabel: '标题',
          oldValue: t.title,
          newValue: parts.slice(1).join(' - ').trim(),
        });
      }
    }
    setDrafts(nextChanges);
    setStatusMsg('已尝试按「艺术家 - 标题」从文件名提取草稿');
  };

  const applyRegexToTitle = () => {
    if (!regexFind) return;
    try {
      const rx = new RegExp(regexFind, 'g');
      const nextChanges = [...drafts];
      for (const t of selectedTracks) {
        const replaced = t.title.replace(rx, regexReplace);
        if (replaced !== t.title) {
          nextChanges.push({
            trackId: t.id,
            fileName: t.filePath.split('/').pop() || t.title,
            field: 'title',
            fieldLabel: '标题',
            oldValue: t.title,
            newValue: replaced,
          });
        }
      }
      setDrafts(nextChanges);
      setStatusMsg('已生成正则替换标题草稿');
    } catch {
      setStatusMsg('正则表达式语法无效，请检查后重试');
    }
  };

  const commitAllDrafts = () => {
    if (drafts.length === 0) return;
    const map = new Map<string, Partial<TrackItem>>();
    for (const d of drafts) {
      const entry = map.get(d.trackId) ?? {};
      if (d.field === 'year') {
        entry.year = parseInt(d.newValue, 10) || 0;
      } else {
        (entry as Record<string, string>)[d.field] = d.newValue;
      }
      map.set(d.trackId, entry);
    }
    onApplyChanges(map);
    setDrafts([]);
    setStatusMsg(`已成功写入 ${map.size} 首曲目的标签修改`);
  };

  return (
    <div className="mx-auto flex w-full max-w-[1440px] flex-col gap-5 px-4 pt-5 pb-36 md:px-7 md:pt-7 md:pb-28">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="font-display text-2xl font-bold">Mp3tag 风格标签工作台</h1>
          <p className="text-xs" style={{ color: 'var(--c-muted)' }}>
            支持单曲/批量元数据编辑、文件名提取标签、正则替换与变更对比回滚
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={() => setSelectedIds(tracks.map((t) => t.id))}
            className="celeste-card celeste-card-interactive h-9 px-3 text-xs font-medium"
          >
            全选 ({tracks.length})
          </button>
          <button
            type="button"
            onClick={() => setSelectedIds(tracks.filter((t) => !selectedIds.includes(t.id)).map((t) => t.id))}
            className="celeste-card celeste-card-interactive h-9 px-3 text-xs font-medium"
          >
            反选
          </button>
          <button
            type="button"
            disabled={drafts.length === 0}
            onClick={commitAllDrafts}
            className="inline-flex h-9 items-center gap-1.5 rounded-full px-4 text-xs font-semibold disabled:opacity-40"
            style={{ backgroundColor: 'var(--c-accent)', color: 'var(--c-accent-fg)' }}
          >
            <Save className="h-3.5 w-3.5" />
            <span>全部写入 ({drafts.length})</span>
          </button>
        </div>
      </div>

      {statusMsg && (
        <div className="celeste-card flex items-center gap-2 px-4 py-2.5 text-xs" style={{ color: 'var(--c-accent)' }}>
          <Check className="h-4 w-4 shrink-0" />
          <span>{statusMsg}</span>
        </div>
      )}

      <div className="grid grid-cols-1 gap-5 lg:grid-cols-[360px_1fr]">
        {/* Left: Embedded Cover + Metadata Form + Tools */}
        <div className="flex flex-col gap-4">
          <div className="celeste-card flex flex-col gap-3 p-4">
            <div className="flex items-center gap-3">
              {firstSelected ? (
                <img
                  src={firstSelected.artworkUrl}
                  alt={firstSelected.title}
                  className="h-20 w-20 shrink-0 rounded-xl object-cover shadow"
                />
              ) : (
                <div className="flex h-20 w-20 items-center justify-center rounded-xl bg-white/5 text-xs">
                  未选中
                </div>
              )}
              <div className="min-w-0 flex-1">
                <div className="text-sm font-semibold">
                  已选中 {selectedTracks.length} 首曲目
                </div>
                <div className="truncate text-xs" style={{ color: 'var(--c-muted)' }}>
                  {firstSelected ? firstSelected.filePath : '请在右侧勾选曲目开始编辑'}
                </div>
              </div>
            </div>

            <div className="grid grid-cols-1 gap-2.5">
              {[
                { label: '标题（单选编辑）', value: titleInput, set: setTitleInput, disabled: selectedTracks.length !== 1 },
                { label: '艺术家', value: artistInput, set: setArtistInput, disabled: false },
                { label: '专辑', value: albumInput, set: setAlbumInput, disabled: false },
                { label: '专辑艺术家', value: albumArtistInput, set: setAlbumArtistInput, disabled: false },
                { label: '发行年份', value: yearInput, set: setYearInput, disabled: false },
                { label: '流派', value: genreInput, set: setGenreInput, disabled: false },
              ].map((f) => (
                <label key={f.label} className="flex flex-col gap-1">
                  <span className="text-[11px]" style={{ color: 'var(--c-muted)' }}>
                    {f.label}
                  </span>
                  <input
                    type="text"
                    disabled={f.disabled}
                    value={f.value}
                    onChange={(e) => f.set(e.target.value)}
                    placeholder={f.disabled ? '多选状态下保留原曲目标题' : ''}
                    className="h-9 rounded-lg border bg-black/20 px-3 text-xs outline-none disabled:opacity-45"
                    style={{ borderColor: 'var(--c-border)', color: 'var(--c-fg)' }}
                  />
                </label>
              ))}
            </div>

            <button
              type="button"
              onClick={stageFormDrafts}
              className="h-9 w-full rounded-lg text-xs font-semibold"
              style={{ backgroundColor: 'var(--c-tonal)', color: 'var(--c-tonal-fg)' }}
            >
              加入待写入变更对比
            </button>
          </div>

          {/* Batch Tools: Filename extract & Regex */}
          <div className="celeste-card flex flex-col gap-3 p-4">
            <div className="flex items-center gap-2 text-xs font-semibold" style={{ color: 'var(--c-accent)' }}>
              <Wand2 className="h-4 w-4" />
              <span>批量工具箱</span>
            </div>
            <button
              type="button"
              onClick={extractFromFilename}
              className="h-9 rounded-lg border text-xs font-medium hover:bg-white/5"
              style={{ borderColor: 'var(--c-border)' }}
            >
              从文件名提取标签（艺术家 - 标题）
            </button>
            <div className="grid grid-cols-2 gap-2">
              <input
                type="text"
                value={regexFind}
                onChange={(e) => setRegexFind(e.target.value)}
                placeholder="正则匹配标题..."
                className="h-9 rounded-lg border bg-black/20 px-2.5 text-xs outline-none"
                style={{ borderColor: 'var(--c-border)' }}
              />
              <input
                type="text"
                value={regexReplace}
                onChange={(e) => setRegexReplace(e.target.value)}
                placeholder="替换为..."
                className="h-9 rounded-lg border bg-black/20 px-2.5 text-xs outline-none"
                style={{ borderColor: 'var(--c-border)' }}
              />
            </div>
            <button
              type="button"
              onClick={applyRegexToTitle}
              className="h-9 rounded-lg border text-xs font-medium hover:bg-white/5"
              style={{ borderColor: 'var(--c-border)' }}
            >
              执行正则替换标题预览
            </button>
          </div>
        </div>

        {/* Right: Track Table + Diff Comparison */}
        <div className="flex flex-col gap-4">
          <div className="celeste-card overflow-hidden">
            <div className="max-h-[380px] divide-y overflow-y-auto" style={{ borderColor: 'var(--c-border)' }}>
              {tracks.map((t) => {
                const checked = selectedIds.includes(t.id);
                return (
                  <button
                    key={t.id}
                    type="button"
                    onClick={() => toggleSelect(t.id)}
                    className="flex w-full items-center gap-3 px-4 py-2.5 text-left transition-colors hover:bg-white/5"
                    style={{ backgroundColor: checked ? 'rgba(155, 182, 255, 0.08)' : 'transparent' }}
                  >
                    {checked ? (
                      <CheckSquare className="h-4 w-4 shrink-0" style={{ color: 'var(--c-accent)' }} />
                    ) : (
                      <Square className="h-4 w-4 shrink-0" style={{ color: 'var(--c-muted)' }} />
                    )}
                    <img src={t.artworkUrl} alt={t.title} className="h-9 w-9 shrink-0 rounded object-cover" />
                    <div className="min-w-0 flex-1">
                      <div className="truncate text-sm font-medium">{t.title}</div>
                      <div className="truncate text-xs" style={{ color: 'var(--c-muted)' }}>
                        {t.artist} · {t.album} · {t.year || '—'} · {t.genre || '未分类'}
                      </div>
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Diff Comparison Table */}
          <div className="celeste-card flex flex-col gap-3 p-4">
            <div className="flex items-center justify-between">
              <span className="text-sm font-semibold">变更对比（原值 → 新值）</span>
              {drafts.length > 0 && (
                <button
                  type="button"
                  onClick={() => setDrafts([])}
                  className="inline-flex items-center gap-1 text-xs text-rose-400 hover:underline"
                >
                  <RotateCcw className="h-3.5 w-3.5" />
                  全部放弃
                </button>
              )}
            </div>
            {drafts.length === 0 ? (
              <p className="py-4 text-center text-xs" style={{ color: 'var(--c-muted)' }}>
                暂无未写入的标签草稿；修改左侧字段并点击「加入待写入变更对比」即可预览差异
              </p>
            ) : (
              <div className="divide-y" style={{ borderColor: 'var(--c-border)' }}>
                {drafts.map((d, idx) => (
                  <div key={`${d.trackId}-${d.field}-${idx}`} className="flex items-center justify-between gap-3 py-2 text-xs">
                    <div className="min-w-0 flex-1">
                      <span className="font-medium">{d.fileName}</span>
                      <span className="mx-1.5" style={{ color: 'var(--c-muted)' }}>
                        / {d.fieldLabel} /
                      </span>
                      <span className="line-through opacity-60">{d.oldValue}</span>
                      <span className="mx-1.5">→</span>
                      <span className="font-semibold" style={{ color: 'var(--c-accent)' }}>
                        {d.newValue}
                      </span>
                    </div>
                    <button
                      type="button"
                      onClick={() => setDrafts((prev) => prev.filter((_, i) => i !== idx))}
                      className="inline-flex shrink-0 items-center gap-1 rounded px-2 py-1 hover:bg-white/10"
                      style={{ color: 'var(--c-muted)' }}
                    >
                      <Undo2 className="h-3.5 w-3.5" />
                      撤销此项
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};
