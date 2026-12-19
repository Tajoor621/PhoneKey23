import assert from "node:assert/strict";
import test from "node:test";
import { EMPTY_FIELDS, generateWireGuard, importConfig, importProfileBundle, isDocumentationEndpoint, peerPublicKey } from "./parse.ts";

const privateKey = "yAnz5TF+lXXJte14tji3zlMNq+hd2rYUIgJBgB3fBmk=";
const publicKey = "HIgo9xNzJMWLKASShiTqIybxZ0U3wGLiUeJ1PKf8ykw=";
const profile = `[Interface]
PrivateKey = ${privateKey} # client
Address = 10.0.0.2/32

[Peer]
PublicKey = ${publicKey}
AllowedIPs = 0.0.0.0/0
Endpoint = wg.internal.lan:51820
`;

test("imports a real endpoint and inline comments", () => {
  const result = importConfig(profile);
  assert.equal(result.protocol, "WIREGUARD");
  assert.equal(result.endpoint, "wg.internal.lan:51820");
  assert.equal(peerPublicKey(result.rawConfig), publicKey);
});

test("rejects reserved endpoints in all peers and malformed ports", () => {
  const second = `[Peer]\nPublicKey = ${publicKey}\nAllowedIPs = 10.1.0.0/24\nEndpoint = example.com.:51820`;
  assert.throws(() => importConfig(profile + second), /documentation/);
  assert.throws(() => importConfig(profile.replace("51820", "65536")), /Endpoint/);
  assert.throws(() => importConfig(profile.replace("wg.internal.lan:51820", "[2001:db8::17]:51820")), /documentation/);
  assert.equal(isDocumentationEndpoint("[fd00::1]:51820"), false);
  assert.equal(importConfig(profile.replace("wg.internal.lan:51820", "[fd00::1]:51820")).name, "fd00::1");
});

test("validates manual keepalive", () => {
  const fields = { ...EMPTY_FIELDS, privateKey, publicKey, address: "10.0.0.2/32", endpoint: "localhost:51820" };
  assert.equal(generateWireGuard("Home", fields).name, "Home");
  assert.throws(() => generateWireGuard("Home", { ...fields, keepalive: "-1" }), /PersistentKeepalive/);
});

test("bundle import skips duplicates and rejects malformed input", () => {
  const bundle = JSON.stringify({ phonekey: 1, profiles: [{ name: "A", rawConfig: profile }, { name: "B", rawConfig: profile }, { rawConfig: {} }] });
  const imported = importProfileBundle(bundle, []);
  assert.equal(imported.imported, 1);
  assert.equal(imported.skipped, 1);
  assert.equal(imported.failed, 1);
  assert.throws(() => importProfileBundle("null", []), /not a PhoneKey/);
  assert.equal(importProfileBundle(bundle, [profile]).imported, 0);
});

test("rejects conflicting singleton settings and keeps distinct configurations sharing a server key", () => {
  assert.throws(() => importConfig(profile + "Endpoint = 203.0.113.1:51820"), /repeated/);
  assert.throws(() => importConfig(profile + "[Interface]\nAddress = 10.0.1.1/32"), /exactly one/);
  const other = profile.replace("10.0.0.2", "10.0.0.3");
  const equivalent = profile.replace("Address = ", "ADDRESS= ") + "# comment";
  const bundle = JSON.stringify({phonekey: 1, profiles: [profile, other, equivalent].map(rawConfig => ({rawConfig}))});
  const result = importProfileBundle(bundle, []);
  assert.equal(result.imported, 2);
  assert.equal(result.skipped, 1);
  assert.equal(importProfileBundle(bundle, [profile]).profiles[0].address, "10.0.0.3/32");
});

import { readFileSync } from "node:fs";
const sharedFixtures = JSON.parse(readFileSync(new URL("../../../phonekey/core/src/test/resources/wireguard-fixtures.json", import.meta.url), "utf8")) as Array<{
  id: string; interface?: string[]; peers?: string[][]; raw?: string; expected: string;
}>;
for (const fixture of sharedFixtures) {
  test("shared fixture: " + fixture.id, () => {
    const syntheticPrivate = Buffer.alloc(32, 19).toString("base64");
    const syntheticPublic = Buffer.alloc(32, 27).toString("base64");
    const raw = fixture.raw ?? [
      "[Interface]", "PrivateKey = " + syntheticPrivate, ...(fixture.interface ?? ["Address = 10.0.0.2/32"]),
      ...(fixture.peers ?? [["AllowedIPs = 0.0.0.0/0", "Endpoint = localhost:51820"]])
        .flatMap(peer => ["[Peer]", "PublicKey = " + syntheticPublic, ...peer]),
    ].join("\n");
    if (fixture.expected === "valid") assert.equal(importConfig(raw).protocol, "WIREGUARD");
    else assert.throws(() => importConfig(raw), error => error instanceof Error && error.message.toLowerCase().includes(fixture.expected.toLowerCase()));
  });
}

test("G1 strips wg-quick directives without retaining shell commands", () => {
  const raw = profile.replace("[Interface]", "[Interface]\nPreUp = echo begin\nPOSTUP = iptables -A FORWARD -i %i -j ACCEPT\nPreDown = echo end\nPostDown = iptables -D FORWARD -i %i -j ACCEPT\nTable = off\nSaveConfig = true");
  const result = importConfig(raw);
  assert.doesNotMatch(result.rawConfig, /(?:PreUp|PostUp|PreDown|PostDown|Table|SaveConfig)\s*=/i);
  assert.doesNotMatch(result.rawConfig, /iptables/);
});

test("G8 single-peer form supports ListenPort 0 through 65535", () => {
  const fields = { ...EMPTY_FIELDS, privateKey, publicKey, address: "10.0.0.2/32", endpoint: "localhost:51820", listenPort: "0" };
  assert.match(generateWireGuard("Home", fields).rawConfig, /ListenPort = 0/);
  assert.match(generateWireGuard("Home", {...fields, listenPort: "65535"}).rawConfig, /ListenPort = 65535/);
  assert.throws(() => generateWireGuard("Home", {...fields, listenPort: "65536"}), /ListenPort/);
});
