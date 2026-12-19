import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
const source = path => readFileSync(new URL("../phonekey/app/src/main/" + path, import.meta.url), "utf8");
test("G9: activity, QR dialog, and camera scanner have explicit secure-window protection", () => {
  assert.match(source("java/com/phonekey/vpn/MainActivity.kt"), /window\.addFlags\(WindowManager\.LayoutParams\.FLAG_SECURE\)/);
  assert.match(source("java/com/phonekey/vpn/ui/profiles/ProfileScreens.kt").split("fun QrDialog")[1], /securePolicy\s*=\s*SecureFlagPolicy\.SecureOn/);
  assert.match(source("java/com/phonekey/vpn/SecureCaptureActivity.kt"), /FLAG_SECURE/);
  assert.match(source("java/com/phonekey/vpn/ui/PhoneKeyRoot.kt"), /setCaptureActivity\(SecureCaptureActivity::class\.java\)/);
  assert.match(source("AndroidManifest.xml"), /android:name="\.SecureCaptureActivity"[\s\S]*?android:exported="false"/);
});
