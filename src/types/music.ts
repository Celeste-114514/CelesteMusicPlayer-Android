export type RepeatMode = 'off' | 'all' | 'one';

export type NavTab = 'library' | 'playlists' | 'equalizer' | 'import';

export interface LyricLine {
  time: number;
  text: string;
}

export interface Track {
  id: string;
  title: string;
  artist: string;
  album: string;
  duration: number;
  coverUrl: string;
  source: 'demo' | 'local';
  format: string;
  fileSize?: number;
  addedAt: number;
  favorite?: boolean;
  lrcText?: string;
}

export interface Playlist {
  id: string;
  name: string;
  trackIds: string[];
  createdAt: number;
}

export interface EqBand {
  freq: number;
  label: string;
  gain: number; // -12 to +12 dB
}

export interface EqPreset {
  id: string;
  name: string;
  gains: number[];
}
