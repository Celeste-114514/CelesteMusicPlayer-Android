import { useCallback, useEffect, useRef, useState } from 'react';
import type { EqBand, EqPreset, RepeatMode, Track } from '../types/music';
import { getDemoAudioUrl } from '../utils/demoAudio';
import { loadAudioBlob, loadEqGains, saveEqGains } from '../utils/storage';

export const EQ_FREQUENCIES = [
  { freq: 60, label: '60 Hz' },
  { freq: 230, label: '230 Hz' },
  { freq: 910, label: '910 Hz' },
  { freq: 3600, label: '3.6 kHz' },
  { freq: 14000, label: '14 kHz' },
];

export const EQ_PRESETS: EqPreset[] = [
  { id: 'flat', name: '原声均衡', gains: [0, 0, 0, 0, 0] },
  { id: 'bass', name: '低频增强', gains: [6, 3.5, 0, 1, 1.5] },
  { id: 'vocal', name: '人声清澈', gains: [-1.5, 1, 4.5, 3, 1] },
  { id: 'acoustic', name: '原声木吉他', gains: [2.5, 1.5, 1, 3.5, 2.5] },
  { id: 'night', name: '深夜聆听', gains: [-2, 1.5, 2, -1, -3] },
];

export function useAudioEngine(tracks: Track[]) {
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const audioCtxRef = useRef<AudioContext | null>(null);
  const analyserRef = useRef<AnalyserNode | null>(null);
  const filtersRef = useRef<BiquadFilterNode[]>([]);
  const activeObjectUrlRef = useRef<string | null>(null);

  const [currentTrackId, setCurrentTrackId] = useState<string>(tracks[0]?.id ?? '');
  const [isPlaying, setIsPlaying] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(0);
  const [volume, setVolume] = useState(0.85);
  const [isMuted, setIsMuted] = useState(false);
  const [playbackRate, setPlaybackRate] = useState(1);
  const [shuffle, setShuffle] = useState(false);
  const [repeatMode, setRepeatMode] = useState<RepeatMode>('all');
  const [eqGains, setEqGains] = useState<number[]>(() => loadEqGains());
  const [sleepTimerMinutes, setSleepTimerMinutes] = useState<number | null>(null);
  const [sleepSecondsLeft, setSleepSecondsLeft] = useState<number | null>(null);
  const [audioError, setAudioError] = useState<string | null>(null);

  const currentTrack = tracks.find((t) => t.id === currentTrackId) ?? tracks[0] ?? null;

  const ensureAudioGraph = useCallback(() => {
    if (!audioRef.current) return;
    if (audioCtxRef.current) {
      if (audioCtxRef.current.state === 'suspended') {
        void audioCtxRef.current.resume();
      }
      return;
    }

    const AudioCtx =
      window.AudioContext ||
      (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
    if (!AudioCtx) return;

    const ctx = new AudioCtx();
    const source = ctx.createMediaElementSource(audioRef.current);
    const analyser = ctx.createAnalyser();
    analyser.fftSize = 128;
    analyser.smoothingTimeConstant = 0.82;

    const filters = EQ_FREQUENCIES.map((band, index) => {
      const filter = ctx.createBiquadFilter();
      filter.type =
        index === 0 ? 'lowshelf' : index === EQ_FREQUENCIES.length - 1 ? 'highshelf' : 'peaking';
      filter.frequency.value = band.freq;
      filter.Q.value = 1.1;
      filter.gain.value = eqGains[index] ?? 0;
      return filter;
    });

    let node: AudioNode = source;
    for (const filter of filters) {
      node.connect(filter);
      node = filter;
    }
    node.connect(analyser);
    analyser.connect(ctx.destination);

    audioCtxRef.current = ctx;
    analyserRef.current = analyser;
    filtersRef.current = filters;
  }, [eqGains]);

  // Create persistent audio element once
  useEffect(() => {
    const audio = new Audio();
    audio.preload = 'metadata';
    audio.volume = volume;
    audioRef.current = audio;

    return () => {
      audio.pause();
      audio.src = '';
      if (activeObjectUrlRef.current) {
        URL.revokeObjectURL(activeObjectUrlRef.current);
      }
      if (audioCtxRef.current) {
        void audioCtxRef.current.close();
      }
    };
  }, []);

  // Resolve and load track source when currentTrack changes
  useEffect(() => {
    let cancelled = false;
    const audio = audioRef.current;
    if (!audio || !currentTrack) return;

    const loadSource = async () => {
      setAudioError(null);
      let srcUrl: string | null = null;

      if (currentTrack.source === 'demo') {
        srcUrl = getDemoAudioUrl(currentTrack.id);
      } else {
        const blob = await loadAudioBlob(currentTrack.id);
        if (blob) {
          if (activeObjectUrlRef.current) {
            URL.revokeObjectURL(activeObjectUrlRef.current);
          }
          srcUrl = URL.createObjectURL(blob);
          activeObjectUrlRef.current = srcUrl;
        }
      }

      if (cancelled) return;
      if (!srcUrl) {
        setAudioError('未找到本地音频文件，请重新导入。');
        setIsPlaying(false);
        return;
      }

      const wasPlaying = isPlaying;
      audio.src = srcUrl;
      audio.playbackRate = playbackRate;
      audio.load();
      setCurrentTime(0);
      setDuration(currentTrack.duration || 0);

      if (wasPlaying) {
        ensureAudioGraph();
        audio.play().catch(() => {
          setIsPlaying(false);
        });
      }
    };

    void loadSource();
    return () => {
      cancelled = true;
    };
  }, [currentTrack?.id]);

  // Sync volume & mute
  useEffect(() => {
    if (!audioRef.current) return;
    audioRef.current.volume = isMuted ? 0 : volume;
  }, [volume, isMuted]);

  // Sync playback rate
  useEffect(() => {
    if (!audioRef.current) return;
    audioRef.current.playbackRate = playbackRate;
  }, [playbackRate]);

  // Sync EQ gains to BiquadFilterNodes
  useEffect(() => {
    saveEqGains(eqGains);
    filtersRef.current.forEach((filter, idx) => {
      filter.gain.value = eqGains[idx] ?? 0;
    });
  }, [eqGains]);

  const playNext = useCallback(
    (autoAdvance = false) => {
      if (tracks.length === 0) return;
      const audio = audioRef.current;

      if (autoAdvance && repeatMode === 'one' && audio) {
        audio.currentTime = 0;
        void audio.play();
        setIsPlaying(true);
        return;
      }

      const currentIdx = tracks.findIndex((t) => t.id === currentTrack?.id);
      if (shuffle && tracks.length > 1) {
        let nextIdx = currentIdx;
        while (nextIdx === currentIdx) {
          nextIdx = Math.floor(Math.random() * tracks.length);
        }
        setCurrentTrackId(tracks[nextIdx].id);
        setIsPlaying(true);
        return;
      }

      const nextIdx = currentIdx + 1;
      if (nextIdx < tracks.length) {
        setCurrentTrackId(tracks[nextIdx].id);
        setIsPlaying(true);
      } else if (repeatMode === 'all' || !autoAdvance) {
        setCurrentTrackId(tracks[0].id);
        setIsPlaying(true);
      } else {
        setIsPlaying(false);
      }
    },
    [tracks, currentTrack?.id, repeatMode, shuffle]
  );

  const playPrevious = useCallback(() => {
    if (tracks.length === 0) return;
    const audio = audioRef.current;
    if (audio && audio.currentTime > 3) {
      audio.currentTime = 0;
      setCurrentTime(0);
      return;
    }
    const currentIdx = tracks.findIndex((t) => t.id === currentTrack?.id);
    const prevIdx = currentIdx <= 0 ? tracks.length - 1 : currentIdx - 1;
    setCurrentTrackId(tracks[prevIdx].id);
    setIsPlaying(true);
  }, [tracks, currentTrack?.id]);

  // Wire HTMLAudioElement events
  useEffect(() => {
    const audio = audioRef.current;
    if (!audio) return;

    const onTimeUpdate = () => setCurrentTime(audio.currentTime);
    const onLoadedMetadata = () => {
      if (Number.isFinite(audio.duration) && audio.duration > 0) {
        setDuration(audio.duration);
      }
    };
    const onEnded = () => playNext(true);
    const onPlay = () => setIsPlaying(true);
    const onPause = () => setIsPlaying(false);

    audio.addEventListener('timeupdate', onTimeUpdate);
    audio.addEventListener('loadedmetadata', onLoadedMetadata);
    audio.addEventListener('ended', onEnded);
    audio.addEventListener('play', onPlay);
    audio.addEventListener('pause', onPause);

    return () => {
      audio.removeEventListener('timeupdate', onTimeUpdate);
      audio.removeEventListener('loadedmetadata', onLoadedMetadata);
      audio.removeEventListener('ended', onEnded);
      audio.removeEventListener('play', onPlay);
      audio.removeEventListener('pause', onPause);
    };
  }, [playNext]);

  const togglePlay = useCallback(async () => {
    const audio = audioRef.current;
    if (!audio || !currentTrack) return;
    ensureAudioGraph();
    if (audio.paused) {
      try {
        await audio.play();
        setIsPlaying(true);
      } catch {
        setAudioError('浏览器阻止了自动播放，请再次点击播放。');
      }
    } else {
      audio.pause();
      setIsPlaying(false);
    }
  }, [currentTrack, ensureAudioGraph]);

  const selectTrack = useCallback(
    (trackId: string) => {
      ensureAudioGraph();
      if (trackId === currentTrack?.id) {
        void togglePlay();
        return;
      }
      setCurrentTrackId(trackId);
      setIsPlaying(true);
    },
    [currentTrack?.id, ensureAudioGraph, togglePlay]
  );

  const seek = useCallback((time: number) => {
    const audio = audioRef.current;
    if (!audio) return;
    const clamped = Math.max(0, Math.min(time, duration || audio.duration || 0));
    audio.currentTime = clamped;
    setCurrentTime(clamped);
  }, [duration]);

  const cycleRepeatMode = useCallback(() => {
    setRepeatMode((prev) => (prev === 'off' ? 'all' : prev === 'all' ? 'one' : 'off'));
  }, []);

  const setBandGain = useCallback((index: number, gain: number) => {
    setEqGains((prev) => prev.map((g, i) => (i === index ? gain : g)));
  }, []);

  const applyEqPreset = useCallback((preset: EqPreset) => {
    setEqGains([...preset.gains]);
  }, []);

  // Sleep timer countdown
  const configureSleepTimer = useCallback((minutes: number | null) => {
    setSleepTimerMinutes(minutes);
    setSleepSecondsLeft(minutes ? minutes * 60 : null);
  }, []);

  useEffect(() => {
    if (sleepSecondsLeft === null) return;
    if (sleepSecondsLeft <= 0) {
      audioRef.current?.pause();
      setIsPlaying(false);
      setSleepTimerMinutes(null);
      setSleepSecondsLeft(null);
      return;
    }
    const timer = window.setInterval(() => {
      setSleepSecondsLeft((prev) => (prev !== null ? prev - 1 : null));
    }, 1000);
    return () => window.clearInterval(timer);
  }, [sleepSecondsLeft]);

  // Android Lock Screen & Notification Shade MediaSession API integration
  useEffect(() => {
    if (!('mediaSession' in navigator) || !currentTrack) return;

    navigator.mediaSession.metadata = new MediaMetadata({
      title: currentTrack.title,
      artist: currentTrack.artist,
      album: currentTrack.album,
      artwork: [
        { src: currentTrack.coverUrl, sizes: '512x512', type: 'image/jpeg' },
      ],
    });

    navigator.mediaSession.playbackState = isPlaying ? 'playing' : 'paused';

    const setHandler = (action: MediaSessionAction, handler: MediaSessionActionHandler | null) => {
      try {
        navigator.mediaSession.setActionHandler(action, handler);
      } catch {
        // Some browsers do not support every action
      }
    };

    setHandler('play', () => void togglePlay());
    setHandler('pause', () => void togglePlay());
    setHandler('previoustrack', () => playPrevious());
    setHandler('nexttrack', () => playNext(false));
    setHandler('seekto', (details) => {
      if (details.seekTime !== undefined) {
        seek(details.seekTime);
      }
    });
  }, [currentTrack, isPlaying, togglePlay, playPrevious, playNext, seek]);

  const eqBands: EqBand[] = EQ_FREQUENCIES.map((band, idx) => ({
    ...band,
    gain: eqGains[idx] ?? 0,
  }));

  return {
    currentTrack,
    isPlaying,
    currentTime,
    duration,
    volume,
    isMuted,
    playbackRate,
    shuffle,
    repeatMode,
    eqBands,
    sleepTimerMinutes,
    sleepSecondsLeft,
    audioError,
    analyserRef,
    togglePlay,
    selectTrack,
    seek,
    playNext,
    playPrevious,
    setVolume,
    setIsMuted,
    setPlaybackRate,
    setShuffle,
    cycleRepeatMode,
    setBandGain,
    applyEqPreset,
    configureSleepTimer,
  };
}
