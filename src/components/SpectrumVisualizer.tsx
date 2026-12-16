import React, { useEffect, useRef } from 'react';

interface SpectrumVisualizerProps {
  analyserRef: React.RefObject<AnalyserNode | null>;
  isPlaying: boolean;
  isDark: boolean;
}

export const SpectrumVisualizer: React.FC<SpectrumVisualizerProps> = ({
  analyserRef,
  isPlaying,
  isDark,
}) => {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    let rafId = 0;
    const barCount = 28;
    const fallbackHeights = new Float32Array(barCount).fill(4);

    const draw = () => {
      const width = canvas.width;
      const height = canvas.height;
      ctx.clearRect(0, 0, width, height);

      const analyser = analyserRef.current;
      const dataArray = analyser ? new Uint8Array(analyser.frequencyBinCount) : null;
      if (analyser && dataArray && isPlaying) {
        analyser.getByteFrequencyData(dataArray);
      }

      const gap = 4;
      const barWidth = Math.max(3, (width - gap * (barCount - 1)) / barCount);

      for (let i = 0; i < barCount; i++) {
        let target = 4;
        if (dataArray && isPlaying) {
          const binIndex = Math.min(dataArray.length - 1, Math.floor((i / barCount) * (dataArray.length * 0.7)));
          target = Math.max(4, (dataArray[binIndex] / 255) * (height - 4));
        }

        fallbackHeights[i] += (target - fallbackHeights[i]) * 0.25;
        const barH = fallbackHeights[i];
        const x = i * (barWidth + gap);
        const y = height - barH;

        ctx.fillStyle = isDark
          ? i % 2 === 0
            ? 'rgba(56, 189, 248, 0.85)'
            : 'rgba(125, 211, 252, 0.55)'
          : i % 2 === 0
            ? 'rgba(2, 132, 199, 0.85)'
            : 'rgba(14, 165, 233, 0.5)';

        ctx.beginPath();
        ctx.roundRect(x, y, barWidth, barH, 3);
        ctx.fill();
      }

      rafId = requestAnimationFrame(draw);
    };

    rafId = requestAnimationFrame(draw);
    return () => cancelAnimationFrame(rafId);
  }, [analyserRef, isPlaying, isDark]);

  return (
    <canvas
      ref={canvasRef}
      width={320}
      height={44}
      aria-label="实时音频频谱"
      className="h-11 w-full"
    />
  );
};
