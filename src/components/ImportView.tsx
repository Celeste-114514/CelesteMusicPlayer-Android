import React, { useRef, useState } from 'react';
import { FileAudio, FileText, FolderUp, CheckCircle2 } from 'lucide-react';

interface ImportViewProps {
  onImportAudioFiles: (files: FileList | File[]) => Promise<number>;
  onImportLrcFiles: (files: FileList | File[]) => Promise<number>;
}

export const ImportView: React.FC<ImportViewProps> = ({
  onImportAudioFiles,
  onImportLrcFiles,
}) => {
  const audioInputRef = useRef<HTMLInputElement | null>(null);
  const lrcInputRef = useRef<HTMLInputElement | null>(null);
  const [isDragging, setIsDragging] = useState(false);
  const [statusMessage, setStatusMessage] = useState<string | null>(null);
  const [isBusy, setIsBusy] = useState(false);

  const handleFiles = async (fileList: FileList | File[]) => {
    const files = Array.from(fileList);
    if (files.length === 0) return;

    setIsBusy(true);
    setStatusMessage(null);
    const audioFiles = files.filter(
      (f) => f.type.startsWith('audio/') || /\.(mp3|flac|wav|ogg|m4a|aac|opus)$/i.test(f.name)
    );
    const lrcFiles = files.filter((f) => /\.lrc$/i.test(f.name));

    let audioCount = 0;
    let lrcCount = 0;

    if (audioFiles.length > 0) {
      audioCount = await onImportAudioFiles(audioFiles);
    }
    if (lrcFiles.length > 0) {
      lrcCount = await onImportLrcFiles(lrcFiles);
    }

    const parts: string[] = [];
    if (audioCount > 0) parts.push(`已导入 ${audioCount} 首音频到本地离线曲库`);
    if (lrcCount > 0) parts.push(`已匹配 ${lrcCount} 份 LRC 同步歌词`);
    if (parts.length === 0) {
      setStatusMessage('未识别到受支持的音频或 .lrc 歌词文件。');
    } else {
      setStatusMessage(parts.join(' · '));
    }
    setIsBusy(false);
  };

  return (
    <section className="space-y-8">
      <div>
        <h2 className="font-display text-2xl font-semibold tracking-tight text-slate-900 dark:text-slate-100">
          导入本地音乐与歌词
        </h2>
        <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
          音频将保存在设备本地 IndexedDB 缓存中，离线或刷新后依然可直接播放。
        </p>
      </div>

      {/* Drop Zone */}
      <div
        onDragOver={(e) => {
          e.preventDefault();
          setIsDragging(true);
        }}
        onDragLeave={() => setIsDragging(false)}
        onDrop={(e) => {
          e.preventDefault();
          setIsDragging(false);
          void handleFiles(e.dataTransfer.files);
        }}
        className={`flex flex-col items-center justify-center rounded-3xl border border-dashed px-6 py-12 text-center transition-colors ${
          isDragging
            ? 'border-sky-500 bg-sky-500/10'
            : 'border-slate-300 bg-white dark:border-slate-700 dark:bg-[#121722]'
        }`}
      >
        <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-sky-500/10 text-sky-600 dark:text-sky-400">
          <FolderUp className="h-7 w-7" aria-hidden="true" />
        </div>

        <h3 className="mt-4 font-display text-lg font-semibold text-slate-900 dark:text-slate-100">
          选择设备音频或拖拽至此
        </h3>
        <p className="mt-2 max-w-md text-sm text-slate-600 dark:text-slate-400">
          支持 MP3、FLAC、WAV、OGG、M4A、AAC 音频文件，以及同名 .lrc 时间轴歌词自动匹配。
        </p>

        <div className="mt-6 flex flex-wrap items-center justify-center gap-3">
          <button
            type="button"
            disabled={isBusy}
            onClick={() => audioInputRef.current?.click()}
            className="inline-flex min-h-[44px] items-center gap-2 whitespace-nowrap rounded-xl bg-sky-500 px-5 py-2.5 text-sm font-semibold text-slate-950 transition-colors hover:bg-sky-400 disabled:opacity-60"
          >
            <FileAudio className="h-4 w-4" aria-hidden="true" />
            <span>{isBusy ? '正在导入...' : '选择音频文件'}</span>
          </button>

          <button
            type="button"
            disabled={isBusy}
            onClick={() => lrcInputRef.current?.click()}
            className="inline-flex min-h-[44px] items-center gap-2 whitespace-nowrap rounded-xl border border-slate-200 bg-slate-50 px-5 py-2.5 text-sm font-medium text-slate-800 transition-colors hover:bg-slate-100 disabled:opacity-60 dark:border-slate-700 dark:bg-slate-800/60 dark:text-slate-200 dark:hover:bg-slate-800"
          >
            <FileText className="h-4 w-4" aria-hidden="true" />
            <span>导入 .lrc 歌词</span>
          </button>
        </div>

        <input
          ref={audioInputRef}
          type="file"
          multiple
          accept="audio/*,.mp3,.flac,.wav,.ogg,.m4a,.aac,.opus"
          className="hidden"
          onChange={(e) => {
            if (e.target.files) void handleFiles(e.target.files);
            e.target.value = '';
          }}
        />
        <input
          ref={lrcInputRef}
          type="file"
          multiple
          accept=".lrc,text/plain"
          className="hidden"
          onChange={(e) => {
            if (e.target.files) void handleFiles(e.target.files);
            e.target.value = '';
          }}
        />
      </div>

      {statusMessage && (
        <div
          role="status"
          className="flex items-center gap-3 rounded-2xl border border-sky-500/30 bg-sky-500/10 px-4 py-3 text-sm text-sky-900 dark:text-sky-100"
        >
          <CheckCircle2 className="h-5 w-5 shrink-0 text-sky-600 dark:text-sky-400" aria-hidden="true" />
          <span>{statusMessage}</span>
        </div>
      )}

      <div className="border-t border-slate-200 pt-6 dark:border-slate-800">
        <h3 className="text-sm font-semibold text-slate-900 dark:text-slate-100">
          文件名识别规则
        </h3>
        <p className="mt-2 text-sm leading-relaxed text-slate-600 dark:text-slate-400">
          使用「歌手 - 歌名.flac」格式命名时，系统会自动拆分歌手与标题；若同时导入同名的「.lrc」文件，将自动绑定至对应曲目并在播放界面实时滚动高亮。
        </p>
      </div>
    </section>
  );
};
