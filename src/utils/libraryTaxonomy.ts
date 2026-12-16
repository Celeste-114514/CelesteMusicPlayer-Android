import type {
  AlbumGroup,
  ArtistGroup,
  BucketGroup,
  TrackItem,
} from '../types/celeste';

const LOSSLESS_CODECS = new Set([
  'FLAC',
  'WAV',
  'ALAC',
  'APE',
  'TTA',
  'WV',
  'WAVPACK',
  'AIFF',
  'AIF',
  'PCM',
]);

const LOSSY_CODECS = new Set(['MP3', 'AAC', 'OGG', 'VORBIS', 'OPUS', 'WMA', 'MPC']);

export function effectiveCodec(track: TrackItem): string {
  const c = track.codec.trim().toUpperCase();
  if (c) return c;
  const idx = track.filePath.lastIndexOf('.');
  return idx >= 0 ? track.filePath.slice(idx + 1).toUpperCase() : '';
}

export function isDsdTrack(track: TrackItem): boolean {
  const c = effectiveCodec(track);
  return c.includes('DSD') || c.includes('DSF') || c.includes('DFF') || track.sampleRate >= 2822400;
}

export function isLosslessTrack(track: TrackItem): boolean {
  return isDsdTrack(track) || LOSSLESS_CODECS.has(effectiveCodec(track));
}

/** 严格 JAS Hi-Res Audio 行业标准：DSD，或无损编码且位深 >= 24-bit 且采样率 >= 96 kHz */
export function isHiResTrack(track: TrackItem): boolean {
  return isDsdTrack(track) || (isLosslessTrack(track) && track.bits >= 24 && track.sampleRate >= 96000);
}

export function getQualityTier(track: TrackItem): string {
  if (isDsdTrack(track)) return 'DSD 母带';
  if (isHiResTrack(track)) return 'Hi-Res 无损';
  if (isLosslessTrack(track) && track.bits >= 24) return '24-bit 无损';
  if (isLosslessTrack(track) && track.bits > 0 && track.bits <= 16) return 'CD 无损';
  if (isLosslessTrack(track)) return '无损音频';
  if (LOSSY_CODECS.has(effectiveCodec(track))) return '有损音频';
  return '待读取规格';
}

export function getSampleRateLabel(track: TrackItem): string {
  if (isDsdTrack(track)) return 'DSD 2.8MHz+';
  if (track.sampleRate < 1000) return '未知采样率';
  const khz = track.sampleRate / 1000;
  return `${Number.isInteger(khz) ? khz.toFixed(0) : khz.toFixed(1)} kHz`;
}

export function getQualityBadge(track: TrackItem): string {
  const parts: string[] = [];
  const c = effectiveCodec(track);
  if (c) parts.push(c);
  if (isDsdTrack(track)) {
    parts.push('1-bit/2.8MHz');
  } else if (track.bits > 0 && track.sampleRate > 0) {
    const khz = track.sampleRate / 1000;
    const khzStr = Number.isInteger(khz) ? `${khz.toFixed(0)}kHz` : `${khz.toFixed(1)}kHz`;
    parts.push(`${track.bits}-bit/${khzStr}`);
  } else if (track.bitrate > 0) {
    parts.push(`${track.bitrate}kbps`);
  }
  return parts.join(' · ');
}

export function getAudioSpecLine(track: TrackItem): string {
  const parts: string[] = [];
  const c = effectiveCodec(track);
  if (c) parts.push(c);
  if (isDsdTrack(track)) {
    parts.push('1 bit');
    parts.push('2.8 MHz');
  } else {
    if (track.bits > 0) parts.push(`${track.bits} bit`);
    if (track.sampleRate > 0) parts.push(getSampleRateLabel(track));
  }
  if (track.bitrate > 0) parts.push(`${track.bitrate} kbps`);
  return parts.join(' · ');
}

