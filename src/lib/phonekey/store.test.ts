import test from "node:test";
import assert from "node:assert/strict";
import { EMPTY_FIELDS } from "./parse.ts";

const contents = new Map<string, string>();
const storage = { getItem: (key: string) => contents.get(key) ?? null, setItem: (key: string, value: string) => contents.set(key, value), removeItem: (key: string) => contents.delete(key) };
Object.defineProperty(globalThis, "window", { configurable: true, value: { setTimeout: () => 0, clearTimeout: () => {} } });
Object.defineProperty(globalThis, "localStorage", { configurable: true, value: storage });
const { usePhoneKey } = await import("./store.ts");
// Disposable synthetic 32-byte values created only for this test; no provider credentials.
const privateKey = Buffer.alloc(32, 19).toString("base64");
const publicKey = Buffer.alloc(32, 27).toString("base64");
const config = `[Interface]\nPrivateKey = ${privateKey}\nAddress = 10.7.0.2/32\n[Peer]\nPublicKey = ${publicKey}\nAllowedIPs = 0.0.0.0/0\nEndpoint = localhost:51820\n`;
const bundle = JSON.stringify({phonekey: 1, profiles: [{name: "test", rawConfig: config}]});
const fields = {...EMPTY_FIELDS, privateKey, publicKey, address: "10.7.0.2/32", endpoint: "localhost:51820"};
test("G15: import and form are check-only by default, never saving key material", () => {
  const state = usePhoneKey.getState();
  for (const action of [() => state.importText(config, "test"), () => state.importBundle(bundle), () => state.saveManual("test", fields), () => state.saveRaw(null, "test", config)]) {
    assert.equal(action(), false);
    assert.match(usePhoneKey.getState().banner ?? "", /not stored/i);
    assert.equal(usePhoneKey.getState().profiles.length, 0);
  }
  assert.equal(usePhoneKey.getState().profiles.length, 0);
  assert.ok(!contents.get("phonekey")?.includes(privateKey));
  assert.match(usePhoneKey.getState().banner ?? "", /not stored/i);
});
test("G15: explicit opt-in saves and existing profiles remain intact when checking edits", () => {
  assert.equal(usePhoneKey.getState().importText(config, "test", true), true);
  const original = usePhoneKey.getState().profiles[0];
  assert.ok(contents.get("phonekey")?.includes(privateKey));
  const change = config.replace("10.7.0.2", "10.7.0.3");
  assert.equal(usePhoneKey.getState().saveRaw(original.id, "test", change), false);
  assert.equal(usePhoneKey.getState().profiles[0].rawConfig, original.rawConfig);
  assert.equal(usePhoneKey.getState().saveRaw(original.id, "test", change, true), true);
  assert.match(usePhoneKey.getState().profiles[0].rawConfig, /10\.7\.0\.3/);
});

test("G15: profile bundles are persisted only by explicit opt-in", () => {
  usePhoneKey.setState({profiles: []});
  assert.equal(usePhoneKey.getState().importBundle(bundle), false);
  assert.equal(usePhoneKey.getState().profiles.length, 0);
  assert.equal(usePhoneKey.getState().importBundle(bundle, true), true);
  assert.equal(usePhoneKey.getState().profiles.length, 1);
});
