// Offline setup companion: never intercept VPN traffic or cache private files.
const PREFIX = "phonekey23-guide-";
const CACHE = PREFIX + "v6";
const ROOT = new URL(self.registration.scope);
const TAG = "phonekey23-refresh-public-guide";
const STATIC = [
  "./", "index.html", "activate/", "activate/index.html", "404.html",
  "tools/", "tools/index.html", "notes/", "notes/index.html",
  "share/", "share/index.html", "open/", "open/index.html",
  "site.css", "site.js", "pwa-tools.js", "manifest.webmanifest", "favicon.svg",
  "apple-touch-icon.png", "phonekey-logo.webp", "fonts/fraunces.ttf", "fonts/outfit.ttf",
  "icons/icon-192.png", "icons/icon-512.png", "icons/maskable-512.png",
  "screenshots/phonekey-wide.jpg", "screenshots/phonekey-narrow.jpg", "screenshots/widget-preview.png",
  "widgets/setup-template.json", "widgets/setup-data.json",
].map(path => new URL(path, ROOT).href);
const ALLOWED = new Set(STATIC);
const REFRESH = ["./", "index.html", "activate/", "tools/", "notes/", "share/", "open/", "widgets/setup-data.json"];
const SHARE = new URL("share/", ROOT);
const OPEN = new URL("open/", ROOT);
const GUIDE_URLS = new Map([
  ["https://octohide.com/support/android-tutorials/how-to-export-and-use-wireguard-configuration-file", "octohide"],
  ["https://protonvpn.com/support/wireguard-configurations", "proton"],
]);

async function refreshPublicGuide() {
  const cache = await caches.open(CACHE);
  // Fetch all documents before writing so a network failure cannot replace
  // cached content with an incomplete/erroneous refresh.
  const updates = await Promise.all(REFRESH.map(async path => {
    const url = new URL(path, ROOT).href;
    const response = await fetch(new Request(url, {cache: "reload"}));
    if (!response.ok || response.type === "opaque") throw Error("Public guide refresh failed");
    return [url, response];
  }));
  await Promise.all(updates.map(([url, response]) => cache.put(url, response)));
}

async function cachedPublic(url) {
  const cache = await caches.open(CACHE);
  try {
    const response = await fetch(url);
    if (response.ok && response.type !== "opaque") {
      // Quota/cache errors must not turn a valid network response into a blank page.
      try { await cache.put(url, response.clone()); } catch {}
      return response;
    }
    return (await cache.match(url)) || response;
  } catch {
    return (await cache.match(url)) || Response.error();
  }
}

// Share ONLY public, known provider guide URLs. No shared text, files, keys or
// arbitrary URL are echoed, persisted, forwarded or included in the redirect.
async function shareProvider(request) {
  let provider = "unknown";
  try {
    if (!request.headers.get("content-type")?.startsWith("application/x-www-form-urlencoded")) throw Error("Invalid share");
    const reader = request.body?.getReader();
    if (!reader) throw Error("Missing share");
    const chunks = [];
    let size = 0;
    while (true) {
      const {done, value} = await reader.read();
      if (done) break;
      size += value.byteLength;
      if (size > 16384) { await reader.cancel(); throw Error("Share too large"); }
      chunks.push(value);
    }
    const bytes = new Uint8Array(size);
    let at = 0;
    for (const chunk of chunks) { bytes.set(chunk, at); at += chunk.byteLength; }
    const form = new URLSearchParams(new TextDecoder().decode(bytes));
    for (const field of ["url", "text", "title"]) {
      const text = form.get(field) || "";
      for (const candidate of text.match(/https:\/\/[^\s<>"']+/g) || []) {
        try {
          const url = new URL(candidate);
          if (url.username || url.password || url.search || url.hash) continue;
          const key = url.href.replace(/\/$/, "");
          if (GUIDE_URLS.has(key)) { provider = GUIDE_URLS.get(key); break; }
        } catch {}
      }
      if (provider !== "unknown") break;
    }
  } catch {}
  const destination = new URL(SHARE);
  destination.searchParams.set("provider", provider);
  return Response.redirect(destination.href, 303);
}

async function renderWidget() {
  if (!self.widgets) return;
  const widget = await self.widgets.getByTag("phonekey-setup");
  if (!widget) return;
  const tpl = await cachedPublic(new URL("widgets/setup-template.json", ROOT).href);
  const data = await cachedPublic(new URL("widgets/setup-data.json", ROOT).href);
  if (!tpl.ok || !data.ok) return;
  await self.widgets.updateByTag("phonekey-setup", {template: await tpl.text(), data: await data.text()});
}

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
    await Promise.all(names.filter(name => name.startsWith(PREFIX) && name !== CACHE).map(name => caches.delete(name)));
    await self.clients.claim();
    await renderWidget().catch(() => {});
  })());
});

self.addEventListener("fetch", event => {
  const request = event.request;
  const url = new URL(request.url);
  if (request.method === "POST" && url.href === SHARE.href) {
    event.respondWith(shareProvider(request));
    return;
  }
  if (request.method !== "GET") return;
  // Protocol and share navigations can have parameters; serve their fixed
  // local HTML shell without sending or caching the query string.
  if (request.mode === "navigate" && url.origin === ROOT.origin &&
      (url.pathname === OPEN.pathname || url.pathname === SHARE.pathname)) {
    const fixed = new URL(url.pathname, ROOT).href;
    event.respondWith(cachedPublic(fixed));
    return;
  }
  if (!ALLOWED.has(request.url)) return;
  event.respondWith(cachedPublic(request.url));
});

self.addEventListener("message", event => {
  if (event.data?.type !== "REFRESH_PUBLIC_GUIDE" || !event.ports?.[0]) return;
  event.waitUntil(refreshPublicGuide()
    .then(() => event.ports[0].postMessage({ok: true}))
    .catch(() => event.ports[0].postMessage({ok: false})));
});

self.addEventListener("sync", event => {
  if (event.tag === TAG) event.waitUntil(refreshPublicGuide());
});
self.addEventListener("periodicsync", event => {
  if (event.tag === TAG) event.waitUntil(refreshPublicGuide().then(() => renderWidget().catch(() => {})));
});
self.addEventListener("widgetinstall", event => {
  if (event.widget?.definition?.tag === "phonekey-setup") event.waitUntil(renderWidget());
});
self.addEventListener("widgetclick", event => {
  const target = event.action === "providers" ? "./#providers" : event.action === "check" ? "./tools/" : null;
  if (target) event.waitUntil(self.clients.openWindow(new URL(target, ROOT).href));
});