export function formatDuration(seconds: number): string {
  if (!Number.isFinite(seconds) || seconds < 0) return '00:00';
  const total = Math.floor(seconds);
  const mins = Math.floor(total / 60);
  const secs = total % 60;
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}

export function naturalCompare(left: string, right: string): number {
  return left.localeCompare(right, 'zh-Hans-CN', { numeric: true, sensitivity: 'base' });
}

export function compareAlbumTracks(a: TrackItem, b: TrackItem): number {
  if (a.discNumber !== b.discNumber) return a.discNumber - b.discNumber;
  if (a.trackNumber !== b.trackNumber) return a.trackNumber - b.trackNumber;
  return naturalCompare(a.title, b.title);
}

export function trackQualityScore(t: TrackItem): number {
  if (isDsdTrack(t)) return 100_000_000;
  if (t.bits > 0 && t.sampleRate > 0) return t.bits * t.sampleRate;
  return t.bitrate * 1000;
}

export function buildAlbumGroups(tracks: TrackItem[]): AlbumGroup[] {
  const map = new Map<string, TrackItem[]>();
  for (const t of tracks) {
    const artistKey = (t.albumArtist || t.artist || '未知艺术家').trim();
    const albumKey = (t.album || '未知专辑').trim();
    const key = `${albumKey.toLowerCase()}__${artistKey.toLowerCase()}`;
    const list = map.get(key) ?? [];
    list.push(t);
    map.set(key, list);
  }
  return Array.from(map.entries()).map(([id, list]) => {
    const sorted = [...list].sort(compareAlbumTracks);
    const first = sorted[0];
    return {
      id,
      name: first.album || '未知专辑',
      artist: first.albumArtist || first.artist || '未知艺术家',
      year: sorted.find((x) => x.year > 0)?.year ?? 0,
      artworkUrl: first.artworkUrl,
      dominantColor: first.dominantColor,
      tracks: sorted,
      totalDuration: sorted.reduce((acc, x) => acc + x.duration, 0),
      primaryGenre: sorted.find((x) => x.genre)?.genre ?? '',
    };
  });
}

export function buildArtistGroups(tracks: TrackItem[], useAlbumArtist: boolean): ArtistGroup[] {
  const map = new Map<string, TrackItem[]>();
  for (const t of tracks) {
    const name = (useAlbumArtist ? t.albumArtist || t.artist : t.artist || t.albumArtist || '未知艺术家').trim();
    const list = map.get(name) ?? [];
    list.push(t);
    map.set(name, list);
  }
  return Array.from(map.entries()).map(([name, list]) => {
    const albums = buildAlbumGroups(list);
    const first = list[0];
    return {
      id: `${useAlbumArtist ? 'aa' : 'a'}_${name}`,
      name,
      artworkUrl: first.artworkUrl,
      dominantColor: first.dominantColor,
      albums,
      tracks: list,
      totalDuration: list.reduce((acc, x) => acc + x.duration, 0),
    };
  });
}

export function buildBuckets(
  tracks: TrackItem[],
  keyFn: (t: TrackItem) => { id: string; name: string; subtitle?: string }
): BucketGroup[] {
  const map = new Map<string, { name: string; subtitle: string; tracks: TrackItem[] }>();
  for (const t of tracks) {
    const k = keyFn(t);
    const entry = map.get(k.id) ?? { name: k.name, subtitle: k.subtitle ?? '', tracks: [] };
    entry.tracks.push(t);
    map.set(k.id, entry);
  }
  return Array.from(map.entries()).map(([id, entry]) => {
    const albums = buildAlbumGroups(entry.tracks);
    return {
      id,
      name: entry.name,
      subtitle: entry.subtitle || `${entry.tracks.length} 首曲目 · ${albums.length} 张专辑`,
      artworkUrl: entry.tracks[0]?.artworkUrl ?? '',
      tracks: entry.tracks,
      albums,
    };
  });
}

