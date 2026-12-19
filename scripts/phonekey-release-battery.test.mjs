import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
const read = path => readFileSync(new URL("../" + path, import.meta.url), "utf8");
test("G16: release shrinking is enabled but debug is unminified; reflective models are preserved", () => {
  const build = read("phonekey/app/build.gradle.kts");
  assert.match(build, /debug\s*\{\s*isMinifyEnabled\s*=\s*false/);
  assert.match(build, /release\s*\{\s*isMinifyEnabled\s*=\s*true/);
  const rules = read("phonekey/app/proguard-rules.pro");
  assert.match(rules, /-keep class com\.wireguard\.\*\*/);
  assert.match(rules, /-keep class com\.phonekey\.vpn\.domain\.model\.\*\*/);
  assert.match(rules, /-keep class androidx\.compose\.runtime\.\*\*/);
});
test("G17: battery optimization is optional and opens system settings without direct exemption permission", () => {
  const settings = read("phonekey/app/src/main/java/com/phonekey/vpn/ui/settings/SettingsScreen.kt");
  assert.match(settings, /ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS/);
  assert.match(settings, /Not now/);
  assert.match(settings, /Battery optimization/);
  assert.doesNotMatch(read("phonekey/app/src/main/AndroidManifest.xml"), /REQUEST_IGNORE_BATTERY_OPTIMIZATIONS/);
});
