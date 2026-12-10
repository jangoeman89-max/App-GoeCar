const CACHE_NAME = 'goecar-storinglog-v1';

const APP_SHELL_URLS = [
  '/',
  '/index.html',
  '/manifest.json',
  '/fonts/space_grotesk.ttf',
  '/fonts/plus_jakarta_sans.ttf',
  '/fonts/jetbrains_mono.ttf',
  '/icons/favicon-32.png',
  '/icons/icon-192.png',
  '/icons/icon-512.png',
  '/icons/apple-touch-icon.png',
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    (async () => {
      const cache = await caches.open(CACHE_NAME);
      await cache.addAll(APP_SHELL_URLS);

      // Discover and precache built Vite JS/CSS asset chunks referenced by index.html
      try {
        const res = await fetch('/index.html', { cache: 'no-store' });
        if (res.ok) {
          const html = await res.text();
          const assetMatches = html.match(/\/assets\/[^"'\s>]+/g) || [];
          const uniqueAssets = Array.from(new Set(assetMatches));
          if (uniqueAssets.length > 0) {
            await cache.addAll(uniqueAssets);
          }
        }
      } catch {
        // Ignore if offline during install
      }

      await self.skipWaiting();
    })()
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    (async () => {
      const keys = await caches.keys();
      await Promise.all(
        keys
          .filter((key) => key !== CACHE_NAME)
          .map((key) => caches.delete(key))
      );
      await self.clients.claim();
    })()
  );
});

self.addEventListener('fetch', (event) => {
  const { request } = event;
  if (request.method !== 'GET') return;

  const url = new URL(request.url);
  if (url.origin !== self.location.origin) {
    // Do not intercept external requests (e.g., optional online VIN API lookup)
    return;
  }

  // Navigation requests: network-first with cached /index.html fallback for offline launch
  if (request.mode === 'navigate') {
    event.respondWith(
      (async () => {
        try {
          const networkResponse = await fetch(request);
          const cache = await caches.open(CACHE_NAME);
          cache.put('/index.html', networkResponse.clone());
          return networkResponse;
        } catch {
          const cached =
            (await caches.match('/index.html')) || (await caches.match('/'));
          return cached || Response.error();
        }
      })()
    );
    return;
  }

  // Static same-origin assets: cache-first, updating cache in background
  event.respondWith(
    (async () => {
      const cache = await caches.open(CACHE_NAME);
      const cached = await cache.match(request);
      if (cached) {
        fetch(request)
          .then((res) => {
            if (res && res.ok) {
              cache.put(request, res.clone());
            }
          })
          .catch(() => undefined);
        return cached;
      }

      try {
        const networkResponse = await fetch(request);
        if (networkResponse && networkResponse.ok) {
          cache.put(request, networkResponse.clone());
        }
        return networkResponse;
      } catch {
        return Response.error();
      }
    })()
  );
});
