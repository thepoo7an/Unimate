// Service worker for the UniMate web PWA.
// Strategy:
//  - Static binaries (fonts/icons): cache-first.
//  - Everything else (HTML/CSS/JS/manifest): network-first, falling back to cache offline.
// Updates: a new worker installs and then WAITS. The page shows an "update available"
// banner and only activates the new worker when the user asks (SKIP_WAITING).
importScripts('./version.js');

const VERSION = self.UNIMATE_WEB_VERSION;
const CACHE_NAME = `unimate-web-${VERSION}`;
const ASSETS = [
  './',
  './index.html',
  './fonts/vazirmatn.ttf',
  './icons/icon-192.png',
  './icons/icon-512.png',
  './js/app.js',
  './js/attachments.js',
  './js/core/charts.js',
  './js/core/format.js',
  './js/core/shell.js',
  './js/core/state.js',
  './js/domain.js',
  './js/errorlog.js',
  './js/features/search.js',
  './js/features/service-worker.js',
  './js/features/task-reminders.js',
  './js/i18n.js',
  './js/jalali.js',
  './js/planning.js',
  './js/reminders.js',
  './js/screens/calendar.js',
  './js/screens/courses.js',
  './js/screens/dashboard.js',
  './js/screens/focus.js',
  './js/screens/gpa.js',
  './js/screens/settings.js',
  './js/screens/timetable.js',
  './js/store.js',
  './manifest.webmanifest',
  './styles.css',
  './version.js',
];

self.addEventListener('install', (event) => {
  // Do NOT skipWaiting here: the user confirms the update from the page banner.
  event.waitUntil(caches.open(CACHE_NAME).then((cache) => cache.addAll(ASSETS)));
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) => Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k))))
      .then(() => self.clients.claim()),
  );
});

self.addEventListener('message', (event) => {
  if (event.data && event.data.type === 'SKIP_WAITING') {
    self.skipWaiting();
  }
});

// Tapping a task reminder focuses the open app, or opens it.
self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  event.waitUntil(
    self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then((clients) => {
      if (clients.length) return clients[0].focus();
      return self.clients.openWindow('./index.html');
    }),
  );
});

function isStaticBinaryAsset(url) {
  return url.pathname.includes('/fonts/') || url.pathname.includes('/icons/');
}

function putInCache(request, response) {
  if (response && response.status === 200) {
    const clone = response.clone();
    caches.open(CACHE_NAME).then((cache) => cache.put(request, clone));
  }
  return response;
}

self.addEventListener('fetch', (event) => {
  if (event.request.method !== 'GET') return;
  const url = new URL(event.request.url);
  if (url.origin !== self.location.origin) return;

  if (isStaticBinaryAsset(url)) {
    event.respondWith(
      caches.match(event.request, { ignoreSearch: true }).then((cached) => {
        if (cached) return cached;
        return fetch(event.request).then((response) => putInCache(event.request, response));
      }),
    );
    return;
  }

  event.respondWith(
    fetch(event.request, { cache: 'no-store' })
      .then((response) => putInCache(event.request, response))
      .catch(() =>
        caches.match(event.request, { ignoreSearch: true }).then((cached) => cached || caches.match('./index.html')),
      ),
  );
});
