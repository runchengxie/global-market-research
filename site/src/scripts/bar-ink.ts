import { registerPreprocessor } from 'echarts/core';

type Series = {type?: string; itemStyle?: {decal?: unknown}};

// ECharts preprocesses a private option copy. Keep explicit colors, sign and scale.
// In grouped plots the first bar series stays solid. Leave other series alone.
export function printBars(option: unknown) {
  if (!option || typeof option !== 'object' || !('series' in option)) return;
  const rows = Array.isArray(option.series) ? option.series : [option.series];
  const bars: Series[] = rows.filter(row => row?.type === 'bar');
  bars.forEach((bar, index) => {
    if ((bars.length > 1 && index === 0) || bar.itemStyle?.decal !== undefined) return;
    bar.itemStyle = {
      ...bar.itemStyle,
      decal: {
        symbol: 'rect', symbolSize: 1, color: 'rgba(255,253,244,0.56)',
        dashArrayX: [1, 0], dashArrayY: [1, 3 + Math.floor(index / 3)],
        rotation: index % 2 ? Math.PI / 4 : -Math.PI / 4
      }
    };
  });
}

registerPreprocessor(printBars);
