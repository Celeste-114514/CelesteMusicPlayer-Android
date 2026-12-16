import type { Playlist, Track } from '../types/music';

const DB_NAME = 'celeste-music-android-db';
const DB_VERSION = 1;
const STORE_AUDIO = 'audio_blobs';

const STORAGE_KEYS = {
  tracks: 'celeste_tracks_v1',
  playlists: 'celeste_playlists_v1',
  eqGains: 'celeste_eq_gains_v1',
  theme: 'celeste_theme_v1',
};

function openDb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const req = indexedDB.open(DB_NAME, DB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORE_AUDIO)) {
        db.createObjectStore(STORE_AUDIO);
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

export async function saveAudioBlob(trackId: string, blob: Blob): Promise<void> {
  const db = await openDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_AUDIO, 'readwrite');
    tx.objectStore(STORE_AUDIO).put(blob, trackId);
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error);
  });
}

export async function loadAudioBlob(trackId: string): Promise<Blob | null> {
  const db = await openDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_AUDIO, 'readonly');
    const req = tx.objectStore(STORE_AUDIO).get(trackId);
    req.onsuccess = () => resolve((req.result as Blob | undefined) ?? null);
    req.onerror = () => reject(req.error);
  });
}

export async function deleteAudioBlob(trackId: string): Promise<void> {
  const db = await openDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_AUDIO, 'readwrite');
    tx.objectStore(STORE_AUDIO).delete(trackId);
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error);
  });
}

export function loadSavedLocalTracks(): Track[] {
  try {
    const raw = localStorage.getItem(STORAGE_KEYS.tracks);
    if (!raw) return [];
    return JSON.parse(raw) as Track[];
  } catch {
    return [];
  }
}

export function saveLocalTracks(tracks: Track[]): void {
  const localOnly = tracks.filter((t) => t.source === 'local');
  try {
    localStorage.setItem(STORAGE_KEYS.tracks, JSON.stringify(localOnly));
  } catch {
    // Ignore quota errors
  }
}

export function loadPlaylists(): Playlist[] {
  try {
    const raw = localStorage.getItem(STORAGE_KEYS.playlists);
    if (!raw) {
      return [
        {
          id: 'pl-favorites',
          name: 'Night Listening',
          trackIds: ['demo-midnight-ridge', 'demo-chamber-felt'],
          createdAt: Date.now(),
        },
      ];
    }
    return JSON.parse(raw) as Playlist[];
  } catch {
    return [];
  }
}

export function savePlaylists(playlists: Playlist[]): void {
  try {
    localStorage.setItem(STORAGE_KEYS.playlists, JSON.stringify(playlists));
  } catch {
    // Ignore quota errors
  }
}

export function loadEqGains(): number[] {
  try {
    const raw = localStorage.getItem(STORAGE_KEYS.eqGains);
    if (!raw) return [0, 0, 0, 0, 0];
    const parsed = JSON.parse(raw) as number[];
    return Array.isArray(parsed) && parsed.length === 5 ? parsed : [0, 0, 0, 0, 0];
  } catch {
    return [0, 0, 0, 0, 0];
  }
}

export function saveEqGains(gains: number[]): void {
  try {
    localStorage.setItem(STORAGE_KEYS.eqGains, JSON.stringify(gains));
  } catch {
    // Ignore
  }
}

export function loadTheme(): 'dark' | 'light' {
  try {
    const raw = localStorage.getItem(STORAGE_KEYS.theme);
    return raw === 'light' ? 'light' : 'dark';
  } catch {
    return 'dark';
  }
}

export function saveTheme(theme: 'dark' | 'light'): void {
  try {
    localStorage.setItem(STORAGE_KEYS.theme, theme);
  } catch {
    // Ignore
  }
}
