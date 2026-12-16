const CACHE_NAME = 'goecar-storinglog-v2';

const RELATIVE_SHELL_PATHS = [
  './',
  './index.html',
  './manifest.json',
  './icons/favicon-32.png',
  './icons/icon-192.png',
  './icons/icon-512.png',
  './icons/apple-touch-icon.png',
];

function getScopeBaseUrl() {
  return new URL('./', self.location.href).href;
}

self.addEventListener('install', (event) => {
  event.waitUntil(
    (async () => {
      const base = getScopeBaseUrl();
      const cache = await caches.open(CACHE_NAME);
      const shellUrls = RELATIVE_SHELL_PATHS.map((p) => new URL(p, base).href);
      await cache.addAll(shellUrls);

      // Discover and precache built Vite JS/CSS/font assets referenced by index.html
      try {
        const indexUrl = new URL('./index.html', base).href;
        const res = await fetch(indexUrl, { cache: 'no-store' });
        if (res.ok) {
          const html = await res.text();
          const assetMatches = html.match(/(?:\.?\/)?assets\/[^"'\s>]+/g) || [];
          const uniqueAssetUrls = Array.from(
            new Set(assetMatches.map((m) => new URL(m, base).href))
          );
          if (uniqueAssetUrls.length > 0) {
            await cache.addAll(uniqueAssetUrls);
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

  const base = getScopeBaseUrl();
  const indexUrl = new URL('./index.html', base).href;

  // Navigation requests: network-first with cached index.html fallback for offline launch
  if (request.mode === 'navigate') {
    event.respondWith(
      (async () => {
        try {
          const networkResponse = await fetch(request);
          const cache = await caches.open(CACHE_NAME);
          cache.put(indexUrl, networkResponse.clone());
          return networkResponse;
        } catch {
          const cached =
            (await caches.match(indexUrl)) || (await caches.match(base));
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
