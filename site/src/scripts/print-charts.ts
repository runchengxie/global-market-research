// Loading a chart on demand and preparing a print job must share one mount.
const pending = new Set<() => Promise<void>>();

export function observeChart(root: Element, mount: () => Promise<void>) {
  let loading: Promise<void> | undefined;
  const start = () => {
    observer?.disconnect();
    loading ??= mount().finally(() => pending.delete(start));
    return loading;
  };
  const observer = typeof IntersectionObserver === 'undefined' ? null :
    new IntersectionObserver(entries => {
      if (entries.some(entry => entry.isIntersecting)) void start();
    }, {rootMargin:'200px'});
  pending.add(start);
  if (observer) observer.observe(root);
  else void start();
}

export async function printCharts() {
  await Promise.all([...pending].map(start => start()));
  await new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve)));
  window.print();
}
