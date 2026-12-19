import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { createHash } from "node:crypto";
import vm from "node:vm";

const docs = new URL("../docs/", import.meta.url);
const file = name => readFileSync(new URL(name, docs));
const scope = "https://tajoor621.github.io/PhoneKey23/";
const manifest = JSON.parse(file("manifest.webmanifest"));

test("manifest is scoped to the Pages project and is explicit about native VPN", () => {
  assert.equal(new URL(manifest.id, scope).href, scope);
  assert.equal(new URL(manifest.start_url, scope).href, scope);
  assert.equal(new URL(manifest.scope, scope).href, scope);
  assert.equal(manifest.display, "standalone");
  assert.ok(manifest.name && manifest.short_name && manifest.description.includes("does not connect"));
  assert.equal(manifest.icons.length, 3);
  for (const icon of manifest.icons) {
    const png = file(icon.src);
    assert.equal(png.subarray(1, 4).toString(), "PNG");
    assert.equal(icon.sizes, png.readUInt32BE(16) + "x" + png.readUInt32BE(20));
  }
  assert.ok(manifest.icons.some(icon => icon.purpose === "maskable" && icon.sizes === "512x512"));
});

test("both project pages link the manifest and service worker registration", () => {
  const home = file("index.html").toString();
  const activate = file("activate/index.html").toString();
  assert.match(home, /rel="manifest" href="manifest.webmanifest"/);
  assert.match(activate, /rel="manifest" href="..\/manifest.webmanifest"/);
  for (const page of [home, activate]) {
    assert.match(page, /worker-src 'self'/);
    assert.match(page, /manifest-src 'self'/);
    assert.match(page, /<script src="(?:\.\.\/)?site.js"/);
  }
  assert.match(file("site.js").toString(), /serviceWorker.register\(new URL\("sw.js", script.src\)\)/);
  const jsonLd = home.match(/<script type="application\/ld\+json">([\s\S]+?)<\/script>/)[1];
  const hash = createHash("sha256").update(jsonLd).digest("base64");
  assert.ok(home.includes("sha256-" + hash));
  assert.match(home, /id="providers"/);
  assert.match(home, /octohide\.com\/support/);
  assert.match(home, /protonvpn\.com\/support\/wireguard-configurations/);
});

test("worker precaches the guide, recovers offline, and leaves private/external traffic alone", async () => {
  const handlers = {};
  const stored = new Map();
  const deleted = [];
  let online = true;
  let claimed = false;
  let skipped = false;
  const cache = {
    async addAll(requests) {
      for (const request of requests) stored.set(request.url, new Response("cached"));
    },
    async put(req, res) { stored.set(req.url, res); },
    async match(req) { return stored.get(req.url); },
  };
  vm.runInNewContext(file("sw.js").toString(), {
    URL, Request, Response,
    self: {
      registration: { scope },
      addEventListener: (type, callback) => { handlers[type] = callback; },
      skipWaiting: async () => { skipped = true; },
      clients: { claim: async () => { claimed = true; } },
    },
    caches: {
      open: async () => cache,
      keys: async () => ["other-app", "phonekey23-guide-old", "phonekey23-guide-v1"],
      delete: async name => { deleted.push(name); },
    },
    fetch: async () => {
      if (!online) throw Error("offline");
      return new Response("latest");
    },
  });
  let work;
  handlers.install({ waitUntil: promise => { work = promise; } });
  await work;
  assert.ok(skipped);
  assert.ok(stored.has(scope));
  assert.ok(stored.has(scope + "activate/"));
  assert.ok([...stored.keys()].every(url => url.startsWith(scope)));
  handlers.activate({ waitUntil: promise => { work = promise; } });
  await work;
  assert.ok(claimed);
  assert.deepEqual(deleted, ["phonekey23-guide-old"]);
  function request(url, method = "GET") {
    let result;
    handlers.fetch({ request: new Request(url, {method}), respondWith: promise => { result = promise; } });
    return result;
  }
  assert.equal(await (await request(scope)).text(), "latest");
  online = false;
  assert.equal(await (await request(scope)).text(), "latest");
  assert.equal(await (await request(scope + "activate/")).text(), "cached");
  assert.equal(request(scope + "private-profile.conf"), undefined);
  assert.equal(request("https://example.com/"), undefined);
  assert.equal(request(scope, "POST"), undefined);
});
