import type { Track } from '../types/music';
import midnightCover from '../assets/images/celeste_album_midnight_1797410564537.jpg';
import dawnCover from '../assets/images/celeste_album_dawn_1797410565767.jpg';
import chamberCover from '../assets/images/celeste_album_chamber_1797410566422.jpg';

interface DemoComposition {
  track: Track;
  chords: number[][];
  tempo: number;
}

export const DEMO_COMPOSITIONS: DemoComposition[] = [
  {
    track: {
      id: 'demo-midnight-ridge',
      title: 'Midnight Ridge',
      artist: 'Celeste Ensemble',
      album: 'Alpine Nocturnes',
      duration: 24,
      coverUrl: midnightCover,
      source: 'demo',
      format: 'WAV',
      addedAt: 1700000001000,
      favorite: true,
      lrcText: `[00:00.50]Night settles across the snowline
[00:05.00]Thin frost gathers on the glass
[00:10.00]Distant bells over the quiet ridge
[00:15.50]Hold the stillness until first light
[00:20.00]A clear sky above the timberline`,
    },
    chords: [
      [220.0, 261.63, 329.63, 392.0],
      [174.61, 220.0, 261.63, 349.23],
      [196.0, 246.94, 293.66, 392.0],
      [164.81, 246.94, 329.63, 493.88],
    ],
    tempo: 6,
  },
  {
    track: {
      id: 'demo-lake-stillness',
      title: 'Cedar Mirror',
      artist: 'Celeste Ensemble',
      album: 'Dawn Sketches',
      duration: 24,
      coverUrl: dawnCover,
      source: 'demo',
      format: 'WAV',
      addedAt: 1700000002000,
      favorite: false,
      lrcText: `[00:00.50]Pale water holds the mountain shadow
[00:06.00]Mist drifts past the wooden pier
[00:12.00]Warm horizon meets the cedar shore
[00:18.00]Quiet morning begins in slow chords`,
    },
    chords: [
      [261.63, 329.63, 392.0, 493.88],
      [220.0, 261.63, 329.63, 440.0],
      [174.61, 220.0, 261.63, 392.0],
      [196.0, 246.94, 293.66, 440.0],
    ],
    tempo: 6,
  },
  {
    track: {
      id: 'demo-chamber-felt',
      title: 'Felt Hammers Study',
      artist: 'Celeste Ensemble',
      album: 'Studio Sessions',
      duration: 24,
      coverUrl: chamberCover,
      source: 'demo',
      format: 'WAV',
      addedAt: 1700000003000,
      favorite: true,
      lrcText: `[00:00.50]Soft felt meets the brass string
[00:06.50]Resonance lingers in the room
[00:12.50]Measured cadence in low evening light
[00:18.50]Final harmonic fades to silence`,
    },
    chords: [
      [146.83, 220.0, 293.66, 349.23],
      [196.0, 233.08, 293.66, 392.0],
      [130.81, 196.0, 261.63, 329.63],
      [174.61, 220.0, 261.63, 349.23],
    ],
    tempo: 6,
  },
];

const wavUrlCache = new Map<string, string>();

function encodeWav(samples: Float32Array, sampleRate: number): Blob {
  const buffer = new ArrayBuffer(44 + samples.length * 2);
  const view = new DataView(buffer);

  const writeString = (offset: number, str: string) => {
    for (let i = 0; i < str.length; i++) {
      view.setUint8(offset + i, str.charCodeAt(i));
    }
  };

  writeString(0, 'RIFF');
  view.setUint32(4, 36 + samples.length * 2, true);
  writeString(8, 'WAVE');
  writeString(12, 'fmt ');
  view.setUint32(16, 16, true);
  view.setUint16(20, 1, true); // PCM
  view.setUint16(22, 1, true); // Mono
  view.setUint32(24, sampleRate, true);
  view.setUint32(28, sampleRate * 2, true);
  view.setUint16(32, 2, true);
  view.setUint16(34, 16, true);
  writeString(36, 'data');
  view.setUint32(40, samples.length * 2, true);

  let offset = 44;
  for (let i = 0; i < samples.length; i++) {
    const clamped = Math.max(-1, Math.min(1, samples[i]));
    view.setInt16(offset, clamped < 0 ? clamped * 0x8000 : clamped * 0x7fff, true);
    offset += 2;
  }

  return new Blob([buffer], { type: 'audio/wav' });
}

export function getDemoAudioUrl(trackId: string): string | null {
  const existing = wavUrlCache.get(trackId);
  if (existing) return existing;

  const comp = DEMO_COMPOSITIONS.find((c) => c.track.id === trackId);
  if (!comp) return null;

  const sampleRate = 22050;
  const duration = comp.track.duration;
  const totalSamples = Math.floor(sampleRate * duration);
  const samples = new Float32Array(totalSamples);
  const chordLen = comp.tempo;

  for (let i = 0; i < totalSamples; i++) {
    const t = i / sampleRate;
    const chordIdx = Math.floor(t / chordLen) % comp.chords.length;
    const localT = t % chordLen;
    const chord = comp.chords[chordIdx];

    // Gentle piano-like pad envelope with soft arpeggio shimmer
    const attack = Math.min(1, localT / 0.35);
    const decay = Math.exp(-localT * 0.42);
    const fadeOut = t > duration - 1.5 ? Math.max(0, (duration - t) / 1.5) : 1;

    let sample = 0;
    for (let n = 0; n < chord.length; n++) {
      const freq = chord[n];
      const noteDelay = n * 0.18;
      if (localT >= noteDelay) {
        const nt = localT - noteDelay;
        const noteEnv = Math.min(1, nt / 0.08) * Math.exp(-nt * 0.55);
        sample +=
          (Math.sin(2 * Math.PI * freq * t) * 0.58 +
            Math.sin(2 * Math.PI * freq * 2 * t) * 0.14 +
            Math.sin(2 * Math.PI * freq * 0.5 * t) * 0.18) *
          noteEnv;
      }
    }

    samples[i] = sample * 0.22 * attack * (0.45 + 0.55 * decay) * fadeOut;
  }

  const blob = encodeWav(samples, sampleRate);
  const url = URL.createObjectURL(blob);
  wavUrlCache.set(trackId, url);
  return url;
}
