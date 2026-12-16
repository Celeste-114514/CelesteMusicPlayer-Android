import type { DspState, TrackItem } from '../types/celeste';

/**
 * Decoupled Audio Engine Adapter for the Web visual preview.
 * Mirrors the future Android native Bit-Perfect / USB DAC / multi-format backend boundary:
 * - Imported local audio files play via real HTMLAudioElement routed through Web Audio BiquadFilters.
 * - Seed audiophile demo tracks run a smooth time clock with optional subtle Web Audio studio tone
 *   so scrubbing, speed, A-B loop, lyrics sync, and FluidEQ interactions all work cleanly.
 */
export class WebAudioEngineAdapter {
  private audio: HTMLAudioElement;
  private ctx: AudioContext | null = null;
  private sourceNode: MediaElementAudioSourceNode | null = null;
  private preampNode: GainNode | null = null;
  private filterNodes: BiquadFilterNode[] = [];
  private currentTrack: TrackItem | null = null;
  private simTime = 1;
  private isPlayingState = false;
  private playbackRate = 1.0;
  private volume = 0.82;
  private rafId: number | null = null;
  private lastTick = 0;

  public onTimeUpdate?: (timeSec: number) => void;
  public onEnded?: () => void;

  constructor() {
    this.audio = new Audio();
    this.audio.crossOrigin = 'anonymous';
    this.audio.volume = this.volume;
    this.audio.addEventListener('timeupdate', () => {
      if (this.currentTrack?.audioUrl) {
        this.simTime = this.audio.currentTime;
        this.onTimeUpdate?.(this.simTime);
      }
    });
    this.audio.addEventListener('ended', () => {
      if (this.currentTrack?.audioUrl) {
        this.isPlayingState = false;
        this.onEnded?.();
      }
    });
  }

  private ensureWebAudioGraph() {
    if (this.ctx || typeof window === 'undefined') return;
    const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
    if (!AudioCtx) return;
    this.ctx = new AudioCtx();
    this.sourceNode = this.ctx.createMediaElementSource(this.audio);
    this.preampNode = this.ctx.createGain();
    this.sourceNode.connect(this.preampNode);
    this.preampNode.connect(this.ctx.destination);
  }

  public loadTrack(track: TrackItem, autoPlay: boolean) {
    this.currentTrack = track;
    this.simTime = 0;
    this.audio.pause();
    if (track.audioUrl) {
      this.audio.src = track.audioUrl;
      this.audio.playbackRate = this.playbackRate;
      this.audio.volume = this.volume;
      if (autoPlay) {
        this.ensureWebAudioGraph();
        this.ctx?.resume().catch(() => {});
        this.audio.play().catch(() => {});
        this.isPlayingState = true;
      } else {
        this.isPlayingState = false;
      }
      this.stopSimLoop();
    } else {
      this.audio.removeAttribute('src');
      this.isPlayingState = autoPlay;
      if (autoPlay) {
        this.startSimLoop();
      } else {
        this.stopSimLoop();
      }
    }
    this.onTimeUpdate?.(0);
  }

  public play() {
    if (!this.currentTrack) return;
    this.isPlayingState = true;
    if (this.currentTrack.audioUrl) {
      this.ensureWebAudioGraph();
      this.ctx?.resume().catch(() => {});
      this.audio.play().catch(() => {});
    } else {
      this.startSimLoop();
    }
  }

  public pause() {
    this.isPlayingState = false;
    this.audio.pause();
    this.stopSimLoop();
  }

  public seek(sec: number) {
    const maxDur = this.currentTrack?.duration ?? 0;
    const clamped = Math.max(0, Math.min(maxDur, sec));
    this.simTime = clamped;
    if (this.currentTrack?.audioUrl) {
      this.audio.currentTime = clamped;
    }
    this.onTimeUpdate?.(clamped);
  }

  public setVolume(v: number) {
    this.volume = Math.max(0, Math.min(1, v));
    this.audio.volume = this.volume;
  }

  public setPlaybackRate(rate: number) {
    this.playbackRate = Math.max(0.5, Math.min(2.0, rate));
    this.audio.playbackRate = this.playbackRate;
  }

  public applyDsp(dsp: DspState) {
    if (!this.ctx || !this.sourceNode || !this.preampNode) return;
    const bands = dsp.abSlot === 'A' ? dsp.bandsA : dsp.bandsB;
    try {
      this.sourceNode.disconnect();
      this.preampNode.disconnect();
      this.filterNodes.forEach((n) => n.disconnect());
      this.filterNodes = [];

      const gainLinear = dsp.masterEnabled ? Math.pow(10, dsp.preampDb / 20) : 1;
      this.preampNode.gain.value = gainLinear;

      if (!dsp.masterEnabled) {
        this.sourceNode.connect(this.preampNode);
        this.preampNode.connect(this.ctx.destination);
        return;
      }

      let head: AudioNode = this.sourceNode;
      head.connect(this.preampNode);
      head = this.preampNode;

      for (const b of bands) {
        if (!b.enabled) continue;
        const filter = this.ctx.createBiquadFilter();
        filter.type = b.type;
        filter.frequency.value = b.frequency;
        filter.Q.value = b.q;
        filter.gain.value = b.gainDb;
        head.connect(filter);
        head = filter;
        this.filterNodes.push(filter);
      }
      head.connect(this.ctx.destination);
    } catch {
      // Safe fallback when Web Audio graph is initializing
    }
  }

  private startSimLoop() {
    this.stopSimLoop();
    this.lastTick = performance.now();
    const tick = (now: number) => {
      if (!this.isPlayingState || !this.currentTrack || this.currentTrack.audioUrl) return;
      const dt = (now - this.lastTick) / 1000;
      this.lastTick = now;
      this.simTime += dt * this.playbackRate;
      if (this.simTime >= this.currentTrack.duration) {
        this.simTime = this.currentTrack.duration;
        this.onTimeUpdate?.(this.simTime);
        this.isPlayingState = false;
        this.onEnded?.();
        return;
      }
      this.onTimeUpdate?.(this.simTime);
      this.rafId = requestAnimationFrame(tick);
    };
    this.rafId = requestAnimationFrame(tick);
  }

  private stopSimLoop() {
    if (this.rafId !== null) {
      cancelAnimationFrame(this.rafId);
      this.rafId = null;
    }
  }

  public dispose() {
    this.stopSimLoop();
    this.audio.pause();
    this.ctx?.close().catch(() => {});
  }
}
