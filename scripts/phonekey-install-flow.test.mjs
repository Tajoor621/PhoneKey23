import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import vm from "node:vm";
const read = path => readFileSync(new URL("../" + path, import.meta.url), "utf8");

test("installed setup guide distinguishes itself from the VPN and prioritizes real actions", () => {
  const manifest = JSON.parse(read("docs/manifest.webmanifest"));
  const home = read("docs/index.html");
  assert.equal(manifest.id, "./", "existing PWA identity must remain stable");
  assert.equal(manifest.start_url, "./");
  assert.notEqual(manifest.short_name, "PhoneKey23");
  assert.match(manifest.short_name, /Setup/i);
  const main = home.slice(home.indexOf("<main"), home.indexOf('<section class="section" id="download"'));
  assert.match(main, /href="phonekey:\/\/activate"/);
  assert.match(main, /href="https:\/\/github.com\/Tajoor621\/PhoneKey23\/releases"[^>]*>Download native Android APK</);
  assert.match(main, /href="tools\/">Check a profile</);
  assert.match(main, /This setup guide cannot start a VPN/);
  assert.doesNotMatch(main, /Tap to connect|None selected/, "no simulated VPN controls on the install surface");
  assert.match(home, /data-install-guide hidden/);
  assert.match(read("docs/sw.js"), /PREFIX \+ "v6"/);
});

test("native handoff only opens the main activity through a fresh explicit intent", () => {
  const activity = read("phonekey/app/src/main/java/com/phonekey/vpn/ActivateActivity.kt");
  assert.match(activity, /Intent\.ACTION_VIEW/);
  assert.match(activity, /uri\?\.scheme == "phonekey"/);
  assert.match(activity, /uri\.host == "activate"/);
  assert.match(activity, /startActivity\(Intent\(this, MainActivity::class\.java\)/);
  assert.doesNotMatch(activity, /setContent|ACTION_CONNECT|putExtras|clipData|setData/);
  assert.match(activity, /finish\(\)/);
});

test("standalone detection changes only the installed-guide label, not VPN status", () => {
  const callback = {};
  const label = {hidden: true};
  const install = {hidden: false, addEventListener: () => {}};
  vm.runInNewContext(read("docs/site.js"), {
    document: {
      querySelectorAll: () => [],
      querySelector: s => s === "[data-installed-guide]" ? label : s === "[data-install-guide]" ? install : null,
      currentScript: null,
    },
    window: {
      isSecureContext: false,
      matchMedia: () => ({matches: true, addEventListener: () => {}}),
      addEventListener: (name, fn) => { callback[name] = fn; },
    },
    navigator: {},
  });
  assert.equal(label.hidden, false);
  assert.equal(install.hidden, true);
});

test("Android instrumentation covers the actual handoff and rejects forwarded extras", () => {
  const testCode = read("phonekey/app/src/androidTest/java/com/phonekey/vpn/ConnectFlowTest.kt");
  assert.match(testCode, /fun guideHandoffOpensMainActivityWithoutForwardingExtras/);
  assert.match(testCode, /waitForMonitorWithTimeout/);
  assert.match(testCode, /!main\.intent\.hasExtra\("untrusted"\)/);
});