export function sortAlbums(albums: AlbumGroup[], field: string, ascending: boolean): AlbumGroup[] {
  const dir = ascending ? 1 : -1;
  return [...albums].sort((a, b) => {
    let cmp = 0;
    switch (field) {
      case 'artist':
        cmp = naturalCompare(a.artist, b.artist);
        break;
      case 'year':
        cmp = a.year - b.year;
        break;
      case 'trackCount':
        cmp = a.tracks.length - b.tracks.length;
        break;
      case 'duration':
        cmp = a.totalDuration - b.totalDuration;
        break;
      case 'quality':
        cmp = trackQualityScore(a.tracks[0]) - trackQualityScore(b.tracks[0]);
        break;
      default:
        cmp = naturalCompare(a.name, b.name);
        break;
    }
    return cmp !== 0 ? cmp * dir : naturalCompare(a.name, b.name);
  });
}

export function sortArtists(artists: ArtistGroup[], field: string, ascending: boolean): ArtistGroup[] {
  const dir = ascending ? 1 : -1;
  return [...artists].sort((a, b) => {
    let cmp = 0;
    switch (field) {
      case 'albumCount':
        cmp = a.albums.length - b.albums.length;
        break;
      case 'trackCount':
        cmp = a.tracks.length - b.tracks.length;
        break;
      case 'duration':
        cmp = a.totalDuration - b.totalDuration;
        break;
      default:
        cmp = naturalCompare(a.name, b.name);
        break;
    }
    return cmp !== 0 ? cmp * dir : naturalCompare(a.name, b.name);
  });
}

export function sortTracks(tracks: TrackItem[], field: string, ascending: boolean): TrackItem[] {
  const dir = ascending ? 1 : -1;
  return [...tracks].sort((a, b) => {
    let cmp = 0;
    switch (field) {
      case 'artist':
        cmp = naturalCompare(a.artist, b.artist);
        break;
      case 'album':
        cmp = naturalCompare(a.album, b.album);
        break;
      case 'trackNumber':
        cmp = compareAlbumTracks(a, b);
        break;
      case 'year':
        cmp = a.year - b.year;
        break;
      case 'duration':
        cmp = a.duration - b.duration;
        break;
      case 'quality':
        cmp = trackQualityScore(a) - trackQualityScore(b);
        break;
      case 'codec':
        cmp = naturalCompare(effectiveCodec(a), effectiveCodec(b));
        break;
      case 'favorite':
        cmp = Number(b.isFavorite) - Number(a.isFavorite);
        break;
      default:
        cmp = naturalCompare(a.title, b.title);
        break;
    }
    return cmp !== 0 ? cmp * dir : naturalCompare(a.title, b.title);
  });
}

/** 计算参数均衡器在指定频率 f (Hz) 处的近似幅频响应 (dB)，用于 FluidEQ 曲线绘制 */
export function evaluateEqResponseDb(
  freq: number,
  preampDb: number,
  bands: { enabled: boolean; type: string; frequency: number; gainDb: number; q: number }[]
): number {
  let total = preampDb;
  const logF = Math.log2(Math.max(20, freq));
  for (const b of bands) {
    if (!b.enabled || Math.abs(b.gainDb) < 0.01) continue;
    const logFc = Math.log2(Math.max(20, b.frequency));
    const delta = logF - logFc;
    if (b.type === 'lowshelf') {
      const slope = 1 / (1 + Math.exp(delta * 3.2 * Math.max(0.4, b.q)));
      total += b.gainDb * slope;
    } else if (b.type === 'highshelf') {
      const slope = 1 / (1 + Math.exp(-delta * 3.2 * Math.max(0.4, b.q)));
      total += b.gainDb * slope;
    } else {
      const bw = 1.4 / Math.max(0.3, b.q);
      total += b.gainDb * Math.exp(-(delta * delta) / (2 * bw * bw * 0.32));
    }
  }
  return Math.max(-18, Math.min(18, total));
}
