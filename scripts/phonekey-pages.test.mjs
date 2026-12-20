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
  const network = [];
  const opened = [];
  const widgets = [];
  let online = true;
  let serverError = false;
  let claimed = false;
  let skipped = false;
  const cache = {
    async addAll(requests) {
      for (const request of requests) stored.set(request.url, new Response("cached"));
    },
    async put(req, res) { stored.set(typeof req === "string" ? req : req.url, res); },
    async match(req) { return stored.get(typeof req === "string" ? req : req.url)?.clone(); },
  };
  vm.runInNewContext(file("sw.js").toString(), {
    URL, URLSearchParams, Request, Response, TextDecoder, Uint8Array,
    self: {
      registration: { scope },
      addEventListener: (type, callback) => { handlers[type] = callback; },
      skipWaiting: async () => { skipped = true; },
      clients: { claim: async () => { claimed = true; }, openWindow: async url => opened.push(url) },
      widgets: {getByTag: async () => ({definition: {tag: "phonekey-setup"}}), updateByTag: async (tag, data) => widgets.push({tag,data})},
    },
    caches: {
      open: async () => cache,
      keys: async () => ["other-app", "phonekey23-guide-old", "phonekey23-guide-v4", "phonekey23-guide-v5", "phonekey23-guide-v6"],
      delete: async name => { deleted.push(name); },
    },
    fetch: async req => {
      network.push(typeof req === "string" ? req : req.url);
      if (!online) throw Error("offline");
      if (serverError) return new Response("unavailable", {status: 503});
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
  assert.deepEqual(deleted, ["phonekey23-guide-old", "phonekey23-guide-v4", "phonekey23-guide-v5"]);
  assert.ok(stored.has(scope + "phonekey-logo.webp"));
  function request(url, method = "GET", options = {}) {
    let result;
    handlers.fetch({ request: new Request(url, {method, ...options}), respondWith: promise => { result = promise; } });
    return result;
  }
  assert.equal(await (await request(scope)).text(), "latest");
  serverError = true;
  assert.equal(await (await request(scope)).text(), "latest");
  serverError = false;
  online = false;
  assert.equal(await (await request(scope)).text(), "latest");
  assert.equal(await (await request(scope + "activate/")).text(), "cached");
  assert.equal(request(scope + "private-profile.conf"), undefined);
  assert.equal(request("https://example.com/"), undefined);
  assert.equal(request(scope, "POST"), undefined);
  // Private share content is consumed locally, never echoed or sent to fetch.
  const before = network.length;
  const share = await request(scope + "share/", "POST", {
    headers: {"Content-Type": "application/x-www-form-urlencoded"},
    body: new URLSearchParams({text: "PrivateKey=SECRET", url: "https://protonvpn.com/support/wireguard-configurations"}),
  });
  assert.equal(share.status, 303);
  assert.equal(share.headers.get("location"), scope + "share/?provider=proton");
  assert.equal(network.length, before);
  const rejected = await request(scope + "share/", "POST", {
    body: new URLSearchParams({url: "https://evil.example/secret"}),
  });
  assert.equal(rejected.headers.get("location"), scope + "share/?provider=unknown");
  assert.ok([...stored.keys()].every(key => !key.includes("SECRET")));
  assert.ok(widgets.length > 0);
  let widgetWork;
  handlers.widgetclick({action: "check", waitUntil: p => { widgetWork = p; }});
  await widgetWork;
  assert.deepEqual(opened, [scope + "tools/"]);
  online = true;
  for (const type of ["sync", "periodicsync"]) {
    handlers[type]({tag: "phonekey23-refresh-public-guide", waitUntil: p => { work = p; }});
    await work;
  }
  assert.ok(network.includes(scope + "tools/"));
  online = false;
  handlers.sync({tag: "phonekey23-refresh-public-guide", waitUntil: p => { work = p; }});
  await assert.rejects(work);

});

test("advanced manifest capabilities point to implemented in-scope routes", () => {
  assert.equal(manifest.orientation, "any");
  assert.equal(manifest.dir, "ltr");
  assert.equal(manifest.prefer_related_applications, false);
  assert.ok(manifest.related_applications.some(a => a.id === "com.phonekey.vpn"));
  assert.ok(manifest.display_override.includes("tabbed"));
  assert.ok(manifest.display_override.includes("window-controls-overlay"));
  for (const path of ["tools/", "notes/", "share/", "open/"]) {
    const html = file(path + "index.html").toString();
    assert.match(html, /rel="manifest" href="..\/manifest.webmanifest"/);
    assert.match(html, /pwa-tools.js/);
  }
  assert.equal(manifest.file_handlers[0].action, "./tools/");
  assert.equal(manifest.share_target.method, "POST");
  assert.equal(manifest.share_target.action, "./share/");
  assert.equal(manifest.protocol_handlers[0].protocol, "web+phonekey");
  assert.equal(manifest.note_taking.new_note_url, "./notes/");
  assert.ok(manifest.launch_handler.client_mode.includes("navigate-existing"));
  const widget = manifest.widgets[0];
  const template = JSON.parse(file(widget.ms_ac_template));
  assert.ok(template.actions.some(a => a.verb === "check"));
  assert.ok(JSON.parse(file(widget.data)).summary);
  const widgetPreview = file(widget.screenshots[0].src);
  assert.equal(widgetPreview.readUInt32BE(16) + "x" + widgetPreview.readUInt32BE(20), widget.screenshots[0].sizes);
  assert.ok(!("iarc_rating_id" in manifest), "no fabricated rating ID");
  assert.ok(!("scope_extensions" in manifest), "no unverified origins");
});

test("local profile checker shows only structure and never the underlying private key", async () => {
  const listeners = {};
  const input = {value: "file", files: [], addEventListener: (name, fn) => {listeners[name] = fn;}};
  const result = {textContent: ""};
  const clear = {addEventListener: (_, fn) => {listeners.clear = fn;}};
  const nodes = {"config-file": input, "profile-result": result, "clear-profile": clear};
  let launchConsumer;
  vm.runInNewContext(file("pwa-tools.js").toString(), {
    document: {getElementById: id => nodes[id] || null},
    window: {launchQueue: {setConsumer: fn => {launchConsumer = fn;}}},
    location: {href: scope + "tools/"},
    URL,
  });
  const key = "A".repeat(43) + "=";
  const data = "[Interface]\nPrivateKey = " + key + "\nAddress = 10.0.0.2/32\n[Peer]\nPublicKey = " + key + "\nAllowedIPs = 0.0.0.0/0\nEndpoint = vpn.internal.lan:51820";
  await launchConsumer({files:[{getFile:async () => ({name:"test.conf",size:data.length,text:async () => data})}]});
  assert.match(result.textContent, /Basic WireGuard structure recognized/);
  assert.ok(!result.textContent.includes(key));
  const bad = data.replace("vpn.internal.lan", "203.0.113.1");
  await launchConsumer({files:[{getFile:async () => ({name:"test.conf",size:bad.length,text:async () => bad})}]});
  assert.match(result.textContent, /documentation endpoint/);
  const conflict = data + "\nEndpoint = vpn.internal.lan:51821";
  await launchConsumer({files:[{getFile:async () => ({name:"test.conf",size:conflict.length,text:async () => conflict})}]});
  assert.match(result.textContent, /Conflicting repeated/);
  assert.ok(!result.textContent.includes(key));
  listeners.clear();
  assert.equal(result.textContent, "No configuration selected.");
  await launchConsumer({files:[{getFile:async () => ({name:"test.conf",size:2*1024*1024,text:async () => {throw Error("must not read");}})}]});
  assert.match(result.textContent, /no larger than 1 MB/);
});

test("setup notes reject configuration credentials and can save and clear ordinary notes", () => {
  const fields = {};
  const handlers = {};
  const note = {value: ""};
  const status = {textContent: ""};
  const controls = { "setup-note": note, "note-status": status,
    "save-note": {addEventListener: (_, fn) => {handlers.save = fn;}},
    "clear-note": {addEventListener: (_, fn) => {handlers.clear = fn;}},
  };
  vm.runInNewContext(file("pwa-tools.js").toString(), {
    URL, location: {href: scope + "notes/"},
    document: {getElementById: id => controls[id] || null},
    localStorage: {getItem: key => fields[key] ?? null, setItem: (key, value) => {fields[key] = value;}, removeItem: key => {delete fields[key];}},
  });
  note.value = "PrivateKey = SECRET";
  handlers.save();
  assert.match(status.textContent, /Remove credentials/);
  assert.deepEqual(fields, {});
  note.value = "Try a nearby region.";
  handlers.save();
  assert.equal(fields["phonekey23-setup-note-v1"], note.value);
  handlers.clear();
  assert.deepEqual(fields, {});
  assert.equal(note.value, "");
});

test("protocol command and shared link are allowlisted and queries are cleared", () => {
  const run = (path, nodes) => {
    let cleared;
    vm.runInNewContext(file("pwa-tools.js").toString(), {
      URL, location: {href: scope + path, pathname: new URL(path, scope).pathname},
      document: {getElementById: id => nodes[id] || null},
      history: {replaceState: (_, __, url) => {cleared = url;}},
    });
    assert.ok(cleared && !cleared.includes("?"));
  };
  const command = {"command-title": {}, "command-status": {}, "command-link": {}};
  run("open/?command=web%2Bphonekey%3Acheck", command);
  assert.equal(command["command-link"].href, "../tools/");
  const rejected = {"command-title": {}, "command-status": {}, "command-link": {}};
  run("open/?command=https%3A%2F%2Fevil.example", rejected);
  assert.match(rejected["command-status"].textContent, /Unsupported/);
  const share = {"shared-result": {}, "shared-link": {hidden: true}};
  run("share/?provider=octohide", share);
  assert.equal(share["shared-link"].hidden, false);
  assert.match(share["shared-link"].href, /^https:\/\/octohide\.com\/support\//);
  const invalid = {"shared-result": {}, "shared-link": {hidden: true}};
  run("share/?provider=https%3A%2F%2Fevil.example", invalid);
  assert.equal(invalid["shared-link"].hidden, true);
});

test("manifest screenshots are actual correctly sized JPEG files in both form factors", () => {
  function jpegSize(buffer) {
    assert.equal(buffer.readUInt16BE(0), 0xffd8);
    let pos = 2;
    while (pos < buffer.length - 8) {
      assert.equal(buffer[pos], 0xff);
      while (buffer[pos] === 0xff) pos++;
      const marker = buffer[pos++];
      const length = buffer.readUInt16BE(pos);
      if ([0xc0, 0xc1, 0xc2, 0xc3].includes(marker)) {
        return [buffer.readUInt16BE(pos + 5), buffer.readUInt16BE(pos + 3)];
      }
      assert.ok(length >= 2);
      pos += length;
    }
    throw Error("No JPEG frame header");
  }
  assert.deepEqual(manifest.screenshots.map(s => s.form_factor).sort(), ["narrow", "wide"]);
  for (const screenshot of manifest.screenshots) {
    const [width, height] = jpegSize(file(screenshot.src));
    assert.equal(screenshot.sizes, width + "x" + height);
    assert.equal(screenshot.type, "image/jpeg");
    assert.ok(Math.min(width, height) >= 320);
    assert.ok(Math.max(width, height) / Math.min(width, height) <= 2.3);
    assert.equal(screenshot.form_factor, width > height ? "wide" : "narrow");
  }
});
