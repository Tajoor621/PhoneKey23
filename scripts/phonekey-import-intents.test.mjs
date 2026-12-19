import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
const source = path => readFileSync(new URL("../phonekey/app/src/main/" + path, import.meta.url), "utf8");
const root = source("java/com/phonekey/vpn/ui/PhoneKeyRoot.kt");
const main = source("java/com/phonekey/vpn/MainActivity.kt");
const manifest = source("AndroidManifest.xml");
test("G4: document selection supports multiple files and displays a result report", () => {
  assert.match(root, /ActivityResultContracts\.OpenMultipleDocuments\(\)/);
  assert.match(root, /vm\.importUris\(/);
  assert.match(root, /Import results/);
});
test("G5: exported content imports require explicit confirmation and use content URIs", () => {
  assert.match(manifest, /android\.intent\.action\.VIEW[\s\S]*?android:scheme="content"[\s\S]*?android:pathPattern="[^"]*conf"/);
  assert.match(manifest, /android\.intent\.action\.SEND/);
  assert.match(manifest, /android:mimeType="text\/plain"/);
  assert.match(main, /scheme\s*==\s*"content"/);
  assert.match(root, /Import selected files\?/);
  assert.match(root, /Skip duplicates/);
  assert.match(root, /Replace duplicates/);
  assert.doesNotMatch(main, /\.importUri\(/, "external activity never imports directly");
});
