import { closeModal, navigate, render } from './core/shell.js';
import { migrateInlineAttachments, store, ui } from './core/state.js';
import { setupServiceWorker } from './features/service-worker.js';
import { openSearchModal } from './features/search.js';
import { startReminderLoop } from './features/task-reminders.js';

export function initShell() {
  document.querySelectorAll('[data-nav-route]').forEach((btn) => {
    btn.addEventListener('click', () => navigate(btn.getAttribute('data-nav-route')));
  });
  document.getElementById('topbar-settings-btn').addEventListener('click', () => navigate('settings'));
  document.getElementById('topbar-search-btn').addEventListener('click', openSearchModal);
  document.getElementById('topbar-back-btn').addEventListener('click', () => navigate('dashboard'));
  document.getElementById('modal-backdrop').addEventListener('click', (e) => {
    if (e.target.id === 'modal-backdrop') closeModal();
  });

  const installBtn = document.getElementById('install-pwa-btn');
  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault();
    ui.deferredInstallPrompt = e;
    render();
  });
  installBtn.addEventListener('click', async () => {
    if (!ui.deferredInstallPrompt) return;
    ui.deferredInstallPrompt.prompt();
    await ui.deferredInstallPrompt.userChoice;
    ui.deferredInstallPrompt = null;
    render();
  });

  if (window.matchMedia) {
    window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', () => {
      if (store.state.preferences.themeMode === 'SYSTEM') render();
    });
  }

  if ('serviceWorker' in navigator) {
    setupServiceWorker();
  }

  startReminderLoop();
  render();
  migrateInlineAttachments().then(() => render()).catch(() => {});
}

initShell();
