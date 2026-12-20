import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
const read = path => readFileSync(new URL("../" + path, import.meta.url));
const text = path => read(path).toString("utf8");
const pngSize = path => {
  const b = read(path);
  assert.equal(b.subarray(0, 8).toString("hex"), "89504e470d0a1a0a", path);
  return [b.readUInt32BE(16), b.readUInt32BE(20)];
};
test("owner artwork is shared across native, Pages, and companion surfaces", () => {
  const artwork = read("docs/phonekey-logo.webp");
  assert.ok(artwork.subarray(8, 12).toString() === "WEBP");
  assert.deepEqual(read("public/phonekey-logo.webp"), artwork);
  assert.deepEqual(read("phonekey/app/src/main/res/drawable-nodpi/phonekey_logo.webp"), artwork);
  assert.match(text("docs/index.html"), /phonekey-logo\.webp/);
  assert.match(text("docs/sw.js"), /phonekey-logo\.webp/);
  assert.match(text("src/components/phonekey/PhoneKeyApp.tsx"), /phonekey-logo\.webp/);
  assert.match(text("phonekey/app/src/main/java/com/phonekey/vpn/ui/home/HomeScreen.kt"), /R\.drawable\.phonekey_logo/);
});
test("launcher and web icons retain expected sizes", () => {
  for (const [path, size] of [
    ["docs/icons/icon-192.png", 192], ["docs/icons/icon-512.png", 512], ["docs/icons/maskable-512.png", 512],
    ["docs/apple-touch-icon.png", 180], ["public/__grok/icon-180.png", 180],
    ["phonekey/app/src/main/res/drawable-nodpi/phonekey_launcher.png", 432],
    ["phonekey/app/src/main/res/drawable-nodpi/phonekey_adaptive.png", 432],
  ]) assert.deepEqual(pngSize(path), [size, size], path);
  assert.match(text("phonekey/app/src/main/res/drawable/ic_launcher_foreground.xml"), /phonekey_adaptive/);
  assert.match(text("phonekey/app/src/main/res/mipmap-anydpi/ic_launcher.xml"), /phonekey_launcher/);
  assert.match(text("docs/favicon.svg"), /data:image\/png;base64,/);
  assert.equal(text("public/favicon.svg"), text("docs/favicon.svg"));
});

test("PhoneKey identity matches the loved-ones bio across current product surfaces", () => {
  const home = text("docs/index.html");
  const native = text("phonekey/app/src/main/java/com/phonekey/vpn/ui/home/HomeScreen.kt");
  const companion = text("src/components/phonekey/PhoneKeyApp.tsx");
  for (const surface of [home, native, companion]) {
    assert.match(surface, /Connect loved ones through phone/i);
    assert.doesNotMatch(surface, /Ali Mubarik|Chauffeur/);
  }
  assert.match(text("docs/activate/index.html"), /\.\.\/icons\/icon-192\.png/);
  assert.match(home, /phonekey-logo\.webp" width="96" height="96"/);
  assert.match(companion, /width=\{96\} height=\{96\}/);
  assert.match(native, /Modifier\.size\(84\.dp\)/);
  // Both PWA surfaces use the same app artwork.
  assert.deepEqual(read("docs/apple-touch-icon.png"), read("public/__grok/icon-180.png"));
});
