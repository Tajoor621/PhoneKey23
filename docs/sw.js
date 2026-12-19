// Offline companion only. Never intercept VPN traffic or store private profiles.
const PREFIX = "phonekey23-guide-";
const CACHE = PREFIX + "v1";
const ROOT = new URL(self.registration.scope);
const STATIC = [
  "./", "index.html", "activate/", "activate/index.html", "404.html",
  "site.css", "site.js", "manifest.webmanifest", "favicon.svg",
  "apple-touch-icon.png", "fonts/fraunces.ttf", "fonts/outfit.ttf",
  "icons/icon-192.png", "icons/icon-512.png", "icons/maskable-512.png",
].map(path => new URL(path, ROOT).href);
const ALLOWED = new Set(STATIC);

self.addEventListener("install", event => {
  event.waitUntil((async () => {
    const cache = await caches.open(CACHE);
    await cache.addAll(STATIC.map(url => new Request(url, {cache: "reload"})));
    await self.skipWaiting();
  })());
});

self.addEventListener("activate", event => {
  event.waitUntil((async () => {
    const names = await caches.keys();
    await Promise.all(names.filter(name => name.startsWith(PREFIX) && name !== CACHE)
      .map(name => caches.delete(name)));
    await self.clients.claim();
  })());
});

self.addEventListener("fetch", event => {
  const request = event.request;
  if (request.method !== "GET" || !ALLOWED.has(request.url)) return;
  event.respondWith((async () => {
    const cache = await caches.open(CACHE);
    // Network-first keeps release information up to date on GitHub Pages.
    try {
      const response = await fetch(request);
      if (response.ok && response.type !== "opaque") await cache.put(request, response.clone());
      return response;
    } catch (error) {
      return (await cache.match(request)) || Response.error();
    }
  })());
});
