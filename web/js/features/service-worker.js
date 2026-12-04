import { t } from '../core/format.js';

// Service worker update flow: never reload silently. When a new worker is waiting,
// show a banner; the reload happens only after the user presses the button.
export function showUpdateBanner(worker) {
  const banner = document.getElementById('update-banner');
  document.getElementById('update-banner-text').textContent = t().updateAvailable;
  const btn = document.getElementById('update-banner-btn');
  btn.textContent = t().updateNow;
  btn.onclick = () => worker.postMessage({ type: 'SKIP_WAITING' });
  banner.classList.remove('hidden');
}

export function setupServiceWorker() {
  // Reload exactly once, after the new worker has taken control.
  let reloading = false;
  navigator.serviceWorker.addEventListener('controllerchange', () => {
    if (reloading) return;
    reloading = true;
    window.location.reload();
  });

  navigator.serviceWorker
    .register('./sw.js', { updateViaCache: 'none' })
    .then((reg) => {
      const trackWaiting = (worker) => {
        if (worker && navigator.serviceWorker.controller) showUpdateBanner(worker);
      };
      if (reg.waiting) trackWaiting(reg.waiting);
      reg.addEventListener('updatefound', () => {
        const worker = reg.installing;
        if (!worker) return;
        worker.addEventListener('statechange', () => {
          if (worker.state === 'installed') trackWaiting(reg.waiting || worker);
        });
      });
      // Check for a newer sw.js / version.js on every app start.
      reg.update().catch(() => {});
    })
    .catch(() => {});
}
